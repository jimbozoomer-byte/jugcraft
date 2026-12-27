package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.QuantumScreen;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismQuantumReview implements FabricClientGameTest {
    private static final BlockPos PORT = new BlockPos(6, 80, 8);
    private static final BlockPos REMOTE = new BlockPos(2, 80, 2);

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
            server.runCommand("fill 4 79 8 8 79 8 minecraft:smooth_stone");
            server.runCommand("tp @p 7.65 80 10.4 149 26");
            server.runCommand("execute in minecraft:the_nether run forceload add 0 0");
            context.waitTicks(20);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var nether = s.getLevel(Level.NETHER);
                nether.getChunkAt(REMOTE);
                var sender = JuganismQuantumGameTests.place(nether, REMOTE, player);
                var receiver = JuganismQuantumGameTests.place(s.overworld(), PORT, player);
                receiver.configure(Line.ENERGY, 1 + Direction.DOWN.ordinal());
                receiver.configure(Line.LIQUID, 1 + Direction.WEST.ordinal());
                receiver.configure(Line.CHEMICAL, QuantumEntity.CLOSED);
                receiver.configure(Line.HEAT, 1 + Direction.NORTH.ordinal());
                JuganismQuantumGameTests.fill(sender, true);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(25);
            context.takeScreenshot("entangloporter");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .openMenu((QuantumEntity)s.overworld().getBlockEntity(PORT)));
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof QuantumScreen screen) || screen.getMenu().amount(Line.ENERGY) != 123_456_789
                        || screen.getMenu().amount(Line.ITEMS) != 37 || screen.getMenu().amount(Line.LIQUID) != 2000)
                    throw new AssertionError("Shared channel status");
            });
            context.takeScreenshot("quantum_buffers");
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(PORT.below(), Blocks.BARREL.defaultBlockState()));
            context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(((QuantumScreen)mc.gui.screen()).getMenu().containerId, 5));
            context.waitTicks(20);
            server.runOnServer(s -> {
                var sender = (QuantumEntity)s.getLevel(Level.NETHER).getBlockEntity(REMOTE);
                var barrel = (Container)s.overworld().getBlockEntity(PORT.below());
                if (sender.link().items.amount != 0 || barrel.getItem(0).getCount() != 37)
                    throw new AssertionError("Cross-world extraction");
            });
            context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(((QuantumScreen)mc.gui.screen()).getMenu().containerId, 1));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((QuantumScreen)mc.gui.screen()).getMenu();
                if (menu.frequency() != 1 || menu.amount(Line.ENERGY) != 0 || menu.amount(Line.HEAT) != 300)
                    throw new AssertionError("Changing frequency");
            });
            context.takeScreenshot("quantum_empty");
            context.runOnClient(mc -> { mc.gui.screen().onClose(); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("execute in minecraft:the_nether run forceload remove 0 0");
        }
    }
}
