package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.HashMap;
import java.util.Map;

public final class BarnacleWorldgenGameTests {
    private static final int SEABED_Y = 60;

    @GameTest
    public void bothBarnaclePatchesRespectDecorationEdges(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = level.getChunkAt(helper.absolutePos(BlockPos.ZERO));
        var chunk = center.getPos();
        var holders = StaticCache2D.<GenerationChunkHolder>create(chunk.x(), chunk.z(), 0,
                (x, z) -> level.getChunkSource().chunkMap.getUpdatingChunkIfPresent(ChunkPos.pack(x, z)));
        var region = new SeabedRegion(level, holders, center);
        var barnacles = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("supps_barnacles"));
        var placements = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        for (String id : new String[]{"supps_ocean_barnacles", "supps_shore_barnacles"}) {
            var placed = placements.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Jugcraft.id(id))).value();
            // Resolve each native placement, then exercise its patch at selected origins without its rarity filter.
            var patch = placed.feature().value();
            for (int x : new int[]{chunk.getMinBlockX(), chunk.getMaxBlockX()}) {
                for (int z : new int[]{chunk.getMinBlockZ(), chunk.getMaxBlockZ()}) {
                    region.growth.clear();
                    var origin = new BlockPos(x, SEABED_Y + 2, z);
                    for (int seed = 0; seed < 8; seed++) {
                        patch.place(region, level.getChunkSource().getGenerator(), RandomSource.create(seed), origin);
                    }
                    helper.assertTrue(region.growth.keySet().stream().anyMatch(p -> !chunk.equals(ChunkPos.containing(p))),
                            id + " must grow in permitted neighbouring chunks at " + origin);
                    region.growth.forEach((pos, state) -> helper.assertTrue(pos.getY() == SEABED_Y + 1
                                    && state.is(barnacles) && state.getValue(MultifaceBlock.WATERLOGGED)
                                    && state.getValue(MultifaceBlock.getFaceProperty(Direction.DOWN)),
                            id + " must leave waterlogged, floor-attached barnacles at " + pos));
                }
            }
        }
        helper.succeed();
    }

    /** Use the native FEATURES write zone. A flat underwater floor makes growth and long open-water searches repeatable. */
    private static final class SeabedRegion extends WorldGenRegion {
        private final Map<BlockPos, BlockState> growth = new HashMap<>();

        SeabedRegion(ServerLevel level, StaticCache2D<GenerationChunkHolder> holders, ChunkAccess center) {
            super(level, holders, ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES), center);
        }

        private void requireInside(BlockPos pos) {
            if (!isWithinWriteZone(pos)) {
                throw new IllegalStateException("Barnacle patch accessed the far chunk at " + pos);
            }
        }

        @Override public boolean ensureCanWrite(BlockPos pos) {
            // Vanilla logs even a far permission probe. Turn that diagnostic into a test failure.
            requireInside(pos);
            return super.ensureCanWrite(pos);
        }

        @Override public BlockState getBlockState(BlockPos pos) {
            requireInside(pos);
            return growth.getOrDefault(pos, pos.getY() <= SEABED_Y
                    ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState());
        }

        @Override public boolean setBlock(BlockPos pos, BlockState state, int flags, int recursionLeft) {
            requireInside(pos);
            growth.put(pos.immutable(), state);
            return true;
        }
    }
}
