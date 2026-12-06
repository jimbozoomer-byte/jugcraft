package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.FactoryRoutes.*;
import io.netty.buffer.Unpooled;
import java.util.*;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Pay for the process browser only on demand. Normal menu opens, ticks and logins send nothing.
 * One bounded snapshot per recipe generation. Subsequent opens revalidate with four bytes.
 */
public final class FactoryNetwork {
    private FactoryNetwork() {}
    private static final int MAX_BYTES=800_000, MAX_ROWS=4096, MAX_PARTS=48;
    private static final Map<ServerPlayer,Integer> lastFull=new WeakHashMap<>();
    private static int generation=1;
    private static Reply cached;

    public record Request(int known) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Jugcraft.id("request_factory_routes"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of(
                (b,p)->b.writeVarInt(p.known), b->new Request(b.readVarInt()));
        public Type<Request> type(){ return TYPE; }
    }

    public record Reply(int generation,byte[] bytes) implements CustomPacketPayload {
        public static final Type<Reply> TYPE=new Type<>(Jugcraft.id("factory_routes"));
        static final StreamCodec<RegistryFriendlyByteBuf,Reply> CODEC=StreamCodec.of(
                (b,p)->{b.writeVarInt(p.generation);b.writeByteArray(p.bytes);},
                b->new Reply(b.readVarInt(),b.readByteArray(MAX_BYTES)));
        public Type<Reply> type(){ return TYPE; }
    }

    public record Index(List<Job> jobs,boolean partial) {}

    static void invalidate() {
        cached=null;
        lastFull.clear();
        generation=generation==Integer.MAX_VALUE?1:generation+1;
    }

    public static void register() {
        LineMeter.register();
        FactoryOutput.register();
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE,Reply.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(p,ctx)->{
            var player=ctx.player();
            if(!ServerPlayNetworking.canSend(player,Reply.TYPE))return;
            if(p.known==generation) {
                ServerPlayNetworking.send(player,new Reply(generation,new byte[0]));
                return;
            }
            int tick=player.tickCount;
            Integer previous=lastFull.get(player);
            if(previous!=null && tick>=previous && tick-previous<20) {
                ServerPlayNetworking.send(player,new Reply(0,new byte[0]));
                return;
            }
            lastFull.put(player,tick);
            if(cached==null)cached=new Reply(generation,encode(FactoryRoutes.collect(ctx.server())));
            ServerPlayNetworking.send(player,cached);
        });
    }

    private static void parts(FriendlyByteBuf b,List<Part> parts) {
        b.writeVarInt(parts.size());
        for(var p:parts) {
            b.writeEnum(p.role());
            b.writeVarInt(p.amount());
            b.writeFloat(p.chance());
            b.writeVarInt(p.tank()+1);
            b.writeBoolean(p.more());
            b.writeVarInt(p.choices().size());
            for(var choice:p.choices())b.writeIdentifier(choice);
        }
    }

    public static byte[] encode(List<Job> jobs) {
        var b=new FriendlyByteBuf(Unpooled.buffer());
        try {
            b.writeInt(0);
            b.writeBoolean(false);
            int count=0;
            for(var j:jobs) {
                if(count==MAX_ROWS)break;
                if(j.in().size()>MAX_PARTS || j.out().size()>MAX_PARTS)continue;
                int start=b.writerIndex();
                b.writeIdentifier(j.station());
                b.writeIdentifier(j.recipe());
                b.writeVarInt(j.ticks());
                b.writeVarLong(j.draw());
                b.writeVarInt(j.lanes());
                b.writeVarInt(j.heat());
                b.writeVarInt(j.blade());
                b.writeEnum(j.work());
                parts(b,j.in());
                parts(b,j.out());
                if(b.writerIndex()>MAX_BYTES) {
                    b.writerIndex(start);
                    break;
                }
                count++;
            }
            b.setInt(0,count);
            b.setBoolean(4,count<jobs.size());
            byte[] result=new byte[b.readableBytes()];
            b.readBytes(result);
            return result;
        } finally { b.release(); }
    }

    private static <T> List<T> list(FriendlyByteBuf b,int count,int max,Function<FriendlyByteBuf,T> read) {
        if(count<0 || count>max)throw new IllegalArgumentException("Invalid factory list length");
        var a=new ArrayList<T>(count);
        for(int i=0;i<count;i++)a.add(read.apply(b));
        return List.copyOf(a);
    }

    private static Part part(FriendlyByteBuf b) {
        var role=b.readEnum(Role.class);
        int n=b.readVarInt();
        float chance=b.readFloat();
        int tank=b.readVarInt()-1;
        boolean more=b.readBoolean();
        var ids=list(b,b.readVarInt(),FactoryRoutes.MAX_ALTERNATIVES,FriendlyByteBuf::readIdentifier);
        if(ids.isEmpty() || n<1 || !Float.isFinite(chance) || chance<0 || chance>1)
            throw new IllegalArgumentException("Invalid process ingredient");
        return new Part(role,ids,n,chance,tank,more);
    }

    private static Job job(FriendlyByteBuf b) {
        Identifier station=b.readIdentifier(), recipe=b.readIdentifier();
        int ticks=b.readVarInt();
        long rate=b.readVarLong();
        int lanes=b.readVarInt(), heat=b.readVarInt(), blade=b.readVarInt();
        var work=b.readEnum(Work.class);
        var in=list(b,b.readVarInt(),MAX_PARTS,FactoryNetwork::part);
        var out=list(b,b.readVarInt(),MAX_PARTS,FactoryNetwork::part);
        if(out.isEmpty())throw new IllegalArgumentException("Missing factory result");
        return new Job(station,recipe,in,out,ticks,rate,lanes,heat,blade,work);
    }

    public static Index decode(byte[] bytes) {
        if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("Oversized workshop index");
        var b=new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
        try {
            int count=b.readInt();
            boolean partial=b.readBoolean();
            var jobs=list(b,count,MAX_ROWS,FactoryNetwork::job);
            if(b.isReadable())throw new IllegalArgumentException("Trailing factory data");
            return new Index(jobs,partial);
        } finally { b.release(); }
    }
}
