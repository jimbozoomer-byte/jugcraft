package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.LineMeter;
import io.github.jimbozoomer.jugcraft.machine.LineMeter.*;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The graph keeps up to thirty seconds of samples in this menu. It shows buffer levels,
 * including a steady buffer when input and output balance. Never estimates throughput from that. */
public final class LineMeterScreen extends AbstractContainerScreen<LineMeter> implements ScreenKit.Fitted {
    private static final int BASE=0xff102027,DARK=0xff0a151b,TILE=0xff20353e,RULE=0xff365059,
            WHITE=0xfff2f5eb,DIM=0xffb0c9cd,GOLD=0xffffcb78,GREEN=0xff8ce9bd,BLUE=0xff80cdfc;
    private int face=-1,channel,offset;
    private boolean graph,flow;
    private Key ports,stores,sent,up,down;
    private final Key[] rows=new Key[6];

    static void register() {
        MenuScreens.register(LineMeter.TYPE,LineMeterScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(Sample.ID,(sample,ctx)->{
            var p=ctx.client().player;
            if (p!=null && p.containerMenu instanceof LineMeter menu) menu.accept(sample);
        });
    }
    private LineMeterScreen(LineMeter menu,Inventory inv,Component title) { super(menu,inv,title,316,222); }
    @Override public ScreenRectangle panelArea(){return new ScreenRectangle(leftPos,topPos,imageWidth,imageHeight);}
    private static String name(Direction d) {
        String s=d.getName();
        return s.substring(0,1).toUpperCase(Locale.ROOT)+s.substring(1);
    }
    private static String number(long n) { return String.format(Locale.ROOT,"%,d",n); }
    private final class Key extends Button {
        boolean selected;
        int bar=-1;
        String value="";
        Key(int a,int b,int w,int h,String s,Runnable click) {
            super(leftPos+a,topPos+b,w,h,Component.literal(s),k->click.run(),DEFAULT_NARRATION);
        }
        String tip="";
        void describe(String label,String hint) {
            if (!getMessage().getString().equals(label)) setMessage(Component.literal(label));
            if (!tip.equals(hint)) {
                tip=hint;
                setTooltip(Tooltip.create(Component.literal(hint)));
            }
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
            int a=getX(),b=getY();
            boolean focus=active && (isHovered() || isFocused());
            g.fill(a,b,a+width,b+height,selected?0xff184a49:focus?RULE:TILE);
            if (selected) g.fill(a,b,a+2,b+height,GREEN);
            if (focus) g.outline(a,b,width,height,GOLD);
            if (bar>=0) {
                g.fill(a+4,b+height-4,a+width-4,b+height-2,DARK);
                g.fill(a+4,b+height-4,a+4+bar,b+height-2,BLUE);
            }
            int pad=value.isEmpty()?5:45;
            String s=ScreenKit.fit(font,getMessage().getString(),width-2*pad+Math.max(0,pad-6));
            int start=width<100?a+(width-font.width(s))/2:a+5;
            g.text(font,s,start,b+(height-8)/2-(bar>=0?2:0),!active?DIM:selected?GREEN:WHITE,false);
            if (!value.isEmpty())g.text(font,value,a+width-5-font.width(value),b+4,GOLD,false);
        }
    }
    private Key key(int a,int b,int w,int h,String label,Runnable click) {
        return addRenderableWidget(new Key(a,b,w,h,label,click));
    }
    @Override protected void init() {
        super.init();
        key(289,6,19,16,"×",this::onClose);
        ports=key(8,71,96,18,"Connections",()->{flow=false;graph=false;sync();});
        stores=key(108,71,103,18,"Stored amounts",()->{flow=false;graph=true;sync();});
        sent=key(215,71,93,18,"Sent here",()->{flow=true;graph=false;sync();});
        sent.setTooltip(Tooltip.create(Component.literal("Completed power, fluid and shaft pushes from this block. Inspect the sender, even when a long cable or pipe connects it.")));
        for(int i=0;i<6;i++) {
            int n=i;
            rows[i]=key(8,95+20*i,111,19,"",()->{
                if (graph) channel=offset+n; else face=n;
                sync();
            });
        }
        up=key(127,195,20,17,"<",()->{offset=Math.max(0,offset-6);channel=offset;sync();});
        down=key(150,195,20,17,">",()->{offset+=6;channel=offset;sync();});
        sync();
    }
    private void sync() {
        Sample s=menu.latest();
        if (face<0 && s!=null) face=s.face().ordinal();
        stores.active=s!=null && !s.gauges().isEmpty();
        graph&=stores.active;
        sent.active=s!=null && s.sent()!=null;
        flow&=sent.active;
        sent.selected=flow;
        ports.selected=!graph && !flow;
        stores.selected=graph;
        up.visible=down.visible=graph && s.gauges().size()>6;
        if (graph) {
            if (offset>=s.gauges().size()) offset=channel=0;
            channel=Math.min(s.gauges().size()-1,channel);
            up.active=offset>0;
            down.active=offset+6<s.gauges().size();
        }
        for(int i=0;i<6;i++) {
            Key k=rows[i];
            k.visible=s!=null && (!graph || offset+i<s.gauges().size());
            if (!k.visible) continue;
            if (graph) {
                var v=s.gauges().get(offset+i);
                k.selected=channel==offset+i;
                k.bar=(int)Math.clamp(Math.round(103.0*v.value()/v.capacity()),0L,103L);
                k.value=Math.round(100.0*v.value()/v.capacity())+"%";
                k.describe(v.label(),v.label()+"   "+number(v.value())+" / "+number(v.capacity())+" "+v.unit());
            } else {
                var f=s.faces().get(i);
                var d=name(Direction.values()[i]);
                k.selected=face==i;
                k.bar=-1;k.value="";
                if(flow) {
                    var total=s.sent().faces().get(i);
                    if(total.charge()>0 || total.droplets()>0 || total.rotation()>0)k.value="Sent";
                }
                k.describe(d+"   "+f.neighbor(),d+" · "+f.here()+"\n"+f.neighbor()+" · "+f.there()+"\n"+f.tip());
            }
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        sync();
        extractBackground(g,mx,my,delta);
        super.extractRenderState(g,mx,my,delta);
        extractTooltip(g,mx,my);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int a=leftPos,b=topPos;
        g.fill(a,b,a+316,b+222,BASE);
        g.outline(a,b,316,222,RULE);
        g.fill(a+8,b+27,a+308,b+66,DARK);
        g.fill(a+8,b+27,a+10,b+66,GOLD);
        g.fill(a+125,b+95,a+308,b+214,DARK);
    }
    private void line(GuiGraphicsExtractor g,String s,int a,int b,int w,int color) {
        g.text(font,ScreenKit.fit(font,s,w),a,b,color,false);
    }
    private void wrap(GuiGraphicsExtractor g,String text,int a,int b,int w,int count,int color) {
        for(var row:font.split(Component.literal(text),w)) {
            if(count--<=0)break;
            g.text(font,row,a,b,color,false);
            b+=10;
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {
        Sample s=menu.latest();
        line(g,title.getString(),10,11,184,WHITE);
        if (s==null) { line(g,"Reading instrument…",15,33,250,GOLD);return; }
        line(g,s.pos().toShortString(),198,11,89,DIM);
        line(g,s.state().getString(),15,32,287,GOLD);
        wrap(g,s.remedy().getString(),15,45,287,2,WHITE);
        if (flow) transfers(g,s);
        else if (graph) plot(g,s,mx-leftPos,my-topPos);
        else {
            Face f=s.faces().get(face);
            Direction d=Direction.values()[face];
            line(g,"Here   /   "+name(d),132,101,169,BLUE);
            wrap(g,f.here(),132,114,169,2,WHITE);
            g.fill(132,136,301,137,RULE);
            line(g,f.neighbor()+"   /   "+name(d.getOpposite()),132,142,169,BLUE);
            wrap(g,f.there(),132,155,169,2,WHITE);
            wrap(g,f.tip(),132,178,169,3,GREEN);
        }
    }
    private static String decimal(double value) {
        return String.format(Locale.ROOT,"%,.2f",value).replaceFirst("\\.?0+$","");
    }
    private void flowRow(GuiGraphicsExtractor g,int y,String unit,double amount,double difference,long ticks) {
        line(g,unit,132,y,26,BLUE);
        line(g,decimal(amount),160,y,68,WHITE);
        line(g,ticks>0?decimal(20*difference/ticks):"…",230,y,71,GOLD);
    }
    private void transfers(GuiGraphicsExtractor g,Sample last) {
        var end=last.sent();
        Sample start=last;
        for(var sample:menu.history())if(sample.sent()!=null && sample.tick()>=last.tick()-100){start=sample;break;}
        long dt=last.tick()-start.tick();
        var a=start.sent().faces().get(face);
        var b=end.faces().get(face);
        double mb=io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB;
        line(g,name(Direction.values()[face])+"   /   "+decimal((last.tick()-end.since())/20.0)+" s observed",132,101,169,GREEN);
        line(g,"Unit",132,116,26,DIM);
        line(g,"Total",160,116,68,DIM);
        line(g,"Per second",230,116,71,DIM);
        flowRow(g,130,"JE",b.charge(),b.charge()-a.charge(),dt);
        flowRow(g,143,"mB",b.droplets()/mb,(b.droplets()-a.droplets())/mb,dt);
        flowRow(g,156,"KE",b.rotation(),b.rotation()-a.rotation(),dt);
        g.fill(132,169,301,170,RULE);
        wrap(g,"Recent rate over "+decimal(dt/20.0)+" game seconds. Counts network pushes by this source. Excludes pulls, passing traffic and item moves.",132,174,169,4,DIM);
    }
    private void plot(GuiGraphicsExtractor g,Sample last,int mx,int my) {
        var current=last.gauges().get(channel);
        line(g,current.label(),132,101,169,BLUE);
        line(g,number(current.value())+" / "+number(current.capacity())+" "+current.unit(),132,114,169,WHITE);
        long low=current.value(),high=low;
        for (Sample s:menu.history()) if (channel<s.gauges().size()) {
            long v=s.gauges().get(channel).value();
            low=Math.min(low,v);high=Math.max(high,v);
        }
        if (high==low) {low=0;high=Math.max(current.capacity(),current.value());}
        for (int i=0;i<4;i++)g.fill(132,131+i*14,301,132+i*14,RULE);
        Gauge hovered=null;
        long age=0;
        int previous=-1,py=-1;
        for (Sample s:menu.history()) {
            if (channel>=s.gauges().size() || last.tick()-s.tick()>600) continue;
            var v=s.gauges().get(channel);
            int px=300-(int)((last.tick()-s.tick())*168/600);
            int y=173-(int)Math.round(42.0*(v.value()-low)/Math.max(1,high-low));
            if(previous>=0) {
                g.fill(previous,py,px+1,py+1,GREEN);
                g.fill(px,Math.min(py,y),px+1,Math.max(py,y)+1,GREEN);
            }
            g.fill(px-1,y,px+1,y+1,GREEN);
            previous=px;py=y;
            if (Math.abs(mx-px)<=2 && my>=128 && my<=176) {hovered=v;age=last.tick()-s.tick();}
        }
        line(g,number(low)+" – "+number(high)+" "+current.unit(),132,180,166,DIM);
        line(g,"30s   /   auto scale",184,199,119,DIM);
        if(hovered!=null) g.setTooltipForNextFrame(Component.literal(hovered.label()+"   "+number(hovered.value())+" "+hovered.unit()+"   "+age/20.0+"s ago"),mx+leftPos,my+topPos);
    }
}
