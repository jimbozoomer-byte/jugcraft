package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.ChristmasTreeCostume;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The star turns with the face. The skirt follows the chest and both cuffs follow actual arm poses. */
final class ChristmasTreeLayer<S extends HumanoidRenderState,M extends HumanoidModel<S>> extends RenderLayer<S,M> {
    private static final String ID="starlight_tree_costume";
    private final ModelPart outfit;
    private ChristmasTreeLayer(RenderLayerParent<S,M> parent,ModelPart outfit) {
        super(parent);
        this.outfit=outfit;
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static void register(){
        // Load once for this renderer rebuild. Every joint is read-only.
        ModelPart[] shared=new ModelPart[1];
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type,renderer,helper,ctx)->{
            if(!(renderer.getModel() instanceof HumanoidModel<?>))return;
            if(shared[0]==null)shared[0]=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(ID));
            helper.register(new ChristmasTreeLayer((RenderLayerParent)renderer,shared[0]));
        });
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector out,int light,S state,float yaw,float pitch){
        if(state.isInvisible || ChristmasTreeCostume.HOOD==null)return;
        var model=getParentModel();
        if(state.headEquipment.is(ChristmasTreeCostume.HOOD))wear("hood",model.head,pose,out,light,state);
        if(state.chestEquipment.is(ChristmasTreeCostume.COAT)){
            wear(state.isPassenger?"seated":"dress",model.body,pose,out,light,state);
            if(!state.isPassenger)wear("skirt",model.body,pose,out,light,state);
            wear("left",model.leftArm,pose,out,light,state);
            wear("right",model.rightArm,pose,out,light,state);
        }
    }
    private void wear(String name,ModelPart joint,PoseStack pose,SubmitNodeCollector out,int light,S state){
        pose.pushPose();
        joint.translateAndRotate(pose);
        if(name.equals("skirt") && state.isCrouching){
            pose.translate(0,.75F,0);
            pose.rotateDegrees(com.mojang.math.Axis.XP,-20);
            pose.scale(1,.61F,1);
            pose.translate(0,-.75F,0);
        }
        out.order(1).submitModelPart(outfit.getChild(name),pose,
                RenderTypes.entityCutout(Jugcraft.id("textures/entity/"+ID+".png")),light,
                LivingEntityRenderer.getOverlayCoords(state,0),null,-1,state.outlineColor);
        pose.popPose();
    }
}
