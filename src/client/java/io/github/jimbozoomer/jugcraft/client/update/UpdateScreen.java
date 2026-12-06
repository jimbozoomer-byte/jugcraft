package io.github.jimbozoomer.jugcraft.client.update;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static io.github.jimbozoomer.jugcraft.client.update.JugcraftUpdates.State;

/** Menu-only consent. Keep the relaunch instructions visible before the player commits to closing. */
public final class UpdateScreen extends Screen {
    private static final int PAPER=0xfffff6dd, MINT=0xff87ead0, MUTED=0xffbbcdd1, GOLD=0xffffcb72;
    private static final Component WAIT=Component.literal("After Minecraft closes, ")
            .append(Component.literal("wait about 30 seconds").withStyle(ChatFormatting.BOLD))
            .append(" before pressing Play in Modrinth.");
    private final Screen parent;
    private Button action,back;
    private int left,top,cardWidth,cardHeight,pad;
    private boolean compact;
    private String lastText="";
    private List<FormattedCharSequence> detail=List.of(), notice=List.of();

    public UpdateScreen(Screen parent) {
        super(Component.literal("Jugcraft Updates"));
        this.parent=parent;
    }

    @Override protected void init() {
        compact=height<=240 || width<=330;
        pad=compact ? 10 : 16;
        cardWidth=Math.min(368,width-2*pad);
        cardHeight=Math.min(220,height-2*(compact ? 5 : 10));
        left=(width-cardWidth)/2;
        top=(height-cardHeight)/2;
        int inner=cardWidth-2*pad, second=Math.max(62,inner/3);
        int y=top+cardHeight-pad-22;
        action=addRenderableWidget(new MenuButton(left+pad,y,inner-second-6,true,b->{
            switch (JugcraftUpdates.state) {
                case AVAILABLE -> JugcraftUpdates.download();
                case READY -> JugcraftUpdates.applyAndQuit();
                default -> JugcraftUpdates.check();
            }
        }));
        back=addRenderableWidget(new MenuButton(left+cardWidth-pad-second,y,second,false,b->onClose()));
        notice=font.split(WAIT,inner-42);
        lastText="";
        detail=List.of();
        tick();
    }

    private static boolean installing(State s) {
        return s==State.AVAILABLE || s==State.DOWNLOADING || s==State.READY || s==State.APPLYING;
    }

    private static String heading(State s) {
        return switch (s) {
            case IDLE -> "PACK UPDATES";
            case CHECKING -> "CHECKING FOR UPDATES";
            case CURRENT -> "UP TO DATE";
            case AVAILABLE -> "UPDATE AVAILABLE";
            case DOWNLOADING -> "DOWNLOADING";
            case READY -> "DOWNLOAD VERIFIED";
            case APPLYING -> "CLOSING MINECRAFT";
            case ERROR -> "UPDATE PAUSED";
        };
    }

    private static String version(State s) {
        String value=installing(s) ? JugcraftUpdates.latest : JugcraftUpdates.current;
        return value.isBlank() ? "Jugcraft" : value;
    }

    @Override public Component getNarrationMessage() {
        State s=JugcraftUpdates.state;
        return Component.literal("Jugcraft. "+heading(s)+". "+version(s)+". "+JugcraftUpdates.message+". ")
                .append(installing(s) ? WAIT : Component.empty());
    }

    @Override public void tick() {
        if (action==null) return;
        State s=JugcraftUpdates.state;
        String label=switch (s) {
            case AVAILABLE -> "Download update";
            case READY -> "Apply & quit";
            case CHECKING -> "Checking...";
            case DOWNLOADING -> "Downloading  "+Math.round(progress()*100)+"%";
            case APPLYING -> "Closing...";
            default -> "Check again";
        };
        String cancel=installing(s) ? "Later" : "Back";
        if (!action.getMessage().getString().equals(label)) action.setMessage(Component.literal(label));
        if (!back.getMessage().getString().equals(cancel)) back.setMessage(Component.literal(cancel));
        action.active=!JugcraftUpdates.busy();
        back.active=s!=State.APPLYING;
        String text=JugcraftUpdates.message;
        if (!text.equals(lastText)) {
            lastText=text;
            detail=font.split(Component.literal(text),cardWidth-2*pad);
            scheduleNarration();
        }
    }

    private static float progress() { return Math.clamp(JugcraftUpdates.progress,0F,1F); }
    @Override public boolean shouldCloseOnEsc() { return JugcraftUpdates.state!=State.APPLYING; }
    @Override public void onClose() { if (shouldCloseOnEsc()) minecraft.gui.setScreen(parent); }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        extractPanorama(g,delta);
        g.fillGradient(0,0,width,height,0x88314651,0xd506101b);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        State s=JugcraftUpdates.state;
        int x=left+pad, right=left+cardWidth-pad, y=top+pad, bottom=top+cardHeight;
        int accent=s==State.ERROR ? 0xffff9882 : MINT;
        g.fill(left-3,top+3,left+cardWidth+3,bottom+5,0x75060811);
        frame(g,left,top,cardWidth,cardHeight,0xff62757b,0xff14222b);
        g.fill(left+1,top+1,left+cardWidth-1,top+3,accent);
        parcel(g,x,y+2);
        int label=x+43;
        g.text(font,"JUGCRAFT  /  "+heading(s),label,y,accent,false);
        String version=version(s);
        float scale=Math.min(compact ? 1.25F : 1.55F,(right-label)/(float)Math.max(1,font.width(version)));
        g.pose().pushMatrix();
        g.pose().translate(label,y+14).scale(scale,scale);
        g.text(font,version,0,0,PAPER,false);
        g.pose().popMatrix();
        y+=compact ? 35 : 40;
        if (installing(s) && !JugcraftUpdates.current.isBlank()) {
            String installed="Installed  "+JugcraftUpdates.current;
            if (font.width(installed)>right-x) {
                if (mx>=x && mx<right && my>=y && my<y+10)
                    g.setTooltipForNextFrame(Component.literal(installed),mx,my);
                installed=font.plainSubstrByWidth(installed,right-x-font.width("..."))+"...";
            }
            g.text(font,installed,x,y,MUTED,false);
            y+=compact ? 13 : 17;
        }
        g.fill(x,y,right,y+1,0xff364752);
        y+=compact ? 6 : 10;
        int limit=action.getY()-8;
        if (installing(s)) {
            int h=Math.max(36,notice.size()*11+14);
            limit-=h;
            frame(g,x,limit,right-x,h,0xff85603c,0xff392c22);
            clock(g,x+9,limit+h/2-10);
            int line=limit+(h-notice.size()*11)/2+1;
            for (var part:notice) {
                g.text(font,part,x+35,line,GOLD,false);
                line+=11;
            }
            limit-=compact ? 5 : 10;
        } else if (s!=State.ERROR) {
            g.text(font,"Updates keep your worlds and settings.",x,limit-12,MUTED,false);
            limit-=20;
        }
        if (s==State.DOWNLOADING) {
            g.fill(x,limit-5,right,limit,0xff354854);
            g.fill(x,limit-5,x+Math.round((right-x)*progress()),limit,MINT);
            limit-=10;
        }
        int lines=Math.min(detail.size(),Math.max(0,(limit-y)/11));
        for (int i=0;i<lines;i++) g.text(font,detail.get(i),x,y+i*11,PAPER,false);
        if (lines<detail.size() && mx>=x && mx<right && my>=top && my<action.getY())
            g.setTooltipForNextFrame(Component.literal(lastText),mx,my);
        super.extractRenderState(g,mx,my,delta);
    }

    private static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int edge,int fill) {
        g.fill(x,y,x+w,y+h,edge);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }

    /** A brass-bound pack with a mint download arrow, drawn on the same pixel grid as the controls. */
    private static void parcel(GuiGraphicsExtractor g,int x,int y) {
        frame(g,x,y+12,32,19,0xff301b16,0xff99562e);
        g.fill(x+1,y+13,x+31,y+16,0xffe6a150);
        g.fill(x+1,y+20,x+31,y+22,0xff542e21);
        for (int dx:new int[]{4,25}) {
            g.fill(x+dx,y+13,x+dx+3,y+30,0xffe4aa4d);
            g.fill(x+dx,y+13,x+dx+3,y+16,PAPER);
        }
        frame(g,x+13,y+20,6,6,0xff533521,GOLD);
        g.fill(x+13,y,x+19,y+10,MINT);
        for (int i=0;i<5;i++) g.fill(x+7+2*i,y+8+2*i,x+25-2*i,y+10+2*i,MINT);
    }

    private static void clock(GuiGraphicsExtractor g,int x,int y) {
        g.fill(x+5,y,x+15,y+20,GOLD);
        g.fill(x+2,y+2,x+18,y+18,GOLD);
        g.fill(x,y+5,x+20,y+15,GOLD);
        g.fill(x+5,y+2,x+15,y+18,0xff38281e);
        g.fill(x+2,y+5,x+18,y+15,0xff38281e);
        g.fill(x+9,y+4,x+11,y+12,PAPER);
        g.fill(x+11,y+10,x+15,y+12,PAPER);
    }

    private final class MenuButton extends Button {
        private final boolean primary;
        MenuButton(int x,int y,int w,boolean primary,OnPress press) {
            super(x,y,w,22,Component.empty(),press,DEFAULT_NARRATION);
            this.primary=primary;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            boolean focus=active && isHoveredOrFocused();
            int fill=!active ? 0xff27363f : primary ? (focus ? 0xffa7ffdd : MINT) : (focus ? 0xff405561 : 0xff263741);
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            frame(g,x,y,w,h,focus ? PAPER : primary && active ? 0xff469e8a : 0xff50626a,fill);
            if (focus) g.fill(x+1,y+1,x+w-1,y+2,PAPER);
            int color=!active ? MUTED : primary ? 0xff10292a : PAPER;
            g.text(font,getMessage(),x+(w-font.width(getMessage()))/2,y+(h-8)/2,color,false);
        }
    }
}
