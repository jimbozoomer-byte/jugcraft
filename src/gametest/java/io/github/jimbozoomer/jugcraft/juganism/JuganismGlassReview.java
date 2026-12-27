package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Private client review of wall, missing corner, floor and return-wall joins. */
public final class JuganismGlassReview implements FabricClientGameTest {
    private static final BlockPos LEFT = new BlockPos(5, 82, 8), RIGHT = new BlockPos(11, 82, 8);

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 8.5 81 15.5 180 1");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -4 78 0 20 79 21 minecraft:polished_deepslate");
            server.runCommand("fill -4 80 3 20 88 3 minecraft:stone_bricks");
            server.runCommand("fill -4 82 3 20 82 3 minecraft:cut_copper");
            server.runCommand("fill 1 84 3 15 84 3 minecraft:sea_lantern");
            server.runCommand("fill 3 80 8 7 84 8 jugcraft:structural_glass");
            server.runCommand("fill 9 80 8 13 84 8 jugcraft:reactor_glass");
            server.runCommand("setblock 11 82 8 jugcraft:laser_focus_matrix");
            context.waitTicks(35);
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                pane(mc, LEFT, Juganism.structuralGlass, Direction.Axis.Z, 0);
                pane(mc, RIGHT, Juganism.focusMatrix, Direction.Axis.Z, 1);
                pane(mc, RIGHT.west(), Juganism.reactorGlass, Direction.Axis.Z, 1);
                pane(mc, LEFT.west(2).above(2), Juganism.structuralGlass, Direction.Axis.Z, 3);
            });
            context.takeScreenshot("juganism_glass");
            server.runCommand("setblock 6 83 8 minecraft:air");
            server.runCommand("setblock 12 83 8 minecraft:air");
            context.waitTicks(15);
            context.runOnClient(mc -> {
                pane(mc, LEFT, Juganism.structuralGlass, Direction.Axis.Z, 1);
                pane(mc, RIGHT, Juganism.focusMatrix, Direction.Axis.Z, 4);
            });
            context.takeScreenshot("juganism_glass_notches");
            server.runCommand("setblock 6 83 8 jugcraft:structural_glass");
            server.runCommand("setblock 12 83 8 jugcraft:reactor_glass");
            server.runCommand("fill 3 80 9 7 80 13 jugcraft:structural_glass");
            server.runCommand("fill 9 80 9 13 80 13 jugcraft:reactor_glass");
            server.runCommand("fill 3 81 9 3 84 13 jugcraft:structural_glass");
            server.runCommand("fill 13 81 9 13 84 13 jugcraft:reactor_glass");
            server.runCommand("fill 3 79 10 13 79 10 minecraft:sea_lantern");
            server.runCommand("tp @p 8.5 86 17.5 180 42");
            context.waitTicks(25);
            context.runOnClient(mc -> {
                pane(mc, new BlockPos(5, 80, 11), Juganism.structuralGlass, Direction.Axis.Y, 0);
                pane(mc, new BlockPos(11, 80, 11), Juganism.reactorGlass, Direction.Axis.Y, 1);
                pane(mc, new BlockPos(3, 82, 11), Juganism.structuralGlass, Direction.Axis.X, 0);
                pane(mc, new BlockPos(13, 82, 11), Juganism.reactorGlass, Direction.Axis.X, 1);
            });
            context.takeScreenshot("juganism_glass_returns");
        }
    }

    private static void pane(Minecraft mc, BlockPos pos, Block expected, Direction.Axis axis, int count) {
        var state = mc.level.getBlockState(pos);
        if (!state.is(expected)) throw new AssertionError("Missing pane at " + pos);
        var model = mc.getModelManager().getBlockStateModelSet().get(state);
        var layer = state.is(Juganism.structuralGlass) ? ChunkSectionLayer.CUTOUT : ChunkSectionLayer.TRANSLUCENT;
        int[] faces = new int[6];
        var out = Renderer.get().quadEmitter(quad -> {
            var side = quad.cullFace();
            if (side == null || quad.chunkLayer() != layer)
                throw new AssertionError("Unexpected glass face or layer at " + pos + " " + side + " " + quad.chunkLayer());
            faces[side.ordinal()]++;
        });
        model.emitQuads(out, mc.level, pos, state, RandomSource.create(0), side -> false);
        for (var side : Direction.values()) {
            // A corner pane also has exposed end caps. Its two screen-facing surfaces still require three patches.
            if (side.getAxis() != axis && count == 3) continue;
            int wanted = side.getAxis() == axis ? count : 0;
            if (faces[side.ordinal()] != wanted)
                throw new AssertionError("Pane " + pos + " " + side + " expected " + wanted + ", got " + faces[side.ordinal()]);
        }
    }
}
