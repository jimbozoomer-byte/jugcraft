package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.space.*;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Optional two-process check in an isolated, explicitly marked save. */
final class StationReview {
    static final String PHASE=System.getProperty("jugcraft.wayfarerReview","");
    private static final String MARKER=".wayfarer-review";
    private static final BlockPos vent=new BlockPos(-2,96,4), hole=new BlockPos(-3,99,7);
    private static void check(boolean value,String reason) { if (!value) throw new AssertionError(reason); }

    private static void use(ServerPlayer p,BlockPos pos,ItemStack stack) {
        var w=p.level();
        var s=w.getBlockState(pos);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        if (stack.isEmpty()) s.useWithoutItem(w,p,hit);
        else s.useItemOn(stack,w,p,InteractionHand.MAIN_HAND,hit);
    }

    private static void build(ServerPlayer p) {
        var w=p.level();
        for (int x=-4;x<=1;x++) for (int z=4;z<=8;z++) for (int y=95;y<=99;y++) {
            if (x!=-4 && x!=1 && z!=4 && z!=8 && y!=95 && y!=99) continue;
            boolean edge=x==-4 || x==1 || y==95 || y==99;
            var b=z==8 && !edge || y==95 && z>5 && !((x==-4 || x==1) || z==8) ? WINDOW
                    : y==99 && x==-1 ? LAMP : edge && (z==4 || z==8) ? RIB : HULL;
            w.setBlockAndUpdate(new BlockPos(x,y,z),b.defaultBlockState());
        }
        // A two-sided gauge faces out and samples the cabin on its south side.
        w.setBlockAndUpdate(vent.east().above(),StationFittings.GAUGE.defaultBlockState());
        for (int x=-3;x<=0;x++) {
            w.setBlockAndUpdate(new BlockPos(x,98,4),StationFittings.BAND.defaultBlockState());
            w.setBlockAndUpdate(new BlockPos(x,95,5),StationFittings.DECK.defaultBlockState());
        }
        for (int z=5;z<=7;z++) {
            w.setBlockAndUpdate(new BlockPos(-4,97,z),StationFittings.PORTHOLE.defaultBlockState());
            w.setBlockAndUpdate(new BlockPos(-4,96,z),StationFittings.ENAMEL.defaultBlockState());
        }
        var sign=new BlockPos(1,97,6);
        w.setBlockAndUpdate(sign,StationFittings.SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        use(p,sign,ItemStack.EMPTY);
        w.setBlockAndUpdate(sign.below(),StationFittings.CAUTION.defaultBlockState());
        w.setBlockAndUpdate(new BlockPos(0,95,5),StationFittings.GUIDE.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        for (int x=2;x<=4;x++) for (int z=4;z<=6;z++) for (int y=95;y<=98;y++) {
            if (y==95 || y==98 || z!=5) w.setBlockAndUpdate(new BlockPos(x,y,z),HULL.defaultBlockState());
        }
        for (int x : new int[]{1,4}) {
            var at=new BlockPos(x,96,5);
            var state=Station.HATCH.defaultBlockState().setValue(PressureDoor.FACING,x==1 ? Direction.EAST : Direction.WEST);
            w.setBlockAndUpdate(at,state);
            Station.HATCH.setPlacedBy(w,at,state,p,new ItemStack(Station.HATCH));
        }
        w.setBlockAndUpdate(vent,Station.SUPPORT.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        var storage=EnergyStorage.SIDED.find(w,vent,Direction.NORTH);
        try (var tx=Transaction.openOuter()) {
            for (int i=0;i<50;i++) storage.insert(512,tx);
            tx.commit();
        }
    }

    static void save(ClientGameTestContext ctx,TestSingleplayerContext world) {
        var host=world.getServer();
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            check(((Lander)p.getVehicle()).anchor(p),"Deploy a paid station foundation");
            build(p);
            p.stopRiding();
        });
        host.runCommand("execute in jugcraft:orbit run tp @a -1.5 96 6.4 180 15");
        ctx.waitTicks(15);
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            use(p,vent,new ItemStack(Items.WATER_BUCKET));
            check(p.getMainHandItem().is(Items.BUCKET),"Water goes in and returns the empty bucket");
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        });
        ctx.waitTicks(680);
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            var air=Atmosphere.of(p.level());
            check(air.safe(p),"Cabin reached breathable pressure at "+p.position()+" air "+air.amount(vent.south()));
            BlockPos dial=vent.east().above();
            check(p.level().getBlockState(dial).getAnalogOutputSignal(p.level(),dial,Direction.NORTH)>0,"Scheduled pressure gauge");
            use(p,vent,new ItemStack(CYLINDER));
            check(p.getMainHandItem().is(AIR),"Refill with real cabin air");
            p.getInventory().add(p.getMainHandItem().copy());
            use(p,vent,ItemStack.EMPTY);
            check(p.containerMenu instanceof PressureMenu menu && menu.volume()==36,"Inspect actual station panel");
        });
        ctx.waitTicks(35);
        ctx.takeScreenshot("station_pressure");
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            p.level().removeBlock(hole,false);
        });
        ctx.waitTicks(35);
        ctx.takeScreenshot("station_leak");
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            check(!Atmosphere.of(p.level()).safe(p) && hole.equals(((PressureMenu)p.containerMenu).opening()),"Opened hull consumes suit air");
            p.closeContainer();
            p.level().setBlockAndUpdate(hole,HULL.defaultBlockState());
            var unit=(LifeSupport.Unit)p.level().getBlockEntity(vent);
            unit.power.setAmount(24000);
            unit.setChanged();
        });
        ctx.waitTicks(405);
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        host.runCommand("execute in jugcraft:orbit run tp @a -1.5 96 4.7 0 18");
        ctx.waitTicks(20);
        ctx.takeScreenshot("station_windows");
        host.runCommand("execute in jugcraft:orbit run tp @a -3.3 96 7.4 224 8");
        ctx.waitTicks(20);
        ctx.takeScreenshot("station_inside");
        host.runCommand("execute in jugcraft:orbit run tp @a 0.45 96 7.35 144 3");
        ctx.waitTicks(15);
        ctx.takeScreenshot("station_instruments");
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        host.runOnServer(server -> {
            var p=server.getPlayerList().getPlayers().getFirst();
            check(Atmosphere.of(p.level()).safe(p),"Repaired cabin pressurizes");
            var ship=p.level().getEntitiesOfClass(Lander.class,new AABB(5,95,5,12,103,12)).getFirst();
            p.snapTo(ship.position().add(0,0,3),180,0);
            ship.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            ship.select(p,Port.MOON);
            check(ship.launch(p),"Start an interruptible departure");
        });
    }

    static void mark(Path dir) {
        try { Files.writeString(dir.resolve(MARKER),Long.toString(ProcessHandle.current().pid()),StandardOpenOption.CREATE_NEW); }
        catch (IOException e) { throw new AssertionError(e); }
    }

    static void resume(ClientGameTestContext ctx) {
        var saves=ctx.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try (var folders=Files.list(saves)) {
            var found=folders.filter(f->!Files.isSymbolicLink(f) && Files.isRegularFile(f.resolve(MARKER))).toList();
            check(found.size()==1,"Exactly one marked test save");
            dir=found.getFirst();
            check(Long.parseLong(Files.readString(dir.resolve(MARKER)))!=ProcessHandle.current().pid(),"Fresh process");
        } catch (IOException ex) { throw new AssertionError(ex); }
        ctx.runOnClient(mc->mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),()->{throw new AssertionError("Reopen failed");}));
        ctx.waitFor(mc->mc.player!=null && mc.getSingleplayerServer()!=null,2400);
        ctx.waitTicks(80);
        var server=ctx.computeOnClient(mc->mc.getSingleplayerServer());
        var result=server.submit(()->{
            var p=server.getPlayerList().getPlayers().getFirst();
            var w=p.level();
            check(Port.at(w)==Port.ORBIT,"Return to orbit");
            var ships=w.getEntitiesOfClass(Lander.class,new AABB(5,95,5,12,103,12));
            check(ships.size()==1,"Exactly one ship after reload, found "+ships.size());
            var ship=ships.getFirst();
            check(ship.pilot()==p && ship.owns(p),"Restored pilot");
            check(!ship.underway() && ship.fuel()==2 && ship.target()==null,"Interrupted launch kept fuel and cleared consent");
            ship.openCustomInventoryScreen(p);
            check(p.containerMenu.getSlot(1).getItem().getCount()==31,"Cargo persisted, including the deployed foundation cost");
            p.closeContainer();
            var unit=(LifeSupport.Unit)w.getBlockEntity(vent);
            check(unit!=null && unit.water.millibuckets()>0 && unit.water.millibuckets()<1000 && unit.power.getAmount()>0,"Machine reserves persisted");
            check(Atmosphere.of(w).amount(vent.south())>40,"Saved room still pressurized");
            check(Suit.air(p.getItemBySlot(EquipmentSlot.CHEST))>120,"Charged suit restored");
            ship.select(p,Port.HOME);
            check(ship.launch(p),"Launch after reload");
            return true;
        });
        ctx.waitFor(mc->result.isDone(),300);
        result.join();
        ctx.waitTicks(325);
        var returned=server.submit(()->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(p.level()==server.overworld() && p.getVehicle() instanceof Lander ship && ship.fuel()==1
                    && ship.blockPosition().equals(new BlockPos(8,85,8)),"Return to the original pad after restart");
            return true;
        });
        ctx.waitFor(mc->returned.isDone(),300);
        returned.join();
        ctx.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        ctx.waitFor(mc->server.isStopped() && !mc.hasSingleplayerServer(),1200);
        ctx.waitTicks(3);
    }
}
