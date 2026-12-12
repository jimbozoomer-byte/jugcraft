package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

final class OrchidCrewRenderer<T extends Mob> extends MobRenderer<T,OrchidCrewRenderer.State,OrchidCrewRenderer.Model> {
    private final Identifier skin;
    static void register(){
        EntityRendererRegistry.register(OrchidCrew.KEEPER,c->new OrchidCrewRenderer<>(c,false));
        EntityRendererRegistry.register(OrchidCrew.SHEEP,BalloonSheepRenderer::new);
        EntityRendererRegistry.register(OrchidCrew.MOTH,c->new OrchidCrewRenderer<>(c,true));
    }
    OrchidCrewRenderer(EntityRendererProvider.Context context,boolean moth){
        super(context,new Model(moth),moth?.17f:.37f);
        skin=Jugcraft.id("textures/entity/"+(moth?"lantern_moth":"orchid_apothecary")+".png");
    }
    static final class State extends LivingEntityRenderState{int pollen;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(T mob,State state,float delta){
        super.extractRenderState(mob,state,delta);
        state.pollen=mob instanceof LanternMoth m ? m.pollen() : 0;
    }
    @Override public Identifier getTextureLocation(State state){return skin;}
    @Override protected void scale(State state,PoseStack pose){if(state.isBaby)pose.scale(.57f,.57f,.57f);}

    static final class Model extends EntityModel<State> {
        private final ModelPart head,left,right;
        private final boolean moth;
        Model(boolean moth){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(moth?"lantern_moth":"orchid_apothecary")));
            this.moth=moth;
            head=root.getChild("head");left=root.getChild("wing-1");right=root.getChild("wing1");
        }
        @Override public void setupAnim(State state){
            super.setupAnim(state);
            float t=state.ageInTicks;
            head.yRot+=state.yRot*.012f;head.xRot+=state.xRot*.010f;
            float opening=moth ? .34f+.47f*Mth.sin(t*(state.pollen==0?.58f:.7f)) : .045f*Mth.sin(t*.066f);
            left.zRot-=opening;right.zRot+=opening;
            if(moth){
                root.y+=.45f*Mth.sin(t*.15f);
                root.zRot+=.045f*Mth.sin(t*.09f);
            }else{
                float stride=Mth.cos(state.walkAnimationPos*.70f)*Math.min(1,state.walkAnimationSpeed)*.57f;
                root.getChild("leg-1").xRot+=stride;root.getChild("leg1").xRot-=stride;
                root.getChild("arm1").xRot+=.1f*Mth.sin(t*.07f)+stride*.3f;
                root.getChild("arm-1").xRot-=stride*.3f;
                root.getChild("hand1").xRot-=.08f*Mth.sin(t*.07f);
            }
        }
    }
}
