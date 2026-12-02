package io.github.jimbozoomer.jugcraft.client;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/** The physical dial, warning lamp and glass lenses follow the exact baked bone transforms. */
final class SnowInstruments {
    private static final Identifier ATLAS=Jugcraft.id("textures/entity/winter_vehicle_instruments.png");
    private static final int WHITE=0xFFFFFFFF;

    // 20 ticks per second, one block per metre, 3.6 km/h per m/s.
    static float kilometresPerHour(double blocksPerTick) {
        return (float)(Math.abs(blocksPerTick)*72);
    }

    static void register(RenderPassInfo<SnowVehicleRenderer.State> info,Identifier texture) {
        var state=info.renderState();
        if(!info.willRender() || state.isInvisible) return;
        // A five-pixel dashboard is smaller than a pixel at a distance. The lights remain visible.
        if(state.distanceToCameraSq<24*24)
            info.model().getBone("instruments").ifPresent(bone->info.addPerBoneRender(bone,SnowInstruments::drawDial));
        if(!state.powered) return;
        litLens(info,texture,"headlight_glass",state.bike?0xFFFFE8B7:0xFFF2FAFF);
        litLens(info,texture,"taillight_glass",state.braking?WHITE:0xFFC56860);
        if(state.braking) litLens(info,texture,"brake_filaments",0xFFFF8E72);
    }

    private static void litLens(RenderPassInfo<SnowVehicleRenderer.State> info,Identifier texture,String name,int colour) {
        info.model().getBone(name).filter(CuboidGeoBone.class::isInstance).ifPresent(bone->
                info.addPerBoneRender(bone,(pass,part,tasks)->tasks.submitCustomGeometry(pass.poseStack(),
                        RenderTypes.entityTranslucentEmissive(texture),(frame,buffer)->{
                            var local=new PoseStack();
                            local.last().set(frame);
                            part.translateAwayFromPivotPoint(local);
                            for(var cube:((CuboidGeoBone)part).cubes) {
                                local.pushPose();
                                cube.render(local,buffer,LightCoordsUtil.FULL_BRIGHT,pass.packedOverlay(),colour);
                                local.popPose();
                            }
                        })));
    }

    private static void drawDial(RenderPassInfo<SnowVehicleRenderer.State> pass,GeoBone bone,SubmitNodeCollector tasks) {
        var s=pass.renderState();
        boolean bike=s.bike, powered=s.powered, reverse=s.speed<-.012F;
        float speed=s.kmh;
        float jitter=bike && powered ? (float)Math.sin(s.time*1.72F)*(1.0F+Math.min(1.4F,speed/30)) : 0;
        double angle=Math.toRadians(-130+Math.clamp(speed,0F,60F)*260/60+jitter);
        int overlay=pass.packedOverlay();
        int light=powered?LightCoordsUtil.FULL_BRIGHT:pass.packedLight();
        var pose=pass.poseStack();
        pose.pushPose();
        pose.scale(1F/16,1F/16,1F/16);
        // The solid dial first writes depth. Transparent sort-by-centre can otherwise put an off-centre
        // needle behind its own face at some steering angles, even though the needle sits above it.
        tasks.submitCustomGeometry(pose,RenderTypes.entityCutout(ATLAS),
                (frame,buffer)->{
                    var panel=new Panel(frame,buffer,light,overlay);
                    float cx=bike?0:-1.20F;
                    float radius=bike?2.12F:1.76F;
                    int face=bike?0:96;
                    panel.sprite(cx-radius,-radius,cx+radius,radius,.59F,face,0,face+96,96);
                    if(!bike) {
                        int gearRow=reverse && powered?28:0;
                        panel.sprite(.98F,.32F,2.66F,1.57F,.59F,194,gearRow,226,gearRow+24);
                        if(powered) {
                            int whole=Math.min(99,Math.round(speed));
                            panel.digit(1.08F,whole/10);
                            panel.digit(1.94F,whole%10);
                        }
                    }
                });
        tasks.order(1).submitCustomGeometry(pose,powered?RenderTypes.entityTranslucentEmissive(ATLAS):RenderTypes.entityCutout(ATLAS),
                (frame,buffer)->new Panel(frame,buffer,light,overlay)
                        .needle(bike?0:-1.20F,bike?2.12F:1.76F,angle,bike?0xFFFFB555:0xFFFF6047));
        pose.popPose();
    }

    private record Panel(PoseStack.Pose frame,VertexConsumer buffer,int light,int overlay) {
        void sprite(float x0,float y0,float x1,float y1,float z,int u0,int v0,int u1,int v1) {
            vertex(x0,y0,z,u0,v1,WHITE); vertex(x1,y0,z,u1,v1,WHITE);
            vertex(x1,y1,z,u1,v0,WHITE); vertex(x0,y1,z,u0,v0,WHITE);
        }

        void digit(float left,int number) {
            int u=2+number*10;
            sprite(left,-.96F,left+.70F,.20F,.59F,u,105,u+6,115);
        }

        void needle(float cx,float radius,double angle,int colour) {
            float dx=(float)Math.sin(angle),dy=(float)Math.cos(angle);
            float width=radius*.075F,tail=-radius*.17F,tip=radius*.76F;
            vertex(cx+dx*tail-dy*width,dy*tail+dx*width,.62F,240,12,colour);
            vertex(cx+dx*tail+dy*width,dy*tail-dx*width,.62F,240,12,colour);
            vertex(cx+dx*tip+dy*.026F,dy*tip-dx*.026F,.62F,240,12,colour);
            vertex(cx+dx*tip-dy*.026F,dy*tip+dx*.026F,.62F,240,12,colour);
        }

        void vertex(float x,float y,float z,int u,int v,int colour) {
            buffer.addVertex(frame,x,y,z).setColor(colour).setUv(u/256F,v/128F)
                    .setOverlay(overlay).setLight(light).setNormal(frame,0,0,1);
        }
    }
}
