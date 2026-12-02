package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.HerobrineRenderer;
import io.github.jimbozoomer.jugcraft.client.TownDispatchScreen;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.Herobrine;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineDirector;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineEncounters;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineMarks;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineSurfacePlans;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import java.time.MonthDay;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Exercises the server's date, the replicated entity skin and the actual seasonal structures in a disposable world. */
public final class HerobrineGrinchClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var oldCamera = context.computeOnClient(c -> c.options.getCameraType());
        int oldFov = context.computeOnClient(c -> c.options.fov().get());
        boolean oldHidden = context.computeOnClient(c -> c.gui.hud.isHidden());
        try (var world = context.worldBuilder()
                .adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
            var server = world.getServer();
            world.getConnection().waitForChunksRender();
            BlockPos center = context.computeOnClient(c -> new BlockPos(c.player.getBlockX() + 1024, 220, c.player.getBlockZ() + 1024));
            int x = center.getX(), y = center.getY(), z = center.getZ();
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("weather clear");
            server.runCommand("time set noon");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
            server.runCommand("tp @p %s %d %s 180 2".formatted(x + 0.5, y, z + 16.5));
            context.runOnClient(c -> {
                c.options.setCameraType(CameraType.FIRST_PERSON);
                c.options.fov().set(30);
                if (!c.gui.hud.isHidden()) c.gui.hud.toggle();
            });
            context.waitTicks(30);
            world.getConnection().waitForChunksRender();
            server.runCommand("fill %d %d %d %d %d %d minecraft:snow_block".formatted(x - 22, y - 1, z - 25, x + 28, y - 1, z + 25));
            context.waitTicks(6);
            server.runCommand("tick freeze");
            captureWatcher(context, world, center, false);
            captureWatcher(context, world, center, true);
            server.runCommand("tick unfreeze");

            context.runOnClient(c -> c.options.fov().set(44));
            server.runCommand("tp @p %s %d %s 150 15".formatted(x + 8.5, y + 5, z + 14.5));
            for (String variant : new String[]{"crooked_ribbon_tree", "stolen_present_chimney", "sleigh_stash"}) {
                server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 8, y, z - 8, x + 8, y + 14, z + 8));
                server.runOnServer(s -> {
                    var plan = HerobrineSurfacePlans.plan(s.overworld(), center, variant, center.south(12), false);
                    if (plan == null) throw new AssertionError("Missing surface plan for " + variant);
                    var key = HerobrineMarks.buildNow(s.overworld(), plan);
                    var mark = HerobrineMarks.get(s).marks().get(key);
                    if (mark == null || !mark.finished()) throw new AssertionError("Incomplete seasonal build " + variant);
                });
                context.waitTicks(30);
                world.getConnection().waitForChunksRender();
                closeBulletin(context);
                context.takeScreenshot("grinch_" + variant);
            }
            System.out.println("GRINCH_CLIENT_PASS: two server-selected appearances and three rendered landmarks");
        } finally {
            context.runOnClient(c -> {
                c.options.setCameraType(oldCamera);
                c.options.fov().set(oldFov);
                if (oldHidden != c.gui.hud.isHidden()) c.gui.hud.toggle();
            });
        }
    }

    private static void captureWatcher(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at, boolean holiday) {
        AtomicInteger id = new AtomicInteger();
        world.getServer().runOnServer(s -> {
            JugcraftSeasons.setFixedDate(s, holiday ? MonthDay.of(12, 1) : MonthDay.of(11, 30));
            var p = s.getPlayerList().getPlayers().getFirst();
            var req = new HerobrineDirector.Request(p.getUUID(), Herobrine.Kind.DISTANT, HerobrineDirector.FORCED);
            var attempt = HerobrineEncounters.attemptAt(p, req, Vec3.atBottomCenterOf(at), Herobrine.Variant.WATCHER);
            if (!attempt.placed()) throw new AssertionError("Encounter refused " + attempt.failure());
            id.set(attempt.herobrine().getId());
        });
        context.waitFor(c -> c.level != null && c.level.getEntity(id.get()) instanceof Herobrine);
        context.runOnClient(c -> {
            var entity = (Herobrine) c.level.getEntity(id.get());
            if (!(c.getEntityRenderDispatcher().getRenderer(entity) instanceof HerobrineRenderer renderer))
                throw new AssertionError("Wrong watcher renderer");
            var state = renderer.createRenderState();
            renderer.extractRenderState(entity, state, 0);
            var expected = holiday ? Jugcraft.id("textures/entity/herobrine_grinch.png") : DefaultPlayerSkin.getDefaultTexture();
            if (!expected.equals(renderer.getTextureLocation(state))) throw new AssertionError("Expected " + expected);
            var eyes = Jugcraft.id(holiday ? "textures/entity/herobrine_grinch_eyes.png" : "textures/entity/herobrine_eyes.png");
            if (c.getResourceManager().getResource(eyes).isEmpty()) throw new AssertionError("Missing " + eyes);
        });
        // Move the camera after the valid distant encounter is frozen, so the face and costume fill the frame.
        world.getServer().runCommand("tp @p %s %d %s 180 5".formatted(at.getX() + 0.5, at.getY(), at.getZ() + 7.25));
        closeBulletin(context);
        context.waitTicks(10);
        context.takeScreenshot(holiday ? "grinch_december_first" : "herobrine_november_last");
        world.getServer().runOnServer(s -> s.overworld().getEntity(id.get()).discard());
        context.waitFor(c -> c.level.getEntity(id.get()) == null);
        world.getServer().runCommand("tp @p %s %d %s 180 2".formatted(at.getX() + 0.5, at.getY(), at.getZ() + 16.5));
    }

    private static void closeBulletin(ClientGameTestContext context) {
        context.runOnClient(c -> {
            if (c.gui.screen() instanceof TownDispatchScreen bulletin) bulletin.onClose();
        });
    }
}
