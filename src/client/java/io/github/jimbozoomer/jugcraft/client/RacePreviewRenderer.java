package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.jimbozoomer.jugcraft.snowmobile.RaceCourse;
import io.github.jimbozoomer.jugcraft.snowmobile.RacePreview;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Depth-tested outlines keep covered lanes out of sight. Cache static lines between survey edits. */
final class RacePreviewRenderer {
    private record Line(Vec3 a,Vec3 b,int color,float width,AABB bounds) {
        Line(Vec3 a,Vec3 b,int color,float width) { this(a,b,color,width,new AABB(a,b).inflate(96)); }
        void draw(PoseStack.Pose pose,VertexConsumer v,Vec3 camera,float scale) {
            if (!bounds.contains(camera)) return;
            Vec3 n=b.subtract(a).normalize();
            if (n.lengthSqr()==0) return;
            vertex(pose,v,a.subtract(camera),n,width*scale,color);
            vertex(pose,v,b.subtract(camera),n,width*scale,color);
        }
    }
    private record Label(Vec3 at,String text,int color) {}
    private static final int GREEN=0xff55ff96,GOLD=0xffffbd3e,RED=0xffff526e,BLUE=0xff26caff;
    private static final Vec3 LIFT=new Vec3(0,.065,0);
    private static RacePreview active;
    private static List<Line> lines=List.of();
    private static final List<Label> labels=new ArrayList<>();
    private RacePreviewRenderer() {}

    private static void vertex(PoseStack.Pose p,VertexConsumer v,Vec3 at,Vec3 n,float width,int color) {
        v.addVertex(p,(float)at.x,(float)at.y,(float)at.z).setColor(color)
            .setNormal(p,(float)n.x,(float)n.y,(float)n.z).setLineWidth(width);
    }

    private static void edge(Vec3 a,Vec3 b,int color,float width) { lines.add(new Line(a,b,color,width)); }

    private static void rebuild(RacePreview snapshot) {
        lines=new ArrayList<>();labels.clear();
        active=snapshot;
        if (snapshot==null || snapshot.id().isEmpty()) { active=null;return; }
        var c=snapshot.course();
        for (int i=0;i<c.gates().size();i++) {
            var gate=c.gates().get(i);
            boolean last=!c.loop() && i==c.gates().size()-1;
            int color=i==0?GREEN:last?RED:GOLD;
            String name=i==0?(c.loop()?"Start / finish":"Start"):last?"Finish":"Gate";
            Vec3 a=gate.left(),b=gate.right(),up=new Vec3(0,gate.height(),0);
            edge(a.add(LIFT),b.add(LIFT),color,2);
            edge(a.add(up),b.add(up),color,2);
            for (Vec3 end:List.of(a,b)) edge(end.add(0,-RaceCourse.BELOW,0),end.add(up),color,2);
            Vec3 center=gate.middle().add(0,.22,0),f=gate.forward(),tip=center.add(f.scale(1.65));
            edge(center,tip,-1,2);
            for (int sign:new int[]{-1,1}) edge(tip,tip.subtract(f.scale(.65)).add(sign*.45*f.z,0,-sign*.45*f.x),-1,2);
            labels.add(new Label(gate.middle().add(up).add(0,.30,0),(i==0?snapshot.id()+"   /   ":"")+name+" "+(i+1),color));
            if (c.bounded() && i<c.sections() && c.gates().size()>1) {
                var next=c.gates().get(c.next(i));
                for (boolean left:new boolean[]{true,false}) {
                    Vec3 p=left?a:b,q=left?next.left():next.right();
                    edge(p.add(LIFT),q.add(LIFT),BLUE,1.65f);
                    edge(p.add(up),q.add(0,next.height(),0),0x9952bcff,.9f);
                    edge(p.add(0,-RaceCourse.BELOW,0),q.add(0,-RaceCourse.BELOW,0),0x9952bcff,.9f);
                }
            }
        }
        snapshot.left().ifPresent(a->{
            edge(a,a.add(0,1,0),-1,2);
            labels.add(new Label(a.add(0,1.2,0),"Left edge   /   mark right",GREEN));
        });
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RacePreview.TYPE,(v,ctx)->rebuild(v));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->rebuild(null));
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            if (active==null || mc.level==null || !active.course().dimension().equals(mc.level.dimension().identifier().toString())) return;
            var camera=ctx.levelState().cameraRenderState;
            Vec3 eye=camera.pos;
            var pose=ctx.poseStack();
            var out=ctx.submitNodeCollector();
            float scale=mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
            Line aim=active.left().isPresent() && mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK
                ?new Line(active.left().get().add(LIFT),hit.getLocation().add(LIFT),-1,1.5f):null;
            var segments=lines;
            out.submitCustomGeometry(pose,RenderTypes.lines(),(p,v)->{
                for (Line line:segments) line.draw(p,v,eye,scale);
                if (aim!=null) aim.draw(p,v,eye,scale);
            });
            for (Label label:labels) {
                Vec3 d=label.at.subtract(eye);
                if (d.lengthSqr()>64*64) continue;
                float size=(float)Math.clamp(d.length()*.0028,.025,.085);
                var text=Component.literal(label.text).getVisualOrderText();
                pose.pushPose();
                pose.translate(d.x,d.y,d.z);
                pose.rotate(camera.orientation);
                pose.scale(size,-size,size);
                out.submitText(pose,-mc.font.width(text)/2f,-4,text,false,Font.DisplayMode.NORMAL,
                    LightCoordsUtil.FULL_BRIGHT,label.color,0xcc061422,0);
                pose.popPose();
            }
        });
    }
}
