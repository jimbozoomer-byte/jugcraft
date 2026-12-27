package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.WirelessScreen;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismWirelessReview implements FabricClientGameTest {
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
            server.runCommand("fill 7 79 8 9 79 10 minecraft:smooth_stone");
            server.runCommand("tp @p 10.6 80 13.3 156 2");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                var block = Juganism.wirelessCharger;
                var state = block.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlockAndUpdate(pos, state);
                block.setPlacedBy(level, pos, state, player, new ItemStack(block));
                var unit = (WirelessEntity)level.getBlockEntity(pos);
                unit.energy.setAmount(39_999_999);
                player.getInventory().clearContent();
                player.setItemSlot(EquipmentSlot.HEAD, JuganismGearGameTests.item("energy_tablet"));
                player.getInventory().setItem(8, JuganismGearGameTests.item("ultimate_energy_cube"));
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(24);
            context.takeScreenshot("station");
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.openMenu((WirelessEntity)s.overworld().getBlockEntity(pos));
            });
            context.waitTicks(10);
            context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
            context.clickScreenButton("Inventory");
            context.waitTicks(15);
            context.takeScreenshot("wireless");
            context.runOnClient(mc -> {
                var menu = ((WirelessScreen)mc.gui.screen()).getMenu();
                if (!menu.enabled(WirelessEntity.INVENTORY) || menu.sent() != 100_000 || menu.stored() < 1_000_000)
                    throw new AssertionError("Wireless display " + menu.status() + " " + menu.sent() + " " + menu.stored());
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var unit = (WirelessEntity)s.overworld().getBlockEntity(pos);
                long charged = Chargeable.energy(player.getInventory().getItem(8));
                if (unit.flags != WirelessEntity.INVENTORY || charged == 0 || charged + unit.energy.getAmount() != 39_999_999
                        || Chargeable.energy(player.getItemBySlot(EquipmentSlot.HEAD)) != 0)
                    throw new AssertionError("Wrong charging groups or JE budget " + unit.flags + "/" + charged + "/" + unit.status + " " + player.containerMenu);
            });
            context.clickScreenButton("Armor");
            context.waitTicks(5);
            context.clickScreenButton("Trinkets");
            context.waitTicks(12);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var unit = (WirelessEntity)s.overworld().getBlockEntity(pos);
                if (unit.flags != 7 || Chargeable.energy(player.getItemBySlot(EquipmentSlot.HEAD)) == 0)
                    throw new AssertionError("Armor did not receive power");
            });
        }
    }
}
