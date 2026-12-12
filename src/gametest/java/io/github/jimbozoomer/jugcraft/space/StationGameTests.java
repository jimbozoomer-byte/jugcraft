package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

public final class StationGameTests {
    private static void cabin(ServerLevel w,BlockPos o,int width,int depth) {
        for (int x=0;x<=width+1;x++) for (int z=0;z<=depth+1;z++) for (int y=0;y<=3;y++) {
            var state=y==0 || y==3 || x==0 || x==width+1 || z==0 || z==depth+1
                    ? HULL.defaultBlockState() : Blocks.AIR.defaultBlockState();
            w.setBlockAndUpdate(o.offset(x,y,z),state);
        }
    }
    private static void clear(ServerLevel w,BlockPos o,int width,int depth) {
        for (var pos : BlockPos.betweenClosed(o,o.offset(width+1,3,depth+1))) w.removeBlock(pos,false);
    }
    private static LifeSupport.Unit machine(ServerLevel w,BlockPos at,Direction face) {
        w.setBlockAndUpdate(at,Station.SUPPORT.defaultBlockState().setValue(LifeSupport.FACE,face));
        return (LifeSupport.Unit)w.getBlockEntity(at);
    }
    private static void step(ServerLevel w,Atmosphere gas,LifeSupport.Unit... units) {
        for (var unit : units) gas.queue(unit);
        gas.step(w);
    }
    private static int count(Atmosphere gas,BlockPos o,int width,int depth) {
        int sum=0;
        for (var p : BlockPos.betweenClosed(o,o.offset(width+1,3,depth+1))) sum+=gas.amount(p);
        return sum;
    }

    @GameTest
    public void pressureInstrumentReadsTheIntakeAndGratesPassAir(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; }
        var o=new BlockPos(488,150,488);
        w.getChunkAt(o);
        var gas=Atmosphere.of(w);
        var dial=o.offset(1,2,0);
        var window=o.offset(2,2,0);
        var gauge=StationFittings.GAUGE.defaultBlockState();
        try {
            cabin(w,o,2,2);
            var u=machine(w,o.offset(0,1,1),Direction.EAST);
            u.water.fill(Fluids.WATER,1000);
            u.power.setAmount(24000);
            w.setBlockAndUpdate(window,StationFittings.PORTHOLE.defaultBlockState());
            w.setBlockAndUpdate(dial,gauge);
            for (int i=1;i<=7;i++) {
                step(w,gas,u);
                w.getBlockState(dial).tick(w,dial,w.getRandom());
                int expected=i<3 ? 0 : i<5 ? 5 : i<6 ? 10 : 15;
                h.assertTrue(w.getBlockState(dial).getAnalogOutputSignal(w,dial,Direction.NORTH)==expected,
                        "Pressure band and comparator at "+u.air+"/800");
            }
            h.assertTrue(u.air==800,"Porthole seals");
            w.setBlockAndUpdate(dial,gauge.setValue(StationFittings.FACE,Direction.SOUTH));
            w.getBlockState(dial).tick(w,dial,w.getRandom());
            h.assertTrue(w.getBlockState(dial).getValue(StationFittings.LEVEL)==0,"Outside intake cannot read indoor pressure");
            w.setBlockAndUpdate(dial,gauge);
            w.setBlockAndUpdate(window,StationFittings.GRATE.defaultBlockState());
            step(w,gas,u);
            w.getBlockState(dial).tick(w,dial,w.getRandom());
            h.assertTrue(u.seal==Atmosphere.Seal.BREACH && gas.amount(dial.south())==0 &&
                    w.getBlockState(dial).getValue(StationFittings.LEVEL)==0,"Walkable grating vents the room");
        } finally { clear(w,o,2,2); }
        h.succeed();
    }

    @GameTest
    public void baySignsCycleAndRotate(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var at=h.absolutePos(BlockPos.ZERO).atY(203);
        p.snapTo(Vec3.atCenterOf(at.south()),180,10);
        var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.SOUTH,at,false);
        try {
            w.setBlockAndUpdate(at,StationFittings.SIGN.defaultBlockState());
            p.setShiftKeyDown(true);
            w.getBlockState(at).useWithoutItem(w,p,hit);
            var rotated=w.getBlockState(at).rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
            h.assertTrue(rotated.getValue(StationFittings.MARK)==15 &&
                    rotated.getValue(StationFittings.FACE)==Direction.EAST,"Backwards wraps. Rotation preserves sign");
            p.setShiftKeyDown(false);
            w.getBlockState(at).useWithoutItem(w,p,hit);
            h.assertTrue(w.getBlockState(at).getValue(StationFittings.MARK)==0,"Forward wraps");
        } finally { w.removeBlock(at,false); }
        h.succeed();
    }

    @GameTest
    public void pressureFollowsConnectedRoomsAndPaidInputs(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var o=h.absolutePos(BlockPos.ZERO).atY(190);
        var gas=new Atmosphere();
        cabin(w,o,5,3);
        try {
            var u=machine(w,o.offset(0,1,2),Direction.EAST);
            var power=EnergyStorage.SIDED.find(w,u.getBlockPos(),Direction.WEST);
            var water=FluidStorage.SIDED.find(w,u.getBlockPos(),Direction.WEST);
            h.assertTrue(power!=null && water!=null,"Real cable and pipe endpoints");
            try (var tx=Transaction.openOuter()) {
                power.insert(500,tx);
                water.insert(FluidVariant.of(Fluids.WATER),FluidConstants.BUCKET,tx);
            }
            h.assertTrue(power.getAmount()==0 && u.water.amount==0,"Canceled input transfers leave no supplies");
            try (var tx=Transaction.openOuter()) {
                h.assertTrue(water.insert(FluidVariant.of(Fluids.LAVA),100,tx)==0,"Reject non-water inputs");
                water.insert(FluidVariant.of(Fluids.WATER),FluidConstants.BUCKET,tx);
                tx.commit();
            }
            step(w,gas,u);
            h.assertTrue(u.seal==Atmosphere.Seal.CLOSED && u.volume==30 && u.air==0,"Water without electricity makes no air");
            try (var tx=Transaction.openOuter()) {
                power.insert(512,tx);
                tx.commit();
            }
            step(w,gas,u);
            h.assertTrue(u.air==120 && u.water.millibuckets()==988 && power.getAmount()==224,"Exact conversion");
            u.power.setAmount(24000);
            var v=machine(w,o.offset(6,1,2),Direction.WEST);
            v.power.setAmount(24000);
            v.water.fill(Fluids.WATER,1000);
            step(w,gas,u,v);
            h.assertTrue(u.air==360 && v.air==360 && u.made==240,"Two producers share one volume");
            for (int i=0;i<14;i++) step(w,gas,u,v);
            h.assertTrue(u.air==3000 && u.draw==0 && v.draw==0,"Idle when full");
            var restored=Atmosphere.decode(gas.encode());
            h.assertTrue(count(restored,o,5,3)==3000,"Exact saved pressure");
            gas=restored;
            h.assertTrue(!gas.withdraw(w,u.outlet(),1801) && gas.withdraw(w,u.outlet(),1800),"Reserve cannot take a room below 40 percent");
            h.assertTrue(count(gas,o,5,3)==1200,"Withdrawal conserved across all cells");
            for (int i=0;i<10;i++) step(w,gas,u,v);
            u.power.setAmount(0); v.power.setAmount(0);
            p.snapTo(Vec3.atBottomCenterOf(o.offset(1,1,1)),0,0);
            step(w,gas,u,v);
            h.assertTrue(gas.safe(p) && u.air==2998 && u.demand==2,"One actual occupant consumes reserve without power");
            for (var pos : BlockPos.betweenClosed(o.offset(3,1,1),o.offset(3,2,3)))
                w.setBlockAndUpdate(pos,WINDOW.defaultBlockState());
            step(w,gas,u,v);
            h.assertTrue(u.volume==12 && v.volume==12 && u.air+v.air<=2400,"A divider cannot copy pressure");
            var hole=o.offset(5,3,2);
            w.removeBlock(hole,false);
            step(w,gas,u,v);
            h.assertTrue(v.seal==Atmosphere.Seal.BREACH && hole.equals(v.opening) && gas.amount(v.outlet())==0,"Vent the breached bay");
            h.assertTrue(gas.safe(p) && u.air>1100,"Intact bay stays habitable");
            w.setBlockAndUpdate(hole,Blocks.STONE.defaultBlockState());
            w.removeBlock(o.offset(3,1,2),false);
            int before=count(gas,o,5,3);
            step(w,gas,u,v);
            h.assertTrue(u.volume==25 && u.air==v.air && u.air<=before,"Rejoined rooms equalize without free air");
            w.removeBlock(u.getBlockPos(),false);
            step(w,gas,v);
            h.assertTrue(!gas.safe(p) && gas.amount(v.outlet())==0,"Removing a hull-mounted producer vents the connected space");
        } finally { clear(w,o,5,3); }
        h.succeed();
    }

    private static void door(ServerLevel w,BlockPos pos,Direction face) {
        var s=Station.HATCH.defaultBlockState().setValue(PressureDoor.FACING,face);
        w.setBlockAndUpdate(pos,s);
        Station.HATCH.setPlacedBy(w,pos,s,null,new ItemStack(Station.HATCH));
    }
    private static void press(ServerLevel w,ServerPlayer p,BlockPos pos) {
        ((PressureDoor)Station.HATCH).useWithoutItem(w.getBlockState(pos),w,pos,p,
                new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
    }
    private static void finish(ServerLevel w,BlockPos pos) {
        ((PressureDoor.Bellows)w.getBlockEntity(pos)).opensAt=w.getGameTime();
        ((PressureDoor)Station.HATCH).tick(w.getBlockState(pos),w,pos,w.getRandom());
    }
    private static boolean open(ServerLevel w,BlockPos pos) { return w.getBlockState(pos).getValue(PressureDoor.OPEN); }

    @GameTest
    public void airlockRecoversPaidGasWithoutDuplicatingIt(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; } // Vanilla flat test preset omits custom dimensions.
        var p=TestPlayers.survivor(h);
        var o=new BlockPos(33,106,33);
        var gas=Atmosphere.of(w);
        cabin(w,o,5,1);
        try {
            BlockPos in=o.offset(3,1,1),out=o.offset(6,1,1);
            var unit=machine(w,o.offset(0,1,1),Direction.EAST);
            door(w,in,Direction.EAST);
            door(w,out,Direction.WEST);
            var inner=(PressureDoor.Bellows)w.getBlockEntity(in);
            var outer=(PressureDoor.Bellows)w.getBlockEntity(out);
            unit.water.fill(Fluids.WATER,100);
            unit.power.setAmount(2400);
            press(w,p,in); finish(w,in);
            for (int i=0;i<10;i++) step(w,gas,unit);
            h.assertTrue(count(gas,o,5,1)==1000 && unit.power.getAmount()==0,"Paid for the entire open cabin");
            press(w,p,out); finish(w,out);
            h.assertTrue(open(w,out) && !open(w,in) && outer.stored==400 && inner.stored==200,
                    "Save chamber gas and displace the closing inner door");
            h.assertTrue(count(gas,o,5,1)==400,"Outside open, main cabin still sealed");
            for (int i=0;i<4;i++) {
                press(w,p,in); finish(w,in);
                step(w,gas,unit);
                h.assertTrue(open(w,in) && !open(w,out) && gas.amount(in)>0,"Reenter through the interior door");
                h.assertTrue(count(gas,o,5,1)+outer.stored+inner.stored==1000,"Recovery never creates or loses paid air");
                press(w,p,out); finish(w,out);
                step(w,gas,unit);
                h.assertTrue(count(gas,o,5,1)+outer.stored+inner.stored==1000,"Opening onto vacuum preserves a small lock reserve");
            }
            // Knock out the inner wall. A lone outside door must vent the whole cabin.
            press(w,p,out);
            w.removeBlock(in,false);
            press(w,p,out); finish(w,out);
            h.assertTrue(open(w,out) && count(gas,o,5,1)==0,"Single opening vents across an empty chamber before the next survey. Open "+open(w,out)+" remaining "+count(gas,o,5,1));
            System.out.println("Verified paid airlock recovery in orbit");
        } finally { clear(w,o,5,1); }
        h.succeed();
    }

    @GameTest
    public void oppositeRequestsAndOccupiedDoorwaysFailClosed(GameTestHelper h) {
        var w=h.getLevel();
        var p=TestPlayers.survivor(h);
        var o=h.absolutePos(BlockPos.ZERO).atY(200);
        cabin(w,o,5,1);
        try {
            BlockPos in=o.offset(3,1,1), out=o.offset(6,1,1);
            door(w,in,Direction.EAST);
            door(w,out,Direction.WEST);
            p.snapTo(Vec3.atBottomCenterOf(in.east()),0,0);
            press(w,p,in.above()); press(w,p,out);
            h.assertTrue(w.getBlockState(in).getValue(PressureDoor.CYCLING) && !w.getBlockState(out).getValue(PressureDoor.CYCLING),
                    "One request wins when both sides press");
            finish(w,in);
            h.assertTrue(open(w,in) && open(w,in.above()) && !open(w,out),"Both halves slide together");
            p.snapTo(Vec3.atBottomCenterOf(in),0,0);
            press(w,p,out);
            h.assertTrue(open(w,in) && !open(w,out),"Never close on an occupant");
            p.snapTo(Vec3.atBottomCenterOf(in.east()),0,0);
            press(w,p,out);
            h.assertTrue(!open(w,in) && !open(w,out),"Close peer before cycling");
            press(w,p,out); finish(w,out);
            h.assertTrue(!open(w,out),"Cancel from inside");
            press(w,p,out);
            w.removeBlock(in.above(),false);
            finish(w,out);
            h.assertTrue(!open(w,out),"Missing partner cancels a pending cycle");
            var drops=net.minecraft.world.level.block.Block.getDrops(w.getBlockState(out.above()),w,out.above(),w.getBlockEntity(out.above()));
            h.assertTrue(drops.isEmpty(),"Upper half cannot duplicate the door");
            h.assertTrue(net.minecraft.world.level.block.Block.getDrops(w.getBlockState(out),w,out,w.getBlockEntity(out)).size()==1,
                    "Lower half returns exactly one door");
        } finally { clear(w,o,5,1); }
        h.succeed();
    }
}
