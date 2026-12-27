package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SolarGeneratorEntity;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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

/** Local blade motion. The server sends no animation packets and never rewrites mast blocks. */
public final class ClientWindRenderer implements BlockEntityRenderer<SolarGeneratorEntity, ClientWindRenderer.State> {
    private final Tower tower = new Tower();
    private final WeakHashMap<SolarGeneratorEntity, Motion> moving = new WeakHashMap<>();

    public static void register() {
        BlockEntityRenderers.register(Juganism.windType, ignored -> new ClientWindRenderer());
        SpecialModelRenderers.ID_MAPPER.put(Jugcraft.id("wind_generator"), Unbaked.CODEC);
    }

    static final class State extends BlockEntityRenderState { float facing, angle; }

    private static final class Motion {
        long sampled = Long.MIN_VALUE;
        double last;
        float angle, speed;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 96; }

    @Override public void extractRenderState(SolarGeneratorEntity block, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(block, state, crumbling);
        state.facing = -block.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        var level = block.getLevel();
        if (level == null) return;
        var motion = moving.computeIfAbsent(block, ignored -> new Motion());
        long time = level.getGameTime();
        if (motion.sampled != time) {
            var pos = block.getBlockPos();
            if (motion.sampled == Long.MIN_VALUE) motion.angle = Math.floorMod(pos.asLong(), 120);
            if (motion.sampled == Long.MIN_VALUE || (time + pos.asLong()) % 20 == 0) {
                motion.speed = SolarGeneratorEntity.hasWind(level, pos)
                        ? 32F * (pos.getY() + 4 - level.getMinY()) / level.getHeight() : 0;
            }
            motion.sampled = time;
        }
        double now = time + (double)delta;
        motion.angle = (float)((motion.angle + motion.speed * Math.clamp(now - motion.last, 0, 2)) % 360);
        motion.last = now;
        state.angle = motion.angle;
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        tower.render(poses, out, state.facing, state.angle, state.lightCoords, OverlayTexture.NO_OVERLAY);
    }

    record Unbaked() implements SpecialModelRenderer.Unbaked<Boolean> {
        static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<Boolean> bake(SpecialModelRenderer.BakingContext context) { return new Tower(); }
    }

    private static final class Tower implements SpecialModelRenderer<Boolean> {
        private final ModelPart frame, rotor;

        // GENERATORS ModelWindGenerator, 128-square atlas. Rebase the eight
        // rotating parts on the hub so their original pitch stays fixed.
        Tower() {
            var fixed = new MeshDefinition();
            var spinning = new MeshDefinition();
            var mast = fixed.getRoot();
            var wheel = spinning.getRoot();
            box(mast, "head", 20, 0, -3.5F, -3.5F, 0, 7, 7, 9, 0, -48, -4, 0, 0, 0);
            box(mast, "plateConnector2", 42, 34, 0, 0, 0, 6, 6, 10, -3, 13, -7, 0, 0, 0);
            box(mast, "plateConnector", 0, 75, 0, 0, 0, 4, 2, 2, -2, 19, -5.5F, 0, 0, 0);
            box(mast, "plate", 42, 25, 0, 0, 0, 8, 8, 1, -4, 12, -8, 0, 0, 0);
            box(wheel, "bladeCap", 22, 0, -1, -1, -8, 2, 2, 1, 0, 0, 0, 0, 0, 0);
            box(wheel, "bladeCenter", 20, 25, -2, -2, -7, 4, 4, 3, 0, 0, 0, 0, 0, 0);
            box(mast, "baseRim", 26, 50, 0, 0, 0, 12, 2, 12, -6, 21, -6, 0, 0, 0);
            box(mast, "base", 10, 64, 0, 0, 0, 16, 2, 16, -8, 22, -8, 0, 0, 0);
            box(mast, "wire", 74, 0, -1, 0, -1.1F, 2, 65, 2, 0, -46, -1.5F, -0.034907F, 0, 0);
            box(mast, "rearPlate1", 20, 16, -2.5F, -6, 0, 5, 6, 3, 0, -44.5F, 4, 0.122173F, 0, 0);
            box(mast, "rearPlate2", 36, 16, -1.5F, -5, -1, 3, 5, 2, 0, -45, 7, 0.20944F, 0, 0);
            box(wheel, "blade1a", 20, 32, -1, -32, 0, 2, 32, 1, 0, 0, -5.99F, 0, 0, 0);
            box(wheel, "blade2a", 20, 32, -1, 0, 0, 2, 32, 1, 0, 0, -6, 0, 0, 1.047198F);
            box(wheel, "blade3a", 20, 32, -1, 0, 0, 2, 32, 1, 0, 0, -6, 0, 0, -1.047198F);
            box(wheel, "blade1b", 26, 32, -2, -28, 0, 2, 28, 1, 0, 0, -6, 0, 0, 0.034907F);
            box(wheel, "blade2b", 26, 32, 0, 0, 0, 2, 28, 1, 0, 0, -6.01F, 0, 0, 1.082104F);
            box(wheel, "blade3b", 26, 32, 0, 0, 0, 2, 28, 1, 0, 0, -6.01F, 0, 0, -1.012291F);
            box(mast, "post1a", 0, 0, -2.5F, 0, -2.5F, 5, 68, 5, 0, -46, 0, -0.034907F, 0, 0.034907F);
            box(mast, "post1b", 0, 0, -2.5F, 0, -2.5F, 5, 68, 5, 0, -46, 0, 0.034907F, 0, -0.034907F);
            box(mast, "post1c", 0, 0, -2.5F, 0, -2.5F, 5, 68, 5, 0, -46, 0, 0.034732F, 0, 0.034732F);
            box(mast, "post1d", 0, 0, -2.5F, 0, -2.5F, 5, 68, 5, 0, -46, 0, -0.034732F, 0, -0.034732F);
            frame = LayerDefinition.create(fixed, 128, 128).bakeRoot();
            rotor = LayerDefinition.create(spinning, 128, 128).bakeRoot();
        }

        private static void box(PartDefinition root, String part, int u, int v,
                                float x, float y, float z, float w, float h, float d,
                                float px, float py, float pz, float rx, float ry, float rz) {
            root.addOrReplaceChild(part, CubeListBuilder.create().texOffs(u, v).addBox(x,y,z,w,h,d),
                    PartPose.offsetAndRotation(px,py,pz,rx,ry,rz));
        }

        @Override public Boolean extractArgument(ItemStack stack) { return true; }
        @Override public void getExtents(Consumer<Vector3fc> result) {
            result.accept(new Vector3f(-1.5F, 0, 0));
            result.accept(new Vector3f(2.5F, 6.5F, 1));
        }

        @Override public void submit(Boolean arg, PoseStack poses, SubmitNodeCollector out, int light, int overlay,
                                     boolean foil, int outline) {
            render(poses, out, 0, 0, light, overlay);
        }

        void render(PoseStack poses, SubmitNodeCollector out, float facing, float angle, int light, int overlay) {
            var surface = RenderTypes.entityCutout(Jugcraft.id("textures/entity/juganism/wind_generator.png"));
            poses.pushPose();
            poses.translate(.5, 1.5, .5);
            poses.rotateDegrees(Axis.YP, facing);
            poses.rotateDegrees(Axis.XP, 180);
            out.order(0).submitModelPart(frame, poses, surface, light, overlay, null);
            poses.translate(0, -3, 0);
            poses.rotateDegrees(Axis.ZP, angle);
            out.order(0).submitModelPart(rotor, poses, surface, light, overlay, null);
            poses.popPose();
        }
    }
}
