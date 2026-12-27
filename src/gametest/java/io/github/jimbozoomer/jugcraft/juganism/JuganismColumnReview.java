package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismColumnReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(6, 80, 8);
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
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 8 8 79 8 minecraft:smooth_stone");


            server.runCommand("tp @p 8.85 80 12.0 157 10");
            server.runCommand("setblock 8 82 8 minecraft:polished_deepslate");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var left = JuganismColumnGameTests.place(player, RIG, Juganism.centrifuge);
                left.energy().setAmount(80_000);
                var right = JuganismColumnGameTests.place(player, RIG.east(2), Juganism.activator);
                JuganismColumnGameTests.feed(left, "nuclear_waste", 9000);
                JuganismColumnGameTests.feed(right, "nuclear_waste", 9000);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(25);
            server.runOnServer(s -> {
                var right = (GasProcessEntity)s.overworld().getBlockEntity(RIG.east(2));
                if (right.port(Direction.SOUTH).getAmount() != 0) throw new AssertionError("Worked under roof");
            });
            server.runCommand("setblock 8 82 8 minecraft:air");
            context.waitTicks(21);
            context.takeScreenshot("columns");
            for (int offset : new int[]{0, 2}) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (GasProcessEntity)s.overworld().getBlockEntity(RIG.east(offset))));
                context.waitTicks(9);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof GasProcessScreen screen)) throw new AssertionError("Column screen");
                    var menu = screen.getMenu();
                    if (menu.amount(1) <= 0 || menu.cycles() == 0 || menu.getSlot(1).isActive() != (offset == 0))
                        throw new AssertionError("No delivery " + menu.status() + " " + menu.amount(1));
                });
                context.takeScreenshot(offset == 0 ? "centrifuge" : "activator");
                if (offset == 2) {
                    server.runCommand("time set midnight");
                    context.waitTicks(27);
                    context.runOnClient(mc -> {
                        var screen = (GasProcessScreen)mc.gui.screen();
                        if (screen.getMenu().status() != GasProcessEntity.Status.SHADED)
                            throw new AssertionError("Daylight required: " + screen.getMenu().status());
                    });
                    context.takeScreenshot("activator_night");
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
