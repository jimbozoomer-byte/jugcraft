package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.LADDER;

public final class GripfeltGameTests {
    private static void place(ServerPlayer p,BlockPos at,Direction face){
        var hit=new BlockHitResult(Vec3.atCenterOf(at),face,at,false);
        p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
    }

    @GameTest public void lowerOneRungAtATimeFromTheLedge(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var at=h.absolutePos(new BlockPos(2,2,2)).atY(141);
        var rock=at.south();
        p.snapTo(Vec3.atBottomCenterOf(at.north(2)),0,10);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(LADDER,32));
        try{
            w.setBlockAndUpdate(rock,DriftBelt.BRECCIA.defaultBlockState());
            for(int i=0;i<=24;i++){
                place(p,i==0?rock:at,Direction.NORTH);
                var state=w.getBlockState(at.below(i));
                h.assertTrue(state.is(LADDER) && state.is(BlockTags.CLIMBABLE)
                        && state.getValue(LadderBlock.FACING)==Direction.NORTH,"Rung "+i+" follows its anchor");
                h.assertTrue(p.getMainHandItem().getCount()==31-i,"One paid length per use");
            }
            place(p,at,Direction.NORTH);
            h.assertTrue(w.isEmptyBlock(at.below(25)) && p.getMainHandItem().getCount()==7,"Unroll limit");
            w.setBlockAndUpdate(rock,Blocks.AIR.defaultBlockState());
            for(int i=0;i<=24;i++)h.assertTrue(w.isEmptyBlock(at.below(i)),"No floating length at "+i);
        }finally{
            w.setBlockAndUpdate(rock,Blocks.AIR.defaultBlockState());
            for(int i=0;i<=25;i++)w.setBlockAndUpdate(at.below(i),Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    @GameTest public void hangFromCeilingAndRespectObstructions(GameTestHelper h){
        var p=TestPlayers.survivor(h);
        var w=p.level();
        var at=h.absolutePos(new BlockPos(2,2,2)).atY(158);
        p.snapTo(Vec3.atBottomCenterOf(at.north(2)),0,0);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(LADDER,4));
        try{
            w.setBlockAndUpdate(at.above(),DriftBelt.BRINE.defaultBlockState());
            w.setBlockAndUpdate(at.below(),Blocks.CHEST.defaultBlockState());
            place(p,at.above(),Direction.DOWN);
            h.assertTrue(w.getBlockState(at).is(LADDER),"Hang from brine ice");
            place(p,at,Direction.NORTH);
            h.assertTrue(w.getBlockState(at.below()).is(Blocks.CHEST) && p.getMainHandItem().getCount()==3
                    && w.isEmptyBlock(at.below(2)),"Never replace or skip a container");
            w.setBlockAndUpdate(at.below(),Blocks.AIR.defaultBlockState());
            place(p,at,Direction.NORTH);
            h.assertTrue(w.getBlockState(at.below()).is(LADDER) && p.getMainHandItem().getCount()==2,"Clear path");
        }finally{
            for(int i=-1;i<=2;i++)w.setBlockAndUpdate(at.below(i),Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }
}
