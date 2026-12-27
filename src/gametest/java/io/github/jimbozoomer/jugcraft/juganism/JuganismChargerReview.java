package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ChargerScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismChargerReview implements FabricClientGameTest {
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
            });
            context.waitTicks(30);
            server.runCommand("tp @p 10.5 81 13.6 180 20");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var block : Juganism.CHARGERS)
                    for (var variant : block.getStateDefinition().getPossibleStates())
                        if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("chargers");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (ChargerEntity)s.overworld().getBlockEntity(START.east(3))));
            context.waitTicks(13);
            context.runOnClient(mc -> {
                var menu = ((ChargerScreen)mc.gui.screen()).getMenu();
                if (menu.frequency() != 4 || menu.rate() != 256000) throw new AssertionError("No wireless input " + menu.status());
            });
            context.takeScreenshot("receiver");
            context.clickScreenButton("Up");
            context.waitTicks(12);
            context.takeScreenshot("plate_up");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            server.runCommand("tp @p 12.5 80 12.5 180 15");
            context.waitTicks(8);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (ChargerEntity)s.overworld().getBlockEntity(PAD)));
            context.waitTicks(12);
            context.takeScreenshot("pad_local");
            context.clickScreenButton("Use quantum");
            context.waitTicks(20);
            context.takeScreenshot("pad_unlinked");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                if (!(player.containerMenu instanceof ChargerMenu menu) || !menu.wireless())
                    throw new AssertionError("Expected quantum mode in " + player.containerMenu);
            });
            context.clickScreenButton(">");
            context.waitTicks(20);
            context.takeScreenshot("pad_quantum");
            context.runOnClient(mc -> {
                var menu = ((ChargerScreen)mc.gui.screen()).getMenu();
                if (menu.frequency() != 0 || menu.reserve() != 502500000 || menu.available() != 0)
                    throw new AssertionError("Pad frequency " + menu.frequency() + " local " + menu.reserve() + " available " + menu.available() + " mode " + menu.wireless());
            });

            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
