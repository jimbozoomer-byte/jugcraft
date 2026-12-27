package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.BellBelow;
import io.github.jimbozoomer.jugcraft.space.InvertedChoir;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import static io.github.jimbozoomer.jugcraft.space.BellBelow.Phase.*;

final class BellBelowRenderer extends MobRenderer<BellBelow,BellBelowRenderer.State,BellBelowRenderer.Model> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/bell_below.png");
    static void register(){EntityRendererRegistry.register(InvertedChoir.BELL,BellBelowRenderer::new);}
    private BellBelowRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),1.65f);}
    static final class State extends LivingEntityRenderState {
        BellBelow.Phase phase=GATHER;
        float beat;
    }
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State s){return SKIN;}
    @Override public void extractRenderState(BellBelow e,State s,float partial){
        super.extractRenderState(e,s,partial);
        s.yRot=Mth.wrapDegrees(s.yRot+s.bodyRot);
        s.bodyRot=0;
        s.phase=e.phase();
        s.beat=e.progress(partial);
    }

    /** No pose networking. The cue, conducting stroke and recovery all run
     * on the server phase clock, including for players who just arrived. */
    static final class Model extends EntityModel<State> {
        private final ModelPart body,head,mask,baton,wrist,hand,palm,wand,gem;
        private final ModelPart[] trains=new ModelPart[2], weights=new ModelPart[2];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("bell_below")));
            body=root.getChild("mantle");
            head=body.getChild("head");
            mask=head.getChild("mask");
            baton=body.getChild("baton");
            wrist=baton.getChild("batonWrist");
            wand=wrist.getChild("wand");
            hand=body.getChild("hand");
            palm=hand.getChild("handWrist");
            gem=body.getChild("gem");
            for(int i=0;i<2;i++){
                trains[i]=body.getChild("train"+(2*i-1));
                weights[i]=head.getChild("pendant"+(2*i-1));
            }
        }
        private static float ease(float x){
            x=Math.clamp(x,0f,1f);
            return x*x*(3-2*x);
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float t=s.ageInTicks;
            float breath=Mth.sin(t*.083f);
            boolean cue=s.phase!=GATHER && s.phase!=OPEN;
            float lift=cue ? ease(s.beat*1.6f)*(1-ease((s.beat-.88f)/.12f)) : 0;
            float rest=s.phase==OPEN ? ease(s.beat*6)*ease((1-s.beat)*6) : 0;
            int side=s.phase==EAST ? 1 : s.phase==WEST ? -1 : 0;
            body.y+=breath*1.2f-2*lift+4*rest;
            body.xRot+=.065f*rest;
            head.yRot+=.21f*side*lift+Mth.sin(t*.027f)*.10f;
            head.xRot+=.12f+.17f*rest-.12f*lift+breath*.025f;
            // Lower the outer faceplate to expose the eyes while vulnerable.
            mask.y+=10*rest;
            mask.z-=2*rest;
            gem.zRot=Mth.sin(t*.061f)*.13f;
            float reach=s.phase==WEST ? .5f : 1;
            baton.xRot-=lift*reach*.89f-.25f*rest;
            baton.zRot+=.08f*breath+lift*.23f;
            wrist.xRot+=.075f*Mth.sin(t*.078f)-lift*.51f+rest*.63f;
            wand.yRot+=.16f*breath+side*lift*.34f;
            hand.zRot-=lift*(side==-1 ? .78f : .18f);
            hand.xRot-=lift*(side==1 ? .47f : .98f);
            palm.xRot+=.12f*Mth.cos(t*.074f)+rest*.71f;
            for(int i=0;i<2;i++){
                weights[i].zRot=.114f*Mth.sin(.105f*t+i*.6f)-.2f*side*lift;
                weights[i].xRot=-head.xRot;
                trains[i].xRot+=.046f*Mth.sin(t*.081f-i)+lift*.09f;
            }
        }
    }
}
