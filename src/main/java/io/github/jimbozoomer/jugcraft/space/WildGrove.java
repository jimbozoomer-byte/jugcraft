package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Small islands of life in otherwise bare regolith. Each tree and its
 * understory belong to one chunk, even along an older exploration boundary. */
public final class WildGrove implements Feature {
    static final MapCodec<WildGrove> CODEC = MapCodec.unit(new WildGrove());
    @Override public MapCodec<WildGrove> codec() { return CODEC; }

    private static final LunarTimber[] SPECIES = {LunarTimber.WILLOW, LunarTimber.PEAR, LunarTimber.SPIRE};

    record Stand(BlockPos root, LunarTimber tree, int seed) {}

    static Stand candidate(long seed, int cx, int cz, LunarDistricts districts) {
        // Choose one species and the long axis of a pocket for this whole 128 m cell.
        var cell = RandomSource.create(seed ^ 0x38A91BB420L ^ (cx >> 3) * 341873128712L ^ (cz >> 3) * 132897987541L);
        if (cell.nextInt(3) == 0) return null;
        int u = (cx & 7) - 2 - cell.nextInt(4), v = (cz & 7) - 2 - cell.nextInt(4);
        if (cell.nextBoolean()) { int swap = u; u = v; v = swap; }
        if (cell.nextBoolean()) v = -v;
        if (Math.abs(u) > 2 || Math.abs(v) > 1) return null;
        LunarTimber tree = SPECIES[cell.nextInt(SPECIES.length)];
        var rng = RandomSource.create(seed ^ cx * 73428767L ^ cz * 912931L ^ 0xD1B942A71L);
        // A crescent of willows, a meadow of pears or a diagonal fault of spires.
        boolean edge = switch (tree) {
            case WILLOW -> v != Math.abs(u) - 1;
            case PEAR -> u*u + v*v > 1;
            case SPIRE -> Math.abs(2*v - u) > 1;
        };
        if (edge && rng.nextInt(9) != 0) return null;
        var at = new BlockPos(16*cx + 5 + rng.nextInt(6), 0, 16*cz + 5 + rng.nextInt(6));
        if (near(at, BlockPos.ZERO, 32) || near(at, ChoirField.local(seed, at), 22)) return null;
        if (districts.enabled() && near(at, districts.nearby(seed, at).center(), LunarDistricts.RADIUS + 8)) return null;
        return new Stand(at, tree, rng.nextInt());
    }

    private static boolean near(BlockPos a, BlockPos b, int span) {
        return Math.abs(a.getX()-b.getX()) <= span && Math.abs(a.getZ()-b.getZ()) <= span;
    }

    @Override public boolean place(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!world.getLevel().dimension().equals(MOON)) return false;
        Stand stand = candidate(world.getSeed(), origin.getX() >> 4, origin.getZ() >> 4, LunarDistricts.of(world.getLevel()));
        return stand != null && plant(world, stand, Heightmap.Types.WORLD_SURFACE_WG);
    }

    private static boolean soil(BlockState s) { return s.is(DUST) || s.is(ROCK); }

    static boolean plant(LevelAccessor w, Stand stand, Heightmap.Types surface) {
        var base = stand.root();
        int y = w.getHeight(surface, base.getX(), base.getZ());
        if (y < w.getMinY()+12 || y > w.getMaxY()-14) return false;
        var root = base.atY(y);
        if (!soil(w.getBlockState(root.below()))) return false;
        var tree = stand.tree();
        var plan = new LinkedHashMap<BlockPos, BlockState>();
        var rng = RandomSource.create(stand.seed());
        boolean turn = rng.nextBoolean();
        int bend = rng.nextBoolean() ? 1 : -1;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            int u = turn ? z : x, v = (turn ? x : z) * bend;
            int radius = u*u + v*v;
            if (radius > 23 + rng.nextInt(6)) continue;
            var p = root.offset(x, 0, z);
            int top = w.getHeight(surface, p.getX(), p.getZ());
            if (Math.abs(top-y) > 4) return false;
            var floor = p.atY(top-1);
            var ground = w.getBlockState(floor);
            if (ground.is(SELENITE)) continue;
            if (!soil(ground)) return false;
            Block bed = switch (tree) {
                case WILLOW -> u*u + (v-2)*(v-2) < 10 + rng.nextInt(5) ? DUST : LunarGrove.MOSS;
                case PEAR -> radius < 13 + rng.nextInt(11) ? LunarGrove.TURF : LunarGrove.MOSS;
                case SPIRE -> Math.abs(2*v-u) <= rng.nextInt(4)+1 ? ROCK : DUST;
            };
            if (radius > 14 && rng.nextBoolean()) continue;
            if (bed != DUST) plan.put(floor, bed.defaultBlockState());
            if (radius == 0 || bed == DUST) continue;
            if (tree == LunarTimber.SPIRE && radius >= 5 && rng.nextInt(4) == 0) {
                int height = 1 + rng.nextInt(3);
                for (int i = 1; i <= height; i++) {
                    var stone = i == 1 || rng.nextInt(3) == 0 ? GroveTrim.AMBER : ROCK;
                    plan.put(floor.above(i), stone.defaultBlockState());
                }
            } else if (rng.nextInt(6) == 0) {
                plan.put(floor.above(), tree.flower.defaultBlockState());
            } else if (tree == LunarTimber.PEAR && rng.nextInt(4) == 0) {
                plan.put(floor.above(), GroveTrim.PETALS.defaultBlockState());
            }
        }
        // Check the entire crown against the actual hillside before touching soil.
        // Omit optional outcrops that would meet a branch or a hanging cluster.
        var crown = LunarGrove.wild(tree, stand.seed());
        for (var offset : crown.keySet()) {
            var p = root.offset(offset);
            if (!near(p, root, 5) || !w.isEmptyBlock(p)) return false;
            for (var q = p; plan.containsKey(q) && w.isEmptyBlock(q); q = q.above()) plan.remove(q);
        }
        crown.forEach((offset, state) -> plan.put(root.offset(offset), state));
        if (tree == LunarTimber.WILLOW) crown.forEach((offset,state) -> {
            var tip = root.offset(offset).below();
            if (state.is(tree.leaves) && !plan.containsKey(tip) && w.isEmptyBlock(tip)
                    && (offset.getY() < 5 || rng.nextBoolean()))
                plan.put(tip, GroveTrim.FRINGE.defaultBlockState());
        });
        plan.forEach((at, state) -> w.setBlock(at, state, Block.UPDATE_CLIENTS));
        return true;
    }
}
