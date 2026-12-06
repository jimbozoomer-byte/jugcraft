package io.github.jimbozoomer.jugcraft.town;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** The saved market slot survives a rename, a reload and replacement of a missing resident.
 * Skin checks leave custom characters, visiting guests and other districts on their own rigs. */
public final class MarketNeighbors {
    private MarketNeighbors() {}

    public record Neighbor(int slot, String name, String skin, int friend, String work, String story) {}
    public static final Map<Integer,Neighbor> ALL=read();

    private static Map<Integer,Neighbor> read() {
        try (var stream=MarketNeighbors.class.getResourceAsStream("/jugcraft/market_neighbors.json")) {
            if (stream==null) throw new IllegalStateException("Missing market neighbors");
            var rows=new Gson().fromJson(new InputStreamReader(stream,StandardCharsets.UTF_8),Neighbor[].class);
            var bySlot=new LinkedHashMap<Integer,Neighbor>();
            for (var n:rows) if (bySlot.put(n.slot,n)!=null)
                throw new IllegalStateException("Repeated market slot "+n.slot);
            for (var n:rows) if (n.friend==n.slot || !bySlot.containsKey(n.friend))
                throw new IllegalStateException("Missing neighbor for "+n.name);
            return Collections.unmodifiableMap(bySlot);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load market neighbors",ex);
        }
    }

    public static @Nullable Neighbor of(Townsfolk person) {
        if (person.isCustomNpc() || person.spot()<0) return null;
        var n=ALL.get(person.spot());
        return n!=null && n.skin.equals(person.skin()) ? n : null;
    }
}
