package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.WanderingTraderRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Leave each person's animated face and held items on their own rig. Fit the coat to the same moving joints. */
final class TownParadeLayer extends RenderLayer<TownsfolkRenderer.State, TownsfolkModel> {
    private final Suit suit = Suit.read("parade_resident");

    TownParadeLayer(TownsfolkRenderer parent) {
        super(parent);
    }

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof VillagerRenderer villager) helper.register(new Folded(villager));
            if (renderer instanceof WanderingTraderRenderer trader) helper.register(new Folded(trader));
        });
    }

    private record Suit(ModelPart root, RenderType cloth) {
        static Suit read(String id) {
            return new Suit(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(id)),
                    RenderTypes.entityCutout(Jugcraft.id("textures/entity/" + id + ".png")));
        }

        void wear(String piece, ModelPart joint, PoseStack pose, SubmitNodeCollector out, int light,
                  LivingEntityRenderState state) {
            pose.pushPose();
            joint.translateAndRotate(pose);
            out.order(1).submitModelPart(root.getChild(piece), pose, cloth, light,
                    LivingEntityRenderer.getOverlayCoords(state, 0), null, -1, state.outlineColor);
            pose.popPose();
        }
    }

    @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, TownsfolkRenderer.State state,
                                 float yaw, float pitch) {
        if (!state.parade || state.isInvisible) return;
        TownsfolkModel model = getParentModel();
        pose.pushPose();
        if (state.portrait != null) {
            // Portrait heads sit lower and are narrower than a block skin.
            model.head.translateAndRotate(pose);
            pose.translate(0, -.029F, 0);
            pose.scale(.78F, .78F, .78F);
            out.order(1).submitModelPart(suit.root().getChild("hat"), pose, suit.cloth(), light,
                    LivingEntityRenderer.getOverlayCoords(state, 0), null, -1, state.outlineColor);
        } else {
            suit.wear("hat", model.head, pose, out, light, state);
        }
        pose.popPose();
        suit.wear("coat", model.body, pose, out, light, state);
        suit.wear("left_arm", model.leftArm, pose, out, light, state);
        suit.wear("right_arm", model.rightArm, pose, out, light, state);
        suit.wear("left_leg", model.leftLeg, pose, out, light, state);
        suit.wear("right_leg", model.rightLeg, pose, out, light, state);
    }

    private static final class Folded extends RenderLayer<VillagerRenderState, VillagerModel> {
        private final Suit suit = Suit.read("parade_villager");

        Folded(RenderLayerParent<VillagerRenderState, VillagerModel> parent) {
            super(parent);
        }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, VillagerRenderState state,
                                     float yaw, float pitch) {
            if (state.isInvisible || !Boolean.TRUE.equals(state.getData(NutcrackerLayer.DRESSED))) return;
            VillagerModel model = getParentModel();
            suit.wear("hat", model.getHead(), pose, out, light, state);
            suit.wear("coat", model.root().getChild("body"), pose, out, light, state);
        }
    }
}
