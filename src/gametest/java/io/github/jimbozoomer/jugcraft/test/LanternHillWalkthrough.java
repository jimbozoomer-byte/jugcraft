package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSled;
import io.github.jimbozoomer.jugcraft.snowmobile.LanternHillRaceTests;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import io.github.jimbozoomer.jugcraft.town.WesternDistrict;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Opt-in ride and camera walkthrough of a disposable copy of the furnished western waterfront. */
public final class LanternHillWalkthrough implements FabricClientGameTest {
    private static Drive driving;

    @Override public void runTest(ClientGameTestContext c) {
        String saved = System.getenv("JUGCRAFT_LANTERN_HILL_SAVE");
        if (saved == null) return;
        var save = HarbourWalkthroughWorlds.furnishedSave(c, Path.of(saved));
        ServerTickEvents.START_LEVEL_TICK.register(level -> {
            var session = driving;
            if (session != null && session.sled.level() == level && !session.done) session.step();
        });
        try (var world = save.open()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("weather clear");
            server.runCommand("time set 3400");
            server.runCommand("forceload add 1128 465 1188 548");
            server.runOnServer(s -> {
                for (int x = 1128 >> 4; x <= (1188 >> 4); x++) for (int z = 465 >> 4; z <= (548 >> 4); z++)
                    s.overworld().getChunk(x, z);
            });
            server.runCommand("jugcraft town expansion lanternhill");
            server.runCommand("jugcraft town expansion lanternhill apply");
            var anchor = server.computeOnServer(s -> WesternDistrict.lanternHillOrigin(s.overworld()));
            if (anchor == null) throw new AssertionError("Western installation did not complete");
            server.runCommand("jugcraft town expansion lanternhill rollback");
            server.runOnServer(s -> { if (WesternDistrict.lanternHillOrigin(s.overworld()) != null) throw new AssertionError("Rollback"); });
            server.runCommand("jugcraft town expansion lanternhill apply");
            System.out.println("Lantern Hill installed, rolled back, and reinstalled on the furnished waterfront at "+anchor);
            var origin = Vec3.atLowerCornerOf(anchor);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> rack(s.getPlayerList().getPlayers().getFirst(), anchor, true));
            server.runCommand("gamemode spectator @p");
            var display = server.computeOnServer(s -> {
                var level = s.overworld();
                return List.of(park(HillSleds.RUNNER, level, origin.add(-135,-23,77.4), 0),
                        park(HillSleds.TOBOGGAN, level, origin.add(-133.1,-23,77.4), 0),
                        park(HillSleds.KICKSLED, level, origin.add(-131.25,-23,77.4), 0));
            });
            view(c,world,origin,"workshop",-134.5,-21.5,74,-126.6,-21.3,72.2);
            view(c,world,origin,"sleds",-135,-22.0,81,-132.9,-22.6,77.4);
            view(c,world,origin,"rack",-126.5,-21.7,73.7,-125.9,-21.4,70.8);
            view(c,world,origin,"course",-181,-14,112,-142,-31,104);
            view(c,world,origin,"fork",-145,-21,102,-137.5,-25.5,96.5);
            view(c,world,origin,"tow",-155.8,-44.7,143.5,-152,-45,136.5);
            server.runCommand("time set 13200");
            view(c,world,origin,"lanterns",-128.4,-23.0,95.0,-127.6,-21.1,105.5);
            server.runCommand("time set 3400");
            server.runOnServer(s -> display.forEach(HillSled::discard));

            var data = route();
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> rack(s.getPlayerList().getPlayers().getFirst(), anchor, false));
            // Keep real block collisions, hill physics, racing events and vehicle movement in the game loop.
            for (var lane : List.of("hairpin","tunnel")) {
                var points = new ArrayList<Vec3>();
                for (var part : List.of("lead",lane,"runout")) {
                    for (var point : data.getAsJsonObject("rideLines").getAsJsonArray(part)) {
                        var v = point.getAsJsonArray();
                        var p = origin.add(v.get(0).getAsDouble(),v.get(1).getAsDouble(),v.get(2).getAsDouble());
                        if (points.isEmpty() || !points.getLast().equals(p)) points.add(p);
                    }
                }
                server.runOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().getFirst();
                    var sled = launch(p, lane.equals("hairpin") ? HillSleds.RUNNER_ITEM : HillSleds.TOBOGGAN_ITEM, points.getFirst());
                    seat(p,sled);
                    driving = new Drive(sled,p,points,lane);
                });
                for (int i=0; i<28 && !server.computeOnServer(s -> driving.done); i++) c.waitTicks(40);
                server.runOnServer(s -> {
                    var drive = driving;
                    driving = null;
                    System.out.println("Lantern Hill "+lane+" ride: waypoint "+drive.index+"/"+drive.points.size()
                            +" in "+drive.ticks+" ticks; finished at "+drive.sled.position()+" target "+drive.points.getLast());
                    if (!drive.done) throw new AssertionError("Sled failed to reach the finish on "+lane+" at "+drive.sled.position());
                    LanternHillRaceTests.assertFinish(s.overworld(),lane,drive.sled.kind().id,drive.driver.getGameProfile().name());
                    drive.driver.stopRiding();
                    drive.sled.discard();
                });
            }
            server.runOnServer(s -> {
                var coordinates = data.getAsJsonArray("board");
                var pos = anchor.offset(coordinates.get(0).getAsInt(), coordinates.get(1).getAsInt(), coordinates.get(2).getAsInt());
                var player = s.getPlayerList().getPlayers().getFirst();
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
                player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.8, 180, 0);
                s.overworld().getBlockState(pos).useWithoutItem(s.overworld(), player, hit);
            });
            c.waitFor(mc -> mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.LanternHillBoardScreen,120);
            c.waitTicks(8);
            c.takeScreenshot("lantern_hill_records");
            c.runOnClient(mc -> mc.gui.screen().onClose());
            var tow = data.getAsJsonObject("rideLines").getAsJsonArray("tow");
            var bottom = tow.get(0).getAsJsonArray();
            var top = tow.get(tow.size()-1).getAsJsonArray();
            var feet = origin.add(bottom.get(0).getAsDouble(),bottom.get(1).getAsDouble(),bottom.get(2).getAsDouble());
            var summit = origin.add(top.get(0).getAsDouble(),top.get(1).getAsDouble(),top.get(2).getAsDouble());
            int sledID = server.computeOnServer(s -> {
                var level = s.overworld(); var p = s.getPlayerList().getPlayers().getFirst();
                var sled = park(HillSleds.KICKSLED,level,feet,180);
                seat(p,sled);
                var handle = BlockPos.containing(feet).above();
                var hit = new BlockHitResult(Vec3.atCenterOf(handle), Direction.SOUTH, handle, false);
                level.getBlockState(handle).useWithoutItem(level,p,hit);
                return sled.getId();
            });
            c.waitFor(mc -> mc.player.getVehicle() != null && mc.player.getVehicle().distanceToSqr(summit) < 1, 1250);
            server.runOnServer(s -> {
                var sled = (HillSled)s.overworld().getEntity(sledID);
                if (sled == null || sled.distanceToSqr(summit) > 1 || !sled.isVehicle())
                    throw new AssertionError("Tow failed to return the mounted sled");
                System.out.println("Goblin tow carried seated kicksled "+feet+" -> "+sled.position());
            });
        } finally { driving = null; }
        try (var world = save.open()) {
            world.getServer().runOnServer(s -> {
                if (WesternDistrict.lanternHillOrigin(s.overworld()) == null) throw new AssertionError("Course lost on world reload");
                var name = s.getPlayerList().getPlayers().getFirst().getGameProfile().name();
                LanternHillRaceTests.assertFinish(s.overworld(),"hairpin","red_runner_sled",name);
                LanternHillRaceTests.assertFinish(s.overworld(),"tunnel","wooden_toboggan",name);
            });
        }
    }

    private static void rack(ServerPlayer p,BlockPos origin,boolean fill) {
        var positions=route().getAsJsonArray("shelves");
        var kits=List.of(HillSleds.RUNNER_ITEM,HillSleds.TOBOGGAN_ITEM,HillSleds.KICKSLED_ITEM);
        for (int i=0;i<kits.size();i++) {
            var v=positions.get(i).getAsJsonArray();
            var pos=origin.offset(v.get(0).getAsInt(),v.get(1).getAsInt(),v.get(2).getAsInt());
            var item=kits.get(i);
            var held=fill?new net.minecraft.world.item.ItemStack(item):net.minecraft.world.item.ItemStack.EMPTY;
            p.setItemInHand(InteractionHand.MAIN_HAND,held);
            p.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+2,180,0);
            var hit=new BlockHitResult(Vec3.atCenterOf(pos).add(0,0,.49),Direction.SOUTH,pos,false);
            var result=net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p,p.level(),InteractionHand.MAIN_HAND,hit);
            var shelf=(net.minecraft.world.level.block.entity.ShelfBlockEntity)p.level().getBlockEntity(pos);
            boolean stored=shelf!=null && shelf.getItems().stream().anyMatch(stack->stack.is(item));
            if (!result.consumesAction() || stored!=fill || (!fill && !p.getMainHandItem().is(item)))
                throw new AssertionError("Public rack failed to exchange "+item+" at "+pos+": "+result);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static JsonObject route() {
        try (var in = Objects.requireNonNull(LanternHillWalkthrough.class.getResourceAsStream("/data/jugcraft/town/lantern_hill_route.json"))) {
            return JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) { throw new AssertionError(e); }
    }

    private static HillSled park(EntityType<HillSled> type,ServerLevel level,Vec3 at,float yaw) {
        var sled = Objects.requireNonNull(type.create(level,EntitySpawnReason.COMMAND));
        sled.snapTo(at.x,at.y+.03,at.z,yaw,0);
        if (!level.addFreshEntity(sled)) throw new AssertionError("Cannot stage "+type);
        return sled;
    }

    private static HillSled launch(ServerPlayer p, net.minecraft.world.item.Item kit, Vec3 at) {
        var level=p.level();
        p.snapTo(at.x+1.7, at.y, at.z, 0, 0);
        p.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(kit));
        var floor=BlockPos.containing(at.add(0,-.02,0));
        var hit=new BlockHitResult(at,Direction.UP,floor,false);
        var result=net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p,level,InteractionHand.MAIN_HAND,hit);
        if (!result.consumesAction() || !p.getMainHandItem().isEmpty()) throw new AssertionError("Public launch refused "+kit);
        var vehicles=level.getEntitiesOfClass(HillSled.class,net.minecraft.world.phys.AABB.ofSize(at,1.4,2,1.4),
                sled -> p.getUUID().equals(sled.owner()));
        if (vehicles.size()!=1) throw new AssertionError("Expected one deployed sled at the start");
        return vehicles.getFirst();
    }

    private static void seat(ServerPlayer p,HillSled sled) {
        p.stopRiding();
        p.snapTo(sled.getX(),sled.getY()+.1,sled.getZ(),sled.getYRot(),0);
        if (!sled.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO).consumesAction() || p.getVehicle()!=sled)
            throw new AssertionError("Cannot mount "+sled.getType());
    }

    private static final class Drive {
        final HillSled sled;
        final ServerPlayer driver;
        final List<Vec3> points;
        final String lane;
        int index=1,ticks;
        boolean done;
        Drive(HillSled sled,ServerPlayer driver,List<Vec3> points,String lane) { this.sled=sled; this.driver=driver; this.points=points; this.lane=lane; }

        void step() {
            ticks++;
            var pos = sled.position();
            while (index<points.size() && points.get(index).subtract(pos).horizontalDistance()<1.6) index++;
            if (LanternHillRaceTests.finished(driver.level(), lane, sled.kind().id, driver.getGameProfile().name())) {
                done=true;
                driver.setLastClientInput(Input.EMPTY);
                return;
            }
            var to=points.get(Math.min(index,points.size()-1)).subtract(pos);
            float delta=Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-to.x,to.z))-sled.getYRot());
            boolean brake = Math.abs(delta)>43 && sled.getDeltaMovement().horizontalDistance()>.20;
            driver.setLastClientInput(new Input(!brake,brake,delta < -3,delta > 3,false,false,false));
        }
    }

    private static void view(ClientGameTestContext c,TestSingleplayerContext world,Vec3 origin,String name,
                             double x,double y,double z,double tx,double ty,double tz) {
        var p=origin.add(x,y,z);
        double yaw=Math.toDegrees(Math.atan2(x-tx,tz-z));
        double pitch=Math.toDegrees(Math.atan2(y+1.62-ty,Math.hypot(tx-x,tz-z)));
        world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.3f %.3f %.3f %.1f %.1f",p.x,p.y,p.z,yaw,pitch));
        c.waitFor(mc -> mc.player.distanceToSqr(p)<.12,120);
        world.getConnection().waitForChunksRender(true,1600);
        c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        c.waitTicks(12);
        c.takeScreenshot("lantern_hill_"+name);
    }
}

