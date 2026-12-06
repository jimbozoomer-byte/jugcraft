package io.github.jimbozoomer.jugcraft.guide.magic;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.magic.MagicRecipes.*;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** One lazily prepared public recipe catalogue per successful load. No login payload. */
public final class MagicRecipeNetwork {
    private MagicRecipeNetwork(){}
    private static final int LIMIT=800_000, ROWS=4096;
    private static final Map<ServerPlayer,Integer> lastFull=new WeakHashMap<>();
    private static Reply cached;
    private static int generation=1;

    public record Request(int known) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Jugcraft.id("request_magic_recipes"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of(
                (b,p)->b.writeVarInt(p.known),b->new Request(b.readVarInt()));
        public Type<Request> type(){return TYPE;}
    }

    public record Reply(int generation,byte[] bytes) implements CustomPacketPayload {
        public static final Type<Reply> TYPE=new Type<>(Jugcraft.id("magic_recipes"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Reply> CODEC=StreamCodec.of(
                (b,p)->{b.writeVarInt(p.generation);b.writeByteArray(p.bytes);},b->new Reply(b.readVarInt(),b.readByteArray(LIMIT)));
        public Type<Reply> type(){return TYPE;}
    }

    private static void invalidate(){
        generation=generation==Integer.MAX_VALUE?1:generation+1;
        cached=null;
        lastFull.clear();
    }

    public static void register(){
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s,r,ok)->invalidate());
        ServerLifecycleEvents.SERVER_STARTED.register(s->invalidate());
        ServerLifecycleEvents.SERVER_STOPPED.register(s->invalidate());
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE,Reply.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(p,ctx)->{
            var player=ctx.player();
            if(!ServerPlayNetworking.canSend(player,Reply.TYPE))return;
            if(p.known==generation && cached!=null){
                ServerPlayNetworking.send(player,new Reply(generation,new byte[0]));
                return;
            }
            int now=ctx.server().getTickCount();
            if(now-lastFull.getOrDefault(player,now-40)<20){
                ServerPlayNetworking.send(player,new Reply(0,new byte[0]));
                return;
            }
            lastFull.put(player,now);
            if(cached==null)cached=new Reply(generation,encode(MagicRecipes.collect(ctx.server())));
            ServerPlayNetworking.send(player,cached);
        });
    }

    private static void write(FriendlyByteBuf b,Card c){
        b.writeEnum(c.school());
        b.writeUtf(c.id(),512);b.writeIdentifier(c.station());b.writeIdentifier(c.output());b.writeVarInt(c.count());
        b.writeUtf(c.label(),256);b.writeUtf(c.cost(),512);b.writeUtf(c.method(),1024);b.writeUtf(c.layout(),16);b.writeBoolean(c.exactTier());
        b.writeVarInt(c.needs().size());
        for(var a:c.needs()){
            b.writeUtf(a.role(),32);b.writeVarInt(a.count());b.writeBoolean(a.more());
            b.writeVarInt(a.options().size());
            for(var id:a.options())b.writeIdentifier(id);
        }
    }

    public static byte[] encode(Index index){
        var b=new FriendlyByteBuf(Unpooled.buffer(8192,LIMIT));
        try{
            b.writeInt(0);b.writeInt(0);
            int count=0;
            for(var c:index.cards()){
                if(count>=ROWS)break;
                int at=b.writerIndex();
                try{write(b,c);count++;}
                catch(IndexOutOfBoundsException full){b.writerIndex(at);break;}
                catch(io.netty.handler.codec.EncoderException invalid){b.writerIndex(at);}
            }
            b.setInt(0,count);b.setInt(4,index.skipped()+index.cards().size()-count);
            var out=new byte[b.readableBytes()];b.readBytes(out);return out;
        }finally{b.release();}
    }

    private static int limit(int n,int min,int max){
        if(n<min || n>max)throw new IllegalArgumentException("Invalid magic guide count");
        return n;
    }

    public static Index decode(byte[] bytes){
        limit(bytes.length,8,LIMIT);
        var b=new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes));
        try{
            int length=limit(b.readInt(),0,ROWS), skipped=limit(b.readInt(),0,Integer.MAX_VALUE);
            var cards=new ArrayList<Card>();
            for(int i=0;i<length;i++){
                var school=b.readEnum(School.class);
                String id=b.readUtf(512);
                var station=b.readIdentifier();var output=b.readIdentifier();
                int count=limit(b.readVarInt(),1,1_000_000);
                String label=b.readUtf(256),cost=b.readUtf(512),method=b.readUtf(1024),layout=b.readUtf(16);
                boolean exact=b.readBoolean();
                int parts=limit(b.readVarInt(),0,MagicRecipes.PARTS);
                var needs=new ArrayList<Need>();
                for(int j=0;j<parts;j++){
                    String role=b.readUtf(32);
                    int amount=limit(b.readVarInt(),1,65536);
                    boolean more=b.readBoolean();
                    int options=limit(b.readVarInt(),1,MagicRecipes.OPTIONS);
                    var ids=new ArrayList<net.minecraft.resources.Identifier>();
                    for(int k=0;k<options;k++)ids.add(b.readIdentifier());
                    needs.add(new Need(role,amount,List.copyOf(ids),more));
                }
                cards.add(new Card(school,id,station,output,count,label,cost,method,layout,List.copyOf(needs),exact));
            }
            if(b.isReadable())throw new IllegalArgumentException("Trailing magic guide data");
            return new Index(List.copyOf(cards),skipped);
        }finally{b.release();}
    }
}
