package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.NetworkScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismNetworkReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(8, 80, 9);
    private static final BlockPos PAD = START.east(4);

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
            server.runCommand("fill -4 80 5 24 87 5 minecraft:stone_bricks");
            server.runCommand("fill -4 83 5 24 83 5 minecraft:cut_copper");
            server.runCommand("fill 5 79 7 11 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 6 82 15 201 20");
            server.runOnServer(s -> {
                var worldLevel = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 5; i++) {
                    var pos = START.east(i);
                    var block = Juganism.CHARGERS.get(i);
                    var state = block.defaultBlockState().setValue(block.pad() ? HORIZONTAL_FACING : FACING, Direction.SOUTH);
                    if (i < 4) {
                        var cube = Juganism.CUBES.get(i);
                        worldLevel.setBlockAndUpdate(pos.north(), cube.defaultBlockState().setValue(FACING, Direction.NORTH));
                    }
                    worldLevel.setBlockAndUpdate(pos, state);
                    block.setPlacedBy(worldLevel, pos, state, player, new ItemStack(block));
                    var node = (ChargerEntity)worldLevel.getBlockEntity(pos);
                    if (i < 4) {
                        node.configure(4, true, 0, Direction.NORTH);
                        node.link().power.setAmount(184_000_000);
                    } else node.reserve.setAmount(502_500_000);
                }
                var display = PAD.east();
                worldLevel.setBlockAndUpdate(display, Juganism.networkController.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                var source = JuganismQuantumGameTests.place(worldLevel, START.west(), player);
                JuganismQuantumGameTests.fill(source, true);
                source.tune(4);
                var charger = (ChargerEntity)worldLevel.getBlockEntity(PAD);
                charger.configure(4, true, 0, Direction.NORTH);
            });
            context.waitTicks(30);
            server.runCommand("tp @p 11.5 81 14.2 180 16");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.networkController.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("network");
            server.runOnServer(s -> NetworkController.open(s.getPlayerList().getPlayers().getFirst(), PAD.east(), null));
            context.waitTicks(15);
            context.clickScreenButton("5");
            context.waitTicks(53);
            context.runOnClient(mc -> {
                var menu = ((NetworkScreen)mc.gui.screen()).getMenu();
                if (menu.frequency() != 4 || menu.ticks() == 0 || menu.output() != 340000L * menu.ticks()
                        || menu.devices(5) != 1) throw new AssertionError("Wrong supply " + menu.output() + " / " + menu.ticks());
            });
            context.takeScreenshot("power_share");
            context.clickScreenButton("More");
            context.waitTicks(5);
            context.takeScreenshot("remaining_devices");
            context.clickScreenButton("1");
            context.waitTicks(6);
            context.clickScreenButton("Chemicals");
            context.waitTicks(46);
            context.takeScreenshot("steam_volume");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
                player.setItemInHand(hand, new ItemStack(Juganism.networkTablet));
                Juganism.networkTablet.use(s.overworld(), player, hand);
            });
            context.waitTicks(14);
            context.runOnClient(mc -> {
                var menu = ((NetworkScreen)mc.gui.screen()).getMenu();
                if (menu.tab() != 3 || menu.frequency() != 0 || menu.stock() != 1000 * QuantumStore.MB)
                    throw new AssertionError("Handheld selection");
            });
            context.takeScreenshot("network_tablet");
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
