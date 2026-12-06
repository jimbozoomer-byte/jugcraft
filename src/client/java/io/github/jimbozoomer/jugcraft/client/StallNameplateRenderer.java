package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.agriculture.ReindeerLivery;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class StallNameplateRenderer implements BlockEntityRenderer<ReindeerLivery.NameplateEntity, StallNameplateRenderer.State> {
    private final Font font;

    public static void register() {
        BlockEntityRenderers.register(ReindeerLivery.NAMEPLATE_ENTITY, StallNameplateRenderer::new);
    }

    public StallNameplateRenderer(BlockEntityRendererProvider.Context context) { font = context.font(); }
    public static final class State extends BlockEntityRenderState {
        Direction facing;
        FormattedCharSequence name;
        int width;
    }
    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ReindeerLivery.NameplateEntity plate, State state, float partialTick, Vec3 camera,
                                              ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(plate, state, crumbling);
        state.facing = plate.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        state.name = Component.literal(plate.text()).getVisualOrderText();
        state.width = font.width(state.name);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.width == 0) return;
        pose.pushPose();
        pose.translate(.5F, .5F, .5F);
        pose.rotateDegrees(Axis.YP, 180F - RockingChairRenderer.yRotation(state.facing));
        // The inset brass writing face is at z=13.55/16 on the north-facing model.
        pose.translate(0, 0, (8F - 13.55F) / 16F + .002F);
        float scale = Math.min(.015F, .63F / state.width);
        pose.scale(scale, -scale, scale);
        collector.submitText(pose, -state.width / 2F, -4F, state.name, false, Font.DisplayMode.POLYGON_OFFSET,
                state.lightCoords, 0xFF3B291E, 0, 0);
        pose.popPose();
    }
}
