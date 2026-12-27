package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.RadioactiveScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismRadioactiveGameTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismRadioactiveReview implements FabricClientGameTest {
    private static final BlockPos START = new BlockPos(8, 80, 9);
    private static final BlockPos END = START.east(3);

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
                var source = place(worldLevel, player, START, false);
                var sink = place(worldLevel, player, END, true);
                source.energy.setAmount(923_000);
                sink.energy.setAmount(705_000);
                insert(source, "nuclear_waste", 42500);
                for (var p : java.util.List.of(START, END)) {
                    var state = worldLevel.getBlockState(p);
                    worldLevel.setBlockAndUpdate(p, state.setValue(FACING, Direction.SOUTH));
                }
                sink.configure(0, true, false, 1 << Direction.EAST.ordinal());
            });
            context.waitTicks(30);
            server.runCommand("tp @p 10 81 13 180 19");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.radioactivePort.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("gas_link");
            for (var pos : java.util.List.of(START, END)) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (RadioactiveEntity)s.overworld().getBlockEntity(pos)));
                context.waitTicks(17);
                context.runOnClient(mc -> {
                    var menu = ((RadioactiveScreen)mc.gui.screen()).getMenu();
                    if (menu.peers() != 1 || menu.stock() < 1 || menu.flow() != 10 || menu.receiving() != pos.equals(END))
                        throw new AssertionError("Inactive gas link " + menu.status() + " " + menu.flow());
                });
                context.takeScreenshot(pos.equals(START) ? "gas_send" : "gas_receive");
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(10);
            }
        }
    }
}
