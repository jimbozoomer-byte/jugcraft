package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.BellMoth;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class BellMothRenderer extends MobRenderer<BellMoth,BellMothRenderer.State,BellMothRenderer.Model> {
    private static final Identifier[] SKINS=new Identifier[5];
    static void register(){
        for(int i=0;i<SKINS.length;i++)SKINS[i]=Jugcraft.id("textures/entity/bell_moth_"+i+".png");
        EntityRendererRegistry.register(BellMoth.TYPE,BellMothRenderer::new);
    }
    private BellMothRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),.17f);}
    static final class State extends LivingEntityRenderState {int color;boolean folded;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(BellMoth moth,State s,float partial){
        super.extractRenderState(moth,s,partial);
        s.color=moth.color();s.folded=moth.isInSittingPose();
    }
    @Override public Identifier getTextureLocation(State s){return SKINS[Math.clamp(s.color,0,SKINS.length-1)];}

    static final class Model extends EntityModel<State>{
        private final ModelPart body,head,left,right,pendant;
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("bell_moth")));
            body=root.getChild("body");head=body.getChild("head");pendant=body.getChild("pendant");
            left=body.getChild("left");right=body.getChild("right");
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float t=s.ageInTicks;
            float hover=Mth.sin(t*.16f);
            float beat=Mth.sin(t*(s.color==4 ? .86f : .57f));
            float fold=s.folded ? 1.35f+.045f*hover : .65f+.53f*beat;
            left.yRot=-fold;right.yRot=fold;
            left.zRot=-.14f+.09f*beat;right.zRot=-left.zRot;
            body.y+=s.folded ? 2 : .65f*hover;
            body.xRot=.08f*hover;
            head.yRot=Math.clamp(s.yRot,-40,40)*Mth.DEG_TO_RAD;
            head.xRot=Math.clamp(s.xRot,-18,24)*Mth.DEG_TO_RAD;
            pendant.zRot=.15f*Mth.sin(t*.21f);
        }
    }
}
