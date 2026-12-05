package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.train.*;
import java.util.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** North-up survey. The first cell stays on the clicked block while changing radius, heading or hand. */
public final class RailBenderScreen extends Screen {
    private static final int INK=0xfff3ead7,MUTE=0xffbfd4d6,GOLD=0xffffc369,OK=0xff79e4c1,BAD=0xffff8678;
    private final BlockPos first;
    private Direction facing;
    private boolean right,large;
    private int x,y,w,h,side,needed,stock;
    private Button lay;
    private Map<BlockPos,BlockState> shape;
    private final Map<BlockPos,String> blocked=new LinkedHashMap<>();

    public static void register() {
        RailBender.preview=p->Minecraft.getInstance().gui.setScreen(new RailBenderScreen(p));
    }
    public RailBenderScreen(BlockPos first) {
        super(Component.literal("Rail Bender"));
        this.first=first;
        facing=Direction.fromYRot(Minecraft.getInstance().player.getYRot());
    }
    @Override public boolean isPauseScreen() { return false; }
    private Button button(int a,int b,int width,String label,Runnable action) {
        return addRenderableWidget(new BookArt.Tab(a,b,width,19,Component.literal(label),Component.empty(),"",false,true,unused->action.run()));
    }
    private String dir(Direction d) { String s=d.getName(); return Character.toUpperCase(s.charAt(0))+s.substring(1); }
    private Direction exit() { return right?facing.getClockWise():facing.getCounterClockWise(); }
    @Override protected void init() {
        w=Math.min(width-8,440);h=Math.min(height-8,268);x=(width-w)/2;y=(height-h)/2;side=w/2;
        int a=x+side+5,b=y+35,span=w-side-16;
        button(a,b,span,"Start heading   "+dir(facing),()->{facing=facing.getClockWise(); rebuildWidgets();});
        button(a,b+22,span,"Turn   "+(right?"Right":"Left")+"   /   "+dir(exit()),()->{right=!right;rebuildWidgets();});
        button(a,b+44,span,large?"Wide   9 × 9":"Compact   5 × 5",()->{large=!large;rebuildWidgets();});
        button(a,y+h-30,span/3,"Cancel",this::onClose);
        lay=button(a+span/3+3,y+h-30,span-span/3-3,"Lay curve",()->{
            ClientPlayNetworking.send(new RailBender.Lay(first,facing,right,large));onClose();
        });
        shape=RailBender.RAIL.layout(first,facing,right,large);
        survey();
    }
    private void survey() {
        if(minecraft.level==null||minecraft.player==null) {lay.active=false;return;}
        blocked.clear();
        needed=0;
        for(var e:shape.entrySet()) {
            String problem=RailBender.obstruction(minecraft.level,e.getKey(),e.getValue());
            if(!problem.isEmpty())blocked.put(e.getKey(),problem);
            if(minecraft.level.getBlockState(e.getKey())!=e.getValue())needed++;
        }
        stock=RailBender.rails(minecraft.player);
        lay.active=blocked.isEmpty()&&needed>0&&(minecraft.player.isCreative()||stock>=needed);
    }
    @Override public void tick() { if(minecraft.player!=null&&minecraft.player.tickCount%6==0)survey(); }
    private void text(GuiGraphicsExtractor g,String s,int a,int b,int color,int width) {
        g.text(font,BookArt.fit(font,s,width),a,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        g.fill(0,0,width,height,0x83111820);
        g.fill(x,y,x+w,y+h,0xff15202b);g.outline(x,y,w,h,0xffb68f59);
        g.fill(x+1,y+1,x+w-1,y+26,0xff253644);
        text(g,"RAIL BENDER",x+12,y+10,GOLD,side-16);
        int a=x+side+5,span=w-side-16;
        text(g,"Start   "+first.toShortString(),a,y+10,INK,span);
        int size=large?9:5;
        int cell=Math.min(side-21,h-88)/size,box=cell*size;
        int ox=x+(side-box)/2,oz=y+43+(h-88-box)/2;
        int minX=shape.keySet().stream().mapToInt(BlockPos::getX).min().orElseThrow();
        int minZ=shape.keySet().stream().mapToInt(BlockPos::getZ).min().orElseThrow();
        text(g,"N",ox+box/2-3,oz-12,MUTE,12);
        for(int i=0;i<size;i++)for(int j=0;j<size;j++) {
            int u=ox+i*cell,v=oz+j*cell;
            BlockPos p=new BlockPos(minX+i,first.getY(),minZ+j);
            var s=shape.get(p);
            int fill=s==null?0xff1e2d38:blocked.containsKey(p)?0xff813f40:
                    minecraft.level.getBlockState(p)==s?0xff315575:0xff22594f;
            g.fill(u,v,u+cell-1,v+cell-1,fill);
            if(s==null)continue;
            if(mx>=u&&mx<u+cell&&my>=v&&my<v+cell) {
                g.outline(u,v,cell-1,cell-1,INK);
                String note=blocked.getOrDefault(p,minecraft.level.getBlockState(p)==s?"Already laid":"One rail");
                g.setTooltipForNextFrame(font,Component.literal(note+"   "+p.toShortString()),mx,my);
            }
            var ends=TrackPoint.ends(s);
            for(int t=0;t<=2*cell;t++) {
                var at=new TrackPoint(p,ends.a(),ends.b(),t/(2.0*cell));
                Vec3 pt=SweepingRail.sample(s,at,false);
                int cx=ox+(int)Math.round((pt.x-minX)*cell),cz=oz+(int)Math.round((pt.z-minZ)*cell);
                g.fill(cx-1,cz-1,cx+1,cz+1,GOLD);
            }
            if(first.equals(p))g.outline(u,v,cell-1,cell-1,GOLD);
            if(blocked.containsKey(p)) {
                g.fill(u+cell/2-3,v+cell/2-5,u+cell/2+4,v+cell/2+5,0xff672b30);
                text(g,"!",u+cell/2-1,v+cell/2-4,INK,6);
            }
        }
        text(g,"Gold rim marks the start",x+11,y+h-35,GOLD,side-14);
        text(g,"Add straight rails at both ends",x+11,y+h-21,MUTE,side-14);
        g.item(Items.RAIL.getDefaultInstance(),a,y+105);
        text(g,needed+" rails   /   "+(minecraft.player.isCreative()?"Creative":stock+" held"),a+20,y+109,INK,span-20);
        String status=blocked.isEmpty()?(needed==0?"Already complete":lay.active?"Track bed ready":"Bring more rails"):blocked.size()+" blocked";
        text(g,status,a,y+129,lay.active?OK:BAD,span);
        String note=blocked.isEmpty()?"Allow space on both sides for long cars. Land permissions are checked when laying track.":
                blocked.values().iterator().next()+" at "+blocked.keySet().iterator().next().toShortString()+". Hover each ! for details.";
        int line=y+143;
        for(var t:font.split(Component.literal(note),span)) {
            if(line+9>y+h-34)break;
            g.text(font,t,a,line,MUTE,false);line+=11;
        }
    }
}
