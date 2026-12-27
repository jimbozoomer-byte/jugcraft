package io.github.jimbozoomer.jugcraft.space;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static io.github.jimbozoomer.jugcraft.space.Relief.*;
import static io.github.jimbozoomer.jugcraft.space.ReliefPlan.*;

public final class ReliefPlanGameTests {
    private static final BlockPos[] TIPS = {
        new BlockPos(-26,14,1), new BlockPos(-24,18,-15), new BlockPos(-12,22,-24),
        new BlockPos(0,25,-26), new BlockPos(12,22,-24), new BlockPos(24,18,-15), new BlockPos(26,14,1)
    };

    private static BlockState block(BlockPos p) { return at(p.getX(), p.getY(), p.getZ()); }

    private static int connected(Set<BlockPos> left, BlockPos start) {
        int before = left.size();
        var queue = new ArrayDeque<BlockPos>();
        if (left.remove(start)) queue.add(start);
        while (!queue.isEmpty()) {
            var p = queue.remove();
            for (var dir : Direction.values()) {
                var next = p.relative(dir);
                if (left.remove(next)) queue.add(next);
            }
        }
        return before - left.size();
    }

    @GameTest public void sevenDistinctSailsAndNoFloatingParts(GameTestHelper h) {
        var whole = new HashSet<BlockPos>();
        var high = new HashSet<BlockPos>();
        for (var pos : BlockPos.betweenClosed(new BlockPos(-26,-6,-26), new BlockPos(26,26,26))) {
            var state = block(pos);
            if (state.isAir()) continue;
            var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (!key.getNamespace().equals("jugcraft")) h.fail("Imported " + key + " at " + pos);
            var p = pos.immutable();
            whole.add(p);
            if (p.getY() >= 11) high.add(p);
        }
        connected(whole, BlockPos.ZERO);
        if (!whole.isEmpty()) h.fail("Detached furnishing or sail at " + whole.iterator().next());
        for (var tip : TIPS) {
            h.assertTrue(block(tip).is(LAMP), "Missing tip light at " + tip);
            h.assertTrue(connected(high, tip) >= 40, "Missing, fused or clipped sail at " + tip);
        }
        h.assertTrue(high.isEmpty(), "Only the seven connected sail crests above the hull");
        h.succeed();
    }

    private static boolean clear(BlockPos p) {
        return block(p.below()).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, p.below())
                && block(p).isAir() && block(p.above()).isAir() && block(p.above(2)).isAir();
    }

    /** Trace both ends of the loop independently, closing off the other
     * crossing. Only count level three-high routes, with no stepping up. */
    private static Set<BlockPos> walk(GameTestHelper h, boolean forward) {
        var seen = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        var start = new BlockPos(0,1,16);
        h.assertTrue(clear(start) && block(start.below()).is(DOCK), "Clear arrival");
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            var p = queue.remove();
            for (var dir : Direction.Plane.HORIZONTAL) {
                var next = p.relative(dir);
                if (block(next.below()).isAir()) h.fail("Unguarded edge at " + p);
                if (Math.abs(next.getX()) == 6 && (next.getZ() < 0) != forward) continue;
                if (!seen.contains(next) && clear(next)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    @GameTest public void publicLoopServesAllThreeCabins(GameTestHelper h) {
        BlockPos c = BlockPos.ZERO;
        var front = walk(h, true);
        var back = walk(h, false);
        h.assertTrue(block(worker(c, 0).below()).is(HELM), "Pilot marker");
        h.assertTrue(block(patch(c)).is(PATCH) && front.contains(patch(c).below().south()), "Reach the damaged hatch");
        h.assertTrue(clear(calf(c)) && block(calf(c).below()).is(LunarMaterials.HONEY), "A dry berth for the calf");
        for (int i = 0; i < 3; i++) {
            var p = worker(c, i);
            h.assertTrue(front.contains(p) && back.contains(p), "Both approaches reach crew " + i);
            var tree = orchard(c, i);
            var state = block(tree);
            h.assertTrue(state.is(ORCHARD) && state.getValue(BlockStateProperties.AGE_3) == 3
                    && block(tree.below()).is(PEARL) && block(tree.above()).isAir(), "Ripe espalier " + i);
            for (var side : Direction.Plane.HORIZONTAL)
                h.assertTrue(front.contains(tree.relative(side)), "Stand beside orchard " + i);
        }
        for (int y = 1; y <= 26; y++)
            h.assertTrue(at(0,y,0).isAir() && at(0,y,16).isAir(), "Open sky over landing and eye");
        h.succeed();
    }

    @GameTest public void generatedFerryOnlyAboveBellmarket(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        var districts = LunarDistricts.of(w);
        var c = center(districts.site(w.getSeed(), -6, 1));
        w.getChunkAt(c);
        if (districts.enabled() && districts.relief()) {
            h.assertTrue(w.getBlockState(c).is(LAMP) && w.getBlockState(c.south(16)).is(DOCK)
                    && w.getBlockState(worker(c,0).below()).is(HELM) && w.getBlockState(patch(c)).is(PATCH),
                    "One real arrival, cockpit and open service bay");
            for (var tip : TIPS)
                h.assertTrue(w.getBlockState(c.offset(tip)).is(LAMP), "Ship extends across chunks to " + tip);
            for (int i = 0; i < 3; i++) {
                var p = orchard(c, i);
                h.assertTrue(w.getBlockState(p).is(ORCHARD) && w.getBlockState(p).canSurvive(w,p),
                        "Nursery rooted in the generated world");
            }
        } else h.assertTrue(w.isEmptyBlock(c), "No ferry when districts or relief are disabled");
        for (int i : new int[]{-5,-3}) {
            var other = center(districts.site(w.getSeed(), i, 1));
            h.assertTrue(w.isEmptyBlock(other) && w.isEmptyBlock(other.south(16)), "No berth over a different district");
        }
        h.succeed();
    }

    @GameTest public void occupiedCabinAirProtectsWholeDecoratingChunk(GameTestHelper h) {
        var codec = LunarDistricts.CODEC.codec();
        var old = codec.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"schema\":1,\"enabled\":true,\"spacing\":3}")).getOrThrow();
        var off = new LunarDistricts(1,true,3,true,false);
        h.assertTrue(old.relief() && codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE,off)
                .getOrThrow()).getOrThrow().equals(off), "Old maps inherit relief, new opt-out persists");
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        // Use a second spacing so this test's exact site was never built on load.
        var on = LunarDistricts.of(w).spacing() == 2 ? old : new LunarDistricts(1,true,2);
        var site = on.site(w.getSeed(), -2, 1);
        var c = center(site);
        var chunk = ChunkPos.containing(c);
        var origin = chunk.getWorldPosition();
        var mark = c.offset(5,2,4);
        var next = c.west(9);
        h.assertTrue(w.isEmptyBlock(c) && w.isEmptyBlock(mark) && w.isEmptyBlock(next)
                && block(mark.subtract(c)).isAir(), "Pristine air inside the future cabin");
        var disabled = new LunarDistricts(1,true,on.spacing(),true,false);
        h.assertTrue(!place(disabled,w,chunk,origin) && w.isEmptyBlock(c), "Disabled feature leaves the sky empty");
        w.setBlockAndUpdate(mark, Blocks.GLASS.defaultBlockState());
        h.assertTrue(!place(on,w,chunk,origin) && w.getBlockState(mark).is(Blocks.GLASS) && w.isEmptyBlock(c),
                "A late obstruction protects even the first columns");
        w.removeBlock(mark,false);
        h.assertTrue(place(on,w,chunk,origin) && w.getBlockState(c).is(LAMP) && w.isEmptyBlock(next),
                "Clear chunk builds independently of its neighbour");
        h.assertTrue(!place(on,w,chunk,origin), "Do not rebuild a written hull");
        h.succeed();
    }
}
