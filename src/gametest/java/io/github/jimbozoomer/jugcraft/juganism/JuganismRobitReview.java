package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.RobitScreen;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismRobitReview implements FabricClientGameTest {
    private static final BlockPos PAD = new BlockPos(6, 80, 8);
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
            server.runCommand("tp @p 7.43 80 10.1 149 34");
            context.waitTicks(14);
            server.runCommand("gamemode survival @p");
            var robot = new AtomicReference<RobitEntity>();
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var bot = JuganismRobitGameTests.install(player, PAD, 31_000);
                s.overworld().setBlockAndUpdate(PAD, Juganism.chargepad.defaultBlockState().setValue(
                        net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                        net.minecraft.core.Direction.SOUTH));
                bot.goHome(player);
                robot.set(bot);
                ((ChargepadBlock.Pad)s.overworld().getBlockEntity(PAD)).energy().setAmount(42000);
                bot.storage.setItem(0, new ItemStack(Items.REDSTONE, 16));
                bot.storage.setItem(1, new ItemStack(Items.IRON_INGOT, 12));
                bot.storage.setItem(2, new ItemStack(Juganism.seismicReader));
                bot.storage.setItem(3, new ItemStack(Items.BREAD, 4));
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(25);
            context.takeScreenshot("robit_home");
            server.runOnServer(s -> robot.get().mobInteract(s.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof RobitScreen screen) || screen.getMenu().energy() != 73000 || !screen.getMenu().docked())
                    throw new AssertionError("Dock power, tracking and initial screen");
            });
            server.runOnServer(s -> robot.get().smelter.setItem(0, new ItemStack(Items.RAW_IRON)));
            context.waitTicks(90);
            context.runOnClient(mc -> {
                var menu = (RobitMenu)mc.player.containerMenu;
                if (menu.progress() < 1 || menu.progress() >= 200 || menu.energy() + menu.progress() * 50L != 73000L)
                    throw new AssertionError("Robit menu did not track smelting");
            });
            context.takeScreenshot("robit_cargo");
            context.waitTicks(135);
            context.runOnClient(mc -> {
                var menu = (RobitMenu)mc.player.containerMenu;
                if (menu.energy() != 63000 || !menu.getSlot(RobitMenu.OUTPUT).getItem().is(Items.IRON_INGOT))
                    throw new AssertionError("Robit lost the smelt");
            });
            context.takeScreenshot("robit_smelted");
            context.clickScreenButton("Paint");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = (RobitMenu)mc.player.containerMenu;
                if (!menu.painting() || menu.unlocked(RobitSkin.ALLAY)) throw new AssertionError("Paint view");
            });
            context.takeScreenshot("robit_paint");
            context.clickScreenButton("Trans Pride");
            context.waitTicks(6);
            context.runOnClient(mc -> {
                if (((RobitMenu)mc.player.containerMenu).skin() != RobitSkin.TRANS)
                    throw new AssertionError("Finish not received");
            });
            context.takeScreenshot("robit_trans");
            context.clickScreenButton("Back");
            context.waitTicks(6);
            server.runCommand("advancement grant @p only minecraft:husbandry/allay_deliver_item_to_player");
            context.clickScreenButton("Paint");
            context.waitTicks(8);
            context.clickScreenButton("Allay Costume");
            context.waitTicks(8);
            context.takeScreenshot("robit_allay_preview");
            context.clickScreenButton("Back");
            context.waitTicks(6);
            context.runOnClient(mc -> {
                var menu = (RobitMenu)mc.player.containerMenu;
                if (menu.painting() || menu.skin() != RobitSkin.ALLAY || menu.energy() != 63000
                        || !menu.getSlot(RobitMenu.OUTPUT).getItem().is(Items.IRON_INGOT))
                    throw new AssertionError("Cargo did not survive repainting");
                mc.gui.screen().onClose();
            });
            context.waitTicks(8);
            context.takeScreenshot("robit_allay");
            server.runOnServer(s -> robot.get().mobInteract(s.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND));
            context.waitTicks(6);
            context.clickScreenButton("Collect");
            context.waitTicks(4);
            context.clickScreenButton("Follow");
            context.waitTicks(5);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof RobitScreen screen) || !screen.getMenu().following() || !screen.getMenu().collecting())
                    throw new AssertionError("Modes not received");
                mc.gui.screen().onClose();
            });
            server.runCommand("tp @p 7 80 16 176 25");
            context.waitTicks(80);
            server.runOnServer(s -> {
                var bot = robot.get();
                var player = s.getPlayerList().getPlayers().getFirst();
                if (bot.distanceToSqr(player) > 16 || bot.energy() >= 73000 || bot.docked())
                    throw new AssertionError("Could not follow " + bot.position() + " " + bot.energy());
                bot.mobInteract(player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(6);
            context.takeScreenshot("robit_follow");
            for (var action : new String[]{"Craft", "Repair"}) {
                context.clickScreenButton(action);
                context.waitTicks(6);
                context.runOnClient(mc -> {
                    var menu = mc.player.containerMenu;
                    if ("Craft".equals(action) ? !(menu instanceof CraftingMenu) : !(menu instanceof AnvilMenu))
                        throw new AssertionError("Expected " + action);
                    mc.gui.screen().onClose();
                });
                context.waitTicks(4);
                server.runOnServer(s -> robot.get().mobInteract(s.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND));
                context.waitTicks(6);
            }
            context.clickScreenButton("Home");
            context.waitTicks(8);
            server.runOnServer(s -> {
                if (!robot.get().docked() || robot.get().following()) throw new AssertionError("Return home failed");
            });
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
