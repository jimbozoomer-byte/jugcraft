package io.github.jimbozoomer.jugcraft.client;



import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;


abstract class FactoryPage extends Screen implements ScreenKit.Fitted {
    int x,y,w,h;
    FactoryPage(Component title) { super(title); }
    @Override public ScreenRectangle panelArea() { return new ScreenRectangle(x,y,w,h); }
    @Override public boolean isPauseScreen() { return false; }
    static final int BG=0xff101c23, PANEL=0xff1a2b35, FACE=0xff233a45,
            GOLD=0xffffd17b, SKY=0xff8ed0fb, MINT=0xff94e7bb, WHITE=0xfff4efde, DIM=0xffadbec5;
    Key key(int a,int b,int width,int height,String label,Runnable run) {
        return addRenderableWidget(new Key(x+a,y+b,width,height,run)).label(label,"",label,ItemStack.EMPTY,WHITE);
    }

    void text(GuiGraphicsExtractor g,String value,int a,int b,int colour,int limit) {
        g.text(font,ScreenKit.fit(font,value,Math.max(1,limit)),a,b,colour,false);
    }

    final class Key extends Button {
        ItemStack icon=ItemStack.EMPTY;
        String sub="",badge="",tail="";
        int colour;
        boolean chosen;
        Key(int x,int y,int w,int h,Runnable run) {
            super(x,y,w,h,Component.empty(),button->run.run(),DEFAULT_NARRATION);
        }
        void tip(String s) { setTooltip(Tooltip.create(Component.literal(s))); }
        Key label(String s,String line,String tip,ItemStack icon,int colour) {
            setMessage(Component.literal(s));
            tip(tip);
            this.icon=icon;
            this.colour=colour;
            sub=line;
            return this;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt) {
            int a=getX(),b=getY();
            boolean hover=active && (isHovered()||isFocused());
            g.fill(a,b,a+width,b+height,chosen?0xff235951:hover?0xff395565:active?FACE:PANEL);
            if(chosen)g.fill(a,b,a+2,b+height,MINT);
            if(hover)g.outline(a,b,width,height,GOLD);
            String label=getMessage().getString();
            int start=a+5;
            if(!icon.isEmpty()) {
                g.item(icon,start,b+(height-16)/2);
                start+=21;
            }
            if(!badge.isEmpty()) {
                text(g,badge,start,b+(height-8)/2,colour,40);
                start+=Math.max(21,font.width(badge)+4);
            } else if(icon.isEmpty() && sub.isEmpty())start=Math.max(a+2,a+(width-font.width(label))/2);
            int space=a+width-start-2;
            if(!tail.isEmpty()) {
                int length=font.width(tail);
                space-=length+8;
                g.text(font,tail,a+width-length-6,b+(height-8)/2,colour,false);
            }
            text(g,label,start,b+(sub.isEmpty()?(height-8)/2:4),!active?DIM:badge.isEmpty()?colour:WHITE,space);
            if(!sub.isEmpty())text(g,sub,start,b+15,chosen?WHITE:DIM,space);
        }
    }
}
