package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * A drive's serial references a single ledger in the save. Its item never has to send
 * thousands of stacks to a client. Only mounted, loaded drives join a frequency.
 */
final class QioStorage extends SavedData {
    record Channel(UUID owner, int number) {}
    private static final QioDrive.Tier[] TIERS = QioDrive.Tier.values();

    private record Entry(ItemVariant item, long amount) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemVariant.CODEC.fieldOf("item").forGetter(Entry::item),
                Codec.LONG.validate(n -> n > 0 && n <= 16_000_000_000L
                        ? com.mojang.serialization.DataResult.success(n)
                        : com.mojang.serialization.DataResult.error(() -> "Invalid QIO quantity")).fieldOf("count").forGetter(Entry::amount)
        ).apply(i, Entry::new));
    }

    static final class Drive {
        static final Codec<Drive> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("serial").forGetter(d -> d.serial),
                UUIDUtil.CODEC.fieldOf("owner").forGetter(d -> d.owner),
                Codec.intRange(0, 3).fieldOf("tier").forGetter(d -> d.tier),
                Entry.CODEC.listOf(0, 8192).fieldOf("items").forGetter(Drive::entries)
        ).apply(i, Drive::new));

        final UUID serial, owner;
        final int tier;
        private final LinkedHashMap<ItemVariant, Long> counts = new LinkedHashMap<>();
        private long used, revision, typeRevision;

        Drive(UUID serial, UUID owner, int tier, List<Entry> entries) {
            this.serial = serial;
            this.owner = owner;
            this.tier = tier;
            for (Entry entry : entries) {
                counts.merge(entry.item(), entry.amount(), Math::addExact);
                used += entry.amount();
            }
        }

        private List<Entry> entries() {
            var entries = new ArrayList<Entry>(counts.size());
            counts.forEach((key, value) -> entries.add(new Entry(key, value)));
            return entries;
        }

        long amount(ItemVariant key) { return counts.getOrDefault(key, 0L); }
        long used() { return used; }
        int types() { return counts.size(); }
        long capacity() { return TIERS[tier].capacity; }
        long space(ItemVariant key) {
            if (types() >= TIERS[tier].types && !counts.containsKey(key)) return 0;
            return Math.max(0, capacity() - used);
        }
        private void change(ItemVariant key, long delta) {
            long old = amount(key);
            long next = old + delta;
            if (old == 0 || next == 0) typeRevision++;
            revision++;
            if (next == 0) counts.remove(key);
            else counts.put(key, next);
            used += delta;
        }
    }

    static final Codec<QioStorage> CODEC = Drive.CODEC.listOf().xmap(QioStorage::new,
            store -> List.copyOf(store.drives.values()));
    private static final SavedDataType<QioStorage> TYPE = new SavedDataType<>(Jugcraft.id("qio_drives"),
            QioStorage::new, CODEC, null);

    private final Map<UUID, Drive> drives = new HashMap<>();
    private final Map<Channel, LinkedHashSet<QioEntity>> arrays = new HashMap<>();
    private final View empty = new View(List.of());

    private QioStorage() {}
    private QioStorage(List<Drive> loaded) {
        loaded.forEach(d -> drives.put(d.serial, d));
    }

    static QioStorage get(ServerLevel world) {
        return world.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    void connect(QioEntity array) {
        if (array.channel() != null) arrays.computeIfAbsent(array.channel(), k -> new LinkedHashSet<>()).add(array);
    }

    void disconnect(QioEntity array) {
        var group = arrays.get(array.channel());
        if (group != null && group.remove(array) && group.isEmpty()) arrays.remove(array.channel());
    }

    Drive read(ItemStack stack, UUID owner) {
        if (!(stack.getItem() instanceof QioDrive item) || stack.getCount() != 1) return null;
        Drive drive = drives.get(stack.get(Juganism.qioSerial));
        return drive != null && owner.equals(drive.owner) && item.tier.ordinal() == drive.tier ? drive : null;
    }

    boolean mount(ItemStack stack, UUID owner) {
        if (!(stack.getItem() instanceof QioDrive item) || stack.getCount() != 1) return false;
        if (stack.has(Juganism.qioSerial)) {
            if (read(stack, owner) == null) return false;
        } else {
            UUID serial = UUID.randomUUID();
            drives.put(serial, new Drive(serial, owner, item.tier.ordinal(), List.of()));
            stack.set(Juganism.qioSerial, serial);
            setDirty();
        }
        return true;
    }

    void unmount(ItemStack stack, UUID owner) {
        var drive = read(stack, owner);
        if (drive != null && drive.used() == 0) {
            drives.remove(drive.serial);
            stack.remove(Juganism.qioSerial);
            setDirty();
        }
    }

    static boolean accepts(ItemVariant key) {
        if (key.isBlank() || !key.getItem().canFitInsideContainerItems()) return false;
        var stack = key.toStack();
        return !stack.has(DataComponents.CONTAINER) && !stack.has(DataComponents.BUNDLE_CONTENTS)
                && !stack.has(Juganism.binContents) && !stack.has(Juganism.qioSerial);
    }

    // A dashboard or paused bus needs only its lamp. Stop at the first authorized
    // drive. Never cache a positive result across changes to claims or loaded chunks.
    boolean online(Channel channel) {
        var group = arrays.get(channel);
        if (group == null || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        for (var array : group) {
            int start = array.firstOccupied();
            if (start == QioEntity.BAYS || !channel.equals(array.channel()) || !array.available()) continue;
            for (int i = start; i < QioEntity.BAYS; i++)
                if (read(array.bay(i), channel.owner()) != null) return true;
        }
        return false;
    }

    // Called only on the server thread. Re-evaluate land permissions even if the menu was already open.
    View open(Channel channel) {
        var group = arrays.get(channel);
        if (group == null || !JugcraftConfig.isFeatureEnabled("machines")) return empty;
        // Allocate the ordered set only when two distinct ledgers are visible.
        Drive first = null;
        LinkedHashSet<Drive> unique = null;
        for (var array : group) {
            int start = array.firstOccupied();
            if (start == QioEntity.BAYS || !channel.equals(array.channel()) || !array.available()) continue;
            for (int i = start; i < QioEntity.BAYS; i++) {
                var drive = read(array.bay(i), channel.owner());
                if (drive == null || drive == first) continue;
                if (first == null) first = drive;
                else {
                    if (unique == null) {
                        unique = new LinkedHashSet<>();
                        unique.add(first);
                    }
                    unique.add(drive);
                }
            }
        }
        if (first == null) return empty;
        return new View(unique == null ? List.of(first) : List.copyOf(unique));
    }

    enum Exchange { OK, OFFLINE, MISSING, FULL, INVALID }

    private static final class Draft {
        final Drive drive;
        final Map<ItemVariant, Long> delta = new LinkedHashMap<>();
        int types;
        long used;

        Draft(Drive drive) {
            this.drive = drive;
            types = drive.types();
            used = drive.used();
        }

        long amount(ItemVariant item) { return drive.amount(item) + delta.getOrDefault(item, 0L); }

        void add(ItemVariant item, long change) {
            long old = amount(item);
            if (old == 0) types++;
            if (old + change == 0) types--;
            used += change;
            delta.merge(item, change, Long::sum);
        }

        void apply() {
            delta.forEach((key, change) -> {
                if (change != 0) drive.change(key, change);
            });
        }
    }

    final class View {
        private final List<Drive> mounted;
        private final long version, types, capacity;

        private View(List<Drive> mounted) {
            this.mounted = mounted;
            long version = 0, types = 0, capacity = 0;
            // Both counters only advance. Compare the drive list as well, including ejections and permission changes.
            for (var drive : mounted) {
                version += drive.revision;
                types += drive.typeRevision;
                capacity += drive.capacity();
            }
            this.version = version;
            this.types = types;
            this.capacity = capacity;
        }

        boolean sameTypes(View other) {
            return other != null && types == other.types && mounted.equals(other.mounted);
        }
        boolean same(View other) {
            return sameTypes(other) && version == other.version;
        }

        int size() { return mounted.size(); }
        long capacity() { return capacity; }
        // Only the tier capacities are immutable. Transfers can change all counts within this view.
        long used() {
            long total = 0;
            for (var drive : mounted) total += drive.used();
            return total;
        }
        boolean full() {
            for (var drive : mounted) if (drive.used() < drive.capacity()) return false;
            return true;
        }
        boolean contains(ItemVariant key) {
            for (var drive : mounted) if (drive.amount(key) > 0) return true;
            return false;
        }
        long amount(ItemVariant key) {
            long total = 0;
            for (var drive : mounted) total += drive.amount(key);
            return total;
        }
        long space(ItemVariant key) { return space(key, Long.MAX_VALUE); }
        long space(ItemVariant key, long limit) {
            if (limit <= 0 || !accepts(key)) return 0;
            long total = 0;
            for (var drive : mounted) {
                total += drive.space(key);
                if (total >= limit) return limit;
            }
            return total;
        }

        Map<ItemVariant, Long> catalog() {
            var result = new LinkedHashMap<ItemVariant, Long>();
            for (var drive : mounted) drive.counts.forEach((key, count) -> result.merge(key, count, Long::sum));
            return result;
        }

        /**
         * Simulate the entire withdrawal before routing products and container returns.
         * Only touch the affected keys. A full drive can reuse slots vacated by this job.
         * A request and its commit must use a freshly opened view on the server thread.
         */
        Exchange exchange(Map<ItemVariant, Long> cost, Map<ItemVariant, Long> products, boolean commit) {
            if (mounted.isEmpty()) return Exchange.OFFLINE;
            if (cost.isEmpty() || products.isEmpty()) return Exchange.INVALID;
            return transfer(cost, products, commit);
        }

        // A dashboard can withdraw ingredients, return unused stacks, or do both.
        Exchange transfer(Map<ItemVariant, Long> cost, Map<ItemVariant, Long> products, boolean commit) {
            if (cost.isEmpty() && products.isEmpty()) return Exchange.OK;
            if (mounted.isEmpty()) return Exchange.OFFLINE;
            Map<Drive, Draft> changes = new LinkedHashMap<>();
            for (var entry : cost.entrySet()) {
                ItemVariant key = entry.getKey();
                long left = entry.getValue();
                if (left <= 0 || !accepts(key)) return Exchange.INVALID;
                for (var drive : mounted) {
                    long take = Math.min(left, drive.amount(key));
                    if (take == 0) continue;
                    changes.computeIfAbsent(drive, Draft::new).add(key, -take);
                    left -= take;
                    if (left == 0) break;
                }
                if (left > 0) return Exchange.MISSING;
            }
            for (var entry : products.entrySet()) {
                ItemVariant key = entry.getKey();
                long left = entry.getValue();
                if (left <= 0 || !accepts(key)) return Exchange.INVALID;
                for (int pass = 0; pass < 2 && left > 0; pass++) {
                    for (var drive : mounted) {
                        // A failed fit should not allocate a draft and delta map per drive.
                        Draft draft = changes.get(drive);
                        boolean existing = (draft == null ? drive.amount(key) : draft.amount(key)) > 0;
                        if (existing != (pass == 0)) continue;
                        int types = draft == null ? drive.types() : draft.types;
                        if (!existing && types >= TIERS[drive.tier].types) continue;
                        long used = draft == null ? drive.used() : draft.used;
                        long n = Math.min(left, drive.capacity() - used);
                        if (n <= 0) continue;
                        changes.computeIfAbsent(drive, Draft::new).add(key, n);
                        left -= n;
                        if (left == 0) break;
                    }
                }
                if (left > 0) return Exchange.FULL;
            }
            if (commit) {
                changes.values().forEach(Draft::apply);
                setDirty();
            }
            return Exchange.OK;
        }

        long insert(ItemVariant key, long requested) {
            if (requested <= 0 || !accepts(key)) return 0;
            long left = requested;
            // Fill an existing type before spending a type slot on another drive.
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (var drive : mounted) {
                    if (drive.counts.containsKey(key) != (pass == 0)) continue;
                    long n = Math.min(left, drive.space(key));
                    if (n <= 0) continue;
                    drive.change(key, n);
                    left -= n;
                    if (left == 0) break;
                }
            }
            if (requested != left) setDirty();
            return requested - left;
        }

        long extract(ItemVariant key, long requested) {
            if (requested <= 0) return 0;
            long left = requested;
            for (var drive : mounted) {
                long n = Math.min(left, drive.amount(key));
                if (n <= 0) continue;
                drive.change(key, -n);
                left -= n;
                if (left == 0) break;
            }
            if (requested != left) setDirty();
            return requested - left;
        }
    }
}
