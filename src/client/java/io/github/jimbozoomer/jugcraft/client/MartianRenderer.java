package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Martian;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class MartianRenderer extends MobRenderer<Martian,MartianRenderer.State,MartianRenderer.Model> {
    static final class State extends LivingEntityRenderState {float stroke;}
    private final Identifier skin;
    static void register(){
        SailbackRenderer.register();
        UndertowRenderer.register();
        FreightCartRenderer.register();
        EntityRendererRegistry.register(Martian.SURVEYOR,c->new MartianRenderer(c,"martian_surveyor"));
        EntityRendererRegistry.register(Martian.GLAZIER,c->new MartianRenderer(c,"martian_glazier"));
        EntityRendererRegistry.register(Martian.PILOT,c->new MartianRenderer(c,"martian_pilot"));
        EntityRendererRegistry.register(Martian.GROWER,c->new MartianRenderer(c,"martian_grower"));
    }
    private MartianRenderer(EntityRendererProvider.Context c,String key){
        super(c,new Model(key),.4f);
        skin=Jugcraft.id("textures/entity/"+key+".png");
    }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Martian m,State s,float partial){
        super.extractRenderState(m,s,partial);
        if(m.getType()==Martian.PILOT){
            // Looking at a customer turns the head, never the boat.
            s.yRot=Mth.wrapDegrees(s.yRot+s.bodyRot);
            s.bodyRot=0;
            s.stroke=m.stroke(partial);
        }
    }
    @Override public Identifier getTextureLocation(State s){return skin;}

    static final class Model extends EntityModel<State>{
        private final ModelPart body,head;
        Model(String key){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(key)));
            body=root.getChild("body");
            head=body.getChild("head");
        }
        @Override public void setupAnim(State s){
            super.setupAnim(s);
            float breath=Mth.sin(s.ageInTicks*.077f);
            body.y+=.13f*breath;
            head.yRot=Math.clamp(s.yRot,-58,58)*Mth.DEG_TO_RAD;
            head.xRot=Math.clamp(s.xRot,-21,24)*Mth.DEG_TO_RAD+.025f*breath;
            for(int sign:new int[]{-1,1}){
                String side=sign<0 ? "right" : "left";
                head.getChild(side+"Fin").zRot+=sign*(.065f*breath+.16f*(float)Math.pow(Math.max(0,Mth.sin(s.ageInTicks*.066f+sign)),18));
                var arm=body.getChild(side+"Arm");
                arm.zRot+=sign*.022f*breath;
                if(sign<0 && arm.hasChild("foreRight")){
                    float sweep=Mth.sin(s.ageInTicks*.155f)*s.stroke;
                    float lift=Mth.cos(s.ageInTicks*.155f)*s.stroke;
                    var fore=arm.getChild("foreRight");
                    var pole=fore.getChild("pole");
                    arm.zRot=.37f+.055f*lift;
                    arm.xRot=.10f+.34f*sweep;
                    fore.xRot=-.43f-.18f*lift;
                    pole.zRot=-arm.zRot+.055f;
                    pole.xRot=-arm.xRot-fore.xRot+.35f*sweep;
                    body.xRot=.065f*sweep;
                    continue;
                }
                arm.getChild("fore").xRot+=sign<0 ? -.14f : -.68f+.06f*breath;
            }
        }
    }
}
