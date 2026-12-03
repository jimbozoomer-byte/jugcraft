package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.NutcrackerGolems;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;

/** An outer wooden shell on the vanilla joints, including the flower-holding arm. */
public final class NutcrackerLayer extends RenderLayer<IronGolemRenderState,IronGolemModel> {
    public static final RenderStateDataKey<Boolean> DRESSED = RenderStateDataKey.create(()->"jugcraft:nutcracker");
    private static final Identifier NEW=paint(""), LOW=paint("_1"), MEDIUM=paint("_2"), HIGH=paint("_3");
    private final Soldier model=new Soldier(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("nutcracker_golem")));

    private NutcrackerLayer(IronGolemRenderer parent) { super(parent); }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack,context,flags,lines)->{
            if (stack.is(NutcrackerGolems.UNIFORM)) {
                lines.add(Component.translatable("tooltip.jugcraft.nutcracker.dress").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("tooltip.jugcraft.nutcracker.remove").withStyle(ChatFormatting.GRAY));
            }
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
            if (type==EntityTypes.IRON_GOLEM && renderer instanceof IronGolemRenderer iron)
                helper.register(new NutcrackerLayer(iron));
        });
    }

    private static Identifier paint(String suffix) {
        return Jugcraft.id("textures/entity/nutcracker_golem"+suffix+".png");
    }

    private static final class Soldier extends IronGolemModel {
        private final ModelPart jaw,lever;
        Soldier(ModelPart root) {
            super(root);
            lever=root.getChild("body").getChild("lever");
            jaw=root.getChild("head").getChild("jaw");
        }

        @Override public void setupAnim(IronGolemRenderState state) {
            super.setupAnim(state);
            // The paddle snaps open with the raised arms and settles back into the teeth.
            float open=Mth.sin(Mth.PI*Mth.clamp(state.attackTicksRemaining/10F,0,1));
            jaw.y=jaw.getInitialPose().y()+2.5F*open;
            lever.xRot=.33F*open;
        }
    }

    @Override public void submit(PoseStack pose, SubmitNodeCollector collector, int light, IronGolemRenderState state,
                                 float yRot, float xRot) {
        if (state.isInvisible || !Boolean.TRUE.equals(state.getData(DRESSED))) return;
        Identifier texture=switch (state.crackiness) {
            case LOW -> LOW;
            case MEDIUM -> MEDIUM;
            case HIGH -> HIGH;
            default -> NEW;
        };
        collector.submitModel(model,state,pose,texture,light,LivingEntityRenderer.getOverlayCoords(state,0),state.outlineColor);
    }
}
