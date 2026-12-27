package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Lunaryan;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class LunaryanRenderer extends MobRenderer<Lunaryan,LivingEntityRenderState,LunaryanRenderer.Model> {
    private final Identifier texture;
    static void register(){
        for(var role:Lunaryan.Role.values())
            if(role==Lunaryan.Role.KEEPER)EntityRendererRegistry.register(role.type,GateKeeperRenderer::new);
            else EntityRendererRegistry.register(role.type,context->new LunaryanRenderer(context,role));
    }
    private LunaryanRenderer(EntityRendererProvider.Context context,Lunaryan.Role role){
        super(context,new Model(role),.36f);
        texture=Jugcraft.id("textures/entity/"+role.id()+".png");
    }
    @Override public LivingEntityRenderState createRenderState(){return new LivingEntityRenderState();}
    @Override public Identifier getTextureLocation(LivingEntityRenderState s){return texture;}

    static final class Model extends EntityModel<LivingEntityRenderState>{
        private final ModelPart head,hat,l,r,left,right;
        private final boolean guard,rancher,echo;
        Model(Lunaryan.Role role){this(role,false);}
        Model(Lunaryan.Role role,boolean echo){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(role.id())));
            this.echo=echo;
            var body=root.getChild("body");
            head=body.getChild("head");
            hat=head.getChild("hat");
            l=body.getChild("leftArm");r=body.getChild("rightArm");
            left=root.getChild("leftLeg");right=root.getChild("rightLeg");
            guard=role==Lunaryan.Role.WARDEN;
            rancher=role==Lunaryan.Role.RANCHER;
        }
        @Override public void setupAnim(LivingEntityRenderState s){
            super.setupAnim(s);
            if(echo){
                float pulse=Math.max(0,Mth.sin(s.ageInTicks*.07854f));
                float toast=pulse*pulse*pulse;
                head.xRot=.12f-.23f*toast;
                l.xRot=-.89f-.35f*toast;
                r.xRot=-.24f-toast*1.27f;
                r.zRot=.17f+.18f*toast;
                return;
            }
            float t=s.ageInTicks+(float)((s.x*7+s.z*11)%240);
            float swing=Mth.cos(s.walkAnimationPos*.65f)*s.walkAnimationSpeed;
            float breath=.035f*Mth.sin(t*.09f);
            head.yRot=Math.clamp(s.yRot,-67,67)*Mth.DEG_TO_RAD;
            head.xRot=Math.clamp(s.xRot,-22,16)*Mth.DEG_TO_RAD+breath;
            // A short greeting, staggered across neighboring stalls. Keep the
            // working hand steady so the cheese, chart and bell stay readable.
            float near=(float)Math.clamp((64-s.distanceToCameraSq)/39,0,1);
            float hello=guard ? 0 : near*(float)Math.pow(Math.max(0,Mth.sin(t*.031f)),10);
            head.zRot=.07f*hello;
            hat.xRot+=.085f*hello;
            left.xRot=swing;right.xRot=-swing;
            l.zRot=-.11f+breath;
            l.xRot=guard ? -.15f-swing : -.82f+breath;
            if(rancher){
                l.xRot=-.16f-.23f*swing+breath;
                l.zRot=-.19f;
                var pail=l.getChild("pail");
                pail.xRot=-l.xRot;
                pail.zRot=-l.zRot;
            }
            r.zRot=.12f-breath+hello*(2.04f+.25f*Mth.sin(t*.45f));
            r.xRot=swing-.18f+breath-hello*.38f;
        }
    }
}
