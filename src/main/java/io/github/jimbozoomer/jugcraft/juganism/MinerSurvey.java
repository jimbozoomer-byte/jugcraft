package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.machine.OreDrilling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A bounded top-down pass through loaded columns. No tickets, result lists or off-thread world reads. */
final class MinerSurvey {
    static final int MAX_RADIUS = 32, BUDGET = 96;
    static final int QUANTUM_BUDGET = 512;
    MinerPlan plan;
    // A large zone repeats a few states millions of times. Cache only the immutable
    // selector decision, never coordinates, claim checks, loot or block hardness.
    private final java.util.IdentityHashMap<BlockState, Boolean> matches = new java.util.IdentityHashMap<>();
    private int generation;
    boolean waiting, byChunk;
    int radius = 10;

    void configure(MinerPlan settings) {
        reset();
        matches.clear();
        plan = settings;
        radius = settings.radius();
        low = settings.low();
        high = settings.high();
        sample = settings.rules().isEmpty() ? Items.AIR : settings.rules().getFirst().item();
    }

    int low, high;
    private int cursor;
    private int skipped;
    Item sample = Items.AIR;

    void defaults(ServerLevel level, BlockPos base) {
        low = level.getMinY();
        high = Math.max(low, base.getY() - 1);
    }

    int progress() { return (int)(1000L * cursor / total()); }
    int missed() { return skipped; }
    int cursor() { return cursor; }
    int total() {
        int side = radius * 2 + 1;
        return side * side * (high - low + 1);
    }
    boolean done() { return cursor >= total(); }
    void reset() { byChunk = waiting = false; cursor = skipped = 0; }
    void advance() { if (!done()) cursor++; }

    void clamp(ServerLevel world) {
        radius = Math.clamp(radius, plan == null ? 1 : 0, plan == null ? MAX_RADIUS : MinerPlan.RADIUS);
        low = Math.clamp(low, world.getMinY(), world.getMaxY());
        high = Math.clamp(high, low, world.getMaxY());
        cursor = Math.clamp(cursor, 0, total());
        skipped = Math.clamp(skipped, 0, (radius * 2 + 1) * (radius * 2 + 1));
    }

    BlockPos target(BlockPos base) {
        int side = radius * 2 + 1, height = high - low + 1;
        int column = cursor / height;
        int x = base.getX() - radius, z = base.getZ() - radius;
        int y = high - cursor % height;
        if (!byChunk) return new BlockPos(x + column % side, y, z + column / side);
        // Scan clipped 16x16 tiles, avoiding up to 16 visits to the same distant chunk.
        // Address the next block in constant space, including partial and negative chunks.
        int z0 = Math.max(z, (z + column / side) & ~15);
        int rows = Math.min(z + side, (z0 | 15) + 1) - z0;
        int strip = column - (z0 - z) * side;
        int x0 = Math.max(x, (x + strip / rows) & ~15);
        int width = Math.min(x + side, (x0 | 15) + 1) - x0;
        int index = strip - (x0 - x) * rows;
        return new BlockPos(x0 + index % width, y, z0 + index / width);
    }

    boolean accepts(BlockState state) {
        if (plan != null) {
            if (generation != Juganism.recipeGeneration) {
                generation = Juganism.recipeGeneration;
                matches.clear();
            }
            var hit = matches.get(state);
            if (hit != null) return hit;
            boolean result = plan.accepts(state);
            if (matches.size() < 512) matches.put(state, result);
            return result;
        }
        return !state.hasBlockEntity() && OreDrilling.isOre(state)
                && (sample == Items.AIR || state.getBlock().asItem() == sample);
    }

    /** Leave the cursor on an ore until that specific block is paid for and removed. */
    boolean seek(ServerLevel level, BlockPos base) {
        return seek(level, base, plan == null ? BUDGET : QUANTUM_BUDGET);
    }

    boolean seek(ServerLevel level, BlockPos base, int limit) {
        waiting = false;
        int height = high - low + 1;
        var pos = new BlockPos.MutableBlockPos();
        for (int budget = limit; budget > 0 && !done();) {
            var first = target(base);
            int n = Math.min(budget, first.getY() - low + 1);
            boolean inside = level.getWorldBorder().isWithinBounds(first);
            // A FULL ticket can exist before its terrain is ready. Never join that future on the server thread.
            var chunk = inside ? level.getChunkSource().getChunkNow(first.getX() >> 4, first.getZ() >> 4) : null;
            if (inside && plan != null && chunk == null) {
                waiting = true;
                return false;
            }
            if (chunk == null) {
                cursor += height - cursor % height;
                skipped++;
                budget--;
                continue;
            }
            pos.set(first);
            for (int i = 0; i < n; i++) {
                var state = chunk.getBlockState(pos);
                if (!state.isAir() && accepts(state) && (plan == null ||
                        state.getDestroySpeed(level, pos) >= 0 && state.isCollisionShapeFullBlock(level, pos))) return true;
                cursor++;
                pos.setY(pos.getY() - 1);
            }
            budget -= n;
        }
        return false;
    }

    void write(ValueOutput out) {
        if (plan != null) out.store("program", MinerPlan.CODEC, plan);
        out.putInt("radius", radius);
        out.putInt("lowY", low);
        out.putInt("highY", high);
        out.putInt("cursor", cursor);
        if (byChunk) out.putBoolean("byChunk", true);
        out.putInt("unloaded", skipped);
        if (sample != Items.AIR) out.store("sample", BuiltInRegistries.ITEM.byNameCodec(), sample);
    }

    void read(ValueInput in) {
        if (plan != null) configure(in.read("program", MinerPlan.CODEC).orElse(MinerPlan.DEFAULT));
        else radius = in.getIntOr("radius", 10);
        if (plan == null) {
            low = in.getIntOr("lowY", 0);
            high = in.getIntOr("highY", 0);
        }
        cursor = in.getIntOr("cursor", 0);
        byChunk = plan != null && in.getBooleanOr("byChunk", false);
        skipped = in.getIntOr("unloaded", 0);
        sample = in.read("sample", BuiltInRegistries.ITEM.byNameCodec()).orElse(Items.AIR);
    }
}
