package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.SeismicScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismSeismicReview implements FabricClientGameTest {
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
            server.runCommand("fill 7 0 10 7 77 10 minecraft:stone");
            server.runCommand("fill 7 -56 10 7 -1 10 minecraft:deepslate");
            server.runCommand("setblock 7 72 10 minecraft:coal_ore");
            server.runCommand("fill 7 63 10 7 64 10 minecraft:iron_ore");
            server.runCommand("fill 7 40 10 7 46 10 minecraft:air");
            server.runCommand("setblock 7 33 10 jugcraft:osmium_ore");
            server.runCommand("setblock 7 6 10 minecraft:lapis_ore");
            server.runCommand("setblock 7 -20 10 minecraft:deepslate_diamond_ore");
            server.runCommand("tp @p 7.65 80 10.4 149 13");
            context.waitTicks(18);
            server.runOnServer(s -> {
                s.getPlayerList().getPlayers().getFirst().getInventory().clearContent();
                JuganismSeismicGameTests.build(s.overworld(), RIG).energy().setAmount(20000);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(24);
            context.takeScreenshot("seismic_vibrator");
            context.waitTicks(11);
            context.takeScreenshot("seismic_piston");
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var stack = new ItemStack(Juganism.seismicReader);
                Chargeable.charge(stack, 1000);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                stack.getItem().use(s.overworld(), player, InteractionHand.MAIN_HAND);
                if (Chargeable.energy(stack) != 750 || !(player.containerMenu instanceof SeismicMenu))
                    throw new AssertionError("Expected a single paid scan " + Chargeable.energy(stack) + " " + player.blockPosition());
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof SeismicScreen screen)) throw new AssertionError("Reader missing");
                if (screen.getMenu().origin.getX() != 7 || screen.getMenu().origin.getZ() != 10)
                    throw new AssertionError("Wrong column");
            });
            context.takeScreenshot("seismic_column");
            context.clickScreenButton("Down");
            context.waitTicks(4);
            context.takeScreenshot("seismic_depth");
            context.clickScreenButton("Ores (5)");
            context.waitTicks(4);
            context.takeScreenshot("seismic_ores");
            context.runOnClient(mc -> { mc.gui.screen().onClose(); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
