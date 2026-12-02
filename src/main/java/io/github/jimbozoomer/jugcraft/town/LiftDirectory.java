package io.github.jimbozoomer.jugcraft.town;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.dialog.*;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** A vanilla dialog. Choices address only stops on the server-authorized shaft at the rider's feet. */
final class LiftDirectory {
    private record Visit(ResourceKey<Level> dimension,BlockPos at,long until) {}
    private record Court(String prefix,int base) {}
    private static final Map<ServerPlayer,Visit> VISITS=new WeakHashMap<>();

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(
            Commands.literal("jugcraftlift").then(Commands.argument("landing",IntegerArgumentType.integer())
                .executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    var visit=VISITS.remove(p);
                    if(visit==null || visit.dimension!=p.level().dimension() || visit.until<p.level().getGameTime()
                            || !CounterweightLift.atControls(p,visit.at)) return 0;
                    var next=new BlockPos(visit.at.getX(),IntegerArgumentType.getInteger(c,"landing"),visit.at.getZ());
                    return CounterweightLift.rideTo(p,visit.at,next)?1:0;
                }))));
    }
    private static ActionButton button(String name,String command,Optional<Component> tooltip) {
        return new ActionButton(new CommonButtonData(Component.literal(name),tooltip,276),
                Optional.of(new StaticAction(new ClickEvent.RunCommand(command))));
    }
    private static Court court(ServerPlayer p,BlockPos stop) {
        if(p.level()!=p.level().getServer().overworld()) return null;
        var origin=TownState.get(p.level()).origin();
        if(origin==null) return null;
        var local=stop.subtract(origin);
        if(local.getX()==86 && local.getZ()==124 && TownState.get(p.level()).apartmentPhase==InnerApartments.OPEN)
            return new Court("inner_1_",origin.getY());
        if(WesternDistrict.populatedInstallation(p.level())==null) return null;
        int[][] sites={{-170,-48,42},{-117,-30,39},{-62,-12,59}};
        for(int i=0;i<sites.length;i++) if(sites[i][0]==local.getX() && sites[i][2]==local.getZ())
            return new Court("west_"+(i+1)+"_",origin.getY()+sites[i][1]);
        return null;
    }
    private static String tenant(ServerPlayer p,ApartmentBook.Room room,long now) {
        if(room.tenant==null || room.available(now)) return "Vacant";
        var online=p.level().getServer().getPlayerList().getPlayer(room.tenant);
        String name=online!=null?online.getGameProfile().name():room.tenantName;
        if(name.isEmpty()) name=p.level().getServer().services().nameToIdCache().get(room.tenant)
                .map(net.minecraft.server.players.NameAndId::name).orElse("Tenant "+room.tenant.toString().substring(0,8));
        return name+(room.until<=now?" (moving out)":room.locked?" (locked)":"");
    }
    static void open(ServerPlayer p,BlockPos clicked) {
        var start = p.blockPosition().below();
        if(!CounterweightLift.atControls(p,start) || !start.equals(clicked) && !samePublicPlatform(p,start,clicked)) {
            p.sendOverlayMessage(Component.literal("Stand on the platform to choose a floor.")); return;
        }
        var stops=new ArrayList<>(CounterweightLift.stops(p.level(),start,true));
        Collections.reverse(stops);
        int here=stops.size(); stops.add(start); stops.addAll(CounterweightLift.stops(p.level(),start,false));
        var body=new ArrayList<DialogBody>(); var buttons=new ArrayList<ActionButton>();
        var locks=new ArrayList<ActionButton>();
        var court=court(p,start); long now=System.currentTimeMillis();
        for(int i=0;i<stops.size();i++) {
            var stop=stops.get(i); int delta=i-here;
            String label=court==null?"Landing "+(i+1):stop.getY()==court.base?"Lobby":"Floor "+((stop.getY()-court.base)/5);
            String mine=DeepsteadSquareLift.station(p.level(),stop);
            if(mine!=null) label=mine;
            var occupants=new ArrayList<String>();
            var tenants=new ArrayList<String>();
            Collection<ApartmentBook.Room> units;
            if(court!=null) units=ApartmentRentals.data(p.level()).apartments.rooms().stream()
                    .filter(r->r.id.startsWith(court.prefix) && r.lo.getY()==stop.getY()+1).toList();
            else {
                var room=ApartmentRentals.at(p.level(),stop.above());
                units=room==null?List.of():List.of(room);
            }
            for(var room:units) {
                String name=court==null?room.id:room.id.substring(court.prefix.length());
                String resident=tenant(p,room,now);
                occupants.add(name+" · "+resident);
                if(room.tenant!=null && !room.available(now)) tenants.add(resident);
                if(room.active(p.getUUID(),now)) locks.add(button((room.locked?"Unlock ":"Lock ")+name,
                        "/apartment "+(room.locked?"unlock ":"lock ")+room.id, Optional.of(Component.literal(label))));
            }
            if(delta==0) {
                body.add(new PlainMessage(Component.literal("You are at "+label+"."),276));
                if(!occupants.isEmpty()) body.add(new PlainMessage(Component.literal(String.join(", ",occupants)),276));
                continue;
            }
            String travel = mine == null ? Integer.toString(Math.abs(delta))
                    : Math.abs(stop.getY() - start.getY()) + " blocks";
            String destination=(delta>0?"Up ":"Down ")+travel+" · "+label;
            Optional<Component> tooltip=Optional.empty();
            if(!occupants.isEmpty()) {
                int vacant=occupants.size()-tenants.size();
                String status=tenants.isEmpty()?"Vacant":tenants.size()==1?tenants.getFirst():tenants.size()+" rented";
                if(!tenants.isEmpty() && vacant>0) status+=" · "+vacant+" vacant";
                destination+=" — "+status;
                tooltip=Optional.of(Component.literal(String.join("\n",occupants)));
            }
            buttons.add(button(destination,"/jugcraftlift "+stop.getY(),tooltip));
        }
        if(buttons.isEmpty()) body.add(new PlainMessage(Component.literal("No other landing is reachable."),250));
        if(court!=null && !buttons.isEmpty()) body.add(new PlainMessage(Component.literal("Point at a floor for its room directory."),276));
        buttons.addAll(locks);
        var close=new ActionButton(new CommonButtonData(Component.literal("Close"),150),Optional.empty());
        var info=new CommonDialogData(Component.literal("Counterweight lift"),Optional.empty(),true,false,DialogAction.CLOSE,body,List.of());
        VISITS.put(p,new Visit(p.level().dimension(),start.immutable(),p.level().getGameTime()+1200));
        if(buttons.isEmpty()) {
            p.connection.send(new ClientboundShowDialogPacket(Holder.direct(new NoticeDialog(info,close))));
            return;
        }
        p.connection.send(new ClientboundShowDialogPacket(Holder.direct(new MultiActionDialog(info,buttons,Optional.of(close),1))));
    }

    private static boolean samePublicPlatform(ServerPlayer rider, BlockPos feetPad, BlockPos clicked) {
        if (feetPad.getY() != clicked.getY()) return false;
        String station = DeepsteadSquareLift.station(rider.level(), feetPad);
        return station != null && station.equals(DeepsteadSquareLift.station(rider.level(), clicked));
    }
}
