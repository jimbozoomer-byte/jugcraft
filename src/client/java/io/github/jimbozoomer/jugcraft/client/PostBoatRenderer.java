package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.PostBoat;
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

/** Both carriers use the same route interpolation. The letter capsule
 * stays upright while its outer navigation lights rotate. */
final class PostBoatRenderer extends EntityRenderer<PostBoat,PostBoatRenderer.State> {
    private final Identifier skin;
    private final ModelPart root,hull;
    private final boolean flying;

    static void register(){
        EntityRendererRegistry.register(PostBoat.TYPE,c->new PostBoatRenderer(c,false));
        EntityRendererRegistry.register(PostBoat.SAUCER,c->new PostBoatRenderer(c,true));
    }
    private PostBoatRenderer(EntityRendererProvider.Context context,boolean flying){
        super(context);
        this.flying=flying;
        String name=flying ? "post_saucer" : "willow_post_boat";
        skin=Jugcraft.id("textures/entity/"+name+".png");
        root=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name));
        hull=root.getChild("hull");
        shadowRadius=.19f;
    }
    static final class State extends EntityRenderState {float yaw;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(PostBoat boat,State state,float partial){
        super.extractRenderState(boat,state,partial);
        state.yaw=boat.getYRot(partial);
    }
    @Override public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        if(flying)hull.getChild("rim").yRot=.085f*s.ageInTicks;
        else hull.getChild("port").xRot=hull.getChild("starboard").xRot=.28f*s.ageInTicks;
        pose.pushPose();
        pose.translate(0,.22+.018*Mth.sin(s.ageInTicks*.36f),0);
        pose.rotate(Axis.YP.rotationDegrees(180-s.yaw));
        pose.scale(-1,-1,1);
        out.order(0).submitModelPart(root,pose,RenderTypes.entityCutout(skin),
                s.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,0);
        pose.popPose();
        super.submit(s,pose,out,camera);
    }
}
