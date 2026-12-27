package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.SeismicEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Only the piston moves. Keep the tall housing in the chunk mesh. */
public final class ClientSeismicRenderer implements BlockEntityRenderer<SeismicEntity, ClientSeismicRenderer.State> {
    private final ItemModelResolver models;
    private ItemStack piston;

    public ClientSeismicRenderer(BlockEntityRendererProvider.Context context) {
        models = context.itemModelResolver();
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState rod = new ItemStackRenderState();
        private float lift;
    }

    @Override public int getViewDistance() { return 40; }
    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(SeismicEntity rig, State state, float delta, Vec3 camera,
                                            ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(rig, state, crumbling);
        state.lift = -1;
        var level = rig.getLevel();
        if (level == null || !rig.getBlockState().getValue(BlockStateProperties.LIT)) return;
        if (piston == null) {
            piston = new ItemStack(Items.PAPER);
            piston.set(DataComponents.ITEM_MODEL, Jugcraft.id("seismic_piston"));
        }
        models.updateForTopItem(state.rod, piston, ItemDisplayContext.NONE, level, null, 0);
        // Lift, drop sharply and dwell at the foot of the frame.
        float t = (level.getGameTime() % 40 + delta) / 40f;
        float ratio = t < .65f ? t / .65f : Math.max(0, 1 - (t - .65f) / .18f);
        state.lift = .4f * ratio * ratio * (3 - 2 * ratio);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.lift < 0) return;
        pose.pushPose();
        pose.translate(.5, .5 + state.lift, .5);
        state.rod.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
