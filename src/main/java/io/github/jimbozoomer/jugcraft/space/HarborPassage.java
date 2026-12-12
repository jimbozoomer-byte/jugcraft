package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.world.VisitorLanding;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.Vec3;

/** The quay offers foot passengers a lift to their last Overworld departure. */
final class HarborPassage extends SavedData {
    private static final Codec<HarborPassage> CODEC=Codec.unboundedMap(Codec.STRING,BlockPos.CODEC)
            .xmap(HarborPassage::new,passage->Map.copyOf(passage.docks));
    private static final SavedDataType<HarborPassage> TYPE=new SavedDataType<>(Jugcraft.id("passenger_docks"),
            ()->new HarborPassage(Map.of()),CODEC,null);
    private final Map<String,BlockPos> docks;
    // Reservations last for this visit only. A restart or disconnect cancels boarding.
    private final Map<UUID,Booking> bookings=new HashMap<>();
    private record Booking(ServerPlayer traveler,BlockPos counter,long departs) {}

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
    static boolean reserve(ServerPlayer p,BlockPos counter){
        var w=p.level();
        if(!publicCounter(w,counter) || !w.getBlockState(counter).is(HarborFittings.COUNTER)
                || !eligible(p,counter))return false;
        var ledger=ledger(w);
        if(ledger.bookings.putIfAbsent(p.getUUID(),new Booking(p,counter.immutable(),w.getGameTime()+100))==null){
            p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.boarding"));
            bell(w,counter,.82f);
        }
        return true;
    }
    private static boolean eligible(ServerPlayer p,BlockPos counter){
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && counter.distToCenterSqr(p.position())<=16;
    }
    private static void tick(MinecraftServer server){
        var ledger=server.overworld().getDataStorage().get(TYPE);
        if(ledger==null || ledger.bookings.isEmpty())return;
        var belt=server.getLevel(Spaceflight.BELT);
        for(var it=ledger.bookings.values().iterator();it.hasNext();){
            var b=it.next();
            var p=server.getPlayerList().getPlayer(b.traveler().getUUID());
            if(p!=b.traveler() || belt==null){it.remove();continue;}
            if(p.level()!=belt || !eligible(p,b.counter()) || !belt.getBlockState(b.counter()).is(HarborFittings.COUNTER)){
                it.remove();
                p.sendSystemMessage(Component.translatable("drift.jugcraft.passage.canceled"));
            }else if(belt.getGameTime()>=b.departs()){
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
