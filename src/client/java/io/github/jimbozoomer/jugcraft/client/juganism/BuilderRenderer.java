package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.WeakHashMap;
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
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The case stays in the chunk mesh. Only the turntable, cradle and two sliding tubes move. */
public final class BuilderRenderer implements BlockEntityRenderer<BlueprintBuilderEntity, BuilderRenderer.State> {
    private static final int[] NO_TINTS = {};
    private static final double DECK = 14 / 16d, AXLE = 6 / 16d;
    private final WeakHashMap<BlueprintBuilderEntity, Motion> moving = new WeakHashMap<>();
    private @Nullable Turret turret;

    public BuilderRenderer(BlockEntityRendererProvider.Context context) {}

    private enum Part {
        TURNTABLE, CANNON_BODY, BARREL, BARREL_INNER;
        final String path = name().toLowerCase(Locale.ROOT);
        final ExtraModelKey<BlockStateModel> key = ExtraModelKey.create(() -> "Blueprint Builder " + path);
    }

    public static void register() {
        ModelLoadingPlugin.register(ctx -> {
            for (var part : Part.values()) {
                var id = Jugcraft.id("block/juganism/builder/" + part.path);
                ctx.addModel(part.key, SimpleUnbakedExtraModel.blockStateModel(id));
            }
        });
    }

    // Keep a single immutable set of baked parts per resource reload for all visible builders.
    private record Turret(BlockStateModel model, List<BlockStateModelPart> base, List<BlockStateModelPart> body,
                          List<BlockStateModelPart> barrel, List<BlockStateModelPart> inner) {
        Turret(FabricModelManager manager, BlockStateModel model) {
            this(model, parts(model), parts(manager.getModel(Part.CANNON_BODY.key)),
                    parts(manager.getModel(Part.BARREL.key)), parts(manager.getModel(Part.BARREL_INNER.key)));
        }

        private static List<BlockStateModelPart> parts(BlockStateModel model) {
            var parts = new ArrayList<BlockStateModelPart>();
            model.collectParts(RandomSource.create(0), parts);
            return List.copyOf(parts);
        }
    }

    public static final class State extends BlockEntityRenderState {
        @Nullable Turret turret;
        float yaw, pitch, recoil;
    }

    private static float ease(double value) {
        float t = (float)Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static final class Motion {
        @Nullable Direction facing;
        @Nullable BlockPos target;
        float startYaw, startPitch, yaw, pitch;
        double started;
        static final double TURN_TICKS = 2;

        void sample(BlueprintBuilderEntity unit, double now, State state) {
            var front = unit.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            var aim = unit.aim();
            float t = ease((now - started) / TURN_TICKS);
            if (front != facing || !Objects.equals(aim, target)) {
                // A new target can arrive mid-turn, including across the -180 / 180 seam.
                startYaw = Mth.wrapDegrees(Mth.lerp(t, startYaw, yaw));
                startPitch = Mth.lerp(t, startPitch, pitch);
                float heading = -front.toYRot();
                pitch = 6;
                if (aim != null) {
                    var pos = unit.getBlockPos();
                    double dx = aim.getX() - pos.getX(), dz = aim.getZ() - pos.getZ();
                    double dy = aim.getY() - pos.getY() + .5 - (DECK + AXLE);
                    double distance = Math.hypot(dx, dz);
                    if (distance != 0) heading = (float)Math.toDegrees(Math.atan2(dx, dz));
                    else if (facing != null) heading = startYaw;
                    // Leave clearance between the deck, rear counterweight and lower recoil buffer.
                    pitch = (float)Math.clamp(Math.toDegrees(Math.atan2(dy, distance)), -13, 25);
                }
                yaw = startYaw + Mth.wrapDegrees(heading - startYaw);
                started = facing == null ? now - TURN_TICKS : now;
                t = facing == null ? 1 : 0;
                facing = front;
                target = aim;
            }
            state.yaw = Mth.lerp(t, startYaw, yaw);
            state.pitch = Mth.lerp(t, startPitch, pitch);
            long shot = unit.lastShot();
            // Compress the impulse at the three-tick setting so successive batches remain distinct.
            double age = (now - shot) * Math.max(1, 7.0 / unit.launchInterval()) - TURN_TICKS;
            if (shot < 0 || age < 0 || age >= 5) state.recoil = 0;
            else state.recoil = age < 1 ? ease(age) : 1 - ease((age - 1) / 4);
        }
    }

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 64; }

    @Override public void extractRenderState(BlueprintBuilderEntity unit, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(unit, state, crumbling);
        var manager = (FabricModelManager)Minecraft.getInstance().getModelManager();
        var model = manager.getModel(Part.TURNTABLE.key);
        if (turret == null || turret.model != model) turret = new Turret(manager, model);
        state.turret = turret;
        var level = unit.getLevel();
        double now = level == null ? 0 : level.getGameTime() + (double)delta;
        moving.computeIfAbsent(unit, ignored -> new Motion()).sample(unit, now, state);
    }

    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        var parts = state.turret;
        if (parts == null) return;
        var type = RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);
        poses.pushPose();
        poses.translate(.5, DECK, .5);
        poses.rotateDegrees(Axis.YP, state.yaw);
        poses.translate(-.5, 0, -.5);
        out.submitBlockModel(poses, type, parts.base, NO_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poses.translate(.5, AXLE, .5);
        poses.rotateDegrees(Axis.XN, state.pitch);
        poses.translate(-.5, -AXLE, -.5);
        out.submitBlockModel(poses, type, parts.body, NO_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        // Both slides have one pixel of travel before the collars meet. The nose points along local +Z.
        poses.translate(0, 0, -.75 * state.recoil / 16);
        out.submitBlockModel(poses, type, parts.barrel, NO_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poses.translate(0, 0, -.875 * state.recoil / 16);
        out.submitBlockModel(poses, type, parts.inner, NO_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poses.popPose();
    }
}
