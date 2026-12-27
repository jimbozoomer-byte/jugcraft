package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.TeleporterEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Draw CORE's 32-frame portal strip on two squares in the opening. Never replace the air blocks. */
public final class ClientTeleporterRenderer implements BlockEntityRenderer<TeleporterEntity, ClientTeleporterRenderer.State> {
    public ClientTeleporterRenderer(BlockEntityRendererProvider.Context context) {}

    public static final class State extends BlockEntityRenderState {
        int frame;
        boolean turned;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 48; }
    @Override public void extractRenderState(TeleporterEntity gate, State state, float partial, Vec3 camera,
                                              ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(gate, state, crumbling);
        state.frame = gate.getBlockState().getValue(LIT) && gate.getLevel() != null
                ? (int)(gate.getLevel().getGameTime() / 2 & 31) : -1;
        state.turned = gate.getBlockState().getValue(HORIZONTAL_AXIS) == Direction.Axis.Z;
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.frame < 0) return;
        var surface = RenderTypes.entityTranslucent(Jugcraft.id("textures/entity/juganism/teleporter_portal.png"));
        pose.pushPose();
        pose.translate(.5, 1, .5);
        if (state.turned) pose.rotateDegrees(Axis.YP, 90);
        float v0 = (state.frame * 16 + .5f) / 512, v1 = (state.frame * 16 + 15.5f) / 512;
        out.submitCustomGeometry(pose, surface, (matrix, vertices) -> {
            for (int y = 0; y < 2; y++) {
                vertex(vertices, matrix, -.5F, y, 0, v1);
                vertex(vertices, matrix, .5F, y, 1, v1);
                vertex(vertices, matrix, .5F, y + 1, 1, v0);
                vertex(vertices, matrix, -.5F, y + 1, 0, v0);
            }
        });
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose matrix, float x, float y, float u, float v) {
        out.addVertex(matrix, x, y, 0).setColor(0xa044ffcc).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xf000f0).setNormal(matrix, 0, 0, 1);
    }
}
