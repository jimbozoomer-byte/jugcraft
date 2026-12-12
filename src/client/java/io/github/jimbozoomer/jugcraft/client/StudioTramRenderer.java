package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.StudioTram;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;

final class StudioTramRenderer extends EntityRenderer<StudioTram,EntityRenderState> {
    static void register(){EntityRendererRegistry.register(StudioTram.TYPE,StudioTramRenderer::new);}
    private final ModelPart model=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("studio_tram"));
    private StudioTramRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.9f;}
    @Override public EntityRenderState createRenderState(){return new EntityRenderState();}
    @Override public void submit(EntityRenderState s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        super.submit(s,pose,out,camera);
        var type=RenderTypes.entityCutout(Jugcraft.id("textures/entity/studio_tram.png"));
        pose.pushPose();
        pose.scale(1,-1,-1);
        out.order(0).submitModelPart(model.getChild("body"),pose,type,s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,s.outlineColor);
        out.order(1).submitModelPart(model.getChild("lamps"),pose,type,LightCoordsUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,null,-1,s.outlineColor);
        pose.popPose();
    }
}
