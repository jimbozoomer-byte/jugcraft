package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.magic.RitualSurvey;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Optional, local, five minute guide. Sample only near the pinned site. The draw pass reads
 * one immutable snapshot, never the world, and uses ordinary depth-tested lines. */
final class RitualOutlines {
    private RitualOutlines(){}
    private static final int AMBER=0xffffbd53,RED=0xffff6267,BLUE=0xff74dfff,GREEN=0xff8ee0ab;
    private record Site(RitualSurvey plan,BlockPos centre,boolean alongX,ResourceKey<Level> dimension){}
    private record Mark(BlockPos pos,String label,int colour,boolean held){}
    private record View(List<Mark> marks,String title,String next,int colour){}
    private static Site active;
    private static View view;
    private static int ticks,complete;

    static boolean pinned(){return active!=null;}
    static void clear(){active=null;view=null;ticks=complete=0;}
    static void pin(RitualSurvey plan,RitualSurvey.Result report){
        clear();
        var level=Minecraft.getInstance().level;
        if(level!=null)active=new Site(plan,report.anchor().immutable(),report.alongX(),level.dimension());
    }

    private static void sample(Minecraft mc){
        var site=active;
        if(site==null)return;
        var level=mc.level;
        if(level==null || mc.player==null || !site.dimension.equals(level.dimension()) || ++ticks>6000){
            clear();return;
        }
        if(!site.centre.closerThan(mc.player.blockPosition(),32)){view=null;return;}
        if(ticks%5!=1)return;
        var plan=site.plan;
        var report=plan.check(site.centre,site.alongX,p->level.hasChunkAt(p)?level.getBlockState(p):null);
        var hand=mc.player.getMainHandItem().getItem();
        var marks=new ArrayList<Mark>();
        boolean floor=report.issues().stream().anyMatch(i->i.pos().getY()<site.centre.getY());
        int unknown=0;
        for(var issue:report.issues()){
            var p=issue.pos();
            if(floor && p.getY()>=site.centre.getY())continue;
            if(!level.hasChunkAt(p)){unknown++;continue;}
            var state=level.getBlockState(p);
            char s=issue.symbol();
            String label=issue.reason();
            boolean held=false;
            if(s!='.' && s!='S'){
                var id=plan.material(s);
                var block=net.minecraft.world.level.block.Block.byItem(hand);
                held=block!=Blocks.AIR && plan.matches(s,block.defaultBlockState());
                if(s!='F' || !plan.forge())label=MagicRecipeScreen.name(id);
            }
            marks.add(new Mark(p,label,state.canBeReplaced()?AMBER:RED,held));
        }
        int need=Math.max(0,plan.offerings()-report.stands());
        boolean choices=marks.isEmpty() && unknown==0 && need>0;
        if(choices){
            for(int j=0;j<plan.size();j++)for(int i=0;i<plan.size();i++){
                if(plan.symbol(true,i,j)!='S')continue;
                var p=plan.cell(site.centre,site.alongX,true,i,j);
                if(level.hasChunkAt(p) && level.isEmptyBlock(p))marks.add(new Mark(p,"Choose a free pedestal site",BLUE,false));
            }
        }
        if(marks.isEmpty()){
            view=unknown>0?new View(List.of(),"Move closer to the pattern","Some blocks are outside loaded chunks",AMBER):
                    new View(List.of(),"Pattern matches","Check power, supplies and permissions",GREEN);
            if(unknown==0 && ++complete>=16)clear();
            return;
        }
        complete=0;
        marks.sort(java.util.Comparator.comparing(Mark::held).reversed().thenComparingDouble(m->m.pos.distSqr(mc.player.blockPosition())));
        var next=marks.getFirst();
        String phase=plan.gate()?"Gate":floor?"Floor":"Equipment";
        String title=choices?"Add "+need+" pedestal(s) in blue":phase+"   /   "+marks.size()+" to check";
        view=new View(List.copyOf(marks),title+"   ·   "+next.pos.toShortString(),next.label,next.colour);
    }
    private static boolean visible(Minecraft mc){
        return view!=null && mc.gui.screen()==null && !mc.gui.hud.isHidden() && mc.player!=null &&
                !mc.player.isHolding(io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics.DEBUGGER);
    }
    static void register(){
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->clear());
        ClientTickEvents.END_CLIENT_TICK.register(RitualOutlines::sample);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("ritual_plan"),(g,dt)->{
            var mc=Minecraft.getInstance();
            if(!visible(mc))return;
            var v=view;
            int w=Math.min(236,g.guiWidth()/2),x=g.guiWidth()-w-6;
            g.fill(x,6,x+w,34,0xdc161927);
            g.fill(x,6,x+2,34,v.colour);
            g.text(mc.font,BookArt.fit(mc.font,v.title,w-11),x+6,10,0xfff7ead0,false);
            g.text(mc.font,BookArt.fit(mc.font,v.next,w-11),x+6,22,v.colour,false);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            var mc=Minecraft.getInstance();
            if(!visible(mc) || view.marks.isEmpty())return;
            var marks=view.marks;
            var eye=ctx.levelState().cameraRenderState.pos;
            float scale=mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.lines(),(pose,out)->{
                for(var m:marks)LineOutlines.box(pose,out,Vec3.atCenterOf(m.pos).subtract(eye),
                        m==marks.getFirst()?0xffffffff:m.colour,scale*(m==marks.getFirst()?2.8f:m.held?1.8f:1.1f));
            });
        });
    }
}
