package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.Silverbee;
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

/** Four independently hinged wings. Pollen appears on the wing tips and
 * in the two hind baskets only after the worker reaches flowering clover. */
final class SilverbeeRenderer extends EntityRenderer<Silverbee,SilverbeeRenderer.State> {
    private static final Identifier EMPTY=Jugcraft.id("textures/entity/silverbee.png");
    private static final Identifier POLLEN=Jugcraft.id("textures/entity/silverbee_pollen.png");
    private final ModelPart root=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read("silverbee"));
    private final ModelPart bee=root.getChild("thorax");

    static void register(){EntityRendererRegistry.register(Silverbee.TYPE,SilverbeeRenderer::new);}
    private SilverbeeRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.16f;}
    static final class State extends EntityRenderState {float yaw; boolean dusted;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Silverbee bee,State s,float partial){
        super.extractRenderState(bee,s,partial);
        s.yaw=bee.getYRot(partial);
        s.dusted=bee.dusted();
    }

    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        root.getAllParts().forEach(ModelPart::resetPose);
        float t=s.ageInTicks,hover=Mth.sin(t*.23f);
        bee.y=.42f*hover;
        bee.xRot=.10f*hover;
        bee.getChild("head").xRot=.11f-.08f*hover;
        bee.getChild("tail").xRot=-.20f+.08f*Mth.sin(t*.23f-.4f);
        for(int side=-1;side<=1;side+=2){
            String name=side<0 ? "right" : "left";
            bee.getChild(name+"_fore").zRot=-side*(.35f+.72f*Mth.sin(t*1.36f));
            bee.getChild(name+"_hind").zRot=-side*(.26f+.59f*Mth.sin(t*1.36f-.48f));
            var legs=bee.getChild(name+"_legs");
            legs.xRot=.22f+.11f*hover;
            legs.getChild("basket").visible=s.dusted;
        }
        pose.pushPose();
        pose.translate(0,.26,0);
        pose.rotate(Axis.YP.rotationDegrees(180-s.yaw));
        pose.scale(-.87f,-.87f,.87f);
        out.order(0).submitModelPart(root,pose,RenderTypes.entityCutout(s.dusted ? POLLEN : EMPTY),
                s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,0);
        pose.popPose();
        super.submit(s,pose,out,camera);
    }
}
