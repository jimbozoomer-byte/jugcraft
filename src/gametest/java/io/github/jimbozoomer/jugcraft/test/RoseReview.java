package io.github.jimbozoomer.jugcraft.test;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class RoseReview extends RoomReview implements net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
    @Override String[] build(){return new String[]{
        "fill -24 63 -18 24 64 20 grass_block","fill -18 65 -4 18 70 -4 green_terracotta","fill -18 65 -3 18 68 -3 azalea_leaves[persistent=true]",
        "fill -9 64 -2 10 64 7 birch_planks",
        "fill -9 64 -2 10 64 -2 grass_block","fill -9 65 -2 10 65 -2 pink_tulip",
        "fill 2 65 -1 3 67 -1 birch_planks","fill -3 65 -1 -1 67 -1 birch_planks"
    };}
    @Override void furnish(ServerPlayer p){
        place(p,"rosebow_swing",-6,65,1);
        place(p,"rosebow_urn",-4,65,1);
        place(p,"rosebow_frame",5,65,1);
        place(p,"rosebow_curtain",4,65,0);
        place(p,"rosebow_banner",2,67,0,Direction.SOUTH,180);
        place(p,"rosebow_hearts",-3,67,0,Direction.SOUTH,180);
        place(p,"rosebow_heart",-1,67,0,Direction.SOUTH,180);
        for(int x=-1;x<=1;x++)place(p,"rosebow_table",x,65,3);
        place(p,"rosebow_box",-1,66,3);place(p,"rosebow_votive",0,66,3);place(p,"rosebow_bowl",1,66,3);
        place(p,"rosebow_heart_chair",-2,65,3,Direction.UP,90);
        place(p,"rosebow_ribbon_chair",2,65,3,Direction.UP,-90);
        place(p,"rosebow_balloons",4,65,2);place(p,"rosebow_balloon_gift",-3,65,5);
        for(int i=0;i<4;i++)place(p,"rosebow_letter_"+"love".charAt(i),4+i,65,5);
        place(p,"rosebow_letter_v",-6,65,5);place(p,"rosebow_letter_l",-6,66,5);
        place(p,"rosebow_gift",5,66,5);place(p,"rosebow_camera",6,66,5);
        p.setItemInHand(HAND,net.minecraft.world.item.ItemStack.EMPTY);
    }
    @Override String[] views(){return new String[]{
        "party 5 70 23 168 16","arbor -3.2 65.5 6.9 158 7","lattice -9.2 65.8 4.2 239 10",
        "roses -3.6 66.9 4.8 178 30","photo 8.1 65.6 7.3 165 8","banquet -0.5 66.1 10.2 188 16",
        "cloth 1.5 65.3 7.5 166 11","gold -0.2 65.45 6 146 22","bow 3.4 65.2 5.6 157 20",
        "candles 0.3 65.7 6.1 178 22","letters 5.7 66 11.2 183 17","keepsake 7.5 66.1 7.7 156 30",
        "drops -1.5 66.3 5.3 180 -5","flags 3 66.3 4.5 180 -6","corner -3.2 65.6 8.2 140 18",
        "balloons -1.6 65.4 9.2 167 13"
    };}
    @Override void verify(ServerPlayer p){
        var l=p.level();
        sit(p,at(-6,67,1));sit(p,at(-5,65,1));sit(p,at(-2,66,3));sit(p,at(2,65,3));
        check(l.isEmptyBlock(at(6,65,1))&&l.isEmptyBlock(at(6,66,1)),"Frame must leave real clearance");
        check(l.getBlockState(at(4,65,0)).getCollisionShape(l,at(4,65,0)).isEmpty(),"Passable curtain");
        use(p,at(0,66,3));check(!l.getBlockState(at(0,66,3)).getValue(BlockStateProperties.LIT),"Extinguish votive");
        var left=at(-1,65,3);var right=at(1,65,3);
        check(l.getBlockState(left).getValue(BlockStateProperties.EAST)&&l.getBlockState(right).getValue(BlockStateProperties.WEST),"Joined hem");
        l.destroyBlock(at(0,65,3),false);
        check(!l.getBlockState(left).getValue(BlockStateProperties.EAST)&&!l.getBlockState(right).getValue(BlockStateProperties.WEST),"Reopen hem");
        l.destroyBlock(at(6,67,1),true);
        check(l.isEmptyBlock(at(5,65,1))&&drops(p,at(6,67,1),block("rosebow_frame").asItem())==1,"Single intact frame");
    }
}
