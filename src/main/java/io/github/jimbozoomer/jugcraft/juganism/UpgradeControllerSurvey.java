package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerModule.ALL;

/** A loaded-only, short-lived survey. Never retain a chunk, a player or a replaced machine. */
final class UpgradeControllerSurvey {
    static final int RADIUS = 8;
    private static final Map<BlockEntity, WeakReference<UpgradeControllerEntity>> CLAIMS = new WeakHashMap<>();

    static final class Group {
        final Block block;
        final String name;
        final int[] installed = new int[ALL.length], excess = new int[ALL.length], wanted;
        final List<Target> machines = new ArrayList<>();
        boolean managed;

        Group(Block block, UpgradeControllerEntity controller) {
            this.block = block;
            name = BuiltInRegistries.BLOCK.getKey(block).toString();
            wanted = controller.preferences.computeIfAbsent(name, k -> new int[ALL.length + 1]);
            managed = wanted[ALL.length] == 1;
        }
        void enable(boolean on) {
            managed = on;
            wanted[ALL.length] = on ? 1 : 0;
        }
        void goal(int type, int count) {
            wanted[type] = Math.clamp(count, 0, ALL[type].limit);
            excess[type] = 0;
            for (var t : machines) excess[type] += Math.max(0, t.seen[type] - wanted[type]);
        }
        boolean accepts(int type) { return !machines.isEmpty() && machines.getFirst().seen[type] >= 0; }
        int need(int type) { return machines.size() * wanted[type] - installed[type]; }
    }

    private static final class Target {
        final WeakReference<BlockEntity> machine;
        final Group group;
        final int[] seen = new int[ALL.length];
        final int distance;

        Target(BlockEntity unit, BlockPos center, Group group) {
            this.group = group;
            machine = new WeakReference<>(unit);
            distance = (int)unit.getBlockPos().distSqr(center);
            for (var module : ALL) {
                int slot = module.slot(unit);
                int i = module.ordinal();
                if (slot < 0) seen[i] = -1;
                else update(i, UpgradeControllerModule.inventory(unit).getItem(slot).getCount());
            }
        }
        void update(int i, int count) {
            group.installed[i] += count - seen[i];
            group.excess[i] += Math.max(0, count - group.wanted[i]) - Math.max(0, seen[i] - group.wanted[i]);
            seen[i] = count;
        }
    }

    private final BlockPos center;
    private final Map<String, Group> groups = new TreeMap<>();
    private final ArrayList<Target> ordered = new ArrayList<>();
    private final ArrayDeque<Target> returns = new ArrayDeque<>(), installs = new ArrayDeque<>();
    private final List<WeakReference<BlockEntity>> claimed = new ArrayList<>();
    private int chunks, type;
    int total, moved, missing, held, skipped;
    boolean complete, partial;

    UpgradeControllerSurvey(BlockPos center) { this.center = center; }

    List<Group> rows(int type) {
        if (!complete) return List.of();
        return groups.values().stream().filter(g -> g.accepts(type)).toList();
    }

    private boolean accessible(ServerLevel world, ServerPlayer actor, BlockEntity unit) {
        if (unit == null || unit.isRemoved() || unit.getLevel() != world) return false;
        var p = unit.getBlockPos();
        var chunk = world.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(p) != unit
                || !ClaimTransfers.allowed(world, center, p)
                || !Juganism.canModify(actor, world, p, Direction.UP, ItemStack.EMPTY)) return false;
        var id = actor.getUUID();
        if (unit instanceof ConstructorEntity builder && !builder.permits(actor)) return false;
        if (unit instanceof DigitalMinerEntity m && !m.remote(actor)) return false;
        if (unit instanceof IndustrialPumpEntity pump && !id.equals(pump.owner)) return false;
        if (unit instanceof PetrogenicEntity plant && plant.owner != null && !id.equals(plant.owner)) return false;
        if (unit instanceof PumpEntity pump && !pump.ownedBy(id)) return false;
        if (unit instanceof PlenisherEntity pump && !pump.ownedBy(id)) return false;
        return !(unit instanceof BaseContainerBlockEntity container) || container.canOpen(actor);
    }

    // An inclusive 17 by 17 footprint intersects exactly four chunks, even at negative coordinates.
    void scan(ServerLevel world, ServerPlayer actor, UpgradeControllerEntity controller, int budget) {
        int minX = center.getX() - RADIUS, minZ = center.getZ() - RADIUS;
        int minY = center.getY() - RADIUS;
        var cursor = new BlockPos.MutableBlockPos();
        while (budget-- > 0 && chunks < 4) {
            int cx = (minX >> 4) + (chunks & 1), cz = (minZ >> 4) + (chunks >> 1);
            chunks++;
            var chunk = world.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) { partial = true; continue; }
            var map = chunk.getBlockEntities();
            if (map.isEmpty()) continue;
            // Walk at most 4913 positions in total, regardless of factory density above or below the cube.
            int endX = Math.min(minX + 16, cx * 16 + 15), endZ = Math.min(minZ + 16, cz * 16 + 15);
            for (int x = Math.max(minX, cx * 16); x <= endX; x++)
                for (int z = Math.max(minZ, cz * 16); z <= endZ; z++)
                    for (int y = minY; y <= minY + 16; y++) {
                        var unit = map.get(cursor.set(x, y, z));
                        if (unit == null || (UpgradeControllerModule.SPEED.slot(unit) < 0
                                && UpgradeControllerModule.STONE.slot(unit) < 0) || !accessible(world, actor, unit)) continue;
                        var block = unit.getBlockState().getBlock();
                        var group = groups.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(block).toString(),
                                k -> new Group(block, controller));
                        var target = new Target(unit, center, group);
                        group.machines.add(target);
                        ordered.add(target);
                    }
        }
        moved = chunks;
        total = 4;
        if (chunks == 4) {
            ordered.sort(Comparator.comparingInt(t -> t.distance));
            complete = true;
        }
    }

    void plan(int kind) {
        type = kind;
        moved = missing = held = skipped = 0;
        for (var t : ordered) {
            if (!t.group.managed || t.seen[type] < 0) continue;
            int delta = t.group.wanted[type] - t.seen[type];
            if (delta > 0) { installs.add(t); missing += delta; }
            if (delta < 0) { returns.add(t); held -= delta; }
        }
        total = missing + held;
    }

    private boolean acquire(BlockEntity machine, UpgradeControllerEntity controller) {
        var ref = CLAIMS.get(machine);
        var previous = ref == null ? null : ref.get();
        if (previous == controller) return true;
        if (previous != null && !previous.isRemoved() && previous.applying()) return false;
        CLAIMS.put(machine, new WeakReference<>(controller));
        claimed.add(new WeakReference<>(machine));
        return true;
    }

    // Recheck identity, permissions and the original stack on every turn. No transaction spans ticks.
    int move(ServerLevel world, ServerPlayer actor, UpgradeControllerEntity controller, int limit) {
        int before = moved;
        var mod = ALL[type];
        for (int checks = 0; checks < 64 && moved - before < limit; checks++) {
            boolean take = !returns.isEmpty() && controller.stock[type] < UpgradeControllerEntity.CAPACITY;
            if (!take && (installs.isEmpty() || controller.stock[type] == 0)) break;
            var queue = take ? returns : installs;
            var target = queue.removeFirst();
            var unit = target.machine.get();
            int prev = target.seen[type], desired = target.group.wanted[type];
            int slot = unit == null ? -1 : mod.slot(unit);
            boolean valid = slot >= 0 && accessible(world, actor, unit);
            var stack = valid ? UpgradeControllerModule.inventory(unit).getItem(slot) : ItemStack.EMPTY;
            if (!valid || stack.getCount() != prev || prev > mod.limit || (!stack.isEmpty() && !mod.plain(stack))
                    || !acquire(unit, controller)) {
                skipped++;
                if (take) held -= prev - desired;
                else missing -= desired - prev;
                continue;
            }
            int next = prev + (take ? -1 : 1);
            UpgradeControllerModule.inventory(unit).setItem(slot, next == 0 ? ItemStack.EMPTY : new ItemStack(mod.item(), next));
            controller.stock[type] += take ? 1 : -1;
            target.update(type, next);
            if (take) held--; else missing--;
            moved++;
            if (next != desired) queue.addLast(target);
        }
        return moved - before;
    }

    boolean finished(int stock) {
        return (returns.isEmpty() || stock >= UpgradeControllerEntity.CAPACITY) && (installs.isEmpty() || stock == 0);
    }

    void yieldTargets(UpgradeControllerEntity controller) {
        for (var ref : claimed) {
            var unit = ref.get();
            if (unit != null && CLAIMS.get(unit) != null && CLAIMS.get(unit).get() == controller) CLAIMS.remove(unit);
        }
        claimed.clear();
    }

    void release(UpgradeControllerEntity controller) {
        yieldTargets(controller);
        installs.clear();
        returns.clear();
    }
}
