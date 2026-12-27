package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.MirrorBeetle;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A pair of rigid mirrored covers open above faster, thin flight wings.
 * Reed pollen gathers on the legs. A glass fig hangs below on the way home. */
final class MirrorBeetleRenderer extends EntityRenderer<MirrorBeetle,MirrorBeetleRenderer.State> {
    private static final Identifier SKIN=Jugcraft.id("textures/entity/mirror_beetle.png");
    private final ModelPart root=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("mirror_beetle"));
    private final ModelPart beetle=root.getChild("thorax");

    static void register(){EntityRendererRegistry.register(MirrorBeetle.TYPE,MirrorBeetleRenderer::new);}
    private MirrorBeetleRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.2f;}
    static final class State extends EntityRenderState {float yaw; int cargo;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(MirrorBeetle beetle,State s,float partial){
        super.extractRenderState(beetle,s,partial);
        s.yaw=beetle.getYRot(partial);
        s.cargo=beetle.cargo();
    }

    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        float t=s.ageInTicks;
        float bob=Mth.sin(t*.25f);
        beetle.xRot=.09f*bob;
        beetle.zRot=.07f*Mth.sin(t*.18f);
        beetle.getChild("fruit").visible=s.cargo==2;
        for(int side:new int[]{-1,1}){
            String k=side<0 ? "right" : "left";
            var cover=beetle.getChild(k+"_mirror");
            cover.zRot=-side*(.91f+.09f*bob);
            cover.yRot=side*.36f;
            var wing=beetle.getChild(k+"_silk");
            wing.zRot=-side*(.12f+.48f*Mth.sin(t*1.2f));
            var legs=beetle.getChild(k+"_legs");
            legs.zRot=side*(s.cargo==2 ? .42f : -.21f);
            legs.xRot=.13f*bob;
            legs.getChild("pollen").visible=s.cargo==1;
        }
        pose.pushPose();
        pose.translate(0,.23+.045*bob,0);
        pose.rotate(Axis.YP.rotationDegrees(180-s.yaw));
        pose.scale(-1,-1,1);
        out.order(0).submitModelPart(root,pose,RenderTypes.entityCutout(SKIN),
                s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,0);
        pose.popPose();
        super.submit(s,pose,out,camera);
    }
}
