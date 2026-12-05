package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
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
 * Exercise the last production step on placed machines in both branches. */
public class FirstBuildsGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(8,2,8);
    private static class Bag {
        final GameTestHelper h;
        final Map<Item,Integer> stock=new HashMap<>();
        int fired;
        Bag(GameTestHelper h,Path path) {
            this.h=h;
            var kit=FirstBuilds.price(path,Map.of(),Set.of());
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
    }

    @GameTest(structure=ROOM,maxTicks=450)
    public void firstElectricity(GameTestHelper h) {
        var b=new Bag(h,Path.POWER);
        b.furnaces();
        b.fire(17,Items.RAW_COPPER,Items.COPPER_INGOT);
        b.fire(6,FirstBuilds.item("raw_tin"),FirstBuilds.item("tin_ingot"));
        b.fire(8,FirstBuilds.item("raw_zinc"),FirstBuilds.item("zinc_ingot"));
        b.make(5,"bronze_blend","aa/ab","minecraft:copper_ingot","tin_ingot");
        b.fire(18,FirstBuilds.item("bronze_blend"),FirstBuilds.item("bronze_ingot"));
        b.make(2,"machine_casing","aba/b.b/aba","bronze_ingot","zinc_ingot");
        b.make(1,"copper_cable","aba","minecraft:copper_ingot","tin_ingot");
        b.make(1,"coal_generator","aba/aca/ada","bronze_ingot","copper_cable","minecraft:furnace","machine_casing");
        b.make(1,"electric_furnace","aba/cdc/aea","bronze_ingot","minecraft:redstone","copper_cable","minecraft:furnace","machine_casing");
        var gen=b.machine(P,"coal_generator");
        var furnace=b.machine(P.east(2),"electric_furnace");
        b.place(P.east(),"copper_cable");
        gen.setItem(0,b.take(Items.COAL,1));
        furnace.setItem(0,b.take(Items.RAW_IRON,1));
        h.assertTrue(b.fired==49&&b.stock.get(FirstBuilds.item("bronze_blend"))==2,"Keep two blend");
        h.succeedWhen(()->h.assertTrue(furnace.getItem(MachineKind.ELECTRIC_FURNACE.outputSlot()).is(Items.IRON_INGOT),
                "The single leftover cable must carry enough power to smelt iron"));
    }

    @GameTest(structure=ROOM,maxTicks=1350)
    public void firstSteel(GameTestHelper h) {
        var b=new Bag(h,Path.STEEL);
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
        var power=FirstBuilds.price(Path.POWER,Map.of("electric_furnace",1,"copper_cable",1),Set.of("coal_generator"));
        h.assertTrue(power.missing().equals(Map.of("minecraft:coal",1,"minecraft:raw_iron",1))&&power.smelts()==0,
                "Count installed equipment and traded machines");
        var steel=FirstBuilds.price(Path.STEEL,Map.of("iron_plate",2,"coke",1),Set.of());
        h.assertTrue(Collections.disjoint(steel.batches().keySet(),Set.of("coke_oven","workshop_hammer","workshop_bench")),
                "Buying plates and coke bypasses those workshops");
        h.assertTrue(FirstBuilds.price(Path.STEEL,Map.of(),Set.of()).smelts()==67,"Include both smooth stone firings");
        h.succeed();
    }
}
