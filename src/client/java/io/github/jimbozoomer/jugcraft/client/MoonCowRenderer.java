package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.MoonCow;
import io.github.jimbozoomer.jugcraft.space.ReliefCrew;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class MoonCowRenderer extends MobRenderer<MoonCow,MoonCowRenderer.State,MoonCowRenderer.Model> {
    private static final Identifier PALE=Jugcraft.id("textures/entity/moon_cow.png");
    private static final Identifier DARK=Jugcraft.id("textures/entity/moon_cow_basalt.png");
    static void register(){
        EntityRendererRegistry.register(MoonCow.TYPE,MoonCowRenderer::new);
        EntityRendererRegistry.register(ReliefCrew.CALF,MoonCowRenderer::new);
    }
    private MoonCowRenderer(EntityRendererProvider.Context context){super(context,new Model(),.56f);}
    static final class State extends LivingEntityRenderState {boolean dark;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(MoonCow cow,State s,float partial){
        super.extractRenderState(cow,s,partial);s.dark=cow.dark();
    }
    @Override public Identifier getTextureLocation(State s){return s.dark ? DARK : PALE;}
    @Override protected void scale(State s,PoseStack pose){if(s.isBaby)pose.scale(.5f,.5f,.5f);}

    static final class Model extends EntityModel<State>{
        private final ModelPart head,tail,bell,left,right;
        private final ModelPart[] feet=new ModelPart[6];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("moon_cow")));
            head=root.getChild("head");tail=root.getChild("tail");bell=root.getChild("bell");
            left=head.getChild("leftEar");right=head.getChild("rightEar");
            for(int i=0;i<6;i++)feet[i]=root.getChild("foot"+i);
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float t=s.ageInTicks,phase=s.walkAnimationPos*.74f,speed=Math.min(1,s.walkAnimationSpeed);
            // Opposite tripods carry the weight. Middle feet lag just enough
            // that the gait still reads side-on.
            for(int i=0;i<6;i++){
                float sign=((i+i/2)&1)==0 ? 1 : -1;
                feet[i].xRot=sign*Mth.cos(phase-i/2*.20f)*speed*.6f;
            }
            head.yRot=Math.clamp(s.yRot,-50,50)*Mth.DEG_TO_RAD;
            head.xRot=Math.clamp(s.xRot,-24,34)*Mth.DEG_TO_RAD+.04f*Mth.sin(t*.08f)+.07f*speed*Mth.cos(phase*2);
            tail.zRot=.23f*Mth.sin(t*.14f);
            bell.xRot=-.12f-.18f*Math.abs(Mth.sin(phase)*speed);
            left.zRot+=.25f*Math.pow(Math.max(0,Mth.cos(t*.09f)),32);
            right.zRot-=.27f*Math.pow(Math.max(0,Mth.sin(t*.07f)),32);
            head.xScale=head.yScale=head.zScale=s.isBaby ? 1.18f : 1;
            head.getChild("leftHorn").visible=!s.isBaby;
            head.getChild("rightHorn").visible=!s.isBaby;
        }
    }
}
