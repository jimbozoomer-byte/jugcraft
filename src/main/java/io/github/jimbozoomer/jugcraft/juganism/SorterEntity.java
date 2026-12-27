package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Samples are item identities, never an inventory. The only items moved are in the attached source. */
public final class SorterEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int SIZE = 9;
    private static final int MOD_MASK = (1 << SIZE) - 1;
    record TagFilter(int slot, TagKey<Item> key) {
        static final Codec<TagFilter> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, SIZE - 1).fieldOf("slot").forGetter(TagFilter::slot),
                Identifier.CODEC.fieldOf("tag").forGetter(TagFilter::id)
        ).apply(i, TagFilter::new));

        TagFilter(int slot, Identifier id) { this(slot, TagKey.create(Registries.ITEM, id)); }
        Identifier id() { return key.location(); }
    }

    private final ItemStack[] filters = new ItemStack[SIZE];
    private final TagFilter[] tags = new TagFilter[SIZE];
    private final int[] colors = new int[SIZE + 1];
    private final int[] ranges = new int[SIZE];
    private int modMask;
    private boolean single, eject, roundRobin;
    private int turn, count;

    SorterEntity(BlockPos pos, BlockState state) {
        super(Juganism.sorterType, pos, state);
        Arrays.fill(filters, ItemStack.EMPTY);
        Arrays.fill(colors, -1);
    }

    ItemStack sample(int slot) { return filters[slot]; }
    private int find(Item item) {
        for (int i = 0; i < SIZE; i++) if (filters[i].is(item)) return i;
        return -1;
    }
    // One route owns each item, even when its minimum cannot be met. Earlier samples win.
    private int route(Item item) {
        for (int i = 0; i < SIZE; i++) {
            if (filters[i].isEmpty()) continue;
            if (tags[i] != null) {
                if (item.builtInRegistryHolder().is(tags[i].key())) return i;
                continue;
            }
            if (filters[i].is(item) || (modMask & (1 << i)) != 0
                    && BuiltInRegistries.ITEM.getKey(filters[i].getItem()).getNamespace()
                    .equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) return i;
        }
        return eject ? SIZE : -1;
    }
    boolean assign(int slot, ItemStack stack) {
        if (!stack.isEmpty() && find(stack.getItem()) >= 0) return false;
        if (!filters[slot].isEmpty()) count--;
        tags[slot] = null;
        filters[slot] = stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem());
        if (stack.isEmpty()) {
            colors[slot] = -1;
            ranges[slot] = 0;
            modMask &= ~(1 << slot);
        } else count++;
        setChanged();
        return true;
    }
    // Store identifiers, never a position in a tag list. The server resolves the
    // current sample's choices only on edits. Sorting makes cycling predictable.
    private void cycleTag(int slot, int delta) {
        var available = filters[slot].typeHolder().tags()
                .sorted(Comparator.comparing(t -> t.location().toString())).toList();
        modMask &= ~(1 << slot);
        int at = tags[slot] == null ? -1 : available.indexOf(tags[slot].key());
        if (available.isEmpty()) tags[slot] = null;
        else {
            if (at < 0 && delta < 0) at = 0;
            int next = Math.floorMod(at + delta, available.size());
            tags[slot] = new TagFilter(slot, available.get(next));
        }
        labelSample(slot);
    }

    // Only the non-pickup ghost is named. The client sees the server's ID even
    // after a pack is removed. No source item or client-supplied name is used.
    private void labelSample(int slot) {
        var ghost = new ItemStack(filters[slot].getItem());
        if (tags[slot] != null) ghost.set(DataComponents.CUSTOM_NAME, Component.literal("#" + tags[slot].id()));
        filters[slot] = ghost;
    }

    // Low nine bits mark tag filters. The next four name the first invalid
    // sample (one-based). Recheck live membership after every data reload.
    private int tagStatus() {
        int status = 0;
        for (int i = 0; i < SIZE; i++) if (tags[i] != null) {
            status |= 1 << i;
            if ((status >>> SIZE) == 0 && !filters[i].typeHolder().is(tags[i].key())) status |= (i + 1) << SIZE;
        }
        return status;
    }

    // Six bits per limit. Zero is the original 1..64 behavior for old saves and cards.
    static int minimum(int range) { return 1 + (range & 63); }
    static int maximum(int range) { return 64 - (range >>> 6); }
    private static boolean validRange(int range) { return range >= 0 && minimum(range) <= maximum(range); }

    int field(int slot) {
        if (slot <= SIZE) return colors[slot] + 1;
        if (slot == SIZE + 2) return modMask;
        if (slot == SorterMenu.TAG_STATUS) return tagStatus();
        if (slot >= SIZE + 3) return ranges[slot - SIZE - 3];
        return (single ? 1 : 0) | (eject ? 2 : 0) | (roundRobin ? 4 : 0);
    }

    private boolean edit(int slot, SorterMenu.Edit action) {
        if (filters[slot].isEmpty()) return false;
        int min = minimum(ranges[slot]), max = maximum(ranges[slot]);
        switch (action) {
            case SCOPE -> {
                if (tags[slot] != null) {
                    tags[slot] = null;
                    labelSample(slot);
                } else if ((modMask & (1 << slot)) != 0) cycleTag(slot, 1);
                else modMask |= 1 << slot;
            }
            case PREVIOUS_TAG, NEXT_TAG -> {
                if (tags[slot] == null) return false;
                cycleTag(slot, action.delta);
            }
            case RESET -> ranges[slot] = 0;
            case MIN_DOWN, MIN_UP, MIN_DOWN_8, MIN_UP_8 ->
                    ranges[slot] = (Math.clamp(min + action.delta, 1, max) - 1) | ((64 - max) << 6);
            case MAX_DOWN, MAX_UP, MAX_DOWN_8, MAX_UP_8 ->
                    ranges[slot] = (min - 1) | ((64 - Math.clamp(max + action.delta, min, 64)) << 6);
        }
        setChanged();
        return true;
    }

    boolean control(int button) {
        if (button > SorterMenu.ROUND) {
            int index = button - SorterMenu.ROUND - 1;
            if (index >= SorterMenu.TAG_START) {
                int extra = index - SorterMenu.TAG_START;
                return extra < SIZE * 2 && edit(extra / 2,
                        extra % 2 == 0 ? SorterMenu.Edit.PREVIOUS_TAG : SorterMenu.Edit.NEXT_TAG);
            }
            return edit(index / SorterMenu.EDIT_COUNT, SorterMenu.Edit.values()[index % SorterMenu.EDIT_COUNT]);
        }
        switch (button) {
            case SorterMenu.SINGLE -> single = !single;
            case SorterMenu.EJECT -> eject = !eject;
            case SorterMenu.ROUND -> roundRobin = !roundRobin;
            default -> {
                if (button < 0 || button > SIZE || (button != SIZE && filters[button].isEmpty())) return false;
                colors[button] = (colors[button] + 2) % 17 - 1;
            }
        }
        setChanged();
        return true;
    }

    ConfigurationCard.Settings settings() {
        // Retain the original ten values. Each has 17 color choices (-1..15) and a
        // quotient for that filter's range, or the nine mod switches on the fallback.
        var values = new ArrayList<Integer>(SIZE + 1);
        for (int i = 0; i <= SIZE; i++) values.add(colors[i] + 17 * (i == SIZE ? modMask : ranges[i]));
        return new ConfigurationCard.Settings("sorter",
                Arrays.stream(filters).map(s -> BuiltInRegistries.ITEM.getKey(s.getItem())).toList(),
                values, field(SIZE + 1), Arrays.stream(tags).filter(t -> t != null).toList());
    }

    boolean applySettings(ConfigurationCard.Settings settings) {
        if (!settings.kind().equals("sorter") || settings.filters().size() != SIZE || settings.values().size() != SIZE + 1
                || settings.values().stream().anyMatch(c -> c < -1 || c > HeaterEntity.MAX_RATE)) return false;
        int mask = (settings.values().get(SIZE) + 1) / 17;
        if (mask > MOD_MASK) return false;
        var items = new ItemStack[SIZE];
        var limits = new int[SIZE];
        var seen = new HashSet<Item>();
        for (int i = 0; i < SIZE; i++) {
            var item = BuiltInRegistries.ITEM.getOptional(settings.filters().get(i)).orElse(null);
            if (item == null) return false;
            items[i] = new ItemStack(item);
            limits[i] = (settings.values().get(i) + 1) / 17;
            if (!validRange(limits[i])) return false;
            if (items[i].isEmpty()) {
                if (limits[i] != 0 || (mask & (1 << i)) != 0) return false;
            } else if (!seen.add(item)) return false;
        }
        var rules = new TagFilter[SIZE];
        for (var rule : settings.tags()) {
            int slot = rule.slot();
            if (slot < 0 || slot >= SIZE || rules[slot] != null || items[slot].isEmpty()
                    || (mask & (1 << slot)) != 0) return false;
            rules[slot] = rule;
        }
        System.arraycopy(items, 0, filters, 0, SIZE);
        System.arraycopy(rules, 0, tags, 0, SIZE);
        for (int i = 0; i < SIZE; i++) if (tags[i] != null) labelSample(i);
        System.arraycopy(limits, 0, ranges, 0, SIZE);
        modMask = mask;
        count = seen.size();
        for (int i = 0; i <= SIZE; i++) colors[i] = (settings.values().get(i) + 1) % 17 - 1;
        single = (settings.flags() & 1) != 0;
        eject = (settings.flags() & 2) != 0;
        roundRobin = (settings.flags() & 4) != 0;
        turn = 0;
        setChanged();
        return true;
    }

    private static final class Candidate {
        final int route;
        int needed;
        Candidate(int route, int needed) { this.route = route; this.needed = needed; }
    }

    private int required(int route) { return single || route == SIZE ? 1 : minimum(ranges[route]); }

    boolean send(ServerLevel level, Direction side) {
        if (count == 0 && !eject || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        // An unavailable tag has unknown members. Pause before scanning the
        // source so fallback or a broader rule cannot drain its former items.
        if ((tagStatus() >>> SIZE) != 0) return false;
        var home = worldPosition.relative(side.getOpposite());
        if (!level.hasChunkAt(home) || !ClaimTransfers.allowed(level, home, worldPosition)
                || !TransportAttachments.openEdge(level, home, side)) return false;
        var source = ItemStorage.SIDED.find(level, home, side);
        if (source == null || !source.supportsExtraction()) return false;
        // Prefer the first configured item with a viable destination. Never spill a blocked
        // filtered item through the fallback color. Bound work even with virtual inventories.
        var choices = new LinkedHashMap<ItemVariant, Candidate>();
        int examined = 0, waiting = 0;
        for (var view : source.nonEmptyViews()) {
            if (++examined > 4096) break;
            var resource = view.getResource();
            if (resource.isBlank()) continue;
            var candidate = choices.get(resource);
            if (candidate == null) {
                if (choices.size() == 128) continue;
                int index = route(resource.getItem());
                if (index < 0) continue;
                candidate = new Candidate(index, required(index));
                choices.put(resource, candidate);
                waiting++;
            }
            // Count matching components across slots, so undersized stacks do not burn routing attempts.
            if (candidate.needed > 0) {
                candidate.needed -= (int)Math.min(view.getAmount(), candidate.needed);
                if (candidate.needed == 0) waiting--;
            }
            if (choices.size() == 128 && waiting == 0) break;
        }
        int attempts = 0;
        for (int i = 0; i <= SIZE; i++) {
            if (i == SIZE ? !eject : filters[i].isEmpty()) continue;
            int min = required(i);
            int max = single ? 1 : i == SIZE ? 64 : maximum(ranges[i]);
            for (var choice : choices.entrySet()) {
                if (choice.getValue().route != i || choice.getValue().needed > 0) continue;
                if (++attempts > 16) return false;
                // The source may refuse extraction, a pipe may throttle, or only part may fit.
                // Roll back the entire route, including any earlier destinations, on a short batch.
                try (var tx = Transaction.openOuter()) {
                    long moved = ItemNetworks.pushSorted(level, worldPosition, side, source, home, choice.getKey(),
                            colors[i], roundRobin ? turn : 0, max, tx);
                    if (moved < min) continue;
                    tx.commit();
                }
                if (roundRobin) {
                    turn++;
                    setChanged();
                }
                return true;
            }
        }
        return false;
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public AbstractContainerMenu createMenu(int sync, Inventory inventory, Player player) {
        return new SorterMenu(sync, inventory, this);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for (int i = 0; i < SIZE; i++) if (!filters[i].isEmpty())
            out.store("filter_" + i, Identifier.CODEC, BuiltInRegistries.ITEM.getKey(filters[i].getItem()));
        for (int i = 0; i <= SIZE; i++) if (colors[i] >= 0) out.putInt("color_" + i, colors[i]);
        for (int i = 0; i < SIZE; i++) if (ranges[i] != 0) out.putInt("range_" + i, ranges[i]);
        for (int i = 0; i < SIZE; i++) if (tags[i] != null) out.store("tag_" + i, Identifier.CODEC, tags[i].id());
        if (modMask != 0) out.putInt("mod_mask", modMask);
        out.putBoolean("auto_eject", eject);
        out.putBoolean("round_robin", roundRobin);
        out.putBoolean("single", single);
        out.putInt("turn", turn);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        count = 0;
        modMask = in.getIntOr("mod_mask", 0) & MOD_MASK;
        for (int i = 0; i < SIZE; i++) {
            filters[i] = in.read("filter_" + i, Identifier.CODEC).flatMap(BuiltInRegistries.ITEM::getOptional)
                    .map(ItemStack::new).orElse(ItemStack.EMPTY);
            var tag = in.read("tag_" + i, Identifier.CODEC).orElse(null);
            tags[i] = tag != null && !filters[i].isEmpty() ? new TagFilter(i, tag) : null;
            if (tags[i] != null) {
                modMask &= ~(1 << i);
                labelSample(i);
            }
            int range = in.getIntOr("range_" + i, 0);
            ranges[i] = !filters[i].isEmpty() && validRange(range) ? range : 0;
            if (!filters[i].isEmpty()) count++;
            else modMask &= ~(1 << i);
        }
        for (int i = 0; i <= SIZE; i++) colors[i] = Math.clamp(in.getIntOr("color_" + i, -1), -1, 15);
        eject = in.getBooleanOr("auto_eject", false);
        roundRobin = in.getBooleanOr("round_robin", false);
        single = in.getBooleanOr("single", false);
        turn = in.getIntOr("turn", 0);
    }
}
