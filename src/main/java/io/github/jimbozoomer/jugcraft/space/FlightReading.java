package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.*;

/** Per-world last exit, even after logout or rescue. Never follows another pilot
 * or queries a ship in a distant chunk. Pressure and equipment stay authoritative. */
public record FlightReading(Port port,boolean breathable,BlockPos exit) implements CustomPacketPayload {
    public static final Type<FlightReading> TYPE=new Type<>(Jugcraft.id("wayfarer_reading"));
    private static final StreamCodec<RegistryFriendlyByteBuf,FlightReading> CODEC=StreamCodec.ofMember(
            FlightReading::write,b->new FlightReading(b.readEnum(Port.class),b.readBoolean(),
                    b.readBoolean() ? b.readBlockPos() : null));
    @Override public Type<FlightReading> type() { return TYPE; }
    private void write(RegistryFriendlyByteBuf b) {
        b.writeEnum(port);
        b.writeBoolean(breathable);
        b.writeBoolean(exit!=null);
        if (exit!=null) b.writeBlockPos(exit);
    }

    private static final class Exits extends SavedData {
        private static final Codec<Exits> CODEC=Codec.unboundedMap(Codec.STRING,BlockPos.CODEC)
                .xmap(Exits::new,e->Map.copyOf(e.points));
        private static final SavedDataType<Exits> TYPE=new SavedDataType<>(Jugcraft.id("wayfarer_exits"),
                ()->new Exits(Map.of()),CODEC,null);
        private final Map<String,BlockPos> points;
        private Exits(Map<String,BlockPos> data) { points=new HashMap<>(data); }
        static Exits of(ServerLevel w) { return w.getDataStorage().computeIfAbsent(TYPE); }
    }

    static void register() { PayloadTypeRegistry.clientboundPlay().register(TYPE,CODEC); }

    static void left(ServerPlayer p,ServerLevel w,BlockPos pos) {
        if (!Spaceflight.vacuum(w)) return;
        var saved=Exits.of(w);
        if (!pos.equals(saved.points.put(p.getStringUUID(),pos.immutable()))) {
            saved.setDirty();
            HarborPassage.offer(p,w,pos);
        }
    }
    public static BlockPos last(ServerPlayer p) {
        return Exits.of(p.level()).points.get(p.getStringUUID());
    }
    static void sync(ServerPlayer p) {
        if (ServerPlayNetworking.canSend(p,TYPE))
            ServerPlayNetworking.send(p,new FlightReading(Port.at(p.level()),Atmosphere.of(p.level()).safe(p),last(p)));
    }
}
