package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.client.juganism.ReactorLogicScreen;
import io.github.jimbozoomer.jugcraft.juganism.ReactorLogic.Mode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;


public final class JuganismLogicReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 1 79 1 19 79 19 minecraft:polished_deepslate");
            server.runCommand("fill 1 80 5 19 84 5 minecraft:stone_bricks");
            server.runCommand("tp @p 8.5 80 10.5 -90 0");
            context.waitTicks(14);
            var pos = new BlockPos(11, 80, 10);
            for (boolean fusion : new boolean[]{false, true}) {
                var block = fusion ? Juganism.fusionLogic : Juganism.fissionLogic;
                server.runOnServer(s -> {
                    var level = s.overworld();
                    var user = s.getPlayerList().getPlayers().getFirst();
                    user.getInventory().clearContent();
                    level.setBlockAndUpdate(pos, block.defaultBlockState());
                    level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                    block.useWithoutItem(level.getBlockState(pos), level, pos, user,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false));
                });
                context.waitTicks(12);
                check(context, fusion, Mode.STOP, 15);
                if (!fusion) {
                    context.clickScreenButton("Activation");
                    context.waitTicks(8);
                    check(context, false, Mode.ACTIVATION, 15);
                    server.runOnServer(s -> s.overworld().removeBlock(pos.below(), false));
                    context.waitTicks(10);
                    check(context, false, Mode.ACTIVATION, 0);
                    context.takeScreenshot("fission_control");
                } else {
                    context.clickScreenButton("Ready for ignition");
                    context.waitTicks(8);
                    check(context, true, Mode.THRESHOLD, -1);
                    context.takeScreenshot("fusion_monitor");
                }
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(8);
            }
        }
    }

    private static void check(ClientGameTestContext context, boolean fusion, Mode mode, int signal) {
        context.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(false);
            if (!(mc.gui.screen() instanceof ReactorLogicScreen screen)) throw new AssertionError("Logic screen");
            var menu = screen.getMenu();
            if (menu.fusion != fusion || menu.mode() != mode || menu.signal() != signal)
                throw new AssertionError("Unexpected setting " + menu.mode() + " " + menu.signal());
        });
    }
}
