package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.agriculture.Reindeer;
import io.github.jimbozoomer.jugcraft.botany.BotanicalPixie;
import io.github.jimbozoomer.jugcraft.client.BotanicalGeometryChecks;
import io.github.jimbozoomer.jugcraft.client.BotanicalPixieRenderer;
import io.github.jimbozoomer.jugcraft.client.ReindeerRenderer;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Exercises the real resource reload, entity renderer registry and animal variants in one world. */
public final class ReindeerReview implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext client) {
        var loader = FabricLoader.getInstance();
        boolean iris = loader.isModLoaded("iris");
        boolean sodium = loader.isModLoaded("sodium");
        if (Boolean.getBoolean("jugcraft.test.requireStockRenderer") && (iris || sodium)) {
            throw new AssertionError("The stock-client profile contains an optional renderer");
        }

        try (var world = client.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("time set 3200");
            server.runCommand("weather clear");
            server.runCommand("forceload add -16 -16 47 31");
            int floor = server.computeOnServer(s ->
                    s.overworld().getHeight(Heightmap.Types.WORLD_SURFACE, 15, 8) - 1);
            Scene scene = new Scene(client, world, floor);
            boolean hideHud = client.computeOnClient(mc -> !mc.gui.hud.isHidden());
            try {
                if (hideHud) client.runOnClient(mc -> mc.gui.hud.toggle());
                scene.setUp();
                scene.camera(15.95, 1.95, 10.96, 14.5, 2.15, 8.2);
                var reload = client.computeOnClient(mc -> mc.reloadResourcePacks());
                client.waitFor(mc -> reload.isDone(), 3600);
                reload.join();
                // The reload future can finish while the logo is still fading over the world.
                client.waitFor(mc -> mc.gui.overlay() == null && mc.gui.screen() == null, 600);
                client.runOnClient(BotanicalGeometryChecks::verify);
                scene.verifyHerd();
                scene.photo("reindeer_piebald");
                scene.camera(16.3, 2.40, 13.75, 15.0, 2.05, 7.6);
                scene.photo("reindeer_herd");
                scene.camera(20.7, 2.03, 9.30, 18.0, 2.12, 7.2);
                scene.photo("reindeer_russet");

                var owner = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getStringUUID());
                server.runCommand(String.format(Locale.ROOT,
                        "summon jugcraft:botanical_pixie 20.7 %d 10.8 {friendly:1b,summoner:\"%s\",pixie_age:0}",
                        floor + 2, owner));
                client.waitFor(mc -> {
                    if (mc.level == null) return false;
                    for (var e : mc.level.entitiesForRendering()) {
                        if (e instanceof BotanicalPixie pixie)
                            return mc.getEntityRenderDispatcher().getRenderer(pixie) instanceof BotanicalPixieRenderer
                                    && !pixie.getName().getString().equals(pixie.getType().getDescriptionId());
                    }
                    return false;
                }, 180);
                client.waitTicks(10);
            } finally {
                if (hideHud) client.runOnClient(mc -> mc.gui.hud.toggle());
            }
        }
        System.out.println("REINDEER_REVIEW PASS iris=" + iris + " sodium=" + sodium
                + " resource reload, botanical models and pixie renderer, reindeer adults and calf");
    }

    private record Scene(ClientGameTestContext client, TestSingleplayerContext world, int floor) {
        void fill(int x, int y, int z, int x2, int y2, int z2, String block) {
            world.getServer().runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s",
                    x, floor + y, z, x2, floor + y2, z2, block));
        }

        void setUp() {
            fill(-14, 0, -15, 46, 0, 30, "minecraft:snow_block");
            // Establish a taiga treeline behind the animals, leaving their feet and antlers readable.
            for (int[] p : new int[][]{{-2, 4}, {2, -4}, {7, -7}, {13, -5}, {18, -10},
                    {24, -7}, {29, -3}, {34, 0}, {1, 14}, {-3, -9}, {8, -13}, {21, -15}}) {
                String at = p[0] + " " + floor + " " + p[1];
                world.getServer().runCommand("setblock " + at + " minecraft:grass_block");
                world.getServer().runCommand("place feature minecraft:spruce " + p[0] + " " + (floor+1) + " " + p[1]);
            }
            summon(14.5, 8.2, -67, "russet:0b,red_nose:0b");
            summon(18.0, 7.2, 18, "russet:1b,red_nose:1b");
            summon(12.0, 7.7, -27, "russet:0b,red_nose:0b,Age:-24000");
        }

        void summon(double x, double z, int yaw, String traits) {
            world.getServer().runCommand(String.format(Locale.ROOT,
                    "summon jugcraft:reindeer %.2f %d %.2f {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f],%s}",
                    x, floor + 1, z, yaw, traits));
        }

        void verifyHerd() {
            client.waitFor(mc -> {
                int traits = 0;
                for (var e : mc.level.entitiesForRendering()) {
                    if (!(e instanceof Reindeer deer)) continue;
                    if (!(mc.getEntityRenderDispatcher().getRenderer(deer) instanceof ReindeerRenderer)) return false;
                    if (deer.isBaby()) traits |= 1;
                    else if (deer.isRusset() && deer.hasRedNose()) traits |= 2;
                    else if (!deer.isRusset() && !deer.hasRedNose()) traits |= 4;
                }
                return traits == 7;
            }, 240);
        }

        void camera(double x, double eye, double z, double tx, double ty, double tz) {
            double feet = floor + eye - 1.62;
            double yaw = Math.toDegrees(Math.atan2(x - tx, tz - z));
            double pitch = Math.toDegrees(Math.atan2(eye - ty, Math.hypot(tx - x, tz - z)));
            world.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f",
                    x, feet, z, yaw, pitch));
            client.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x, feet, z) < .1, 180);
        }

        void photo(String name) {
            world.getConnection().waitForClientboundPackets();
            client.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(new BlockPos(14, floor + 1, 8), 0L), 600);
            client.waitTicks(12);
            client.takeScreenshot(name);
        }
    }
}
