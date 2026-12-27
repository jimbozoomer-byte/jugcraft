package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.HashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.*;

/** A shared forecast independent of the fixed Martian sun and Overworld rain.
 * Positive seconds count down to wind, negative seconds count back up to calm.
 * Zero on the wire clears the display when weather is disabled. */
public record DustFront(int seconds) implements CustomPacketPayload {
    public static final Type<DustFront> TYPE=new Type<>(Jugcraft.id("martian_forecast"));
    public static final SimpleParticleType SAND=FabricParticleTypes.simple();
    @Override public Type<DustFront> type(){return TYPE;}

    static final class Season extends SavedData {
        static final SavedDataType<Season> DATA=new SavedDataType<>(Jugcraft.id("martian_wind"),
                ()->new Season(300),Codec.intRange(-150,840).fieldOf("seconds").codec()
                        .xmap(Season::new,d->d.seconds),null);
        private int seconds;
        Season(int seconds){this.seconds=seconds;}
        int advance(ServerLevel w){
            if(seconds==1)seconds=-(90+w.getRandom().nextInt(61));
            else if(seconds>=-1 && seconds<=0)seconds=420+w.getRandom().nextInt(421);
            else seconds-=Integer.signum(seconds);
            setDirty();
            return seconds;
        }
    }

    static void register(){
        Registry.register(BuiltInRegistries.PARTICLE_TYPE,Jugcraft.id("martian_drift"),SAND);
        PayloadTypeRegistry.clientboundPlay().register(TYPE,StreamCodec.of(
                (b,f)->b.writeVarInt(f.seconds),(RegistryFriendlyByteBuf b)->new DustFront(b.readVarInt())));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            if(server.getTickCount()%20!=0)return;
            var w=server.getLevel(Spaceflight.MARS);
            if(w!=null && !w.players().isEmpty())step(w);
        });
    }

    static int step(ServerLevel w){
        if(!w.dimension().equals(Spaceflight.MARS))return 0;
        int seconds=w.getGameRules().get(GameRules.ADVANCE_WEATHER)
                ? w.getDataStorage().computeIfAbsent(Season.DATA).advance(w) : 0;
        var front=new DustFront(seconds);
        for(var p:w.players())if(ServerPlayNetworking.canSend(p,TYPE))ServerPlayNetworking.send(p,front);
        // Sweep only at a crest. A traveler arriving late can always work the mast.
        if(seconds<0 && seconds%15==0){
            var opened=new HashSet<BlockPos>();
            for(var p:w.players()){
                if(!p.isAlive() || p.isSpectator() || !p.mayBuild())continue;
                var c=ZeroWorks.site(w,p.blockPosition());
                if(c==null || opened.contains(c) || !ZeroSites.mast(c).closerThan(p.blockPosition(),48))continue;
                if(ZeroWorks.wind(w,p,c))opened.add(c);
            }
        }
        return seconds;
    }
}
