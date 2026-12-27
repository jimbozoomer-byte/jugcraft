package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static io.github.jimbozoomer.jugcraft.juganism.QioMenu.*;

public final class JuganismQioFrequencyReview implements FabricClientGameTest {
    private static final BlockPos DRIVE = new BlockPos(10, 80, 10);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 1 79 1 19 79 19 minecraft:polished_deepslate");
            server.runCommand("tp @p 10.5 80 12.5 180 12");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                var level = s.overworld();
                for (int i : new int[]{0, 1, 3, 9}) {
                    var pos = DRIVE.offset(i, 0, 0);
                    level.setBlockAndUpdate(pos, Juganism.QIO.get(Kind.ARRAY).defaultBlockState());
                    var array = (QioEntity)level.getBlockEntity(pos);
                    if (!array.assign(player) || !array.install(0, JuganismQioGameTests.drive("base")))
                        throw new AssertionError("Install drive");
                    array.tune(i);
                    var view = QioStorage.get(level).open(array.channel());
                    view.insert(ItemVariant.of(Items.OAK_LOG), i == 0 ? 8_000 : i * 1_760);
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.portableDashboard));
                Juganism.portableDashboard.use(level, player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(12);
            context.runOnClient(mc -> {
                mc.gui.toastManager().clear();
                mc.gui.hud.getChat().clearMessages(false);
                var menu = mc.player.containerMenu;
                mc.gameMode.handleContainerInput(menu.containerId, 0, 1, ContainerInput.PICKUP, mc.player);
            });
            context.waitTicks(6);
            context.runOnClient(mc -> {
                var menu = mc.player.containerMenu;
                mc.gameMode.handleContainerInput(menu.containerId, GRID, 0, ContainerInput.PICKUP, mc.player);
            });
            context.waitTicks(6);
            context.clickScreenButton("Refill off");
            context.waitTicks(6);
            name(context, "F1", "Timber");
            context.clickScreenButton("F1");
            context.waitTicks(8);
            context.clickScreenButton("F10");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = (QioMenu)mc.player.containerMenu;
                if (menu.frequency() != 9 || menu.refill() || !menu.getSlot(RESULT).getItem().is(Items.OAK_PLANKS)
                        || menu.used() != 15_840) throw new AssertionError("Direct tune and grid");
            });
            name(context, "F10", "Smelters");
            context.clickScreenButton("F10");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = (QioMenu)mc.player.containerMenu;
                if (menu.usage(0) != 49 || menu.usage(1) != 11 || menu.usage(2) != -1 || menu.usage(9) != 99
                        || !QioFrequencies.label(mc.player, 9).equals("Smelters"))
                    throw new AssertionError("Snapshot of private drive capacity");
            });
            context.takeScreenshot("qio_frequencies");
            context.clickScreenButton("F1   Timber");
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = (QioMenu)mc.player.containerMenu;
                if (menu.frequency() != 0 || menu.used() != 7_999 || !menu.getSlot(RESULT).getItem().is(Items.OAK_PLANKS))
                    throw new AssertionError("Named frequency");
                mc.gui.screen().onClose();
            });
            context.waitTicks(8);
            server.runOnServer(s -> {
                if (s.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.OAK_LOG) != 1)
                    throw new AssertionError("Return an ingredient exactly once");
            });
        }
    }

    private static void name(ClientGameTestContext context, String button, String label) {
        context.clickScreenButton(button);
        context.waitTicks(8);
        context.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.QioFrequencyScreen directory))
                throw new AssertionError("Expected private frequencies");
            var text = directory.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                    .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();
            text.setValue(label);
        });
        context.waitTicks(4);
        context.clickScreenButton("Save");
        context.waitTicks(10);
    }
}
