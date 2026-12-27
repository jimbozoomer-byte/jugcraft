package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** One survival circuit, from the actual cursor to a completed item with no wired power. */
public final class JuganismPowerReview implements FabricClientGameTest {
    private static void pointAtMeter(ClientGameTestContext context) {
        var delta = context.computeOnClient(mc -> {
            var menu = (WorkshopMenu)mc.player.containerMenu;
            var window = mc.getWindow();
            int x = (window.getGuiScaledWidth() - menu.width()) / 2 + (menu.factory() ? 211 : 156);
            int y = (window.getGuiScaledHeight() - menu.height()) / 2 + 55;
            return new double[]{x * window.getGuiScale() - mc.mouseHandler.xpos(),
                    y * window.getGuiScale() - mc.mouseHandler.ypos()};
        });
        context.getInput().moveCursor(delta[0], delta[1]);
        context.waitTicks(4);
    }

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("fill 0 79 0 15 79 15 minecraft:smooth_stone");
            server.runCommand("fill 0 80 4 15 85 4 minecraft:stone_bricks");
            server.runCommand("tp @p 6.5 80 9 180 20");
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(14);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var at = new BlockPos(6, 80, 6);
                s.overworld().setBlockAndUpdate(at, Juganism.Station.INFUSER.block.defaultBlockState());
                player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 3));
                player.getInventory().setItem(10, new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("osmium_ingot"))));
                player.openMenu((WorkshopEntity)s.overworld().getBlockEntity(at));
            });
            context.waitTicks(16);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof WorkshopScreen screen)) throw new AssertionError("No workshop");
                var menu = screen.getMenu();
                int first = menu.slots.size() - 36;
                mc.gameMode.handleContainerInput(menu.containerId, first, 0, ContainerInput.PICKUP, mc.player);
                if (menu.getCarried().getCount() != 3) throw new AssertionError("Pick up three dust");
                var window = mc.getWindow();
                if (!screen.mouseClicked(new MouseButtonEvent((window.getGuiScaledWidth() - menu.width()) / 2 + 156,
                        (window.getGuiScaledHeight() - menu.height()) / 2 + 55, new MouseButtonInfo(0, 0)), false))
                    throw new AssertionError("Click power meter");
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                if (menu.energy() != 10_000 || menu.getCarried().getCount() != 2)
                    throw new AssertionError("Cursor and energy must agree " + menu.energy() + "/" + menu.getCarried());
                mc.gameMode.handleContainerInput(menu.containerId, WorkshopEntity.FEED, 0, ContainerInput.PICKUP, mc.player);
                mc.gameMode.handleContainerInput(menu.containerId, menu.slots.size() - 35, 0, ContainerInput.QUICK_MOVE, mc.player);
            });
            context.waitTicks(111);
            pointAtMeter(context);
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                if (menu.ticks() != 200 || menu.progress() < 1 || menu.progress() >= menu.ticks()
                        || menu.required() != 20 || menu.energy() + 50 * menu.progress() != 10_000
                        || !menu.workEstimate().equals(new WorkshopMenu.WorkEstimate(1, menu.energy(), 0)))
                    throw new AssertionError("Infuser progress " + menu.progress() + "/" + menu.ticks());
            });
            context.takeScreenshot("redstone_working");
            context.waitTicks(140);
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                var result = menu.getSlot(WorkshopEntity.OUTPUT).getItem();
                if (menu.energy() != 0 || !menu.getCarried().isEmpty() || !menu.getSlot(WorkshopEntity.FEED).getItem().isEmpty()
                        || !menu.getSlot(WorkshopEntity.INPUT).getItem().isEmpty() || result.getCount() != 1
                        || !result.is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("basic_circuit"))))
                    throw new AssertionError("No completed circuit " + result);
            });
            context.takeScreenshot("redstone_finished");
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                if (menu.workEstimate().jobs() != 0) throw new AssertionError("No cost after completion");
                mc.gui.screen().onClose();
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var at = new BlockPos(7, 80, 6);
                var block = Juganism.Station.SMELTER.tier(1);
                s.overworld().setBlockAndUpdate(at, block.defaultBlockState());
                var unit = (WorkshopEntity)s.overworld().getBlockEntity(at);
                unit.setItem(block.speedSlot(), new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("juganism_speed_upgrade")), 8));
                unit.setItem(block.energySlot(), new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id("juganism_energy_upgrade")), 8));
                unit.energy().setAmount(4_500);
                player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 3));
                for (int i = 0; i < 3; i++) unit.setItem(unit.inputSlot(i), new ItemStack(Items.SAND));
                player.openMenu(unit);
            });
            context.waitTicks(16);
            pointAtMeter(context);
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                if (!menu.workEstimate().equals(new WorkshopMenu.WorkEstimate(3, 25_500, 25_500))
                        || menu.workEstimate().redstoneDust() != 3)
                    throw new AssertionError("Three unpaid remainders " + menu.workEstimate());
            });
            context.takeScreenshot("factory_shortfall");
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                mc.gameMode.handleContainerInput(menu.containerId, menu.slots.size() - 36, 0, ContainerInput.PICKUP, mc.player);
            });
            for (int dust = 3; dust > 0; dust--) {
                int expected = dust;
                context.runOnClient(mc -> {
                    var menu = (WorkshopMenu)mc.player.containerMenu;
                    if (menu.getCarried().getCount() != expected || menu.workEstimate().redstoneDust() != expected)
                        throw new AssertionError("One dust per click, expected " + expected + " with " + menu.workEstimate());
                    var window = mc.getWindow();
                    if (!mc.gui.screen().mouseClicked(new MouseButtonEvent((window.getGuiScaledWidth() - menu.width()) / 2 + 211,
                            (window.getGuiScaledHeight() - menu.height()) / 2 + 55, new MouseButtonInfo(0, 0)), false))
                        throw new AssertionError("Click factory power meter");
                });
                context.waitTicks(25);
            }
            context.runOnClient(mc -> {
                var menu = (WorkshopMenu)mc.player.containerMenu;
                if (menu.energy() != 4_500 || !menu.getCarried().isEmpty() || menu.workEstimate().jobs() != 0)
                    throw new AssertionError("Expected 4,500 JE change and no unpaid work, got " + menu.energy());
                for (int i = 0; i < 3; i++) {
                    var output = menu.getSlot(i * 2 + 1).getItem();
                    if (!output.is(Items.GLASS) || output.getCount() != 1) throw new AssertionError("Missing glass in lane " + i);
                }
            });
            context.getInput().moveCursor(-360, 220);
            context.waitTicks(4);
            context.takeScreenshot("factory_refilled");
            context.runOnClient(mc -> {
                mc.gui.screen().onClose();
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
        }
    }
}
