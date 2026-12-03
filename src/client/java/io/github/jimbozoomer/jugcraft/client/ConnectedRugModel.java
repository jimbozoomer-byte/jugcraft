package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Bake the perimeter of each connected rug into the ordinary chunk mesh. */
public final class ConnectedRugModel extends WrapperBlockStateModel {
    private static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
    private static final List<String> PATCHES = List.of("outer", "edge_x", "edge_z", "field", "inner");
    private static List<Quarter> quarters() {
        return List.of(
            new Quarter("nw", -1, -1, WEST, NORTH, 128), new Quarter("ne", 1, -1, EAST, NORTH, 16),
            new Quarter("se", 1, 1, EAST, SOUTH, 32), new Quarter("sw", -1, 1, WEST, SOUTH, 64));
    }

    private static final class Quarter {
        final String name;
        final int dx, dz, alongX, alongZ, diagonal;
        final List<ExtraModelKey<BlockStateModel>> models;

        Quarter(String name, int dx, int dz, int alongX, int alongZ, int diagonal) {
            this.name = name;
            this.dx = dx;
            this.dz = dz;
            this.alongX = alongX;
            this.alongZ = alongZ;
            this.diagonal = diagonal;
            models = PATCHES.stream().map(type -> ExtraModelKey.<BlockStateModel>create(
                    () -> "Rug " + name + " " + type)).toList();
        }

        int patch(int mask) {
            if ((mask & alongX) == 0) return (mask & alongZ) == 0 ? 0 : 1;
            if ((mask & alongZ) == 0) return 2;
            return (mask & diagonal) != 0 ? 3 : 4;
        }
    }

    // Fabric geometry keys must uniquely identify this model and its geometry, including across resource reloads.
    private final Object[] geometryKeys = new Object[256];

    private final List<Quarter> quarters;

    private ConnectedRugModel(BlockStateModel wrapped, List<Quarter> quarters) {
        super(wrapped);
        this.quarters = quarters;
        java.util.Arrays.setAll(geometryKeys, i -> new Object());
    }

    public static void register() {
        register("red_drivers_rug", "reindeer_livery");
        register("coral_dot_rug", "home");
    }

    private static void register(String id, String folder) {
        var rug = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
        var quarters = quarters();
        ModelLoadingPlugin.register(ctx -> {
            for (var q : quarters) {
                for (int i = 0; i < PATCHES.size(); i++) {
                    String name = "block/" + folder + "/rug_" + q.name + "_" + PATCHES.get(i);
                    ctx.addModel(q.models.get(i), SimpleUnbakedExtraModel.blockStateModel(Jugcraft.id(name)));
                }
            }
            ctx.modifyBlockModelAfterBake().register((model, context) ->
                    context.state().is(rug) ? new ConnectedRugModel(model, quarters) : model);
        });
    }

    private int neighbours(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        var block = state.getBlock();
        int x = pos.getX(), y = pos.getY(), z = pos.getZ(), mask = 0;
        var at = new BlockPos.MutableBlockPos();
        if (level.getBlockState(at.set(x, y, z - 1)).is(block)) mask |= NORTH;
        if (level.getBlockState(at.set(x + 1, y, z)).is(block)) mask |= EAST;
        if (level.getBlockState(at.set(x, y, z + 1)).is(block)) mask |= SOUTH;
        if (level.getBlockState(at.set(x - 1, y, z)).is(block)) mask |= WEST;
        for (var q : quarters) {
            if ((mask & q.alongX) != 0 && (mask & q.alongZ) != 0
                    && level.getBlockState(at.set(x + q.dx, y, z + q.dz)).is(block)) mask |= q.diagonal;
        }
        return mask;
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<@Nullable Direction> cullTest) {
        int mask = neighbours(level, pos, state);
        if (mask == 0) {
            wrapped.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }
        var manager = (FabricModelManager) Minecraft.getInstance().getModelManager();
        for (var q : quarters) {
            manager.getModel(q.models.get(q.patch(mask))).emitQuads(emitter, level, pos, state, random, cullTest);
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return geometryKeys[neighbours(level, pos, state)];
    }
}
