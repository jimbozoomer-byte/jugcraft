package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopBalloon;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** The owner's four views share a dye. Turn the string toward the camera so its thin edge never disappears. */
public final class ClientBalloonRenderer extends EntityRenderer<WorkshopBalloon, ClientBalloonRenderer.State> {
    private final ItemModelResolver models;
    private final ItemStack[] frames = new ItemStack[36];

    public ClientBalloonRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
    }

    public static final class State extends EntityRenderState {
        private final ItemStackRenderState body = new ItemStackRenderState();
        private float sway;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(WorkshopBalloon balloon, State state, float partial) {
        super.extractRenderState(balloon, state, partial);
        int index = 2 * balloon.color() + (balloon.loose() ? 1 : 0);
        if (frames[index] == null) {
            frames[index] = balloon.getPickResult();
            if (balloon.loose()) frames[index].set(DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(), List.of(true), List.of(), List.of()));
        }
        models.updateForTopItem(state.body, frames[index], ItemDisplayContext.NONE,
                balloon.level(), balloon, balloon.getId());
        state.sway = (float)Math.sin((balloon.tickCount + partial) * .084 + balloon.getId()) * 4;
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        double dx = camera.pos.x - state.x, dz = camera.pos.z - state.z;
        pose.rotateDegrees(Axis.YP, (float)Math.toDegrees(Math.atan2(dx, dz)));
        pose.translate(0, -1.09375, 0);
        pose.rotateDegrees(Axis.ZP, state.sway);
        pose.translate(0, .3125, 0);
        state.body.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        super.submit(state, pose, out, camera);
    }
}
