package io.github.jimbozoomer.jugcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import static io.github.jimbozoomer.jugcraft.space.FlightMenu.*;

/** Navigation occupies the left rail. The hold and the backpack always stay on the same grid. */
final class FlightScreen extends FittedContainerScreen<FlightMenu> {
    private static final Identifier CARDS=Jugcraft.id("textures/gui/wayfarer_chart.png");
    private static final Identifier BELT_CARD=Jugcraft.id("textures/gui/wayfarer_belt.png");
    private static final Identifier VENUS_CARD=Jugcraft.id("textures/gui/wayfarer_venus.png");
    private static final int DARK=0xff101a2b, PANEL=0xff1d2b40, LINE=0xff384f66,
            WHITE=0xfffff2d6, FAINT=0xffb1c2cf, CYAN=0xff7be1db, AMBER=0xffffbb63, RED=0xffff9070;
    private static final int NONE=-1;

    FlightScreen(FlightMenu menu,Inventory inv,Component title) {
        super(menu,inv,title,WIDTH,HEIGHT);
        titleLabelY=inventoryLabelY=10000;
    }

    private static int row(Port port) { return 31+port.ordinal()*26; }

    private int action(int x,int y) {
        if (x<8 || x>=118) return NONE;
        if (y>=191 && y<213) {
            if (menu.busy()) return CANCEL;
            if (menu.target()==null || menu.captain() && menu.check()!=Lander.Check.OK) return NONE;
            return menu.confirmAction();
        }
        if (menu.busy() || !menu.captain()) return NONE;
        if (y>=215 && y<234 && menu.current()==Port.ORBIT) return ANCHOR;
        for (Port port : Port.values()) {
            int top=row(port);
            if (port!=menu.current() && y>=top && y<top+24) return port.chartButton();
        }
        return NONE;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
        int n=action((int)Math.floor(event.x()/scale()-leftPos),(int)Math.floor(event.y()/scale()-topPos));
        if (event.button()==InputConstants.MOUSE_BUTTON_LEFT && n!=NONE && minecraft.gameMode!=null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,n);
            return true;
        }
        return super.mouseClicked(event,twice);
    }

    private void box(GuiGraphicsExtractor g,int x,int y,int w,int h,int col) {
        g.fill(x,y,x+w,y+h,col);
    }
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int color) {
        g.text(font,text,x,y,color,false);
    }
    private void center(GuiGraphicsExtractor g,String text,int y,int color) {
        label(g,text,63-font.width(text)/2,y,color);
    }

    private String status() {
        if (menu.busy()) return menu.countdown()>0 ? "Liftoff in "+menu.countdown()+" s" : "Climbing to transfer";
        if (menu.target()==null) {
            if (menu.approaching()) return "Landing assist active";
            return menu.captain() ? "Select a destination" : "Pilot selects the route";
        }
        return switch(menu.check()) {
            case WORLD -> "Route unavailable";
            case SAME, CHANGED -> "Choose another route";
            case PILOT -> "Pilot seat is empty";
            case PAD -> "Return to the launch pad";
            case FUEL -> "Load orbital fuel first";
            case SUIT -> "Crew need suits and 2 min of air";
            case CREW -> "Waiting for passenger consent";
            case ARRIVAL -> "No open landing site";
            case BLOCKED -> "Clear space above the ship";
            case OK -> "Cleared for "+menu.target().title;
        };
    }

    private void fuelLine(GuiGraphicsExtractor g) {
        var plan=menu.fuelPlan();
        int loaded=plan.loaded(), stored=plan.stored();
        String text;
        int color=CYAN;
        if (loaded==0) {
            text=stored==0 ? "No fuel • 1 per flight" : "Load fuel from cargo ("+stored+")";
            color=RED;
        } else if (plan.oneWay()) {
            text="No return fuel in hold";
            color=RED;
        } else if (plan.reloadForReturn()) {
            text="Return fuel in cargo ("+stored+")";
            color=AMBER;
        } else if (plan.destination()==null) {
            text=loaded+" loaded • "+stored+" in cargo";
            color=FAINT;
        } else if (loaded==1 && stored==0) {
            text="Last fuel • Going home";
        } else {
            text=stored>0 ? (loaded-1)+" left • "+stored+" in cargo" : (loaded-1)+" fuel left after flight";
        }
        label(g,font.plainSubstrByWidth(text,162),132,89,color);
    }

    @Override protected void background(GuiGraphicsExtractor g,int mx,int my,float delta) {
        int hover=action(mx-leftPos,my-topPos);
        g.pose().pushMatrix();
        g.pose().translate(leftPos,topPos);
        box(g,0,0,WIDTH,HEIGHT,LINE);
        box(g,1,1,WIDTH-2,HEIGHT-2,PANEL);
        box(g,2,2,122,HEIGHT-4,DARK);
        box(g,8,11,3,12,AMBER);
        label(g,"WAYFARER",17,9,WHITE);
        label(g,"Flight chart",17,20,FAINT);
        for (Port port : Port.values()) {
            int i=port.ordinal(), y=row(port);
            boolean here=menu.current()==port, target=menu.target()==port;
            int accent=target ? AMBER : here ? CYAN : FAINT;
            box(g,8,y,110,24,hover==port.chartButton() ? WHITE : target || here ? accent : LINE);
            if(port==Port.BELT || port==Port.VENUS)g.blit(RenderPipelines.GUI_TEXTURED,port==Port.VENUS ? VENUS_CARD : BELT_CARD,9,y+1,0,5,108,22,108,33);
            else g.blit(RenderPipelines.GUI_TEXTURED,CARDS,9,y+1,0,33*i+6,108,22,108,132);
            label(g,port.title,50,y+3,WHITE);
            label(g,here ? "Here" : target ? "Selected" : "1 fuel",50,y+13,accent);
        }
        String go=menu.busy() ? "Cancel launch" : menu.captain() ? "Launch" : menu.ready() && menu.target()!=null ? "Withdraw consent" : "Confirm route";
        int button=action(30,196);
        box(g,8,191,110,22,button==NONE ? LINE : hover==button ? WHITE : menu.busy() ? RED : AMBER);
        center(g,go,198,button==NONE ? FAINT : DARK);

        label(g,menu.captain() ? "PILOT" : "PASSENGER",132,10,CYAN);
        String heading="Y "+menu.altitude()+"   "+menu.heading()+"°";
        label(g,heading,293-font.width(heading),10,FAINT);
        box(g,132,22,161,1,LINE);
        for (int i=0;i<2;i++) {
            int x=132+i*82;
            label(g,i==0 ? "Pilot" : "Passenger",x,29,FAINT);
            String air=menu.crew(i==1);
            label(g,air,x,41,air.equals("Unsealed") ? RED : WHITE);
        }
        box(g,131,55,163,18,DARK);
        String message=status();
        int color=menu.busy() || menu.target()==null || menu.check()==Lander.Check.OK ? CYAN : AMBER;
        label(g,font.plainSubstrByWidth(message,158),135,60,color);
        var card=menu.getSlot(BerthCard.SLOT).getItem();
        var berth=BerthCard.read(card);
        boolean routed=berth!=null && berth.port()==menu.target();
        String line=routed ? berth.label() : card.is(Spaceflight.CARD) && berth==null ? "Blank card • Use on plating"
                : berth!=null ? "Card for "+berth.port().title+" only" : "Automatic arrival";
        label(g,font.plainSubstrByWidth(line,162),132,77,routed ? CYAN : FAINT);
        fuelLine(g);
        if (menu.current()==Port.ORBIT) {
            box(g,8,215,110,19,hover==ANCHOR ? LINE : PANEL);
            center(g,"Place hull below",221,menu.captain() && !menu.busy() ? CYAN : FAINT);
        } else if (routed) label(g,font.plainSubstrByWidth(card.getHoverName().getString(),108),10,222,CYAN);
        else label(g,"/flightguide",12,222,FAINT);
        label(g,"Fuel",131,101,AMBER);
        label(g,menu.captain() ? "Cargo" : "Cargo   /   View only",161,101,FAINT);
        label(g,"Berth",268,101,CYAN);
        label(g,"Backpack",132,137,FAINT);
        for (var slot : menu.slots) {
            box(g,slot.x-1,slot.y-1,18,18,slot.index==0 ? AMBER : slot.index==BerthCard.SLOT ? CYAN : LINE);
            box(g,slot.x,slot.y,16,16,DARK);
        }
        g.pose().popMatrix();
    }
}
