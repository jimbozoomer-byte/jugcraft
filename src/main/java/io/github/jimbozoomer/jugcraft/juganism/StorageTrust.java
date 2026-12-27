package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The desk edits the viewer's record. It never carries a roster or a key when broken. */
final class StorageTrust extends SavedData {
    static final int MAX = 12;
    record Guest(UUID id, String name) {
        static final Codec<Guest> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Guest::id),
                Codec.string(1, 64).fieldOf("name").forGetter(Guest::name)).apply(i, Guest::new));
        static Guest of(ServerPlayer player) {
            return new Guest(player.getUUID(), player.getGameProfile().name());
        }
    }
    private record Entry(UUID owner, boolean sharing, List<Guest> friends) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Entry::owner),
                Codec.BOOL.fieldOf("sharing").forGetter(Entry::sharing),
                Guest.CODEC.listOf(0, MAX).fieldOf("friends").forGetter(Entry::friends)).apply(i, Entry::new));
    }
    private static final class Profile {
        boolean sharing;
        final Map<UUID, Guest> friends = new LinkedHashMap<>();
    }
    private final Map<UUID, Profile> profiles = new HashMap<>();
    static final Codec<StorageTrust> CODEC = Entry.CODEC.listOf().xmap(StorageTrust::new,
            data -> data.profiles.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue().sharing,
                    List.copyOf(e.getValue().friends.values()))).toList());
    private static final SavedDataType<StorageTrust> TYPE = new SavedDataType<>(Jugcraft.id("storage_trust"),
            StorageTrust::new, CODEC, null);
    StorageTrust() {}
    private StorageTrust(List<Entry> values) {
        for (var record : values) {
            var profile = new Profile();
            for (var guest : record.friends) if (!guest.id.equals(record.owner)) profile.friends.put(guest.id, guest);
            if (!profile.friends.isEmpty()) {
                profile.sharing = record.sharing;
                profiles.put(record.owner, profile);
            }
        }
    }
    static StorageTrust get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    List<Guest> friends(UUID owner) {
        var profile = profiles.get(owner);
        return profile == null ? List.of() : List.copyOf(profile.friends.values());
    }
    boolean sharing(UUID owner) {
        var profile = profiles.get(owner);
        return profile != null && profile.sharing;
    }
    boolean listed(UUID owner, UUID guest) {
        var profile = profiles.get(owner);
        return profile != null && profile.friends.containsKey(guest);
    }
    boolean admits(UUID owner, UUID visitor) {
        var profile = profiles.get(owner);
        return profile != null && profile.sharing && profile.friends.containsKey(visitor);
    }
    boolean setSharing(UUID owner, boolean value) {
        var profile = profiles.get(owner);
        if (profile == null || profile.sharing == value) return false;
        profile.sharing = value;
        setDirty();
        return true;
    }
    boolean add(UUID owner, Guest guest) {
        if (owner.equals(guest.id)) return false;
        var profile = profiles.computeIfAbsent(owner, ignored -> new Profile());
        if (profile.friends.size() >= MAX || profile.friends.putIfAbsent(guest.id, guest) != null) return false;
        setDirty();
        return true;
    }
    boolean remove(UUID owner, UUID guest) {
        var profile = profiles.get(owner);
        if (profile == null || profile.friends.remove(guest) == null) return false;
        if (profile.friends.isEmpty()) profiles.remove(owner);
        setDirty();
        return true;
    }
}
