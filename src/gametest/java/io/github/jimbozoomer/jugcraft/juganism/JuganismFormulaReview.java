package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.FormulaScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.juganism.FormulaEntity.*;

/** Record a pickaxe, reserve its two different ingredients and run both batches through the live menu. */
public final class JuganismFormulaReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("fill 1 79 2 12 79 14 minecraft:stone_bricks");
            server.runCommand("tp @p 6.5 80 11 180 20");
            server.runCommand("gamemode survival @p");
            context.waitTicks(15);
            var pos = new BlockPos(6, 80, 8);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlockAndUpdate(pos, Juganism.assemblicator.defaultBlockState());
                var machine = (FormulaEntity)level.getBlockEntity(pos);
                machine.setItem(CARD, new ItemStack(Juganism.craftingFormula));
                for (int i = 0; i < 3; i++) machine.setItem(GRID + i, new ItemStack(Items.IRON_INGOT));
                machine.setItem(GRID + 4, new ItemStack(Items.STICK));
                machine.setItem(GRID + 7, new ItemStack(Items.STICK));
                machine.energy().setAmount(40_000);
                var viewer = s.getPlayerList().getPlayers().getFirst();
                viewer.getInventory().setItem(9, new ItemStack(Items.STICK, 2));
                viewer.getInventory().setItem(10, new ItemStack(Items.IRON_INGOT, 3));
                viewer.getInventory().setItem(11, new ItemStack(Items.COPPER_INGOT, 7));
                viewer.openMenu(machine);
            });
            context.waitTicks(15);
            context.clickScreenButton("Record");
            context.waitTicks(6);
            context.clickScreenButton("Stock off");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((FormulaScreen)mc.gui.screen()).getMenu();
                if (!menu.stockReady() || !menu.reservation(STOCK + 3).is(Items.STICK)
                        || !menu.reservation(OUT - 1).isEmpty()) throw new AssertionError("Missing stock plan");
                for (int i = END; i < END + 3; i++)
                    mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((FormulaScreen)mc.gui.screen()).getMenu();
                if (menu.getSlot(STOCK).getItem().getCount() != 3
                        || menu.getSlot(STOCK + 3).getItem().getCount() != 2
                        || menu.getSlot(END + 2).getItem().getCount() != 7)
                    throw new AssertionError("Shift-click did not respect the stock slots");
                mc.gui.toastManager().clear();
            });
            context.waitTicks(3);
            context.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            context.waitTicks(2);
            context.takeScreenshot("formula_reserved_supplies");
            context.clickScreenButton("Auto");
            context.waitTicks(100);
            context.runOnClient(mc -> {
                var menu = ((FormulaScreen)mc.gui.screen()).getMenu();
                if (!menu.getSlot(OUT).getItem().is(Items.IRON_PICKAXE)
                        || !menu.getSlot(OUT + 1).getItem().is(Items.IRON_PICKAXE)
                        || menu.energy() != 32_000 || menu.status() != Status.MISSING)
                    throw new AssertionError("Expected one pickaxe from the grid and one from stock");
                mc.gui.toastManager().clear();
            });
            context.waitTicks(3);
            context.takeScreenshot("formula_restock");
            context.clickScreenButton("Stock on");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                if (((FormulaScreen)mc.gui.screen()).getMenu().stockControl()) throw new AssertionError("Stock still on");
                mc.gui.screen().onClose();
            });
        }
    }
}
