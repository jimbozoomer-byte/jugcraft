package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.DigitalMinerScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.client.juganism.StabilizerScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismMinerReview implements FabricClientGameTest {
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

            server.runCommand("tp @p 8.9 80 12.3 148 9");
            context.waitTicks(16);
            server.runCommand("gamemode survival @p");
            server.runCommand("fill 5 76 7 7 78 9 minecraft:diamond_ore");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var miner = JuganismMinerGameTests.build(player, RIG, Direction.SOUTH);
                miner.survey.low = 76;
                miner.survey.high = 78;
                miner.survey.sample = Items.DIAMOND_ORE;
                miner.survey.radius = 1;
                var tablet = JuganismGearGameTests.item("energy_tablet");
                Chargeable.charge(tablet, 1_000_000);
                miner.setItem(DigitalMinerEntity.BATTERY, tablet);
                miner.setItem(DigitalMinerEntity.STONE, JuganismGearGameTests.item("juganism_stone_generator_upgrade"));
                miner.setItem(DigitalMinerEntity.ANCHOR, JuganismGearGameTests.item("juganism_anchor_upgrade"));
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(20);
            context.takeScreenshot("miner_idle");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (DigitalMinerEntity)s.overworld().getBlockEntity(RIG)));
            context.waitTicks(12);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof DigitalMinerScreen screen)
                        || !screen.getMenu().sample().is(Items.DIAMOND_ORE) || screen.getMenu().low() != 76)
                    throw new AssertionError("Missing survey");
            });
            context.clickScreenButton("Stone");
            context.waitTicks(5);
            context.clickScreenButton("Start");
            context.waitTicks(23);
            context.takeScreenshot("miner_controls");
            context.runOnClient(mc -> {
                var screen = (DigitalMinerScreen)mc.gui.screen();
                if (!screen.getMenu().anchored() || !screen.getMenu().cobble())
                    throw new AssertionError("Missing miner upgrades");
                if (!screen.getMenu().running() || screen.getMenu().power() <= 0)
                    throw new AssertionError("Miner did not start");
                screen.onClose();
            });
            context.waitTicks(10);
            context.takeScreenshot("miner_active");
            context.waitTicks(60);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (DigitalMinerEntity)s.overworld().getBlockEntity(RIG)));
            context.waitTicks(12);
            context.clickScreenButton("Pause");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var screen = (DigitalMinerScreen)mc.gui.screen();
                var menu = screen.getMenu();
                if (menu.running() || menu.mined() < 1 || !menu.getSlot(0).getItem().is(Items.DIAMOND))
                    throw new AssertionError("No delivery on pause " + menu.status() + " " + menu.mined());
            });
            context.takeScreenshot("miner_output");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(5);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var pos = RIG.east(4);
                s.overworld().setBlockAndUpdate(pos, Juganism.stabilizer.defaultBlockState());
                var unit = (StabilizerBlock.Controller)s.overworld().getBlockEntity(pos);
                unit.assign(player);
                unit.control(player, 7);
                unit.control(player, 24);
                unit.energy.setAmount(StabilizerBlock.CAPACITY);
                player.openMenu(unit);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof StabilizerScreen screen)
                        || !screen.getMenu().selected(24) || screen.getMenu().count() != 3
                        || screen.getMenu().power() != 40_000) throw new AssertionError("Lost chunk or energy data");
            });
            context.takeScreenshot("stabilizer_map");
            context.clickScreenButton("Reset");
            context.waitTicks(6);
            context.clickScreenButton("Start");
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var menu = ((StabilizerScreen)mc.gui.screen()).getMenu();
                if (!menu.enabled() || menu.count() != 1 || menu.power() != 0)
                    throw new AssertionError("Stabilizer controls");
            });
            context.takeScreenshot("stabilizer_power");
            context.runOnClient(mc -> { mc.gui.screen().onClose(); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
