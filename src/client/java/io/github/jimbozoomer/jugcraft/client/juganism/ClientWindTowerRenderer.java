package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorEntity;
import java.util.WeakHashMap;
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

/** The tower has a single rotating hub. Its phase stays local even when the power output changes. */
public final class ClientWindTowerRenderer implements BlockEntityRenderer<LargeGeneratorEntity, ClientWindTowerRenderer.State> {
    private static final net.minecraft.resources.Identifier SKIN = Jugcraft.id("textures/entity/juganism/large_wind_generator.png");
    private final Tower tower = new Tower();
    private final WeakHashMap<LargeGeneratorEntity, Motion> moving = new WeakHashMap<>();

    public static void register() {
        BlockEntityRenderers.register(Juganism.windTowerType, ignored -> new ClientWindTowerRenderer());
        SpecialModelRenderers.ID_MAPPER.put(Jugcraft.id("large_wind_generator"), Unbaked.CODEC);
    }

    static final class State extends BlockEntityRenderState {
        float facing, angle;
        int highLight;
    }

    private static final class Motion {
        double last;
        float angle, speed;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 192; }

    @Override public void extractRenderState(LargeGeneratorEntity block, State state, float delta, Vec3 camera,
                                              ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(block, state, crumbling);
        var level = block.getLevel();
        if (level == null) return;
        var pos = block.getBlockPos();
        var base = block.getBlockState();
        state.facing = 180 - base.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        state.highLight = LightCoordsUtil.getLightCoords(level, pos.above(36));
        var motion = moving.computeIfAbsent(block, ignored -> new Motion());
        double now = level.getGameTime() + (double)delta;
        float elapsed = (float)Math.clamp(now - motion.last, 0, 2);
        float target = base.getValue(BlockStateProperties.LIT)
                ? 32F * (pos.getY() + 36 - level.getMinY()) / level.getHeight() : 0;
        if (motion.last == 0) {
            motion.speed = target;
            motion.angle = Math.floorMod(pos.asLong(), 120);
        }
        motion.speed += (target - motion.speed) * elapsed * .08F;
        motion.angle = (motion.angle + motion.speed * elapsed) % 360;
        motion.last = now;
        state.angle = motion.angle;
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        tower.render(poses, out, state.facing, state.angle, state.lightCoords, state.highLight, OverlayTexture.NO_OVERLAY);
    }

    /** Draw the full model for the placement preview without baking the invisible mast blocks. */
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
        private static final ModelPart MODEL = ClientWindTowerModel.bake();
    }

    private static void orient(PoseStack poses, float facing) {
        poses.translate(.5, 1.5, .5);
        poses.rotateDegrees(Axis.YP, facing);
        poses.rotateDegrees(Axis.ZP, 180);
    }

    record Unbaked() implements SpecialModelRenderer.Unbaked<Boolean> {
        static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<Boolean> bake(SpecialModelRenderer.BakingContext context) { return new Tower(); }
    }

    private static final class Tower implements SpecialModelRenderer<Boolean> {
        final ModelPart root = ClientWindTowerModel.bake();
        final ModelPart base = root.getChild("base"), body = root.getChild("body");
        final ModelPart top = root.getChild("top"), fan = root.getChild("fan");

        @Override public Boolean extractArgument(ItemStack stack) { return true; }
        @Override public void getExtents(Consumer<Vector3fc> result) {
            result.accept(new Vector3f(-17, 0, -3));
            result.accept(new Vector3f(18, 51, 6));
        }

        @Override public void submit(Boolean arg, PoseStack poses, SubmitNodeCollector out, int light, int overlay,
                                     boolean foil, int outline) {
            render(poses, out, 180, 0, light, light, overlay);
        }

        void render(PoseStack poses, SubmitNodeCollector out, float facing, float angle, int light, int highLight, int overlay) {
            var surface = RenderTypes.entityCutout(SKIN);
            poses.pushPose();
            orient(poses, facing);
            var layer = out.order(0);
            layer.submitModelPart(base, poses, surface, light, overlay, null);
            layer.submitModelPart(body, poses, surface, light, overlay, null);
            layer.submitModelPart(top, poses, surface, highLight, overlay, null);
            poses.translate(0, -517F / 16, 0);
            poses.rotateDegrees(Axis.ZP, angle);
            poses.translate(0, 517F / 16, 0);
            layer.submitModelPart(fan, poses, surface, highLight, overlay, null);
            poses.popPose();
        }
    }
}
