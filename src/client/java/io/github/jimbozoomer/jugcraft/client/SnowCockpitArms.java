package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.snowmobile.SnowVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;

/** Draw the driver's gripping hands in the same world/FOV/depth pass as the handlebars. */
final class SnowCockpitArms {
    record Frame(AvatarRenderState skin, float yaw, float feetHeight, float seatRear) {}
    private final SkinArms wide, slim;

    SnowCockpitArms(EntityRendererProvider.Context context) {
        wide = new SkinArms(context, ModelLayers.PLAYER, false);
        slim = new SkinArms(context, ModelLayers.PLAYER_SLIM, true);
    }

    static Frame capture(SnowVehicle machine, float partial) {
        Minecraft client = Minecraft.getInstance();
        var rider = client.player;
        if (rider == null || machine.getFirstPassenger() != rider || !SnowRiderPose.cockpitVisible(client, rider)) return null;
        var skin = (AvatarRenderState) client.getEntityRenderDispatcher().getRenderer(rider).createRenderState(rider, partial);
        if (!SnowRiderPose.grips(skin, HumanoidArm.LEFT) && !SnowRiderPose.grips(skin, HumanoidArm.RIGHT)) return null;
        return new Frame(skin, machine.getYRot(partial),
                machine.seatHeightPixels() / 16 - (float) rider.getVehicleAttachmentPoint(machine).y,
                machine.seatRearPixels() / 16);
    }

    void submit(Frame frame, PoseStack pose, SubmitNodeCollector out) {
        if (frame == null) return;
        AvatarRenderState skin = frame.skin();
        pose.pushPose();
        try {
            pose.rotateDegrees(Axis.YP, 180 - frame.yaw());
            pose.translate(0, frame.feetHeight(), frame.seatRear());
            float scale = .9375F * skin.scale;
            pose.scale(-scale, -scale, scale);
            pose.translate(0, -1.501F, 0);
            out.order(0).submitModel(skin.skin.model() == PlayerModelType.SLIM ? slim : wide, skin, pose,
                    RenderTypes.entityTranslucent(skin.skin.body().texturePath()), skin.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0);
        } finally {
            pose.popPose();
        }
    }

    private static final class SkinArms extends PlayerModel {
        SkinArms(EntityRendererProvider.Context context, ModelLayerLocation layer, boolean slim) {
            super(context.bakeLayer(layer), slim);
        }

        @Override
        public void setupAnim(AvatarRenderState skin) {
            super.setupAnim(skin);
            head.visible = body.visible = leftLeg.visible = rightLeg.visible = false;
            leftArm.visible = SnowRiderPose.grips(skin, HumanoidArm.LEFT);
            rightArm.visible = SnowRiderPose.grips(skin, HumanoidArm.RIGHT);
        }
    }
}
