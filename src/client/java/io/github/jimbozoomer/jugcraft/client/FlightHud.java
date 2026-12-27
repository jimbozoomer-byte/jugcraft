package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.space.*;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;

/** Suit gauge and a last-exit bearing. Only shown on a flight or beyond the atmosphere. */
final class FlightHud {
    private static final int WHITE=0xfffff2d6,TEAL=0xff7be1db,AMBER=0xffffbb63,RED=0xffff8069,FAINT=0xffb1c2cf;
    private static final String[] POINTS={"S","SW","W","NW","N","NE","E","SE"};
    private static boolean visible=true;
    private static FlightReading reading;
    private static java.lang.ref.WeakReference<ClientLevel> world=new java.lang.ref.WeakReference<>(null);
    private static long tick;

    static void register() {
        DustWeather.register();
        ClientPlayNetworking.registerGlobalReceiver(FlightReading.TYPE,(packet,ctx)->{
            var level=Minecraft.getInstance().level;
            if (level==null || Port.at(level)!=packet.port()) return;
            world=new java.lang.ref.WeakReference<>(level);
            tick=level.getGameTime();
            reading=packet;
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,access)->dispatcher.register(
                ClientCommands.literal("flighthud").executes(ctx->{
                    visible=!visible;
                    ctx.getSource().sendFeedback(Component.literal("Flight instruments "+(visible ? "on" : "off")));
                    return 1;
                })));
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,Jugcraft.id("wayfarer"),FlightHud::draw);
    }

    private static String direction(double yaw) {
        return POINTS[Math.floorMod((int)Math.floor((yaw+22.5)/45),8)];
    }
    private static void drawBearing(GuiGraphicsExtractor g,Minecraft mc,ChartBearing chart,float yaw,int w,int top){
        // Fold the horizon onto a strip. The diamond sits between the two white
        // ticks when facing the pin. The written bearing also works without color.
        boolean here=chart.metres()<=2;
        String range=here ? "here" : direction(chart.yaw())+" "+chart.metres()+"m";
        int right=w-mc.font.width(range);
        String title=mc.font.plainSubstrByWidth(chart.name(),right-20);
        g.text(mc.font,title,14,top,TEAL,false);
        g.text(mc.font,range,right,top,WHITE,false);
        int mid=(14+w)/2,y=top+13;
        g.fill(14,y,w,y+1,0xff506883);
        for(int i=-1;i<=1;i+=2)g.fill(mid+4*i,y-2,mid+4*i+1,y+3,WHITE);
        double turn=here ? 0 : chart.turn(yaw);
        int x=mid+(int)Math.round((mid-18)*turn/180);
        int ink=Math.abs(turn)<=5 ? TEAL : AMBER;
        g.fill(x-1,y-1,x+2,y+2,ink);
        g.fill(x,y-2,x+1,y+3,ink);
        g.fill(x-2,y,x+3,y+1,ink);
    }
    private static void draw(GuiGraphicsExtractor g,DeltaTracker dt) {
        Minecraft mc=Minecraft.getInstance();
        var p=mc.player;
        if (!visible || p==null || mc.level==null || p.isSpectator() || mc.gui.screen()!=null) return;
        var ship=p.getVehicle() instanceof Lander lander ? lander : null;
        var port=Port.at(mc.level);
        if (port==null || (ship==null && port==Port.HOME)) return;
        long age=mc.level.getGameTime()-tick;
        var sample=world.get()==mc.level && age>=0 && age<50 ? reading : null;
        boolean room=sample!=null && sample.breathable();
        var pack=p.getItemBySlot(EquipmentSlot.CHEST);
        int air=Suit.air(pack);
        boolean sealed=Suit.sealed(p);
        boolean safe=ship!=null || room || p.isCreative();
        int color=safe ? TEAL : !sealed || air<=60 ? RED : air<=120 ? AMBER : WHITE;
        String state=ship!=null ? "Cabin" : room ? "Room air" : p.isCreative() ? "Creative"
                : !sealed ? "Suit open" : air==0 ? "No air" : "On suit";
        String supply=pack.is(Spaceflight.PACK) ? Suit.clock(air)+(Suit.capacity(pack)>Suit.CAPACITY ? " / 24:00" : "") : "No pack";
        float yaw=ship==null ? p.getYRot() : ship.getYRot();
        String heading=direction(yaw)+" "+Math.floorMod(Math.round(yaw),360)+"°";
        String line=null;
        if (ship!=null) line="Y "+ship.getBlockY()+"    "+Math.round(Math.sqrt(ship.distanceToSqr(ship.xo,ship.yo,ship.zo))*20)+" m/s";
        else if (sample!=null && sample.exit()!=null) {
            var pos=sample.exit();
            double dx=pos.getX()+.5-p.getX(),dz=pos.getZ()+.5-p.getZ();
            int distance=(int)Math.round(Math.hypot(dx,dz));
            line="Exit "+(distance>2 ? direction(Math.toDegrees(Math.atan2(-dx,dz)))+" "+distance+"m" : "here")+"   Y "+pos.getY();
        }
        var forecast=DustWeather.forecast(mc.level);
        int w=Math.max(122,line==null ? 0 : mc.font.width(line)+16);
        if(forecast!=null)w=Math.max(w,mc.font.width(forecast)+16);
        var chart=port==Port.MARS ? ChartBearing.held(p.getMainHandItem(),p.getOffhandItem(),p.getX(),p.getZ()) : null;
        int chartTop=line==null ? 43 : 56;
        if(chart!=null)w=Math.max(w,Math.min(196,mc.font.width(chart.name()+" NW "+chart.metres()+"m")+24));
        int bottom=chartTop+(chart==null ? 0 : 22)+(forecast==null ? 0 : 13);
        g.fill(6,6,6+w,bottom,0xc5101a2b);
        g.fill(6,6,8,bottom,color);
        if(chart!=null)drawBearing(g,mc,chart,yaw,w,chartTop);
        if(forecast!=null)g.text(mc.font,forecast,14,bottom-13,AMBER,false);
        g.text(mc.font,port.title,14,11,WHITE,false);
        g.text(mc.font,heading,w-mc.font.width(heading),11,FAINT,false);
        g.text(mc.font,state,14,24,color,false);
        g.text(mc.font,supply,w-mc.font.width(supply),24,WHITE,false);
        g.fill(14,36,w,39,0xff40526b);
        g.fill(14,36,14+(w-14)*air/Suit.capacity(pack),39,color);
        if (Suit.capacity(pack)>Suit.CAPACITY) g.fill((w+14)/2,36,(w+14)/2+1,39,0xff101a2b);
        if (line!=null) g.text(mc.font,line,14,43,FAINT,false);
    }
}
