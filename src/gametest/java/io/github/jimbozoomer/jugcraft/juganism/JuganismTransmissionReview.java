package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.TransmissionScreen;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismTransmissionReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var pos = new BlockPos(8, 80, 9);
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 6 24 88 6 minecraft:stone_bricks");
            server.runCommand("fill -4 83 6 24 83 6 minecraft:cut_copper");
            server.runCommand("fill 6 79 8 11 79 10 minecraft:smooth_stone");
            server.runCommand("tp @p 10.4 80 14.4 159 1");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                var node = JuganismTransmissionGameTests.place(level, pos, player);
                JuganismTransmissionGameTests.supply(level, node, true);
                var port = JuganismQuantumGameTests.place(level, pos.east(2), player);
                for (var line : Line.values())
                    if (node.toggle(player, line, port.getBlockPos(), Direction.SOUTH) != TransmissionEntity.Change.LINKED)
                        throw new AssertionError("Link " + line);
                level.setBlockAndUpdate(pos.west(2), Juganism.wirelessCharger.defaultBlockState());
                Juganism.wirelessCharger.setPlacedBy(level, pos.west(2), Juganism.wirelessCharger.defaultBlockState(), player,
                        new ItemStack(Juganism.wirelessCharger));
                player.getInventory().clearContent();
                var connector = new ItemStack(Juganism.connector);
                player.setItemSlot(EquipmentSlot.MAINHAND, connector);
                for (int i = 0; i < 5; i++) {
                    player.getInventory().setItem(i + 1, connector.copy());
                    Juganism.connector.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(28);
            context.takeScreenshot("antennas");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                mc.gui.hud.getChat().clearMessages(false);
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.openMenu((TransmissionEntity)s.overworld().getBlockEntity(pos));
            });
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var screen = (TransmissionScreen)mc.gui.screen();
                for (var widget : screen.children()) if (widget instanceof net.minecraft.client.gui.components.EditBox box)
                    box.setValue("1234567");
            });
            context.waitTicks(5);
            context.clickScreenButton("Set");
            context.waitTicks(18);
            context.takeScreenshot("send_energy");
            context.runOnClient(mc -> {
                var menu = ((TransmissionScreen)mc.gui.screen()).getMenu();
                if (menu.sent() != 1234567 || menu.rate() != 1234567 || menu.count() != 1 || !menu.online())
                    throw new AssertionError("Transmission " + menu.state() + " " + menu.rate() + " " + menu.sent());
            });
            context.clickScreenButton("Chemical");
            context.waitTicks(12);
            context.takeScreenshot("gas_link");
            context.runOnClient(mc -> {
                var menu = ((TransmissionScreen)mc.gui.screen()).getMenu();
                if (!menu.material().equals("Steam")) throw new AssertionError("Gas label " + menu.material());
            });
            context.clickScreenButton("Max");
            context.waitTicks(15);
            server.runOnServer(s -> {
                var level = s.overworld();
                var node = (TransmissionEntity)level.getBlockEntity(pos);
                var sink = (QuantumEntity)level.getBlockEntity(pos.east(2));
                if (node.amount(Line.CHEMICAL) != 0 || sink.link().gas.amount != 10000 * QuantumStore.MB)
                    throw new AssertionError("Gas transfer");
            });
            context.clickScreenButton("Unlink");
            context.waitTicks(8);
            context.clickScreenButton("Off");
            context.waitTicks(8);
            context.takeScreenshot("gas_removed");
            context.runOnClient(mc -> {
                var menu = ((TransmissionScreen)mc.gui.screen()).getMenu();
                if (menu.line() != Line.CHEMICAL || menu.rate() != 0 || menu.count() != 0)
                    throw new AssertionError("Failed to remove chemical link");
            });
        }
    }
}
