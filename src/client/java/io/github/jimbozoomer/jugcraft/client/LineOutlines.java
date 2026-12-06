package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import io.github.jimbozoomer.jugcraft.machine.ExampleLines.Line;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.*;

/** Local, depth-tested marks. Inspect only the handful of cells in a pinned drawing. */
final class LineOutlines {
    private static final int MATCH=0xff73eda6,EMPTY=0xffffc059,BLOCKED=0xffff616c,UNKNOWN=0xff9ba6b4;
    private static Pin active;
    private LineOutlines() {}
    static void clear() { active=null; }
    static Pin pin() { return active; }
    static void pin(int page,Line line,BlockPos base,Rotation turn) {
        active=new Pin(page,line,base.immutable(),turn,Minecraft.getInstance().level.dimension());
    }
    record Pin(int page,Line line,BlockPos base,Rotation turn,ResourceKey<Level> dimension) {
        BlockPos at(int i) { return line.parts().get(i).at(base,turn); }
        boolean nearby() {
            var mc=Minecraft.getInstance();
            return mc.level!=null && mc.player!=null && dimension.equals(mc.level.dimension())
                    && base.closerThan(mc.player.blockPosition(),48);
        }
        int color(int i) {
            var level=Minecraft.getInstance().level;
            var pos=at(i);
            if(!nearby() || !level.hasChunkAt(pos))return UNKNOWN;
            if(level.isOutsideBuildHeight(pos))return BLOCKED;
            var state=level.getBlockState(pos);
            if(line.parts().get(i).matches(state,turn))return MATCH;
            return state.canBeReplaced()?EMPTY:BLOCKED;
        }
        boolean matches(int i) { return color(i)==MATCH; }
        int next() {
            for(int i=0;i<line.parts().size();i++)if(color(i)!=MATCH)return i;
            return line.parts().size()-1;
        }
    }
    private static boolean show(Minecraft mc) {
        return active!=null && active.nearby() && mc.player.isHolding(FactoryDiagnostics.DEBUGGER)
                && !mc.gui.hud.isHidden() && mc.gui.screen()==null;
    }
    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{clear();SocketPin.set(null);PipeTrail.clear();});
        UseItemCallback.EVENT.register((player,level,hand)->{
            if(!level.isClientSide() || hand!=InteractionHand.MAIN_HAND || player.isSpectator()
                    || !player.getMainHandItem().is(FactoryDiagnostics.DEBUGGER))return InteractionResult.PASS;
            var mc=Minecraft.getInstance();
            if(mc.gui.screen()!=null || mc.hitResult!=null && mc.hitResult.getType()!=HitResult.Type.MISS)return InteractionResult.PASS;
            mc.gui.setScreen(new LinePlans(null));
            return InteractionResult.SUCCESS;
        });
        ItemTooltipCallback.EVENT.register((stack,ctx,flags,lines)->{
            if(!stack.is(FactoryDiagnostics.DEBUGGER))return;
            lines.add(Component.literal("Use in air for build guides and placement outlines").withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Sneak and use on a machine for live readings").withStyle(ChatFormatting.GRAY));
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("line_plan"),(g,dt)->{
            var mc=Minecraft.getInstance();
            var walk=PipeTrail.visible(mc);
            if(walk!=null){walk.hud(mc,g);return;}
            var socket=SocketPin.visible(mc);
            if(socket!=null){socket.hud(mc,g);return;}
            if(!show(mc))return;
            int step=active.next(),count=0;
            for(int i=0;i<active.line.parts().size();i++)if(active.color(i)==MATCH)count++;
            int total=active.line.parts().size(),color=active.color(step);
            var part=active.line.parts().get(step);
            String top=count+" / "+total+"   "+active.line.name();
            String title=count==total?"Check settings and start the line":(step+1)+". "+LinePlans.name(part);
            String hint=count==total?"Use probe in air for the test":
                    active.at(step).toShortString()+"  "+LinePlans.facing(part,active.turn);
            int width=Math.min(240,g.guiWidth()/2+18),x=g.guiWidth()-width-5;
            g.fill(x,6,x+width,45,0xe7101c23);
            g.fill(x,6,x+2,45,color);
            g.item(LinePlans.icon(part),x+6,16);
            g.text(mc.font,top,x+26,10,0xff9fbcc8,false);
            g.text(mc.font,ScreenKit.fit(mc.font,title,width-30),x+26,21,color,false);
            g.text(mc.font,ScreenKit.fit(mc.font,hint,width-30),x+26,32,-1,false);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            var walk=PipeTrail.visible(mc);
            if(walk!=null) {
                var eye=ctx.levelState().cameraRenderState.pos;
                float width=mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.lines(),
                        (pose,out)->walk.draw(pose,out,eye,width));
                return;
            }
            var socket=SocketPin.visible(mc);
            if(socket!=null) {
                var eye=ctx.levelState().cameraRenderState.pos;
                float width=mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
                ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.lines(),
                        (pose,out)->socket.draw(pose,out,eye,width));
                return;
            }
            if(!show(mc))return;
            var pin=active;
            var eye=ctx.levelState().cameraRenderState.pos;
            float scale=mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
            int next=pin.next();
            int[] colors=new int[pin.line.parts().size()];
            for(int i=0;i<colors.length;i++)colors[i]=pin.color(i);
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.lines(),(pose,out)->{
                for(int i=0;i<colors.length;i++) {
                    if(colors[i]==UNKNOWN)continue;
                    Vec3 center=Vec3.atCenterOf(pin.at(i)).subtract(eye);
                    float width=scale*(i==next?2.7f:1.2f);
                    box(pose,out,center,colors[i],width);
                    var part=pin.line.parts().get(i);
                    Direction face=part.front(pin.turn);
                    if(face==null)continue;
                    Vec3 d=new Vec3(face.getStepX(),0,face.getStepZ()),side=new Vec3(-d.z,0,d.x);
                    Vec3 mid=center.add(0,.52,0),tip=mid.add(d.scale(.36));
                    edge(pose,out,mid.subtract(d.scale(.36)),tip,0xff77dfff,width+1);
                    for(int sign:new int[]{-1,1}) {
                        if(!part.shaft())edge(pose,out,tip,tip.subtract(d.scale(.2)).add(side.scale(sign*.17)),0xff77dfff,width+1);
                        if(sign>0||part.shaft()) {
                            Vec3 port=center.add(d.scale(.52*sign));
                            edge(pose,out,port.subtract(side.scale(.22)),port.add(side.scale(.22)),0xff77dfff,width+1);
                        }
                    }
                }
            });
        });
    }
    static void box(PoseStack.Pose pose,VertexConsumer out,Vec3 center,int color,float width) {
        for(int a=0;a<8;a++)for(int bit=1;bit<=4;bit*=2)if((a&bit)==0)
            edge(pose,out,corner(center,a),corner(center,a|bit),color,width);
    }
    private static Vec3 corner(Vec3 c,int n) {
        return c.add((n&1)==0?-.505:.505,(n&2)==0?-.505:.505,(n&4)==0?-.505:.505);
    }
    static void edge(PoseStack.Pose pose,VertexConsumer out,Vec3 a,Vec3 b,int color,float width) {
        Vec3 n=b.subtract(a).normalize();
        point(pose,out,a,n,color,width);
        point(pose,out,b,n,color,width);
    }
    private static void point(PoseStack.Pose p,VertexConsumer out,Vec3 a,Vec3 n,int color,float width) {
        out.addVertex(p,(float)a.x,(float)a.y,(float)a.z).setColor(color)
            .setNormal(p,(float)n.x,(float)n.y,(float)n.z).setLineWidth(width);
    }
}
