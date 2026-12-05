package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;

public final class UtilityGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(6,4,7);
    private static final long B=FluidConstants.BUCKET;
    private static final FluidVariant WATER=FluidVariant.of(Fluids.WATER);
    static FluidTankBlockEntity tank(GameTestHelper h,BlockPos at,FluidVariant fluid,long amount) {
        h.setBlock(at,JugcraftFluids.GLASS_TANK);
        var t=h.getBlockEntity(at,FluidTankBlockEntity.class);
        fill(t,fluid,amount);
        return t;
    }
    static void fill(FluidTankBlockEntity t,FluidVariant fluid,long amount) {
        if(amount==0)return;
        try(var tx=Transaction.openOuter()) {
            if(t.storage.insert(fluid,amount,tx)!=amount)throw new AssertionError("Fill failed");
            tx.commit();
        }
    }
    private static ElectricPumpBlockEntity pump(GameTestHelper h) {
        h.setBlock(P,JugcraftFluids.ELECTRIC_PUMP);
        var m=h.getBlockEntity(P,ElectricPumpBlockEntity.class);
        m.energy().setAmount(4000);
        return m;
    }
    @GameTest(structure=ROOM,maxTicks=50)
    public void motorAndLegacyDefaults(GameTestHelper h) {
        var m=pump(h);
        m.configure(new PumpControl(PumpControl.Mode.STOP,true,0));
        var access=h.getLevel().registryAccess();
        var tag=m.saveWithoutMetadata(access);
        for(String key:List.of("pump_mode","drain_only","auto_outlets"))tag.remove(key);
        m.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,access,tag));
        h.assertTrue(m.control().equals(PumpControl.DEFAULT),"Old installation remains open");
        tank(h,P.below(),WATER,B/10);
        var lit=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        h.runAfterDelay(4,()->{
            h.assertTrue(m.getBlockState().getValue(lit),"One stroke starts the rotor");
            h.assertTrue(m.bufferedDrops()==B/10,"Source exhausted");
        });
        h.runAfterDelay(22,()->{
            h.assertFalse(m.getBlockState().getValue(lit),"Idle motor settles");
            h.assertTrue(m.energy().getAmount()==3992,"No charge while coasting");
            h.succeed();
        });
    }

    @GameTest(structure=ROOM,maxTicks=60)
    public void routeDrainAndReload(GameTestHelper h) {
        var viewer=TestPlayers.survivor(h);
        var source=tank(h,P.below(),WATER,2*B);
        var target=tank(h,P.above(),WATER,0);
        var east=tank(h,P.east(),WATER,0);
        var m=pump(h);
        h.assertTrue(m.control().equals(PumpControl.DEFAULT),"Existing default");
        var c=new PumpControl(PumpControl.Mode.HIGH,false,0);
        m.configure(c);
        h.runAfterDelay(4,()->{
            h.assertTrue(source.storage.amount==2*B && m.energy().getAmount()==4000,"Unpowered redstone gate stays idle");
            h.setBlock(P.west(),Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(10,()->{
            long held=m.bufferedDrops();
            h.assertTrue(held>0 && held<B && held+source.storage.amount==2*B,"Closed outlets retain intake");
            h.assertTrue(target.storage.amount==0 && east.storage.amount==0,"No accidental outlet");
            var next=c.change(PumpControl.intake(true)).change(PumpControl.outlet(Direction.EAST,true));
            h.assertTrue(next.change(PumpControl.outlet(Direction.EAST,true)).equals(next),"Duplicate request is idempotent");
            m.configure(next);
            var access=h.getLevel().registryAccess();
            var saved=m.saveWithoutMetadata(access);
            m.configure(PumpControl.DEFAULT);
            m.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,access,saved));
            h.assertTrue(m.control().equals(next) && m.bufferedDrops()==held,"Reload preserves valves and fluid");
            m.energy().setAmount(0);
            h.runAfterDelay(2,()->{
                h.assertTrue(m.bufferedDrops()==held,"No charge, no push");
                m.energy().setAmount(4000);
            });
            h.runAfterDelay(13,()->{
                h.assertTrue(m.bufferedDrops()==0 && east.storage.amount==held && target.storage.amount==0
                        && source.storage.amount+held==2*B,"Only the selected outlet drains, with exact conservation");
                h.assertTrue(m.energy().getAmount()==4000-held*10/B*8,"Only productive strokes spend charge");
                h.assertTrue(LineSurvey.read(viewer,h.absolutePos(P),Direction.EAST,1).state().getString().equals("Drained"),"Drained status");
                m.configure(new PumpControl(PumpControl.Mode.LOW,false,62));
                h.assertFalse(m.running(h.getLevel()),"Inverted mode holds on high signal");
                h.setBlock(P.west(),Blocks.AIR);
                h.assertTrue(m.running(h.getLevel()),"Inverted mode resumes");
                m.configure(new PumpControl(PumpControl.Mode.STOP,false,62));
                h.assertFalse(m.running(h.getLevel()),"Manual stop");
                h.succeed();
            });
        });
    }
    @GameTest(structure=ROOM)
    public void traceBranchWithoutMovingWater(GameTestHelper h) {
        var v=TestPlayers.survivor(h);
        var start=h.absolutePos(P);
        var pump=pump(h);
        tank(h,P.below(),WATER,B);
        pump.configure(new PumpControl(PumpControl.Mode.ALWAYS,false,0));
        h.runAfterDelay(14,()->{
            h.assertTrue(pump.bufferedDrops()==B,"One bucket held");
            h.setBlock(P.east(),JugcraftFluids.BRONZE_FLUID_PIPE);
            h.setBlock(P.east(2),JugcraftFluids.STEEL_FLUID_PIPE);
            h.setBlock(P.east().north(),JugcraftFluids.STEEL_FLUID_PIPE);
            h.setBlock(P.east(2).north(),JugcraftFluids.STEEL_FLUID_PIPE);
            var full=tank(h,P.east(3),WATER,0);
            fill(full,WATER,full.storage.getCapacity());
            var clear=tank(h,P.east().north(2),WATER,0);
            var wrong=tank(h,P.east(2).south(),FluidVariant.of(Fluids.LAVA),B);
            var shut=PipeWalk.read(v,start,Direction.EAST,12);
            h.assertTrue(shut.ends().getFirst().steps().isEmpty(),"Manual cutoff ends at source");
            pump.configure(new PumpControl(PumpControl.Mode.STOP,true,62));
            var r=PipeWalk.read(v,start,Direction.EAST,12);
            h.assertTrue(r.ends().size()==3,"Loop terminates and reports three destinations "+r);
            for(var e:r.ends()) {
                var at=e.last(start);
                h.assertTrue(at.equals(clear.getBlockPos())?e.state()==PipeWalk.State.SPACE:
                        e.state()==PipeWalk.State.STOP && (at.equals(full.getBlockPos())?e.detail().contains("Full"):
                                at.equals(wrong.getBlockPos()) && e.detail().contains("lava")),"Correct path and diagnosis "+e);
            }
            var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
            try {
                PipeWalk.Report.CODEC.encode(buf,r);
                h.assertTrue(buf.readableBytes()<1024 && PipeWalk.Report.CODEC.decode(buf).equals(r),"Bounded report round trip");
            } finally {buf.release();}
            h.assertTrue(pump.bufferedDrops()==B && clear.storage.amount==0 && wrong.storage.amount==B,"No speculative transfer");
            var extra=tank(h,P.east(3).above(),WATER,0);
            var joined=PipeWalk.read(v,start,Direction.EAST,12);
            h.assertTrue(joined.ends().stream().filter(e->e.state()==PipeWalk.State.SPACE).count()==2,"New room on the far bank");
            var hidden=TankGroup.inspect(h.getLevel(),full.getBlockPos(),p->!p.equals(extra.getBlockPos()));
            h.assertTrue(!hidden.complete() && hidden.cells().equals(List.of(full)),"Hidden tank cannot contribute or certify a reading");
            h.succeed();
        });
    }

    @GameTest(structure=ROOM)
    public void traceFilterAndValve(GameTestHelper h) {
        var v=TestPlayers.survivor(h);
        var pos=h.absolutePos(P);
        h.setBlock(P,JugcraftFluids.STEEL_FLUID_PIPE);
        h.setBlock(P.east(),JugcraftFluids.FLUID_FILTER);
        tank(h,P.east(2),WATER,0);
        var unset=PipeWalk.read(v,pos,Direction.EAST,1).ends().getFirst();
        h.assertTrue(unset.state()==PipeWalk.State.STOP && unset.last(pos).equals(pos.east()),"Point to the filter");
        h.getBlockEntity(P.east(),FluidFilterBlockEntity.class).setFilter(WATER);
        h.assertTrue(PipeWalk.read(v,pos,Direction.EAST,1).ends().getFirst().state()==PipeWalk.State.SPACE,"Filter gives product");
        h.setBlock(P.east(),JugcraftFluids.FLUID_VALVE);
        h.setBlock(P.east().above(),Blocks.REDSTONE_BLOCK);
        var closed=PipeWalk.read(v,pos,Direction.EAST,1).ends().getFirst();
        h.assertTrue(closed.state()==PipeWalk.State.STOP && closed.last(pos).equals(pos.east()),"Closed valve blocks the route");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void diagnoseRealOutlet(GameTestHelper h) {
        var v=TestPlayers.survivor(h);
        var pos=h.absolutePos(P);
        tank(h,P.below(),WATER,B);
        var t=tank(h,P.above(),WATER,0);
        fill(t,WATER,t.storage.getCapacity());
        var m=pump(h);
        h.runAfterDelay(14,()->{
            var full=LineSurvey.read(v,pos,Direction.UP,1);
            h.assertTrue(full.state().getString().contains("full") && full.remedy().getString().contains("above"),"Locate full tank");
            h.assertTrue(m.bufferedDrops()==B,"No spill");
            h.setBlock(P.above(),Blocks.AIR);
            tank(h,P.above(),FluidVariant.of(Fluids.LAVA),B);
            var wrong=LineSurvey.read(v,pos,Direction.UP,1);
            h.assertTrue(wrong.remedy().getString().contains("Lava"),"Identify wrong liquid");
            m.configure(new PumpControl(PumpControl.Mode.STOP,false,0));
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(m.fluidFor(Direction.WEST).extract(WATER,B,tx)==B,"Independent pull works when stopped");
            }
            h.assertTrue(m.bufferedDrops()==B,"Rolled back pull retained");
            h.succeed();
        });
    }
    @GameTest(structure=ROOM)
    public void bankSplitAndVisibility(GameTestHelper h) {
        var viewer=TestPlayers.survivor(h);
        var a=h.absolutePos(P);
        tank(h,P,WATER,B);
        tank(h,P.above(),WATER,0);
        tank(h,P.above(2),FluidVariant.of(Fluids.LAVA),B);
        var mixed=LineSurvey.read(viewer,a,Direction.UP,1);
        h.assertTrue(mixed.state().getString().contains("Different") && mixed.gauges().get(1).value()==2000,"Mixed bank not labelled water");
        h.assertTrue(TankGroup.tanks(h.getLevel(),a,pos->!pos.equals(a.above())).size()==1,"No traversal through a hidden cell");
        h.setBlock(P.above(),Blocks.AIR);
        h.assertTrue(TankGroup.at(h.getLevel(),a).amount()==B,"Live split");
        tank(h,P.above(),WATER,0);
        h.assertTrue(TankGroup.at(h.getLevel(),a).amount()==2*B,"Rejoin preserves both amounts");
        h.succeed();
    }
    @GameTest(structure=ROOM)
    public void reserveMemory(GameTestHelper h) {
        var kind=MachineKind.BATTERY_BOX;
        var state=JugcraftMachines.MACHINES.get(kind).defaultBlockState();
        h.setBlock(P,state);
        var m=h.getBlockEntity(P,MachineBlockEntity.class);
        m.clickBatteryButton(21);
        var e=(io.github.jimbozoomer.jugcraft.energy.BatteryEnergyStorage)m.energyFor(null);
        var access=h.getLevel().registryAccess();
        for(boolean ready:new boolean[]{true,false}) {
            e.setAmount(ready?60000:40000);
            e.tickPolicy();
            e.setAmount(52000);
            e.tickPolicy();
            var saved=m.saveWithoutMetadata(access);
            e.restoreReady(!ready);
            m.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,access,saved));
            e.tickPolicy();
            h.assertTrue(e.aboveReserve()==ready && e.getAmount()==52000,"Both directions survive a reload inside the band");
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(e.extract(1,tx)==(ready?1:0),"Latch matches actual extraction");
            }
        }
        h.succeed();
    }

    private static int roundTrip(GameTestHelper h,LineMeter.Sample old,LineMeter.Sample next) {
        var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            LineMeter.Update.CODEC.encode(b,LineMeter.Update.between(old,next));
            int bytes=b.readableBytes();
            var restored=LineMeter.Update.CODEC.decode(b).apply(old);
            h.assertTrue(next.equals(restored) && b.readableBytes()==0,"Meter update round trip");
            return bytes;
        } finally { b.release(); }
    }
    @GameTest(structure=ROOM)
    public void meterTraffic(GameTestHelper h) {
        var viewer=TestPlayers.survivor(h);
        pump(h);
        var s=LineSurvey.read(viewer,h.absolutePos(P),Direction.SOUTH,1);
        var idle=new LineMeter.Sample(1,s.tick()+10,s.pos(),s.face(),s.state(),s.remedy(),s.gauges(),s.faces(),null,s.station());
        int full=roundTrip(h,null,s),delta=roundTrip(h,s,idle);
        h.assertTrue(delta<=12 && 10*delta<full,"An unchanged frame costs only a header");
        var cells=new ArrayList<LineStation.Cell>();
        for(int i=0;i<64;i++) cells.add(new LineStation.Cell(P.above(i),"Water",B+i,B*16));
        var bank=new LineMeter.Sample(1,s.tick()+20,s.pos(),s.face(),s.state(),s.remedy(),s.gauges(),s.faces(),null,new LineStation.Bank(cells));
        int all=roundTrip(h,idle,bank);
        var changed=new ArrayList<>(cells);
        changed.set(63,new LineStation.Cell(P.above(63),"Water",B*2,B*16));
        var top=new LineMeter.Sample(1,s.tick()+30,s.pos(),s.face(),s.state(),s.remedy(),s.gauges(),s.faces(),null,new LineStation.Bank(changed));
        int row=roundTrip(h,bank,top);
        h.assertTrue(row*20<all,"Last cell alone fits in a short update");
        System.out.println("Utility bank payload bytes 64 rows="+all+" one changed="+row);
        System.out.println("Utility meter payload bytes full="+full+" idle="+delta);
        h.succeed();
    }
}
