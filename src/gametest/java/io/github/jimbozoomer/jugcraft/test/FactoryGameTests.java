package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.SideConfig.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class FactoryGameTests {
    private static final BlockPos P=new BlockPos(2,2,2);

    private static MachineBlockEntity machine(GameTestHelper h,BlockPos p,MachineKind kind) {
        h.setBlock(p,JugcraftMachines.MACHINES.get(kind).defaultBlockState().setValue(MachineBlock.FACING,Direction.SOUTH));
        var e=(SimpleEnergyStorage)EnergyStorage.SIDED.find(h.getLevel(),h.absolutePos(p),Direction.UP);
        e.setAmount(e.getCapacity());
        return h.getBlockEntity(p,MachineBlockEntity.class);
    }

    private static Item item(String key) { return BuiltInRegistries.ITEM.getValue(Jugcraft.id(key)); }

    @GameTest
    public void sharedBreakingJobsRespectBothOriginalProducts(GameTestHelper h) {
        var l=h.getLevel();
        var ore=new ItemStack(item("tin_ore"));
        var raw=MachineRecipes.find(l,MachineKind.CRUSHER,ore).orElseThrow();
        var dust=MachineRecipes.find(l,MachineKind.PULVERIZER,ore).orElseThrow();
        h.assertTrue(raw.output().create().is(item("raw_tin")) && dust.output().create().is(item("tin_dust")),
                "Ore routes keep their distinct products");
        h.assertTrue(!dust.byproducts().isEmpty(),"Native bonus rolls survive");
        int count=0;
        for(var holder:l.getServer().getRecipeManager().getRecipes()) {
            if(!(holder.value() instanceof MachineRecipe r) || r.machine()!=MachineKind.CRUSHER ||
                    !holder.id().identifier().getNamespace().equals("jugcraft"))continue;
            var input=new ItemStack(r.input().items().findFirst().orElseThrow().value());
            h.assertTrue(MachineRecipes.find(l,MachineKind.PULVERIZER,input).isPresent(),"No mill job for "+input);
            count++;
        }
        h.assertTrue(count>=28,"Missing crusher recipes");
        h.succeed();
    }

    @GameTest
    public void serverIndexRoundTripsRealRoutesAndForms(GameTestHelper h) {
        var rows=FactoryRoutes.collect(h.getLevel().getServer());
        byte[] bytes=FactoryNetwork.encode(rows);
        var index=FactoryNetwork.decode(bytes);
        System.out.println("Factory lines   "+rows.size()+" jobs   "+rows.stream().map(FactoryRoutes.Job::station).distinct().count()
                +" stations   "+bytes.length+" bytes");
        h.assertTrue(!index.partial() && rows.equals(index.jobs()),"Default pack fits and all choices, quantities and rates survive");
        h.assertTrue(rows.stream().anyMatch(j->j.station().equals(FactoryRoutes.station(MachineKind.ORE_WASHER)) &&
                j.in().stream().anyMatch(p->p.fluid() && p.amount()==MachineKind.WASHER_WATER_PER_OPERATION)),"Show wash water");
        h.assertTrue(index.jobs().stream().anyMatch(j->j.work()==FactoryRoutes.Work.HEATED_HAND),"Heated bench work survives transfer");
        h.assertTrue(index.jobs().stream().anyMatch(j->j.work()==FactoryRoutes.Work.SHAFT && j.work().shaftRate()==16),"Paid shaft work");
        var silicon=index.jobs().stream().filter(j->j.work()==FactoryRoutes.Work.BELLOWS &&
                j.station().getPath().equals("small_crucible_furnace")).findFirst().orElseThrow();
        for(String fitting:List.of("basic_ceramic_lining","ceramic_crucible","crucible_heat_insert","crucible_bellows"))
            h.assertTrue(silicon.in().stream().anyMatch(p->p.role()==FactoryRoutes.Role.TOOL &&
                p.choices().contains(io.github.jimbozoomer.jugcraft.Jugcraft.id(fitting))),"Missing "+fitting);
        h.assertTrue(rows.stream().anyMatch(j->j.work()==FactoryRoutes.Work.HAND),"Hand work indexed");
        h.assertTrue(rows.stream().anyMatch(j->j.work()==FactoryRoutes.Work.BELLOWS),"High heat indexed");
        h.assertTrue(rows.stream().anyMatch(j->j.lanes()>1 && j.draw()>0),"Include parallel forms");
        h.assertTrue(rows.stream().anyMatch(j->j.out().stream().anyMatch(p->p.chance()<1)),"Include uncertain products");
        h.assertTrue(rows.stream().anyMatch(j->j.in().stream().anyMatch(p->p.role()==FactoryRoutes.Role.RETAINED)),"Mark retained fluid");
        for(var j:rows)h.assertTrue(BuiltInRegistries.ITEM.getValue(j.station())!=Items.AIR,"No placeable station "+j.station());
        var repeated=Collections.nCopies(9000,rows.getFirst());
        var capped=FactoryNetwork.decode(FactoryNetwork.encode(repeated));
        h.assertTrue(capped.partial() && capped.jobs().size()<=4096,"An oversized pack gets a labelled, bounded prefix");
        h.succeed();
    }

    @GameTest
    public void workshopRoutesKeepFeedCostsDiesAndOdds(GameTestHelper h) {
        var jobs = FactoryNetwork.decode(FactoryNetwork.encode(FactoryRoutes.collect(h.getLevel().getServer()))).jobs();
        h.assertTrue(jobs.stream().noneMatch(j -> j.station().equals(Jugcraft.id("electric_furnace"))),
                "Retired electric furnace should not be a supplier");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("energized_smelter"))
                && j.ticks() == 200 && j.draw() == 50 && j.lanes() == 1
                && j.in().getFirst().choices().contains(BuiltInRegistries.ITEM.getKey(Items.RAW_IRON))
                && j.out().getFirst().choices().contains(BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT))),
                "Plan 10,000 JE for raw iron");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("precision_sawmill"))
                && j.out().size() == 2 && j.out().getFirst().amount() == 6
                && j.out().getLast().choices().contains(Jugcraft.id("sawdust")) && j.out().getLast().chance() == .25f),
                "Sawdust is a bonus");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("recycler"))
                && j.out().getFirst().chance() == .17f), "Recycling cannot guarantee scrap");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("cnc_stamper"))
                && j.in().getLast().role() == FactoryRoutes.Role.TOOL
                && j.in().getLast().choices().contains(Jugcraft.id("plate_die"))), "Keep the die");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("presser"))
                && j.in().size() == 3 && j.in().stream().allMatch(p -> p.role() == FactoryRoutes.Role.ITEM)),
                "Account for all three consumed parts");
        var solid = jobs.stream().filter(j -> j.station().equals(Jugcraft.id("metallurgic_infuser"))
                && j.in().size() == 2 && j.in().getLast().amount() == 2
                && j.in().getLast().choices().contains(BuiltInRegistries.ITEM.getKey(Items.REDSTONE))).findFirst().orElseThrow();
        h.assertTrue(jobs.stream().anyMatch(j -> j.recipe().equals(solid.recipe()) && j.in().size() == 2
                && j.in().getLast().fluid() && j.in().getLast().amount() == 20
                && j.in().getLast().choices().contains(Jugcraft.id("infusion_redstone"))),
                "Use two dust or 20 mB of redstone, never both");
        h.assertTrue(jobs.stream().anyMatch(j -> j.station().equals(Jugcraft.id("osmium_compressor"))
                && j.in().size() == 2 && j.in().getLast().amount() == 1
                && j.in().getLast().choices().contains(Jugcraft.id("osmium_ingot"))), "One solid osmium feed");
        h.succeed();
    }

    @GameTest
    public void layoutsRotateAndRespectExistingRedstone(GameTestHelper h) {
        var custom=new SideConfig();
        custom.click(SideConfig.REDSTONE_BUTTON);
        int before=custom.pack();
        for(var d:Direction.Plane.HORIZONTAL)for(var plan:Layout.values()) {
            var next=SideConfig.of(plan.preview(custom,false).pack());
            h.assertTrue(next.redstone()==Redstone.HIGH && custom.pack()==before,"Keep redstone and preview without mutation");
            for(var face:Face.values()) {
                var world=SideConfig.direction(face,d);
                h.assertTrue(Face.of(world,d)==face,"Compass matches automation");
                var mode=plan==Layout.ORIGINAL?custom.mode(face):face==plan.input?Mode.INPUT:face==plan.output?Mode.OUTPUT:Mode.NONE;
                h.assertTrue(next.mode(world,d)==mode,"Route "+d+" "+face);
                h.assertTrue(!plan.preview(custom,true).mode(face).input(),"No ingredient port on a drill");
            }
        }
        h.succeed();
    }

    @GameTest
    public void undoAndProbeRespectFaceAndOtherEditors(GameTestHelper h) {
        var m=machine(h,P,MachineKind.METAL_PRESS);
        var player=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(h.absolutePos(P.south())));
        var menu=(MachineMenu)m.createMenu(8,player.getInventory(),player);
        player.containerMenu=menu;
        m.sides().click(SideConfig.REDSTONE_BUTTON);
        int before=m.sides().pack();
        h.assertTrue(menu.clickMenuButton(player,Layout.RIGHT.button),"Set a layout");
        String east=FactoryPortReport.read(player,h.absolutePos(P),Direction.EAST);
        String west=FactoryPortReport.read(player,h.absolutePos(P),Direction.WEST);
        h.assertTrue(east.contains("right") && east.contains("push"),east);
        h.assertTrue(west.contains("left") && west.contains("Items in"),west);
        h.assertTrue(menu.clickMenuButton(player,MachineMenu.UNDO_LAYOUT) && before==m.sides().pack(),"Undo matches every bit");
        h.assertTrue(!menu.clickMenuButton(player,MachineMenu.UNDO_LAYOUT),"No replay");
        menu.clickMenuButton(player,Layout.LEFT.button);
        m.sides().click(SideConfig.EJECT_BUTTON);
        int edited=m.sides().pack();
        h.assertTrue(!menu.clickMenuButton(player,MachineMenu.UNDO_LAYOUT) && edited==m.sides().pack(),"Keep concurrent edit");
        player.containerMenu=player.inventoryMenu;
        h.succeed();
    }

    @GameTest(maxTicks=350)
    public void filterSplitsAmbiguousCutterJobsAndProtectsStock(GameTestHelper h) {
        var m=machine(h,P,MachineKind.JIMTA_METAL_CUTTER);
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(h.absolutePos(P.south())));
        var menu=(MachineMenu)m.createMenu(5,p.getInventory(),p);
        p.containerMenu=menu;
        var none=FactoryOutput.EMPTY;
        var target=Jugcraft.id("jimta_copper_casing");
        var first=FactoryOutput.handle(p,new FactoryOutput.Request(5,-1,none));
        h.assertTrue(first.editable() && first.product().equals(none),"Idle cutter available");
        h.assertTrue(FactoryOutput.handle(p,new FactoryOutput.Request(5,first.revision(),Jugcraft.id("millworks_siding")))
                .product().equals(none),"No arbitrary product");
        var chosen=FactoryOutput.handle(p,new FactoryOutput.Request(5,first.revision(),target));
        h.assertTrue(chosen.product().equals(target),chosen.note());
        h.assertTrue(FactoryOutput.handle(p,new FactoryOutput.Request(5,first.revision(),none)).product().equals(target),"Ignore stale clear");
        m.setItem(0,new ItemStack(item("copper_plate")));
        h.runAfterDelay(15,()->{
            h.assertTrue(m.processingProgress()>0,"Work started");
            h.assertTrue(FactoryOutput.handle(p,new FactoryOutput.Request(5,chosen.revision(),none)).product().equals(target),
                    "Do not erase a running batch");
        });
        h.succeedWhen(()->{
            h.assertTrue(m.countItem(item("jimta_copper_casing"))==2 && m.countItem(item("copper_wire"))==0,"Choose casings over wire");
            var f=m.companionPort.filter();
            f.stock.set(f.get(0),12,3);
            var guarded=FactoryOutput.handle(p,new FactoryOutput.Request(5,f.revision(),none));
            h.assertTrue(!guarded.editable() && f.stock.enabled() && !f.empty(),"Never erase stock targets");
            p.containerMenu=p.inventoryMenu;
        });
    }

    @GameTest(maxTicks=350)
    public void reclaimNeedsBothCasingsAndDoesNotConsumeExtra(GameTestHelper h) {
        var l=h.getLevel();
        var stock=item("jimta_copper_casing");
        var one=new ItemStack(stock);
        h.assertTrue(MachineRecipes.find(l,MachineKind.METAL_PRESS,one).isEmpty(),"No free half plate");
        int shared=0;
        for(var holder:l.getServer().getRecipeManager().getRecipes()) {
            if(!(holder.value() instanceof MachineRecipe r) || r.machine()!=MachineKind.METAL_PRESS)continue;
            var batch=new ItemStack(r.input().items().findFirst().orElseThrow().value(),r.inputCount());
            var other=MachineRecipes.find(l,MachineKind.JIMTA_COMPRESSOR,batch);
            if(other.isEmpty())continue;
            var original=other.get();
            if(!ItemStack.matches(original.output().create(),r.output().create()))continue;
            h.assertTrue(original.inputCount()==r.inputCount() && original.time()==r.time(),"Keep the same stock and time");
            shared++;
        }
        h.assertTrue(shared>=18,"Shared press jobs found "+shared);
        var press=machine(h,P,MachineKind.METAL_PRESS);
        press.setItem(0,new ItemStack(stock,3));
        h.succeedWhen(()->h.assertTrue(press.countItem(item("copper_plate"))==1 && press.countItem(stock)==1,
                "One full plate and one leftover casing"));
    }

    private static void route(GameTestHelper h,ServerPlayer p,MachineBlockEntity m) {
        var menu=(MachineMenu)m.createMenu(5,p.getInventory(),p);
        p.containerMenu=menu;
        h.assertTrue(menu.clickMenuButton(p,Layout.RIGHT.button),"Nearby player can route");
        p.containerMenu=p.inventoryMenu;
        h.assertTrue(!menu.clickMenuButton(p,Layout.LEFT.button),"Stale menu cannot rewire");
    }

    @GameTest(maxTicks=350)
    public void ingotReachesChestAsWireWithoutPipes(GameTestHelper h) {
        var press=machine(h,P,MachineKind.METAL_PRESS);
        var drawer=machine(h,P.east(),MachineKind.WIRE_DRAWER);
        h.setBlock(P.east(2),Blocks.BARREL);
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.setPos(Vec3.atCenterOf(h.absolutePos(P.south())));
        route(h,p,press);route(h,p,drawer);
        press.setItem(0,new ItemStack(Items.COPPER_INGOT));
        h.succeedWhen(()->{
            var store=(Container)h.getLevel().getBlockEntity(h.absolutePos(P.east(2)));
            h.assertTrue(store.countItem(item("copper_wire"))==3,"One copper ingot should become one plate then three wires");
            h.assertTrue(press.isEmpty() && drawer.isEmpty(),"No duplicate retained stock");
        });
    }

    @GameTest(maxTicks=180)
    public void workshopCanSupplyItsOwnRoofing(GameTestHelper h) {
        var press=machine(h,P,MachineKind.METAL_PRESS);
        press.setItem(0,new ItemStack(item("steel_plate")));
        h.succeedWhen(()->h.assertTrue(press.countItem(item("millworks_siding"))==4,"Four sheets per plate"));
    }
}
