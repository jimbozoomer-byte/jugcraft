package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.SpsScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismSpsReview implements FabricClientGameTest {
    private static final BlockPos RIG = new BlockPos(6, 83, 8);
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 -1 26 79 24 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 -1 26 92 -1 minecraft:stone_bricks");
            server.runCommand("fill -4 85 -1 26 85 -1 minecraft:sea_lantern");
            server.runCommand("fill 2 79 4 11 79 12 minecraft:smooth_stone");
            server.runCommand("fill 13 80 8 13 82 8 minecraft:polished_andesite");
            server.runCommand("tp @p 14.5 82 19.75 147 4");
            context.waitTicks(12);
            server.runOnServer(s -> {
                var worldLevel = s.overworld();
                var rig = JuganismSpsGameTests.place(worldLevel, RIG);
                worldLevel.setBlockAndUpdate(RIG.east(3), Juganism.spsPort.defaultBlockState());
                worldLevel.setBlockAndUpdate(RIG.east(2), Juganism.superchargedCoil.defaultBlockState().setValue(FACING, Direction.WEST));
                worldLevel.setBlockAndUpdate(RIG.below(4), Juganism.CUBES.getLast().defaultBlockState().setValue(FACING, Direction.UP));
                ((EnergyCubeEntity)worldLevel.getBlockEntity(RIG.below(4))).energy().setAmount(245_000_000);
                worldLevel.setBlockAndUpdate(RIG.east(7), Juganism.laser.defaultBlockState().setValue(FACING, Direction.WEST));
                var link = (WorkshopLaser.Cell)worldLevel.getBlockEntity(RIG.east(7));
                try (var tx = Transaction.openOuter()) {
                    link.energy.insert(2_000_000, tx);
                    tx.commit();
                }
                if (JuganismSpsGameTests.supply(rig, 2000, 630_000_000) != 630_000_000)
                    throw new AssertionError("Coil not engaged");
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(35);
            context.runOnClient(mc -> {
                var main = (SpsPlant)mc.level.getBlockEntity(RIG.offset(-2, -1, 3));
                var link = (WorkshopLaser.Cell)mc.level.getBlockEntity(RIG.east(7));
                if (main == null || main.effectOffset() == null || !RIG.equals(main.getBlockPos().offset(main.effectOffset())))
                    throw new AssertionError("Missing chamber pulse");
                if (link == null || link.length() != 4) throw new AssertionError("Missing energy link");
            });
            context.takeScreenshot("sps_active");
            server.runCommand("tp @p 21.5 80 11.5 167 8");
            server.runCommand("fill 15 79 2 25 79 9 minecraft:smooth_stone");
            server.runCommand("fill 15 79 3 25 79 3 minecraft:polished_andesite");
            server.runCommand("setblock 22 80 2 minecraft:barrel");
            server.runOnServer(s -> {
                var level = s.overworld();
                var start = new BlockPos(16, 80, 3);
                level.setBlockAndUpdate(start, Juganism.laser.defaultBlockState().setValue(FACING, Direction.EAST));
                level.setBlockAndUpdate(start.east(3), Juganism.amplifier.defaultBlockState().setValue(FACING, Direction.EAST));
                level.setBlockAndUpdate(start.east(6), Juganism.tractor.defaultBlockState().setValue(FACING, Direction.SOUTH));
                var source = (WorkshopLaser.Cell)level.getBlockEntity(start);
                var relay = (WorkshopLaser.Cell)level.getBlockEntity(start.east(3));
                for (int click = 0; click < 3; click++) relay.cycle();
                try (var tx = Transaction.openOuter()) {
                    source.energy.insert(2_000_000, tx);
                    tx.commit();
                }
            });
            context.waitTicks(38);
            context.runOnClient(mc -> {
                var link = (WorkshopLaser.Cell)mc.level.getBlockEntity(new BlockPos(19, 80, 3));
                if (link == null || link.length() != 3) throw new AssertionError("Missing amplifier pulse");
            });
            context.takeScreenshot("laser_chain");
            server.runCommand("tp @p 5.5 81 14 180 0");
            server.runCommand("gamemode survival @p");
            context.waitTicks(14);
            server.runOnServer(s -> ((SpsPlant)s.overworld().getBlockEntity(RIG.offset(-2, -1, 3)))
                    .inspect(s.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(11);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof SpsScreen screen)) throw new AssertionError("SPS screen");
                var menu = screen.getMenu();
                if (menu.coils() != 2 || menu.output() || menu.progress() <= 630
                        || menu.amount(0) + menu.progress() != 2000) throw new AssertionError("SPS progress");
            });
            context.takeScreenshot("sps_panel");
            context.runOnClient(mc -> {
                var menu = ((SpsScreen)mc.gui.screen()).getMenu();
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (!((SpsScreen)mc.gui.screen()).getMenu().output()) throw new AssertionError("Switch output");
                mc.gui.screen().onClose();
            });
            var pos = RIG.offset(4, -3, 4);
            server.runCommand("tp @p 10.95 80 15.6 172 17");
            server.runOnServer(s -> JuganismSpsGameTests.setupSynthesis(s.overworld(), pos));
            context.waitTicks(20);
            context.runOnClient(mc -> {
                if (!mc.level.getBlockState(pos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT))
                    throw new AssertionError("Idle synthesis model during work");
            });
            context.takeScreenshot("synthesis");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .openMenu((SlurryEntity)s.overworld().getBlockEntity(pos)));
            context.waitTicks(20);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof SlurryScreen screen)) throw new AssertionError("Open synthesis panel");
                var menu = screen.getMenu();
                if (menu.baseCost() != 100_000 || menu.energy() < 900_000_000 || menu.capacity() != 1_000_000_000
                        || menu.amount(0) != 7 || menu.progress() == 0 || menu.energy() + 100_000 * menu.progress() != 1_000_000_000)
                    throw new AssertionError("Incorrect high JE payment on client");
            });
            context.takeScreenshot("synthesis_panel");
            context.runOnClient(mc -> {
                mc.gui.screen().onClose();
                if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
        }
    }
}
