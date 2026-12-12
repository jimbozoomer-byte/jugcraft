package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Sailback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class SailbackRenderer extends MobRenderer<Sailback,SailbackRenderer.State,SailbackRenderer.Model> {
    private static final Identifier RED=Jugcraft.id("textures/entity/sailback.png");
    private static final Identifier SALT=Jugcraft.id("textures/entity/sailback_salt.png");
    static void register(){EntityRendererRegistry.register(Sailback.TYPE,SailbackRenderer::new);}
    private SailbackRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),.55f);}
    static final class State extends LivingEntityRenderState {boolean pale,packed; int cargo;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Sailback a,State s,float dt){
        super.extractRenderState(a,s,dt);
        s.pale=a.pale();
        s.packed=a.packed();
        s.cargo=a.cargoLevel();
    }
    @Override public Identifier getTextureLocation(State s){return s.pale ? SALT : RED;}
    @Override protected void scale(State s,PoseStack pose){if(s.isBaby)pose.scale(.52f,.52f,.52f);}

    static final class Model extends EntityModel<State>{
        private final ModelPart body,head,tail,sail,pack,roll,parcel;
        private final ModelPart[] leg=new ModelPart[3],ankle=new ModelPart[3];
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("sailback")));
            body=root.getChild("body");
            head=body.getChild("head");
            tail=body.getChild("tail");
            sail=body.getChild("sail");
            pack=body.getChild("pack");
            roll=pack.getChild("roll");
            parcel=pack.getChild("parcel");
            for(int i=0;i<3;i++){
                leg[i]=root.getChild("leg"+i);
                ankle[i]=leg[i].getChild("ankle"+i);
            }
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float time=s.ageInTicks,speed=Math.min(1,s.walkAnimationSpeed),phase=s.walkAnimationPos*.14f;
            // Each pad swings forward for a third of a stride. The other
            // two stay planted, with the heavier rear ankle flexing less.
            for(int i=0;i<3;i++){
                float t=phase+i/3f;
                t-=(float)Math.floor(t);
                float lift=t<1f/3 ? Mth.sin(t*3*Mth.PI) : 0;
                float reach=t<1f/3 ? Mth.cos(t*3*Mth.PI) : 3*t-2;
                float bend=lift*speed*(i==2 ? .46f : .69f);
                leg[i].xRot=reach*.5f*speed-bend*.5f;
                leg[i].y-=lift*speed*1.4f;
                ankle[i].xRot=bend;
            }
            body.y+=speed*.28f*Mth.sin(phase*6*Mth.PI);
            body.zRot=speed*.034f*Mth.sin(phase*2*Mth.PI);
            head.yRot=Math.clamp(s.yRot,-47,47)*Mth.DEG_TO_RAD;
            head.xRot=Math.clamp(s.xRot,-20,32)*Mth.DEG_TO_RAD+.035f*Mth.sin(time*.09f);
            head.getChild("leftFin").zRot+=.18f*Math.pow(Math.max(0,Mth.sin(time*.08f)),22);
            head.getChild("rightFin").zRot-=.18f*Math.pow(Math.max(0,Mth.cos(time*.11f)),22);
            tail.yRot=.32f*Mth.sin(time*.13f);
            sail.zRot=.045f*Mth.sin(time*.1f);
            sail.yScale=s.isBaby ? .45f : 1;
            head.xScale=head.yScale=head.zScale=s.isBaby ? 1.18f : 1;
            pack.visible=s.packed;
            roll.visible=s.cargo>=1;
            parcel.visible=s.cargo>=2;
            pack.zRot=-.5f*body.zRot;
        }
    }
}
