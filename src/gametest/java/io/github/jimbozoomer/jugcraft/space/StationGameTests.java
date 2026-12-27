package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.TagValueInput;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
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

    private static BlockPos reader(ServerLevel w,BlockPos source,Direction side) {
        var at=source.relative(side);
        w.setBlockAndUpdate(at.below(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(at,Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING,side.getOpposite()));
        return at;
    }

    private static void signal(GameTestHelper h,BlockPos at,int expected) {
        int actual=h.getLevel().getBlockEntity(at) instanceof ComparatorBlockEntity c ? c.getOutputSignal() : -1;
        h.assertTrue(actual==expected,"Comparator at "+at+" expected "+expected+" but read "+actual);
    }

    @GameTest(structure="jugcraft-test:arms_arena",maxTicks=85)
    public void comparatorsFollowTheVentAndBothHatchHalves(GameTestHelper h) {
        // Use the ticking test arena and the same pressure step as orbit. Only the
        // atmosphere is stepped manually. Let the comparators and hatch tick normally.
        var w=h.getLevel();
        var o=h.absolutePos(new BlockPos(5,1,5));
        cabin(w,o,2,2);
        var gas=new Atmosphere();
        var u=machine(w,o.offset(0,1,1),Direction.EAST);
        var monitor=reader(w,u.getBlockPos(),Direction.WEST);
        var hatch=o.offset(6,1,5);
        w.setBlockAndUpdate(hatch.below(),HULL.defaultBlockState());
        door(w,hatch,Direction.SOUTH);
        var bottom=reader(w,hatch,Direction.WEST);
        var top=reader(w,hatch.above(),Direction.EAST);
        var p=TestPlayers.survivor(h);
        w.setBlockAndUpdate(hatch.south(2).below(),HULL.defaultBlockState());
        p.snapTo(Vec3.atBottomCenterOf(hatch.south(2)));
        w.setBlockAndUpdate(hatch.north(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        u.water.fill(Fluids.WATER,1000);
        u.power.setAmount(24000);
        step(w,gas,u);
        h.runAfterDelay(5,()->{
            signal(h,monitor,5);
            signal(h,bottom,0);
            signal(h,top,0);
            h.assertTrue(!open(w,hatch),"An adjacent redstone block cannot open the hatch");
            press(w,p,hatch);
            step(w,gas,u);
            step(w,gas,u);
        });
        h.runAfterDelay(10,()->{
            signal(h,monitor,15);
            signal(h,bottom,8);
            signal(h,top,8);
            press(w,p,hatch.above());
            u.power.setAmount(0);
        });
        h.runAfterDelay(15,()->{
            signal(h,bottom,0);
            signal(h,top,0);
            signal(h,monitor,15); // No fresh pressure report yet.
            press(w,p,hatch);
            step(w,gas,u);
        });
        h.runAfterDelay(20,()->{
            signal(h,bottom,8);
            signal(h,monitor,10);
            h.assertTrue(w.getBlockState(u.getBlockPos()).getValue(LifeSupport.LIT),"Stored air is still safe");
            u.power.setAmount(24000);
            step(w,gas,u);
        });
        h.runAfterDelay(25,()->{
            signal(h,monitor,15);
            u.water.drain(u.water.millibuckets());
            step(w,gas,u);
        });
        h.runAfterDelay(30,()->{
            signal(h,monitor,10);
            w.removeBlock(o.offset(2,3,2),false);
            step(w,gas,u);
        });
        h.runAfterDelay(49,()->{
            signal(h,monitor,0);
            signal(h,top,8); // The canceled request's old scheduled tick cannot open early.
        });
        h.runAfterDelay(61,()->{
            signal(h,bottom,15);
            signal(h,top,15);
            press(w,p,hatch);
        });
        h.runAfterDelay(67,()->{
            signal(h,bottom,0);
            signal(h,top,0);
            h.succeed();
        });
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
    @SuppressWarnings("unchecked")
    public void industrialOxygenTravelsByTubeAndHandsOverToWater(GameTestHelper h) {
        if (!io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("machines")) { h.succeed(); return; }
        var w=h.getLevel();
        var o=h.absolutePos(BlockPos.ZERO).atY(196);
        var gas=new Atmosphere();
        var source=o.offset(0,1,2);
        var site=source.east(2);
        long mb=FluidNetworks.DROPLETS_PER_MB;
        var water=FluidVariant.of(Fluids.WATER);
        var oxygen=FluidVariant.of(PetroFluids.OXYGEN.fluid());
        cabin(w,o.east(2),3,3);
        try {
            var u=machine(w,site,Direction.EAST);
            var input=FluidStorage.SIDED.find(w,site,Direction.WEST);
            var state=Juganism.separator.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
            w.setBlockAndUpdate(source,state);
            w.setBlockAndUpdate(source.east(),Juganism.TUBES.getFirst().defaultBlockState());
            var separator=(SeparatorEntity)w.getBlockEntity(source);
            var ticker=Juganism.separator.getTicker(w,state,(BlockEntityType<SeparatorEntity>)separator.getType());
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(input.insert(oxygen,mb,tx)==mb,"Accept oxygen through feed");
                h.assertTrue(input.insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()),mb,tx)==0,
                        "Fuel gas is never cabin oxygen");
            }
            h.assertTrue(u.oxygen.amount==0 && u.water.amount==0,"Canceled transfer returned all oxygen");
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(separator.port(Direction.UP).insert(water,8*mb,tx)==8*mb,"Separator takes water");
                h.assertTrue(input.insert(water,20*mb,tx)==20*mb,"Stock water fallback");
                tx.commit();
            }
            separator.energy().setAmount(4L*SeparatorEntity.POWER);
            for(int i=0;i<4;i++) ticker.tick(w,source,w.getBlockState(source),separator);
            var gasOut=separator.port(Direction.EAST);
            long moved=FluidNetworks.pushToNeighbors(w,source,gasOut,10*mb,java.util.List.of(Direction.EAST));
            h.assertTrue(moved==4*mb && gasOut.amount==0 && separator.energy().getAmount()==0
                    && separator.port(Direction.WEST).amount==8*mb && u.oxygen.amount==4*mb,
                    "Four paid splits through a Pressurized Tube keep hydrogen separate");
            step(w,gas,u);
            h.assertTrue(u.air==0 && u.oxygen.amount==4*mb,"Oxygen still requires power");
            u.power.setAmount(3L*LifeSupport.OXYGEN_COST);
            step(w,gas,u);
            h.assertTrue(u.air==30 && u.draw==36 && u.oxygen.amount==mb && u.water.amount==20*mb,
                    "Prefer oxygen and stop on an empty battery");
            var saved=u.saveWithoutMetadata(w.registryAccess());
            u.oxygen.drain(1);
            u.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,w.registryAccess(),saved));
            h.assertTrue(u.oxygen.has(PetroFluids.OXYGEN.fluid(),1),"Gas buffer persists");
            u.power.setAmount(24+12);
            step(w,gas,u);
            h.assertTrue(u.air==50 && u.oxygen.amount==0 && u.water.amount==19*mb && u.power.getAmount()==0
                    && u.draw==36,"Last oxygen and first water doses share one tick without rounding");
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(input.insert(oxygen,mb-1,tx)==mb-1,"Partial millibucket fits");
                tx.commit();
            }
            u.power.setAmount(24);
            h.assertTrue(u.produce(1)==1 && u.retainedAir()==9 && u.water.amount==18*mb && u.oxygen.amount==mb-1,
                    "Partial gas cannot pay for a dose");
            try(var tx=Transaction.openOuter()) {
                h.assertTrue(input.insert(oxygen,1,tx)==1 && input.extract(oxygen,1,tx)==0,"Finish input only dose");
                tx.commit();
            }
            u.power.setAmount(12);
            h.assertTrue(u.produce(9)==9 && u.draw==0 && u.oxygen.amount==mb && u.power.getAmount()==12,
                    "Previously paid air comes before new intake");
            h.assertTrue(u.produce(1)==1 && u.draw==12 && u.retainedAir()==9 && u.oxygen.amount==0,
                    "Spend a completed oxygen dose just once");
            System.out.println("Verified Separator to Pressurized Tube to Station Life Support and water fallback");
        } finally { clear(w,o,5,3); }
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

    @GameTest
    public void crewReserveCountsPartialDosesAndStandbyVents(GameTestHelper h) {
        var w=h.getLevel();
        var o=h.absolutePos(BlockPos.ZERO).atY(180);
        var gas=new Atmosphere();
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        cabin(w,o,2,2);
        try {
            var a=machine(w,o.offset(0,1,1),Direction.EAST);
            var b=machine(w,o.offset(3,1,2),Direction.WEST);
            a.water.fill(Fluids.WATER,100);
            b.water.fill(Fluids.WATER,40);
            a.power.setAmount(80L*LifeSupport.COST);
            for (int i=0;i<7;i++) step(w,gas,a,b);
            h.assertTrue(a.air==800 && a.power.getAmount()==0,"Start with a full room and depleted battery");
            p.snapTo(Vec3.atBottomCenterOf(o.offset(1,1,1)),0,0);
            friend.snapTo(Vec3.atBottomCenterOf(o.offset(2,1,2)),0,0);
            step(w,gas,a,b);
            var initial=gas.reserve(p);
            h.assertTrue(gas.safe(p) && a.demand==4 && initial.shortage()==Atmosphere.Shortage.POWER
                    && initial.seconds()==119 && initial.equals(gas.reserve(friend)),
                    "Two occupants share the same 476 spare units and power warning");

            b.power.setAmount(2L*LifeSupport.COST);
            step(w,gas,a,b);
            h.assertTrue(gas.reserve(p).shortage()==Atmosphere.Shortage.NONE && b.retainedAir()==2
                    && a.forecast.seconds()==120 && a.forecast.equals(b.forecast),
                    "One working backup covers both vents and clears the warning");
            step(w,gas,a,b);
            var outage=gas.reserve(p);
            h.assertTrue(outage.shortage()==Atmosphere.Shortage.POWER && b.retainedAir()==8
                    && outage.seconds()==122 && outage.equals(a.forecast) && outage.equals(b.forecast),
                    "Eight paid units in the backup add two seconds at four units per second");
            step(w,gas,a,b);
            var next=gas.reserve(p);
            h.assertTrue(next.seconds()==121 && !next.notifyAfter(outage),"Do not repeat a warning every second");
            step(w,gas,a,b);
            h.assertTrue(gas.reserve(p).seconds()==120 && gas.reserve(p).notifyAfter(next),
                    "Remind both occupants at two minutes");
            for (var unit : java.util.List.of(a,b)) {
                unit.water.drain(unit.water.millibuckets());
                unit.power.setAmount(LifeSupport.COST);
            }
            friend.snapTo(Vec3.atBottomCenterOf(o.offset(5,1,1)),0,0);
            step(w,gas,a,b);
            var dry=gas.reserve(p);
            h.assertTrue(dry.shortage()==Atmosphere.Shortage.WATER && dry.seconds()==239 && a.demand==2
                    && !gas.safe(friend) && gas.reserve(friend).shortage()==Atmosphere.Shortage.NONE,
                    "Recompute time for the remaining occupant and clear the departing player's alarm");
            w.setBlockAndUpdate(a.getBlockPos(),HULL.defaultBlockState());
            w.setBlockAndUpdate(b.getBlockPos(),HULL.defaultBlockState());
            step(w,gas);
            h.assertTrue(gas.safe(p) && gas.reserve(p).shortage()==Atmosphere.Shortage.VENT,
                    "A sealed room without vents still has its paid air");
            System.out.println("Verified two-person reserve warnings and backup vent in a sealed cabin");
        } finally { clear(w,o,2,2); }
        h.succeed();
    }

    @GameTest
    public void lastPaidBreathAgreesWithLampPanelAndEva(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; }
        var o=new BlockPos(630,150,630);
        w.getChunkAt(o);
        var gas=Atmosphere.of(w);
        var p=TestPlayers.survivor(h);
        cabin(w,o,2,2);
        try {
            var unit=machine(w,o.offset(0,1,1),Direction.EAST);
            unit.water.fill(Fluids.WATER,100);
            unit.power.setAmount(33L*LifeSupport.COST);
            for (int i=0;i<3;i++) step(w,gas,unit);
            h.assertTrue(unit.air==330 && gas.withdraw(w,unit.outlet(),8),"Leave exactly one crew breath above 40 percent");
            board(p,w,o.offset(1,1,1));
            suit(p);
            var pack=p.getItemBySlot(EquipmentSlot.CHEST);
            var panel=new PressureMenu(35,p.getInventory(),unit);
            step(w,gas,unit);
            Suit.breathe(p);
            h.assertTrue(gas.safe(p) && panel.safe() && panel.onReserve() && panel.offlineSeconds()==0
                    && panel.air()==320 && unit.getBlockState().getValue(LifeSupport.LIT) && Suit.air(pack)==100,
                    "Last breath was paid. Lamp, panel and crew must all use cabin air");
            step(w,gas,unit);
            Suit.breathe(p);
            h.assertTrue(!gas.safe(p) && !panel.safe() && !unit.getBlockState().getValue(LifeSupport.LIT)
                    && Suit.air(pack)==99,"At the next survey the suit takes over exactly once");
            var roof=o.offset(1,3,1);
            unit.report(new Atmosphere.Survey(Atmosphere.Seal.UNKNOWN,java.util.List.of(),roof),0,0,0,null);
            unit.publish(w);
            h.assertTrue(panel.opening()==null,"An unloaded survey boundary is not a leak marker");
            w.removeBlock(roof,false);
            step(w,gas,unit);
            h.assertTrue(roof.equals(panel.opening()) && !panel.onReserve(),"A real breach exposes a repair marker");
            System.out.println("Verified final crew breath, pressure panel, leak marker and EVA handoff in orbit");
        } finally { clear(w,o,2,2); }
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

    private static void board(ServerPlayer player,ServerLevel w,BlockPos pos) {
        player.teleportTo(w,pos.getX()+.5,pos.getY(),pos.getZ()+.5,java.util.Set.of(),0,0,true);
        player.hasChangedDimension();
    }

    private static void suit(ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(HELMET));
        player.setItemSlot(EquipmentSlot.CHEST,new ItemStack(PACK));
        player.setItemSlot(EquipmentSlot.LEGS,new ItemStack(LEGS));
        player.setItemSlot(EquipmentSlot.FEET,new ItemStack(BOOTS));
        Suit.charge(player.getItemBySlot(EquipmentSlot.CHEST),100);
    }

    @GameTest
    public void brokenChamberHoldsTheCabinDoorButAllowsExitAndRepair(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; }
        var o=new BlockPos(704,153,704);
        w.getChunkAt(o);
        var gas=Atmosphere.of(w);
        var p=TestPlayers.survivor(h);
        cabin(w,o,5,1);
        try {
            BlockPos in=o.offset(3,1,1),out=o.offset(6,1,1),gap=o.offset(4,3,1);
            var unit=machine(w,o.offset(0,1,1),Direction.EAST);
            door(w,in,Direction.EAST);
            door(w,out,Direction.WEST);
            unit.water.fill(Fluids.WATER,40);
            unit.power.setAmount(40L*LifeSupport.COST);
            for (int i=0;i<4;i++) step(w,gas,unit);
            board(p,w,in.east());
            press(w,p,out); finish(w,out);
            h.assertTrue(!open(w,out),"A sealed chamber cannot flush a crew member without a suit");
            press(w,p,in);
            w.removeBlock(in.north(),false);
            finish(w,in);
            h.assertTrue(!open(w,in) && count(gas,o,5,1)==400,"A missing jamb must not join two sealed rooms to vacuum");
            w.setBlockAndUpdate(in.north(),HULL.defaultBlockState());
            press(w,p,in.above());
            w.removeBlock(gap,false);
            finish(w,in);
            h.assertTrue(!open(w,in) && !open(w,out) && count(gas,o,5,1)==400,
                    "A breach during the cycle cannot vent the cabin");
            p.setShiftKeyDown(true);
            press(w,p,in);
            h.assertTrue(!w.getBlockState(in).getValue(PressureDoor.CYCLING),"No emergency release without a charged suit");
            p.setShiftKeyDown(false);
            press(w,p,out); finish(w,out);
            h.assertTrue(open(w,out) && !open(w,in) && count(gas,o,5,1)==400,"An already breached chamber allows escape");
            w.setBlockAndUpdate(gap,HULL.defaultBlockState());
            press(w,p,in); finish(w,in);
            h.assertTrue(open(w,in) && !open(w,out) && count(gas,o,5,1)==400,
                    "Repair and retry normally without power or an override");
            System.out.println("Verified paired airlock breach hold, escape and repair in orbit");
        } finally { clear(w,o,5,1); }
        h.succeed();
    }

    @GameTest
    public void emergencyReleaseNeedsTheWarnedOperatorAndProtectedCrew(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; }
        var o=new BlockPos(736,153,736);
        w.getChunkAt(o);
        var gas=Atmosphere.of(w);
        var p=TestPlayers.survivor(h);
        var friend=TestPlayers.survivor(h);
        cabin(w,o,5,1);
        try {
            BlockPos in=o.offset(3,1,1),out=o.offset(6,1,1);
            var unit=machine(w,o.offset(0,1,1),Direction.EAST);
            door(w,in,Direction.EAST);
            door(w,out,Direction.WEST);
            unit.water.fill(Fluids.WATER,40);
            unit.power.setAmount(40L*LifeSupport.COST);
            for (int i=0;i<4;i++) step(w,gas,unit);
            board(p,w,in.west());
            board(friend,w,in.west(2));
            suit(p);
            w.removeBlock(o.offset(4,3,1),false);
            p.setShiftKeyDown(true);
            press(w,p,in); finish(w,in);
            h.assertTrue(!open(w,in),"Sneaking before the warning must not vent a cabin");
            press(w,p,in);
            h.assertTrue(w.getBlockState(in).getValue(PressureDoor.CYCLING),"Warned pilot can start a suited release");
            finish(w,in);
            h.assertTrue(!open(w,in) && count(gas,o,5,1)==400,"An unsuited crewmate blocks even an intentional release");
            suit(friend);
            press(w,p,in); finish(w,in);
            h.assertTrue(!open(w,in),"A failed emergency release consumes the original warning");
            friend.setShiftKeyDown(true);
            press(w,friend,in); finish(w,in);
            h.assertTrue(!open(w,in),"Another pilot cannot use the first pilot's confirmation");
            press(w,friend,in);
            friend.setShiftKeyDown(false);
            ((PressureDoor)Station.HATCH).tick(w.getBlockState(in),w,in,w.getRandom());
            h.assertTrue(!open(w,in) && !w.getBlockState(in).getValue(PressureDoor.CYCLING)
                    && count(gas,o,5,1)==400,"Standing up aborts the pending release before its deadline");
            friend.setShiftKeyDown(true);
            press(w,friend,in); finish(w,in);
            h.assertTrue(!open(w,in),"Rearming requires another warning");
            press(w,friend,in);
            w.removeBlock(out.above(),false);
            finish(w,in);
            h.assertTrue(!open(w,in) && count(gas,o,5,1)==400,"Losing the partner aborts an armed release");
            door(w,out,Direction.WEST);
            press(w,friend,in); finish(w,in);
            h.assertTrue(!open(w,in),"Replacing a partner cannot replay a previously armed release");
            press(w,friend,in);
            h.assertTrue(w.getBlockState(in).getValue(PressureDoor.CYCLING),"A fresh confirmed release starts");
            finish(w,in);
            h.assertTrue(open(w,in) && !open(w,out) && count(gas,o,5,1)==0,
                    "A deliberate suited release vents only this hatch. Inner "+open(w,in)+", outer "+open(w,out)
                            +", remaining "+count(gas,o,5,1)+", chamber "+Atmosphere.survey(w,in.east()).seal()
                            +", framed "+Atmosphere.framed(w,in,Direction.EAST,
                                    Atmosphere.survey(w,in.east()),Atmosphere.survey(w,in.west()))
                            +", exposed crew "+Atmosphere.exposedCrew(w,Atmosphere.survey(w,in.west()),in)
                            +", active pilot "+(w.getServer().getPlayerList().getPlayer(friend.getUUID())==friend)
                            +", sneaking "+friend.isShiftKeyDown()+", sealed "+Suit.sealed(friend));
            System.out.println("Verified emergency airlock release with two crew in orbit");
        } finally { clear(w,o,5,1); }
        h.succeed();
    }

    @GameTest
    public void fullLengthAirlockUsesBothBellows(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(ORBIT);
        if (w==null) { h.succeed(); return; }
        var o=new BlockPos(768,153,768);
        w.getChunkAt(o);
        var gas=Atmosphere.of(w);
        var p=TestPlayers.survivor(h);
        cabin(w,o,8,1);
        try {
            BlockPos in=o.offset(3,1,1),out=o.offset(9,1,1);
            var unit=machine(w,o.offset(0,1,1),Direction.EAST);
            door(w,in,Direction.EAST);
            door(w,out,Direction.WEST);
            var inner=(PressureDoor.Bellows)w.getBlockEntity(in);
            var outer=(PressureDoor.Bellows)w.getBlockEntity(out);
            unit.water.fill(Fluids.WATER,160);
            unit.power.setAmount(160L*LifeSupport.COST);
            press(w,p,in); finish(w,in);
            for (int i=0;i<14;i++) step(w,gas,unit);
            h.assertTrue(count(gas,o,8,1)==1600 && unit.power.getAmount()==0,"Fill ten chamber cells plus door and cabin");
            board(p,w,in.east(3));
            suit(p);
            for (int i=0;i<3;i++) {
                press(w,p,out); finish(w,out);
                h.assertTrue(open(w,out) && !open(w,in) && inner.stored==400 && outer.stored==800
                        && count(gas,o,8,1)==400,"The second bellows captures overflow while protecting the cabin");
                press(w,p,in); finish(w,in);
                h.assertTrue(open(w,in) && !open(w,out) && inner.stored==0 && outer.stored==0
                        && count(gas,o,8,1)==1600,"Recover all 1,200 units with no production or duplication");
            }
            System.out.println("Verified ten-cell airlock recovers all 1200 units in orbit");
        } finally { clear(w,o,8,1); }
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
