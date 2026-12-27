package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.JumpScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Real, windowed client review of private gates, coordinates and a distant terrain search. */
public final class JuganismJumpReview implements FabricClientGameTest {
    private static final BlockPos WEST = new BlockPos(6, 79, 8);
    private static final BlockPos EAST = WEST.east(8);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 80 4 24 80 4 minecraft:chiseled_stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 6 79 9 6 79 18 minecraft:smooth_stone");
            server.runCommand("fill 7 79 8 13 79 8 minecraft:smooth_stone");
            server.runCommand("tp @p 6.5 80 13.0 180 7");
            context.waitTicks(15);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var gate = JuganismTeleporterGameTests.build(level, WEST, Direction.EAST, player);

                gate.tune(3);
                var remote = new ItemStack(Juganism.quantumPortableTeleporter);
                Chargeable.setEnergy(remote, 975_000_000);
                player.setItemInHand(InteractionHand.MAIN_HAND, remote);
            });
            server.runCommand("gamemode survival @p");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(12);
            server.runOnServer(s -> Juganism.quantumPortableTeleporter.use(s.overworld(),
                    s.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND));
            context.waitTicks(12);
            context.clickScreenButton("F4");
            context.waitTicks(5);
            context.clickScreenButton("Check");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var screen = (JumpScreen)mc.gui.screen();
                if (screen.getMenu().state() != JumpMenu.State.READY || screen.getMenu().cost(0) != 10_000_000)
                    throw new AssertionError("Gate not ready " + screen.getMenu().state());
            });
            context.takeScreenshot("jump_gate");
            context.clickScreenButton("Jump");
            context.waitTicks(30);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                if (!player.blockPosition().equals(WEST.above()) || Chargeable.energy(player.getMainHandItem()) != 965_000_000)
                    throw new AssertionError("Gate jump failed");
                Juganism.quantumPortableTeleporter.use(player.level(), player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.clickScreenButton("Coordinates");
            context.waitTicks(4);
            context.runOnClient(mc -> {
                var screen = (JumpScreen)mc.gui.screen();
                int i = 0;
                for (var widget : screen.children()) if (widget instanceof net.minecraft.client.gui.components.EditBox box)
                    box.setValue(new String[]{"12", "80", "15"}[i++]);
            });
            context.waitTicks(5);
            context.clickScreenButton("Check");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((JumpScreen)mc.gui.screen()).getMenu();
                if (menu.state() != JumpMenu.State.READY || !menu.at().equals(new BlockPos(12, 80, 15)))
                    throw new AssertionError("Coordinates " + menu.state() + " " + menu.at());
            });
            context.takeScreenshot("jump_coordinates");
            context.clickScreenButton("Jump");
            context.waitTicks(32);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                if (!player.blockPosition().equals(new BlockPos(12, 80, 15)) || Chargeable.energy(player.getMainHandItem()) != 465_000_000)
                    throw new AssertionError("Coordinates jump failed");
                Juganism.quantumPortableTeleporter.use(player.level(), player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.clickScreenButton("Random");
            context.waitTicks(4);
            context.clickScreenButton("Search");
            context.waitTicks(5);
            boolean ready = false;
            for (int i = 0; i < 37 && !ready; i++) {
                ready = context.computeOnClient(mc -> ((JumpScreen)mc.gui.screen()).getMenu().state() == JumpMenu.State.READY);
                if (!ready) context.waitTicks(5);
            }
            context.takeScreenshot("jump_random");
            context.runOnClient(mc -> {
                var menu = ((JumpScreen)mc.gui.screen()).getMenu();
                if (menu.state() != JumpMenu.State.READY || menu.charge() != 465_000_000)
                    throw new AssertionError("Random check " + menu.state() + " " + menu.at());
            });
            context.clickScreenButton("Jump");
            context.waitTicks(25);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var target = player.blockPosition();
                double distance = Math.hypot(target.getX() - 12, target.getZ() - 15);
                if (distance < 1000 || distance > 8000 || Chargeable.energy(player.getMainHandItem()) != 215_000_000)
                    throw new AssertionError("Random jump " + distance + " " + target);
            });
            // Use an isolated destination chunk to verify the expiry clock and cross-world receipt.
            server.runCommand("execute in minecraft:the_nether run forceload add 0 0");
            context.waitTicks(32);
            var foot = new BlockPos(5, 79, 5);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var nether = s.getLevel(net.minecraft.world.level.Level.NETHER);
                nether.getChunkAt(foot);
                var gate = JuganismTeleporterGameTests.build(nether, foot, Direction.EAST, player);
                gate.tune(8);
                Juganism.quantumPortableTeleporter.use(player.level(), player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.clickScreenButton("F9");
            context.waitTicks(4);
            context.clickScreenButton("Check");
            context.waitTicks(12);
            int serial = context.computeOnClient(mc -> ((JumpScreen)mc.gui.screen()).getMenu().token());
            if (serial == 0) throw new AssertionError("No quote");
            context.waitTicks(202);
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var menu = (JumpMenu)p.containerMenu;
                menu.handle(p, new JumpMenu.Action(menu.containerId, JumpMenu.JUMP, serial, 0, 0, 0, false));
                if (menu.state() != JumpMenu.State.EXPIRED || Chargeable.energy(p.getMainHandItem()) != 215_000_000)
                    throw new AssertionError("Expired confirmation accepted");
            });
            context.clickScreenButton("Check");
            context.waitTicks(8);
            context.clickScreenButton("Jump");
            context.waitTicks(42);
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                if (p.level() != s.getLevel(net.minecraft.world.level.Level.NETHER) || !p.blockPosition().equals(foot.above())
                        || Chargeable.energy(p.getMainHandItem()) != 205_000_000 || p.getMainHandItem().get(Juganism.jumpMemory).channel() != 8)
                    throw new AssertionError("Nether gate or payment");
            });
            server.runCommand("execute in minecraft:the_nether run forceload remove 0 0");
        }
    }
}
