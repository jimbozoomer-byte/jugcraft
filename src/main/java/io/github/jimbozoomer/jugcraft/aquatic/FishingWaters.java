package io.github.jimbozoomer.jugcraft.aquatic;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootTable;

/** Read only direct public fish entries in the actual rod tables. Never roll loot, reveal
 * locations, or treat an unknown condition as true. Each row is a set of possible biomes. */
public record FishingWaters(List<String> biomes,Map<String,BitSet> habitats,int omitted) {
    private static final Set<String> TABLES=Set.of("minecraft:gameplay/fishing/fish","jugcraft:aquatic_gameplay/fishing/fish");

    private static JsonObject table(MinecraftServer s,String key){
        var tables=s.reloadableRegistries();
        var table=tables.getLootTable(ResourceKey.create(Registries.LOOT_TABLE,Identifier.parse(key)));
        return LootTable.DIRECT_CODEC.encodeStart(tables.lookup().createSerializationContext(JsonOps.INSTANCE),table)
                .getOrThrow().getAsJsonObject();
    }
    private static Predicate<Holder<Biome>> biome(JsonElement value){
        if(value.isJsonArray()){
            Predicate<Holder<Biome>> any=b->false;
            for(var el:value.getAsJsonArray())any=any.or(biome(el));
            return any;
        }
        String id=value.getAsString();
        if(id.startsWith("#")){
            var tag=TagKey.create(Registries.BIOME,Identifier.parse(id.substring(1)));
            return b->b.is(tag);
        }
        var key=ResourceKey.create(Registries.BIOME,Identifier.parse(id));
        return b->b.is(key);
    }
    private static Predicate<Holder<Biome>> condition(JsonObject o){
        return switch(o.get("type").getAsString()){
            case "minecraft:location_check" -> {
                var p=o.getAsJsonObject("predicate");
                if(!p.keySet().equals(Set.of("biomes")) || !o.keySet().equals(Set.of("type","predicate")))
                    throw new IllegalArgumentException("Non-biome location condition "+o);
                yield biome(p.get("biomes"));
            }
            case "minecraft:inverted" -> condition(o.getAsJsonObject("term")).negate();
            case "minecraft:any_of","minecraft:all_of" -> {
                boolean all=o.get("type").getAsString().endsWith("all_of");
                Predicate<Holder<Biome>> test=b->all;
                if(o.get("terms").isJsonObject())yield condition(o.getAsJsonObject("terms"));
                for(var term:o.getAsJsonArray("terms")){
                    var part=condition(term.getAsJsonObject());
                    test=all?test.and(part):test.or(part);
                }
                yield test;
            }
            default -> throw new IllegalArgumentException("Unsupported catch condition "+o);
        };
    }
    private static Predicate<Holder<Biome>> filter(JsonObject o){
        if(o.has("conditions") || o.has("functions") || o.has("modifier"))throw new IllegalArgumentException("Custom catch rules");
        return o.has("condition")?condition(o.getAsJsonObject("condition")):b->true;
    }
    public static FishingWaters read(MinecraftServer server){
        var registry=server.registryAccess().lookupOrThrow(Registries.BIOME);
        var keys=registry.registryKeySet().stream().sorted(Comparator.comparing(k->k.identifier().toString()))
                .filter(k->k.identifier().toString().length()<=160).limit(1024).toList();
        var biomes=keys.stream().map(k->k.identifier().toString()).toList();
        var holders=keys.stream().map(registry::getOrThrow).toList();
        var fish=new TreeMap<String,BitSet>();
        int omitted=registry.size()-keys.size();
        try{
            var root=table(server,"minecraft:gameplay/fishing");
            for(var parent:root.getAsJsonArray("pools"))for(var ref:parent.getAsJsonObject().getAsJsonArray("entries")){
                var link=ref.getAsJsonObject();
                if(!link.has("value") || !link.get("value").isJsonPrimitive())continue;
                String key=link.get("value").getAsString();
                if(!TABLES.contains(key))continue;
                for(var pool:table(server,key).getAsJsonArray("pools"))for(var entry:pool.getAsJsonObject().getAsJsonArray("entries")){
                    try{
                        var row=entry.getAsJsonObject();
                        if(!"minecraft:item".equals(row.get("type").getAsString()))throw new IllegalArgumentException("Nested catch");
                        String id=row.get("name").getAsString();
                        if(!AnglerLog.species(id))continue;
                        var test=filter(parent.getAsJsonObject()).and(filter(link)).and(filter(pool.getAsJsonObject())).and(filter(row));
                        var habitat=fish.computeIfAbsent(id,k->new BitSet());
                        for(int i=0;i<holders.size();i++)if(test.test(holders.get(i)))habitat.set(i);
                    }catch(RuntimeException ex){
                        if(omitted++==0)Jugcraft.LOGGER.warn("Angler guide omitted a custom catch ({})",ex.getMessage());
                    }
                }
            }
        }catch(RuntimeException ex){
            omitted++;
            Jugcraft.LOGGER.warn("Angler guide could not read all fishing tables",ex);
        }
        return new FishingWaters(biomes,Collections.unmodifiableMap(fish),omitted);
    }
}
