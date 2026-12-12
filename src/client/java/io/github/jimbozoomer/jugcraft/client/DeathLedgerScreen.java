package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.grave.DeathLedger;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import static io.github.jimbozoomer.jugcraft.grave.DeathLedger.*;

/** A bound folio. Only the open page crosses the network, and every purchase requires a deliberate second click. */
final class DeathLedgerScreen extends AbstractContainerScreen<DeathLedger> {
    private static final Identifier FRAME=Jugcraft.id("textures/gui/death_ledger.png");
    private static final int INK=0xff332333, MUTED=0xff624a42, GOLD=0xffffd887, PALE=0xffffebc6;
    private final View v;

    DeathLedgerScreen(DeathLedger menu, Inventory inventory, Component title) {
        super(menu,inventory,title,304,218);
        v=menu.view;
    }

    private static String coins(long n) { return String.format(Locale.ROOT,"%,d Jugs",n); }
    private static String world(Row row) {
        String name=row.world().substring(row.world().indexOf(':')+1).replace('_',' ');
        if (name.equals("the nether")) return "The Nether";
        if (name.equals("the end")) return "The End";
        return Character.toUpperCase(name.charAt(0))+name.substring(1);
    }
    private String fit(String s,int width) {
        return font.width(s)<=width ? s : font.plainSubstrByWidth(s,width-7)+"…";
    }

    @Override protected void init() {
        super.init();
        if (v.detail()) {
            var row=v.rows().getFirst();
            button(14,188,56,"Cancel",BACK,true);
            button(173,188,117,row.fee()==0?"Reclaim":"Pay and reclaim",PAY,v.missing()==0 && v.balance()>=row.fee());
        } else {
            for (int i=0;i<v.rows().size();i++) {
                var row=v.rows().get(i);
                addRenderableWidget(new Action(14,55+i*29,276,27,world(row)+" "+row.coordinates(),SELECT+i));
            }
            button(231,188,59,"Close",-1,true);
        }
        if (v.pages()>1) {
            int start=v.detail()?78:14;
            button(start,188,20,"<",PREV,v.page()>0);
            button(start+67,188,20,">",NEXT,v.page()+1<v.pages());
        }
    }

    private void button(int x,int y,int width,String title,int action,boolean enabled) {
        var button=new Action(x,y,width,20,title,action);
        button.active=enabled;
        addRenderableWidget(button);
    }

    private final class Action extends AbstractButton {
        private final int action;
        Action(int x,int y,int w,int h,String label,int action) {
            super(DeathLedgerScreen.this.leftPos+x,DeathLedgerScreen.this.topPos+y,w,h,Component.literal(label));
            this.action=action;
        }
        @Override public void onPress(InputWithModifiers input) {
            if (action<0) onClose();
            else minecraft.gameMode.handleInventoryButtonClick(menu.containerId,action);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean hot=isHoveredOrFocused() && active;
            if (action>=SELECT) {
                var row=v.rows().get(action-SELECT);
                g.fill(x,y,x+w,y+h,hot?0xff784961:0xffb89a70);
                g.fill(x+1,y+1,x+w-1,y+h-1,hot?0xffffedc8:0xffead2a4);
                g.fill(x+1,y+1,x+3,y+h-1,hot?0xff874868:0xff835978);
                String serial="#"+row.serial().substring(0,6);
                g.text(font,fit(world(row),107-font.width(serial)),x+7,y+4,INK,false);
                right(g,serial,x+112,y+4,MUTED);
                g.text(font,fit(row.coordinates(),107),x+7,y+15,MUTED,false);
                if (mx>=x+6 && mx<x+114 && my>=y && my<y+27)
                    g.setTooltipForNextFrame(font,Component.literal(world(row)+" "+row.coordinates()+" #"+row.serial()),mx,my);
                for (int j=0;j<row.icons().size();j++) icon(g,row.icons().get(j),x+119+19*j,y+5,mx,my);
                right(g,row.count()+" items",x+w-21,y+4,INK);
                right(g,row.fee()==0?"Free":coins(row.fee()),x+w-21,y+15,MUTED);
                g.text(font,">",x+w-12,y+10,INK,false);
                return;
            }
            g.fill(x,y,x+w,y+h,hot?0xffffdd96:active?0xffac8965:0xff5e5163);
            g.fill(x+1,y+1,x+w-1,y+h-1,hot?0xff704366:action==PAY && active?0xff673455:0xff36293f);
            String text=getMessage().getString();
            g.text(font,text,x+(w-font.width(text))/2,y+6,active?PALE:0xff9a8c9f,false);
        }
    }

    private void right(GuiGraphicsExtractor g,String s,int x,int y,int color) {
        g.text(font,s,x-font.width(s),y,color,false);
    }

    private void icon(GuiGraphicsExtractor g,ItemStack stack,int x,int y,int mx,int my) {
        g.item(stack,x,y);
        g.itemDecorations(font,stack,x,y);
        if (mx>=x && mx<x+16 && my>=y && my<y+16) g.setTooltipForNextFrame(font,stack,mx,my);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my) {}

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int x=leftPos,y=topPos;
        g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x,y,0,0,304,218,304,218);
        g.text(font,"DEATH’S OFFICE",x+41,y+10,GOLD,false);
        g.text(font,v.detail()?"Recovery receipt":"Unclaimed graves",x+41,y+21,PALE,false);
        right(g,"Your balance",x+286,y+10,0xffc7b5d5);
        right(g,coins(v.balance()),x+286,y+21,GOLD);
        if (v.pages()>1) {
            String page=(v.page()+1)+" / "+v.pages();
            int mid=v.detail()?121:57;
            g.text(font,page,x+mid-font.width(page)/2,y+194,PALE,false);
        }
        if (!v.detail()) {
            String hint=v.message().isEmpty()?"Choose a grave. Collecting it in person is free.":v.message();
            g.text(font,fit(hint,270),x+17,y+43,INK,false);
            if (font.width(hint)>270 && my>=y+39 && my<y+54) g.setTooltipForNextFrame(font,Component.literal(hint),mx,my);
            if (v.rows().isEmpty()) {
                g.text(font,"The ledger is clear.",x+96,y+97,INK,false);
                g.text(font,"You have no unclaimed graves.",x+74,y+113,MUTED,false);
            }
            return;
        }
        Row row=v.rows().getFirst();
        g.text(font,fit(world(row)+"   "+row.coordinates(),188),x+17,y+46,INK,false);
        right(g,"#"+row.serial().substring(0,8),x+287,y+46,MUTED);
        if (mx>x+221 && my>=y+42 && my<y+57) g.setTooltipForNextFrame(font,Component.literal(row.serial()),mx,my);
        g.fill(x+17,y+58,x+287,y+59,0xffb39368);
        for (int i=0;i<SLOTS;i++) {
            int sx=x+18+i%8*21,sy=y+66+i/8*21;
            g.fill(sx-2,sy-2,sx+17,sy+17,0xffad8c66);
            g.fill(sx-1,sy-1,sx+17,sy+17,0xffddc399);
            if (i<row.icons().size()) icon(g,row.icons().get(i),sx,sy,mx,my);
        }
        g.text(font,"Remaining",x+200,y+69,MUTED,false);
        g.text(font,row.count()+" items",x+200,y+81,INK,false);
        g.text(font,"Recovery fee",x+200,y+100,MUTED,false);
        g.text(font,row.fee()==0?"Free":coins(row.fee()),x+200,y+112,INK,false);
        g.fill(x+17,y+133,x+287,y+134,0xffb39368);
        g.text(font,"You get the items on all pages. The grave",x+18,y+140,INK,false);
        g.text(font,"disappears. Your equipment stays on.",x+18,y+150,INK,false);
        String warning=v.missing()>0?"Free "+v.missing()+" more inventory "+(v.missing()==1?"slot":"slots")+" and reopen."
                :v.balance()<row.fee()?"You need "+coins(row.fee()-v.balance())+" more.":"";
        g.text(font,warning,x+18,y+163,0xff87213a,false);
    }
}
