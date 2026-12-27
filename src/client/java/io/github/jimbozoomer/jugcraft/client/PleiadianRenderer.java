package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Pleiadian;
import io.github.jimbozoomer.jugcraft.space.ReliefCrew;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** One fitted rig. Hair, mantle folds and the greeting follow their parent joints. */
final class PleiadianRenderer extends MobRenderer<Pleiadian,PleiadianRenderer.State,PleiadianRenderer.Model> {
    private static final Identifier[] SKINS={
        Jugcraft.id("textures/entity/pleiadian_pilot.png"),
        Jugcraft.id("textures/entity/pleiadian_medic.png"),
        Jugcraft.id("textures/entity/pleiadian_gardener.png")
    };
    static void register(){EntityRendererRegistry.register(ReliefCrew.TYPE,PleiadianRenderer::new);}
    PleiadianRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),.42f);}
    static final class State extends LivingEntityRenderState {
        int role;
        float greet;
    }
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State s){return SKINS[s.role];}
    @Override public void extractRenderState(Pleiadian worker,State s,float partial){
        super.extractRenderState(worker,s,partial);
        s.role=worker.role();
        s.greet=worker.greeting(partial);
    }
    static final class Model extends EntityModel<State>{
        private final ModelPart coat,head,sweep,queue,halo,beard,mantle;
        private final ModelPart[] arm=new ModelPart[2],fore=new ModelPart[2],hand=new ModelPart[2];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("pleiadian")));
            coat=root.getChild("coat");
            head=coat.getChild("head");
            sweep=head.getChild("sweep");
            queue=head.getChild("queue");
            halo=head.getChild("halo");
            beard=head.getChild("beard");
            mantle=coat.getChild("mantle");
            for(int i=0;i<2;i++){
                arm[i]=coat.getChild("arm"+i);
                fore[i]=arm[i].getChild("fore"+i);
                hand[i]=fore[i].getChild("hand"+i);
            }
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            root.xScale=root.yScale=root.zScale=.5f;
            sweep.visible=s.role!=Pleiadian.MEDIC;
            queue.visible=s.role==Pleiadian.PILOT;
            halo.visible=s.role==Pleiadian.MEDIC;
            beard.visible=s.role==Pleiadian.GARDENER;
            float t=s.ageInTicks+s.role*43;
            float breath=(float)Math.sin(t*.074f);
            float wave=s.greet;
            float work=s.role==Pleiadian.PILOT?0:(1-wave)*(.50f+.45f*(float)Math.sin(t*.047f));
            head.yRot=Mth.clamp(s.yRot,-48,48)*Mth.DEG_TO_RAD;
            head.xRot=Mth.clamp(s.xRot,-22,26)*Mth.DEG_TO_RAD+.08f*wave;
            coat.y+=.17f*breath;
            mantle.xRot+=.038f*breath;
            queue.zRot+=.045f*breath-head.yRot*.17f;
            queue.xRot-=head.xRot*.6f;
            arm[0].zRot=.095f+.40f*wave;
            arm[0].xRot=-.08f-.68f*wave-.33f*work;
            fore[0].xRot=-.12f-1.55f*wave-.50f*work;
            hand[0].xRot=-.23f*wave;
            hand[0].zRot=wave*(.17f*(float)Math.sin(t*.29f)-.20f);
            arm[1].zRot=-.09f-.018f*breath;
            arm[1].xRot=-.04f-.28f*work;
            fore[1].xRot=-.23f-.66f*work;
        }
    }
}
