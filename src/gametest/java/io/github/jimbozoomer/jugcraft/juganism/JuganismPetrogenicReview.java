package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.PetrogenicScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.level.material.Fluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismPetrogenicReview implements FabricClientGameTest {
    private static final BlockPos BIG = new BlockPos(8, 80, 9);
    private static final BlockPos SMALL = BIG.east(3);
    private static void click(ClientGameTestContext context, int index) {
        context.runOnClient(mc -> ((PetrogenicScreen)mc.gui.screen()).children().stream()
                .filter(element -> element instanceof Button button && button.visible && button.getMessage().getString().isEmpty())
                .map(Button.class::cast).skip(index).findFirst().orElseThrow()
                .onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0)));
        context.waitTicks(5);
    }
    private static void feed(PetrogenicEntity unit, int tank, int amount) {
        try (var tx = Transaction.openOuter()) {
            long drops = amount * (long)FluidNetworks.DROPLETS_PER_MB;
            if (unit.inlet(tank).insert(FluidVariant.of(tank == 0 ? Fluids.WATER : Fluids.LAVA), drops, tx) != drops)
                throw new AssertionError("Cannot charge tank");
            tx.commit();
        }
    }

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
                var state = Juganism.synthesisPlant.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                worldLevel.setBlockAndUpdate(BIG, state);
                Juganism.synthesisPlant.setPlacedBy(worldLevel, BIG, state, s.getPlayerList().getPlayers().getFirst(),
                        new ItemStack(Juganism.synthesisPlant));
                var unit = (PetrogenicEntity)worldLevel.getBlockEntity(BIG);
                unit.energy.setAmount(64_000_000);
                feed(unit, WATER, 1_200_000);
                feed(unit, LAVA, 1_980_000);
                unit.setItem(HYDRO, new ItemStack(Juganism.hydroCondenser, 2));
                for (int i = 0; i < 8; i++) unit.select(i, i);
                worldLevel.setBlockAndUpdate(SMALL, Juganism.rockSynthesizer.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                var small = (PetrogenicEntity)worldLevel.getBlockEntity(SMALL);
                small.energy.setAmount(160_000);
                feed(small, WATER, 15_500);
                feed(small, LAVA, 14_500);
            });
            context.waitTicks(40);
            server.runCommand("tp @p 5.5 80 14.2 211 4");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(12);
            context.takeScreenshot("synthesis_plant");
            server.runCommand("tp @p 10.5 80 13.5 180 11");
            context.waitTicks(5);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((PetrogenicEntity)s.overworld().getBlockEntity(SMALL)));
            context.waitTicks(12);
            click(context, 3);
            context.waitTicks(17);
            context.runOnClient(mc -> {
                var menu = ((PetrogenicScreen)mc.gui.screen()).getMenu();
                if (menu.target(0) != 3 || menu.draw() != 200 || menu.progress(0) == 0) throw new AssertionError("Obsidian cost");
            });
            context.takeScreenshot("synthesizer");
            context.clickScreenButton(">");
            context.waitTicks(30);
            context.takeScreenshot("synthesizer_rocks");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(5);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((PetrogenicEntity)s.overworld().getBlockEntity(BIG)));
            context.waitTicks(16);
            context.runOnClient(mc -> {
                var menu = ((PetrogenicScreen)mc.gui.screen()).getMenu();
                if (menu.count() < 8 || menu.rate() <= 0 || menu.tank(LAVA) < 1_000_000 || menu.stored() <= 1_000_000)
                    throw new AssertionError("Eight-line gauges");
            });
            context.takeScreenshot("plant_lines");
            click(context, 1);
            context.takeScreenshot("plant_selection");
            click(context, 20);
            context.waitTicks(8);
            context.runOnClient(mc -> {
                if (((PetrogenicScreen)mc.gui.screen()).getMenu().target(1) != 12) throw new AssertionError("Smooth Basalt selection");
            });
            context.clickScreenButton("Buffer");
            context.waitTicks(5);
            context.takeScreenshot("plant_buffer");
            context.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
