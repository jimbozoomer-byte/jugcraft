package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.GripHare;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A bound leads with both feet. On a rock face only one pair of pads moves at once. */
final class GripHareRenderer extends MobRenderer<GripHare,GripHareRenderer.State,GripHareRenderer.Model> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/grip_hare.png");
    GripHareRenderer(EntityRendererProvider.Context context){super(context,new Model(),.30f);}

    static final class State extends LivingEntityRenderState {
        boolean loose,grip,resting;
    }
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State state){return SKIN;}
    @Override public void extractRenderState(GripHare hare,State s,float partial){
        super.extractRenderState(hare,s,partial);
        s.loose=hare.fleeced();
        s.grip=hare.grip();
        s.resting=hare.resting();
    }
    @Override protected void scale(State s,PoseStack pose){
        if(s.isBaby)pose.scale(.60f,.60f,.60f);
    }

    static final class Model extends EntityModel<State> {
        private final ModelPart rump,loose,tail,head;
        private final ModelPart[] ear=new ModelPart[2],paw=new ModelPart[2],
                thigh=new ModelPart[2],foot=new ModelPart[2];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("grip_hare")));
            rump=root.getChild("rump");
            loose=rump.getChild("loose");
            tail=rump.getChild("tail");
            head=rump.getChild("head");
            for(int i=0;i<2;i++){
                ear[i]=head.getChild("ear"+i);
                paw[i]=rump.getChild("front"+i);
                thigh[i]=rump.getChild("thigh"+i);
                foot[i]=thigh[i].getChild("heel"+i);
            }
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            loose.visible=s.loose;
            if(s.isBaby)head.xScale=head.yScale=head.zScale=1.16f;
            float phase=s.walkAnimationPos*1.38f;
            float moving=s.resting?0:Math.min(1,s.walkAnimationSpeed*1.6f);
            float push=Mth.sin(phase)*moving;
            float flight=Math.max(0,push);
            float breath=Mth.sin(s.ageInTicks*.13f);
            // Negative X lifts the muzzle in model space.
            rump.xRot+=s.grip?-1.12f:s.resting?-.15f:-.11f*push;
            rump.y+=s.grip?-.2f:s.resting?1.12f:-1.18f*flight;
            tail.xRot+=.12f*breath+.58f*flight;
            head.yRot+=s.yRot*.012f;
            head.xRot+=s.grip?.69f:s.xRot*.012f+.025f*breath;
            for(int i=0;i<2;i++){
                float flick=Math.max(0,Mth.cos(s.ageInTicks*.135f+i*2.3f)-.90f);
                ear[i].xRot+=s.resting?-.74f+.05f*breath:s.grip?-.37f:-.47f*flight+2.1f*flick;
                ear[i].zRot+=(i==0?-1:1)*(.03f*breath+1.8f*flick);
                if(s.grip){
                    float step=(i==0?1:-1)*Mth.sin(s.ageInTicks*.52f);
                    paw[i].xRot+=.22f+step*.34f;
                    thigh[i].xRot-=.30f+step*.34f;
                    foot[i].xRot+=.28f+.21f*step;
                } else if(s.resting){
                    paw[i].xRot+=.81f;
                    thigh[i].xRot+=.58f;
                    foot[i].xRot-=.68f;
                    foot[i].y-=.64f;
                } else {
                    paw[i].xRot+=.63f*Mth.sin(phase+.7f)*moving;
                    thigh[i].xRot-=.75f*push;
                    foot[i].xRot+=.91f*push;
                }
            }
        }
    }
}
