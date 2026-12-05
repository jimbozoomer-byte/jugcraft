package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.train.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public class SweepingRailGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";

    @GameTest(structure=ROOM)
    public void everyArcIsContinuousAndReversible(GameTestHelper h) {
        var l=h.getLevel();
        BlockPos first=h.absolutePos(new BlockPos(17,3,18));
        for(int dx=-10;dx<=10;dx++)for(int dz=-10;dz<=10;dz++)l.setBlockAndUpdate(first.offset(dx,-1,dz),Blocks.STONE.defaultBlockState());
        for(Direction d:Direction.Plane.HORIZONTAL)for(boolean right:List.of(true,false))for(boolean large:List.of(true,false)) {
            var plan=RailBender.RAIL.layout(first,d,right,large);
            Direction out=right?d.getClockWise():d.getCounterClockWise();
            int n=large?9:5;
            var last=first.relative(d,n-1).relative(out,n-1);
            h.assertTrue(plan.size()==n*2-1&&plan.containsKey(last),"Footprint in "+d);
            plan.forEach(l::setBlockAndUpdate);
            l.setBlockAndUpdate(first.relative(d.getOpposite()),Blocks.RAIL.defaultBlockState());
            l.setBlockAndUpdate(last.relative(out),Blocks.RAIL.defaultBlockState());
            var start=TrackPoint.onRail(l,first,Vec3.atLowerCornerOf(d.getUnitVec3i()));
            var begin=new TrackPoint(first,start.from(),start.to(),0);
            double length=(n-.5)*Math.PI/2;
            Vec3 origin=begin.position(l);
            var end=begin.move(l,length+.5);
            h.assertTrue(!end.blocked()&&end.point().rail().equals(last.relative(out)),"Connect to the ordinary departure rail");
            var back=end.point().move(l,-length-1);
            h.assertTrue(!back.blocked()&&back.point().rail().equals(first.relative(d.getOpposite())),"Reverse through the approach");
            Vec3 center=origin.add(out.getStepX()*(n-.5),0,out.getStepZ()*(n-.5));
            for(int i=0;i<100;i++) {
                var at=begin.move(l,length*i/100).point();
                var radius=at.position(l).subtract(center);
                h.assertTrue(Math.abs(radius.length()-(n-.5))<1e-6,"Constant radius");
                h.assertTrue(Math.abs(radius.dot(at.heading(l)))<1e-6,"Tangent heading");
                h.assertTrue(at.reversed().position(l).distanceTo(at.position(l))<1e-6,"Reverse position");
                var s=l.getBlockState(at.rail());
                h.assertTrue(s.is(BlockTags.RAILS)&&s.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.COUNTERCLOCKWISE_90)==s,"Rail tag and rotation");
                h.assertTrue(s.mirror(Mirror.LEFT_RIGHT).mirror(Mirror.LEFT_RIGHT)==s,"Mirror round trip");
            }
            var gap=plan.keySet().stream().skip(n-1).findFirst().orElseThrow();
            l.removeBlock(gap,false);
            h.assertTrue(begin.move(l,length).blocked(),"Never cross a missing middle");
            l.setBlockAndUpdate(gap,Blocks.RAIL.defaultBlockState());
            h.assertTrue(begin.move(l,length).blocked(),"A mismatched rail cannot teleport a train sideways");
            l.removeBlock(first.relative(d.getOpposite()),false);
            l.removeBlock(last.relative(out),false);
            plan.keySet().forEach(pos->l.removeBlock(pos,false));
        }
        h.succeed();
    }

    @GameTest(structure=ROOM,maxTicks=480)
    public void coupledWagonRoundsBendAndBoards(GameTestHelper h) {
        var l=h.getLevel();
        var first=h.absolutePos(new BlockPos(10,2,17));
        var plan=RailBender.RAIL.layout(first,Direction.SOUTH,false,true);
        var stop=first.south(8).east(17);
        for(var p:plan.keySet())l.setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());
        plan.forEach(l::setBlockAndUpdate);
        for(int i=1;i<=14;i++)for(var pos:List.of(first.north(i),first.south(8).east(8+i))) {
            l.setBlockAndUpdate(pos.below(),pos.equals(stop)?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id("railway_station_bed")).defaultBlockState():Blocks.STONE.defaultBlockState());
            l.setBlockAndUpdate(pos,Blocks.RAIL.defaultBlockState());
        }
        var e=new Locomotive(JugcraftTrains.LOCOMOTIVE,l);
        var w=new CargoWagon(JugcraftTrains.CARGO_WAGON,l);
        e.place(TrackPoint.onRail(l,first.north(4),new Vec3(0,0,1)));
        w.place(TrackPoint.onRail(l,first.north(8),new Vec3(0,0,1)));
        l.addFreshEntity(e);l.addFreshEntity(w);
        h.assertTrue(e.couple(l,w),"Couple on approach");
        e.setFuel(4000);e.setNotch(3);
        h.succeedWhen(()->{
            h.assertTrue(e.track()!=null&&e.track().rail().equals(stop)&&e.speed()==0&&Math.abs(e.track().t()-.5)<1e-5,
                    "Brake on the station center after the bend");
            h.assertTrue(w.track()!=null&&e.getUUID().equals(w.coupledTo()),"Keep the wagon on the train");
            var behind=e.track().move(l,-(Locomotive.LENGTH/2+TrainCar.COUPLING_GAP+CargoWagon.LENGTH/2));
            h.assertTrue(behind.point().position(l).distanceTo(w.track().position(l))<.01,"Maintain spacing along the track");
        });
    }

    @GameTest(structure=ROOM)
    public void placementChargesOnlyForSafeNewCells(GameTestHelper h) {
        var l=h.getLevel();
        var p=TestPlayers.survivor(h);
        var first=h.absolutePos(new BlockPos(13,2,12));
        var request=new RailBender.Lay(first,Direction.SOUTH,false,false);
        var plan=RailBender.RAIL.layout(first,Direction.SOUTH,false,false);
        for(var pos:plan.keySet())l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        p.setPos(Vec3.atBottomCenterOf(first.north()));
        p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(first.below()).add(0,.49,0));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(JugcraftTrains.BENDER));
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.RAIL,8));
        RailBender.lay(p,request);
        h.assertTrue(l.getBlockState(first).isAir()&&RailBender.rails(p)==8,"No partial purchase");
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.RAIL,10));
        var end=first.south(4).east(4);
        l.setBlockAndUpdate(end,Blocks.BARREL.defaultBlockState());
        RailBender.lay(p,request);
        h.assertTrue(l.getBlockState(end).is(Blocks.BARREL)&&l.getBlockState(first).isAir()&&RailBender.rails(p)==10,"Protect occupied end");
        l.removeBlock(end,false);
        l.removeBlock(end.below(),false);
        RailBender.lay(p,request);
        h.assertTrue(l.getBlockState(first).isAir()&&RailBender.rails(p)==10,"Missing support");
        l.setBlockAndUpdate(end.below(),Blocks.STONE.defaultBlockState());
        String result=RailBender.lay(p,request);
        h.assertTrue(RailBender.rails(p)==1,"Pay for nine rails. "+result);
        plan.forEach((pos,state)->h.assertTrue(l.getBlockState(pos)==state,"Exact piece "+pos));
        var drops=Block.getDrops(l.getBlockState(end),l,end,null);
        h.assertTrue(drops.size()==1&&drops.getFirst().is(Items.RAIL)&&drops.getFirst().getCount()==1,"One ordinary rail back");
        l.removeBlock(end,false);
        p.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atBottomCenterOf(first).add(0,.05,0));
        result=RailBender.lay(p,request);
        h.assertTrue(l.getBlockState(end)==plan.get(end)&&RailBender.rails(p)==0,"Repair just the gap. "+result);
        h.succeed();
    }
}
