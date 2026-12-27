package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FestiveWardrobe;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.*;

/** Attach each piece to the animated player joint. Keep the face, hands and feet free to move. */
final class FestiveWardrobeLayer<S extends HumanoidRenderState,M extends HumanoidModel<S>> extends RenderLayer<S,M> {
    private final ModelPart parts;
    private static final RenderType CLOTH=RenderTypes.entityCutout(Jugcraft.id("textures/entity/festive_wardrobe.png"));
    private FestiveWardrobeLayer(RenderLayerParent<S,M> parent,ModelPart parts){super(parent);this.parts=parts;}
    @SuppressWarnings({"rawtypes","unchecked"})
    static void register(){
        ModelPart[] shared=new ModelPart[1];
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,ctx)->{
            if(!(renderer.getModel() instanceof HumanoidModel<?>))return;
            if(shared[0]==null)shared[0]=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("festive_wardrobe"));
            helper.register(new FestiveWardrobeLayer((RenderLayerParent)renderer,shared[0]));
        });
    }
    @Override public void submit(PoseStack p,SubmitNodeCollector out,int light,S s,float yaw,float pitch){
        if(s.isInvisible)return;
        var model=getParentModel();
        String hood=FestiveWardrobe.piece(s.headEquipment),top=FestiveWardrobe.piece(s.chestEquipment),legs=FestiveWardrobe.piece(s.legsEquipment);
        if(hood!=null)wear(hood,model.head,p,out,light,s);
        if(top!=null){
            wear(top,model.body,p,out,light,s);
            if(parts.hasChild(top+"_left")){
                wear(top+"_left",model.leftArm,p,out,light,s);
                wear(top+"_right",model.rightArm,p,out,light,s);
            }
            if(parts.hasChild(top+"_skirt"))wear(s.isPassenger?top+"_lap":top+"_skirt",model.body,p,out,light,s);
        }
        if(legs!=null){
            wear(legs+"_left",model.leftLeg,p,out,light,s);
            wear(legs+"_right",model.rightLeg,p,out,light,s);
        }
    }
    private void wear(String key,ModelPart joint,PoseStack p,SubmitNodeCollector out,int light,S s){
        if(!parts.hasChild(key))return;
        p.pushPose();joint.translateAndRotate(p);
        if(key.endsWith("_skirt")&&s.isCrouching){
            p.translate(0,.75F,0);p.rotateDegrees(com.mojang.math.Axis.XP,-22);p.translate(0,-.75F,0);
        }
        out.order(1).submitModelPart(parts.getChild(key),p,CLOTH,light,LivingEntityRenderer.getOverlayCoords(s,0),null,-1,s.outlineColor);
        p.popPose();
    }
}
