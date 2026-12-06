package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.*;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialHeat;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;

/** Short regression by default. For comparable timings run this class alone in a disposable
 * game-test server, once per -Djugcraft.factoryBench=local,4 (local/edge/denied and 0/1/4).
 * Includes the real panel sampler and encoder. Excludes network transport and client rendering. */
public final class FactoryLoadGameTests {
    @GameTest(structure="jugcraft-test:tatterlace_arena",maxTicks=7000)
    public void busyWorkshop(GameTestHelper h) {
        String settings=System.getProperty("jugcraft.factoryBench","");
        String[] args=(settings.isEmpty()?"edge,4":settings).split(",");
        new Trial(h,args[0],Integer.parseInt(args[1]),!settings.isEmpty()).start();
    }

    @GameTest(structure="jugcraft-test:tatterlace_arena")
    public void authorityFollowsTheInstalledPump(GameTestHelper h) {
        var level=h.getLevel();
        var p=TestPlayers.survivor(h);
        var pos=h.absolutePos(new BlockPos(9,4,7));
        level.setBlockAndUpdate(pos,JugcraftFluids.ELECTRIC_PUMP.defaultBlockState());
        var be=(ElectricPumpBlockEntity)level.getBlockEntity(pos);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos).add(0,0,.5),Direction.SOUTH,pos,false);
        p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+3.5,180,25);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        int stop=PumpControl.Mode.STOP.ordinal();
        p.setItemInHand(hand,new ItemStack(io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics.DEBUGGER));
        var probe=new LineMeter(9,p,hit,false);
        p.containerMenu=probe;
        h.assertTrue(probe.poll()!=null && !probe.clickMenuButton(p,stop),"Probe can read but cannot forge a control");
        probe.removed(p);
        p.setItemInHand(hand,ItemStack.EMPTY);
        var direct=new LineMeter(10,p,hit,true);
        h.assertFalse(direct.clickMenuButton(p,stop),"Stale menu rejected");
        p.containerMenu=direct;
        h.assertTrue(direct.poll()!=null && direct.clickMenuButton(p,stop),"Direct owner can pause");
        h.assertTrue(be.control().mode()==PumpControl.Mode.STOP,"Paused");
        level.setBlockAndUpdate(pos.south().above(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.south(),Blocks.STONE.defaultBlockState());
        h.assertFalse(direct.stillValid(p),"Obstructed");
        h.assertFalse(direct.clickMenuButton(p,0),"No changes through a wall");
        level.removeBlock(pos.south(),false);
        level.removeBlock(pos.south().above(),false);
        h.assertTrue(direct.stillValid(p),"Sight restored");
        level.removeBlock(pos,false);
        level.setBlockAndUpdate(pos,JugcraftFluids.ELECTRIC_PUMP.defaultBlockState());
        h.assertFalse(direct.stillValid(p),"Replacement of same type invalidates panel");
        h.assertFalse(direct.clickMenuButton(p,stop),"No changes on replacement");
        direct.removed(p);
        p.containerMenu=p.inventoryMenu;
        h.assertTrue(LineDispatch.observers(level,pos)==0,"Both observers released");
        h.succeed();
    }

    private static final class Trial {
        final GameTestHelper h;
        final ServerLevel level;
        final ServerPlayer owner;
        final String place;
        final int viewers,warm,ticks;
        final BlockPos pump,wire,steam;
        final List<LineMeter> meters=new ArrayList<>();
        final List<ServerPlayer> people=new ArrayList<>();
        final long[] timings,inspection;
        final long[] water=new long[4];
        long bytes,frames,returned;
        int time;
        final boolean denied;
        Trial(GameTestHelper h,String place,int viewers,boolean full) {
            this.h=h; this.level=h.getLevel(); this.place=place; this.viewers=viewers;
            denied=place.equals("denied");
            warm=full?500:60;
            ticks=full?6000:120;
            timings=new long[ticks];inspection=new long[ticks];
            // The pump is on the last column for the crossing runs. All unrelated lines stay west.
            var a=h.absolutePos(new BlockPos(12,2,4));
            int x=a.getX()+(15-(a.getX()&15));
            pump=new BlockPos(x-(place.equals("local")?2:0),a.getY(),(a.getZ()+15)&~15);
            wire=pump.offset(-9,0,21);
            steam=pump.offset(-8,0,10);
            owner=TestPlayers.survivor(h);
        }
        <T> T get(BlockPos at,Class<T> type) { return type.cast(level.getBlockEntity(at)); }
        void put(BlockPos p,Block block) { level.setBlockAndUpdate(p,block.defaultBlockState()); }
        void line(int index,BlockPos start) {
            for(var part:ExampleLines.all().get(index).parts()) {
                var at=part.at(start,Rotation.NONE);
                level.setBlockAndUpdate(at,part.state(Rotation.NONE));
                if(level.getBlockEntity(at) instanceof IndustrialHeat.Node n) n.owner=owner.getUUID();
            }
        }
        void near(BlockPos at) {
            owner.snapTo(at.getX()+.5,at.getY(),at.getZ()+2.5,180,24);
        }
        void start() {
            if(denied) {
                var book=Ledger.get(level.getServer()).book();
                h.assertTrue(LandRegistry.get(level.getServer()).assign(book,LandRegistry.keyOf(pump.east()),
                        book.account(UUID.randomUUID(),"FactoryNeighbour"),0).ok(),"Foreign receiver claim");
            }
            for(int i=0;i<4;i++) {
                var p=pump.south(i*4);
                for(var d:Direction.Plane.HORIZONTAL) put(p.below().relative(d),Blocks.STONE);
                put(p.below().below(),Blocks.STONE);
                put(p.below(),Blocks.WATER);
                put(p,JugcraftFluids.ELECTRIC_PUMP);
                put(p.east(),JugcraftFluids.GLASS_TANK);
                level.setBlockAndUpdate(p.west(),JugcraftMachines.MACHINES.get(MachineKind.BATTERY_BOX)
                        .defaultBlockState().setValue(MachineBlock.FACING,Direction.EAST));
                charge(p.west(),300000);
                // Use the same four stationary observers for every run. Only the number reading changes.
                var v=i==0?owner:TestPlayers.mock(h);
                if(i==0 && denied) {
                    var trace=PipeWalk.read(v,p,Direction.EAST,7);
                    h.assertTrue(trace.partial() && trace.ends().size()==1 && trace.ends().getFirst().steps().isEmpty()
                            && trace.ends().getFirst().state()==PipeWalk.State.CHECK,"No reading or path into the other plot");
                    var branch=p.above(6);
                    put(branch,io.github.jimbozoomer.jugcraft.logistics.JugcraftLogistics.BRASS_ITEM_PIPE);
                    put(branch.east(),Blocks.BARREL);
                    v.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Blocks.COBBLESTONE));
                    var cargo=ItemWalk.read(v,branch,Direction.EAST,7);
                    h.assertTrue(cargo.partial() && cargo.ends().size()==1 && cargo.ends().getFirst().steps().isEmpty()
                            && cargo.ends().getFirst().state()==PipeWalk.State.CHECK,"No item reading or path into the other plot");
                    v.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,ItemStack.EMPTY);
                    put(branch,net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id("copper_cable")));
                    var volts=PowerWalk.read(v,branch,Direction.EAST,7);
                    h.assertTrue(volts.partial() && volts.ends().stream().allMatch(e->e.steps().isEmpty()),
                            "No cable reading or path into the other plot");
                    put(branch,io.github.jimbozoomer.jugcraft.kinetic.JugcraftKinetics.BRASS_GEARBOX);
                    var drive=ShaftWalk.read(v,branch,Direction.EAST,7);
                    h.assertTrue(drive.partial() && drive.ends().stream().allMatch(e->e.steps().isEmpty()),
                            "No shaft reading or path into the other plot");
                }
                people.add(v);
                v.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                double dx=(i-1.5)*.32;
                v.snapTo(pump.getX()+.5+dx,pump.getY(),pump.getZ()+2.5,180,25);
                put(pump.south(2).below(),Blocks.STONE);
                if(i<viewers) {
                    var hit=new BlockHitResult(Vec3.atCenterOf(pump).add(0,0,.5),Direction.SOUTH,pump,false);
                    meters.add(new LineMeter(i+1,v,hit,true));
                }
            }
            line(2,wire);
            for(int i=3;i<=4;i++) {
                var m=get(wire.east(i).south(),MachineBlockEntity.class);
                near(m.getBlockPos());
                var menu=(MachineMenu)m.createMenu(5,owner.getInventory(),owner);
                owner.containerMenu=menu;
                h.assertTrue(menu.clickMenuButton(owner,SideConfig.Layout.RIGHT.button),"Wire routing");
                owner.containerMenu=owner.inventoryMenu;
            }
            near(pump);
            get(wire,IndustrialHeat.Node.class).setItem(0,new ItemStack(Items.COAL,64));
            charge(wire.east(2),200000);
            get(wire.east(3).south(),MachineBlockEntity.class).setItem(0,new ItemStack(Items.COPPER_INGOT,64));
            line(3,steam);
            for(int i=1;i<=3;i++) {
                int stage=i;
                h.runAfterDelay(i*6,()->{
                    var n=get(steam.above(stage),IndustrialHeat.Node.class);
                    near(n.getBlockPos());
                    var menu=n.createMenu(6,owner.getInventory(),owner);
                    owner.containerMenu=menu;
                    if(stage==3) h.assertTrue(menu.clickMenuButton(owner,0),"Steam grade");
                    h.assertTrue(menu.clickMenuButton(owner,1),"Steam delivery");
                    owner.containerMenu=owner.inventoryMenu;
                    near(pump);
                });
            }
            h.runAfterDelay(21,()->get(steam.above(3).west(),IndustrialHeat.Node.class).setItem(0,new ItemStack(Items.COAL,64)));
            h.runAfterDelay(1,this::step);
        }
        void charge(BlockPos at,long amount) {
            ((SimpleEnergyStorage)get(at,MachineBlockEntity.class).energyFor(null)).setAmount(amount);
        }
        long drain(BlockPos pos) {
            var s=get(pos,FluidTankBlockEntity.class).storage;
            if(s.amount==0)return 0;
            try(var tx=Transaction.openOuter()) {
                long take=s.extract(s.variant,s.amount,tx);
                tx.commit();
                return take;
            }
        }
        void service() {
            for(int i=0;i<4;i++) water[i]+=drain(pump.south(4*i).east());
            returned+=drain(steam);
            if(time>=24) get(steam.above(3),IndustrialHeat.Node.class).input.fill(Fluids.WATER,100);
            // Fixed test loads consume shaft output so the steam circuit can continue.
            for(int i=1;i<=2;i++) charge(steam.above(i).east(2),0);
        }
        void step() {
            if(time%20==0)service();
            long start=System.nanoTime();
            for(int i=0;i<meters.size();i++) {
                var meter=meters.get(i);
                var player=people.get(i);
                if(!meter.stillValid(player)) h.fail("Lost panel "+i+" hand="+player.getMainHandItem()+
                        " at="+player.position()+" pump="+pump+" permitted="+LineSurvey.allowed(player,pump)+
                        " alive="+player.isAlive()+" spectator="+player.isSpectator());
                var update=meter.poll();
                if(update==null)continue;
                var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());
                try {
                    LineMeter.Update.CODEC.encode(b,update);
                    if(time>=warm) { bytes+=b.readableBytes();frames++; }
                } finally { b.release(); }
            }
            if(time>=warm)inspection[time-warm]=System.nanoTime()-start;
            if(time>warm) lastTick();
            time++;
            h.runAfterDelay(1,time==warm+ticks?this::finish:this::step);
        }
        void lastTick() {
            var server=level.getServer();
            long[] ring=server.getTickTimesNanos();
            timings[time-warm-1]=ring[Math.floorMod(server.getTickCount()-1,ring.length)];
        }
        void finish() {
            lastTick();
            h.assertTrue(LineDispatch.observers(level,pump)==viewers,"Exactly one counter per reading panel");
            for(int i=0;i<meters.size();i++)meters.get(i).removed(people.get(i));
            h.assertTrue(LineDispatch.observers(level,pump)==0,"Last close releases all dispatch counters");
            long delivered=0,held=0;
            for(int i=0;i<4;i++) {
                var p=pump.south(i*4);
                long receiver=water[i]+drain(p.east());
                long buffer=get(p,ElectricPumpBlockEntity.class).bufferedDrops();
                h.assertTrue(denied?receiver==0 && buffer>0:receiver>0,"Boundary respected by pump "+i);
                delivered+=receiver;held+=buffer;
            }
            returned+=drain(steam);
            int wires=get(wire.east(5).south(),Container.class).countItem(BuiltInRegistries.ITEM.getValue(Jugcraft.id("copper_wire")));
            if(ticks>=6000)h.assertTrue(wires>0 && returned>0,"Wire and steam both worked");
            h.assertTrue(frames==viewers*ticks/10,"Expected sampling cadence");
            Arrays.sort(timings);Arrays.sort(inspection);
            h.assertTrue(timings[0]>0,"Every tick has a timing");
            System.out.printf(Locale.ROOT,"FACTORY_LOAD site=%s viewers=%d ticks=%d median_us=%.2f p95_us=%.2f inspect_mean_us=%.2f bytes=%d frames=%d delivered_mb=%d held_mb=%d steam_mb=%d wire=%d%n",
                    place,viewers,ticks,timings[ticks/2]/1000.,timings[ticks*95/100-1]/1000.,
                    Arrays.stream(inspection).average().orElse(0)/1000.,bytes,frames,
                    delivered/FluidNetworks.DROPLETS_PER_MB,held/FluidNetworks.DROPLETS_PER_MB,returned/FluidNetworks.DROPLETS_PER_MB,wires);
            if(denied)LandRegistry.get(level.getServer()).abandon(owner,Ledger.get(level.getServer()).book(),LandRegistry.keyOf(pump.east()),true,0);
            h.succeed();
        }
    }
}
