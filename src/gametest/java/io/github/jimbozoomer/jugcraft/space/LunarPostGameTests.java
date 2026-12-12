package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import static io.github.jimbozoomer.jugcraft.space.WillowPost.*;
import static io.github.jimbozoomer.jugcraft.space.PostFixture.*;

public final class LunarPostGameTests {
    @GameTest public void generatedSlipHasBothBanks(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        var c=LunarDistricts.of(w).site(w.getSeed(),4,0).center();
        BlockPos a=c.offset(BellmarketPlan.SHED), b=c.offset(BellmarketPlan.QUAY);
        w.getChunkAt(a);
        var left=locker(w,a);
        var right=locker(w,b);
        var there=PostBoat.find(w,left);
        var back=PostBoat.find(w,right);
        h.assertTrue(there!=null && there.end()==right && back!=null && back.end()==left,"Round trip");
        h.assertTrue(there.points().stream().anyMatch(p->!w.isEmptyBlock(p.above())),"Route goes under bridge");
        h.assertTrue(w.getBlockState(c.offset(16,2,0)).is(SIGN),"Painted boat marks the entrance");
        h.succeed();
    }

    @GameTest public void aBrokenLockerReturnsExactlyOneNamedParcel(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(new BlockPos(0,12,0));
        var player=TestPlayers.survivor(h);
        player.teleportTo(w,q.getX()+.5,q.getY(),q.getZ()+1.5,Set.of(),180,0,true);
        w.setBlockAndUpdate(q,POST.defaultBlockState());
        pack(player,q);
        h.assertTrue(w.getBlockState(q).getValue(MAIL)==1,"Packed signal");
        h.assertTrue(PostBoat.find(w,locker(w,q))==null,"No connected water");
        w.destroyBlock(q,true);
        var parcels=w.getEntitiesOfClass(ItemEntity.class,new AABB(q).inflate(2),
                e->e.getItem().is(LunarTimber.PEAR.harvest));
        h.assertTrue(parcels.size()==1 && ItemStack.matches(parcels.getFirst().getItem(),fruit()),"Exact contents survive removal");
        h.succeed();
    }

    @GameTest public void rangeBusyBankAndObstruction(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(new BlockPos(0,23,0));
        // A serpentine lane fits inside a single test arena.
        var lane=new java.util.ArrayList<BlockPos>();
        for(int row=0;row<5;row++){
            for(int x=0;x<10;x++)lane.add(q.offset(row%2==0 ? x : 9-x,0,2*row));
            if(row<4)lane.add(lane.getLast().south());
        }
        var a=q.north().above();
        var far=lane.get(49).south().above();
        var limit=lane.get(48).south().above();
        var near=lane.get(4).north().above();
        try{
            for(var p:lane)w.setBlock(p,Blocks.WATER.defaultBlockState(),2);
            for(var p:new BlockPos[]{a,far})w.setBlock(p,POST.defaultBlockState(),2);
            var start=locker(w,a);
            h.assertTrue(PostBoat.find(w,start)==null,"49 steps too far");
            w.setBlock(limit,POST.defaultBlockState(),2);
            h.assertTrue(PostBoat.find(w,start).points().size()==49,"Inclusive 48 steps");
            w.setBlock(near,POST.defaultBlockState(),2);
            locker(w,near).stack=fruit();
            h.assertTrue(PostBoat.find(w,start).end()==locker(w,near),"Busy does not silently redirect");
            w.setBlock(lane.get(2),Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
            h.assertTrue(PostBoat.find(w,start)==null,"Cannot cross land");
        }finally{
            for(var p:new BlockPos[]{a,far,limit,near})w.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            for(var p:lane)w.setBlock(p,Blocks.AIR.defaultBlockState(),2);
        }
        h.succeed();
    }

    @GameTest public void groveTrimFollowsItsSupport(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(new BlockPos(0,19,0));
        w.setBlockAndUpdate(q,LunarTimber.WILLOW.leaves.defaultBlockState());
        w.setBlockAndUpdate(q.below(),GroveTrim.FRINGE.defaultBlockState());
        h.assertTrue(w.getBlockState(q.below()).canSurvive(w,q.below()),"Hang from native leaves");
        w.removeBlock(q,false);
        h.assertTrue(w.isEmptyBlock(q.below()),"Fringe released");
        w.setBlockAndUpdate(q,GroveTrim.AMBER.defaultBlockState());
        w.setBlockAndUpdate(q.above(),GroveTrim.PETALS.defaultBlockState());
        h.assertTrue(w.getBlockState(q.above()).canSurvive(w,q.above()),"Petals sit on stone");
        w.removeBlock(q,false);
        h.assertTrue(w.isEmptyBlock(q.above()),"Petals released");
        h.succeed();
    }
}
