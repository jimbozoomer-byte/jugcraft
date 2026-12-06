package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.snowmobile.RaceBoard;
import io.github.jimbozoomer.jugcraft.snowmobile.RaceCourse;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Read-only course snapshot, including the reader's best even outside the first ten. */
public final class RaceBoardScreen extends Screen {
    private static final int WHITE=0xffeefaff, MUTED=0xffa5bdca, ICE=0xff74e9fb, DARK=0xff102432;
    private static final int[] STRIPES={0xffdfac66,0xffb6ca81,0xff52e6cf,0xffffa94a,0xffce92ff,0xff9ac3ef};
    private final RaceBoard.View view;
    private int tab,x,y,w,h,row;

    private RaceBoardScreen(RaceBoard.View view) {
        super(Component.literal("Ice racing   /   "+view.edition()));
        this.view=view;
        tab=view.selected();
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RaceBoard.View.TYPE,(v,ctx)->{
            var mc=ctx.client();
            if (mc.level!=null && mc.player!=null) mc.gui.setScreen(new RaceBoardScreen(v));
        });
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        w=Math.min(372,width-10);
        row=Math.clamp((height-88)/10,9,17);
        h=80+10*row;
        x=(width-w)/2;
        y=(height-h)/2;
        addRenderableWidget(new RaceButton(x+w-25,y+5,19,17,"×",ICE,()->false,this::onClose));
        for (int i=0;i<RaceBoard.CLASSES.size();i++) {
            final int index=i;
            addRenderableWidget(new RaceButton(edge(i),y+30,edge(i+1)-edge(i)-2,17,
                RaceBoard.CLASSES.get(i).equals("Chest boat")?"Chest":RaceBoard.CLASSES.get(i),STRIPES[i],()->tab==index,()->tab=index));
        }
    }

    private int edge(int i) { return x+6+(w-10)*i/RaceBoard.CLASSES.size(); }

    @Override public Component getNarrationMessage() {
        var t=view.tables().get(tab);
        var message=getTitle().copy().append(" "+RaceBoard.CLASSES.get(tab)+" "+view.summary());
        for (var r:t.rows()) message.append(" "+r.rank()+" "+r.name()+" "+RaceCourse.time(r.time()));
        if (t.personal().mine()) message.append(" Your best "+RaceCourse.time(t.personal().time()));
        return message;
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xaa06121e);
    }

    private void right(GuiGraphicsExtractor g,String text,int top,int color) {
        g.text(font,text,x+w-12-font.width(text),top,color,false);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        var table=view.tables().get(tab);
        g.fill(x+2,y+3,x+w+2,y+h+3,0x8805080a);
        g.fill(x,y,x+w,y+h,0xff426578);
        g.fill(x+1,y+1,x+w-1,y+h-1,DARK);
        g.fill(x,y,x+w,y+2,ICE);
        for (int a=0;a<4;a++) for (int b=0;b<3;b++) if ((a+b)%2==0)
            g.fill(x+9+a*4,y+9+b*4,x+13+a*4,y+13+b*4,WHITE);
        g.text(font,font.plainSubstrByWidth(view.edition(),w-65),x+32,y+7,WHITE,false);
        g.text(font,font.plainSubstrByWidth(view.summary(),w-65),x+32,y+18,MUTED,false);
        for (int i=0;i<RaceBoard.CLASSES.size();i++) g.fill(edge(i),y+47,edge(i+1)-2,y+(i==tab?50:48),STRIPES[i]);
        g.text(font,"#      DRIVER",x+12,y+54,MUTED,false);
        right(g,RaceBoard.CLASSES.get(tab)+"   /   "+table.total()+" driver"+(table.total()==1?"":"s"),y+54,STRIPES[tab]);
        for (int i=0;i<10;i++) {
            int top=y+64+row*i, text=top+(row-8)/2;
            if (i%2==0) g.fill(x+6,top,x+w-6,top+row,0xff172f40);
            if (i>=table.rows().size()) continue;
            var r=table.rows().get(i);
            if (r.mine()) g.fill(x+6,top,x+w-6,top+row,0xff145062);
            int ink=r.rank()==1?0xffffd373:r.mine()?ICE:WHITE;
            g.text(font,""+r.rank(),x+12,text,ink,false);
            g.text(font,font.plainSubstrByWidth(r.name()+(r.mine()?"  (you)":""),w-141),x+38,text,ink,false);
            right(g,RaceCourse.time(r.time()),text,ink);
        }
        if (table.total()==0) {
            String hint="Finish a run to set the first time.";
            g.text(font,hint,x+(w-font.width(hint))/2,y+60+5*row,MUTED,false);
        }
        g.fill(x+1,y+h-16,x+w-1,y+h-1,0xff193c50);
        g.text(font,"YOUR BEST",x+12,y+h-12,ICE,false);
        var me=table.personal();
        right(g,me.mine()?"#"+me.rank()+"    "+RaceCourse.time(me.time()):"No time yet",y+h-12,WHITE);
        super.extractRenderState(g,mx,my,delta);
    }
}
