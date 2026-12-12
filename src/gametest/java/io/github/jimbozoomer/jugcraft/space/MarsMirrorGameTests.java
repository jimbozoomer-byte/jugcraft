package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.MirrorBasin.*;

public final class MarsMirrorGameTests {
    private static void use(ServerPlayer p,BlockPos at,ItemStack held){
        p.setItemInHand(InteractionHand.MAIN_HAND,held);
        p.gameMode.useItemOn(p,p.level(),held,InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }
    private static MirrorBeetle flyer(ServerLevel w,BlockPos at){
        return (MirrorBeetle)w.getEntity(MirrorBeetle.id(at));
    }
    private static void finish(GameTestHelper h,ServerLevel w,BlockPos at){
        var b=flyer(w,at);
        h.assertTrue(stage(w,at,AWAY) && b!=null,"Exactly one flight");
        boolean pollen=false,fruit=false;
        for(int i=0;i<480 && !b.isRemoved();i++){
            pollen|=b.cargo()==1;
            fruit|=b.cargo()==2;
            b.tick();
        }
        h.assertTrue(b.isRemoved() && pollen && fruit && stage(w,at,RIPE),"Reed, fig, home in order");
    }
    private static void pulse(ServerLevel w,BlockPos at){
        var state=w.getBlockState(at);
        ((MirrorBasin)state.getBlock()).tick(state,w,at,w.getRandom());
    }
    private static void place(ServerLevel w,BlockPos q){
        w.setBlockAndUpdate(q.below(),CHANNEL.defaultBlockState());
        w.setBlockAndUpdate(q.below().south(),GATE.defaultBlockState());
        w.setBlockAndUpdate(q.below(2).south(),Blocks.WATER.defaultBlockState());
        for(var at:new BlockPos[]{q.east(2),q.west(2)})w.setBlockAndUpdate(at.below(),Mars.CHALK.defaultBlockState());
        w.setBlockAndUpdate(q.east(2),REED.defaultBlockState().setValue(AGE,3));
        w.setBlockAndUpdate(q.west(2),CACTUS.defaultBlockState().setValue(AGE,3));
        w.setBlockAndUpdate(q,BASIN.defaultBlockState());
    }
    private static void clear(ServerLevel w,BlockPos q){
        if(flyer(w,q)!=null)flyer(w,q).discard();
        for(var pos:BlockPos.betweenClosed(q.offset(-2,-2,0),q.offset(2,1,1)))w.removeBlock(pos,false);
    }
    @GameTest public void homeNursery(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(BlockPos.ZERO).atY(224);
        var gate=q.below().south();
        var a=TestPlayers.survivor(h);
        var b=TestPlayers.survivor(h);
        try{
            place(w,q);
            for(var p:new ServerPlayer[]{a,b})p.teleportTo(q.getX()+.5,q.getY(),q.getZ()+1.5);
            use(a,q,new ItemStack(POD,2));
            use(b,q,new ItemStack(POD,2));
            h.assertTrue(stage(w,q,GRUB) && a.getMainHandItem().getCount()==1 && b.getMainHandItem().getCount()==2,
                    "Only one pod fits");
            use(a,q,new ItemStack(FIG,2));
            h.assertTrue(stage(w,q,MOLT) && a.getMainHandItem().getCount()==1,"Feed a young grub");
            pulse(w,q);
            h.assertTrue(stage(w,q,REST) && flyer(w,q)==null,"No dry starts");
            h.assertTrue(operate(a,gate) && stage(w,q,CHARGED),"Flood opens mirrors");
            var bar=q.west().above();
            w.setBlockAndUpdate(bar,Blocks.GLASS.defaultBlockState());
            h.assertTrue(operate(a,gate) && stage(w,q,CHARGED),"Glass interrupts the path");
            w.removeBlock(bar,false);
            pulse(w,q);
            var first=flyer(w,q);
            h.assertTrue(first!=null,"Fly after clearing path");
            for(int i=0;i<55;i++)first.tick();
            h.assertTrue(first.cargo()==1,"Picked up pollen");
            w.setBlockAndUpdate(q.west(2),CACTUS.defaultBlockState());
            first.tick();
            h.assertTrue(first.isRemoved() && stage(w,q,CHARGED),"Lost bloom refunds the trip");
            w.setBlockAndUpdate(q.west(2),CACTUS.defaultBlockState().setValue(AGE,3));
            pulse(w,q);
            finish(h,w,q);
            h.assertTrue(w.getBlockState(q).getAnalogOutputSignal(w,q,Direction.SOUTH)==15,"Ready comparator");
            h.assertTrue(w.getBlockState(q.west(2)).getValue(AGE)==3 && w.getBlockState(q.east(2)).getValue(AGE)==3,
                    "Both source plants remain intact");
            use(a,q,ItemStack.EMPTY);
            use(b,q,ItemStack.EMPTY);
            h.assertTrue(a.getInventory().countItem(FRUIT)==2 && b.getInventory().countItem(FRUIT)==0,"One fruit harvest");
            h.assertTrue(operate(a,gate) && operate(a,gate),"Second tide");
            finish(h,w,q);
            use(b,q,new ItemStack(GRAIN,2));
            MarsGameTests.touch(a,q);
            h.assertTrue(b.getMainHandItem().getCount()==1 && b.getInventory().countItem(POD)==1
                    && a.getInventory().countItem(FRUIT)==2 && stage(w,q,REST),"One new pod instead of fruit. Grain "+b.getMainHandItem()+" pods "+b.getInventory().countItem(POD)
                            +" fruit "+a.getInventory().countItem(FRUIT)+" dish "+w.getBlockState(q));
        }finally{clear(w,q);}
        h.succeed();
    }

    @GameTest public void movingAndInterruptions(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(BlockPos.ZERO).atY(239);
        try{
            place(w,q);
            for(int i=0;i<=RIPE;i++){
                var state=BASIN.defaultBlockState().setValue(STAGE,i);
                var drops=Block.getDrops(state,w,q,null);
                h.assertTrue(drops.size()==(i==EMPTY ? 1 : i==RIPE ? 3 : 2),"Correct drop count "+i);
                h.assertTrue(drops.stream().anyMatch(v->v.is(BASIN.asItem()) && v.getCount()==1),"Plain dish");
                h.assertTrue(i==EMPTY || drops.stream().anyMatch(v->v.is(POD) && v.getCount()==1),"Exactly one pod");
                if(i==RIPE)h.assertTrue(drops.stream().anyMatch(v->v.is(FRUIT) && v.getCount()==2),"Keep ripe fruit");
            }
            w.setBlockAndUpdate(q,BASIN.defaultBlockState().setValue(STAGE,AWAY));
            pulse(w,q);
            var flyer=flyer(w,q);
            h.assertTrue(flyer!=null,"Resume abandoned trip");
            w.removeBlock(q,false);
            h.assertTrue(flyer.isRemoved(),"Breaking dish cancels the flight");
            w.setBlockAndUpdate(q,BASIN.defaultBlockState().setValue(STAGE,AWAY));
            pulse(w,q);
            finish(h,w,q);
        }finally{clear(w,q);}
        h.succeed();
    }

    @GameTest(maxTicks=1400) public void fullClockMinuteAfterRewind(GameTestHelper h){
        var w=h.getLevel();
        var at=h.absolutePos(new BlockPos(0,9,0));
        var p=TestPlayers.survivor(h);
        w.setBlockAndUpdate(at,PortKeepsakes.CLOCK.defaultBlockState());
        p.setShiftKeyDown(true);
        MarsGameTests.touch(p,at);
        h.runAfterDelay(43,()->{
            MarsGameTests.touch(p,at);
            p.setShiftKeyDown(false);
            var m=(PortKeepsakes.Movement)w.getBlockEntity(at);
            h.assertTrue(m.start==w.getGameTime(),"Rewind between two scheduled beats");
        });
        for(int i=0;i<15;i++){
            int step=i;
            h.runAfterDelay(43+80*i+78,()->h.assertTrue(w.getBlockState(at).getValue(PortKeepsakes.HAND)==step,
                    "No premature advance at "+step));
            h.runAfterDelay(43+80*(i+1)+2,()->h.assertTrue(w.getBlockState(at).getValue(PortKeepsakes.HAND)==step+1,
                    "Four second step "+step));
        }
        h.runAfterDelay(1250,()->{
            var m=(PortKeepsakes.Movement)w.getBlockEntity(at);
            h.assertTrue(m.start<0,"Completed one full minute");
            w.removeBlock(at,false);
            h.succeed();
        });
    }

    @GameTest public void clockFollowsTheFurrow(GameTestHelper h){
        var w=h.getLevel();
        var q=h.absolutePos(BlockPos.ZERO).atY(251);
        var p=TestPlayers.survivor(h);
        var gate=q.below().south();
        var clock=PortKeepsakes.CLOCK;
        try{
            place(w,q);
            p.teleportTo(q.getX()+.5,q.getY(),q.getZ()+1.5);
            w.setBlockAndUpdate(q,clock.defaultBlockState());
            h.assertTrue(operate(p,gate),"First flood");
            var s=w.getBlockState(q);
            h.assertTrue(s.getValue(PortKeepsakes.TIDE)==2 && s.getAnalogOutputSignal(w,q,Direction.NORTH)==0,"Start at high water");
            var m=(PortKeepsakes.Movement)w.getBlockEntity(q);
            h.assertTrue(m!=null && m.start==w.getGameTime(),"Start tick recorded");
            // Advance the fixture's own dial, never the world's time.
            m.start=7;
            h.assertTrue(operate(p,gate),"New ebb");
            h.assertTrue(m.start==w.getGameTime() && w.getBlockState(q).getValue(PortKeepsakes.TIDE)==1,"Reset on ebb");
            var ship=q.east();
            w.setBlockAndUpdate(ship,PortKeepsakes.SHIP.defaultBlockState());
            MarsGameTests.touch(p,ship);
            h.assertTrue(w.getBlockState(ship).getValue(PortKeepsakes.NOTE)==1,"Miniature starts");
            p.setShiftKeyDown(true);
            MarsGameTests.touch(p,q);
            p.setShiftKeyDown(false);
            h.assertTrue(m.start==w.getGameTime(),"Wind manually");
        }finally{clear(w,q);}
        h.succeed();
    }
}
