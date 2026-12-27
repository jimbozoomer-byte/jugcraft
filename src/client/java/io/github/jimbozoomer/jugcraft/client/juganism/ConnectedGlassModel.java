package io.github.jimbozoomer.jugcraft.client.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import static net.minecraft.core.Direction.*;

/** Select the supplied glass border patches once when building the chunk mesh. */
public final class ConnectedGlassModel extends WrapperBlockStateModel {
    // Tangents point right and down as viewed from outside, following QuadEmitter.square's UV axes.
    private record Face(Direction normal, Direction right, Direction down) {}
    private static final Face[] FACES = {
            new Face(NORTH, WEST, DOWN), new Face(SOUTH, EAST, DOWN),
            new Face(EAST, NORTH, DOWN), new Face(WEST, SOUTH, DOWN),
            new Face(UP, EAST, SOUTH), new Face(DOWN, EAST, NORTH)
    };
    // Four 16x16 tiles in the supplied 32x32 CTM sheet. The ordinary block supplies the fifth.
    private static final int FIELD = 0, VERTICAL = 1, HORIZONTAL = 2, INNER = 3, OUTER = 4;

    private final boolean structural;
    private final ExtraModelKey<BlockStateModel> sheet;

    private ConnectedGlassModel(BlockStateModel original, boolean structural, ExtraModelKey<BlockStateModel> sheet) {
        super(original);
        this.structural = structural;
        this.sheet = sheet;
    }

    public static void register() {
        register(Juganism.structuralGlass, "structural_glass");
        register(Juganism.reactorGlass, "reactor_glass");
        register(Juganism.focusMatrix, "laser_focus_matrix");
    }

    private static void register(Block block, String name) {
        var key = ExtraModelKey.<BlockStateModel>create(() -> "JUGANISM glass " + name);
        ModelLoadingPlugin.register(ctx -> {
            var id = Jugcraft.id("block/juganism/connected/" + name);
            ctx.addModel(key, SimpleUnbakedExtraModel.blockStateModel(id));
            ctx.modifyBlockModelAfterBake().register((model, context) -> context.state().is(block)
                    ? new ConnectedGlassModel(model, block == Juganism.structuralGlass, key) : model);
        });
    }

    private boolean joins(BlockAndTintGetter view, BlockPos pos) {
        var state = view.getBlockState(pos);
        return structural ? state.is(Juganism.structuralGlass) : state.is(Juganism.reactorGlass) || state.is(Juganism.focusMatrix);
    }

    @Override
    public void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<@Nullable Direction> cullTest) {
        int neighbors = 0;
        var at = new BlockPos.MutableBlockPos();
        for (var face : FACES) {
            if (joins(view, at.setWithOffset(pos, face.normal))) neighbors |= 1 << face.normal.ordinal();
        }
        if (neighbors == 0) {
            wrapped.emitQuads(out, view, pos, state, random, cullTest);
            return;
        }
        var manager = (FabricModelManager)Minecraft.getInstance().getModelManager();
        var tiles = manager.getModel(sheet).particleMaterial();
        var original = wrapped.particleMaterial();
        for (var face : FACES) {
            Direction normal = face.normal;
            if ((neighbors & (1 << normal.ordinal())) != 0 || cullTest.test(normal)) continue;

            // A return wall in front of the next pane ends this run. Keep a rim at that inside turn.
            int visible = neighbors;
            for (var neighbor : FACES) {
                Direction side = neighbor.normal;
                if (side.getAxis() == normal.getAxis() || (visible & (1 << side.ordinal())) == 0) continue;
                if (joins(view, at.setWithOffset(pos, side).move(normal))) visible &= ~(1 << side.ordinal());
            }
            Direction left = face.right.getOpposite(), up = face.down.getOpposite();
            int nw = patch(view, pos, at, visible, left, up, normal);
            int ne = patch(view, pos, at, visible, face.right, up, normal);
            int sw = patch(view, pos, at, visible, left, face.down, normal);
            int se = patch(view, pos, at, visible, face.right, face.down, normal);
            if (nw == ne && nw == sw && nw == se) {
                emit(out, normal, original, tiles, nw, 0, 0, 1, 1);
            } else {
                emit(out, normal, original, tiles, nw, 0, 0, .5f, .5f);
                emit(out, normal, original, tiles, ne, .5f, 0, 1, .5f);
                emit(out, normal, original, tiles, sw, 0, .5f, .5f, 1);
                emit(out, normal, original, tiles, se, .5f, .5f, 1, 1);
            }
        }
    }

    private int patch(BlockAndTintGetter view, BlockPos pos, BlockPos.MutableBlockPos at, int mask,
                      Direction horizontal, Direction vertical, Direction normal) {
        boolean x = (mask & (1 << horizontal.ordinal())) != 0, y = (mask & (1 << vertical.ordinal())) != 0;
        if (!x) return y ? VERTICAL : OUTER;
        if (!y) return HORIZONTAL;
        at.setWithOffset(pos, horizontal).move(vertical);
        return joins(view, at) && !joins(view, at.move(normal)) ? FIELD : INNER;
    }

    private void emit(QuadEmitter out, Direction normal, Material.Baked original, Material.Baked tiles,
                      int tile, float left, float top, float right, float bottom) {
        if (structural && tile == FIELD) return; // The cutout glass has a completely clear center.
        float scale = tile == OUTER ? 1 : .5f;
        float u = tile == OUTER ? 0 : (tile & 1) * .5f;
        float v = tile == OUTER ? 0 : (tile >> 1) * .5f;
        out.square(normal, left, 1 - bottom, right, 1 - top, 0);
        out.uv(0, u + left * scale, v + top * scale);
        out.uv(1, u + left * scale, v + bottom * scale);
        out.uv(2, u + right * scale, v + bottom * scale);
        out.uv(3, u + right * scale, v + top * scale);
        out.materialBake(tile == OUTER ? original : tiles, MutableQuadView.BAKE_NORMALIZED);
        out.shadeMode(ShadeMode.VANILLA);
        out.emit();
    }

    @Override
    public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        // Surrounding blocks, including diagonals, determine the mesh independently of the block state.
        return null;
    }
}
