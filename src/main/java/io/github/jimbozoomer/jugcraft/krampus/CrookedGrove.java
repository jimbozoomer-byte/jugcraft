package io.github.jimbozoomer.jugcraft.krampus;

import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Leaning evergreens, hooked candy and little pools of lantern light. Generation only. */
record CrookedGrove() implements Feature {
    static final MapCodec<CrookedGrove> CODEC = MapCodec.unit(CrookedGrove::new);
    @Override public MapCodec<CrookedGrove> codec() { return CODEC; }

    static boolean ground(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(BlockTags.DIRT) || state.is(Blocks.SNOW_BLOCK)
            || state.is(Blocks.STONE);
    }

    @Override public boolean place(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos start) {
        if (LostCarols.clearing(world.getSeed(),start)) return false;
        if (!ground(world.getBlockState(start.below()))) return false;
        // A structure reference can cover a whole hillside. Reserve the actual masonry and
        // entrance apron instead. The shape check below also keeps branches out of walls.
        boolean nearHall=!world.getChunk(start).getAllReferences().isEmpty();
        if (nearHall) for (int dx=-2;dx<=2;dx++) for (int dz=-2;dz<=2;dz++) {
            var floor=world.getBlockState(start.offset(dx,-1,dz));
            if (!floor.isAir() && !ground(floor) && !floor.is(Blocks.SNOW)) return false;
        }
        Map<BlockPos,BlockState> shape = new LinkedHashMap<>();
        Direction bend = Direction.from2DDataValue(random.nextInt(4));
        if (!nearHall && random.nextInt(18)==0 && PatrolCamp.place(world,start,bend,random)) return true;
        int kind = random.nextInt(12);
        if (kind < 2) {
            int h = 4 + random.nextInt(4);
            for (int i=0; i<h; i++) shape.put(start.above(i), stripe(i));
            for (int i=1; i<=3; i++) shape.put(start.above(h).relative(bend,i), stripe(h+i));
            shape.put(start.above(h), stripe(h));
            shape.put(start.above(h-1).relative(bend,3), stripe(h+4));
            shape.put(start.above(h-2).relative(bend,3), Blocks.LANTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING,true));
        } else if (kind == 2) {
            shape.put(start, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            shape.put(start.above(), Krampus.block("gilt_bellstone").defaultBlockState());
            shape.put(start.above(2), Blocks.SOUL_LANTERN.defaultBlockState());
        } else {
            int h = 8 + random.nextInt(8);
            boolean dressed = random.nextInt(4)==0;
            var needles = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
            for (int i=0; i<h; i++) {
                int curl = Math.max(0,i-h+4);
                BlockPos spine = start.above(i).relative(bend,curl);
                if (i >= 3) {
                    int radius = i==h-1 ? 0 : 1+(h-i)/6+(i%3==0?1:0);
                    for (int dx=-radius; dx<=radius; dx++) for (int dz=-radius; dz<=radius; dz++) {
                        int distance = Math.abs(dx)+Math.abs(dz);
                        if (distance>radius+1 || distance>radius && random.nextBoolean()) continue;
                        BlockPos tip = spine.offset(dx,0,dz);
                        shape.putIfAbsent(tip,needles);
                        if (dressed && distance>=radius && i%3==0 && random.nextInt(7)==0)
                            shape.putIfAbsent(tip.below(),(random.nextBoolean() ? Krampus.block("ember_glass")
                                : Krampus.block("wine_ribbon")).defaultBlockState());
                    }
                }
                if (i<h-1) shape.put(spine,Blocks.SPRUCE_LOG.defaultBlockState());
                if (curl>0) shape.put(spine.relative(bend.getOpposite()),Blocks.SPRUCE_LOG.defaultBlockState());
                if (dressed && i==h-1) shape.put(spine.above(),Krampus.block("ember_glass").defaultBlockState());
            }
        }
        // Do not carve into a hall, a second tree or a neighbor outside the writable decoration region.
        for (var pos : shape.keySet())
            if (!world.ensureCanWrite(pos) || !world.isEmptyBlock(pos)) return false;
        shape.forEach((pos,state) -> world.setBlock(pos,state,2));
        return true;
    }

    private static BlockState stripe(int n) {
        return Krampus.block(n%2==0 ? "wine_ribbon" : "ash_mint").defaultBlockState();
    }
}
