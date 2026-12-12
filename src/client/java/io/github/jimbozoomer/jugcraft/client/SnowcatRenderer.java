package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.snowmobile.*;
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

/** Rigid cabin with independently driven belts. Travel and axle dimensions are in model pixels. */
final class SnowcatRenderer extends EntityRenderer<Snowcat,SnowcatRenderer.State> {
    private static final float R=7.35F;
    private final boolean coach;
    private final ModelPart root;
    private final RenderType solid,glass,glow;

    static void register() {
        EntityRendererRegistry.register(SnowVehicles.CREW,c->new SnowcatRenderer(c,false));
        EntityRendererRegistry.register(SnowVehicles.COACH,c->new SnowcatRenderer(c,true));
    }
    private SnowcatRenderer(EntityRendererProvider.Context c,boolean coach){
        super(c);
        this.coach=coach;
        String name=coach?"expedition_snowcoach":"crew_snowcat";
        root=RecoveredWildlifeModel.bake(RecoveredWildlifeModel.read(name));
        var texture=Jugcraft.id("textures/entity/"+name+".png");
        solid=RenderTypes.entityCutout(texture);
        glass=RenderTypes.entityTranslucent(texture);
        glow=RenderTypes.entityTranslucentEmissive(texture);
        shadowRadius=1.8F;
    }
    static final class State extends EntityRenderState {
        float yaw,steer;
        double left,right;
        boolean braking;
    }
    @Override public State createRenderState(){return new State();}
    @Override protected AABB getBoundingBoxForCulling(Snowcat v,float partial){return v.getBoundingBox().inflate(.35);}
    @Override public void extractRenderState(Snowcat v,State s,float partial){
        super.extractRenderState(v,s,partial);
        s.yaw=v.getYRot(partial);s.steer=v.steering(partial);s.braking=v.braking();
        s.left=v.tread(true,partial);s.right=v.tread(false,partial);
    }
    private void part(PoseStack p,SubmitNodeCollector out,State s,String name,int light,boolean translucent){
        out.order(translucent?1:0).submitModelPart(root.getChild(name),p,translucent?glass:(name.equals("lights")||name.equals("beacon")||name.equals("brakes"))?glow:solid,light,
                OverlayTexture.NO_OVERLAY,null,-1,s.outlineColor);
    }
    private void pivot(PoseStack p,SubmitNodeCollector out,State s,String name,int light,Axis axis,float radians){
        var part=root.getChild(name);
        p.pushPose();
        p.translate(part.x/16,part.y/16,part.z/16);
        p.rotate(axis.rotation(radians));
        p.translate(-part.x/16,-part.y/16,-part.z/16);
        part(p,out,s,name,light,false);
        p.popPose();
    }
    @Override public void submit(State s,PoseStack p,SubmitNodeCollector out,CameraRenderState camera){
        super.submit(s,p,out,camera);
        p.pushPose();
        p.rotate(Axis.YP.rotationDegrees(-s.yaw));
        p.scale(1,-1,-1);
        int light=s.lightCoords,bright=LightCoordsUtil.FULL_BRIGHT;
        int cabin=LightCoordsUtil.pack(Math.max(11,LightCoordsUtil.block(light)),LightCoordsUtil.sky(light));
        part(p,out,s,"body",light,false);
        part(p,out,s,"rim",light,false);
        part(p,out,s,"inside",cabin,false);
        part(p,out,s,"lights",bright,false);
        if(s.braking)part(p,out,s,"brakes",bright,false);
        pivot(p,out,s,"steering",cabin,Axis.ZP,-s.steer*.55F);
        if(!coach)pivot(p,out,s,"beacon",bright,Axis.YP,ConcordanceClientOptions.reducedMotion()?0:s.ageInTicks*.2F);
        belt(p,out,s,1,s.left);
        belt(p,out,s,-1,s.right);
        part(p,out,s,"windows",light,true);
        part(p,out,s,"wind",light,true);
        p.popPose();
    }

    private void rolling(PoseStack p,SubmitNodeCollector out,State s,String name,float x,float y,float z,float angle){
        p.pushPose();
        p.translate(x/16,y/16,z/16);
        p.rotate(Axis.XP.rotation(angle));
        part(p,out,s,name,s.lightCoords,false);
        p.popPose();
    }

    private void belt(PoseStack p,SubmitNodeCollector out,State s,int side,double travel){
        float front=coach?-34:-31,rear=coach?49:31,span=rear-front;
        int wheels=coach?7:6;
        for(int i=0;i<wheels;i++)rolling(p,out,s,"wheel",side*(coach?24:26),-8,front+span*i/(wheels-1),
                (float)((travel/6)%(2*Math.PI)));
        // A constant pitch around two straight runs and two half circles avoids popping at the seam.
        float arc=Mth.PI*R,loop=2*(span+arc);
        int count=Math.round(loop/4.4F);
        float pitch=loop/count,phase=(float)((travel%pitch+pitch)%pitch);
        for(int i=0;i<count;i++){
            float d=i*pitch+phase,angle,y,z;
            if(d<span){angle=0;y=-8-R;z=rear-d;}
            else if(d<span+arc){
                angle=(d-span)/R;y=-8-R*Mth.cos(angle);z=front-R*Mth.sin(angle);
            }else if(d<2*span+arc){
                angle=Mth.PI;y=-8+R;z=front+d-span-arc;
            }else{
                angle=Mth.PI+(d-2*span-arc)/R;y=-8-R*Mth.cos(angle);z=rear-R*Mth.sin(angle);
            }
            rolling(p,out,s,"shoe",side*18,y,z,angle);
        }
    }
}
