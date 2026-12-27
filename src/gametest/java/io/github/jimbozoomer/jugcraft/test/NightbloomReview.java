package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class NightbloomReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -10 64 -1 10 64 13 dark_oak_planks",
        "fill -10 65 -1 10 71 -1 gray_terracotta",
        "fill -10 65 -1 10 65 -1 polished_blackstone_bricks",
        "fill -10 71 -1 10 71 11 dark_oak_planks",
        "fill -10 65 -1 -10 71 11 polished_blackstone_bricks",
        "fill 10 65 -1 10 71 11 polished_blackstone_bricks",
        "fill -6 65 -1 -5 67 -1 tinted_glass","fill -6 65 -2 -5 67 -2 purple_stained_glass",
        "fill -3 65 -1 -3 70 -1 stripped_dark_oak_log","fill 4 65 -1 4 70 -1 stripped_dark_oak_log",
        "fill -10 69 -1 10 69 -1 dark_oak_planks",
        "setblock -7 68 0 lantern","setblock 7 68 0 lantern",
        "setblock -4 71 4 shroomlight","setblock 5 71 4 shroomlight",
        "fill -9 70 -1 9 70 -1 dark_oak_planks",
        "fill -9 68 -1 9 68 -1 polished_blackstone_bricks",
        "fill -9 69 -1 9 69 -1 ochre_froglight",
        "fill -8 69 -1 8 69 -1 dark_oak_planks",
        "fill -9 70 1 9 70 1 dark_oak_log[axis=x]",
        "fill -9 70 3 9 70 3 dark_oak_log[axis=x]",
        "fill -9 71 2 9 71 2 pearlescent_froglight",
        "fill -9 71 5 9 71 5 pearlescent_froglight",
        "fill -9 71 0 9 71 0 pearlescent_froglight",
        "setblock -3 68 0 lantern","setblock 4 68 0 lantern",
        "setblock 0 70 3 polished_blackstone"
    };}
    @Override void furnish(ServerPlayer p){
        place(p,"nightbloom_left_drape",-7,65,0,Direction.SOUTH,180);
        place(p,"nightbloom_right_drape",-4,65,0,Direction.SOUTH,180);
        place(p,"nightbloom_bed",-6,65,2);place(p,"nightbloom_bed",-5,65,2);
        place(p,"nightbloom_sideboard",0,65,0);
        place(p,"nightbloom_lamp",2,66,0);
        place(p,"nightbloom_perfume",0,66,0);place(p,"nightbloom_vanity_jar",1,66,0);
        place(p,"nightbloom_chandelier",0,69,3,Direction.DOWN,180);
        place(p,"nightbloom_loveseat",0,65,2);
        place(p,"nightbloom_table",0,65,4);
        var table=at(0,65,4);
        p.setItemInHand(HAND,new ItemStack(block("nightbloom_candle")));
        p.gameMode.useItemOn(p,p.level(),p.getMainHandItem(),HAND,hit(table,Direction.UP));
        check(p.level().getBlockState(table).getValue(BlockStateProperties.LIT),"Tray sits on table");
        place(p,"nightbloom_ottoman",1,65,4);
        place(p,"nightbloom_bat_lantern",-1,65,2);
        place(p,"nightbloom_piano",5,65,0);
        place(p,"nightbloom_throne",5,65,2,Direction.UP,0);
        place(p,"nightbloom_pedestal",7,65,0);place(p,"nightbloom_bouquet",7,66,0);
        place(p,"nightbloom_pumpkin_stack",-8,65,2);
        place(p,"nightbloom_pedestal",-2,65,0);
        place(p,"nightbloom_candle",-2,66,0);
        for(int x=-7;x<=-4;x++)for(int z=3;z<=4;z++)place(p,"nightbloom_damask",x,65,z);
    }
    @Override String[] views(){return new String[]{
        "parlor 2.2 66.08 8.32 169 9","bed -3.18 65.86 6.37 155 14",
        "music 8.1 65.65 3.47 143 18","vanity 1.3 65.44 1.87 -178 10",
        "velvet -1.1 65.32 5.78 -155 16","crystal 2.48 68.3 6.47 147 9",
        "keys 7.24 65.41 2.23 148 13","damask -6.1 67.4 5.83 -162 63",
        "throne 6.97 65.26 .9 39 10","salon 3.5 66.52 6.6 147 23","lamps 1.6 65.45 2.2 185 10","sleep -3.5 65.45 4.4 147 14"
    };}
    @Override String destination(){return "-5.5 65 3.5";}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        var open=BlockStateProperties.OPEN;var lit=BlockStateProperties.LIT;
        for(var pos:new BlockPos[]{at(2,66,0),at(-1,65,2),at(-2,66,0),at(-8,66,2),at(0,68,3)}){
            use(p,pos);check(!l.getBlockState(pos).getValue(lit),"Switch off "+pos);use(p,pos);
        }
        use(p,at(5,65,0));p.setShiftKeyDown(true);use(p,at(6,66,0));p.setShiftKeyDown(false);
        check(!l.getBlockState(at(5,65,0)).getValue(lit),"Piano candle");
        sit(p,at(0,66,2));sit(p,at(1,65,2));sit(p,at(5,66,2));sit(p,at(1,65,4));
        for(int x=0;x<3;x++){
            var pos=at(x,65,0);
            var drawer=(Container)l.getBlockEntity(pos);
            drawer.setItem(0,new ItemStack(Items.GLOW_BERRIES,x+1));drawer.setChanged();
            use(p,pos);check(p.containerMenu!=p.inventoryMenu&&l.getBlockState(pos).getValue(open),"Drawer opens");
            p.closeContainer();
            check(!l.getBlockState(pos).getValue(open),"Drawer closes");
        }
        l.destroyBlock(at(1,65,0),true);
        check(drops(p,at(1,65,0),Items.GLOW_BERRIES)==6,"Return all three drawer contents once");
        check(drops(p,at(1,65,0),block("nightbloom_sideboard").asItem())==1,"Return one sideboard");
        var table=at(0,65,4);
        use(p,table);check(!l.getBlockState(table).getValue(lit),"Blow out candle");
        l.destroyBlock(table,true);
        check(drops(p,table,block("nightbloom_candle").asItem())==1,"Return tray once");
        var rug=at(-6,65,3);
        check(l.getBlockState(rug).getValue(BlockStateProperties.EAST),"Rug joins");
        l.destroyBlock(rug.east(),true);
        check(!l.getBlockState(rug).getValue(BlockStateProperties.EAST),"Restore binding");
        l.destroyBlock(at(0,70,3),true);
        check(l.isEmptyBlock(at(0,68,3)),"Pendant falls with its support");
        l.destroyBlock(at(-7,67,-1),true);
        check(l.isEmptyBlock(at(-7,65,0)),"Curtain falls with its rod");
        var bed=at(-6,65,2);
        for(var pos:new BlockPos[]{bed,bed.north()})check(l.getBlockState(pos).toString().contains("right=true"),"Joined bed "+l.getBlockState(pos));
        l.destroyBlock(bed.east(),true);
        check(l.getBlockState(bed).toString().contains("right=false"),"Restore outside post");
        p.teleportTo(-5.5,65.1,3.25);
        use(p,bed);check(p.isSleeping(),"Bed supports sleep");
    }
}
