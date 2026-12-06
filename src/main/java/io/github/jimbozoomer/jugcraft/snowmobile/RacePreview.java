package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Private survey snapshot. An empty id clears the overlay. No repeated particle packets. */
public record RacePreview(String id, RaceCourse course, Optional<Vec3> left) implements CustomPacketPayload {
    public static final Type<RacePreview> TYPE=new Type<>(Jugcraft.id("ice_race_preview"));
    static final StreamCodec<RegistryFriendlyByteBuf,RacePreview> CODEC=StreamCodec.ofMember(RacePreview::write,RacePreview::read);
    static final RacePreview HIDE=new RacePreview("",new RaceCourse("",java.util.List.of(),false,1,false),Optional.empty());

    @Override public Type<RacePreview> type() { return TYPE; }
    private void write(RegistryFriendlyByteBuf b) {
        b.writeUtf(id,32);
        b.writeUtf(course.dimension());
        b.writeBoolean(course.loop());
        b.writeBoolean(course.bounded());
        b.writeVarInt(course.laps());
        b.writeVarInt(course.gates().size());
        for (var g:course.gates()) {
            Vec3.STREAM_CODEC.encode(b,g.left());Vec3.STREAM_CODEC.encode(b,g.right());b.writeDouble(g.height());
        }
        b.writeBoolean(left.isPresent());
        left.ifPresent(v->Vec3.STREAM_CODEC.encode(b,v));
    }
    private static RacePreview read(RegistryFriendlyByteBuf b) {
        String id=b.readUtf(32), dimension=b.readUtf();
        boolean loop=b.readBoolean(),bounded=b.readBoolean();
        int laps=b.readVarInt(),n=b.readVarInt();
        if (n<0 || n>RaceCourse.MAX_GATES) throw new IllegalArgumentException("Ice course gate count");
        var gates=new ArrayList<RaceCourse.Gate>(n);
        for (int i=0;i<n;i++) gates.add(new RaceCourse.Gate(Vec3.STREAM_CODEC.decode(b),Vec3.STREAM_CODEC.decode(b),b.readDouble()));
        return new RacePreview(id,new RaceCourse(dimension,gates,loop,laps,bounded),
            b.readBoolean()?Optional.of(Vec3.STREAM_CODEC.decode(b)):Optional.empty());
    }
}
