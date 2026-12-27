package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SolarHeatEntity;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.Direction;

/** Each mirror follows its own physical inventory slot. Only that four-bit mask needs a packet. */
public final class ClientSolarHeatRenderer implements BlockEntityRenderer<SolarHeatEntity, ClientSolarHeatRenderer.State> {
    private static final net.minecraft.resources.Identifier SKIN = Jugcraft.id("textures/entity/juganism/solar_heat_generator.png");
    private final Collector collector = new Collector();
    public static void register() {
        BlockEntityRenderers.register(Juganism.solarHeatType, ignored -> new ClientSolarHeatRenderer());
        SpecialModelRenderers.ID_MAPPER.put(Jugcraft.id("solar_heat_generator"), Unbaked.CODEC);
    }

    static final class State extends BlockEntityRenderState {
        float facing, angle;
        int highLight, mask;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 96; }

    @Override public void extractRenderState(SolarHeatEntity block, State state, float delta, Vec3 camera,
                                              ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(block, state, crumbling);
        var level = block.getLevel();
        if (level == null) return;
        var pos = block.getBlockPos();
        var base = block.getBlockState();
        var front = base.getValue(BlockStateProperties.HORIZONTAL_FACING);
        state.facing = 180 - front.toYRot();
        state.highLight = LightCoordsUtil.getLightCoords(level, pos.above(6));
        state.angle = SolarHeatEntity.tilt(front, level.getOverworldClockTime());
        state.mask = block.panelMask();
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        collector.render(poses, out, state.facing, state.angle, state.mask, state.lightCoords, state.highLight,
                OverlayTexture.NO_OVERLAY);
    }

    public static void preview(PoseStack stack, SubmitNodeCollector out, Direction facing, int tint) {
        stack.pushPose();
        orient(stack, 180 - facing.toYRot());
        out.submitCustomGeometry(stack, RenderTypes.entityTranslucentCull(SKIN), (pose, consumer) -> {
            var local = new PoseStack();
            local.mulPose(pose.pose());
            Ghost.MODEL.render(local, consumer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint);
        });
        stack.popPose();
    }

    private static final class Ghost {
        private static final ModelPart MODEL = ClientSolarHeatModel.bake();
    }

    private static void orient(PoseStack poses, float facing) {
        poses.translate(.5, 1.5, .5);
        poses.rotateDegrees(Axis.YP, facing);
        poses.rotateDegrees(Axis.ZP, 180);
    }

    record Unbaked() implements SpecialModelRenderer.Unbaked<Boolean> {
        static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<Boolean> bake(SpecialModelRenderer.BakingContext context) { return new Collector(); }
    }

    private static final class Collector implements SpecialModelRenderer<Boolean> {
        final ModelPart root = ClientSolarHeatModel.bake();
        final ModelPart base = root.getChild("base"), body = root.getChild("middle"), top = root.getChild("top");
        final ModelPart pivot = top.getChild("panel");
        final ModelPart[] mirrors = {pivot.getChild("panel_a_r1"), pivot.getChild("panel_b_r1"),
                pivot.getChild("panel_c_r1"), pivot.getChild("panel_d_r1")};

        Collector() {
            // Keep the shared frame immutable between submissions. Draw the fitted leaves independently.
            pivot.visible = false;
        }

        @Override public Boolean extractArgument(ItemStack stack) { return true; }
        @Override public void getExtents(Consumer<Vector3fc> result) {
            result.accept(new Vector3f(-3, 0, -3));
            result.accept(new Vector3f(4, 7, 4));
        }

        @Override public void submit(Boolean arg, PoseStack poses, SubmitNodeCollector out, int light, int overlay,
                                     boolean foil, int outline) {
            render(poses, out, 180, 0, 15, light, light, overlay);
        }

        void render(PoseStack poses, SubmitNodeCollector out, float facing, float angle, int mask,
                    int light, int highLight, int overlay) {
            var surface = RenderTypes.entityCutout(SKIN);
            poses.pushPose();
            orient(poses, facing);
            var layer = out.order(0);
            layer.submitModelPart(base, poses, surface, light, overlay, null);
            layer.submitModelPart(body, poses, surface, light, overlay, null);
            poses.translate(0, -40F / 16, 0);
            poses.rotateDegrees(Axis.XP, angle);
            poses.translate(0, 40F / 16, 0);
            layer.submitModelPart(top, poses, surface, highLight, overlay, null);
            top.translateAndRotate(poses);
            pivot.translateAndRotate(poses);
            for (int i = 0; i < mirrors.length; i++)
                if ((mask & (1 << i)) != 0) layer.submitModelPart(mirrors[i], poses, surface, highLight, overlay, null);
            poses.popPose();
        }
    }
}
