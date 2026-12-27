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

final class DriftCrewRenderer<T extends Mob> extends MobRenderer<T,DriftCrewRenderer.State,DriftCrewRenderer.Model> {
    private static final Identifier GRAZER=skin("stone_grazer"), SHED=skin("stone_grazer_shed"), CAPTAIN=skin("harbor_salvager");
    private final boolean captain;
    private static Identifier skin(String name){return Jugcraft.id("textures/entity/"+name+".png");}
    static void register(){
        EntityRendererRegistry.register(DriftCrew.HARE,GripHareRenderer::new);
        EntityRendererRegistry.register(DriftCrew.BEE,BurrowbeeRenderer::new);
        EntityRendererRegistry.register(DriftCrew.GRAZER,c->new DriftCrewRenderer<>(c,false));
        EntityRendererRegistry.register(DriftCrew.SALVAGER,c->new DriftCrewRenderer<>(c,true));
    }
    DriftCrewRenderer(EntityRendererProvider.Context c,boolean captain){
        super(c,new Model(captain),captain?.60f:.48f);this.captain=captain;
    }
    static final class State extends LivingEntityRenderState{boolean shed;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(T mob,State state,float partial){
        super.extractRenderState(mob,state,partial);state.shed=mob instanceof StoneGrazer grazer && !grazer.loose();
    }
    @Override public Identifier getTextureLocation(State s){return captain ? CAPTAIN : s.shed ? SHED : GRAZER;}
    @Override protected void scale(State s,PoseStack pose){if(s.isBaby)pose.scale(.53f,.53f,.53f);}

    static final class Model extends EntityModel<State>{
        private final ModelPart head,tail;
        private final ModelPart[] legs,arms;
        Model(boolean captain){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(captain?"harbor_salvager":"stone_grazer")));
            head=root.getChild("head");tail=captain?null:root.getChild("tail");
            legs=new ModelPart[captain?6:4];arms=new ModelPart[captain?2:0];
            for(int i=0;i<legs.length;i++)legs[i]=root.getChild("leg"+i);
            for(int i=0;i<arms.length;i++)arms[i]=root.getChild("arm"+i);
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            head.yRot+=s.yRot*.012f;
            head.xRot+=s.xRot*.009f;
            for(int i=0;i<legs.length;i++)legs[i].xRot+=Mth.cos(s.walkAnimationPos*.85f+(i%2)*3.14f+i/2*1.7f)
                    *Math.min(1,s.walkAnimationSpeed)*.64f;
            if(tail!=null){
                tail.yRot+=Mth.sin(s.ageInTicks*.043f)*.14f;
                head.xRot+=Math.max(0,Mth.sin(s.ageInTicks*.037f))*.24f;
            }
            for(int i=0;i<arms.length;i++)arms[i].xRot+=Mth.sin(s.ageInTicks*.055f+i*2)*.09f;
        }
    }
}
