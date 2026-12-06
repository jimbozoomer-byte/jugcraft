package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.vertex.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** A depth-tested copy of a single reading. No subscriptions and no world requests.
 * Discard on leaving the level, a changed path or expiry. A fresh scan updates the pin. */
final class PipeTrail {
    private static PipeTrail active;
    private final Level level;
    final Report report;
    final End end;
    private final List<BlockPos> path=new ArrayList<>();
    private final List<Block> blocks=new ArrayList<>();

    private PipeTrail(Level level,Report report,End end) {
        this.level=level;
        this.report=report;
        this.end=end;
        var pos=report.start();
        path.add(pos);
        for(var d:end.steps()){pos=pos.offset(d);path.add(pos);}
        for(var cell:path)blocks.add(level.hasChunkAt(cell)?level.getBlockState(cell).getBlock():null);
    }
    static void pin(Level l,Report r,End e) {if(!e.steps().isEmpty())active=new PipeTrail(l,r,e);}
    static void clear(){active=null;}
    static PipeTrail get(){return active;}
    static boolean marked(Report r,End e){return active!=null && active.report==r && active.end.equals(e);}
    static int color(State state){return switch(state){case SPACE->0xff85edaf;case STOP->0xffff9370;case CHECK->0xffffcc79;};}
    static String status(State state){return switch(state){case SPACE->"Space";case STOP->"Blocked";case CHECK->"Check";};}
    static long age(Level l,Report r){return Math.max(0,(l.getGameTime()-r.time())/20);}
    static PipeTrail visible(Minecraft mc) {
        var a=active;
        if(a==null)return null;
        if(mc.level==null || a.level!=mc.level || age(mc.level,a.report)>=600){clear();return null;}
        if(mc.player==null || mc.gui.hud.isHidden() || mc.gui.screen()!=null || !mc.player.isHolding(FactoryDiagnostics.DEBUGGER))return null;
        boolean nearby=false;
        for(int i=0;i<a.path.size();i++){
            var p=a.path.get(i);
            if(!mc.level.hasChunkAt(p))return null;
            if(mc.level.getBlockState(p).getBlock()!=a.blocks.get(i)){clear();return null;}
            nearby|=p.closerToCenterThan(mc.player.position(),48);
        }
        return nearby?a:null;
    }
    String target(){return path.getLast().toShortString();}
    void hud(Minecraft mc,GuiGraphicsExtractor g) {
        int w=Math.min(239,g.guiWidth()/2+30),x=g.guiWidth()-w-5,c=color(end.state());
        var detail=mc.font.split(net.minecraft.network.chat.Component.literal(end.detail()),w-12);
        int count=Math.min(4,detail.size()),bottom=55+11*count;
        g.fill(x,6,x+w,bottom,0xee101c23);
        g.fill(x,6,x+2,bottom,c);
        String[] lines={status(end.state())+" when checked   /   "+age(level,report)+"s ago",end.name(),target()};
        for(int i=0;i<lines.length;i++)g.text(mc.font,ScreenKit.fit(mc.font,lines[i],w-12),x+6,11+11*i,i==0?c:-1,false);
        for(int i=0;i<count;i++)g.text(mc.font,detail.get(i),x+6,44+11*i,-1,false);
        g.text(mc.font,ScreenKit.fit(mc.font,"Use probe in air to clear route",w-12),x+6,bottom-11,0xffb4cbcc,false);
    }

    void draw(PoseStack.Pose pose,VertexConsumer out,Vec3 eye,float width) {
        for(int i=0;i<path.size();i++){
            Vec3 center=Vec3.atCenterOf(path.get(i)).subtract(eye);
            boolean last=i==path.size()-1;
            int color=last?color(end.state()):0xff79cffa;
            // Four arrows travel just outside the pipe. End frames sit
            // outside the full cube, so a buried run never draws through the wall.
            Vec3 delta=last?new Vec3(1,0,0):Vec3.atLowerCornerOf(end.steps().get(i));
            Vec3 n=delta.normalize();
            Vec3 up=Math.abs(n.y)>.95?new Vec3(0,0,1):new Vec3(0,1,0);
            Vec3 u=n.cross(up).cross(n).normalize();
            Vec3 v=n.cross(u);
            if(last || i==0){
                for(Vec3 axis:List.of(n,u,v)){
                    Vec3 b=axis==n?u:v==axis?n:v, c=axis.cross(b);
                    for(int a:new int[]{-1,1})for(int e:new int[]{-1,1}){
                        Vec3 k=center.add(b.scale(.514*a)).add(c.scale(.514*e));
                        LineOutlines.edge(pose,out,k.subtract(axis.scale(.514)),k.add(axis.scale(.514)),color,width+1);
                    }
                }
            }
            if(last)break;
            if(delta.lengthSqr()>1) {
                // Put arrows on the belt itself. Only the endpoints are inspected.
                int count=(int)Math.ceil(delta.length());
                for(int k=0;k<count;k++) {
                    Vec3 tip=center.add(delta.scale((k+.75)/count)).add(u.scale(.38));
                    Vec3 base=tip.subtract(n.scale(.24));
                    LineOutlines.edge(pose,out,tip,base.add(v.scale(.14)),color,width+1);
                    LineOutlines.edge(pose,out,tip,base.subtract(v.scale(.14)),color,width+1);
                    LineOutlines.edge(pose,out,tip,tip.subtract(n.scale(.5)),color,width+1);
                }
                continue;
            }
            for(Vec3 side:List.of(u,u.scale(-1),v,v.scale(-1))){
                Vec3 tip=center.add(side.scale(.52)).add(n.scale(.21)), across=n.cross(side).scale(.14);
                Vec3 base=tip.subtract(n.scale(.22));
                LineOutlines.edge(pose,out,tip,base.add(across),color,width+1);
                LineOutlines.edge(pose,out,tip,base.subtract(across),color,width+1);
                LineOutlines.edge(pose,out,tip,tip.subtract(n.scale(.5)),color,width+1);
            }
        }
    }
}
