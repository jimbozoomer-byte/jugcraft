package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class SmithyReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -12 64 -2 12 64 13 stone_bricks","fill -12 65 -1 12 72 -1 smooth_sandstone",
        "fill -12 65 -1 12 66 -1 cobbled_deepslate",
        "fill -12 65 -1 -12 71 10 stone_bricks","fill 12 65 -1 12 71 10 stone_bricks",
        "fill -12 71 3 12 71 10 spruce_planks","fill -12 71 4 12 71 4 ochre_froglight",
        "fill -12 70 5 12 70 5 stripped_spruce_log[axis=x]",
        "fill -12 70 -1 -12 70 10 ochre_froglight","fill 12 70 -1 12 70 10 ochre_froglight",
        "fill -12 65 11 12 71 11 spruce_planks","fill -12 70 -1 12 70 -1 spruce_planks",
        "fill -12 71 -1 12 71 2 spruce_planks","fill -12 71 1 12 71 1 ochre_froglight",
        "fill -12 71 2 12 71 2 stripped_spruce_log[axis=x]",
        "fill -10 65 -1 -10 70 -1 stripped_spruce_log","fill -4 65 -1 -4 70 -1 stripped_spruce_log",
        "fill 2 65 -1 2 70 -1 stripped_spruce_log","fill 9 65 -1 9 70 -1 stripped_spruce_log"
    };}
    @Override void furnish(ServerPlayer p){
        place(p,"ashcombe_chimney_forge",-2,65,1);
        place(p,"ashcombe_metalwork_panel",-2,66,1,Direction.SOUTH,180);
        place(p,"ashcombe_brick_forge",-8,65,0);
        place(p,"ashcombe_shop_sign",-4,67,0,Direction.SOUTH,180);
        place(p,"ashcombe_iron_sample",-5,66,0,Direction.SOUTH,180);
        place(p,"ashcombe_grinding_wheel",1,65,0);
        place(p,"ashcombe_display_stand",-9,65,1);
        place(p,"ashcombe_lantern",-5,65,1);
        place(p,"ashcombe_iron_basket",-6,65,2);
        place(p,"ashcombe_workbench",-2,65,4);
        place(p,"ashcombe_lantern",-1,66,4);
        place(p,"ashcombe_anvil",-4,65,4);
        place(p,"ashcombe_quench_tub",0,65,4);
        place(p,"ashcombe_stock_bin",0,65,3);
        place(p,"ashcombe_barrow",5,65,2);
        place(p,"ashcombe_loose_stone",-3,65,1);
        place(p,"ashcombe_rubble",-3,65,2);
        place(p,"ashcombe_offcuts",4,65,0);
        place(p,"ashcombe_split_log",2,65,3);
        place(p,"ashcombe_crossed_logs",1,65,4);
        place(p,"ashcombe_fanned_logs",3,65,3);
        place(p,"ashcombe_stacked_logs",5,65,0);
        place(p,"ashcombe_log_cradle",2,65,0);
        for(var pos:new BlockPos[]{at(-2,65,1),at(-8,65,0)}){
            check(!p.level().getBlockState(pos).getValue(BlockStateProperties.LIT),"Cold on placement");
            var furnace=(Container)p.level().getBlockEntity(pos);
            furnace.setItem(0,new ItemStack(Items.SAND,5));
            furnace.setItem(1,new ItemStack(Items.COAL,2));
            furnace.setChanged();
        }
    }
    @Override String[] views(){return new String[]{
        "smithy 2.2 67.36 10.4 158 14","chimney .86 66.23 4.6 147 3",
        "brick -4.6 66.1 5.2 155 19","bench -4.5 66.2 7.85 218 24",
        "wood 4.3 66.1 5.8 170 22","barrow 7.9 65.55 4.5 136 26",
        "stone -2.38 65.36 3.56 208 29","iron -3.02 66.17 6.38 214 32",
        "sign -5.34 67 1.52 -117 2","wheel 2.59 65.58 2.52 151 26",
        "hearth -.04 65.85 4.87 163 7","tools -2.4 65.32 5.95 218 34",
        "logs 4.9 65.4 2.81 153 22","ironwork -6.2 67.12 .9 -105 19"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        for(var pos:new BlockPos[]{at(-1,67,0),at(-7,66,0)}){
            check(l.getBlockState(pos).getValue(BlockStateProperties.LIT),"Fuel lights the whole forge");
            use(p,pos);check(p.containerMenu instanceof net.minecraft.world.inventory.FurnaceMenu,"Shared furnace");
            p.closeContainer();
        }
        for(var pos:new BlockPos[]{at(-2,65,1),at(-8,65,0)}){
            var furnace=(Container)l.getBlockEntity(pos);
            check(furnace.getItem(2).is(Items.GLASS),"Furnace produced glass");
        }
        use(p,at(-1,65,4));check(p.containerMenu instanceof net.minecraft.world.inventory.CraftingMenu,"Crafting grid");p.closeContainer();
        use(p,at(1,65,0));check(p.containerMenu instanceof net.minecraft.world.inventory.GrindstoneMenu,"Wheel menu");p.closeContainer();
        use(p,at(6,65,2));check(!l.getBlockState(at(5,65,2)).getValue(BlockStateProperties.LIT),"Barrow lantern");
        l.destroyBlock(at(-1,68,0),true);
        check(l.isEmptyBlock(at(-2,65,1))&&l.isEmptyBlock(at(-2,66,1)),"Hearth and plaque cleared");
        check(drops(p,at(-2,65,1),block("ashcombe_chimney_forge").asItem())==1,"One chimney forge");
        check(drops(p,at(-2,65,1),Items.GLASS)>0,"Furnace returned its output");
        l.destroyBlock(at(-7,66,0),true);
        check(drops(p,at(-8,65,0),block("ashcombe_brick_forge").asItem())==1,"One compact forge");
    }
}
