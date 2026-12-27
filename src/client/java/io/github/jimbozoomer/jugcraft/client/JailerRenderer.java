package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class JailerRenderer extends MobRenderer<DracoJailer,JailerRenderer.State,JailerRenderer.Model> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/draco_jailer.png");
    static void register(){EntityRendererRegistry.register(DracoJailer.TYPE,JailerRenderer::new);}
    JailerRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),.58f);}
    static final class State extends LivingEntityRenderState { float ready,hit; }
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State s){return SKIN;}
    @Override public void extractRenderState(DracoJailer guard,State s,float partial){
        super.extractRenderState(guard,s,partial);
        s.ready=guard.windup(partial);
        s.hit=guard.swing(partial);
    }

    static final class Model extends EntityModel<State>{
        private final ModelPart body,head,tail,end,club,off,grip,front,rear;
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("draco_jailer")));
            body=root.getChild("body");
            head=body.getChild("head");
            tail=body.getChild("tail");
            end=tail.getChild("end");
            club=body.getChild("arm0");
            grip=club.getChild("hand0");
            off=body.getChild("arm1");
            front=root.getChild("leg0");
            rear=root.getChild("leg1");
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            root.xScale=root.yScale=root.zScale=.5f;
            float t=s.ageInTicks;
            float breathe=Mth.sin(t*.091f);
            float wind=s.ready, hit=s.hit;
            body.xRot=.09f+.03f*breathe-.15f*wind+.4f*hit;
            body.yRot=.28f*wind-.18f*hit;
            body.y+=.21f*breathe+hit;
            head.xRot=-body.xRot+.08f+hit*.23f;
            head.yRot=-body.yRot+Math.clamp(s.yRot,-45,45)*Mth.DEG_TO_RAD;
            tail.yRot=.28f*Mth.sin(t*.09f)+wind*.35f;
            tail.xRot-=body.xRot;
            end.yRot=.32f*Mth.sin(t*.09f-.8f);
            club.xRot=-.13f-2.11f*wind-.33f*hit;
            club.zRot=.15f+.29f*wind;
            grip.xRot=-.25f-.33f*wind+.12f*hit;
            off.zRot=-.18f-.4f*hit;
            off.xRot=-.35f-.67f*wind+.62f*hit;
            float stride=Mth.cos(s.walkAnimationPos*.68f)*s.walkAnimationSpeed;
            front.xRot=.14f+.52f*stride;
            rear.xRot=-front.xRot;
            front.z-=1.6f;
            rear.z+=1.6f;
        }
    }
}
