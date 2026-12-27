package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockTarget.Reason;

/** Incremental, loaded-only survey. Keep the last sample working while the next one is collected. */
final class OverclockZone {
    record Filter(String text, Identifier key, TagKey<Block> tag) {
        static Filter parse(String text) {
            if (text.isEmpty() || text.length() > 100) return null;
            boolean mod = text.startsWith("@"), tag = text.startsWith("#");
            var key = Identifier.tryParse(mod ? text.substring(1) + ":any" : tag ? text.substring(1) : text);
            if (key == null || key.getPath().isEmpty() || mod && !text.equals("@" + key.getNamespace())) return null;
            if (tag && key.toString().length() >= 100) return null;
            if (!tag && !mod && !BuiltInRegistries.BLOCK.containsKey(key)) return null;
            return new Filter(mod ? "@" + key.getNamespace() : (tag ? "#" : "") + key,
                    key, tag ? TagKey.create(Registries.BLOCK, key) : null);
        }

        boolean test(Block block) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            return tag != null ? block.builtInRegistryHolder().is(tag)
                    : text.startsWith("@") ? key.getNamespace().equals(id.getNamespace()) : key.equals(id);
        }
    }
    static final class Group {
        final Block block;
        int count, applied, grown, seen;
        Group(Block block) { this.block = block; }
    }

    private record Site(BlockPos pos, Block block, double distance) {}
    private static final Comparator<Site> NEAREST = Comparator.comparingDouble(Site::distance).thenComparing(Site::pos);
    private final PriorityQueue<Site> next = new PriorityQueue<>(NEAREST.reversed());
    private final HashMap<Block, Boolean> eligible = new HashMap<>();
    private final LinkedHashMap<Block, Group> groups = new LinkedHashMap<>();
    private List<Site> targets = List.of();
    List<Group> summary = List.of();
    final List<Filter> filters = new ArrayList<>();
    int radius = 16, low = -16, high = 16, frequency = -1;
    boolean blacklist, running;
    private int index, turn, entries;
    private long rescan;
    int count() { return targets.size(); }
    int progress() { return entries == 0 ? 0 : index * 100 / entries; }

    void clear() {
        next.clear();
        groups.clear();
        eligible.clear();
        targets = List.of();
        summary = List.of();
        rescan = index = turn = entries = 0;
    }

    private boolean matches(Block block) {
        for (var rule : filters) if (rule.test(block)) return !blacklist;
        return blacklist;
    }

    private void scan(ServerLevel world, OverclockEntity clock, OverclockBudget budget) {
        if (world.getGameTime() < rescan) return;
        var base = clock.getBlockPos();
        int width = 2 * radius + 1;
        entries = width * width * (high - low + 1);
        if (index == entries) {
            index = 0;
            eligible.clear();
        }
        int stop = index + Math.min(entries - index, Math.min(512, budget.scans));
        budget.scans -= stop - index;
        var cursor = new BlockPos.MutableBlockPos();
        while (index < stop) {
            int n = index++;
            cursor.set(base.getX() + n % width - radius, base.getY() + low + n / (width * width),
                    base.getZ() + n / width % width - radius);
            if (world.isOutsideBuildHeight(cursor) || !world.hasChunkAt(cursor)
                    || !world.getWorldBorder().isWithinBounds(cursor)) continue;
            var state = world.getBlockState(cursor);
            var block = state.getBlock();
            if (state.isAir() || !OverclockTarget.supports(block)
                    || !eligible.computeIfAbsent(block, this::matches)) continue;
            if (block instanceof RefineryBlock refinery && refinery.part() != RefineryBlock.Part.CONTROLLER)
                continue;
            if ((block == net.minecraft.world.level.block.Blocks.CACTUS || block == net.minecraft.world.level.block.Blocks.SUGAR_CANE)
                    && world.getBlockState(cursor.below()).is(block)) continue;
            double d = cursor.distSqr(base);
            if (next.size() >= budget.targets && d > next.peek().distance) continue;
            if (!ClaimTransfers.allowed(world, base, cursor) || !LandRegistry.mayBuildFor(clock.owner, world, cursor)) continue;
            next.add(new Site(cursor.immutable(), block, d));
            while (next.size() > budget.targets) next.remove();
        }
        if (index < entries) return;
        targets = next.stream().sorted(NEAREST).limit(budget.targets).toList();
        groups.clear();
        for (var site : targets) groups.computeIfAbsent(site.block, Group::new).count++;
        summary = List.copyOf(groups.values());
        next.clear();
        turn = 0;
        rescan = world.getGameTime() + 100;
    }

    Reason step(ServerLevel world, OverclockEntity clock, OverclockBudget budget) {
        if (!running) return Reason.IDLE;
        if (!blacklist && filters.isEmpty()) return Reason.FILTER;
        scan(world, clock, budget);
        if (targets.isEmpty()) return index < entries ? Reason.SEEK : Reason.EMPTY;
        Reason status = Reason.WAIT;
        for (int i = 0; i < Math.min(64, Math.min(targets.size(), budget.targets)); i++) {
            if (budget.left == 0 || budget.probes == 0) { status = Reason.LIMIT; break; }
            if (clock.energy.getAmount() < OverclockTarget.PRICE) { status = Reason.LOW; break; }
            var site = targets.get(turn++);
            Group group = groups.get(site.block);
            group.seen++;
            int paid = clock.paid;
            Reason result = Reason.UNLOADED;
            if (world.hasChunkAt(site.pos)) {
                var state = world.getBlockState(site.pos);
                if (state.is(site.block)) result = OverclockTarget.serve(world, clock, site.pos, state, budget, budget.zoneSpeed);
            }
            group.applied += clock.paid - paid;
            if (result == Reason.GROWN) group.grown++;
            if (result == Reason.ACTIVE) clock.active++;
            else if (result != Reason.WAIT && result != Reason.EMPTY) status = result;
            if (turn >= targets.size()) {
                turn = 0;
                break;
            }
        }
        return clock.active > 0 ? Reason.ACTIVE : status;
    }

    void beginRound() {
        if (turn == 0) for (var group : summary) group.grown = group.applied = group.seen = 0;
    }
}
