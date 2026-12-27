package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Undertow;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class UndertowRenderer extends MobRenderer<Undertow,UndertowRenderer.State,UndertowRenderer.Rig> {
    private final Identifier skin;
    private final boolean large;
    static void register(){
        EntityRendererRegistry.register(Undertow.KEEPER,c->new UndertowRenderer(c,true));
        EntityRendererRegistry.register(Undertow.SCRIBE,c->new UndertowRenderer(c,false));
    }
    private UndertowRenderer(EntityRendererProvider.Context c,boolean large){
        super(c,new Rig(large),large ? 1.85f : .36f);
        this.large=large;
        skin=Jugcraft.id("textures/entity/"+name(large)+".png");
    }
    private static String name(boolean large){return large ? "keeper_of_tides" : "red_archivist";}
    static final class State extends LivingEntityRenderState {int warning;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Undertow a,State s,float dt){
        super.extractRenderState(a,s,dt);
        s.warning=a.warning();
    }
    @Override public Identifier getTextureLocation(State s){return skin;}
    @Override protected void scale(State s,PoseStack pose){if(large)pose.scale(1.75f,1.75f,1.75f);}

    static final class Rig extends EntityModel<State>{
        private final boolean large;
        private final ModelPart body;
        Rig(boolean large){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name(large))));
            this.large=large;
            body=root.getChild("body");
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float t=s.ageInTicks,breath=Mth.sin(t*.095f),speed=Math.min(1,s.walkAnimationSpeed);
            boolean calling=s.warning>0;
            if(large){
                body.y+=.24f*breath;
                body.yRot+=Math.clamp(s.yRot,-35,35)*Mth.DEG_TO_RAD*.45f;
                float open=s.warning==0 ? .16f+.028f*breath : .91f;
                for(int i=0;i<2;i++){
                    int sign=i==0 ? -1 : 1;
                    var claw=body.getChild("claw"+i);
                    claw.xRot+=calling ? -.32f+.1f*breath : .12f*breath;
                    if(calling)claw.zRot-=sign*.34f;
                    claw.getChild("wrist").zRot+=sign*.14f*breath;
                    body.getChild("lid"+i).yRot=-sign*open*1.57f;
                    body.getChild("shell"+i).zRot+=sign*(calling ? .31f+.065f*breath : .025f*breath);
                    body.getChild("tassel"+i).xRot=.1f*breath-.16f*speed;
                }
                for(int i=0;i<5;i++)body.getChild("whisker"+i).xRot+=.15f*Mth.sin(t*.1f+i*.8f)-(calling ? .44f : 0);
                body.getChild("crown").y+=calling ? -1.4f+.4f*Mth.sin(t*.65f) : 0;
                for(int i=0;i<3;i++){
                    var leg=root.getChild("leg"+i);
                    var knee=leg.getChild("knee"+i);
                    float phase=s.walkAnimationPos*.08f+i/3f;
                    phase-=(float)Math.floor(phase);
                    float lift=phase<1f/3 ? Mth.sin(phase*3*Mth.PI)*speed : 0;
                    float step=(phase<1f/3 ? Mth.cos(phase*3*Mth.PI) : 3*phase-2)*speed;
                    leg.z+=2.1f*step;
                    leg.y-=2.2f*lift;
                    leg.xRot-=.28f*lift;
                    knee.xRot+=.45f*lift;
                    knee.getChild("pad"+i).xRot-=.17f*lift;
                }
            }else{
                var head=body.getChild("head");
                head.yRot=Math.clamp(s.yRot,-60,60)*Mth.DEG_TO_RAD;
                head.xRot=Math.clamp(s.xRot,-28,28)*Mth.DEG_TO_RAD+.03f*breath;
                for(int i=0;i<2;i++){
                    int sign=i==0 ? -1 : 1;
                    float swing=sign*Mth.cos(s.walkAnimationPos*.65f)*speed;
                    root.getChild("leg"+i).xRot=.96f*swing;
                    body.getChild("arm"+i).xRot-=calling ? (i==0 ? .3f : 1.65f)+.04f*breath : .26f*swing;
                    head.getChild("fin"+i).zRot+=sign*(calling ? -.4f : .07f*breath);
                }
            }
        }
    }
}
