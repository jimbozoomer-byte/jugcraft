package io.github.jimbozoomer.jugcraft.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.*;

/** Contents live in world saved data, never in a breakable marker or an entity that can despawn. */
public final class GraveStore extends SavedData {
    static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    /** Slot indices refer to captured drops. Older records have no evidence that any armor was worn. */
    public record Grave(UUID id, UUID owner, GlobalPos location, List<ItemStack> items, boolean marked,
                        Map<EquipmentSlot, Integer> worn) {
        public Grave(UUID id, UUID owner, GlobalPos location, List<ItemStack> items, boolean marked) {
            this(id, owner, location, items, marked, Map.of());
        }

        public Grave {
            worn = Map.copyOf(worn);
        }

        Grave marked(boolean value) { return new Grave(id, owner, location, items, value, worn); }

        EquipmentSlot slotAt(int index) {
            for (var slot : ARMOR) if (worn.getOrDefault(slot, -1) == index) return slot;
            return null;
        }


        public static final Codec<Grave> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Grave::id),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Grave::owner),
            GlobalPos.CODEC.fieldOf("location").forGetter(Grave::location),
            ItemStack.CODEC.listOf().fieldOf("items").forGetter(Grave::items),
            Codec.BOOL.optionalFieldOf("marked", false).forGetter(Grave::marked),
            Codec.unboundedMap(EquipmentSlot.CODEC, Codec.INT).optionalFieldOf("worn", Map.of()).forGetter(Grave::worn)
        ).apply(i, Grave::new));
        public int count() { return items.stream().mapToInt(ItemStack::getCount).sum(); }
    }
    /** Counts align with the original stacks. The grave remains the sole source of item data until settlement. */
    record Claim(UUID receipt, UUID grave, long fee, List<Integer> counts) {
        static final Codec<Claim> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("receipt").forGetter(Claim::receipt),
                UUIDUtil.CODEC.fieldOf("grave").forGetter(Claim::grave),
                Codec.LONG.fieldOf("fee").forGetter(Claim::fee),
                Codec.INT.listOf().fieldOf("counts").forGetter(Claim::counts)).apply(i, Claim::new));
    }

    record Retired(UUID id, GlobalPos location) {
        static final Codec<Retired> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Retired::id),
                GlobalPos.CODEC.fieldOf("location").forGetter(Retired::location)).apply(i, Retired::new));
    }

    public static final Codec<GraveStore> CODEC = RecordCodecBuilder.create(i -> i.group(
            Grave.CODEC.listOf().fieldOf("graves").forGetter(s -> List.copyOf(s.graves.values())),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Claim.CODEC).optionalFieldOf("claims", Map.of()).forGetter(s -> s.claims),
            Retired.CODEC.listOf().optionalFieldOf("retired", List.of()).forGetter(s -> List.copyOf(s.retired.values())),
            Codec.STRING.optionalFieldOf("checkpoint", "").forGetter(s -> s.checkpoint)).apply(i, GraveStore::new));
    private static final SavedDataType<GraveStore> TYPE = new SavedDataType<>(Jugcraft.id("death_graves"), GraveStore::new, CODEC, null);
    private final Map<UUID, Grave> graves = new LinkedHashMap<>();
    public GraveStore() {}
    final Map<UUID, Claim> claims = new HashMap<>();
    final Map<GlobalPos, Retired> retired = new HashMap<>();
    private record Region(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, long chunk) {
        Region(GlobalPos pos) { this(pos.dimension(), net.minecraft.world.level.ChunkPos.pack(pos.pos())); }
    }
    private final Map<Region,Set<GlobalPos>> byChunk = new HashMap<>();
    Set<GlobalPos> retiredIn(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, long chunk) {
        return byChunk.isEmpty() ? null : byChunk.get(new Region(dimension, chunk));
    }
    void retire(Retired marker) {
        retired.put(marker.location(), marker);
        byChunk.computeIfAbsent(new Region(marker.location()), k -> new HashSet<>()).add(marker.location());
        setDirty();
    }
    void forgetMarker(GlobalPos location) {
        if (retired.remove(location) == null) return;
        var region = new Region(location);
        var entries = byChunk.get(region);
        entries.remove(location);
        if (entries.isEmpty()) byChunk.remove(region);
        setDirty();
    }
    String checkpoint = "";
    private GraveStore(List<Grave> records, Map<UUID,Claim> claims, List<Retired> retired, String checkpoint) {
        for (var record : records) graves.put(record.id(), record);
        this.claims.putAll(claims);
        for (var marker : retired) retire(marker);
        this.checkpoint = checkpoint;
    }

    Grave markerAt(GlobalPos location) {
        return graves.values().stream().filter(g -> g.marked() && g.location().equals(location)).findFirst().orElse(null);
    }
    public static GraveStore get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
    public List<Grave> owned(UUID owner) { return graves.values().stream().filter(g -> g.owner().equals(owner)).toList(); }
    public Grave at(GlobalPos location) { return graves.values().stream().filter(g -> g.location().equals(location)).findFirst().orElse(null); }
    public Grave get(UUID id) { return graves.get(id); }
    public void put(Grave grave) { graves.put(grave.id(), grave); setDirty(); }
    public void remove(UUID id) { if (graves.remove(id) != null) setDirty(); }
}
