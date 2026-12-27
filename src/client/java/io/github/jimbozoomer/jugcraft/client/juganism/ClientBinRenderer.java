package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import io.github.jimbozoomer.jugcraft.juganism.BinEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The front label is only resolved near the viewer. The block model handles distant bins. */
public final class ClientBinRenderer implements BlockEntityRenderer<BinEntity, ClientBinRenderer.State> {
    private final ItemModelResolver models;
    private static final FormattedCharSequence LOCKED = Component.literal("Locked").getVisualOrderText();
    private final Font font;

    public ClientBinRenderer(BlockEntityRendererProvider.Context context) {
        models = context.itemModelResolver();
        font = context.font();
    }

    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState icon = new ItemStackRenderState();
        FormattedCharSequence text = FormattedCharSequence.EMPTY;
        float turn, size, x, y, minZ, width;
        boolean locked;
    }

    @Override public int getViewDistance() { return 24; }
    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(BinEntity bin, State state, float delta, Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(bin, state, crumbling);
        state.icon.clear();
        if ((bin.count() == 0 && !bin.locked()) || bin.getLevel() == null) return;
        var facing = bin.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (camera.subtract(Vec3.atCenterOf(bin.getBlockPos())).dot(Vec3.atLowerCornerOf(facing.getUnitVec3i())) < .48) return;
        state.turn = -facing.toYRot();
        models.updateForTopItem(state.icon, bin.label(), ItemDisplayContext.GUI, bin.getLevel(), null, 0);
        if (state.icon.isEmpty()) return;
        var box = state.icon.getModelBoundingBox();
        state.size = (float) (.365 / Math.max(.01, Math.max(box.getXsize(), box.getYsize())));
        state.x = (float) ((box.minX + box.maxX) / 2);
        state.y = (float) ((box.minY + box.maxY) / 2);
        state.minZ = (float) box.minZ;
        state.locked = bin.locked();
        state.text = Component.literal(Integer.toString(bin.count())).getVisualOrderText();
        state.width = font.width(state.text);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.icon.isEmpty()) return;
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.rotateDegrees(Axis.YP, state.turn);
        pose.translate(0, 0, .511);
        pose.pushPose();
        pose.translate(0, state.locked ? .117 : .079, 0);
        pose.scale(state.size, state.size, .025F);
        pose.translate(-state.x, -state.y, -state.minZ);
        state.icon.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        if (state.locked) {
            pose.pushPose();
            pose.translate(0, -.082, 0);
            pose.scale(.011F, -.011F, .011F);
            collector.submitText(pose, -font.width(LOCKED) / 2F, 0, LOCKED, false,
                    Font.DisplayMode.POLYGON_OFFSET, state.lightCoords, 0xffffce67, 0, 0);
            pose.popPose();
        }
        pose.translate(0, state.locked ? -.189 : -.154, 0);
        pose.scale(.014F, -.014F, .014F);
        collector.submitText(pose, -state.width / 2, 0, state.text, false,
                Font.DisplayMode.POLYGON_OFFSET, state.lightCoords, 0xffe4ffe7, 0, 0);
        pose.popPose();
    }
}
