package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.snowmobile.IceSkiff;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Actual rider inputs cross a melt pool, rejoin the ice and round a turn through the yaw wrap. */
public final class IceSkiffClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().adjustSettings(s -> {
            for (var p : s.getNormalPresetList()) if (p.preset().is(WorldPresets.FLAT)) s.setWorldType(p);
            s.setGenerateStructures(false);
        }).create()) {
            var host = world.getServer();
            host.runCommand("gamemode creative @a");
            host.runCommand("tp @a 0 201 0 90 0");
            c.waitTicks(15);
            world.getConnection().waitForChunksRender();
            host.runCommand("fill -25 199 -45 25 200 12 packed_ice");
            host.runCommand("fill -6 200 -11 6 200 -5 water");
            host.runCommand("summon jugcraft:ice_racing_boat_50cc 0 201 0 {Rotation:[180f,0f]}");
            host.runCommand("ride @p mount @e[type=jugcraft:ice_racing_boat_50cc,limit=1]");
            c.waitFor(mc -> mc.player.getVehicle() instanceof IceSkiff, 160);
            c.waitTicks(8);
            c.getInput().holdKey(o -> o.keyUp);
            c.waitTicks(45);
            host.runOnServer(s -> {
                var boat = s.getPlayerList().getPlayers().getFirst().getVehicle();
                if (boat != null) io.github.jimbozoomer.jugcraft.Jugcraft.LOGGER.info("Ice crossing at {} heading {}",boat.position(),boat.getYRot());
            });
            c.waitFor(mc -> mc.player.getVehicle() instanceof IceSkiff b && b.getZ() < -16 && b.getY() >= 200.99, 240);
            c.getInput().holdKey(o -> o.keyRight);
            c.waitFor(mc -> mc.player.getVehicle() instanceof IceSkiff b && Mth.wrapDegrees(b.getYRot()-180) > 60, 80);
            c.getInput().releaseKey(o -> o.keyRight);
            c.getInput().releaseKey(o -> o.keyUp);
            c.getInput().holdKey(o -> o.keyJump);
            c.waitTicks(25);
            c.runOnClient(mc -> {
                var boat = mc.player.getVehicle();
                if (boat == null || Math.abs(Mth.wrapDegrees(mc.player.getYRot()-boat.getYRot())) > 10)
                    throw new AssertionError("Driver should follow the turn across 180 degrees");
            });
            c.getInput().releaseKey(o -> o.keyJump);
            c.getInput().holdKey(o -> o.keyShift);
            c.waitFor(mc -> !mc.player.isPassenger(), 60);
        } finally {
            c.getInput().releaseKey(o -> o.keyUp);
            c.getInput().releaseKey(o -> o.keyRight);
            c.getInput().releaseKey(o -> o.keyJump);
            c.getInput().releaseKey(o -> o.keyShift);
        }
    }
}
