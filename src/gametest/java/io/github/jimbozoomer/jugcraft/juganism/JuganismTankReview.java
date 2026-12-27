package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class JuganismTankReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var at = new BlockPos(5, 81, 8);
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 24 79 23 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 4 24 87 4 minecraft:stone_bricks");
            server.runCommand("fill -4 83 4 24 83 4 minecraft:cut_copper");
            server.runCommand("fill 4 79 7 10 79 9 minecraft:smooth_stone");
            server.runCommand("tp @p 10.3 82.4 13.2 145 17");
            context.waitTicks(14);
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int i = 0; i < 4; i++) {
                    var block = i < 2 ? Juganism.MID_TANKS.get(i) : Juganism.MAX_TANKS.get(i);
                    var pos = at.east(i);
                    level.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
                    var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                    level.setBlockAndUpdate(pos, state);
                    block.setPlacedBy(level, pos, state, null, new net.minecraft.world.item.ItemStack(block));
                }
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(30);
            context.takeScreenshot("tanks");
            server.runCommand("tp @p 2.5 82.4 5.3 -54 18");
            context.waitTicks(20);
            context.takeScreenshot("tanks_reverse");
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
