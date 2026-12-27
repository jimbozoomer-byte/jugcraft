package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Plans against plain QIO stacks without extracting them. A stack of frames replaces recursive
 * recipe search so an expensive tag or a packing cycle can yield to the next server tick.
 */
final class CrafterPlanner {
    static final int MAX_AMOUNT = 4096, MAX_TYPES = 128, MAX_STEPS = 256;
    private static final int MAX_DEPTH = 12, MAX_NODES = 8192, MAX_CRAFTS = 16_777_216;
    enum State { SEARCHING, READY, MISSING, INVALID, LIMIT }
    record Shortage(Item item, int count, Item forItem) {}
    record Step(Item item, int crafts, int ticks) {}
    record Plan(Map<ItemVariant, Long> consume, Map<ItemVariant, Long> produce, List<Step> steps,
                int crafts, int ticks) {
        Item current(int progress) {
            int elapsed = progress - 20;
            for (var step : steps) {
                elapsed -= step.ticks;
                if (elapsed < 0) return step.item;
            }
            return steps.getLast().item;
        }
    }

    private final CrafterCatalog index;
    private final QioStorage.View storage;
    private final Map<Item, Long> sample = new LinkedHashMap<>();
    private final Deque<Frame> path = new ArrayDeque<>();
    private Stock stock = new Stock();
    private int nodes;
    private State state = State.SEARCHING;
    private List<Shortage> missing = List.of();
    private Plan plan;

    CrafterPlanner(CrafterCatalog index, QioStorage.View storage, Item item, int amount) {
        this.index = index;
        this.storage = storage;
        if (amount < 1 || amount > MAX_AMOUNT || !index.ready() || index.recipes(item).isEmpty())
            state = State.INVALID;
        else path.push(new Frame(item, amount));
    }

    State state() { return state; }
    Plan plan() { return plan; }
    List<Shortage> missing() { return missing; }
    int nodes() { return nodes; }

    void advance(ServerLevel world, int allowance) {
        if (allowance <= 0 || state != State.SEARCHING) return;
        long until = System.nanoTime() + 600_000;
        do {
            if (++nodes > MAX_NODES) {
                state = State.LIMIT;
                break;
            }
            path.peek().step(world);
        } while (state == State.SEARCHING && --allowance > 0 && System.nanoTime() < until);
    }

    private long available(Item item) {
        long base = sample.computeIfAbsent(item, key -> storage.amount(index.variant(key)));
        return base - stock.withdrawn.getOrDefault(item, 0L) + stock.made.getOrDefault(item, 0L);
    }

    // A cutter may turn every finish of the same material into every other one.
    // A second trip through that same set cannot unlock a new material.
    private boolean repeatGroup(List<Item> group) {
        if (group.size() <= 1) return false;
        for (Frame f : path) {
            if (f.route != null && f.route.used() == 1 && f.slot < f.route.slots().size()
                    && f.route.slots().get(f.slot).equals(group)) return true;
        }
        return false;
    }

    private boolean cycle(Item item) {
        for (Frame frame : path) if (frame.item == item) return true;
        return false;
    }

    private Map<ItemVariant, Long> variants(Map<Item, Long> items) {
        Map<ItemVariant, Long> result = new LinkedHashMap<>();
        items.forEach((item, count) -> result.put(index.variant(item), count));
        return java.util.Collections.unmodifiableMap(result);
    }

    private static final class Stock {
        // A failed branch with the same available materials need not be expanded in every slot.
        final Map<Item, List<Shortage>> failed = new java.util.IdentityHashMap<>();
        final Map<Item, Long> withdrawn = new LinkedHashMap<>(), made = new LinkedHashMap<>();
        final List<Step> steps = new ArrayList<>();
        int crafts, ticks = 20;

        Stock copy() {
            var result = new Stock();
            result.withdrawn.putAll(withdrawn);
            result.made.putAll(made);
            result.steps.addAll(steps);
            result.crafts = crafts;
            result.ticks = ticks;
            return result;
        }

        void take(Item item, int count) {
            failed.clear();
            long onHand = made.getOrDefault(item, 0L);
            if (onHand > count) made.put(item, onHand - count);
            else {
                made.remove(item);
                if (count > onHand) withdrawn.merge(item, count - onHand, Long::sum);
            }
        }
    }

    // A tag can use different materials in different slots and across repetitions.
    // Validate a new grid only when a selected material changes.
    private record Run(Item item, int end) {}

    private final class Frame {
        final Item item;
        final int requested;
        final Stock before;
        final List<CrafterCatalog.Route> routes;
        final List<List<Run>> grid = new ArrayList<>();
        final Map<Item, Shortage> shortages = new LinkedHashMap<>();
        List<Shortage> best = List.of(), childMissing = List.of();
        List<Item> alternatives = List.of();
        int routeNumber, operations, slot, supplied, next, verified;
        CrafterCatalog.Route route;
        boolean limited;

        Frame(Item item, int requested) {
            this.item = item;
            this.requested = requested;
            before = stock;
            var choices = index.recipes(item);
            routes = choices.size() == 1 ? choices : choices.stream().limit(64)
                    .sorted(Comparator.comparingInt(this::score)).toList();
        }

        // Prefer recipes with stocked ingredients, then fewer operations per output.
        int score(CrafterCatalog.Route candidate) {
            int absent = 0;
            for (var group : candidate.slots()) {
                if (group.isEmpty()) continue;
                if (group.stream().allMatch(CrafterPlanner.this::cycle)) return Integer.MAX_VALUE;
                if (group.stream().noneMatch(i -> available(i) > 0)) absent++;
            }
            int repeats = 1 + (requested - 1) / candidate.yield();
            return absent * 1_000_000 + Math.min(999_999, candidate.ticks() * repeats);
        }

        void step(ServerLevel world) {
            if (route == null) {
                if (routeNumber == routes.size()) {
                    fail();
                    return;
                }
                var candidate = routes.get(routeNumber++);
                if (candidate.used() == 1 && candidate.slots().stream().anyMatch(CrafterPlanner.this::repeatGroup))
                    return;
                route = candidate;
                if (route.slots().stream().anyMatch(g -> !g.isEmpty() && g.stream().allMatch(CrafterPlanner.this::cycle))) {
                    route = null;
                    return;
                }
                operations = 1 + (requested - 1) / route.yield();
                if (operations > MAX_CRAFTS - before.crafts || before.steps.size() >= MAX_STEPS) {
                    limited = true;
                    route = null;
                    return;
                }
                stock = before.copy();
                slot = verified = 0;
                grid.clear();
                shortages.clear();
                resetSlot();
            } else if (slot < route.slots().size()) {
                source();
            } else if (!shortages.isEmpty()) {
                // Do not turn a missing ingot into an instruction to find an entire block,
                // or list nine nuggets for it when neither is stocked.
                boolean cosmetic = route.used() == 1 && route.slots().getFirst().contains(item);
                if ((!cosmetic || routes.size() == 1) && (path.size() == 1 || !conversion()))
                    best = better(best, List.copyOf(shortages.values()));
                discard();
            } else {
                validate(world);
            }
        }

        boolean conversion() {
            if (route.used() == 1) return true;
            var first = route.slots().getFirst();
            return route.slots().stream().allMatch(first::equals)
                    && first.stream().anyMatch(i -> index.recipes(i).stream().anyMatch(r ->
                    r.used() == 1 && r.slots().getFirst().contains(item)));
        }

        void discard() {
            stock = before;
            route = null;
        }

        void resetSlot() {
            supplied = next = 0;
            alternatives = List.of();
            childMissing = List.of();
            if (slot < route.slots().size()) grid.add(new ArrayList<>());
        }

        void fill(Item value, int n) {
            if (value != Items.AIR) stock.take(value, n);
            supplied += n;
            grid.get(slot).add(new Run(value, supplied));
            if (supplied == operations) {
                slot++;
                resetSlot();
            }
        }

        void source() {
            var group = route.slots().get(slot);
            if (group.isEmpty()) {
                fill(Items.AIR, operations);
                return;
            }
            Item found = null;
            long count = 0;
            for (Item option : group) {
                if (cycle(option)) continue;
                long have = available(option);
                if (have > count) {
                    found = option;
                    count = have;
                    if (have >= operations - supplied) break;
                }
            }
            if (found != null) {
                fill(found, (int)Math.min(operations - supplied, count));
                return;
            }
            if (next == 0) {
                alternatives = group.stream().filter(i -> !cycle(i) && !index.recipes(i).isEmpty())
                        .sorted(Comparator.comparingInt(i -> index.recipes(i).stream().limit(8)
                                .mapToInt(this::score).min().orElse(Integer.MAX_VALUE)))
                        .limit(12).toList();
            }
            if (next < alternatives.size() && path.size() < MAX_DEPTH) {
                Item target = alternatives.get(next++);
                List<Shortage> cached = stock.failed.get(target);
                if (cached != null && operations - supplied == 1) {
                    if (!cached.isEmpty()) childMissing = better(childMissing, cached);
                } else path.push(new Frame(target, operations - supplied));
                return;
            }
            if (next < alternatives.size()) limited = true;
            if (childMissing.isEmpty()) {
                Item part = group.stream().filter(i -> !cycle(i)).findFirst().orElseThrow();
                add(new Shortage(part, operations - supplied, item));
            } else childMissing.forEach(this::add);
            slot++;
            resetSlot();
        }

        void add(Shortage entry) {
            shortages.merge(entry.item, entry, (a, b) -> new Shortage(a.item,
                    (int)Math.min(Integer.MAX_VALUE, (long)a.count + b.count), a.forItem));
        }

        void fail() {
            discard();
            path.pop();
            if (path.isEmpty()) {
                missing = best;
                state = limited ? State.LIMIT : best.isEmpty() ? State.INVALID : State.MISSING;
            } else {
                var parent = path.peek();
                if (requested == 1 && !limited) stock.failed.put(item, best);
                parent.limited |= limited;
                if (!best.isEmpty()) parent.childMissing = better(parent.childMissing, best);
            }
        }

        void validate(ServerLevel world) {
            int end = operations;
            var sampleGrid = new ArrayList<Item>(grid.size());
            for (var runs : grid) {
                for (var run : runs) if (run.end > verified) {
                    end = Math.min(end, run.end);
                    sampleGrid.add(run.item);
                    break;
                }
            }
            var result = route.craft(world, sampleGrid);
            if (result == null) {
                discard();
                return;
            }
            int repeats = end - verified;
            result.returns().forEach((part, n) -> stock.made.merge(part, (long)n * repeats, Long::sum));
            verified = end;
            if (verified < operations) return;
            if (stock.crafts > MAX_CRAFTS - operations || stock.steps.size() >= MAX_STEPS
                    || stock.made.size() >= MAX_TYPES || stock.withdrawn.size() > MAX_TYPES) {
                limited = true;
                discard();
                return;
            }
            stock.made.merge(item, (long)operations * result.count(), Long::sum);
            stock.crafts += operations;
            int work = operations * route.ticks();
            stock.ticks += work;
            stock.steps.add(new Step(item, operations, work));
            path.pop();
            if (path.isEmpty()) {
                plan = new Plan(variants(stock.withdrawn), variants(stock.made), List.copyOf(stock.steps),
                        stock.crafts, stock.ticks);
                state = State.READY;
            }
        }
    }

    private static List<Shortage> better(List<Shortage> previous, List<Shortage> next) {
        if (previous.isEmpty() || next.stream().mapToLong(Shortage::count).sum()
                < previous.stream().mapToLong(Shortage::count).sum()) return next;
        return previous;
    }
}
