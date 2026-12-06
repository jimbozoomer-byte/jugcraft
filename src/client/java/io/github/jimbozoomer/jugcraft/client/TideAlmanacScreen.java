package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.Tides;
import io.github.jimbozoomer.jugcraft.agriculture.Tideworks;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The server reports a site and buffer snapshot. The public lunar clock drives the plot even while reading. */
public final class TideAlmanacScreen extends Screen {
    private static final int INK=0xff132330, SEA=0xff183746, SKY=0xff70dad9, GOLD=0xffffcf73,
            WHITE=0xfffff3dc, MUTED=0xffb5cad0, GRID=0xff345461;
    private final Tideworks.Report report;
    private int x,y,w,h,offset;
    private long plotted=Long.MIN_VALUE;
    private int[] water,energy;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Tideworks.Report.TYPE,(report,ctx)->{
            if (ctx.client().level!=null) ctx.client().gui.setScreen(new TideAlmanacScreen(report));
        });
    }
    private TideAlmanacScreen(Tideworks.Report report) {
        super(Component.literal("Harbor Tide Almanac"));
        this.report=report;
    }
    @Override public boolean isPauseScreen() { return false; }
    private void tab(int left,int size,String label,Runnable action) {
        addRenderableWidget(new BookArt.Tab(x+left,y+h-27,size,18,Component.literal(label),
                Component.empty(),"",false,true,b->action.run()));
    }
    @Override protected void init() {
        w=Math.min(406,width-10);
        h=Math.min(274,height-10);
        x=(width-w)/2;
        y=(height-h)/2;
        plotted=Long.MIN_VALUE;
        tab(10,56,"< Day",()->offset=Math.floorMod(offset-1,8));
        tab(69,54,"Today",()->offset=0);
        tab(126,56,"Day >",()->offset=(offset+1)%8);
        tab(w-72,62,"Close",this::onClose);
    }
    private void text(GuiGraphicsExtractor g,String s,int left,int top,int color,int limit) {
        g.text(font,BookArt.fit(font,s,limit),x+left,y+top,color,false);
    }
    private void right(GuiGraphicsExtractor g,String s,int top,int color) {
        text(g,s,w-12-font.width(s),top,color,w-24);
    }
    private static String turn(long t,boolean high) {
        long next=Tides.next(t,high);
        return (high ? "High " : "Low ")+Tides.clock(next)+(Math.floorDiv(next,Tides.DAY)>Math.floorDiv(t,Tides.DAY)?" +1":"");
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xa309121c);
        g.fill(x,y,x+w,y+h,INK);
        g.outline(x+2,y+2,w-4,h-4,0xffac8252);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (minecraft.level==null) return;
        long now=Sky.time(minecraft.level);
        long today=now-Math.floorMod(now,Tides.DAY);
        long start=today+offset*Tides.DAY;
        boolean coast=report.coast();
        BookArt.icon(g,"jugcraft:tidal_gauge",x+9,y+7);
        text(g,"Harbor Tide Almanac",30,11,GOLD,w-115);
        right(g,coast?"Coast  ×1.5":"Inland",11,MUTED);
        text(g,Tides.clock(now)+"   "+Tides.stage(now),12,30,SKY,w/2);
        right(g,turn(now,true)+"   "+turn(now,false),30,WHITE);
        text(g,"Now   "+Tides.output(now,coast)+" JE/t potential",12,44,GOLD,w-24);
        String status=report.energy()<0 ? report.status() : report.status()+"   /   "+report.energy()+" JE";
        text(g,status,12,57,WHITE,w-24);
        text(g,report.energy()<0 ? "Forecast assumes a working intake here." : "Station reading at opening. Reopen to refresh.",12,68,MUTED,w-24);
        g.fill(x+10,y+81,x+w-10,y+82,GRID);
        text(g,(offset==0?"Today":"Day +"+offset)+"   /   "+Tides.moon(start),12,88,WHITE,w-130);
        right(g,"Peak "+Tides.peak(start,coast)+" JE/t",88,GOLD);
        int left=x+13,n=w-26,top=y+103,bottom=y+h-60,span=bottom-top-3;
        if (plotted!=start) {
            water=new int[n]; energy=new int[n];
            for(int i=0;i<n;i++) {
                long t=start+i*Tides.DAY/n;
                water[i]=bottom-1-Tides.height(t)*span/15;
                energy[i]=bottom-1-Tides.output(t,coast)*span/(coast?72:48);
            }
            plotted=start;
        }
        g.fill(left,top,left+n,bottom,SEA);
        for(int i=0;i<n;i++) {
            g.fill(left+i,water[i],left+i+1,bottom,0xff235467);
            if(i>0) g.fill(left+i,Math.min(water[i],water[i-1]),left+i+1,Math.max(water[i],water[i-1])+1,SKY);
            g.fill(left+i,Math.min(energy[i],energy[Math.max(0,i-1)]),left+i+1,
                    Math.max(energy[i],energy[Math.max(0,i-1)])+2,GOLD);
        }
        for(int i=0;i<4;i++) {
            int dx=i*n/4;
            g.fill(left+dx,top,left+dx+1,bottom,0x5082adbb);
            text(g,Tides.clock(start+i*6000L),13+dx,h-56,MUTED,n/4);
        }
        boolean hover=mx>=left && mx<left+n && my>=top && my<bottom;
        int mark=hover ? mx-left : (int)((now-today)*n/Tides.DAY);
        if (hover || offset==0) g.fill(left+mark,top,left+mark+1,bottom,WHITE);
        long point=start+mark*Tides.DAY/n;
        text(g,hover ? Tides.clock(point)+"   "+Tides.stage(point)+"   "+Tides.height(point)+"/15" : "Blue   Water height",13,h-41,SKY,w-110);
        right(g,hover ? Tides.output(point,coast)+" JE/t" : "Gold   Power",h-41,GOLD);
        super.extractRenderState(g,mx,my,delta);
    }
}
