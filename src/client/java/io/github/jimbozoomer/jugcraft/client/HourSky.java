package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/** Thirteen quads, anchored to the hall. Everything stays behind the physical courts.
 * No camera effect, screen capture, shader dependency or continuously loaded scenery chunks. */
final class HourSky {
    private static Identifier image(String name) { return Jugcraft.id("textures/misc/thirteenth/"+name+".png"); }
    private static final Identifier CITY=image("horizon"), POLE=image("vault"), HANDS=image("hands");
    private static final Identifier[] DIALS={image("dial_0"),image("dial_1"),image("dial_2")};

    private static final Identifier[] EYE=java.util.stream.IntStream.range(0,8)
            .mapToObj(i->image("witness_"+i)).toArray(Identifier[]::new);

    static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            if (mc.level==null || !mc.level.dimension().equals(Clockwork.REALM)) return;
            var eye=ctx.levelState().cameraRenderState.pos;
            if (!Hours.below(eye)) return;
            float angle=ConcordanceClientOptions.reducedMotion()?0:(mc.level.getGameTime()%4800)*.075F;
            var pose=ctx.poseStack();
            pose.pushPose();
            pose.translate(208.5-eye.x,72.5-eye.y,16.5-eye.z);
            for (int i=0;i<6;i++) {
                pose.pushPose();
                if (i<4) pose.rotate(Axis.YP.rotationDegrees(i*90));
                else pose.rotate(Axis.XP.rotationDegrees(i==4?90:-90));
                pose.translate(0,0,-49);
                ctx.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.entityTranslucentEmissive(i<4?CITY:POLE),
                        (p,v)->quad(p,v,49.03F));
                pose.popPose();
            }
            // Seen looking south, west is on the right.
            int mask=mc.player==null?0:Hours.score(mc.player).solved();
            pose.pushPose();
            pose.rotate(Axis.YP.rotationDegrees(180));
            pose.translate(0,11,-30);
            ctx.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.entityCutout(EYE[mask]),
                    (p,v)->quad(p,v,10));
            pose.popPose();
            for (var court:HourKeeper.Court.values()) {
                pose.pushPose();
                int i=court.ordinal();
                pose.rotate(Axis.YP.rotationDegrees(i==0?90:i==1?-90:0));
                pose.translate(0,0,-31.65);
                ctx.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.entityCutout(DIALS[i]),
                        (p,v)->quad(p,v,13.2F));
                pose.translate(0,0,.07);
                pose.rotate(Axis.ZP.rotationDegrees(i==1?-angle:angle));
                ctx.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.entityCutout(HANDS),
                        (p,v)->quad(p,v,13.2F));
                pose.popPose();
            }
            pose.popPose();
        });
    }

    private static void quad(PoseStack.Pose p,VertexConsumer v,float r) {
        vertex(p,v,-r,-r,0,1);
        vertex(p,v,r,-r,1,1);
        vertex(p,v,r,r,1,0);
        vertex(p,v,-r,r,0,0);
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer v,float x,float y,float u,float w) {
        v.addVertex(p,x,y,0).setColor(0xffffffff).setUv(u,w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p,0,0,1);
    }
}
