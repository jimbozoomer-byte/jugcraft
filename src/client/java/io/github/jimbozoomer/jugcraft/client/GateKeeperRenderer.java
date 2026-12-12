package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Lunaryan;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class GateKeeperRenderer extends MobRenderer<Lunaryan,LivingEntityRenderState,GateKeeperRenderer.Model> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/lunaryan_keeper.png");
    GateKeeperRenderer(EntityRendererProvider.Context ctx){super(ctx,new Model(),1.12f);}
    @Override public LivingEntityRenderState createRenderState(){return new LivingEntityRenderState();}
    @Override public Identifier getTextureLocation(LivingEntityRenderState s){return SKIN;}
    // The Keeper stands in a fixed niche facing the three pads to the south.
    // Let the Keeper watch visitors without swivelling the whole halo into the wall.
    @Override public void extractRenderState(Lunaryan e,LivingEntityRenderState s,float partial){
        super.extractRenderState(e,s,partial);
        s.yRot=Mth.wrapDegrees(s.yRot+s.bodyRot);
        s.bodyRot=0;
    }
    static final class Model extends EntityModel<LivingEntityRenderState> {
        private final ModelPart face,halo,left,right,insignia;
        Model(){
            super(RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("lunaryan_keeper")));
            face=root.getChild("face");halo=root.getChild("halo");
            left=root.getChild("left");right=root.getChild("right");insignia=root.getChild("insignia");
        }
        @Override public void setupAnim(LivingEntityRenderState s){
            super.setupAnim(s);
            float t=s.ageInTicks;
            halo.zRot=t*.004f;
            face.yRot=Math.clamp(s.yRot,-31,31)*Mth.DEG_TO_RAD;
            face.xRot=.04f+Math.clamp(s.xRot,-13,15)*Mth.DEG_TO_RAD+.022f*Mth.sin(t*.08f);
            left.xRot+=.055f*Mth.sin(t*.06f);right.xRot+=.057f*Mth.cos(t*.06f);
            insignia.y+=.8f*Mth.sin(t*.09f);insignia.yRot=t*.018f;
        }
    }
}
