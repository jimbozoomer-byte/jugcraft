package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.client.juganism.PumpScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

public final class JuganismCollectorReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var at = new BlockPos(5, 81, 8);
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 7 10 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 8.85 81.25 12.6 154 21");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var level = s.overworld();
                var gas = FluidVariant.of(PetroFluids.UNSTABLE_DIMENSIONAL_GAS.fluid());
                var dt = FluidVariant.of(net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(
                        io.github.jimbozoomer.jugcraft.Jugcraft.id("liquid_fusion_fuel")));
                level.setBlockAndUpdate(at, Juganism.ambientCollector.defaultBlockState());
                var collector = (PumpEntity)level.getBlockEntity(at);
                collector.output().variant = gas;
                collector.output().amount = 6_740L * FluidNetworks.DROPLETS_PER_MB;
                collector.energy().setAmount(40_000);
                level.setBlockAndUpdate(at.east(2), Juganism.reactionChamber.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                var cell = (SlurryEntity)level.getBlockEntity(at.east(2));
                cell.setItem(2, item("scrap_box").copyWithCount(64));
                insert(cell.gauge(0), gas, 10_000);
                insert(cell.gauge(2), dt, 10_000);
                cell.energy().setAmount(2_000);
                level.setBlockAndUpdate(at.east(3), Juganism.synthesizer.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                var synth = (SlurryEntity)level.getBlockEntity(at.east(3));
                synth.setItem(2, item("empty_crystal").copyWithCount(64));
                insert(synth.gauge(0), FluidVariant.of(PetroFluids.GASES.get("antimatter").fluid()), 2);
                synth.energy().setAmount(900_000_000);
                for (int i : new int[]{0, 2, 3})
                    level.setBlockAndUpdate(at.east(i).below(), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(28);
            context.takeScreenshot("collector_line");
            for (int index : new int[]{0, 2, 3}) {
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (FluidWorkshopEntity)s.overworld().getBlockEntity(at.east(index))));
                context.waitTicks(9);
                context.runOnClient(mc -> {
                    if (index == 0) {
                        if (!(mc.gui.screen() instanceof PumpScreen screen) || !screen.getMenu().collector()
                                || screen.getMenu().getSlot(2).isActive() || screen.getMenu().amount() < 6740)
                            throw new AssertionError("Collector menu");
                    } else if (!(mc.gui.screen() instanceof SlurryScreen screen)
                            || screen.getMenu().status() != SlurryEntity.Status.RUNNING)
                        throw new AssertionError("Running machine " + index);
                });
                context.takeScreenshot(index == 0 ? "collector" : index == 2 ? "crystal" : "matter");
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(5);
            }
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
