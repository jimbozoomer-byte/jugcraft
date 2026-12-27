package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Private, server-side filter lists. Frequencies, area, machine state and permissions never travel. */
final class MinerLibrary extends SavedData {
    static final int LIMIT = 12, LENGTH = 24;
    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9 ._-]{0,23}");

    record Entry(String name, List<MinerPlan.Rule> rules, Item fill, boolean inverse) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.string(1, LENGTH).fieldOf("name").forGetter(Entry::name),
                MinerPlan.Rule.CODEC.listOf(1, MinerPlan.LIMIT).fieldOf("rules").forGetter(Entry::rules),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("fill").forGetter(Entry::fill),
                Codec.BOOL.fieldOf("inverse").forGetter(Entry::inverse)
        ).apply(b, Entry::new));

        MinerPlan apply(MinerPlan draft) {
            int flags = inverse ? draft.flags() | MinerPlan.INVERSE : draft.flags() & ~MinerPlan.INVERSE;
            return draft.filter(rules).settings(flags, fill);
        }
    }

    private record Shelf(UUID owner, List<Entry> entries) {
        static final Codec<Shelf> CODEC = RecordCodecBuilder.create(b -> b.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Shelf::owner),
                Entry.CODEC.listOf(1, LIMIT).fieldOf("lists").forGetter(Shelf::entries)
        ).apply(b, Shelf::new));
    }
    static final Codec<MinerLibrary> CODEC = Shelf.CODEC.listOf().xmap(MinerLibrary::new, store ->
            store.shelves.entrySet().stream().map(row -> new Shelf(row.getKey(), row.getValue())).toList());
    private static final SavedDataType<MinerLibrary> TYPE = new SavedDataType<>(
            Jugcraft.id("miner_filter_lists"), MinerLibrary::new, CODEC, null);
    private final Map<UUID, List<Entry>> shelves = new HashMap<>();

    private MinerLibrary() {}
    private MinerLibrary(List<Shelf> rows) {
        for (var row : rows) shelves.put(row.owner, List.copyOf(row.entries));
    }

    static MinerLibrary get(ServerLevel world) {
        return world.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    List<Entry> entries(UUID owner) { return shelves.getOrDefault(owner, List.of()); }

    int find(UUID owner, String name) {
        var entries = entries(owner);
        for (int i = 0; i < entries.size(); i++) if (name.equalsIgnoreCase(entries.get(i).name)) return i;
        return -1;
    }

    int store(UUID owner, String name, MinerPlan plan, boolean replace) {
        if (!NAME.matcher(name).matches() || plan.rules().isEmpty() || !plan.safeReplacements()) return -1;
        int index = find(owner, name);
        if (replace != (index >= 0)) return -1;
        var rows = new ArrayList<>(entries(owner));
        var entry = new Entry(name, plan.rules(), plan.replacement(), plan.on(MinerPlan.INVERSE));
        if (index >= 0) rows.set(index, entry);
        else {
            if (rows.size() >= LIMIT) return -1;
            index = rows.size();
            rows.add(entry);
        }
        shelves.put(owner, List.copyOf(rows));
        setDirty();
        return index;
    }

    void erase(UUID owner, Entry entry) {
        var rows = new ArrayList<>(entries(owner));
        if (!rows.remove(entry)) return;
        if (rows.isEmpty()) shelves.remove(owner);
        else shelves.put(owner, List.copyOf(rows));
        setDirty();
    }
}
