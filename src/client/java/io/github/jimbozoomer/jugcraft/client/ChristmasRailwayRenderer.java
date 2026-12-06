package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasRailway;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Seven enamelled cars follow the same two straight tracks and semicircular bends as the baked track. */
public final class ChristmasRailwayRenderer implements BlockEntityRenderer<ChristmasRailway.Clockwork, ChristmasRailwayRenderer.State> {
    private static final List<String> NAMES=List.of("engine","tender","cream_coach","tree_wagon","coal_wagon","red_coach");
    private static final List<ExtraModelKey<BlockStateModel>> MODELS=NAMES.stream()
            .map(name->ExtraModelKey.<BlockStateModel>create(()->"Christmas railway "+name)).toList();
    private static final int[] TRAIN={0,1,2,3,4,5,5};
    private static final double[] SPACING={0,11,21,31.3,41.1,51.4,62.0};
    private static final double STRAIGHT=24, RADIUS=8.25, TURN=Math.PI*RADIUS, LENGTH=2*(STRAIGHT+TURN);
    private BlockStateModel bakedEngine;
    private List<List<BlockStateModelPart>> fleet=List.of();

    public ChristmasRailwayRenderer(BlockEntityRendererProvider.Context context) {}

    public static void register() {
        ModelLoadingPlugin.register(ctx->{
            for (int i=0;i<NAMES.size();i++) ctx.addModel(MODELS.get(i),SimpleUnbakedExtraModel.blockStateModel(
                    Jugcraft.id("block/christmas_railway/"+NAMES.get(i))));
        });
        BlockEntityRenderers.register(ChristmasRailway.CLOCKWORK,ChristmasRailwayRenderer::new);
    }

    public static final class State extends BlockEntityRenderState {
        Direction facing=Direction.NORTH;
        float phase;
        List<List<BlockStateModelPart>> cars=List.of();
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ChristmasRailway.Clockwork entity, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(entity,state,crumbling);
        if (entity.getLevel()==null) return;
        state.facing=entity.getBlockState().getValue(ChristmasRailway.FACING);
        state.phase=entity.phase(entity.getLevel().getGameTime(),partial);
        var manager=(FabricModelManager)Minecraft.getInstance().getModelManager();
        var first=manager.getModel(MODELS.getFirst());
        if (bakedEngine!=first) {
            var cars=new ArrayList<List<BlockStateModelPart>>();
            for (var key:MODELS) {
                var parts=new ArrayList<BlockStateModelPart>();
                manager.getModel(key).collectParts(RandomSource.create(0),parts);
                cars.add(List.copyOf(parts));
            }
            fleet=List.copyOf(cars);
            bakedEngine=first;
        }
        state.cars=fleet;
    }

    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        if (state.cars.isEmpty()) return;
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.rotateDegrees(Axis.YP,-RockingChairRenderer.yRotation(state.facing));
        pose.translate(-2.5,0,-.5);
        for (int i=0;i<TRAIN.length;i++) {
            double d=(LENGTH*(1+state.phase)+STRAIGHT+TURN+10-SPACING[i])%LENGTH;
            double x,z,heading;
            if (d<STRAIGHT) { x=12+d; z=16-RADIUS; heading=0; }
            else if (d<STRAIGHT+TURN) {
                heading=(d-STRAIGHT)/RADIUS;
                x=36+RADIUS*Math.sin(heading); z=16-RADIUS*Math.cos(heading);
            } else if (d<2*STRAIGHT+TURN) {
                x=36-(d-STRAIGHT-TURN); z=16+RADIUS; heading=Math.PI;
            } else {
                heading=Math.PI+(d-2*STRAIGHT-TURN)/RADIUS;
                x=12+RADIUS*Math.sin(heading); z=16-RADIUS*Math.cos(heading);
            }
            pose.pushPose();
            pose.translate(x/16,1.32/16,z/16);
            pose.rotateDegrees(Axis.YP,(float)-Math.toDegrees(heading));
            pose.translate(-.5,0,-.5);
            collector.submitBlockModel(pose,RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),state.cars.get(TRAIN[i]),
                    new int[0],state.lightCoords,OverlayTexture.NO_OVERLAY,0);
            pose.popPose();
        }
        pose.popPose();
    }
}
