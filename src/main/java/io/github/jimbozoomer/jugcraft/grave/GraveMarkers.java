package io.github.jimbozoomer.jugcraft.grave;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.chunk.LevelChunk;

/** New markers carry the grave ID in their chunk. Older saves have only the marked grave's unique location. */
final class GraveMarkers {
    private static final AttachmentType<Map<String,String>> IDS = AttachmentRegistry.<Map<String,String>>builder()
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)).buildAndRegister(Jugcraft.id("grave_marker_ids"));
    // A FULL chunk can be announced before getChunkNow exposes it. Retry a bounded number each tick.
    private static final LinkedHashMap<GlobalPos,Boolean> ready = new LinkedHashMap<>();

    private GraveMarkers() {}

    static void register() {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
            var store = GraveStore.get(level.getServer());
            var positions = store.retiredIn(level.dimension(), chunk.getPos().pack());
            if (positions != null) for (var pos : positions) ready.putFirst(pos, true);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ready.isEmpty() || server.getTickCount() % 4 != 0) return;
            var store = GraveStore.get(server);
            for (int i = Math.min(16, ready.size()); i > 0; i--) {
                var entry = ready.pollFirstEntry();
                var location = entry.getKey();
                var retired = store.retired.get(location);
                if (retired != null) clean(server.getLevel(location.dimension()), store, retired, entry.getValue());
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> ready.clear());
    }

    static void label(ServerLevel level, BlockPos pos, String id) {
        LevelChunk chunk = level.getChunkAt(pos);
        Map<String,String> ids = new HashMap<>(chunk.getAttachedOrElse(IDS, Map.of()));
        String key = Long.toString(pos.asLong());
        if (id == null) ids.remove(key);
        else ids.put(key, id);
        if (ids.isEmpty()) chunk.removeAttached(IDS);
        else chunk.setAttached(IDS, Map.copyOf(ids));
        chunk.markUnsaved();
    }

    static boolean matches(ServerLevel level, BlockPos pos, UUID id) {
        if (!level.getBlockState(pos).is(DeathGraves.MARKER)) return false;
        String bound = level.getChunkAt(pos).getAttachedOrElse(IDS, Map.of()).get(Long.toString(pos.asLong()));
        return bound == null || bound.equals(id.toString());
    }

    static void removed(ServerLevel level, BlockPos pos) {
        label(level, pos, null);
        var store = GraveStore.get(level.getServer());
        var grave = store.markerAt(GlobalPos.of(level.dimension(), pos));
        if (grave != null) store.put(new GraveStore.Grave(grave.id(), grave.owner(), grave.location(), grave.items(), false));
    }

    // Keep the cleanup receipt until a subsequent chunk load sees the removal on disk.
    static void clean(ServerLevel level, GraveStore store, GraveStore.Retired marker, boolean reloaded) {
        BlockPos pos = marker.location().pos();
        // During dimension travel a previously announced chunk can lose its FULL ticket,
        // then regain it without another CHUNK_LOAD. Poll only outstanding positions in
        // small round-robin batches. getChunkNow never requests a sleeping chunk.
        if (level == null || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            ready.merge(marker.location(), reloaded, Boolean::logicalOr);
            return;
        }
        ready.remove(marker.location());
        if (store.markerAt(marker.location()) == null && matches(level, pos, marker.id())) {
            if (!level.removeBlock(pos, false)) ready.put(marker.location(), false);
        } else if (reloaded) {
            store.forgetMarker(marker.location());
        }
    }
}
