package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.BalloonSheep;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class BalloonSheepRenderer extends MobRenderer<BalloonSheep, BalloonSheepRenderer.State, BalloonSheepRenderer.Model> {
    private static final Identifier SKIN = Jugcraft.id("textures/entity/balloon_sheep.png");
    BalloonSheepRenderer(EntityRendererProvider.Context context) { super(context, new Model(), .49f); }
    static final class State extends LivingEntityRenderState { boolean fleece; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(BalloonSheep sheep, State state, float delta) {
        super.extractRenderState(sheep,state,delta);
        state.fleece=sheep.coated();
    }
    @Override public Identifier getTextureLocation(State state) { return SKIN; }
    @Override protected void scale(State state, PoseStack pose) { if (state.isBaby) pose.scale(.53f,.53f,.53f); }

    static final class Model extends EntityModel<State> {
        private final ModelPart head, fleece, bell, tail;
        private final ModelPart[] feet = new ModelPart[4];
        Model() {
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("balloon_sheep")));
            head=root.getChild("head");
            fleece=root.getChild("fleece");
            tail=root.getChild("tail");
            bell=root.getChild("collar").getChild("bell");
            for(int i=0;i<feet.length;i++)feet[i]=root.getChild("leg"+i);
        }
        @Override public void setupAnim(State state) {
            super.setupAnim(state);
            fleece.visible=state.fleece;
            float walk=Mth.cos(state.walkAnimationPos*.77f)*Math.min(1,state.walkAnimationSpeed);
            float breath=Mth.sin(state.ageInTicks*.085f);
            fleece.y+=breath*.26f;
            fleece.xScale=1+breath*.025f;
            head.yRot+=state.yRot*.014f;
            head.xRot+=state.xRot*.012f+.055f*breath;
            tail.yRot+=.22f*Mth.sin(state.ageInTicks*.11f);
            bell.xRot+=.26f*walk;
            for(int i=0;i<feet.length;i++)feet[i].xRot+=(i==0 || i==3 ? 1 : -1)*walk*.64f;
        }
    }
}
