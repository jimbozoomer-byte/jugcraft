package io.github.jimbozoomer.jugcraft.space;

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

import static io.github.jimbozoomer.jugcraft.space.Convoy.*;
import static io.github.jimbozoomer.jugcraft.space.ConvoyPlan.*;

public final class ConvoyPlanGameTests {
    private static BlockState block(BlockPos p) { return at(p.getX(), p.getY(), p.getZ()); }
    private static BlockPos feet(int x, int z) { return new BlockPos(x, 1, z); }
    private static boolean solid(BlockPos p) {
        return block(p).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, p);
    }

    private static boolean clear(BlockPos p) {
        return solid(p.below()) && block(p).isAir() && block(p.above()).isAir() && block(p.above(2)).isAir();
    }

    @GameTest public void convoyHasLocalMaterialsAndOneConnectedHull(GameTestHelper h) {
        var remaining = new HashSet<BlockPos>();
        for (var p : BlockPos.betweenClosed(new BlockPos(-32,-6,-16), new BlockPos(32,14,37))) {
            var state = block(p);
            if (state.isAir()) continue;
            var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (!key.getNamespace().equals("jugcraft")) h.fail("Foreign block " + key + " at " + p);
            remaining.add(p.immutable());
        }
        var queue = new ArrayDeque<BlockPos>();
        h.assertTrue(remaining.remove(BlockPos.ZERO) && at(0,0,0).is(PORT), "A solid lift at the public landing");
        queue.add(BlockPos.ZERO);
        while (!queue.isEmpty()) {
            var p = queue.remove();
            for (var dir : Direction.values()) {
                var next = p.relative(dir);
                if (remaining.remove(next)) queue.add(next);
            }
        }
        if (!remaining.isEmpty()) h.fail("Detached fitting, fin or hull at " + remaining.iterator().next());
        for (int z = -3; z <= 2; z++) {
            boolean lit = z == -3 || z == -2 || z == 0 || z == 2;
            h.assertTrue(at(-23,-2,z).is(Relief.LAMP) == lit && at(23,-2,z).is(DISCHARGE) == lit,
                    "Matching registration lights beneath the two shuttles");
        }
        h.assertTrue(at(-32,0,1).isAir() && at(32,0,1).is(Relief.PEARL), "Only the wreck has lost its wingtip");
        h.assertTrue(at(9,13,0).is(LunarMaterials.FINIAL) && at(-9,10,0).is(LunarMaterials.FINIAL),
                "Two different silhouettes over the public galleries");
        h.succeed();
    }

    @GameTest public void levelRoutesPastCrewReachBothBreakfastTablesAndTheRelease(GameTestHelper h) {
        var crew = Set.of(feet(-9,0), feet(9,0), feet(-19,-2), feet(-19,2), feet(19,-2), feet(19,2), feet(21,0));
        for (var p : crew) h.assertTrue(clear(p), "Standing room for the crew at " + p);
        var queue = new ArrayDeque<BlockPos>();
        var walk = new HashSet<BlockPos>();
        h.assertTrue(clear(feet(0,0)), "The lift has a clear arrival");
        queue.add(feet(0,0));
        walk.add(feet(0,0));
        while (!queue.isEmpty()) {
            var p = queue.remove();
            for (var direction : Direction.Plane.HORIZONTAL) {
                var next = p.relative(direction);
                if (block(next.below()).isAir()) h.fail("Unguarded drop beside " + p);
                if (block(next.relative(direction).below()).isAir() && !(solid(next) && solid(next.above())))
                    h.fail("The exposed deck needs a two-block parapet at " + next);
                if (!crew.contains(next) && !walk.contains(next) && clear(next)) {
                    queue.add(next);
                    walk.add(next);
                }
            }
        }
        h.assertTrue(at(0,2,-4).is(INVOICE) && walk.contains(feet(0,-3)), "Read the invoice from its south side");
        for (int side : new int[]{-1, 1}) {
            h.assertTrue(at(9*side,0,0).is(side < 0 ? SURVIVOR : OBSERVER)
                    && walk.contains(feet(8*side,0)), "Meet the guide from the lift");
            h.assertTrue(at(19*side,1,0).is(side < 0 ? WRECK : RECORD) && at(19*side,2,0).isAir()
                    && walk.contains(feet(18*side,0)), "Reach the breakfast with its crew present");
            for (int x = 0; x < 19; x++)
                h.assertTrue(walk.contains(feet(x*side,-1)) && walk.contains(feet(x*side,1)), "Two clear passing lanes");
            var captive = feet(3*side,34);
            h.assertTrue(clear(captive) && !walk.contains(captive) && block(captive.north()).is(LunarMaterials.AMBER)
                    && block(captive.north().above()).is(LunarMaterials.AMBER), "A visible, enclosed captive cabin");
        }
        for (int z = 0; z <= 16; z++) for (int x = -2; x <= 2; x++)
            h.assertTrue(walk.contains(feet(x,z)), "Five-wide jetty");
        h.assertTrue(at(0,0,16).is(RAMP) && at(0,0,25).is(CELL), "Ramp and jailer markers");
        for (int x = -7; x <= 7; x++) for (int dz = -7; dz <= 7; dz++)
            if (x*x + dz*dz <= 49 && !walk.contains(feet(x,25+dz))) h.fail("Obstructed arena at " + feet(x,25+dz));
        h.assertTrue(at(0,1,33).is(HOLD) && walk.contains(feet(0,32)), "Reach the release from the north");
        for (int y = 1; y <= 14; y++) h.assertTrue(at(0,y,0).isAir() && at(0,y,25).isAir(), "Open sky over lift and arena");
        h.succeed();
    }

    @GameTest public void lunarConvoySpansChunksOnlyOverBellmarket(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        var districts = LunarDistricts.of(w);
        var bell = districts.site(w.getSeed(), -10, 3);
        var c = center(bell);
        h.assertTrue(c.equals(ReliefPlan.center(bell).south(48)), "The convoy is south of the Seven Sisters");
        if (districts.enabled() && districts.relief()) {
            for (var p : new BlockPos[]{BlockPos.ZERO, new BlockPos(-19,1,0), new BlockPos(19,1,0),
                    new BlockPos(0,0,16), new BlockPos(0,0,25), new BlockPos(0,1,33),
                    new BlockPos(32,0,1), new BlockPos(-19,0,-16), new BlockPos(-24,1,37)}) {
                w.getChunkAt(c.offset(p));
                h.assertTrue(!block(p).isAir() && w.getBlockState(c.offset(p)).is(block(p).getBlock()),
                        "Generated berth across sector edges at " + p);
            }
        } else h.assertTrue(w.isEmptyBlock(c), "Opting out leaves the sky empty");
        for (int i : new int[]{-9, -7}) {
            var other = center(districts.site(w.getSeed(), i, 3));
            h.assertTrue(w.isEmptyBlock(other) && w.isEmptyBlock(other.south(25)), "No public berth over another district");
        }
        h.succeed();
    }

    @GameTest public void occupiedCabinAirCancelsOnlyTheDecoratingSlice(GameTestHelper h) {
        var w = h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if (w == null) { h.succeed(); return; }
        // An alternate spacing puts the synthetic site away from the world's real ferry.
        var on = new LunarDistricts(1,true,LunarDistricts.of(w).spacing() == 2 ? 3 : 2);
        var off = new LunarDistricts(1,true,on.spacing(),true,false);
        var c = center(on.site(w.getSeed(), 2, -1));
        var chunk = ChunkPos.containing(c);
        var origin = chunk.getWorldPosition();
        var obstruction = c.offset(6,2,0);
        var neighbor = c.east(9);
        h.assertTrue(w.isEmptyBlock(c) && w.isEmptyBlock(obstruction) && w.isEmptyBlock(neighbor),
                "Empty sky at fixture");
        h.assertTrue(!place(off,w,chunk,origin) && w.isEmptyBlock(c), "Respect relief opt-out");
        w.setBlockAndUpdate(obstruction, Blocks.GLASS.defaultBlockState());
        try {
            h.assertTrue(!place(on,w,chunk,origin) && w.getBlockState(obstruction).is(Blocks.GLASS) && w.isEmptyBlock(c),
                    "An obstruction in cabin air prevents partial writes");
        } finally {
            w.removeBlock(obstruction,false);
        }
        h.assertTrue(place(on,w,chunk,origin) && w.getBlockState(c).is(PORT) && w.isEmptyBlock(neighbor),
                "Only the clear local slice is decorated");
        h.assertTrue(!place(on,w,chunk,origin), "A written berth cannot be repaired or overwritten");
        h.succeed();
    }
}
