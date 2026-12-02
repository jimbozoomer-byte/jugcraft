package io.github.jimbozoomer.jugcraft.client;

import com.mojang.math.Quadrant;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.GingerbreadStorefront;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Select the baked border for the four neighbours in the same storefront plane when building a chunk mesh. */
public final class GingerbreadJoins extends WrapperBlockStateModel {
    private static final ExtraModelKey<BlockStateModel[][]> PANELS = ExtraModelKey.create(() -> "biscuit borders");
    private static final ExtraModelKey<BlockStateModel[][]> WINDOWS = ExtraModelKey.create(() -> "sugar window frames");
    private final ExtraModelKey<BlockStateModel[][]> key;
    private final int turn;

    private GingerbreadJoins(BlockStateModel single, BlockState state, ExtraModelKey<BlockStateModel[][]> key) {
        super(single);
        this.key = key;
        turn = switch (GingerbreadStorefront.modelFacing(state)) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> {
            context.addModel(PANELS, new Borders("biscuit", 4));
            context.addModel(WINDOWS, new Borders("window", 2));
            context.modifyBlockModelAfterBake().register((model, ctx) -> {
                BlockState state = ctx.state();
                if (state.getBlock() == GingerbreadStorefront.BISCUIT_PANEL) return new GingerbreadJoins(model, state, PANELS);
                if (state.getBlock() == GingerbreadStorefront.SWEET_WINDOW) return new GingerbreadJoins(model, state, WINDOWS);
                return model;
            });
        });
    }

    private record Borders(String name, int turns) implements UnbakedExtraModel<BlockStateModel[][]> {
        private Identifier modelId(int edges) {
            return Jugcraft.id("block/gingerbread_storefront/" + name + "_" + edges);
        }

        @Override public void resolveDependencies(ResolvableModel.Resolver resolver) {
            for (int edge = 1; edge < 16; ++edge) resolver.markDependency(modelId(edge));
        }

        @Override public BlockStateModel[][] bake(ModelBaker baker) {
            var models = new BlockStateModel[turns][16];
            for (int edge = 1; edge < 16; ++edge) {
                var base = new Variant(modelId(edge));
                for (int i = 0; i < turns; ++i) {
                    var part = base.withYRot(Quadrant.parseJson(90 * i)).bake(baker);
                    models[i][edge] = new SingleVariant(part);
                }
            }
            return models;
        }
    }

    private BlockStateModel joined(BlockAndTintGetter view, BlockPos pos, BlockState state) {
        int edges = GingerbreadStorefront.joinedEdges(view, pos, state);
        return edges == 0 ? wrapped : Minecraft.getInstance().getModelManager().getModel(key)[turn][edges];
    }

    @Override public void emitQuads(QuadEmitter emitter, BlockAndTintGetter view, BlockPos pos, BlockState state,
            RandomSource random, Predicate<@Nullable Direction> cull) {
        joined(view, pos, state).emitQuads(emitter, view, pos, state, random, cull);
    }

    @Override public @Nullable Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state,
            RandomSource random) {
        return joined(view, pos, state);
    }
}

