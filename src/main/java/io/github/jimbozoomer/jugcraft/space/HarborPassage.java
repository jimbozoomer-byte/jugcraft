package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.world.VisitorLanding;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.*;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.phys.Vec3;

/** Foot passengers can return to their own Overworld departure. Only the
 * final disembarkation looks up terrain beyond the boarding area. */
final class HarborPassage extends SavedData {
    private static final Codec<HarborPassage> CODEC=Codec.unboundedMap(Codec.STRING,BlockPos.CODEC)
            .xmap(HarborPassage::new,passage->Map.copyOf(passage.docks));
    private static final SavedDataType<HarborPassage> TYPE=new SavedDataType<>(Jugcraft.id("passenger_docks"),
            ()->new HarborPassage(Map.of()),CODEC,null);
    private final Map<String,BlockPos> docks;
    // Reservations last for this visit only. A restart or disconnect cancels boarding.
    private final Map<UUID,Booking> bookings=new HashMap<>();
    // Public positions come from the immutable world seed. Resolve them once
    // when booking, then watch the actual block or personal exit each tick.
    private record Booking(ServerPlayer traveler,ServerLevel origin,BlockPos at,@Nullable Block marker,long departs) {
        boolean valid(){
            if(traveler.level()!=origin || !onFoot(traveler) || at.distToCenterSqr(traveler.position())>16
                    || !origin.hasChunkAt(at))return false;
            return marker==null ? at.equals(FlightReading.last(traveler)) : origin.getBlockState(at).is(marker);
        }
    }

    private HarborPassage(Map<String,BlockPos> saved){docks=new HashMap<>(saved);}
    static void register(){ServerTickEvents.END_SERVER_TICK.register(HarborPassage::tick);}
    private static HarborPassage ledger(ServerLevel level){
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    static void sailed(ServerPlayer traveler,BlockPos dock){
        var ledger=ledger(traveler.level());
        if(!dock.equals(ledger.docks.put(traveler.getStringUUID(),dock.immutable())))ledger.setDirty();
    }
    static BlockPos lastDock(ServerPlayer traveler){return ledger(traveler.level()).docks.get(traveler.getStringUUID());}
    static boolean publicCounter(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(Spaceflight.BELT))return false;
        var c=DriftHarbor.center(w.getSeed(),at);
        return at.equals(c.offset(-1,1,-6)) || at.equals(c.offset(1,1,-6));
    }
    static boolean publicLight(ServerLevel w,BlockPos at){
        if(!w.dimension().equals(Spaceflight.VENUS))return false;
        // Only the four lamps on the rim of the landing fan. The same lamps
        // are also used in the nurseries, on the market deck and by builders.
        var c=OrchidFlotilla.center(w.getSeed(),at);
        int z=at.getZ()-c.getZ();
        return Math.abs(at.getX()-c.getX())==9 && at.getY()==c.getY()+1 && (z==21 || z==28);
    }
    private static boolean personal(ServerLevel w){
        var key=w.dimension();
        return key.equals(Spaceflight.ORBIT) || key.equals(Spaceflight.MOON)
                || key.equals(Spaceflight.MARS) || key.equals(Spaceflight.VENUS);
    }
    private static boolean onFoot(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isVehicle();
    }
    static void offer(ServerPlayer p,ServerLevel w,BlockPos at){
        if(!personal(w) || p.level()!=w || !p.isAlive() || p.isSpectator())return;
        String command="/jugcraft passage";
        var action=Component.translatable("drift.jugcraft.passage.action").withStyle(style->style
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
        p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.hint",at.toShortString(),action));
        if(w.dimension().equals(Spaceflight.VENUS))p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.lights"));
    }
    static boolean fromExit(ServerPlayer p){
        var w=p.level();
        if(!personal(w) || !onFoot(p)){
            p.sendSystemMessage(Component.translatable(w.dimension().equals(Spaceflight.BELT)
                    ? "drift.jugcraft.passage.belt" : "drift.jugcraft.passage.offworld"));
            return false;
        }
        var exit=FlightReading.last(p);
        if(exit==null){
            p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.unknown"));
            return false;
        }
        if(exit.distToCenterSqr(p.position())>16){
            p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.return",exit.toShortString()));
            return false;
        }
        return reserve(p,exit,null);
    }
    static boolean reserve(ServerPlayer p,BlockPos at){
        if(publicCounter(p.level(),at))return reserve(p,at,HarborFittings.COUNTER);
        if(publicLight(p.level(),at))return reserve(p,at,OrchidFlotilla.LAMP);
        return false;
    }
    private static boolean reserve(ServerPlayer p,BlockPos at,@Nullable Block marker){
        var w=p.level();
        var booking=new Booking(p,w,at.immutable(),marker,w.getGameTime()+100);
        if(!booking.valid())return false;
        if(ledger(w).bookings.putIfAbsent(p.getUUID(),booking)==null){
            p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.boarding"));
            bell(w,at,.82f);
        }
        return true;
    }
    private static void tick(MinecraftServer server){
        var ledger=server.overworld().getDataStorage().get(TYPE);
        if(ledger==null || ledger.bookings.isEmpty())return;
        for(var it=ledger.bookings.values().iterator();it.hasNext();){
            var b=it.next();
            var p=server.getPlayerList().getPlayer(b.traveler().getUUID());
            if(p!=b.traveler()){it.remove();continue;}
            if(!b.valid()){
                it.remove();
                p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.canceled"));
            }else if(b.origin().getGameTime()>=b.departs()){
                it.remove();
                disembark(p);
            }
        }
    }
    private static void disembark(ServerPlayer p){
        var home=p.level().getServer().overworld();
        var dock=lastDock(p);
        Vec3 feet=dock==null?null:VisitorLanding.nearby(home,p,Vec3.atBottomCenterOf(dock),false);
        boolean usingSpawn=feet==null;
        if(usingSpawn)feet=VisitorLanding.nearby(home,p,Vec3.atBottomCenterOf(home.getRespawnData().pos()),true);
        if(feet==null || !VisitorLanding.move(p,home,feet,p.getYRot(),p.getXRot())){
            p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.blocked"));
            return;
        }
        bell(home,p.blockPosition(),1.18f);
        p.sendSystemMessage(Component.translatable(usingSpawn?"drift.jugcraft.passage.spawn":"drift.jugcraft.passage.home"));
    }
    private static void bell(ServerLevel w,BlockPos at,float pitch){
        w.playSound(null,at,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.8f,pitch);
    }
}
