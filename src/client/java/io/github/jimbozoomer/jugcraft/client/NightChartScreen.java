package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;
import io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import static io.github.jimbozoomer.jugcraft.concordance.sky.NightLetters.text;

/** A dated almanac. Turning its pages never spends a letter or contacts the server. */
public final class NightChartScreen extends Screen {
    private static final int W=306,H=218,INK=0xff211c37,GOLD=0xfff0bf70,PAPER=0xffffedc9,
            BLUE=0xff19203c,PALE=0xffcccde4,RUST=0xff803544;
    private final NightLetters.Chart chart;
    private int day;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(NightLetters.Chart.TYPE,(chart,ctx)->
                ctx.client().gui.setScreen(new NightChartScreen(chart)));
    }

    public NightChartScreen(NightLetters.Chart chart) {
        super(text("book"));
        this.chart=chart;
    }

    @Override public boolean isPauseScreen() { return false; }
    private int left() { return (width-W)/2; }
    private int top() { return (height-H)/2; }
    private int phase(int i) { return Calendar.moonPhase(chart.date(i)); }
    private Component date(int i) { return i==0?text("tonight"):text("date",Calendar.day(chart.date(i))); }
    private Component moon() { return Component.translatable("message.jugcraft.concordance.sky.moon."+phase(day)); }
    private Component hint() { return !chart.enabled()?text("disabled"):chart.used()?text("used"):text("when"); }

    @Override public Component getNarrationMessage() {
        var r=chart.at(day);
        return title.copy().append(". ").append(text("selected",date(day),moon(),r.nameText(),r.verse(),r.benefit()))
                .append(" ").append(text("turn")).append(" ").append(hint()).append(" ").append(text("buy"));
    }

    private void select(int index) {
        day=Math.floorMod(index,8);
        minecraft.getNarrator().saySystemNow(getNarrationMessage());
    }

    private int cell(double mouseX,double mouseY) {
        double x=mouseX-left()-9,y=mouseY-top()-24;
        return x>=0 && x<288 && y>=0 && y<31 ? (int)x/36 : -1;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        int i=cell(e.x(),e.y());
        if (i>=0 && e.button()==InputConstants.MOUSE_BUTTON_LEFT) { select(i); return true; }
        return super.mouseClicked(e,twice);
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.input()==InputConstants.KEY_LEFT) { select(day-1); return true; }
        if (e.input()==InputConstants.KEY_RIGHT) { select(day+1); return true; }
        return super.keyPressed(e);
    }

    private void art(GuiGraphicsExtractor g,String id,int x,int y,int w,int h,int a,int b) {
        g.blit(RenderPipelines.GUI_TEXTURED,Jugcraft.id("textures/gui/oriel/"+id+".png"),x,y,0,0,w,h,a,b,a,b);
    }

    private void lines(GuiGraphicsExtractor g,Component msg,int x,int y,int width,int color) {
        for (var line:font.split(msg,width)) {
            g.text(font,line,x,y,color,false);
            y+=10;
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int x=left(),y=top();
        g.fill(x-2,y-2,x+W+2,y+H+2,0xff0d0d1e);
        g.fill(x,y,x+W,y+H,GOLD);
        g.fill(x+1,y+1,x+W-1,y+H-1,BLUE);
        g.text(font,title,x+10,y+9,GOLD,false);
        var stamp=text("byline",Calendar.day(chart.time()),Sky.clock(chart.time()));
        g.text(font,stamp,x+W-11-font.width(stamp),y+9,PALE,false);
        for (int i=0;i<8;i++) {
            int u=x+9+36*i;
            boolean selected=i==day;
            g.fill(u,y+24,u+35,y+55,selected?GOLD:cell(mx,my)==i?0xff414975:0xff292f52);
            art(g,"phase_"+phase(i),u+9,y+26,16,16,32,32);
            String label=i==0?text("tonight").getString():("+"+i);
            g.text(font,label,u+(35-font.width(label))/2,y+44,selected?INK:PAPER,false);
            if (chart.at(i)==NightLetters.Reading.COMET) g.text(font,"*",u+26,y+26,selected?RUST:GOLD,false);
        }
        var r=chart.at(day);
        g.fill(x+8,y+61,x+298,y+163,0xffbc884e);
        art(g,(r==NightLetters.Reading.COMET?"comet_":"night_")+phase(day),x+9,y+62,104,100,104,100);
        g.fill(x+113,y+62,x+297,y+162,PAPER);
        g.fill(x+113,y+62,x+116,y+162,0xffd9b481);
        g.text(font,date(day).copy().append("   /   ").append(moon()),x+124,y+71,RUST,false);
        g.text(font,r.nameText().copy().withStyle(net.minecraft.ChatFormatting.BOLD),x+124,y+86,INK,false);
        lines(g,r.verse(),x+124,y+101,163,INK);
        g.fill(x+124,y+142,x+286,y+143,0xffddbc86);
        g.text(font,r.benefit(),x+124,y+148,RUST,false);
        lines(g,hint(),x+10,y+170,286,PAPER);
        lines(g,text("buy"),x+10,y+193,286,PALE);
        g.text(font,"Starfall Basin   /   "+io.github.jimbozoomer.jugcraft.concordance.sky.FallingStars.shower(chart.date(day)).title
                +(chart.at(day)==NightLetters.Reading.COMET?"   /   Double yield":""),x+10,y+205,GOLD,false);
        super.extractRenderState(g,mx,my,delta);
    }
}
