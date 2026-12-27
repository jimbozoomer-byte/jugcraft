package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.SeparatorScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismLargeGameTests.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;


import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.*;


public final class JuganismLargeReview implements FabricClientGameTest {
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
            server.runCommand("tp @p 11.7 82.2 14.8 154 19");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var level = s.overworld();
                var machines = new FluidWorkshopBlock[]{Juganism.largeSeparator, large(GasProcessBlock.Kind.INFUSING),
                        large(GasProcessBlock.Kind.MIXING), large(GasProcessBlock.Kind.ROTARY), large(GasProcessBlock.Kind.ACTIVATING),
                        Juganism.largeSynthesizer};
                for (int i = 0; i < machines.length; i++) {
                    var unit = place(level, RIG.east(4 * i), machines[i], Direction.SOUTH);
                    if (i < 4) {
                        unit.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
                        unit.energy().setAmount(40_960_000);
                    }
                    switch (i) {
                        case 0 -> insert(unit.gauge(0), FluidVariant.of(Fluids.WATER), 23_000_000);
                        case 1 -> {
                            insert(unit.gauge(0), gas("hydrogen"), 3_000_000);
                            insert(unit.gauge(1), gas("chlorine"), 4_500_000);
                        }
                        case 2 -> {
                            insert(unit.gauge(0), gas("pigment_white"), 8_000_000);
                            insert(unit.gauge(1), gas("pigment_black"), 7_100_000);
                            unit.setItem(0, new ItemStack(Juganism.speedUpgrade, 4));
                        }
                        case 3 -> insert(unit.gauge(1), FluidVariant.of(Fluids.WATER), 9_800_000);
                        case 4 -> insert(unit.gauge(0), gas("lithium_vapor"), 8_000_000);
                        case 5 -> {
                            insert(unit.gauge(0), gas("antimatter"), 8_000);
                            unit.energy().setAmount(LargeMachine.SYNTHESIS_JE);
                            unit.setItem(2, new ItemStack(net.minecraft.world.item.Items.COAL, 64));
                        }
                    }
                }
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(35);
            context.takeScreenshot("large_workshop");
            server.runCommand("tp @p 27.35 80.1 12.6 149 4");
            context.waitTicks(9);
            context.takeScreenshot("large_core");
            context.waitTicks(6);
            context.takeScreenshot("large_core_turn");
            server.runCommand("tp @p 13.6 80.55 11.1 157 0");
            context.waitTicks(10);
            context.takeScreenshot("large_mixer");
            server.runCommand("tp @p 26.4 82.3 15.2 151 19");
            context.waitTicks(24);
            context.takeScreenshot("large_solar");
            server.runCommand("tp @p 10.8 81.7 3.7 -14 19");
            context.waitTicks(18);
            context.takeScreenshot("large_rear");
            server.runCommand("gamemode creative @p");
            for (int i = 0; i < 6; i++) {
                int index = i;
                server.runCommand("tp @p " + (4.5 + 4 * i) + " 80 12 180 5");
                context.waitTicks(6);
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (FluidWorkshopEntity)s.overworld().getBlockEntity(RIG.east(4 * index))));
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    if (index == 0) {
                        var menu = ((SeparatorScreen)mc.gui.screen()).getMenu();
                        if (!menu.large() || menu.amount(0) + menu.amount(1) != 23_000_000 || menu.amount(2) * 2 != menu.amount(1)
                                || menu.energy() < 30_000_000 || menu.capacity() != 40_960_000)
                            throw new AssertionError("Large separator readout");
                    } else if (index == 5) {
                        var menu = ((SlurryScreen)mc.gui.screen()).getMenu();
                        if (menu.batch() != 64 || menu.stored() < 40_000_000_000L || menu.storageLimit() != LargeMachine.SYNTHESIS_JE)
                            throw new AssertionError("Large batch JE " + menu.stored());
                    } else {
                        var menu = ((GasProcessScreen)mc.gui.screen()).getMenu();
                        if (menu.cycles() != new int[]{4, 4, 256, 4, 9}[index] || !menu.machine.large
                                || Math.max(menu.amount(0), menu.amount(1)) < 1_000_000)
                            throw new AssertionError("Large processor " + index + " batches " + menu.cycles());
                    }
                });
                context.takeScreenshot(new String[]{"large_separator", "large_infuser", "large_pigment", "large_rotary", "large_activator", "large_synthesis"}[i]);
                if (i == 3) {
                    context.clickScreenButton("Reverse");
                    context.waitTicks(4);
                    context.runOnClient(mc -> {
                        var menu = ((GasProcessScreen)mc.gui.screen()).getMenu();
                        if (!menu.condense() || menu.amount(0) + menu.amount(1) != 9_800_000) throw new AssertionError("Reverse");
                    });
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(3);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
