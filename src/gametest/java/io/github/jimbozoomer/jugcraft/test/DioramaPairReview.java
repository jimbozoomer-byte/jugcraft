package io.github.jimbozoomer.jugcraft.test;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.server.players.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Opt-in only, on disposable profiles. Run a lead and peer concurrently, then
 * reopen the closed peer directory as a different user and finally as the peer.
 * Read the uploaded coverage mask after each move, without requesting any tile.
 */
public final class DioramaPairReview extends PairedClients implements FabricClientGameTest {
    private static final Path DIR = Path.of(System.getProperty("pair.review"));
    private static final int SURFACE = Integer.MIN_VALUE;

    private static void await(ClientGameTestContext c, String marker) {
        c.waitFor(mc -> Files.exists(DIR.resolve(marker)), 12000);
    }

    private static void open(ClientGameTestContext c) {
        // This measures the rendered mask. Open the pinned screen directly
        // so an unrelated first-login overlay cannot swallow the map key.
        c.runOnClient(mc -> {
            try {
                System.out.println("[map-pair] opening from " + mc.gui.screen() + " as " + mc.player.getUUID());
                Class.forName("dev.diorama.ServerRules").getMethod("setAlwaysFogOfWar", boolean.class)
                        .invoke(null, true);
                mc.gui.setScreen((Screen) Class.forName("dev.diorama.MapScreen").getConstructor().newInstance());
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        c.waitFor(mc -> DioramaCoverageReview.snapshot(mc.gui.screen()) != null, 400);
        c.waitTicks(45);
    }

    private static void remember(ClientGameTestContext c, String key) {
        String coords = c.computeOnClient(mc -> {
            try {
                Object view = DioramaCoverageReview.get(mc.gui.screen(), "view");
                return DioramaCoverageReview.get(view, "centerU") + " " + DioramaCoverageReview.get(view, "centerV");
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        mark(key, coords);
    }

    private static void inspect(ClientGameTestContext c, String name, String key, boolean expect, boolean stress)
            throws IOException {
        String[] coords = Files.readString(DIR.resolve(key)).split(" ");
        double u = Double.parseDouble(coords[0]), v = Double.parseDouble(coords[1]);
        DioramaCoverageReview.aim(c, u, v, 1, SURFACE);
        c.waitTicks(80);
        String sample = c.computeOnClient(mc -> DioramaCoverageReview.snapshot(mc.gui.screen()));
        System.out.println("[map-pair] " + name + " " + u + " " + v + " " + sample);
        check(sample.contains("fogOption=true"), "Enable the visible fog overlay");
        c.takeScreenshot(name);
        check(sample.contains(expect ? "mask=255 " : "mask=0 "), name + " unexpected coverage " + sample);
        if (!stress) return;
        double[] levels = {.24, 2, .07, .38, .14, 1, .24, .08};
        for (int i = 0; i < 48; i++) {
            DioramaCoverageReview.aim(c, u + (i % 5 - 2) * 2, v, levels[i % levels.length], SURFACE);
            c.waitTicks(1);
            String current = c.computeOnClient(mc -> DioramaCoverageReview.snapshot(mc.gui.screen()));
            check(expect ? !current.contains("mask=0 ") && !current.contains("mask=pending")
                         : current.contains("mask=0 "), name + " zoom " + i + " " + current);
        }
        System.out.println("[map-pair] " + name + " 48 reversals passed");
    }

    private static void reconnect(ClientGameTestContext c, String phase) throws IOException {
        await(c, "reconnect");
        String host = "127.0.0.1:" + Files.readString(DIR.resolve("port"));
        c.runOnClient(mc -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(host),
                new ServerData("Local test", host, ServerData.Type.OTHER), false, null));
        c.waitFor(mc -> mc.level != null && mc.player != null, 2400);
        c.waitTicks(55);
        open(c);
        inspect(c, phase + "_west", "west", false, false);
        inspect(c, phase + "_east", "east", phase.equals("return") || Boolean.getBoolean("map.shared"), true);
        DioramaCoverageReview.closeMap(c);
        c.runOnClient(mc -> { mc.disconnectWithSavingScreen(); mc.gui.setScreen(new TitleScreen()); });
        c.waitFor(mc -> mc.level == null, 600);
        mark(phase, "passed");
    }

    private static void compare(ClientGameTestContext c, boolean west) throws IOException {
        String here = west ? "west" : "east", away = west ? "east" : "west";
        open(c);
        remember(c, here);
        await(c, away);
        inspect(c, here + "_own", here, true, true);
        inspect(c, here + "_other", away, false, true);
        DioramaCoverageReview.closeMap(c);
        mark(here + "_checked", "passed");
    }

    @Override public void runTest(ClientGameTestContext c) {
        try {
            String phase = System.getProperty("map.phase", "first");
            if (!phase.equals("first")) {
                reconnect(c, phase);
                return;
            }
            if (Boolean.getBoolean("pair.peer")) {
                join(c);
                await(c, "survey");
                compare(c, false);
                await(c, "home");
                leave(c);
                return;
            }
            var settings = loopback();
            settings.setProperty("server-port", Integer.toString(Integer.getInteger("map.port", 25749)));
            settings.setProperty("level-type", "minecraft:flat");
            settings.setProperty("generate-structures", "false");
            try (var w = c.worldBuilder().createServer(settings); var connection = w.connect()) {
                connection.waitForChunksRender();
                invite(c, w);
                w.runOnServer(s -> s.getPlayerList().getWhiteList().add(
                        new UserWhiteListEntry(NameAndId.createOffline("OtherWalker"))));
                // Stream two disjoint strips while both players are online.
                // A third user starts near spawn, far outside either sample.
                for (int step = 0; step < 13; step++) {
                    int distance = 896 + 128 * step;
                    w.runOnServer(s -> {
                        for (var p : s.getPlayerList().getPlayers()) {
                            p.setGameMode(GameType.CREATIVE);
                            int x = p.getScoreboardName().equals("EchoPeer") ? distance : -distance;
                            var level = s.overworld();
                            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, 256);
                            p.teleportTo(level, x + .5, y + 1, 256.5, Set.of(), 0, 10, true);
                        }
                    });
                    c.waitTicks(52);
                }
                c.waitTicks(130);
                mark("survey", "ready");
                compare(c, true);
                await(c, "east_checked");
                w.runOnServer(s -> {
                    var level = s.overworld();
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 16, 16);
                    for (var p : s.getPlayerList().getPlayers())
                        p.teleportTo(level, 16.5, y + 1, 16.5, Set.of(), 0, 10, true);
                });
                c.waitTicks(60);
                mark("home", "ready");
                await(c, "left");
                mark("reconnect", "ready");
                await(c, "switch");
                await(c, "return");
            }
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }
}
