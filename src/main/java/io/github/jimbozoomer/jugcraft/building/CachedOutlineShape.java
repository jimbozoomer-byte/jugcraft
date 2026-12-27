package io.github.jimbozoomer.jugcraft.building;

import io.github.jimbozoomer.jugcraft.mixin.VoxelShapeAccess;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reuse the exact grid of a finished, immutable shape. Picking calls toAabbs and
 * highlighting calls forAllEdges every frame. Traversing the fine grid formed by
 * intersecting rotated branches and ornaments dominates both operations.
 */
final class CachedOutlineShape extends VoxelShape {
    private record Edge(double x0, double y0, double z0, double x1, double y1, double z1) {}

    private final VoxelShape source;
    private final List<AABB> boxes;
    private final Edge[] edges;

    CachedOutlineShape(VoxelShape source) {
        super(((VoxelShapeAccess) source).jugcraft$voxelGrid());
        this.source = source;
        boxes = source.toAabbs();
        var lines = new ArrayList<Edge>();
        source.forAllEdges((a, b, c, d, e, f) -> lines.add(new Edge(a, b, c, d, e, f)));
        edges = lines.toArray(Edge[]::new);
    }

    @Override public DoubleList getCoords(Direction.Axis axis) {
        return source.getCoords(axis);
    }

    @Override public List<AABB> toAabbs() {
        // Preserve vanilla's mutable result without exposing the shared list.
        return new ArrayList<>(boxes);
    }

    @Override public void forAllBoxes(Shapes.DoubleLineConsumer consumer) {
        for (AABB box : boxes) consumer.consume(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    @Override public void forAllEdges(Shapes.DoubleLineConsumer consumer) {
        for (Edge edge : edges) consumer.consume(edge.x0, edge.y0, edge.z0, edge.x1, edge.y1, edge.z1);
    }
}
