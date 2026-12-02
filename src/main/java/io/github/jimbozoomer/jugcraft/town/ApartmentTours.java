package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** A desk or doorway grants a short-lived view of one vacant (or personally leased) interior. */
public final class ApartmentTours {
    private ApartmentTours() {}
    public enum Step { PREVIOUS, NEXT, SIGN, CLOSE }
    public record Action(long ticket, Step step) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Jugcraft.id("apartment_tour_action"));
        static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.ofMember(
            (a,b) -> { b.writeLong(a.ticket); b.writeEnum(a.step); }, b -> new Action(b.readLong(), b.readEnum(Step.class)));
        public Type<Action> type() { return TYPE; }
    }
    public record View(long ticket, boolean open, boolean ended, String court, String room, String title,
            BlockPos lo, BlockPos hi, int price, long balance, boolean own, int number, int total, String notice)
            implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Jugcraft.id("apartment_tour"));
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC = StreamCodec.ofMember(View::write,b ->
            new View(b.readLong(), b.readBoolean(), b.readBoolean(), b.readUtf(80), b.readUtf(64), b.readUtf(80),
                b.readBlockPos(), b.readBlockPos(), b.readVarInt(), b.readVarLong(), b.readBoolean(),
                b.readVarInt(), b.readVarInt(), b.readUtf(256)));
        private void write(RegistryFriendlyByteBuf b) {
            b.writeLong(ticket); b.writeBoolean(open); b.writeBoolean(ended); b.writeUtf(court,80);
            b.writeUtf(room,64); b.writeUtf(title,80); b.writeBlockPos(lo); b.writeBlockPos(hi);
            b.writeVarInt(price); b.writeVarLong(balance); b.writeBoolean(own);
            b.writeVarInt(number); b.writeVarInt(total); b.writeUtf(notice,256);
        }
        public Type<View> type() { return TYPE; }
    }

    private static final class Tour {
        final DistrictResidents.Post manager;
        final String doorway;
        final String court;
        String current = "", notice = "";
        long ticket;
        final long first=serial+1;
        View last;
        Tour(DistrictResidents.Post manager, String doorway, String court) {
            this.manager = manager; this.doorway = doorway; this.court = court;
        }
    }
    private static final Map<UUID,Tour> active = new HashMap<>();
    private static long serial;

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(View.TYPE, View.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (packet, ctx) -> action(ctx.player(),packet));
        ServerPlayConnectionEvents.DISCONNECT.register((h,s) -> active.remove(h.player.getUUID()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> active.clear());
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (active.isEmpty() || s.getTickCount()%10 != 0) return;
            for (var player : s.getPlayerList().getPlayers()) {
                var tour = active.get(player.getUUID());
                if (tour != null) refresh(player,tour,0,false);
            }
        });
    }
    static boolean open(ServerPlayer p, DistrictResidents.Post manager, ApartmentBook.Room room, int offset) {
        if (!ServerPlayNetworking.canSend(p,View.TYPE) || !p.isAlive() || p.isSpectator()
                || p.level().dimension()!=Level.OVERWORLD) return false;
        String court=manager==null?"Apartment viewing":manager.original()?"South Square Inn":
            manager.name().substring(manager.name().indexOf(" · ")+3).replace(" Manager","");
        var tour = new Tour(manager,manager==null?room.id:"",court);
        if (room != null) tour.current=room.id;
        active.put(p.getUUID(),tour);
        refresh(p,tour,offset,true);
        return true;
    }
    private static boolean inReach(ServerPlayer p,Tour tour) {
        if (!p.isAlive() || p.isSpectator() || p.level().dimension()!=Level.OVERWORLD) return false;
        if (tour.manager!=null) return tour.manager.equals(DistrictResidents.managerNear(p));
        var room=ApartmentRentals.data(p.level()).apartments.named(tour.doorway);
        return room!=null && room.near(p.blockPosition());
    }
    private static List<ApartmentBook.Room> choices(ServerPlayer p,Tour tour) {
        long now=System.currentTimeMillis();
        return ApartmentRentals.data(p.level()).apartments.rooms().stream()
            .filter(r -> tour.manager==null ? r.id.equals(tour.doorway) : ApartmentCommands.servedBy(tour.manager,r))
            .filter(r -> !r.packing && (r.available(now) || p.getUUID().equals(r.tenant)))
            .filter(r -> !ApartmentLobbies.reserved(p.level(),r))
            .sorted(Comparator.comparingInt((ApartmentBook.Room r)->r.lo.getY()).thenComparing(r->r.id)).toList();
    }
    private static String title(ApartmentBook.Room r) {
        if (!r.generated) return r.id.replace('_',' ');
        String unit=r.id.substring(r.id.lastIndexOf('_')+1);
        if (r.id.startsWith("inner_")) return switch (unit) {
            case "suite" -> "Gallery suite";
            case "penthouse" -> "Penthouse";
            default -> "Gallery apartment";
        };
        return (r.price==600?"Penthouse ":r.price==350?"Suite ":"Apartment ")+unit;
    }
    private static void refresh(ServerPlayer p,Tour t,int offset,boolean opening) {
        if (!inReach(p,t)) {
            active.remove(p.getUUID());
            ServerPlayNetworking.send(p,new View(t.ticket,false,true,"","","",BlockPos.ZERO,BlockPos.ZERO,0,0,false,0,0,""));
            return;
        }
        var rooms=choices(p,t);
        int index=0;
        for (int i=0;i<rooms.size();i++) if (rooms.get(i).id.equals(t.current)) { index=i; break; }
        if (!rooms.isEmpty()) index=Math.floorMod((long)index+offset,rooms.size());
        var r=rooms.isEmpty()?null:rooms.get(index);
        if (!opening && offset==0 && !t.current.isEmpty() && (r==null || !t.current.equals(r.id)))
            t.notice="That apartment is no longer available.";
        t.current=r==null?"":r.id;
        long balance=Jugs.balance(p.level().getServer(),p.getUUID());
        var state=new View(0,false,false,t.court,t.current,r==null?"No vacancies":title(r),
            r==null?BlockPos.ZERO:r.lo,r==null?BlockPos.ZERO:r.hi,r==null?0:r.price,balance,
            r!=null && !r.available(System.currentTimeMillis()) && p.getUUID().equals(r.tenant),
            r==null?0:index+1,rooms.size(),t.notice);
        if (state.equals(t.last)) return;
        t.last=state;
        t.ticket=++serial;
        ServerPlayNetworking.send(p,new View(t.ticket,opening,false,state.court,state.room,state.title,state.lo,state.hi,
            state.price,state.balance,state.own,state.number,state.total,state.notice));
    }
    private static void action(ServerPlayer p,Action a) {
        var t=active.get(p.getUUID());
        if (t==null) return;
        // Only tickets from the current viewing session can cancel it, including one superseded in flight.
        if (a.step==Step.CLOSE && a.ticket>=t.first && a.ticket<=t.ticket) { active.remove(p.getUUID()); return; }
        if (a.ticket!=t.ticket || a.step==Step.CLOSE) return;
        if (!inReach(p,t)) { refresh(p,t,0,false); return; }
        t.notice="";
        if (a.step==Step.SIGN) {
            var chosen=choices(p,t).stream().filter(r->r.id.equals(t.current)).findFirst().orElse(null);
            if (chosen==null || chosen.price!=t.last.price
                    || t.last.own!=(p.getUUID().equals(chosen.tenant) && !chosen.available(System.currentTimeMillis()))) {
                t.notice="The listing changed. Review the current offer.";
            } else {
                var error=ApartmentCommands.payLease(p,chosen,t.last.own,System.currentTimeMillis());
                t.notice=error==null?"Lease signed · Paid "+chosen.price+" Jugs for seven days.":error;
            }
        }
        t.last=null; // Each action consumes its quote, including an unsuccessful signing.
        refresh(p,t,a.step==Step.NEXT?1:a.step==Step.PREVIOUS?-1:0,false);
    }
}
