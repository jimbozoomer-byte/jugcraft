package io.github.jimbozoomer.jugcraft.logistics;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;

/**
 * Records the loaded chunks and missing neighbors encountered by one bounded pipe search.
 * A missing chunk can later contain a continuation or just the receiving inventory. Loading
 * it need not trigger any neighbor notifications on the existing side of the border.
 */
public final class RouteChunks {
    private static final byte LOADED = 1, MISSING = -1;
    private final Long2ByteOpenHashMap states = new Long2ByteOpenHashMap(4);

    /** Called only while discovering the route. Never request a missing chunk. */
    public boolean loaded(LevelReader level, BlockPos pos) {
        long key = ChunkPos.pack(pos);
        byte state = states.get(key);
        if (state == 0) {
            state = level.hasChunkAt(pos) ? LOADED : MISSING;
            states.put(key, state);
        }
        return state == LOADED;
    }

    /** One check per distinct chunk, including the frontier. */
    public boolean matches(LevelReader level) {
        var entries = states.long2ByteEntrySet().fastIterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            long key = entry.getLongKey();
            if (level.hasChunk(ChunkPos.getX(key), ChunkPos.getZ(key)) != (entry.getByteValue() == LOADED)) return false;
        }
        return true;
    }
}
