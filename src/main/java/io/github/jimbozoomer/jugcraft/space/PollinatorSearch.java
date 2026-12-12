package io.github.jimbozoomer.jugcraft.space;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;

/** Search loaded garden sections, skipping palettes without a suitable bloom. */
final class PollinatorSearch {
    private PollinatorSearch() {}

    static BlockPos nearest(Mob worker, int radius, int height, double limitSquared,
                            Predicate<BlockState> bloom, Predicate<BlockPos> reachable) {
        if (!(worker.level() instanceof ServerLevel level)) return null;
        BlockPos origin = worker.blockPosition();
        int minX = origin.getX() - radius, maxX = origin.getX() + radius;
        int minZ = origin.getZ() - radius, maxZ = origin.getZ() + radius;
        int minY = Math.max(level.getMinY(), origin.getY() - height);
        int maxY = Math.min(level.getMaxY(), origin.getY() + height);
        var position = worker.position();
        var cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                    var section = chunk.getSection(level.getSectionIndex(sy << 4));
                    if (section.hasOnlyAir() || !section.maybeHas(bloom)) continue;
                    int endZ = Math.min(maxZ, (cz << 4) + 15);
                    int endY = Math.min(maxY, (sy << 4) + 15);
                    int endX = Math.min(maxX, (cx << 4) + 15);
                    for (int z = Math.max(minZ, cz << 4); z <= endZ; z++) {
                        for (int y = Math.max(minY, sy << 4); y <= endY; y++) {
                            for (int x = Math.max(minX, cx << 4); x <= endX; x++) {
                                if (!bloom.test(section.getBlockState(x & 15, y & 15, z & 15))) continue;
                                cursor.set(x, y, z);
                                double distance = cursor.distToCenterSqr(position);
                                if (distance > limitSquared || distance == limitSquared && !earlier(cursor, best)) continue;
                                if (!reachable.test(cursor) || !level.isEmptyBlock(cursor.above())) continue;
                                best = cursor.immutable();
                                limitSquared = distance;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    // Preserve the original betweenClosed order for equally close flowers across chunk boundaries.
    private static boolean earlier(BlockPos at, BlockPos best) {
        if (best == null) return false;
        if (at.getZ() != best.getZ()) return at.getZ() < best.getZ();
        if (at.getY() != best.getY()) return at.getY() < best.getY();
        return at.getX() < best.getX();
    }
}
