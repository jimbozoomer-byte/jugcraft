package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.train.Railway;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Public departure board with an editor for builders. Edits take effect at the next arrival. */
public final class StationBoardScreen extends Screen {
    private static final int NAVY=0xff13232b,CREAM=0xfff8edd3,BRASS=0xfff1bc64,MUTED=0xffabc5c6;
    private static final String[] ASPECT={"No rail","Clear","At platform","Held by redstone"};
    private static final int[] COLORS={MUTED,0xff86dfa7,BRASS,0xffff9484};
    private final Railway.Board board;
    private String name;
    private int x,y,w,h,dwell,hours,quarter;
    private Button wait,interval,earlier,later,hour,save;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Railway.Board.TYPE,(report,ctx)->{
            if(ctx.client().level!=null) ctx.client().gui.setScreen(new StationBoardScreen(report));
        });
    }
    private StationBoardScreen(Railway.Board board) {
        super(Component.literal("Station departures"));
        this.board=board;
        var plan=board.plan();
        name=plan.name(); dwell=plan.dwell(); hours=plan.hours(); quarter=plan.quarter();
    }
    @Override public boolean isPauseScreen() { return false; }
    private Railway.Plan plan() { return new Railway.Plan(name.strip(),dwell,hours,quarter); }
    private Button button(int a,int b,int size,String label,Runnable action) {
        return addRenderableWidget(new BookArt.Tab(x+a,y+b,size,19,Component.literal(label),Component.empty(),"",false,true,k->action.run()));
    }
    private static int next(List<Integer> values,int old) { return values.get((values.indexOf(old)+1)%values.size()); }
    @Override protected void init() {
        w=Math.min(width-12,372); h=Math.min(height-10,252);
        x=(width-w)/2; y=(height-h)/2;
        if (board.edit()) {
            var field=addRenderableWidget(new EditBox(font,x+13,y+26,w-26,17,Component.literal("Station name")));
            field.setMaxLength(32);
            field.setValue(name);
            field.setResponder(v->name=v);
            int half=(w-28)/2;
            wait=button(12,h-92,half,"",()->{dwell=next(Railway.DWELL,dwell); if(dwell==0) hours=0; refresh();});
            interval=button(16+half,h-92,half,"",()->{hours=next(Railway.HOURS,hours); if(hours>0 && dwell==0) dwell=10; refresh();});
            earlier=button(12,h-69,42,"−15",()->quarter=(quarter+95)%96);
            later=button(57,h-69,42,"+15",()->quarter=(quarter+1)%96);
            hour=button(104,h-69,52,"+1 hr",()->{if(hours>0) quarter=(quarter+4)%96;});
            save=button(12,h-28,w-104,"Save timetable",()->{
                if(minecraft.level!=null && plan().valid())
                    ClientPlayNetworking.send(new Railway.Edit(minecraft.level.dimension().identifier().toString(),
                            board.front(),board.bed(),board.plan(),plan()));
                onClose();
            });
            refresh();
        }
        button(w-87,h-28,75,"Close",this::onClose);
    }
    private void refresh() {
        wait.setMessage(Component.literal(dwell==0?"Signal only":"Boarding   "+dwell+" sec"));
        interval.setMessage(Component.literal(hours==0?"On demand":"Every "+hours+(hours==1?" hour":" hours")));
        earlier.active=later.active=hour.active=hours>0;
        save.active=plan().valid();
    }
    @Override public void tick() { if(board.edit()) save.active=plan().valid(); }
    private void text(GuiGraphicsExtractor g,int dx,int dy,String line,int color,int limit) {
        g.text(font,BookArt.fit(font,line,limit),x+dx,y+dy,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x9517212b);
        g.fill(x,y,x+w,y+h,NAVY);
        g.outline(x+2,y+2,w-4,h-4,0xffaa8047);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if(minecraft.level==null) return;
        long now=Sky.time(minecraft.level);
        text(g,12,11,"JUGCRAFT RAIL     /     DEPARTURES",BRASS,w-75);
        text(g,w-52,11,Railway.clock(now),CREAM,43);
        if(!board.edit()) text(g,14,31,name,CREAM,w-28);
        int aspect=board.aspect();
        var pos=board.bed();
        text(g,13,51,ASPECT[aspect]+" at opening",COLORS[aspect],w/2-10);
        text(g,w/2,51,"Bed   "+pos.getX()+"  "+pos.getY()+"  "+pos.getZ(),MUTED,w/2-12);
        g.fill(x+12,y+66,x+w-12,y+67,0xff47616a);
        text(g,13,75,hours==0?"SERVICE":"NEXT SCHEDULED SLOTS",BRASS,w-26);
        if(hours>0) {
            long start=plan().departure(now,0);
            for(int i=0;i<3;i++) {
                long t=start+i*hours*1000L;
                long day=Math.floorDiv(t,24000)-Math.floorDiv(now,24000);
                int left=12+i*(w-20)/3,span=(w-30)/3;
                g.fill(x+left,y+88,x+left+span,y+107,0xff253943);
                text(g,left+7,94,Railway.clock(t)+(day>0?"  +"+day:""),CREAM,span-10);
            }
            text(g,13,114,"Board first. +1 means after the next dawn.",MUTED,w-26);
        } else {
            text(g,13,94,dwell==0?"Pass through unless the bed has redstone power.":"Depart after "+dwell+" seconds of boarding.",CREAM,w-26);
            text(g,13,114,"Power the bed to hold the train. Clear it to release.",MUTED,w-26);
        }
        if(board.edit()) {
            text(g,164,h-63,hours==0?"No clock restriction":"Anchor   "+Railway.clock(quarter*250L-6000),
                    hours==0?MUTED:CREAM,w-176);
            text(g,13,h-42,"Changes apply to the next arrival.",MUTED,w-26);
        } else text(g,13,h-43,"Public timetable   /   "+dwell+" seconds boarding",MUTED,w-26);
        super.extractRenderState(g,mx,my,delta);
    }
}
