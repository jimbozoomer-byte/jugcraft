package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.IndustrialPumpScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.material.Fluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismPumpReview implements FabricClientGameTest {
    private static final BlockPos WELL = new BlockPos(8, 80, 9);
    private static final BlockPos ZONE = WELL.east(5);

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
                for (var pos : java.util.List.of(WELL, ZONE)) {
                    var block = pos.equals(WELL) ? Juganism.industrialPump : Juganism.digitalPump;
                    var state = block.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                    worldLevel.setBlockAndUpdate(pos, state);
                    block.setPlacedBy(worldLevel, pos, state, player, new ItemStack(block));
                }
                var pump = (IndustrialPumpEntity)worldLevel.getBlockEntity(WELL);
                var pipe = Juganism.PIPES.get(2).defaultBlockState();
                worldLevel.setBlockAndUpdate(WELL.north().west(2), pipe);
                var well = WELL.north().west(3);
                worldLevel.setBlockAndUpdate(well, pipe);
                worldLevel.setBlockAndUpdate(well.below(), pipe.setValue(MechanicalPipe.SOURCE, 1));
                pump.energy().setAmount(16_000_000);
                var digital = (IndustrialPumpEntity)worldLevel.getBlockEntity(ZONE);
                digital.energy().setAmount(12_410_000);
                digital.stock.add(Fluids.WATER, 329_000 * FluidNetworks.DROPLETS_PER_MB);
                digital.stock.add(Fluids.LAVA, 115_000 * FluidNetworks.DROPLETS_PER_MB);
                digital.rules.add(new PumpSettings.Rule(Fluids.WATER, "exact"));
                digital.rules.add(new PumpSettings.Rule(Fluids.LAVA, "exact"));
                digital.setChanged();
            });
            context.waitTicks(30);
            server.runCommand("tp @p 9.5 81 15.6 190 8");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(14);
            context.runOnClient(mc -> {
                for (var pos : java.util.List.of(WELL.above(), ZONE.above())) {
                    var state = mc.level.getBlockState(pos);
                    var models = mc.getModelManager().getBlockStateModelSet();
                    for (var variant : state.getBlock().getStateDefinition().getPossibleStates())
                        if (state.isAir() || models.get(variant) == models.missingModel())
                            throw new AssertionError("Rejected pump model " + variant);
                }
            });
            context.takeScreenshot("pumps");
            server.runCommand("tp @p 7.5 80 12.8 180 8");
            context.waitTicks(6);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (IndustrialPumpEntity)s.overworld().getBlockEntity(WELL)));
            context.waitTicks(15);
            context.runOnClient(mc -> {
                var menu = ((IndustrialPumpScreen)mc.gui.screen()).getMenu();
                if (menu.flow() != 8000 || menu.total() < 8000 || menu.draw() != 16000)
                    throw new AssertionError("Industrial gauges " + menu.status() + " " + menu.total());
            });
            context.takeScreenshot("industrial_intake");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            server.runCommand("tp @p 13.5 80 12.8 180 8");
            context.waitTicks(8);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (IndustrialPumpEntity)s.overworld().getBlockEntity(ZONE)));
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var menu = ((IndustrialPumpScreen)mc.gui.screen()).getMenu();
                if (menu.total() != 444_000 || menu.type(1) != Fluids.LAVA || menu.running())
                    throw new AssertionError("Digital stock");
            });
            context.takeScreenshot("digital_stock");
            context.clickScreenButton("Zone");
            context.waitTicks(6);
            context.takeScreenshot("digital_range");
            context.clickScreenButton("Start");
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var menu = ((IndustrialPumpScreen)mc.gui.screen()).getMenu();
                if (!menu.running()) throw new AssertionError("Zone did not start");
            });
            context.takeScreenshot("digital_survey");
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
