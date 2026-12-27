package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SpsPlant;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopLaser;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Beams, phase shifters and fusion cores animate on the client without a stream of particles. */
public final class ClientPhaseEffects<T extends BlockEntity> implements BlockEntityRenderer<T, ClientPhaseEffects.State> {
    private static final int[] FRAMES = {0,0,0,1,2,3,4,5,0,0,2,1,0,0,3,0,0,5,4,0,1,0,0,5,4,0,0,1};
    public static void register() {
        BlockEntityRenderers.register(Juganism.fusionType, ignored -> new ClientPhaseEffects<>());
        BlockEntityRenderers.register(Juganism.spsType, ignored -> new ClientPhaseEffects<>());
        BlockEntityRenderers.register(Juganism.laserType, ignored -> new ClientPhaseEffects<>());
    }

    static final class State extends BlockEntityRenderState {
        int length, frame;
        float angle;
        boolean fusion;
        Direction axis;
        @Nullable BlockPos core;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 48; }
    @Override public void extractRenderState(T cell, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(cell, state, crumbling);
        state.length = 0;
        state.core = null;
        state.fusion = cell.getBlockState().is(Juganism.fusionController) && cell.getBlockState().getValue(LIT);
        if (state.fusion && cell.getLevel() != null) {
            state.angle = (cell.getLevel().getGameTime() % 360 + delta);
        } else if (cell instanceof WorkshopLaser.Cell link) {
            state.length = link.length();
            state.axis = cell.getBlockState().getValue(FACING);
        } else if (cell instanceof SpsPlant plant && cell.getLevel() != null) {
            state.core = plant.effectOffset();
            long tick = cell.getLevel().getGameTime();
            state.angle = (tick % 120 + delta) * 3;
            state.frame = FRAMES[(int)((tick / 7) % FRAMES.length)];
        }
    }
    @Override public void submit(State state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.length > 0) {
            poses.pushPose();
            poses.translate(.5, .5, .5);
            switch (state.axis) {
                case DOWN -> poses.rotateDegrees(Axis.XP, 180);
                case NORTH -> poses.rotateDegrees(Axis.XP, -90);
                case SOUTH -> poses.rotateDegrees(Axis.XP, 90);
                case EAST -> poses.rotateDegrees(Axis.ZP, -90);
                case WEST -> poses.rotateDegrees(Axis.ZP, 90);
                default -> {}
            }
            var surface = RenderTypes.entityTranslucent(Jugcraft.id("textures/entity/juganism/laser.png"));
            float end = state.length - .497F;
            for (int i = 0; i < 3; i++) {
                poses.rotateDegrees(Axis.YP, 60);
                out.submitCustomGeometry(poses, surface, (matrix, vertices) -> {
                    quad(vertices, matrix, .064F, .29F, end, 0, 1, 0x78ffffff);
                    quad(vertices, matrix, .022F, .29F, end, 0, 1, 0xffffffff);
                });
            }
            poses.popPose();
        } else if (state.fusion) {
            fusion(poses, out, state.angle);
        } else if (state.core != null) {
            poses.pushPose();
            poses.translate(.5 + state.core.getX(), .5 + state.core.getY(), .5 + state.core.getZ());
            poses.rotateDegrees(Axis.YP, state.angle);
            var surface = RenderTypes.entityTranslucent(Jugcraft.id("textures/entity/juganism/pellet_antimatter.png"));
            float v0 = (state.frame * 16 + .5f) / 96, v1 = (state.frame * 16 + 15.5f) / 96;
            for (int i = 0; i < 3; i++) {
                poses.rotateDegrees(Axis.YP, 120);
                poses.pushPose();
                poses.rotateDegrees(Axis.ZP, 22);
                out.submitCustomGeometry(poses, surface, (matrix, vertices) ->
                        quad(vertices, matrix, .82f, -.82f, .82f, v0, v1, 0xffffffff));
                poses.rotateDegrees(Axis.XP, state.angle * 2);
                poses.translate(0, 1.34, 0);
                out.submitCustomGeometry(poses, surface, (matrix, vertices) ->
                        quad(vertices, matrix, .24f, -.24f, .24f, v0, v1, 0xffb7faff));
                poses.popPose();
            }
            poses.popPose();
        }
    }
    private static final int[] COLORS = {0xfaff9c75, 0x93ff6994, 0x9bffb954};

    private static void fusion(PoseStack poses, SubmitNodeCollector out, float angle) {
        var surface = RenderTypes.entityTranslucent(Jugcraft.id("textures/entity/juganism/energy_core.png"));
        // The supplied EnergyCore has a 16-pixel cube net on a repeating 32-pixel sheet.
        float beat = .035f * (float)Math.sin(Math.toRadians(angle * 6));
        poses.pushPose();
        poses.translate(.5, -1.5, .5);
        for (int layer = 0; layer < 3; layer++) {
            poses.pushPose();
            poses.rotateDegrees(Axis.YP, angle * (layer + 2) + 30 * layer);
            poses.rotateDegrees(Axis.XP, layer == 1 ? -angle * 3 : angle + layer * 45);
            poses.rotateDegrees(Axis.ZP, layer * 57 + angle);
            float half = .35f + layer * .10f + beat;
            int color = COLORS[layer];
            for (int face = 0; face < 6; face++) {
                poses.pushPose();
                if (face < 4) poses.rotateDegrees(Axis.YP, 90 * face);
                else poses.rotateDegrees(Axis.XP, face == 4 ? 90 : -90);
                poses.translate(0, 0, half);
                float u = (face % 2) * .5f, v = face < 4 ? .5f : 0;
                out.submitCustomGeometry(poses, surface, (matrix, vertices) -> {
                    vertex(vertices, matrix, -half, -half, u, v + .5f, color);
                    vertex(vertices, matrix, half, -half, u + .5f, v + .5f, color);
                    vertex(vertices, matrix, half, half, u + .5f, v, color);
                    vertex(vertices, matrix, -half, half, u, v, color);
                });
                poses.popPose();
            }
            poses.popPose();
        }
        poses.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose matrix, float w, float a, float b,
                             float v0, float v1, int color) {
        vertex(out, matrix, -w, a, 0, v1, color);
        vertex(out, matrix,  w, a, 1, v1, color);
        vertex(out, matrix,  w, b, 1, v0, color);
        vertex(out, matrix, -w, b, 0, v0, color);
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose matrix, float x, float y, float u, float v, int color) {
        out.addVertex(matrix, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xf000f0).setNormal(matrix, 0, 0, 1);
    }
}
