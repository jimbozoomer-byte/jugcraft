package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.*;
import net.minecraft.world.phys.AABB;

/** The cabin stays open inside, including in first person. Only the glass needs a sorted pass. */
final class LanderRenderer extends EntityRenderer<Lander,LanderRenderer.State> {
    private final ModelPart model=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("wayfarer_lander"));
    private static final net.minecraft.resources.Identifier SKIN=Jugcraft.id("textures/entity/wayfarer_lander.png");
    private final RenderType solid=RenderTypes.entityCutout(SKIN), glass=RenderTypes.entityTranslucent(SKIN);
    private final ModelPart[] gear=new ModelPart[8];

    static void register() { EntityRendererRegistry.register(Spaceflight.LANDER,LanderRenderer::new); }

    private LanderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius=1.62f;
        for (int i=0;i<4;i++) {
            gear[i]=model.getChild("foot"+i);
            gear[i+4]=model.getChild("strut"+i);
        }
    }

    static final class State extends EntityRenderState {
        float yaw;
        int thrust;
    }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(Lander ship,float partial) {
        return ship.getBoundingBox().inflate(.85,2,.85);
    }
    @Override public void extractRenderState(Lander ship,State state,float partial) {
        super.extractRenderState(ship,state,partial);
        state.yaw=ship.getYRot(partial);
        state.thrust=ship.thrust();
    }

    private void draw(PoseStack pose,SubmitNodeCollector out,State state,ModelPart part,int light,RenderType type) {
        out.order(type==glass ? 1 : 0).submitModelPart(part,pose,type,light,
                OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);
    }

    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera) {
        super.submit(s,pose,out,camera);
        pose.pushPose();
        pose.rotate(Axis.YP.rotationDegrees(-s.yaw));
        pose.scale(1,-1,-1);
        int light=s.lightCoords, bright=LightCoordsUtil.FULL_BRIGHT;
        int inside=LightCoordsUtil.pack(Math.max(10,LightCoordsUtil.block(light)),LightCoordsUtil.sky(light));
        draw(pose,out,s,model.getChild("hull"),light,solid);
        draw(pose,out,s,model.getChild("cabin"),inside,solid);
        draw(pose,out,s,model.getChild("lamps"),bright,solid);
        for (ModelPart part : gear) draw(pose,out,s,part,light,solid);
        if (s.thrust>0) {
            pose.pushPose();
            float pulse=ConcordanceClientOptions.reducedMotion() ? 0 : .08f*Mth.sin(s.ageInTicks*1.4f);
            pose.translate(0,-3f/16,0);
            pose.scale(1,(s.thrust==2 ? 1.85f : .78f)+pulse,1);
            pose.translate(0,3f/16,0);
            draw(pose,out,s,model.getChild("flame"),bright,solid);
            pose.popPose();
        }
        draw(pose,out,s,model.getChild("windows"),light,glass);
        pose.popPose();
    }
}
