package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.clockwork.*;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Private transcription. Every clue works with the sound off and with all motion disabled. */
final class HourDial {
    private static final int GOLD=0xFFFFCB77, INK=0xE9100D21, IVORY=0xFFFFF2D4, DIM=0xFFD2C7E0;
    private static final int[] STONES={0xFFFF8780,0xFF72EBE5,0xFFDBADFF};
    private static final String[] NOTES={"","I","II","III"};

    static void register() {
        HourSky.register();
        WorkshopStage.register();
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("hour_dial"),(g,delta)->draw(g));
    }

    private static void draw(GuiGraphicsExtractor g) {
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (p==null || mc.level==null || !mc.level.dimension().equals(Clockwork.REALM) || mc.gui.hud.isHidden()
                || mc.gui.screen()!=null || p.isSpectator()) return;
        var font=mc.font;
        if (Workshop.within(p.position())) {
            var b=Workshop.book(p);
            var rows=java.util.List.of(
                    Workshop.text("title",Integer.bitCount(b.made())),
                    Workshop.text("order"+b.next()),
                    Workshop.text("controls",Workshop.text("core"+b.core()),Workshop.text("sky"+b.sky())),
                    Workshop.text(b.outstanding()!=0?"pending":"return"));
            int right=20;
            for(var row:rows)right=Math.max(right,font.width(row)+22);
            g.fill(6,6,right,61,INK);
            g.fill(6,6,right,7,GOLD);
            for(int i=0;i<rows.size();i++)g.text(font,rows.get(i),13,12+i*12,i==0?GOLD:i==2?STONES[1]:IVORY,false);
            return;
        }
        if (!Hours.below(p.position())) {
            if (p.position().distanceToSqr(16.5,65.5,4.5)<30) {
                g.fill(6,6,186,35,INK);
                g.fill(6,6,7,35,GOLD);
                g.text(font,"Use the dial to return home",13,12,IVORY,false);
                g.text(font,"Sneak + use for the hall",13,23,GOLD,false);
            }
            return;
        }
        if (p.position().distanceToSqr(208.5,65.5,29.5)<20) {
            var hint=Workshop.text("enter");
            g.fill(6,6,20+font.width(hint),27,INK);
            g.text(font,hint,13,12,GOLD,false);
            return;
        }
        var c=Hours.nearby(p.position());
        var s=Hours.score(p);
        int accent=c==null?GOLD:STONES[c.ordinal()];
        boolean playing=c!=null && !s.done(c);
        int bottom=playing?84:50;
        g.fill(7,7,189,bottom,INK);
        g.fill(7,7,189,8,accent);
        g.fill(7,bottom-1,189,bottom,0xFF815836);
        for (int i=0;i<3;i++) {
            int x=157+10*i;
            boolean done=s.done(Court.values()[i]);
            g.fill(x,13,x+5,18,STONES[i]);
            if (!done) g.fill(x+1,14,x+4,17,INK);
        }
        g.text(font,c==null?"THE THIRTEENTH HOUR":c.type.getDescription().getString(),14,12,accent,false);
        if (c==null) {
            g.text(font,"W  Bells     E  Mirror     N  King",14,25,IVORY,false);
            g.text(font,"South to market   /meridian leave",14,36,DIM,false);
        } else if (!playing) {
            g.text(font,"The keeper remembers you.",14,25,IVORY,false);
            g.text(font,s.owing()!=0?"Collect with /meridian gifts":"Your pattern is safe.",14,36,DIM,false);
        } else {
            if (c==Court.UNWOUND) {
                int target=Hours.target(p.getUUID());
                g.text(font,"Hour "+s.hour()+"    Goal "+target+"    12 wraps to 0",14,26,IVORY,false);
                for (int i=0;i<13;i++) {
                    int x=15+13*i;
                    g.fill(x,42,x+10,51,i==s.hour()?IVORY:0xFF43334E);
                    if (i==target) g.fill(x,39,x+10,42,GOLD);
                }
                g.text(font,"I   +1        II   +4        III   Seal",14,58,accent,false);
            } else {
                boolean mirror=c==Court.LOOKING_GLASS;
                g.text(font,mirror?"Reverse. Swap I and III.":"Repeat these notes in order.",14,26,IVORY,false);
                int[] values=Hours.clue(p.getUUID(),c);
                for (int i=0;i<3;i++) {
                    int x=14+i*57;
                    boolean done=(mirror?2-i:i)<s.count(c);
                    g.fill(x,39,x+53,54,done?accent:0xFF3A2C46);
                    String v=NOTES[values[i]];
                    g.text(font,v,x+(53-font.width(v))/2,43,done?0xFF151027:IVORY,false);
                }
                g.text(font,(mirror?"Start at the right":"Start at the left")+"     "+s.count(c)+" of 3",14,58,accent,false);
            }
            g.text(font,"Sneak + use to hear the clue",14,70,DIM,false);
        }
    }
}
