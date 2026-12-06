package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.machine.LineMeter;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk;
import io.github.jimbozoomer.jugcraft.machine.LineMeter.*;
import io.github.jimbozoomer.jugcraft.machine.LineStation.*;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.PumpControl;
import java.util.Locale;
import net.minecraft.core.BlockPos;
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
    private boolean graph,flow,overview,initialized;
    private Key summary,guide,intake,bind,earlier,later;
    private final Key[] modes=new Key[4],outlets=new Key[6],tanks=new Key[5];
    private int first=-1;
    private BlockPos selectedTank;
    private Key ports,stores,sent,up,down,trace,items,charge,shaft,prevEnd,nextEnd,mark,back;
    private PipeWalk.Report walk;
    private int end;
    private int pending=-1;
    private PipeWalk.Kind pendingKind;
    private final Key[] rows=new Key[6];

    static void register() {
        MenuScreens.register(LineMeter.TYPE,LineMeterScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(PipeWalk.Report.ID,(report,ctx)->{
            if(ctx.client().gui.screen() instanceof LineMeterScreen s && s.menu.containerId==report.menu()
                    && report.kind()==s.pendingKind && report.face().ordinal()==s.pending && s.face==s.pending && s.menu.latest()!=null
                    && s.menu.latest().pos().equals(report.start()))s.receive(report);
        });
        ClientPlayNetworking.registerGlobalReceiver(Update.ID,(sample,ctx)->{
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
            int reserve=value.isEmpty()?0:font.width(value)+5;
            String s=ScreenKit.fit(font,getMessage().getString(),width-10-reserve);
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
        ports=key(8,71,96,18,"Connections",()->{overview=false;flow=false;graph=false;sync();});
        stores=key(108,71,103,18,"Stored amounts",()->{overview=false;flow=false;graph=true;sync();});
        sent=key(215,71,93,18,"Sent here",()->{overview=false;flow=true;graph=false;sync();});
        sent.setTooltip(Tooltip.create(Component.literal("Completed power, fluid and shaft pushes from this block. Inspect the sender, even when a long cable or pipe connects it.")));
        for(int i=0;i<6;i++) {
            int n=i;
            rows[i]=key(8,95+20*i,111,19,"",()->{
                if (graph) channel=offset+n; else if(face!=n){face=n;walk=null;pending=-1;}
                sync();
            });
        }
        up=key(127,195,20,17,"<",()->{offset=Math.max(0,offset-6);channel=offset;sync();});
        down=key(150,195,20,17,">",()->{offset+=6;channel=offset;sync();});
        trace=key(132,97,39,16,"Fluid",()->request(walk==null?PipeWalk.Kind.FLUID:walk.kind()));
        items=key(173,97,40,16,"Items",()->request(PipeWalk.Kind.ITEM));
        shaft=key(260,97,42,16,"Shaft",()->request(PipeWalk.Kind.SHAFT));
        charge=key(215,97,43,16,"Power",()->request(PipeWalk.Kind.POWER));

        prevEnd=key(131,194,18,17,"<",()->{if(end>0)end--;sync();});
        nextEnd=key(152,194,18,17,">",()->{if(walk!=null && end+1<walk.ends().size())end++;sync();});
        mark=key(174,194,75,17,"Pin route",()->{
            if(walk==null)return;
            var e=walk.ends().get(end);
            if(PipeTrail.marked(walk,e))PipeTrail.clear();else PipeTrail.pin(minecraft.level,walk,e);
            sync();
        });
        back=key(253,194,49,17,"Back",()->{walk=null;pending=-1;sync();});
        initStation();
        sync();
    }
    private Sample shown;
    private void sync() {
        Sample s=menu.latest();
        shown=s;
        if (face<0 && s!=null) face=s.face().ordinal();
        syncStation(s);
        stores.active=s!=null && !s.gauges().isEmpty();
        graph&=stores.active;
        sent.active=s!=null && s.sent()!=null;
        flow&=sent.active;
        sent.selected=flow;
        ports.selected=!overview && !graph && !flow;
        trace.visible=ports.selected && s!=null;
        boolean walking=trace.visible && walk!=null;
        trace.setWidth(walking?60:39);
        shaft.visible=items.visible=charge.visible=trace.visible && !walking;
        shaft.describe("Shaft","Follow rotation through shafts, gearboxes and linked belts. Check the load at the far end.");
        charge.describe("Power","Trace the selected JE output. Check charge demand and find the lowest cable rating in view.");
        items.describe("Items","Hold a sample in your off hand. Check this outgoing path, filters and storage space. The sample stays in your hand.");
        trace.describe(walking?"Refresh":"Fluid",walking?"Read this route again after a change.":"Check one outgoing fluid path from this face.");
        prevEnd.visible=nextEnd.visible=mark.visible=back.visible=walking;
        if(walking) {
            var e=walk.ends().get(end);
            prevEnd.active=end>0;
            nextEnd.active=end+1<walk.ends().size();
            mark.active=!e.steps().isEmpty();
            mark.describe(PipeTrail.marked(walk,e)?"Unpin":"Pin route",e.detail()+"\nHold the Workshop Diagnostic Probe to follow the arrows. Use it in air to clear.");
        }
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
            k.visible=!overview && s!=null && (!graph || offset+i<s.gauges().size());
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
        if(menu.latest()!=shown)sync();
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
        if(overview) g.fill(a+8,b+94,a+308,b+214,DARK);
        else g.fill(a+125,b+95,a+308,b+214,DARK);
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
        line(g,title.getString(),10,11,summary.visible?113:184,WHITE);
        if (s==null) { line(g,"Reading instrument…",15,33,250,GOLD);return; }
        line(g,s.pos().toShortString(),summary.visible?126:198,11,89,DIM);
        line(g,s.state().getString(),15,32,287,GOLD);
        wrap(g,s.remedy().getString(),15,45,287,2,WHITE);
        if(overview && s.station() instanceof Pump pump) drawPump(g,s,pump);
        else if(overview && s.station() instanceof Bank bank) drawBank(g,s,bank);
        else if(overview && s.station() instanceof Exchange e) drawConversion(g,s,e);
        else if (flow) transfers(g,s);
        else if (graph) plot(g,s,mx-leftPos,my-topPos);
        else if(walk!=null)drawWalk(g);
        else {
            Face f=s.faces().get(face);
            Direction d=Direction.values()[face];
            wrap(g,name(d)+"   /   "+f.here(),132,115,169,2,WHITE);
            g.fill(132,136,301,137,RULE);
            line(g,f.neighbor()+"   /   "+name(d.getOpposite()),132,142,169,BLUE);
            wrap(g,f.there(),132,155,169,2,WHITE);
            wrap(g,f.tip(),132,178,169,3,GREEN);
        }
    }
    private void request(PipeWalk.Kind kind) {
        pending=face;pendingKind=kind;
        int base=switch(kind) {
            case FLUID -> PipeWalk.FIRST;
            case ITEM -> PipeWalk.ITEMS;
            case POWER -> PipeWalk.POWER;
            case SHAFT -> PipeWalk.SHAFT;
        };
        command(base+face);
    }
    private void receive(PipeWalk.Report report) {
        pending=-1;
        var previous=walk;
        var old=previous==null?null:previous.ends().get(end);
        var pin=PipeTrail.get();
        if(pin!=null && pin.report.start().equals(report.start()) && pin.report.kind()==report.kind() && pin.report.face()==report.face()) {
            previous=pin.report;
            old=pin.end;
        }
        walk=report;
        end=0;
        boolean pinned=old!=null && PipeTrail.marked(previous,old);
        if(pinned)PipeTrail.clear();
        if(old!=null)for(int i=0;i<walk.ends().size();i++) {
            var e=walk.ends().get(i);
            if(e.steps().equals(old.steps()) && e.name().equals(old.name())) {
                end=i;
                if(pinned)PipeTrail.pin(minecraft.level,walk,e);
                break;
            }
        }
        sync();
    }
    private void drawWalk(GuiGraphicsExtractor g) {
        var e=walk.ends().get(end);
        int color=PipeTrail.color(e.state());
        line(g,name(walk.face())+"   "+(end+1)+" / "+walk.ends().size(),222,101,80,BLUE);
        line(g,PipeTrail.status(e.state())+"   ·   "+e.name(),132,118,170,color);
        line(g,e.last(walk.start()).toShortString()+"   /   "+e.steps().size()+" hops",132,131,170,WHITE);
        wrap(g,e.detail(),132,144,170,3,WHITE);
        line(g,(walk.partial()?"Partial scan":switch(walk.kind()){case FLUID->"Fluid path";case ITEM->"Item path";case POWER->"Power path";case SHAFT->"Shaft path";})+"   ·   "+PipeTrail.age(minecraft.level,walk)+"s ago",132,180,170,walk.partial()?GOLD:DIM);
    }

    private void drawConversion(GuiGraphicsExtractor g,Sample s,Exchange e) {
        var k=e.kind();
        long age=e.lastTick()<0?0:Math.max(0,s.tick()-e.lastTick());
        String when=e.lastTick()<0?"Waiting for work":age<10?"Working":"Last work "+decimal(age/20.0)+" s ago";
        line(g,k.rate,15,100,185,GOLD);
        line(g,when,202,100,98,e.lastTick()>=0 && age<10?GREEN:DIM);
        g.fill(14,113,144,146,TILE);
        g.fill(172,113,302,146,TILE);
        line(g,"Last cost",19,118,120,BLUE);
        line(g,"Last result",178,118,120,GREEN);
        line(g,e.lastTick()<0?"—":number(e.debit())+" "+k.input,19,132,120,WHITE);
        line(g,e.lastTick()<0?"—":number(e.credit())+" "+k.output,178,132,120,WHITE);
        line(g,"→",154,126,16,GOLD);
        line(g,"Since opening",15,153,100,DIM);
        line(g,number(e.spent())+" "+k.input+"   →   "+number(e.made())+" "+k.output,114,153,184,WHITE);
        Sample start=s;
        for(var v:menu.history())if(v.tick()>=s.tick()-100 && v.station() instanceof Exchange){start=v;break;}
        long ticks=s.tick()-start.tick();
        String recent="Measuring…";
        if(ticks>0 && start.station() instanceof Exchange first)
            recent=decimal((e.spent()-first.spent())/(double)ticks)+" "+k.input+"/t   →   "+
                    decimal((e.made()-first.made())/(double)ticks)+" "+k.output+"/t";
        line(g,"Last "+decimal(ticks/20.0)+" s",15,165,100,DIM);
        line(g,recent,114,165,184,WHITE);
        if(k.carries() && e.lastTick()>=0)
            line(g,"Carry on last turn   "+e.before()+" / 100   →   "+e.after()+" / 100 JE",15,177,286,GOLD);
        else line(g,"Sent here measures delivery after conversion.",15,177,286,DIM);
        wrap(g,k.note,15,190,286,2,WHITE);
    }

    private void command(int id) {
        if(minecraft.gameMode!=null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);
    }
    private void initStation() {
        summary=key(8,71,74,18,"Overview",()->{overview=true;graph=flow=false;sync();});
        guide=key(218,6,68,16,"Build guide",()->{
            int page=menu.latest().station() instanceof Exchange e?e.kind().guide:1;
            onClose();
            minecraft.gui.setScreen(LinePlans.guide(page));
        });
        guide.setTooltip(Tooltip.create(Component.literal("Close this meter and open the spring tank drawing. You can pin its parts in the world.")));
        for(var m:PumpControl.Mode.values()) {
            int i=m.ordinal();
            modes[i]=key(12+69*(i%2),174+19*(i/2),67,17,m.label,()->command(i));
            modes[i].setTooltip(Tooltip.create(Component.literal(switch(m) {
                case ALWAYS -> "Run with or without a redstone signal.";
                case HIGH -> "Run only with a redstone signal.";
                case LOW -> "Run only without a redstone signal.";
                case STOP -> "Pause intake and automatic delivery. External pulls can still drain the buffer.";
            })));
        }
        for(var d:Direction.values()) {
            if(d==Direction.DOWN) continue;
            int x=switch(d){case EAST,UP->257;case WEST->157;default->207;};
            int y=switch(d){case NORTH,UP->111;case SOUTH->151;default->131;};
            outlets[d.ordinal()]=key(x,y,47,18,"",()->{
                if(menu.latest().station() instanceof Pump p) command(PumpControl.outlet(d,!p.control().sends(d)));
            });
        }
        intake=key(157,172,147,18,"",()->{
            if(menu.latest().station() instanceof Pump p) command(PumpControl.intake(!p.control().drain()));
        });
        bind=key(157,193,147,17,"Bind to me",()->command(PumpControl.BIND));
        bind.setTooltip(Tooltip.create(Component.literal("Use your access to check the tube and draw sources. Only available on an unbound tube pump.")));
        for(int i=0;i<tanks.length;i++) {
            int row=i;
            tanks[i]=key(151,95+19*i,156,18,"",()->{
                if(menu.latest().station() instanceof Bank b && first+row<b.cells().size())
                    selectedTank=b.cells().get(first+row).pos();
            });
        }
        earlier=key(151,192,26,19,"<",()->{first=Math.max(0,first-5);selectedTank=null;sync();});
        later=key(281,192,26,19,">",()->{first+=5;selectedTank=null;sync();});
    }
    private void syncStation(Sample s) {
        boolean pump=s!=null && s.station() instanceof Pump;
        boolean bank=s!=null && s.station() instanceof Bank;
        boolean converting=s!=null && s.station() instanceof Exchange;
        boolean direct=pump||bank||converting;
        if(s!=null && !initialized) { overview=direct;initialized=true; }
        summary.visible=guide.visible=direct;
        summary.selected=overview;
        summary.describe(pump?"Controls":"Tanks",pump?"Set automatic outlets, intake and redstone mode.":"Inspect each visible tank in fill order.");
        if(converting) {
            summary.describe("Conversion","Actual cost and production during this visit. Sent here measures delivery separately.");
            guide.setTooltip(Tooltip.create(Component.literal("Close the meter and open a working layout for this converter.")));
        }
        if(direct) {
            ports.setX(leftPos+85);ports.setWidth(78);
            stores.setX(leftPos+166);stores.setWidth(63);
            stores.setMessage(Component.literal("History"));
            sent.setX(leftPos+232);sent.setWidth(76);
        }
        for(Key k:modes) k.visible=overview && pump;
        for(Key k:outlets) if(k!=null) k.visible=overview && pump;
        intake.visible=overview && pump;
        bind.visible=false;
        for(Key k:tanks) k.visible=false;
        earlier.visible=later.visible=false;
        if(!overview || s==null) return;
        if(s.station() instanceof Pump p) {
            var control=p.control();
            for(int i=0;i<modes.length;i++) modes[i].selected=i==control.mode().ordinal();
            for(var d:Direction.values()) {
                if(d==Direction.DOWN) continue;
                int i=d.ordinal();
                var f=s.faces().get(i);
                boolean send=control.sends(d);
                var k=outlets[i];
                k.selected=send;
                String side=d==Direction.UP?"Up":name(d).substring(0,1);
                k.describe(side+(send?" On":" Off"),name(d)+" · "+f.neighbor()+"\n"+f.tip()+"\nTurn automatic delivery "+(send?"off":"on")+". External pulls remain possible.");
            }
            intake.selected=!control.drain();
            intake.describe(control.drain()?"Below   /   Drain only":"Below   /   Intake open",
                    "Below · "+s.faces().get(0).neighbor()+"\n"+(control.drain()?"Reopen intake.":"Close intake and let the buffer empty before switching liquids."));
            bind.visible=p.unbound();
        } else if(s.station() instanceof Bank b) syncBank(s,b);
    }
    private static final long MB=FluidNetworks.DROPLETS_PER_MB;
    private static String amount(long drops) {
        return drops%MB==0?number(drops/MB):decimal((double)drops/MB);
    }
    private void syncBank(Sample s,Bank b) {
        var cells=b.cells();
        if(selectedTank==null && first<0) selectedTank=s.pos();
        int index=-1;
        for(int i=0;i<cells.size();i++) if(cells.get(i).pos().equals(selectedTank)) index=i;
        if(index<0) index=Math.min(Math.max(0,first),cells.size()-1);
        selectedTank=cells.get(index).pos();
        first=index/5*5;
        earlier.visible=later.visible=true;
        earlier.active=first>0;
        later.active=first+5<cells.size();
        for(int i=0;i<tanks.length && first+i<cells.size();i++) {
            var k=tanks[i];
            var v=cells.get(first+i);
            k.visible=true;
            k.selected=v.pos().equals(selectedTank);
            k.value=Math.round(100.0*v.amount()/v.capacity())+"%";
            k.bar=(int)(148*v.amount()/v.capacity());
            k.describe((v.pos().equals(s.pos())?"Here":"Y "+v.pos().getY())+"   "+v.fluid(),
                    v.pos().toShortString()+" · "+v.fluid()+"\n"+amount(v.amount())+" / "+amount(v.capacity())+" mB\n"+number(v.amount())+" droplets");
        }
    }
    private void strip(GuiGraphicsExtractor g,int y,String caption,long value,long max,int tint) {
        line(g,caption,13,y,135,WHITE);
        g.fill(13,y+11,146,y+15,RULE);
        if(value>0)g.fill(13,y+11,13+(int)Math.clamp(Math.round(133.0*value/max),1L,133L),y+15,tint);
    }
    private void drawPump(GuiGraphicsExtractor g,Sample s,Pump p) {
        var buffer=s.gauges().get(0);
        var power=s.gauges().get(1);
        strip(g,99,number(power.value())+" / "+number(power.capacity())+" JE",power.value(),power.capacity(),GOLD);
        strip(g,119,p.fluid()+"   "+amount(p.drops())+" / "+number(buffer.capacity())+" mB",p.drops(),buffer.capacity()*MB,BLUE);
        line(g,"Last draw   "+number(s.gauges().get(2).value())+" mB",13,139,133,DIM);
        line(g,"Last sent   "+number(s.gauges().get(3).value())+" mB",13,150,133,DIM);
        line(g,"Redstone   /   "+(p.signal()?"present":"absent"),13,163,135,GOLD);
        g.fill(152,98,153,210,RULE);
        line(g,"Automatic outlets",158,99,144,BLUE);
        if(minecraft.level!=null)g.item(new net.minecraft.world.item.ItemStack(minecraft.level.getBlockState(s.pos()).getBlock()),222,132);
        if(!p.unbound()) {
            line(g,p.cost()+" JE   /   "+number(p.rate())+" mB max",158,193,144,DIM);
            line(g,p.tube()?"Tube depth "+p.depth()+"   /   5 tick cycle":"External pull on any face",158,203,144,DIM);
        }
    }
    private void drawBank(GuiGraphicsExtractor g,Sample s,Bank b) {
        long total=0,capacity=0;
        Cell selected=b.cells().getFirst();
        for(var v:b.cells()) {
            total+=v.amount();
            capacity+=v.capacity();
            if(v.pos().equals(selectedTank)) selected=v;
        }
        line(g,"Visible bank",13,99,132,BLUE);
        strip(g,112,amount(total)+" / "+amount(capacity)+" mB",total,capacity,BLUE);
        line(g,amount(capacity-total)+" mB free",13,132,131,DIM);
        g.fill(13,147,144,148,RULE);
        line(g,selected.pos().equals(s.pos())?"This tank":"Selected tank",13,154,132,GREEN);
        line(g,selected.pos().toShortString(),13,166,132,DIM);
        strip(g,179,amount(selected.amount())+" / "+amount(selected.capacity())+" mB",selected.amount(),selected.capacity(),GREEN);
        line(g,selected.fluid(),13,199,132,WHITE);
        line(g,(first+1)+"–"+Math.min(first+5,b.cells().size())+" of "+b.cells().size()+" · low first",182,198,97,DIM);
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
