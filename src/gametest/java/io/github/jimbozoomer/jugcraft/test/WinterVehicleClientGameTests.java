package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicles;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** Both complete Gecko machines on snow, including a real player's occupied and moving saddle. */
public final class WinterVehicleClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        boolean hidden = context.computeOnClient(client -> client.gui.hud.isHidden());
        CameraType originalCamera = context.computeOnClient(client -> client.options.getCameraType());
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            var presets = settings.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET);
            settings.setWorldType(new WorldCreationUiState.WorldTypeEntry(presets.getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            TestServerContext server = world.getServer();
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("weather clear");
            server.runCommand("time set noon");
            server.runCommand("gamemode spectator @p");
            context.runOnClient(client -> {
                if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
                client.options.setCameraType(CameraType.FIRST_PERSON);
            });
            BlockPos center = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());
            BlockPos bike = center.offset(-4, 0, 0);
            BlockPos sled = center.offset(4, 0, 0);
            int[] ids = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-14, -1, -10), center.offset(14, -1, 20))) {
                    level.setBlockAndUpdate(pos, Blocks.SNOW_BLOCK.defaultBlockState());
                }
                return new int[]{park(level, SnowVehicles.BIKE, bike), park(level, SnowVehicles.SLED, sled)};
            });
            context.waitFor(client -> client.level.getEntity(ids[0]) instanceof SnowVehicle
                    && client.level.getEntity(ids[1]) instanceof SnowVehicle
                    && client.level.getBlockState(bike.below()).is(Blocks.SNOW_BLOCK));
            for (int i = 0; i < ids.length; i++) {
                BlockPos pos = i == 0 ? bike : sled;
                String name = i == 0 ? SnowVehicles.BIKE_ID : SnowVehicles.SLED_ID;
                double side = i == 0 ? -1 : 1;
                camera(server, pos, side * 2.45, .10, 2.50);
                context.waitTicks(14);
                WinterPreview.capture(context, "jugcraft_" + name + "_front");
                camera(server, pos, side * 3.05, -.23, -.55);
                context.waitTicks(10);
                WinterPreview.capture(context, "jugcraft_" + name + "_side");
            }
            server.runCommand("gamemode creative @p");
            for (int id : ids) {
                boolean ridingBike = id == ids[0];
                String name = ridingBike ? SnowVehicles.BIKE_ID : SnowVehicles.SLED_ID;
                server.runOnServer(s -> {
                    var pilot = s.getPlayerList().getPlayers().getFirst();
                    var vehicle = (SnowVehicle) s.overworld().getEntity(id);
                    pilot.stopRiding();
                    pilot.teleportTo(vehicle.getX() + 1.5, vehicle.getY(), vehicle.getZ());
                    pilot.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    vehicle.interact(pilot, InteractionHand.MAIN_HAND, Vec3.ZERO);
                    if (pilot.getVehicle() != vehicle) throw new AssertionError("Could not board " + name);
                });
                context.waitFor(client -> client.player.getVehicle() instanceof SnowVehicle mount && mount.getId() == id);
                context.runOnClient(client -> {
                    client.options.setCameraType(CameraType.FIRST_PERSON);
                    if (client.gui.hud.isHidden()) client.gui.hud.toggle();
                    client.gui.hud.getChat().clearMessages(true);
                    client.player.setXRot(32);
                    client.player.turn(500, 0);
                    var vehicle = client.player.getVehicle();
                    if (Math.abs(net.minecraft.util.Mth.wrapDegrees(client.player.getYRot() - vehicle.getYRot())) > .01F
                            || Math.abs(client.player.getXRot() - 32) > .01F) {
                        throw new AssertionError("Horizontal look lock and vertical look failed on " + name);
                    }
                    WinterVehicleRiderChecks.check(client);
                });
                // Let the mount instruction fade so the grips and sleeves are visible in the capture.
                context.waitTicks(65);
                WinterPreview.capture(context, "jugcraft_" + name + "_cockpit");
                context.runOnClient(client -> {
                    if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
                    client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    client.player.setXRot(-7);
                });
                context.waitTicks(6);
                WinterPreview.capture(context, "jugcraft_" + name + "_rider");
                context.getInput().holdKey(options -> options.keyUp);
                context.getInput().holdKey(options -> options.keyLeft);
                context.waitFor(client -> client.player.getVehicle() instanceof SnowVehicle mount && mount.moving()
                        && mount.steering(1) < -.15F && mount.signedSpeed(1) > .18F);
                context.waitTicks(5);
                WinterPreview.capture(context, "jugcraft_" + name + "_driving");
                context.getInput().releaseKey(options -> options.keyUp);
                context.getInput().holdKey(options -> options.keyJump);
                context.waitFor(client -> client.player.getVehicle() instanceof SnowVehicle mount
                        && mount.loadTransfer(1) < -.12F);
                context.getInput().releaseKey(options -> options.keyLeft);
                context.getInput().releaseKey(options -> options.keyJump);
            }
            nightEquipment(context, server, bike, sled, ids);
        } finally {
            context.getInput().releaseKey(options -> options.keyJump);
            context.getInput().releaseKey(options -> options.keyUp);
            context.getInput().releaseKey(options -> options.keyDown);
            context.getInput().releaseKey(options -> options.keyLeft);
            context.runOnClient(client -> {
                client.options.setCameraType(originalCamera);
                if (client.gui.hud.isHidden() != hidden) client.gui.hud.toggle();
            });
        }
    }

    private static void nightEquipment(ClientGameTestContext context, TestServerContext server,
                                      BlockPos bike, BlockPos sled, int[] ids) {
        server.runCommand("time set midnight");
        server.runOnServer(s -> {
            var level = s.overworld();
            s.getPlayerList().getPlayers().getFirst().stopRiding();
            for (int i = 0; i < ids.length; i++) {
                var vehicle = (SnowVehicle) level.getEntity(ids[i]);
                var at = i == 0 ? bike : sled;
                vehicle.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
                vehicle.setDeltaMovement(Vec3.ZERO);
            }
            for (var at : BlockPos.betweenClosed(bike.offset(0, 0, 7), bike.offset(2, 1, 7))) {
                level.setBlockAndUpdate(at, Blocks.STONE_BRICKS.defaultBlockState());
            }
        });

        // The same spectator, camera, wall, moon and empty-looking vehicle in both photographs.
        server.runCommand("gamemode spectator @p");
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f -17 15",
                bike.getX() - 2.8, bike.getY() + 1.5, bike.getZ() - 4.7));
        context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
        context.waitTicks(30);
        var off = WinterPreview.capture(context, "jugcraft_headlight_wall_off");
        int standId = server.computeOnServer(s -> {
            var level = s.overworld();
            var passenger = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
            passenger.snapTo(Vec3.atBottomCenterOf(bike), 0, 0);
            passenger.setInvisible(true);
            passenger.setNoGravity(true);
            level.addFreshEntity(passenger);
            if (!passenger.startRiding(level.getEntity(ids[0]), true, false))
                throw new AssertionError("Could not occupy bike for the fixed-camera headlight comparison");
            return passenger.getId();
        });
        context.waitFor(c -> c.level.getEntity(ids[0]).isVehicle());
        context.waitTicks(12);
        var on = WinterPreview.capture(context, "jugcraft_headlight_wall_on");
        server.runOnServer(s -> s.overworld().getEntity(standId).discard());
        server.runCommand("gamemode creative @p");

        for (int id : ids) {
            var name = id == ids[0] ? SnowVehicles.BIKE_ID : SnowVehicles.SLED_ID;
            server.runOnServer(s -> {
                var pilot = s.getPlayerList().getPlayers().getFirst();
                var vehicle = (SnowVehicle) s.overworld().getEntity(id);
                pilot.stopRiding();
                pilot.teleportTo(vehicle.getX() + 1.5, vehicle.getY(), vehicle.getZ());
                vehicle.interact(pilot, InteractionHand.MAIN_HAND, Vec3.ZERO);
            });
            context.waitFor(c -> c.player.getVehicle() instanceof SnowVehicle v && v.getId() == id);
            context.runOnClient(c -> {
                c.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                if (!c.gui.hud.isHidden()) c.gui.hud.toggle();
                c.player.setXRot(10);
            });
            context.waitTicks(12);
            var running = WinterPreview.capture(context, "jugcraft_" + name + "_night_running");
            context.getInput().holdKey(o -> o.keyJump);
            context.waitFor(c -> c.player.getVehicle() instanceof SnowVehicle v && v.braking());
            context.waitTicks(2);
            var brake = WinterPreview.capture(context, "jugcraft_" + name + "_night_brake");
            assertStopLampBrightens(running, brake);
            context.getInput().releaseKey(o -> o.keyJump);
            context.runOnClient(c -> {
                c.options.setCameraType(CameraType.FIRST_PERSON);
                if (c.gui.hud.isHidden()) c.gui.hud.toggle();
                c.gui.hud.getChat().clearMessages(true);
                c.player.setXRot(50);
            });
            context.waitTicks(65);
            WinterPreview.capture(context, "jugcraft_" + name + "_night_dash_idle");
            context.getInput().holdKey(o -> o.keyUp);
            context.waitFor(c -> c.player.getVehicle() instanceof SnowVehicle v && v.groundSpeed(1) > .15F);
            var speed = WinterPreview.capture(context, "jugcraft_" + name + "_night_dash_speed");
            context.getInput().releaseKey(o -> o.keyUp);
            if (id == ids[1]) {
                context.getInput().holdKey(o -> o.keyDown);
                context.waitFor(c -> c.player.getVehicle() instanceof SnowVehicle v && v.signedSpeed(1) < -.08F);
                var reverse = WinterPreview.capture(context, "jugcraft_" + name + "_night_dash_reverse");
                context.getInput().releaseKey(o -> o.keyDown);
                assertSledNeedleVisible(speed);
                assertSledNeedleVisible(reverse);
            }
        }
        assertTrailBrighter(off, on);
    }

    private static void assertSledNeedleVisible(Path capture) {
        try {
            var frame = ImageIO.read(capture.toFile());
            int red = 0;
            // At 50 degrees the sled's gauge sits left of centre within the handlebar grips.
            for (int y = frame.getHeight()*40/100; y < frame.getHeight()*62/100; y++) {
                for (int x = frame.getWidth()*42/100; x < frame.getWidth()/2; x++) {
                    int rgb = frame.getRGB(x,y);
                    if ((rgb >> 16 & 255) > 222 && (rgb >> 8 & 255) < 144 && (rgb & 255) < 127)
                        red++;
                }
            }
            if (red < frame.getWidth()*frame.getHeight()/30000)
                throw new AssertionError("Speedometer needle hidden behind its own face: " + capture);
        } catch (IOException e) {
            throw new AssertionError("Could not read speedometer capture", e);
        }
    }

    private static void assertStopLampBrightens(Path running, Path brake) {
        try {
            var before = ImageIO.read(running.toFile());
            var after = ImageIO.read(brake.toFile());
            int lit = 0;
            for (int y = before.getHeight()*2/3; y < before.getHeight()*4/5; y++) {
                for (int x = before.getWidth()*46/100; x < before.getWidth()*54/100; x++) {
                    int rgb = after.getRGB(x,y), red = rgb >> 16 & 255;
                    if (red > (before.getRGB(x,y) >> 16 & 255) + 25 && red > (rgb >> 8 & 255)*1.4)
                        lit++;
                }
            }
            if (lit < before.getWidth()*before.getHeight()/30000)
                throw new AssertionError("Brake lamp did not brighten from the chase camera: " + brake);
        } catch (IOException e) {
            throw new AssertionError("Could not read stop lamp comparison", e);
        }
    }

    private static void assertTrailBrighter(Path off, Path on) {
        try {
            var dark = ImageIO.read(off.toFile());
            var lit = ImageIO.read(on.toFile());
            int brighter = 0;
            for (int y = dark.getHeight() / 3; y < dark.getHeight() * 3 / 4; y++) {
                for (int x = dark.getWidth() / 3; x < dark.getWidth() * 3 / 4; x++) {
                    if ((lit.getRGB(x,y) >> 8 & 255) - (dark.getRGB(x,y) >> 8 & 255) > 16) brighter++;
                }
            }
            if (brighter < dark.getWidth() * dark.getHeight() / 500)
                throw new AssertionError("Headlight did not brighten the snowy lane at the wall; changed pixels: " + brighter);
        } catch (IOException e) {
            throw new AssertionError("Could not read headlight comparison", e);
        }
    }

    private static int park(ServerLevel level, EntityType<SnowVehicle> type, BlockPos pos) {
        SnowVehicle vehicle = type.create(level, EntitySpawnReason.COMMAND);
        if (vehicle == null) throw new AssertionError("Could not create " + type);
        vehicle.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        level.addFreshEntity(vehicle);
        return vehicle.getId();
    }

    private static void camera(TestServerContext server, BlockPos pos, double dx, double dy, double dz) {
        double x = pos.getX() + .5, y = pos.getY(), z = pos.getZ() + .5;
        double yaw = Math.toDegrees(Math.atan2(dx, -dz));
        double pitch = Math.toDegrees(Math.atan2(dy + 1.62 - .59, Math.hypot(dx, dz)));
        server.runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.3f %.3f",
                x + dx, y + dy, z + dz, yaw, pitch));
    }
}
