package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.DigitalMinerScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.client.juganism.CompanionScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismExcavationReview implements FabricClientGameTest {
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

            server.runCommand("tp @p 9.1 80 12.5 146 7");
            context.waitTicks(16);
            server.runCommand("gamemode survival @p");
            server.runCommand("fill 5 76 7 7 78 9 minecraft:diamond_ore");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var miner = JuganismExcavationGameTests.build(player, RIG, MinerPlan.DEFAULT
                        .zone(1, 76, 78).append(MinerPlan.ORES)
                        .settings(MinerPlan.EXPORT, Items.STONE).links(-1, -1, 16));
                miner.setItem(QuantumMining.SPEED, new ItemStack(Juganism.speedUpgrade, 2));
                miner.setItem(QuantumMining.ECONOMY, new ItemStack(Juganism.energyUpgrade, 5));
                miner.setItem(DigitalMinerEntity.STONE, new ItemStack(Juganism.stoneUpgrade));
                miner.setItem(DigitalMinerEntity.ANCHOR, new ItemStack(Juganism.anchorUpgrade));
                var tablet = new ItemStack(Juganism.energyTablet);
                Chargeable.charge(tablet, 1000000);
                miner.setItem(DigitalMinerEntity.BATTERY, tablet);
                miner.energy().setAmount(810000);
                var device = new ItemStack(Juganism.minerCompanion);
                Chargeable.charge(device, 200000000);
                player.getInventory().setItem(0, device);
                player.getInventory().setItem(1, new ItemStack(Items.IRON_ORE));
                player.getInventory().setItem(2, new ItemStack(Items.COBBLESTONE));
                player.getInventory().setItem(3, new ItemStack(Items.DIAMOND_ORE));
                MinerCompanion.bind(player, device, miner);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(28);
            context.takeScreenshot("quantum_miner");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.openMenu((DigitalMinerEntity)s.overworld().getBlockEntity(RIG));
            });
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var main = ((DigitalMinerScreen)mc.gui.screen()).getMenu();
                if (main.power() != 810000 || main.filters() != 1) throw new AssertionError("Miner values truncated");
            });
            context.takeScreenshot("quantum_slots");
            context.clickScreenButton("Configure");
            context.waitTicks(12);
            context.clickScreenButton("Scan");
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var menu = ((CompanionScreen)mc.gui.screen()).getMenu();
                if (menu.scan() != 1000 || menu.found() != 27 || menu.remote()) throw new AssertionError("Survey mismatch " + menu.found());
            });
            context.takeScreenshot("preview_scan");
            context.clickScreenButton("Links");
            context.waitTicks(6);
            context.takeScreenshot("miner_links");
            context.clickScreenButton("Inventory");
            context.waitTicks(10);
            context.clickScreenButton("Start");
            context.waitTicks(26);
            context.runOnClient(mc -> {
                var main = ((DigitalMinerScreen)mc.gui.screen()).getMenu();
                if (main.mined() == 0 || !main.running()) throw new AssertionError("No work " + main.status());
                mc.gui.screen().onClose();
            });
            context.waitTicks(8);
            context.takeScreenshot("working_miner");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
                if (!player.getItemInHand(hand).is(Juganism.minerCompanion)) throw new AssertionError("No Companion");
                Juganism.minerCompanion.use(s.overworld(), player, hand);
            });
            context.waitTicks(12);
            context.clickScreenButton("Pause");
            context.waitTicks(8);
            context.clickScreenButton("Filters");
            context.waitTicks(6);
            context.takeScreenshot("companion_filters");
            context.runOnClient(mc -> {
                var menu = ((CompanionScreen)mc.gui.screen()).getMenu();
                if (menu.running() || !menu.remote() || menu.jumps() != 2 || menu.size() != 1)
                    throw new AssertionError("Lost handheld link");
            });
            context.clickScreenButton("Relocate");
            context.waitTicks(8);
            context.takeScreenshot("companion_jumps");
            context.runOnClient(mc -> { mc.gui.screen().onClose(); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
