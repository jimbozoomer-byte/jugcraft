package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Burrowbee;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class BurrowbeeRenderer extends MobRenderer<Burrowbee,BurrowbeeRenderer.State,BurrowbeeRenderer.Model> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/burrowbee.png");
    BurrowbeeRenderer(EntityRendererProvider.Context context){super(context,new Model(),.25f);}
    static final class State extends LivingEntityRenderState {boolean spores,digging;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Burrowbee bee,State s,float partial){
        super.extractRenderState(bee,s,partial);s.digging=bee.digging();s.spores=bee.spores();
    }
    @Override public Identifier getTextureLocation(State s){return SKIN;}
    @Override protected void scale(State s,PoseStack pose){if(s.isBaby)pose.scale(.56f,.56f,.56f);}

    static final class Model extends EntityModel<State>{
        private final ModelPart head,abdomen,left,right,dust;
        private final ModelPart[] legs=new ModelPart[6];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("burrowbee")));
            head=root.getChild("head");abdomen=root.getChild("abdomen");dust=abdomen.getChild("dust");
            left=root.getChild("left_wing");right=root.getChild("right_wing");
            for(int i=0;i<legs.length;i++)legs[i]=root.getChild("leg"+i);
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);dust.visible=s.spores;
            float brush=Mth.sin(s.ageInTicks*.65f);
            for(int i=0;i<6;i++){
                legs[i].xRot+=Mth.cos(s.walkAnimationPos*1.8f+(i%2+i/2)*3.14f)*Math.min(1,s.walkAnimationSpeed)*.65f;
                if(s.digging && i<2)legs[i].xRot+=(i==0?brush:-brush)*.55f;
            }
            head.yRot+=s.yRot*.009f;
            if(s.digging){head.xRot+=.35f+brush*.10f;abdomen.xRot-=.16f;}
            float flutter=(s.digging?.13f:.045f)*Mth.sin(s.ageInTicks*.46f);
            left.zRot+=flutter;right.zRot-=flutter;
        }
    }
}
