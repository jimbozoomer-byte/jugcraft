package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.*;

/** Per-dimension visitor records. A bit set or a last paid day per visitor and site
 * survives restarts without recording individual visits or every market day. */
final class GuildLedger extends SavedData {
    private final Map<String,Integer> records=new HashMap<>();
    private static final Codec<GuildLedger> CODEC=Codec.unboundedMap(Codec.STRING,Codec.INT).xmap(map->{
        var data=new GuildLedger();
        data.records.putAll(map);
        return data;
    },data->new TreeMap<>(data.records));
    private static final SavedDataType<GuildLedger> TYPE=new SavedDataType<>(
        Jugcraft.id("lunar_customs"),GuildLedger::new,CODEC,null);
    static GuildLedger of(ServerLevel world){return world.getDataStorage().computeIfAbsent(TYPE);}
    int flags(String key){return records.getOrDefault(key,0);}
    void set(String key,int value){
        if(!Objects.equals(records.put(key,value),value))setDirty();
    }
    void add(String key,int bit){set(key,flags(key)|bit);}
}
