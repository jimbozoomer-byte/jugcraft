package io.github.jimbozoomer.jugcraft.aquatic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Personal rod ledger. Inventory transfers and companion automation never call this path. */
public final class AnglerLog {
    private AnglerLog(){}
    public record Catch(String fish,int count,float best,String water){
        static final Codec<Catch> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.STRING.fieldOf("fish").forGetter(Catch::fish),
                Codec.intRange(1,Integer.MAX_VALUE).fieldOf("count").forGetter(Catch::count),
                Codec.floatRange(0,100000).fieldOf("best").forGetter(Catch::best),
                Codec.STRING.fieldOf("water").forGetter(Catch::water)).apply(i,Catch::new));
    }
    public record Book(List<Catch> catches){
        public static final Codec<Book> CODEC=Saved.versioned("angler_log",RecordCodecBuilder.create(i->i.group(
                Catch.CODEC.listOf(0,128).fieldOf("catches").forGetter(Book::catches)).apply(i,Book::new)));
    }
    private static final Book EMPTY=new Book(List.of());
    private static final AttachmentType<Book> BOOK=AttachmentRegistry.<Book>builder().persistent(Book.CODEC)
            .copyOnDeath().buildAndRegister(Jugcraft.id("angler_log"));
    public static Book book(ServerPlayer p){return p.getAttachedOrElse(BOOK,EMPTY);}
    public static boolean species(String id){
        return switch(id){
            case "minecraft:cod","minecraft:salmon","minecraft:pufferfish","minecraft:tropical_fish",
                 "jugcraft:aquatic_arrau_turtle","jugcraft:aquatic_box_turtle","jugcraft:aquatic_starshell_turtle","jugcraft:aquatic_leech" -> true;
            default -> id.startsWith("jugcraft:aquatic_") && OwnerAquaculture.SPECIES.containsKey(id.substring("jugcraft:aquatic_".length()));
        };
    }
    public static void record(ServerPlayer p,BlockPos hook,Iterable<ItemStack> results){
        if(!p.level().hasChunkAt(hook))return;
        String water=p.level().getBiome(hook).unwrapKey().map(k->k.identifier().toString()).orElse("");
        if(water.length()>160)water="";
        var found=new LinkedHashMap<String,Catch>();
        for(var entry:book(p).catches)found.put(entry.fish,entry);
        boolean changed=false;
        for(var stack:results){
            if(stack.isEmpty())continue;
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if(!species(id) || !found.containsKey(id) && found.size()>=128)continue;
            float weight=stack.getOrDefault(OwnerFishWeights.WEIGHT,0f);
            if(!Float.isFinite(weight) || weight<0 || weight>100000)weight=0;
            var old=found.getOrDefault(id,new Catch(id,0,0,water));
            int total=(int)Math.min(Integer.MAX_VALUE,(long)old.count+stack.getCount());
            found.put(id,new Catch(id,total,Math.max(weight,old.best),weight>old.best?water:old.water));
            changed=true;
        }
        if(changed)p.setAttached(BOOK,new Book(List.copyOf(found.values())));
    }

    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Jugcraft.id("read_angler_log"));
        public Type<Request> type(){return TYPE;}
    }
    public record Entry(String id,BitSet waters,int count,float best,String water){}
    public record Page(List<String> biomes,List<Entry> entries,int omitted) implements CustomPacketPayload {
        public static final Type<Page> TYPE=new Type<>(Jugcraft.id("angler_log"));
        public Type<Page> type(){return TYPE;}
        private static final StreamCodec<RegistryFriendlyByteBuf,Entry> ROW=StreamCodec.of((buf,e)->{
            buf.writeUtf(e.id,160);buf.writeByteArray(e.waters.toByteArray());buf.writeVarInt(e.count);
            buf.writeFloat(e.best);buf.writeUtf(e.water,160);
        },buf->new Entry(buf.readUtf(160),BitSet.valueOf(buf.readByteArray(128)),
                buf.readVarInt(),buf.readFloat(),buf.readUtf(160)));
        public static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=StreamCodec.composite(
                ByteBufCodecs.stringUtf8(160).apply(ByteBufCodecs.list(1024)),Page::biomes,
                ROW.apply(ByteBufCodecs.list(128)),Page::entries,ByteBufCodecs.VAR_INT,Page::omitted,Page::new);
    }

    private static FishingWaters current;
    private static final Map<ServerPlayer,Integer> sent=new WeakHashMap<>();
    private static void reset(){current=null;sent.clear();}
    public static Page page(ServerPlayer p){
        if(current==null)current=FishingWaters.read(p.level().getServer());
        var rows=new TreeMap<String,Entry>();
        current.habitats().forEach((id,bits)->rows.put(id,new Entry(id,bits,0,0,"")));
        for(var c:book(p).catches)if(species(c.fish))
            rows.put(c.fish,new Entry(c.fish,current.habitats().getOrDefault(c.fish,new BitSet()),c.count,c.best,c.water));
        return new Page(current.biomes(),rows.values().stream().limit(128).toList(),current.omitted()+Math.max(0,rows.size()-128));
    }
    public static void register(){
        ServerLifecycleEvents.SERVER_STARTED.register(s->reset());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s,r,ok)->reset());
        ServerLifecycleEvents.SERVER_STOPPED.register(s->reset());
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE,StreamCodec.unit(new Request()));
        PayloadTypeRegistry.clientboundPlay().register(Page.TYPE,Page.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,ctx)->{
            var p=ctx.player();
            int now=ctx.server().getTickCount();
            if(now-sent.getOrDefault(p,now-20)<10 || !ServerPlayNetworking.canSend(p,Page.TYPE))return;
            sent.put(p,now);
            ServerPlayNetworking.send(p,page(p));
        });
    }
}
