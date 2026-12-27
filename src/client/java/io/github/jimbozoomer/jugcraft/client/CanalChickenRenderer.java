package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.CanalChicken;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class CanalChickenRenderer extends MobRenderer<CanalChicken,CanalChickenRenderer.State,CanalChickenRenderer.Model> {
    private static final Identifier RED=Jugcraft.id("textures/entity/canal_chicken.png");
    private static final Identifier BLUE=Jugcraft.id("textures/entity/canal_chicken_iris.png");
    static void register(){EntityRendererRegistry.register(CanalChicken.TYPE,CanalChickenRenderer::new);}
    private CanalChickenRenderer(EntityRendererProvider.Context c){super(c,new Model(),.32f);}
    static final class State extends LivingEntityRenderState {boolean blue,peck,ready;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(CanalChicken bird,State s,float partial){
        super.extractRenderState(bird,s,partial);
        s.blue=bird.blue();
        s.peck=bird.pecking();
        s.ready=bird.ready();
    }
    @Override public Identifier getTextureLocation(State s){return s.blue ? BLUE : RED;}
    @Override protected void scale(State s,PoseStack pose){if(s.isBaby)pose.scale(.5f,.5f,.5f);}
    static final class Model extends EntityModel<State>{
        private final ModelPart body,neck,head,left,right;
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("canal_chicken")));
            body=root.getChild("body");
            neck=body.getChild("neck");
            head=neck.getChild("head");
            left=root.getChild("left");
            right=root.getChild("right");
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float t=s.ageInTicks,step=s.walkAnimationPos*.95f,speed=Math.min(1,s.walkAnimationSpeed);
            float bob=Mth.sin(t*.12f),peck=s.peck ? .91f+.09f*Mth.sin(t*.67f) : 0;
            left.xRot=Mth.sin(step)*.78f*speed;
            right.xRot=-left.xRot;
            body.y+=.12f*bob-.6f*Math.abs(left.xRot);
            body.xRot=.92f*peck;
            body.getChild("tail").xRot+=.06f*bob-.3f*peck;
            body.getChild("leftWing").zRot=-.08f-.09f*speed;
            body.getChild("rightWing").zRot=.08f+.09f*speed;
            neck.xRot=1.22f*peck+.07f*Mth.cos(step*2)*speed;
            head.xRot=s.peck ? -.66f : Math.clamp(s.xRot,-32,48)*Mth.DEG_TO_RAD;
            head.yRot=s.peck ? 0 : Math.clamp(s.yRot,-65,65)*Mth.DEG_TO_RAD;
            head.xScale=head.yScale=head.zScale=s.isBaby ? 1.22f : 1;
            var plume=head.getChild("crest");
            plume.xRot+=s.ready ? .4f+.15f*bob : .04f*bob;
            plume.visible=!s.isBaby;
            head.getChild("signal").visible=s.ready;
        }
    }
}
