package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.GuideAtlas;
import io.github.jimbozoomer.jugcraft.client.HandbookScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.DistributorScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismDistributorReview implements FabricClientGameTest {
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
                var level = s.overworld();
                for (int n = 0; n < 3; n++) {
                    var p = START.east(n * 2);
                    level.setBlockAndUpdate(p, Juganism.distributor.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
                    var d = (DistributorEntity)level.getBlockEntity(p);
                    if (n == 1) d.config.cycle(0);
                    if (n == 2) d.config.cycle(0);
                    if (n == 2) { d.config.cycle(0); d.config.cycle(0); }
                    d.configured(true);
                }
            });
            context.waitTicks(32);
            server.runCommand("tp @p 10.5 81 15 180 19");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(12);
            context.runOnClient(mc -> {
                var models = mc.getModelManager().getBlockStateModelSet();
                for (var variant : Juganism.distributor.getStateDefinition().getPossibleStates())
                    if (models.get(variant) == models.missingModel()) throw new AssertionError("Missing " + variant);
            });
            context.takeScreenshot("distributor_lineup");
            server.runCommand("tp @p 7.25 80 11.6 210 26");
            context.waitTicks(12);
            context.takeScreenshot("distributor_close");
            server.runOnServer(s -> {
                var level = s.overworld();
                var unit = (DistributorEntity)level.getBlockEntity(START);
                unit.redstone = 1;
                JuganismDistributorGameTests.insert(unit, Direction.NORTH,
                        net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.IRON_INGOT), 144);
                unit.buffer.setItem(9, new ItemStack(Juganism.speedUpgrade, 4));
                level.setBlockAndUpdate(START.east(), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(START.west(), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
                level.setBlockAndUpdate(START.north(), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState());
                s.getPlayerList().getPlayers().getFirst().openMenu(unit);
            });
            context.waitTicks(16);
            context.takeScreenshot("distributor_balanced");
            context.clickScreenButton("Redistribute");
            context.waitTicks(6);
            context.clickScreenButton("Right");
            context.waitTicks(4);
            context.clickScreenButton("+");
            context.waitTicks(6);
            context.clickScreenButton("No color");
            context.waitTicks(6);
            context.runOnClient(mc -> {
                var menu = ((DistributorScreen)mc.gui.screen()).getMenu();
                if (!menu.weighted() || !menu.waitForAll() || menu.weight(1) != 22 || menu.color(1) != 0
                        || menu.preview(64)[1] != 22) throw new AssertionError("Distributor controls failed");
            });
            context.takeScreenshot("distributor_weighted");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            context.runOnClient(mc -> Juganism.engineeringGuide.use(mc.level, mc.player,
                    net.minecraft.world.InteractionHand.MAIN_HAND));
            context.waitForScreen(GuideAtlas.class);
            context.waitTicks(8);
            var atlas = context.computeOnClient(mc -> (GuideAtlas)mc.gui.screen());
            context.runOnClient(mc -> {
                if (!atlas.currentTree().equals("juganism"))
                    throw new AssertionError("Engineering Guide opened " + atlas.currentTree());
            });
            context.takeScreenshot("engineering_guide");
            context.runOnClient(mc -> {
                if (!atlas.activate("First steps") || !atlas.currentTree().equals("juganism_start"))
                    throw new AssertionError("Could not reach the first machines");
                if (!atlas.activate("First steps/Your First Power"))
                    throw new AssertionError("Missing introductory power lesson");
            });
            context.waitForScreen(HandbookScreen.class);
            context.waitTicks(4);
            context.runOnClient(mc -> {
                var lesson = (HandbookScreen)mc.gui.screen();
                if (!lesson.getTitle().getString().contains("Engineering")
                        || !lesson.getNarrationMessage().getString().contains("Your First Power"))
                    throw new AssertionError("Unexpected lesson: " + lesson.getNarrationMessage().getString());
            });
            context.takeScreenshot("engineering_start");
            context.runOnClient(mc -> {
                mc.gui.screen().onClose();
                if (mc.gui.screen() != atlas || !atlas.currentTree().equals("juganism_start"))
                    throw new AssertionError("Lost the first machines branch when closing the lesson");
                atlas.onClose();
            });
        }
    }
}
