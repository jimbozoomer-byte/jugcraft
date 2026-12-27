package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.QioEntity;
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

/** Display the drive bodies and their indicator pixels inside the two recessed shelves. */
public final class ClientQioRenderer implements BlockEntityRenderer<QioEntity, ClientQioRenderer.State> {
    private final ItemModelResolver models;
    private final ItemStack[] icons = new ItemStack[4];
    private static final String[] STATUS = {"offline", "empty", "partial", "full"};

    public ClientQioRenderer(BlockEntityRendererProvider.Context context) {
        models = context.itemModelResolver();
    }

    private static ItemStack model(String status) {
        var stack = new ItemStack(Items.PAPER);
        stack.set(DataComponents.ITEM_MODEL, Jugcraft.id("qio_bay_" + status));
        return stack;
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState[] bodies = new ItemStackRenderState[4];
        private long lights;
        private float turn;
    }

    @Override public int getViewDistance() { return 24; }
    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(QioEntity array, State state, float delta, Vec3 camera,
                                            ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(array, state, crumbling);
        state.lights = 0;
        if (array.bayLights() == 0 || array.getLevel() == null) return;
        var facing = array.getBlockState().getValue(BlockStateProperties.FACING);
        if (camera.subtract(Vec3.atCenterOf(array.getBlockPos())).dot(Vec3.atLowerCornerOf(facing.getUnitVec3i())) > 0) return;
        state.turn = -facing.toYRot();
        state.lights = array.bayLights();
        int seen = 0;
        for (long bits = state.lights; bits != 0; bits >>>= 3) {
            int visual = (int)(bits & 7) - 1;
            if (visual < 0 || visual >= icons.length || (seen & (1 << visual)) != 0) continue;
            seen |= 1 << visual;
            if (state.bodies[visual] == null) state.bodies[visual] = new ItemStackRenderState();
            // Registry components are bound only after joining a world.
            if (icons[visual] == null) icons[visual] = model(STATUS[visual]);
            models.updateForTopItem(state.bodies[visual], icons[visual], ItemDisplayContext.NONE, array.getLevel(), null, 0);
        }
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.lights == 0) return;
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.rotateDegrees(Axis.YP, state.turn);
        for (int i = 0; i < QioEntity.BAYS; i++) {
            int visual = (int)((state.lights >>> (3 * i)) & 7) - 1;
            if (visual < 0 || visual >= state.bodies.length) continue;
            pose.pushPose();
            pose.translate(-(i % 6) / 8.0, (i / 6) * .375, 0);
            state.bodies[visual].submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
