package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.space.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.space.PressureMenu.*;

final class PressureScreen extends FittedContainerScreen<PressureMenu> {
    private static final int DARK=0xff101a2b, PANEL=0xff1d2b40, LINE=0xff384f66,
            WHITE=0xfffff2d6, MUTED=0xffb1c2cf, GREEN=0xff7be1bc, BLUE=0xff73caff, GOLD=0xffffbb63, RED=0xffff9070;
    PressureScreen(PressureMenu m,Inventory inv,Component title) {
        super(m,inv,title,WIDTH,HEIGHT);
        titleLabelY=inventoryLabelY=10000;
    }
    private boolean marker(int x,int y) {
        return menu.opening()!=null && x>=155 && x<244 && y>=149 && y<169;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (e.button()==InputConstants.MOUSE_BUTTON_LEFT && marker((int)(e.x()/scale())-leftPos,(int)(e.y()/scale())-topPos)
                && minecraft.gameMode!=null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
            return true;
        }
        return super.mouseClicked(e,twice);
    }
    private void box(GuiGraphicsExtractor g,int x,int y,int w,int h,int color) {
        g.fill(x,y,x+w,y+h,color);
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int color) {
        g.text(font,s,x,y,color,false);
    }
    private void right(GuiGraphicsExtractor g,String s,int x,int y,int color) {
        text(g,s,x-font.width(s),y,color);
    }
    private void bar(GuiGraphicsExtractor g,int x,int y,int width,int percent,int color) {
        box(g,x,y,width,6,LINE);
        box(g,x,y,Math.clamp(width*percent/100,0,width),6,color);
    }
    private String titleLine() {
        if (!menu.vacuum()) return "Outside atmosphere";
        return switch(menu.seal()) {
            case CLOSED -> menu.safe() ? "Breathable" : "Keep suit sealed";
            case BREACH -> "Open to vacuum";
            case BLOCKED -> "Vent obstructed";
            case UNKNOWN -> "Boundary unloaded";
            case OVERSIZE -> "Room too large";
            case WAITING -> "Checking hull";
        };
    }
    private String advice() {
        if (!menu.vacuum()) return "Use in orbit or on an airless world.";
        return switch(menu.seal()) {
            case BREACH -> "Seal the opening and close exterior doors.";
            case BLOCKED -> "Leave the grille facing open cabin space.";
            case UNKNOWN -> "Load the entire hull to resume the check.";
            case OVERSIZE -> "Divide into rooms of up to 1,024 cells.";
            case WAITING -> "Waiting for the next pressure reading.";
            case CLOSED -> menu.water()==0 && menu.oxygen()==0 ? "Add water or pipe in oxygen."
                    : menu.power()<(menu.oxygen()>0 ? LifeSupport.OXYGEN_COST : LifeSupport.COST) ? "Connect a charged battery or generator."
                    : menu.spare()>=Suit.CAPACITY*Atmosphere.BREATH ? "Use an empty cylinder here to fill it."
                    : "Keep 1,440 spare air to fill a cylinder.";
        };
    }
    @Override protected void background(GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.pose().pushMatrix();
        g.pose().translate(leftPos,topPos);
        box(g,0,0,WIDTH,HEIGHT,LINE);
        box(g,1,1,WIDTH-2,HEIGHT-2,PANEL);
        box(g,2,2,WIDTH-4,27,DARK);
        box(g,11,10,3,11,BLUE);
        text(g,"LIFE SUPPORT",20,12,WHITE);
        int status=menu.safe() ? GREEN : menu.seal()==Atmosphere.Seal.BREACH ? RED : GOLD;
        right(g,titleLine(),244,12,status);

        text(g,"Cabin pressure",12,39,WHITE);
        boolean closed=menu.seal()==Atmosphere.Seal.CLOSED;
        right(g,closed ? menu.pressure()+"%" : "--",244,39,status);
        bar(g,12,53,232,menu.pressure(),status);
        box(g,104,51,1,10,WHITE);
        text(g,closed ? menu.volume()+" cells" : "Hull survey",12,65,MUTED);
        right(g,"Breathing limit 40%",244,65,MUTED);
        text(g,"Battery",12,82,WHITE);
        text(g,"Oxygen",94,82,WHITE);
        text(g,"Water",176,82,WHITE);
        bar(g,12,95,68,100*menu.power()/LifeSupport.BATTERY,GOLD);
        bar(g,94,95,68,100*menu.oxygen()/LifeSupport.TANK,GREEN);
        bar(g,176,95,68,100*menu.water()/LifeSupport.TANK,BLUE);
        text(g,menu.power()+" JE",12,108,GOLD);
        text(g,menu.oxygen()+" mB",94,108,GREEN);
        text(g,menu.water()+" mB",176,108,BLUE);
        box(g,10,126,236,44,DARK);
        if (closed) {
            text(g,"Air  +"+menu.made()+"/s   -"+menu.demand()+"/s",16,133,WHITE);
            right(g,menu.draw()+" JE/s here",239,133,GOLD);
            text(g,menu.air()+" stored",16,148,BLUE);
            String remaining=menu.demand()==0 ? "No crew draw" : !menu.safe() ? "Use suit air"
                    : Suit.clock(menu.offlineSeconds())+(menu.onReserve() ? " on reserve" : " if offline");
            right(g,remaining,239,148,menu.onReserve() ? GOLD : MUTED);
        } else {
            text(g,menu.opening()==null ? titleLine() : "Check "+menu.opening().toShortString(),16,134,status);
            text(g,"Use a charged suit.",16,155,MUTED);
            if (menu.opening()!=null) {
                box(g,155,149,89,20,marker(mx-leftPos,my-topPos) ? WHITE : GOLD);
                text(g,"Mark opening",165,155,DARK);
            }
        }
        text(g,advice(),12,178,WHITE);
        g.pose().popMatrix();
    }
}
