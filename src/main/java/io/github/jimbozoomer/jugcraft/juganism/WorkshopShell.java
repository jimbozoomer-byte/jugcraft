package io.github.jimbozoomer.jugcraft.juganism;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** The bounding box shared by hollow tanks and induction matrices. Only follow shell blocks. */
record WorkshopShell(BlockPos min, BlockPos max) {
    static final int MAX = 18;
    private static final Direction[] AXES = {Direction.EAST, Direction.UP, Direction.SOUTH};

    private static BlockPos extent(ServerLevel level, BlockPos from, Direction direction, Predicate<Block> wall) {
        for (int i = 1; i <= MAX; i++) {
            BlockPos next = from.relative(direction, i);
            if (!level.hasChunkAt(next) || !wall.test(level.getBlockState(next).getBlock()))
                return from.relative(direction, i - 1);
        }
        return from.relative(direction, MAX);
    }

    static @Nullable WorkshopShell find(ServerLevel level, BlockPos port, Predicate<Block> wall) {
        // A port lies inside a flat face. Cross that face in both directions, then follow one edge.
        BlockPos min = port, max = port;
        Direction normal = null;
        for (Direction axis : AXES) {
            BlockPos low = extent(level, port, axis.getOpposite(), wall);
            BlockPos high = extent(level, port, axis, wall);
            if (low.equals(high)) {
                if (normal != null) return null;
                normal = axis;
            } else {
                if (low.equals(port) || high.equals(port)) return null;
                min = min.offset(low.subtract(port));
                max = max.offset(high.subtract(port));
            }
        }
        if (normal == null) return null;
        BlockPos end = extent(level, min, normal, wall);
        if (end.equals(min)) min = extent(level, min, normal.getOpposite(), wall);
        else max = max.offset(end.subtract(min));
        var shell = new WorkshopShell(min, max);
        if (shell.width() < 3 || shell.height() < 3 || shell.depth() < 3
                || shell.width() > MAX || shell.height() > MAX || shell.depth() > MAX) return null;
        return level.hasChunksAt(min, max) ? shell : null;
    }

    int width() { return max.getX() - min.getX() + 1; }
    int height() { return max.getY() - min.getY() + 1; }
    int depth() { return max.getZ() - min.getZ() + 1; }
    int volume() { return width() * height() * depth(); }
    int edges(BlockPos pos) {
        return edge(pos.getX(), min.getX(), max.getX()) + edge(pos.getY(), min.getY(), max.getY())
                + edge(pos.getZ(), min.getZ(), max.getZ());
    }
    private static int edge(int value, int low, int high) { return value == low || value == high ? 1 : 0; }
    Direction outside(BlockPos pos) {
        for (var axis : AXES) {
            if (pos.get(axis.getAxis()) == min.get(axis.getAxis())) return axis.getOpposite();
            if (pos.get(axis.getAxis()) == max.get(axis.getAxis())) return axis;
        }
        throw new IllegalArgumentException("Port inside shell");
    }
}
