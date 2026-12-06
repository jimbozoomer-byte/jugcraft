package io.github.jimbozoomer.jugcraft.krampus;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One short message per pulse, including for a party with several overlapping marks.
 * Draw the very same rings and strips the server checks, even on Minimal particles.
 */
public record CourtWarning(WinterRite.Pattern pattern, List<WinterRite.Zone> zones, boolean urgent)
        implements CustomPacketPayload {
    public static final Type<CourtWarning> TYPE=new Type<>(Jugcraft.id("court_warning"));
    static final StreamCodec<RegistryFriendlyByteBuf,CourtWarning> CODEC=StreamCodec.ofMember(CourtWarning::write,CourtWarning::read);

    static void register() { PayloadTypeRegistry.clientboundPlay().register(TYPE,CODEC); }
    @Override public Type<CourtWarning> type() { return TYPE; }

    private void write(RegistryFriendlyByteBuf b) {
        b.writeEnum(pattern);
        b.writeBoolean(urgent);
        b.writeVarInt(zones.size());
        for (var z:zones) {
            Vec3.STREAM_CODEC.encode(b,z.center());
            b.writeDouble(z.inner());
            b.writeDouble(z.radius());
            b.writeDouble(z.dx());
            b.writeDouble(z.dz());
            b.writeDouble(z.length());
        }
    }

    private static CourtWarning read(RegistryFriendlyByteBuf b) {
        var pattern=b.readEnum(WinterRite.Pattern.class);
        boolean urgent=b.readBoolean();
        int count=b.readVarInt();
        if (count<1 || count>8) throw new IllegalArgumentException("Invalid winter court zone count");
        var zones=new ArrayList<WinterRite.Zone>(count);
        for (int i=0;i<count;i++)
            zones.add(new WinterRite.Zone(Vec3.STREAM_CODEC.decode(b),b.readDouble(),b.readDouble(),
                b.readDouble(),b.readDouble(),b.readDouble()));
        return new CourtWarning(pattern,List.copyOf(zones),urgent);
    }

    void send(ServerLevel world, WinterCourt caster) {
        for (var p:world.players())
            if (p.distanceToSqr(caster)<64*64 && ServerPlayNetworking.canSend(p,TYPE))
                ServerPlayNetworking.send(p,this);
    }

    public void draw(Level level) {
        if (level==null || !level.isClientSide()) return;
        int color=urgent?0xff3437:switch (pattern) {
            case WALTZ -> 0xff58bb;
            case PARADE, WAX -> 0xffb535;
            case PARCELS -> 0x62ed46;
            case TOLL, DRIFTS, HALO -> 0x56cfff;
        };
        var edge=new DustParticleOptions(color,urgent?1.45f:1.1f);
        for (var z:zones) {
            z.outline(level,edge);
            level.addParticle(pattern.particle,z.center().x,z.center().y+.48,z.center().z,0,.025,0);
        }
    }
}
