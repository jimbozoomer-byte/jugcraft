package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The three figures at breakfast use the original witnesses' rigs. Blue bands and
 * the same short gesture looping in unison distinguish them from their living crew. */
final class ConvoyRenderer extends MobRenderer<ConvoyCrew,LivingEntityRenderState,EntityModel<LivingEntityRenderState>> {
    private final Identifier texture;

    static void register(){
        EntityRendererRegistry.register(ConvoyCrew.GREY,c->new ConvoyRenderer(c,new Observer(),"grey_observer"));
        crew(ConvoyCrew.DAIRY,ConvoyCrew.GHOST,Lunaryan.Role.DAIRY);
        crew(ConvoyCrew.TUNER,ConvoyCrew.ECHO_TUNER,Lunaryan.Role.TUNER);
        crew(ConvoyCrew.PORTER,ConvoyCrew.ECHO_PORTER,Lunaryan.Role.PORTER);
    }
    private static void crew(net.minecraft.world.entity.EntityType<ConvoyCrew> living,
                             net.minecraft.world.entity.EntityType<ConvoyCrew> echo,Lunaryan.Role role){
        EntityRendererRegistry.register(living,c->new ConvoyRenderer(c,new LunaryanRenderer.Model(role),role.id()));
        EntityRendererRegistry.register(echo,c->new ConvoyRenderer(c,new LunaryanRenderer.Model(role,true),
                role.id().replace("lunaryan_","echo_")));
    }
    private ConvoyRenderer(EntityRendererProvider.Context ctx,EntityModel<LivingEntityRenderState> actor,String skin){
        super(ctx,actor,actor instanceof Observer?.22f:.32f);
        texture=Jugcraft.id("textures/entity/"+skin+".png");
    }
    @Override public LivingEntityRenderState createRenderState(){return new LivingEntityRenderState();}
    @Override public Identifier getTextureLocation(LivingEntityRenderState s){return texture;}

    static final class Observer extends EntityModel<LivingEntityRenderState>{
        private final ModelPart cloak,skull,left,right,hand;
        private final ModelPart[] lids=new ModelPart[2];
        Observer(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("grey_observer")));
            cloak=root.getChild("cloak");
            skull=cloak.getChild("skull");
            left=cloak.getChild("reach0");
            right=cloak.getChild("reach1");
            hand=right.getChild("wrist1");
            for(int i=0;i<2;i++)lids[i]=skull.getChild("lid"+i);
        }
        @Override public void setupAnim(LivingEntityRenderState s){
            super.setupAnim(s);
            root.xScale=root.yScale=root.zScale=.5f;
            float t=s.ageInTicks;
            float near=(float)Math.clamp((30-s.distanceToCameraSq)/20,0,1);
            skull.xRot=Math.clamp(s.xRot,-22,22)*Mth.DEG_TO_RAD+.018f*Mth.sin(t*.048f);
            skull.yRot=Math.clamp(s.yRot,-60,60)*Mth.DEG_TO_RAD;
            skull.zRot=.10f*near+.025f*Mth.sin(t*.061f);
            for(var lid:lids)lid.visible=t%129<4;
            left.zRot=.19f;
            left.xRot=-.1f;
            right.zRot=-.18f;
            right.xRot=-.1f-.45f*near;
            hand.xRot=-.15f-near*(.8f+.12f*Mth.sin(t*.051f));
        }
    }
}
