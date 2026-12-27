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

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

public final class JuganismMinerLibraryReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(6, 80, 8);

    private void type(ClientGameTestContext context, String value) {
        context.runOnClient(mc -> {
            var screen = (CompanionScreen)mc.gui.screen();
            if (!(screen.getFocused() instanceof EditBox field) || !field.visible) throw new AssertionError("Missing text focus");
            field.setValue(value);
        });
        context.waitTicks(4);
    }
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
            server.runCommand("tp @p 6.5 80 12.5 180 7");
            context.waitTicks(16);
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var miner = JuganismExcavationGameTests.build(player, RIG, MinerPlan.DEFAULT
                        .zone(3, 66, 78).append(MinerPlan.ORES).settings(MinerPlan.EXPORT, Items.STONE).links(-1, -1, 16));
                miner.setItem(QuantumMining.SPEED, new ItemStack(Juganism.speedUpgrade, 2));
                miner.setItem(QuantumMining.ECONOMY, new ItemStack(Juganism.energyUpgrade, 5));
                miner.energy().setAmount(810000);
                player.getInventory().setItem(0, new ItemStack(Items.ANDESITE, 32));
                player.getInventory().setItem(1, new ItemStack(Items.IRON_ORE));
                player.getInventory().setItem(2, new ItemStack(Items.COBBLESTONE));
                player.getInventory().setItem(3, new ItemStack(Items.DIAMOND_ORE));
                player.openMenu(miner);
            });
            context.waitTicks(12);
            context.clickScreenButton("Configure");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                var screen = (CompanionScreen)mc.gui.screen();
                for (var child : screen.children()) if (child instanceof EditBox field && field.visible) {
                    screen.setFocused(field);
                    field.setValue("4");
                    screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
                    break;
                }
            });
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((CompanionScreen)mc.gui.screen()).getMenu();
                if (menu.field(0) != 4) throw new AssertionError("Typed radius");
            });
            context.takeScreenshot("miner_survey");
            context.clickScreenButton("Filters");
            context.waitTicks(4);
            context.clickScreenButton("Clear");
            context.waitTicks(4);
            context.clickScreenButton("Search");
            context.waitTicks(43);
            type(context, "diamond");
            context.takeScreenshot("miner_search");
            type(context, "diamond ore");
            context.clickScreenButton("+");
            context.waitTicks(4);
            context.runOnClient(mc -> {
                var screen = (CompanionScreen)mc.gui.screen();
                if (screen.getMenu().size() != 1 || !screen.getMenu().filter(0).is(Items.DIAMOND_ORE))
                    throw new AssertionError("Exact block");
                for (var child : screen.children()) if (child instanceof EditBox box && box.visible) screen.setFocused(box);
            });
            type(context, "#minecraft:iron_ores");
            context.clickScreenButton("+");
            context.waitTicks(4);
            context.clickScreenButton("Filters");
            context.waitTicks(4);
            context.clickScreenButton("F");
            context.waitTicks(4);
            context.clickScreenButton("Refinery");
            context.waitTicks(6);
            context.takeScreenshot("miner_backfill");
            context.clickScreenButton("Library");
            context.waitTicks(4);
            type(context, "Deep seams");
            context.clickScreenButton("Save list");
            context.waitTicks(6);
            context.takeScreenshot("miner_library");
            context.clickScreenButton("Filters");
            context.waitTicks(3);
            context.clickScreenButton("Clear");
            context.waitTicks(4);
            context.clickScreenButton("Library");
            context.waitTicks(4);
            context.clickScreenButton("Use");
            context.waitTicks(4);
            context.clickScreenButton("Push");
            context.waitTicks(5);
            server.runOnServer(s -> {
                var m = (DigitalMinerEntity)s.overworld().getBlockEntity(RIG);
                var p = m.survey.plan;
                if (p.rules().size() != 3 || p.supply(1) != Items.ANDESITE || p.output() != 16
                        || !p.rules().get(1).group().equals("minecraft:iron_ores") || p.radius() != 4)
                    throw new AssertionError("Applied filters and routes " + p);
                m.setItem(QuantumMining.FILLER+1, new ItemStack(Items.ANDESITE, 32));
            });
            context.clickScreenButton("Inventory");
            context.waitTicks(6);
            context.takeScreenshot("miner_slots");
            context.runOnClient(mc -> {
                mc.gui.screen().onClose();
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            context.waitTicks(6);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var m = (DigitalMinerEntity)s.overworld().getBlockEntity(RIG);
                m.energy().setAmount(0);
                if (!m.operate(player, DigitalMinerMenu.START, ItemStack.EMPTY))
                    throw new AssertionError("Could not start");
            });
            context.waitTicks(20);
            context.runOnClient(mc -> {
                var m = (DigitalMinerEntity)mc.level.getBlockEntity(RIG);
                if (m.warning() != DigitalMinerEntity.Status.NO_POWER || m.owner != null || !m.isEmpty())
                    throw new AssertionError("Casing packet");
            });
            context.takeScreenshot("miner_warning");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var m = (DigitalMinerEntity)s.overworld().getBlockEntity(RIG);
                m.operate(player, DigitalMinerMenu.START, ItemStack.EMPTY);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var m = (DigitalMinerEntity)mc.level.getBlockEntity(RIG);
                if (m.warning() != DigitalMinerEntity.Status.IDLE) throw new AssertionError("Panel did not clear");
            });
            // The first column is eight chunks from the player in both axes, beyond this fixture's view distance.
            server.runOnServer(s -> {
                var worldLevel = s.overworld();
                var m = (DigitalMinerEntity)worldLevel.getBlockEntity(RIG);
                if (!m.install(worldLevel, MinerPlan.DEFAULT.zone(128, 72, 72).append(MinerPlan.ORES)))
                    throw new AssertionError("Unloaded zone setup");
                m.energy().setAmount(810000);
                m.enabled = true;
                m.step(worldLevel);
                if (m.status != DigitalMinerEntity.Status.MISSING || m.survey.cursor() != 0 || m.anchored)
                    throw new AssertionError("Unanchored survey should wait, got " + m.status);
                m.setItem(DigitalMinerEntity.ANCHOR, new ItemStack(Juganism.anchorUpgrade));
                m.step(worldLevel);
                if (m.status != DigitalMinerEntity.Status.LOADING || m.survey.cursor() != 0 || !m.anchored)
                    throw new AssertionError("Expected an asynchronous load, got " + m.status);
            });
            context.waitTicks(100);
            server.runOnServer(s -> {
                var m = (DigitalMinerEntity)s.overworld().getBlockEntity(RIG);
                if (m.survey.cursor() == 0 || m.energy().getAmount() != 810000 || m.mined != 0)
                    throw new AssertionError("No progress or charged for air " + m.status + " " + m.survey.cursor());
                System.out.println("Anchor unloaded survey progress " + m.survey.cursor() + " columns, no JE spent");
                var player = s.getPlayerList().getPlayers().getFirst();
                m.operate(player, DigitalMinerMenu.START, ItemStack.EMPTY);
                if (m.anchored) throw new AssertionError("Dangling ticket on pause");
            });
        }
    }
}
