package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** The player's own eight-night mineral cabinet. Reading any date is free. */
public final class StarfallScreen extends Screen {
    private static final int W=310,H=222,NIGHT=0xff141629,BLUE=0xff252941,PAPER=0xfffbead1,
            GOLD=0xffffcd73,PALE=0xffbdc9e7,MINT=0xff88eed3;
    private final FallingStars.Forecast chart;
    private final FallingStars.Shower[] nights=new FallingStars.Shower[8];
    private final net.minecraft.world.item.ItemStack[] icons=new net.minecraft.world.item.ItemStack[8];
    private int selected,left,top;
    private Button watch;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FallingStars.Forecast.TYPE,(f,ctx)->{
            if(ctx.client().level!=null)ctx.client().gui.setScreen(new StarfallScreen(f));
        });
    }
    private StarfallScreen(FallingStars.Forecast f) {
        super(Component.literal("The Falling Star Almanac"));
        chart=f;
        for(int i=0;i<8;i++) {
            nights[i]=FallingStars.shower(f.time(i));
            icons[i]=nights[i].sample();
        }
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override protected void init() {
        left=(width-W)/2; top=(height-H)/2;
        watch=addRenderableWidget(new BookArt.Tab(left+10,top+192,208,20,Component.empty(),Component.empty(),"",false,true,k->{
            if(selected==0 && ready()) {
                ClientPlayNetworking.send(new FallingStars.Watch(chart.tray(),Calendar.day(chart.time())));
                onClose();
            } else if(selected!=0)select(0);
            else onClose();
        }));
        addRenderableWidget(new BookArt.Tab(left+224,top+192,76,20,Component.literal("Close"),Component.empty(),"",false,true,k->onClose()));
        select(selected);
    }
    private boolean found(int i) { return (chart.mask()&nights[i].bit())!=0; }
    private boolean ready() { return chart.reason().isEmpty(); }
    private String day(int i) { return i==0?"Tonight":"+"+i; }
    private void select(int i) {
        selected=Math.floorMod(i,8);
        watch.active=selected!=0||ready();
        watch.setMessage(Component.literal(selected!=0?"Back to tonight":ready()?"Watch the fall   /   5 seconds":Integer.bitCount(chart.mask())==8?"Collection complete":"Viewing forecast"));
        setFocused(watch);
    }
    private int hit(double x,double y) {
        x-=left+11; y-=top+30;
        return x>=0 && x<288 && y>=0 && y<34?(int)x/36:-1;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        int i=hit(e.x(),e.y());
        if(i>=0 && e.button()==InputConstants.MOUSE_BUTTON_LEFT) { select(i); return true; }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if(e.input()==InputConstants.KEY_LEFT) { select(selected-1); return true; }
        if(e.input()==InputConstants.KEY_RIGHT) { select(selected+1); return true; }
        return super.keyPressed(e);
    }
    @Override public Component getNarrationMessage() {
        return title.copy().append(". "+day(selected)+", "+nights[selected].title+". "+nights[selected].description+
                (found(selected)?" Recorded. ":" Missing. ")+(chart.bonus(selected)?"Echo Comet doubles materials. ":"")+chart.reason());
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float delta) {
        g.fill(0,0,width,height,0x9a0b1022);
        g.fill(left,top,left+W,top+H,NIGHT);
        g.outline(left+2,top+2,W-4,H-4,0xff97704a);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int x=left,y=top,i=selected;
        var shower=nights[i];
        g.text(font,"FALLING STARS",x+12,y+12,GOLD,false);
        String label=Integer.bitCount(chart.mask())+" / 8 recorded     "+Sky.clock(chart.time())+" at opening";
        g.text(font,label,x+W-12-font.width(label),y+12,PALE,false);
        for(int j=0;j<8;j++) {
            int a=x+11+j*36;
            int tint=nights[j].tint;
            g.fill(a,y+30,a+34,y+64,i==j?0xff3a405b:BLUE);
            if(i==j||hit(mx,my)==j)g.outline(a,y+30,34,34,tint);
            g.item(icons[j],a+9,y+32);
            String d=day(j);
            g.text(font,d,a+17-font.width(d)/2,y+51,i==j?PAPER:PALE,false);
            if(found(j))g.fill(a+3,y+33,a+6,y+36,MINT);
            if(chart.bonus(j))g.text(font,"*",a+26,y+33,GOLD,false);
        }
        g.blit(RenderPipelines.GUI_TEXTURED,Jugcraft.id("textures/gui/starfall/"+shower.id+".png"),
                x+11,y+72,0,0,133,83,160,100,160,100);
        g.fill(x+144,y+72,x+299,y+155,BLUE);
        g.text(font,shower.title,x+153,y+80,shower.tint,false);
        g.text(font,"Day "+Calendar.day(chart.time(i))+"   /   "+(found(i)?"Recorded":"Missing"),x+153,y+94,found(i)?MINT:PALE,false);
        int line=y+108;
        for(var row:font.split(Component.literal(shower.description),138)) {
            g.text(font,row,x+153,line,PAPER,false);
            line+=10;
        }
        g.text(font,chart.bonus(i)?"Echo Comet   /   double yield":"One sample per night",x+153,y+140,GOLD,false);
        int amount=chart.bonus(i)?8:4;
        g.text(font,"One specimen, "+amount+" star iron and "+amount+" sky glass.",x+12,y+163,PAPER,false);
        String help=i!=0?"Find all eight for an orrery. Green marks show finds.":
                ready()?"Look up. Stay within nine blocks until the star lands.":chart.reason();
        g.text(font,BookArt.fit(font,help,W-24),x+12,y+177,ready()&&i==0?MINT:PALE,false);
        super.extractRenderState(g,mx,my,delta);
    }
}
