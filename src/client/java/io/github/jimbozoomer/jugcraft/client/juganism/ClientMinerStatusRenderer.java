package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity;
import io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity.Status;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Amber fault display on the Quantum Miner's recessed 44 by 10 pixel monitor. */
public final class ClientMinerStatusRenderer implements BlockEntityRenderer<DigitalMinerEntity, ClientMinerStatusRenderer.State> {
    private static final int AMBER = 0xffffb238;
    private final Font font;
    public ClientMinerStatusRenderer(BlockEntityRendererProvider.Context context) { font = context.font(); }
    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return 24; }
    public static final class State extends BlockEntityRenderState {
        FormattedCharSequence title, reason;
        float turn;
    }

    @Override public void extractRenderState(DigitalMinerEntity miner, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(miner, state, crumbling);
        state.title = null;
        Status issue = miner.warning();
        if (issue == Status.IDLE) return;
        var facing = miner.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (camera.subtract(Vec3.atCenterOf(miner.getBlockPos())).dot(Vec3.atLowerCornerOf(facing.getUnitVec3i())) < 1.36) return;
        state.turn = -facing.toYRot();
        state.title = Component.translatable("jugcraft.miner.warning").getVisualOrderText();
        state.reason = Component.translatable("jugcraft.miner." + issue.name().toLowerCase(Locale.ROOT)).getVisualOrderText();
    }

    private static void rect(PoseStack.Pose pose, VertexConsumer out, float x, float y, float w, float h, int color) {
        out.addVertex(pose, x, y, 0).setColor(color);
        out.addVertex(pose, x+w, y, 0).setColor(color);
        out.addVertex(pose, x+w, y+h, 0).setColor(color);
        out.addVertex(pose, x, y+h, 0).setColor(color);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.title == null) return;
        pose.pushPose();
        pose.translate(.5, 21.88/16, .5);
        pose.rotateDegrees(Axis.YP, state.turn);
        pose.translate(0, 0, 1.372);
        pose.scale(1f/48, 1f/48, 1f/48);
        nodes.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, out) -> {
            rect(p, out, -57, -13, 114, 26, 0xff2d180c);
            rect(p, out, -65, -14, 130, 1, AMBER);
            rect(p, out, -65, 13, 130, 1, AMBER);
            for (int x = -65; x <= 57; x += 122) {
                rect(p, out, x, -13, 8, 2, 0xff2d180c);
                for (int y = -11; y < 11; y += 6) {
                    rect(p, out, x, y, 8, 4, AMBER);
                    rect(p, out, x, y + 4, 8, 2, 0xff2d180c);
                }
            }
        });
        pose.translate(0, 0, .22);
        pose.scale(1, -1, 1);
        line(nodes, pose, state.title, -9, AMBER);
        line(nodes, pose, state.reason, 2, 0xffffe6ac);
        pose.popPose();
    }

    private void line(SubmitNodeCollector nodes, PoseStack pose, FormattedCharSequence text, int y, int color) {
        int width = font.width(text);
        pose.pushPose();
        if (width > 110) pose.scale(110f/width, 1, 1);
        nodes.submitText(pose, -width / 2f, y, text, false, Font.DisplayMode.POLYGON_OFFSET,
                0xf000f0, color, 0, 0);
        pose.popPose();
    }
}
