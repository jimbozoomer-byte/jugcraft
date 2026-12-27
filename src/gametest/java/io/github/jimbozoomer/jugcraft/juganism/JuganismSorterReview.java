package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.SorterScreen;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismSorterReview implements FabricClientGameTest {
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
                level.setBlockAndUpdate(pos, Juganism.sorter.defaultBlockState());
                var viewer = s.getPlayerList().getPlayers().getFirst();
                viewer.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 24));
                viewer.getInventory().setItem(10, new ItemStack(Items.COPPER_INGOT, 18));
                viewer.getInventory().setItem(11, new ItemStack(Juganism.TRANSPORTERS.getFirst(), 8));
                viewer.openMenu((SorterEntity)level.getBlockEntity(pos));
            });
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                for (int i = 9; i <= 11; i++)
                    mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
                for (int i : new int[]{0, 1, 1, 2, 2, 2, SorterMenu.Edit.MAX_DOWN_8.button(2),
                        SorterMenu.Edit.MIN_UP_8.button(0), SorterMenu.Edit.MIN_UP_8.button(1)})
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, i);
            });
            context.waitTicks(12);
            context.clickScreenButton("1-56");
            context.waitTicks(3);
            context.clickScreenButton("#3 Item type");
            context.clickScreenButton("Auto-eject off");
            context.clickScreenButton("Round robin off");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (menu.getSlot(11).getItem().getCount() != 8 || menu.getSlot(2).getItem().getCount() != 1
                        || menu.minimum(0) != 9 || menu.maximum(2) != 56 || menu.color(2) != 2
                        || !menu.sameMod(2) || menu.sameMod(1) || !menu.eject() || !menu.roundRobin())
                    throw new AssertionError("Sorter filters and inventory did not sync");
            });
            context.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
            });
            context.waitTicks(4);
            context.takeScreenshot("sorter_limits");
            context.clickScreenButton("Use limits");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (!menu.single() || menu.maximum(2) != 56) throw new AssertionError("Single mode changed limits");
            });
            context.takeScreenshot("sorter_single");
            context.clickScreenButton("Reset");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (menu.maximum(2) != 64 || menu.minimum(0) != 9 || !menu.sameMod(2))
                    throw new AssertionError("Reset should only change the selected filter's limits");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, SorterMenu.SINGLE);
            });
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory()
                    .setItem(12, new ItemStack(Items.OAK_LOG, 20)));
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                mc.gameMode.handleContainerInput(menu.containerId, 12, 0, ContainerInput.QUICK_MOVE, mc.player);
                mc.gameMode.handleInventoryButtonClick(menu.containerId, SorterMenu.Edit.MIN_UP.button(3));
            });
            context.waitTicks(10);
            context.clickScreenButton("2-64");
            context.waitTicks(3);
            context.clickScreenButton("#4 Item type");
            context.waitTicks(8);
            context.clickScreenButton("#4 Same mod");
            context.waitTicks(8);
            context.clickScreenButton(">");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                var names = Items.OAK_LOG.builtInRegistryHolder().tags().map(t -> "#" + t.location()).sorted().toList();
                if (!menu.byTag(3) || menu.sameMod(3) || !menu.tagName(3).equals(names.get(1))
                        || menu.unavailableTag() != -1 || menu.getSlot(12).getItem().getCount() != 20)
                    throw new AssertionError("Next tag should select the second server tag without using the sample");
            });
            context.clickScreenButton("<");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                var names = Items.OAK_LOG.builtInRegistryHolder().tags().map(t -> "#" + t.location()).sorted().toList();
                if (!menu.tagName(3).equals(names.getFirst())) throw new AssertionError("Previous tag did not sync");
                int logs = names.indexOf("#minecraft:logs");
                for (int i = 0; i < logs; i++)
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, SorterMenu.Edit.NEXT_TAG.button(3));
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (!menu.tagName(3).equals("#minecraft:logs") || menu.minimum(3) != 2 || menu.single())
                    throw new AssertionError("Wrong tag or limits");
                mc.gui.toastManager().clear();
            });
            context.takeScreenshot("sorter_tags");
            server.runOnServer(s -> {
                var sorter = (SorterEntity)s.overworld().getBlockEntity(pos);
                var old = sorter.settings();
                var missing = new SorterEntity.TagFilter(3, Identifier.parse("jugcraft:retired_logs"));
                if (!sorter.applySettings(new ConfigurationCard.Settings("sorter", old.filters(), old.values(),
                        old.flags(), List.of(missing)))) throw new AssertionError("Could not restore a stale tag");
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (menu.unavailableTag() != 3 || !menu.tagName(3).equals("#jugcraft:retired_logs"))
                    throw new AssertionError("Unavailable tag should still identify the saved ID");
            });
            context.takeScreenshot("sorter_tag_paused");
            context.clickScreenButton("#4 Item tag");
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var menu = ((SorterScreen)mc.gui.screen()).getMenu();
                if (menu.unavailableTag() != -1 || menu.byTag(3) || menu.sameMod(3) || menu.minimum(3) != 2
                        || menu.getSlot(12).getItem().getCount() != 20)
                    throw new AssertionError("Returning to exact should release the pause and preserve the sample");
                mc.gui.screen().onClose();
            });
        }
    }
}
