package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessBlock;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One moving part for each active MM housing. The world clock supplies motion without server packets. */
public final class ClientProcessorRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, ClientProcessorRenderer.State> {
    private static final ModelPart CORE = cube(16, 32);
    private static final ModelPart ROD = cube(4, 16);

    public static void register() {
        BlockEntityRenderers.register(Juganism.gasProcessType, ignored -> new ClientProcessorRenderer<>());
        BlockEntityRenderers.register(Juganism.slurryType, ignored -> new ClientProcessorRenderer<>());
    }

    private static ModelPart cube(int size, int texture) {
        var mesh = new MeshDefinition();
        float h = -size / 2F;
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create().texOffs(0, 0)
                .addBox(h, h, h, size, size, size), PartPose.ZERO);
        return LayerDefinition.create(mesh, texture, texture).bakeRoot();
    }

    static final class State extends BlockEntityRenderState {
        boolean mixer;
        float angle, facing;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 48; }

    @Override public boolean shouldRender(T cell, Vec3 camera) {
        var state = cell.getBlockState();
        return (state.is(Juganism.largeSynthesizer) || state.getBlock() instanceof GasProcessBlock gas
                && gas.large && gas.kind == GasProcessBlock.Kind.MIXING)
                && state.getValue(LIT) && BlockEntityRenderer.super.shouldRender(cell, camera);
    }

    @Override public void extractRenderState(T cell, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(cell, state, crumbling);
        var block = cell.getBlockState();
        state.mixer = block.getBlock() instanceof GasProcessBlock;
        state.facing = 180 - block.getValue(HORIZONTAL_FACING).toYRot();
        var level = cell.getLevel();
        if (level != null) {
            state.angle = (level.getGameTime() % 360 + delta) * (state.mixer ? -5 : 4);
            if (state.mixer) state.lightCoords = LightCoordsUtil.getLightCoords(level, cell.getBlockPos().above(2));
        }
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        poses.pushPose();
        poses.translate(.5, 1.5, .5);
        poses.rotateDegrees(Axis.YP, state.facing);
        if (state.mixer) {
            poses.translate(0, 11F / 16, 0);
            poses.rotateDegrees(Axis.YP, state.angle);
            poses.rotateDegrees(Axis.XP, 180);
            var skin = Jugcraft.id("textures/block/juganism/large_machine/large_pigment_mixer/rod.png");
            out.order(0).submitModelPart(ROD, poses, RenderTypes.entityCutout(skin),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        } else {
            poses.translate(-5.5F / 16, 0, -5.5F / 16);
            poses.rotateDegrees(Axis.YP, state.angle);
            poses.rotateDegrees(Axis.XP, 36);
            poses.rotateDegrees(Axis.ZP, state.angle);
            poses.scale(.5F, .5F, .5F);
            var skin = Jugcraft.id("textures/entity/juganism/energy_core.png");
            out.order(0).submitModelPart(CORE, poses, RenderTypes.entityTranslucent(skin),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null, 0xffbb66ff);
        }
        poses.popPose();
    }
}
