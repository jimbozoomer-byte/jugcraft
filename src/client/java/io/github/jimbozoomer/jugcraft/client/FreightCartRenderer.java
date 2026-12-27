package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.FreightCart;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;

final class FreightCartRenderer extends EntityRenderer<FreightCart,FreightCartRenderer.State> {
    private final ModelPart model=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("hover_freight_cart"));
    static void register(){EntityRendererRegistry.register(FreightCart.TYPE,FreightCartRenderer::new);}
    private FreightCartRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.73f;}
    static final class State extends EntityRenderState {float yaw;boolean laden;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(FreightCart a,State s,float dt){
        super.extractRenderState(a,s,dt);
        s.yaw=a.getYRot(dt);
        s.laden=a.laden();
    }
    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        var type=RenderTypes.entityCutout(Jugcraft.id("textures/entity/hover_freight_cart.png"));
        var hull=model.getChild("hull");
        hull.getChild("load").visible=s.laden;
        pose.pushPose();
        pose.translate(0,.26+.026*Mth.sin(s.ageInTicks*.095f),0);
        pose.rotate(Axis.YP.rotationDegrees(180-s.yaw));
        pose.scale(-1,-1,1);
        out.order(0).submitModelPart(hull,pose,type,s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,s.outlineColor);
        out.order(1).submitModelPart(model.getChild("lift"),pose,type,LightCoordsUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,null,-1,s.outlineColor);
        pose.popPose();
        super.submit(s,pose,out,camera);
    }
}
