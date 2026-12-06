package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.github.jimbozoomer.jugcraft.client.SnowRiderPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Exercises the same state extraction, setupAnim, cube draw and first-person reset as the live player. */
final class WinterVehicleRiderChecks {
    static void check(Minecraft client) {
        var rider = client.player;
        if (!SnowRiderPose.cockpitVisible(client, rider)) throw new AssertionError("Driver hands should be visible");
        client.gui.hud.toggle();
        try {
            if (SnowRiderPose.cockpitVisible(client, rider)) throw new AssertionError("F1 should hide cockpit hands");
        } finally {
            client.gui.hud.toggle();
        }
        var state = (AvatarRenderState) client.getEntityRenderDispatcher().getRenderer(rider).createRenderState(rider, 1);
        var layers = client.getEntityModels();
        for (boolean slim : new boolean[]{false, true}) {
            var skin = new PlayerModel(layers.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
            skin.setupAnim(state);
            skin.leftSleeve.visible = false;
            skin.rightPants.visible = false;
            assertJoint(skin.leftArm, "elbow");
            assertJoint(skin.rightLeg, "knee");
        }
        var armor = new HumanoidModel<AvatarRenderState>(layers.bakeLayer(ModelLayers.PLAYER_ARMOR.chest()));
        armor.setupAnim(state);
        assertJoint(armor.rightArm, "armor elbow");

        ItemStack previous = rider.getMainHandItem();
        try {
            rider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
            if (SnowRiderPose.canGrip(rider, InteractionHand.MAIN_HAND) || !SnowRiderPose.canGrip(rider, InteractionHand.OFF_HAND)) {
                throw new AssertionError("A held torch must leave the opposite hand on its bar");
            }
            var torchState = (AvatarRenderState) client.getEntityRenderDispatcher().getRenderer(rider).createRenderState(rider, 1);
            var torchSkin = new PlayerModel(layers.bakeLayer(ModelLayers.PLAYER), false);
            torchSkin.setupAnim(torchState);
            var freeArm = rider.getMainArm() == HumanoidArm.RIGHT ? torchSkin.leftArm : torchSkin.rightArm;
            torchSkin.leftSleeve.visible = torchSkin.rightSleeve.visible = false;
            assertJoint(freeArm, "free hand beside held torch");
            rider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            if (SnowRiderPose.canGrip(rider, InteractionHand.OFF_HAND)) throw new AssertionError("Bow needs the other hand");
        } finally {
            rider.setItemInHand(InteractionHand.MAIN_HAND, previous);
        }
    }

    private static void assertJoint(ModelPart part, String label) {
        int bent = vertexCount(part);
        part.resetPose();
        int straight = vertexCount(part);
        // Four longitudinal cube faces gain one quad each. A reset must restore the original skin mesh.
        if (straight == 0 || bent <= straight || (bent - straight) % 16 != 0) {
            throw new AssertionError(label + " emitted " + bent + " posed and " + straight + " straight vertices");
        }
    }

    private static int vertexCount(ModelPart part) {
        try (var memory = new ByteBufferBuilder(8192)) {
            var buffer = new BufferBuilder(memory, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
            part.render(new PoseStack(), buffer, 0xf000f0, 0);
            try (var mesh = buffer.buildOrThrow()) {
                return mesh.drawState().vertexCount();
            }
        }
    }
}
