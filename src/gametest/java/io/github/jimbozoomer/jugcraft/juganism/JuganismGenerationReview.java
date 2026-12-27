package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.LargeGeneratorScreen;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGenerationGameTests.place;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;


import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.*;


public final class JuganismGenerationReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(4, 80, 8);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -12 78 -2 39 79 32 minecraft:polished_deepslate");
            server.runCommand("fill -8 80 1 36 89 1 minecraft:deepslate_bricks");
            server.runCommand("fill -8 82 1 36 82 1 minecraft:oxidized_cut_copper");
            server.runCommand("fill -8 84 1 36 87 1 minecraft:light_blue_stained_glass");
            server.runCommand("fill -8 83 2 36 83 2 minecraft:cut_copper");
            server.runCommand("fill -8 88 2 36 88 2 minecraft:polished_blackstone");
            for (int x = -6; x <= 34; x += 4) {
                server.runCommand("fill " + x + " 80 2 " + x + " 87 2 minecraft:polished_basalt");
                server.runCommand("setblock " + x + " 82 2 minecraft:ochre_froglight");
                server.runCommand("fill " + x + " 79 5 " + x + " 79 10 minecraft:deepslate_tiles");
                server.runCommand("fill " + (x + 1) + " 79 6 " + (x + 3) + " 79 10 minecraft:smooth_stone");
                server.runCommand("fill " + (x + 1) + " 79 11 " + (x + 3) + " 79 11 minecraft:yellow_terracotta");
            }
            server.runCommand("tp @p 9.4 81.8 14.7 157 17");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var level = s.overworld();
                var heat = place(level, RIG, Juganism.largeHeat, Direction.SOUTH);
                var burner = place(level, RIG.east(4), Juganism.largeGas, Direction.SOUTH);
                insert(heat.tank, FluidVariant.of(Fluids.LAVA), 210_000);
                insert(burner.tank, gas("ethylene"), 82_000);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(28);
            context.takeScreenshot("large_generators");
            server.runCommand("tp @p 4.6 82.8 2.8 -21 30");
            context.waitTicks(24);
            context.takeScreenshot("generator_ports");
            server.runCommand("gamemode creative @p");
            for (int i = 0; i < 2; i++) {
                int offset = i * 4;
                server.runCommand("tp @p " + (4.5 + offset) + " 80 12 180 5");
                context.waitTicks(7);
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (LargeGeneratorEntity)s.overworld().getBlockEntity(RIG.east(offset))));
                context.waitTicks(12);
                context.runOnClient(mc -> {
                    var menu = ((LargeGeneratorScreen)mc.gui.screen()).getMenu();
                    if (menu.amount() <= 65_535 || menu.stored() < 65_536 || menu.generated() < 1
                            || !menu.fuel().equals(offset == 0 ? "Lava" : "Ethylene"))
                        throw new AssertionError("Fuel gauge " + menu.amount() + " / " + menu.fuel() + " / " + menu.stored());
                });
                context.takeScreenshot(i == 0 ? "generator_heat" : "generator_gas");
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(4);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
