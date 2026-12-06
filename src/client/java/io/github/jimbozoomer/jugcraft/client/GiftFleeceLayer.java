package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PigRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Adult coat follows the vanilla body transform. Each lower lock swings from its own top seam. */
public final class GiftFleeceLayer<S extends LivingEntityRenderState> extends RenderLayer<S,GiftFleeceLayer.Fleece<S>> {
    public static final RenderStateDataKey<Boolean> GROWN=RenderStateDataKey.create(()->"jugcraft:grown_fleece");
    private final Fleece<S> plain,underSaddle;

    private GiftFleeceLayer(Fleece<S> model,boolean goat) {
        super(() -> model);
        plain=model;
        underSaddle=goat?plain:new Fleece<>("woolly_saddle");
    }

    public static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
            if (renderer instanceof GoatRenderer) helper.register(new GiftFleeceLayer<net.minecraft.client.renderer.entity.state.GoatRenderState>(new Fleece<>("angora"),true));
            else if (renderer instanceof PigRenderer) helper.register(new GiftFleeceLayer<PigRenderState>(new Fleece<>("woolly"),false));
        });
    }

    static final class Fleece<S extends LivingEntityRenderState> extends EntityModel<S> {
        final Identifier skin;
        final List<ModelPart> locks=new ArrayList<>();
        Fleece(String name) {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("lineage/"+name)));
            skin=Jugcraft.id("textures/entity/lineage/"+name+".png");
            for (String side:List.of("left","right","tail")) for (int i=0;i<6;i++)
                if (root().hasChild(side+i)) locks.add(root().getChild(side+i));
        }
        @Override public void setupAnim(S state) {
            super.setupAnim(state);
            float sway=.075f*Math.min(1,state.walkAnimationSpeed*3);
            for (int i=0;i<locks.size();i++)
                locks.get(i).xRot=sway*Mth.sin(state.walkAnimationPos*.67f+i*.57f);
        }
    }

    @Override public void submit(PoseStack poses,SubmitNodeCollector collector,int light,S state,float yaw,float pitch) {
        if (state.isInvisible || state.isBaby || !Boolean.TRUE.equals(state.getData(GROWN))) return;
        Fleece<S> coat=state instanceof PigRenderState pig && !pig.saddle.isEmpty()?underSaddle:plain;
        collector.submitModel(coat,state,poses,coat.skin,light,LivingEntityRenderer.getOverlayCoords(state,0),state.outlineColor);
    }
}
