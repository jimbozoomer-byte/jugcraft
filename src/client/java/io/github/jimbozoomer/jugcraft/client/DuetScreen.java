package io.github.jimbozoomer.jugcraft.client;

import static io.github.jimbozoomer.jugcraft.pharmacology.DreamDuet.*;
import io.github.jimbozoomer.jugcraft.pharmacology.DreamWorkshop;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The two lines are deliberately legible without hearing pitch or distinguishing colours. */
public final class DuetScreen extends Screen implements ScreenKit.Fitted {
    private static final int W=308,H=218,INK=0xff211a30,PAPER=0xffffebc2,BRASS=0xffefb662,
            AQUA=0xff8be3da,ROSE=0xffff9d91,MUTED=0xffc0afc5;
    private Sheet sheet;
    private int x,y,selected;
    private boolean closed;
    private static Component msg(String key,Object... args) { return DreamWorkshop.text("duet_"+key,args); }
    private static Component song(int n) { return msg(SONGS.get(n).name()); }
    private DuetScreen(Sheet sheet) {
        super(msg("title"));
        this.sheet=sheet;
    }
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Sheet.TYPE,(s,ctx)->{
            var gui=ctx.client().gui;
            if (s.open()) {
                gui.setScreen(new DuetScreen(s));
            } else if (gui.screen() instanceof DuetScreen view && view.sheet.id()==s.id() && s.ticket()>view.sheet.ticket()) {
                if (s.phase()==CLOSE) {
                    view.closed=true;
                    view.onClose();
                } else {
                    view.sheet=s;
                    if (s.phase()!=CHOOSE) view.selected=s.song();
                    view.rebuildWidgets();
                }
            }
        });
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public ScreenRectangle panelArea() { return new ScreenRectangle(x,y,W,H); }
    @Override public void removed() {
        if (!closed && ClientPlayNetworking.canSend(Input.TYPE)) send(LEAVE,0);
        closed=true;
        super.removed();
    }
    private void send(int action,int n) { ClientPlayNetworking.send(sheet.input(action,n)); }
    private boolean known(int i) { return (sheet.known()&(1<<i))!=0; }
    private Button button(int a,int b,int w,int h,Component label,Runnable action) {
        return addRenderableWidget(new Button(x+a,y+b,w,h,label,v->action.run(),message->message.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
                int left=getX(),top=getY();
                boolean focus=active && (isHovered() || isFocused());
                int fill=!active?0xff30283b:focus?0xff694861:0xff483851;
                boolean target=sheet.myTurn() && b==141 && a==32+50*SONGS.get(selected).key(sheet.step());
                if (target) fill=0xff874427;
                g.fill(left,top,left+w,top+h,fill);
                g.fill(left,top+h-2,left+w,top+h,target?BRASS:active?0xff98755f:0xff403348);
                if (focus || target) g.outline(left,top,w,h,target?BRASS:AQUA);
                g.text(font,label,left+(w-font.width(label))/2,top+(h-8)/2,active?PAPER:MUTED,false);
            }
        });
    }
    @Override protected void init() {
        x=(width-W)/2;y=(height-H)/2;
        button(W-27,6,18,16,Component.literal("×"),this::onClose);
        if (sheet.phase()==CHOOSE) {
            for (int i=0;i<SONGS.size();i++) {
                int n=i;
                button(12,39+i*23,106,21,Component.literal(known(n)?"+ ":"· ").append(song(n)),
                        ()->{selected=n;rebuildWidgets();}).active=n!=selected;
            }
            button(127,116,78,20,msg("solo"),()->send(SOLO,selected));
            button(208,116,87,20,msg("offer"),()->send(OFFER,selected)).active=sheet.invite()<0;
            button(127,139,168,20,msg("print"),()->send(PRINT,selected)).active=known(selected);
            if (sheet.invite()>=0) button(12,180,284,20,msg("join",song(sheet.invite())),()->send(JOIN,sheet.invite()));
        } else {
            button(12,189,100,18,msg(sheet.phase()==LEAD || sheet.phase()==ANSWER?"leave":"back"),()->send(BACK,0));
            if (sheet.phase()==LEARNT) {
                button(117,189,178,18,msg("print"),()->send(PRINT,selected));
            } else if (sheet.phase()!=WAIT) for (int i=0;i<5;i++) {
                int n=i;
                button(32+i*50,141,44,28,Component.literal(Integer.toString(i+1)),()->send(KEY,n)).active=sheet.myTurn();
            }
        }
    }
    @Override public boolean keyPressed(KeyEvent event) {
        int digit=event.key()-49;
        if (sheet.myTurn() && digit>=0 && digit<5) {send(KEY,digit);return true;}
        return super.keyPressed(event);
    }
    private void line(GuiGraphicsExtractor g,Component text,int a,int b,int color) {
        g.text(font,text,x+a,y+b,color,false);
    }
    private void centre(GuiGraphicsExtractor g,Component text,int a,int b,int color) {
        line(g,text,a-font.width(text)/2,b,color);
    }
    private void wrap(GuiGraphicsExtractor g,Component text,int a,int b,int w) {
        for (var row:font.split(text,w)) {g.text(font,row,x+a,y+b,MUTED,false);b+=10;}
    }
    private Component feedback(String fallback) { return msg(sheet.notice()==0?fallback:"notice_"+sheet.notice()); }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        super.extractBackground(g,mx,my,delta);
        g.fill(x,y,x+W,y+H,INK);
        g.outline(x+2,y+2,W-4,H-4,0xffae7951);
        line(g,title,12,11,BRASS);
        if (sheet.phase()==CHOOSE) {
            line(g,msg("count",Integer.bitCount(sheet.known())),174,11,AQUA);
            line(g,msg("book"),13,27,MUTED);
            g.fill(x+125,y+37,x+296,y+112,0xff30263e);
            g.item(new ItemStack(box(selected)),x+133,y+44);
            line(g,song(selected),157,49,BRASS);
            wrap(g,msg(known(selected)?"again":"start"),134,68,153);
            if (sheet.invite()<0) wrap(g,msg("pair"),14,181,276);
            if (sheet.notice()!=0) centre(g,feedback("start"),210,165,sheet.notice()==5?AQUA:ROSE);
            return;
        }
        centre(g,song(selected),200,11,PAPER);
        if (sheet.phase()==WAIT) {
            centre(g,msg("waiting"),154,53,BRASS);
            g.item(new ItemStack(desk),x+146,y+75);
            wrap(g,msg("invite"),55,112,198);
            return;
        }
        boolean done=sheet.phase()==LEARNT;
        centre(g,msg(done?"learned":sheet.phase()==ECHO?"with_echo":sheet.phase()==LEAD?"you_call":"you_reply"),154,32,BRASS);
        g.fill(x+10,y+48,x+298,y+113,0xff151324);
        for (int row=0;row<2;row++) {
            int yy=65+30*row;
            line(g,msg(row==0?"call":"reply"),16,yy-4,row==0?BRASS:AQUA);
            g.fill(x+57,y+yy,x+290,y+yy+1,0xff594555);
        }
        for (int i=0;i<LENGTH;i++) {
            int a=66+i*19,b=65+30*(i%2);
            boolean now=i==sheet.step();
            if (now) g.outline(x+a-9,y+51,19,59,BRASS);
            g.fill(x+a-7,y+b-8,x+a+8,y+b+8,now?BRASS:i<sheet.step()?0xff345550:0xff382c48);
            centre(g,Component.literal(Integer.toString(SONGS.get(selected).key(i)+1)),a,b-4,now?INK:PAPER);
            if (i<sheet.step()) g.fill(x+a-4,y+b+6,x+a+5,y+b+7,AQUA);
        }
        if (done) {
            centre(g,feedback("saved"),154,127,sheet.notice()>0 && sheet.notice()<5?ROSE:AQUA);
            wrap(g,msg("copy"),26,152,254);
        } else {
            var cue=sheet.myTurn()?msg(sheet.notice()==1?"retry":"play",SONGS.get(selected).key(sheet.step())+1)
                    :msg(sheet.phase()==ECHO?"listen":"partner");
            centre(g,cue,154,121,sheet.notice()==1?ROSE:AQUA);
            line(g,msg("untimed"),121,194,MUTED);
        }
    }
}
