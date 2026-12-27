package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds.Path;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.workshop.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

/** Spend exactly the guide's shopping list on loaded crafting and smelting recipes.
 * Exercise the last production step on placed machines in each branch. */
public class FirstBuildsGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(8,2,8);
    private static class Bag {
        final GameTestHelper h;
        final Map<Item,Integer> stock=new HashMap<>();
        int fired;
        Bag(GameTestHelper h,Path path) { this(h,path,false); }
        Bag(GameTestHelper h,Path path,boolean unpowered) {
            this.h=h;
            var kit=FirstBuilds.price(path,Map.of(),Set.of(),unpowered);
            kit.missing().forEach((id,n)->stock.put(FirstBuilds.item(id),n));
        }
        ItemStack take(Item item,int n) {
            h.assertTrue(stock.merge(item,-n,Integer::sum)>=0,"Missing "+item+" in "+stock);
            return new ItemStack(item,n);
        }
        ItemStack take(String id) { return take(FirstBuilds.item(id),1); }
        void add(ItemStack s) { stock.merge(s.getItem(),s.getCount(),Integer::sum); }
        void fire(int n,Item in,Item expected) {
            for(int i=0;i<n;i++) {
                if(fired++%8==0)take(Items.COAL,1);
                var input=new SingleRecipeInput(take(in,1));
                var recipe=h.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING,input,h.getLevel()).orElseThrow();
                var output=recipe.value().assemble(input);
                h.assertTrue(output.is(expected)&&output.getCount()==1,"Furnace gave "+output+" for "+in);
                add(output);
            }
        }
        // Letters index the list of input items. A period is an empty slot.
        void make(int n,String result,String pattern,String... ingredients) {
            int width=pattern.split("/")[0].length();
            for(int i=0;i<n;i++) {
                var slots=pattern.replace("/","").chars().mapToObj(k->k=='.'?ItemStack.EMPTY:take(ingredients[k-'a'])).toList();
                var input=CraftingInput.of(width,slots.size()/width,slots);
                var output=h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel())
                        .map(r->r.value().assemble(input)).orElse(ItemStack.EMPTY);
                h.assertTrue(output.is(FirstBuilds.item(result)),"Expected "+result+" from "+pattern+" but got "+output);
                add(output);
            }
        }
        void furnaces() { make(2,"minecraft:furnace","aaa/a.a/aaa","minecraft:cobblestone"); }
        void place(BlockPos pos,String id) {
            Block b=Block.byItem(take(id).getItem());
            var state=b.defaultBlockState();
            if(state.hasProperty(MachineBlock.FACING))state=state.setValue(MachineBlock.FACING,Direction.NORTH);
            h.setBlock(pos,state);
            b.setPlacedBy(h.getLevel(),h.absolutePos(pos),state,null,ItemStack.EMPTY);
        }
        MachineBlockEntity machine(BlockPos pos,String id) {
            place(pos,id);
            return h.getBlockEntity(pos,MachineBlockEntity.class);
        }
        // The four specialist runs below spend their displayed baskets. Accelerate only time.
        // Every product is supplied by the loaded recipe or a placed station.
        WorkshopBlockEntity station(BlockPos pos,String id) {
            place(pos,id);
            return h.getBlockEntity(pos,WorkshopBlockEntity.class);
        }
        void fuel(WorkshopBlockEntity m) { m.setItem(WorkshopBlockEntity.FUEL,take(Items.COAL,1)); }
        void job(WorkshopBlockEntity m,String key,int runs,String... ids) {
            h.assertTrue(m.select(Jugcraft.id("starter_workshop/"+key)),"Select "+key);
            var recipe=m.selection().recipe();
            var tool=recipe.toolStack();
            if(!tool.isEmpty())m.setItem(WorkshopBlockEntity.TOOL,take(tool.getItem(),1));
            h.assertTrue(ids.length==recipe.parts().size(),"Inputs to "+key);
            var player=CastingGameTests.worker(h,m);
            for(int run=0;run<runs;run++){
                for(int i=0;i<ids.length;i++)m.setItem(i,take(FirstBuilds.item(ids[i]),recipe.parts().get(i).count()));
                for(int tick=0;tick<recipe.time();tick++){
                    if(m instanceof BatchPressEntity press)press.acceptKinetic(Direction.EAST,16);
                    else if(tick%10==0)m.pulse(player);
                    m.tick(h.getLevel());
                }
                var output=m.removeItem(WorkshopBlockEntity.OUTPUT,64);
                h.assertTrue(ItemStack.matches(output,recipe.result().create()),"Run "+key+" status "+m.status());
                add(output);
            }
            if(!tool.isEmpty())add(m.removeItem(WorkshopBlockEntity.TOOL,1));
            player.closeContainer();
        }
        void prepare(int furnaces,int bricks,int iron,int copper,boolean tin) {
            make(furnaces,"minecraft:furnace","aaa/a.a/aaa","minecraft:cobblestone");
            fire(bricks,Items.CLAY_BALL,Items.BRICK);
            fire(iron,Items.RAW_IRON,Items.IRON_INGOT);
            fire(copper,Items.RAW_COPPER,Items.COPPER_INGOT);
            if(tin)fire(1,FirstBuilds.item("raw_tin"),FirstBuilds.item("tin_ingot"));
            make(bricks/4,"minecraft:bricks","aa/aa","minecraft:brick");
            make(1,"minecraft:crafting_table","aa/aa","minecraft:oak_planks");
            make(1,"minecraft:stick","a/a","minecraft:oak_planks");
            make(1,"workshop_bench","abb/bbc/c..","minecraft:crafting_table","minecraft:oak_planks","minecraft:cobblestone");
        }
        WorkshopBlockEntity kiln() {
            make(1,"small_ceramic_kiln",".a./aba/.a.","minecraft:bricks","minecraft:furnace");
            var kiln=station(P.east(3),"small_ceramic_kiln");
            fuel(kiln);
            return kiln;
        }
        void wire(WorkshopBlockEntity bench,int runs) {
            make(1,"wire_cutters","a.a/b.b","minecraft:iron_ingot","minecraft:stick");
            job(bench,"copper_wire",runs,"minecraft:copper_ingot");
        }
        void pot(WorkshopBlockEntity kiln) {
            make(1,"unfired_ceramic_crucible","a.a/a.a/aaa","minecraft:clay_ball");
            job(kiln,"fire_crucible",1,"unfired_ceramic_crucible");
        }
        void shafts(){make(1,"iron_shaft","a/a","minecraft:iron_ingot");}
        void bellows(WorkshopBlockEntity m) {
            shafts();
            make(1,"crucible_bellows","aaa/abb/c..","minecraft:oak_planks","minecraft:leather","iron_shaft");
            var pos=m.getBlockPos().east();
            h.getLevel().setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Block.byItem(take("crucible_bellows").getItem()).defaultBlockState()
                    .setValue(BellowsBlock.FACING,Direction.WEST));
        }
        void advance(MachineBlockEntity m,int ticks) {
            for(int i=0;i<ticks;i++)m.serverTick(h.getLevel(),m.getBlockPos(),m.getBlockState());
        }
        void steel(WorkshopBlockEntity bench,int n,int blast) {
            fire(3*blast,Items.COBBLESTONE,Items.STONE);
            fire(3*blast,Items.STONE,Items.SMOOTH_STONE);
            int hoppers=blast==3?2:1;
            make(hoppers,"minecraft:chest","aaa/a.a/aaa","minecraft:oak_planks");
            make(hoppers,"minecraft:hopper","a.a/aba/.a.","minecraft:iron_ingot","minecraft:chest");
            make(blast,"minecraft:blast_furnace","aaa/aba/ccc","minecraft:iron_ingot","minecraft:furnace","minecraft:smooth_stone");
            make(1,"workshop_hammer","aa/.b","minecraft:iron_ingot","minecraft:stick");
            job(bench,"iron_plate",2,"minecraft:iron_ingot");
            make(1,"coke_oven","aba/aca/aba","minecraft:bricks","minecraft:iron_ingot","minecraft:furnace");
            make(1,"steel_foundry","aba/cdc/aaa","minecraft:bricks","minecraft:hopper","iron_plate","minecraft:blast_furnace");
            var oven=machine(P.south(5),"coke_oven");
            var foundry=machine(P.south(5).east(4),"steel_foundry");
            oven.setItem(0,take(Items.COAL,n));
            advance(oven,n*610);
            foundry.setItem(0,take(Items.IRON_INGOT,n));
            foundry.setItem(1,oven.removeItem(MachineKind.COKE_OVEN.outputSlot(),n));
            advance(foundry,n*410);
            var result=foundry.removeItem(MachineKind.STEEL_FOUNDRY.outputSlot(),n);
            h.assertTrue(result.is(FirstBuilds.item("steel_ingot")) && result.getCount()==n,"Complete "+n+" heats");
            add(result);
            if(blast==3) {
                var pos=foundry.getBlockPos();
                for(var drop:Block.getDrops(foundry.getBlockState(),h.getLevel(),pos,foundry))add(drop);
                h.getLevel().removeBlock(pos,false);
            }
        }
        void finish(String id,int count) {
            h.assertTrue(stock.getOrDefault(FirstBuilds.item(id),0)==count,"Finish "+id);
            h.assertTrue(stock.getOrDefault(Items.COAL,0)==0,"Account for all fuel");
            h.succeed();
        }
    }

    @GameTest(structure=ROOM) public void eightCables(GameTestHelper h) {
        var b=new Bag(h,Path.CABLE,true);
        b.prepare(1,16,2,2,true);
        var kiln=b.kiln();
        b.make(1,"unfired_insulator","a","minecraft:clay_ball");
        b.job(kiln,"fire_insulators",1,"unfired_insulator");
        b.wire(b.station(P,"workshop_bench"),2);
        b.make(1,"copper_cable","aaa/bcb/aaa","copper_wire","ceramic_insulator","tin_ingot");
        b.finish("copper_cable",8);
    }

    @GameTest(structure=ROOM) public void fourCircuits(GameTestHelper h) {
        var b=new Bag(h,Path.CIRCUIT,true);
        b.prepare(2,40,4,2,true);
        b.fire(1,FirstBuilds.item("raw_lead"),FirstBuilds.item("lead_ingot"));
        var kiln=b.kiln();
        b.pot(kiln);
        b.make(2,"unfired_ceramic_lining","aaa/.a.","minecraft:clay_ball");
        b.job(kiln,"fire_lining",2,"unfired_ceramic_lining");
        b.make(1,"small_crucible_furnace","a.a/aba","minecraft:bricks","minecraft:furnace");
        b.make(1,"crucible_heat_insert","aab","minecraft:bricks","basic_ceramic_lining");
        var crucible=b.station(P.east(6),"small_crucible_furnace");
        b.bellows(crucible);
        crucible.setItem(WorkshopBlockEntity.LINING,b.take("basic_ceramic_lining"));
        crucible.setItem(WorkshopBlockEntity.CRUCIBLE,b.take("ceramic_crucible"));
        crucible.setItem(WorkshopBlockEntity.INSERT,b.take("crucible_heat_insert"));
        b.fuel(crucible);
        b.job(crucible,"silicon",1,"minecraft:quartz","minecraft:charcoal");
        b.job(crucible,"solder_ingot",1,"tin_ingot","lead_ingot");
        var bench=b.station(P,"workshop_bench");
        b.wire(bench,1);
        b.make(1,"soldering_tool","abc","minecraft:copper_ingot","minecraft:stick","minecraft:clay_ball");
        b.fuel(bench);
        b.job(bench,"basic_circuit",1,"silicon","copper_wire","solder_ingot");
        b.finish("basic_circuit",4);
    }

    @GameTest(structure=ROOM) public void firstCast(GameTestHelper h) {
        var b=new Bag(h,Path.CAST);
        b.prepare(6,84,66,0,false);
        b.fire(4,Items.CLAY_BALL,Items.BRICK); // Keep these loose for the two blanks.
        var bench=b.station(P,"workshop_bench");
        b.steel(bench,33,3);
        b.make(3,"steel_block","aaa/aaa/aaa","steel_ingot");
        b.make(1,"bulk_steel_foundry","aba/cdc/eae","steel_block","minecraft:hopper","minecraft:blast_furnace","steel_foundry","minecraft:bricks");
        var kiln=b.kiln();
        b.pot(kiln);
        b.job(bench,"steel_plate",2,"steel_ingot");
        b.make(1,"casting_basin","a.a/bcb/bdb","steel_plate","minecraft:bricks","ceramic_crucible","minecraft:furnace");
        for(String k:List.of("fireclay_lining","gear_mould")){
            String blank="green_"+k;
            b.job(bench,"casting_"+blank,1,"minecraft:clay_ball","minecraft:sand","minecraft:brick");
            b.job(kiln,"casting_"+(k.startsWith("fire")?"fired_":"steel_")+k,1,blank);
        }
        var base=P.south(12);
        b.place(base,"bulk_steel_foundry");
        var basin=b.station(base.north(),"casting_basin");
        b.bellows(basin);
        b.fuel(basin);
        basin.setItem(WorkshopBlockEntity.LINING,b.take("fired_fireclay_lining"));
        b.job(basin,"casting_steel_gear",1,"steel_ingot");
        b.finish("steel_gear",1);
    }

    @GameTest(structure=ROOM) public void firstBatch(GameTestHelper h) {
        var b=new Bag(h,Path.PRESS);
        b.prepare(3,60,53,0,false);
        var bench=b.station(P,"workshop_bench");
        b.steel(bench,34,1);
        b.job(bench,"steel_plate",12,"steel_ingot");
        b.make(2,"steel_gear",".a./a.a/.a.","steel_plate");
        b.make(2,"steel_block","aaa/aaa/aaa","steel_ingot");
        b.make(1,"minecraft:piston","aaa/bcb/bdb","minecraft:oak_planks","minecraft:cobblestone","minecraft:iron_ingot","minecraft:redstone");
        b.shafts();
        b.make(1,"batch_metal_press","aba/c.c/ded","steel_gear","minecraft:piston","steel_plate","steel_block","iron_shaft");
        b.make(1,"hand_crank","ab","minecraft:oak_planks","iron_shaft");
        b.job(bench,"die_green_plate_die",1,"steel_plate","minecraft:clay_ball","minecraft:sand");
        b.job(b.kiln(),"die_plate_die",1,"green_plate_die");
        var press=b.station(P.south(11),"batch_metal_press");
        b.take("iron_shaft");b.take("hand_crank"); // Actual connected crank is exercised in BatchPressGameTests.
        b.job(press,"die_steel_plate",1,"steel_ingot");
        b.finish("steel_plate",4);
    }

    @GameTest public void specialistTradeShortcuts(GameTestHelper h) {
        var bought=FirstBuilds.price(Path.CIRCUIT,Map.of("silicon",1,"solder_ingot",1,"copper_wire",3),
                Set.of("workshop_bench","soldering_tool"),true);
        h.assertTrue(bought.missing().equals(Map.of("minecraft:coal",1)),"No pottery or metalwork for traded parts");
        var gear=FirstBuilds.price(Path.CAST,Map.of("steel_ingot",4),Set.of("casting_basin","bulk_steel_foundry",
                "steel_gear_mould","fired_fireclay_lining","crucible_bellows"));
        h.assertTrue(gear.missing().equals(Map.of("minecraft:coal",1)),"No ordinary foundry after upgrading");
        var ready=FirstBuilds.price(Path.PRESS,Map.of("steel_ingot",4),Set.of("batch_metal_press","plate_die","iron_shaft","hand_crank"));
        h.assertTrue(ready.missing().isEmpty(),"A fitted press needs no extra tools");
        var partial=FirstBuilds.price(Path.CIRCUIT,Map.of("silicon",1),Set.of("small_crucible_furnace","ceramic_crucible","basic_ceramic_lining"),true);
        h.assertTrue(!partial.batches().containsKey("crucible_bellows") && !partial.batches().containsKey("small_ceramic_kiln"),
                "Bought silicon skips the high heat branch");
        h.succeed();
    }

    /** Spend only the list, starting with an empty bag. All recipe lookups use the server. */
    private static WorkshopEntity pair(GameTestHelper h,Bag b,int extraIron,int extraOsmium,int fuel) {
        b.make(extraIron>0?4:3,"minecraft:furnace","aaa/a.a/aaa","minecraft:cobblestone");
        b.fire(7+extraIron,Items.RAW_IRON,Items.IRON_INGOT);
        b.fire(2,Items.RAW_COPPER,Items.COPPER_INGOT);
        b.fire(2+extraOsmium,FirstBuilds.item("raw_osmium"),FirstBuilds.item("osmium_ingot"));
        b.make(1,"heat_generator","aaa/bcb/ded","minecraft:iron_ingot","minecraft:oak_planks","osmium_ingot",
                "minecraft:copper_ingot","minecraft:furnace");
        b.make(1,"metallurgic_infuser","aba/cdc/aba","minecraft:iron_ingot","minecraft:furnace",
                "minecraft:redstone","osmium_ingot");
        b.place(P,"heat_generator");
        b.place(P.east(),"metallurgic_infuser");
        h.getBlockEntity(P,WorkshopEntity.class).setItem(0,b.take(Items.COAL,fuel));
        return h.getBlockEntity(P.east(),WorkshopEntity.class);
    }

    private static void circuits(GameTestHelper h,Path path,int n) {
        var b=new Bag(h,path);
        var unit=pair(h,b,0,n,n==1?1:3);
        unit.setItem(WorkshopEntity.FEED,b.take(Items.REDSTONE,n*2));
        unit.setItem(WorkshopEntity.INPUT,b.take(FirstBuilds.item("osmium_ingot"),n));
        h.runAfterDelay(200*n+12,()->{
            b.add(unit.removeItem(WorkshopEntity.OUTPUT,n));
            b.finish("basic_circuit",n);
        });
    }

    @GameTest(structure=ROOM,maxTicks=260)
    public void firstElectricity(GameTestHelper h) { circuits(h,Path.POWER,1); }

    @GameTest(structure=ROOM,maxTicks=860)
    public void fourInfusedCircuits(GameTestHelper h) { circuits(h,Path.CIRCUIT,4); }

    private static void steel(GameTestHelper h,Path path,int n) {
        var b=new Bag(h,path);
        var unit=pair(h,b,n,0,n==1?2:3);
        unit.setItem(WorkshopEntity.FEED,b.take(Items.COAL,n*2));
        unit.setItem(WorkshopEntity.INPUT,b.take(Items.IRON_INGOT,n));
        h.runAfterDelay(200*n+10,()->{
            var intermediate=unit.removeItem(WorkshopEntity.OUTPUT,n);
            h.assertTrue(intermediate.is(FirstBuilds.item("enriched_iron"))&&intermediate.getCount()==n,"First carbon pass");
            unit.setItem(WorkshopEntity.INPUT,intermediate);
        });
        h.runAfterDelay(400*n+20,()->{
            b.add(unit.removeItem(WorkshopEntity.OUTPUT,n));
            b.take("minecraft:furnace");
            b.fired=0;
            b.fire(n,FirstBuilds.item("steel_dust"),FirstBuilds.item("steel_ingot"));
            if(path==Path.CABLE) {
                b.make(1,"basic_universal_cable","aba","steel_ingot","minecraft:redstone");
                b.finish("basic_universal_cable",8);
            } else b.finish("steel_ingot",1);
        });
    }

    @GameTest(structure=ROOM,maxTicks=460)
    public void firstInfusedSteel(GameTestHelper h) { steel(h,Path.STEEL,1); }

    @GameTest(structure=ROOM,maxTicks=880)
    public void universalCable(GameTestHelper h) { steel(h,Path.CABLE,2); }

    @GameTest(structure=ROOM,maxTicks=1350)
    public void firstSteel(GameTestHelper h) {
        var b=new Bag(h,Path.STEEL,true);
        b.furnaces();
        b.fire(44,Items.CLAY_BALL,Items.BRICK);
        b.fire(17,Items.RAW_IRON,Items.IRON_INGOT);
        b.fire(3,Items.COBBLESTONE,Items.STONE);
        b.fire(3,Items.STONE,Items.SMOOTH_STONE);
        b.make(11,"minecraft:bricks","aa/aa","minecraft:brick");
        b.make(1,"minecraft:chest","aaa/a.a/aaa","minecraft:oak_planks");
        b.make(1,"minecraft:hopper","a.a/aba/.a.","minecraft:iron_ingot","minecraft:chest");
        b.make(1,"minecraft:blast_furnace","aaa/aba/ccc","minecraft:iron_ingot","minecraft:furnace","minecraft:smooth_stone");
        b.make(1,"minecraft:crafting_table","aa/aa","minecraft:oak_planks");
        b.make(1,"minecraft:stick","a/a","minecraft:oak_planks");
        b.make(1,"workshop_bench","abb/bbc/c..","minecraft:crafting_table","minecraft:oak_planks","minecraft:cobblestone");
        b.make(1,"workshop_hammer","aa/.b","minecraft:iron_ingot","minecraft:stick");
        b.make(1,"coke_oven","aba/aca/aba","minecraft:bricks","minecraft:iron_ingot","minecraft:furnace");
        var oven=b.machine(P,"coke_oven");
        oven.setItem(0,b.take(Items.COAL,1));
        BlockPos bench=P.east(5);
        b.place(bench,"workshop_bench");
        var be=h.getBlockEntity(bench,WorkshopBlockEntity.class);
        var p=h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(be.getBlockPos().getX()+.5,be.getBlockPos().getY(),be.getBlockPos().getZ()-1.5,0,0);
        p.containerMenu=be.createMenu(41,p.getInventory(),p);
        h.assertTrue(be.select(Jugcraft.id("starter_workshop/iron_plate")),"Select the cold plate recipe");
        be.setItem(0,b.take(Items.IRON_INGOT,2));
        be.setItem(WorkshopBlockEntity.TOOL,b.take("workshop_hammer"));
        for(int i=0;i<240;i++) {
            ((WorkshopMenu)p.containerMenu).clickMenuButton(p,WorkshopMenu.PULSE);
            be.tick(h.getLevel());
            if(!be.getItem(WorkshopBlockEntity.OUTPUT).isEmpty())b.add(be.removeItem(WorkshopBlockEntity.OUTPUT,1));
        }
        p.closeContainer();
        b.make(1,"steel_foundry","aba/cdc/aaa","minecraft:bricks","minecraft:hopper","iron_plate","minecraft:blast_furnace");
        var foundry=b.machine(P.south(5),"steel_foundry");
        foundry.setItem(0,b.take(Items.IRON_INGOT,1));
        h.runAfterDelay(700,()->{
            var coke=oven.removeItem(MachineKind.COKE_OVEN.outputSlot(),1);
            h.assertTrue(coke.is(FirstBuilds.item("coke")),"Coal must bake without a generator");
            foundry.setItem(1,coke);
        });
        h.succeedWhen(()->h.assertTrue(foundry.getItem(MachineKind.STEEL_FOUNDRY.outputSlot()).is(FirstBuilds.item("steel_ingot")),
                "Complete the heat on the unpowered branch"));
    }

    @GameTest
    public void tradeAndInstallation(GameTestHelper h) {
        var power=FirstBuilds.price(Path.POWER,Map.of("metallurgic_infuser",1,"osmium_ingot",1),Set.of("heat_generator"));
        h.assertTrue(power.missing().equals(Map.of("minecraft:coal",1,"minecraft:redstone",2))&&power.smelts()==0,
                "Count installed equipment and traded machines");
        var cable=FirstBuilds.price(Path.CABLE,Map.of("steel_ingot",2),Set.of());
        h.assertTrue(cable.missing().equals(Map.of("minecraft:redstone",1)), "No power needed when trading for steel");
        var steel=FirstBuilds.price(Path.STEEL,Map.of("iron_plate",2,"coke",1),Set.of(),true);
        h.assertTrue(Collections.disjoint(steel.batches().keySet(),Set.of("coke_oven","workshop_hammer","workshop_bench")),
                "Buying plates and coke bypasses those workshops");
        h.assertTrue(FirstBuilds.price(Path.STEEL,Map.of(),Set.of(),true).smelts()==67,"Include both smooth stone firings");
        h.succeed();
    }
}
