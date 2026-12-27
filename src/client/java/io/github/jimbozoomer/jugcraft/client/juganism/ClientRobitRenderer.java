package io.github.jimbozoomer.jugcraft.client.juganism;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.juganism.RobitSkin;
import io.github.jimbozoomer.jugcraft.juganism.RobitEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Only moving robots advance the supplied track frames. Reuse each preview across visible robots. */
public final class ClientRobitRenderer extends EntityRenderer<RobitEntity, ClientRobitRenderer.State> {
    private final ItemModelResolver models;
    private final ItemStack[][] frames = new ItemStack[RobitSkin.STYLES.size()][];

    public ClientRobitRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .33f;
        models = context.getItemModelResolver();
    }

    public static final class State extends EntityRenderState {
        private final ItemStackRenderState body = new ItemStackRenderState();
        private float heading;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(RobitEntity bot, State state, float partial) {
        super.extractRenderState(bot, state, partial);
        var skin = bot.skin();
        int index = bot.walkAnimation.isMoving() ? Math.floorMod(bot.tickCount / 3, skin.frames()) : 0;
        var set = frames[skin.ordinal()];
        if (set == null) frames[skin.ordinal()] = set = new ItemStack[skin.frames()];
        if (set[index] == null) set[index] = skin.preview(index);
        models.updateForTopItem(state.body, set[index], ItemDisplayContext.NONE, bot.level(), bot, bot.getId());
        state.heading = -bot.getViewYRot(partial);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, .5, 0);
        pose.rotateDegrees(Axis.YP, state.heading);
        state.body.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        super.submit(state, pose, out, camera);
    }
}
