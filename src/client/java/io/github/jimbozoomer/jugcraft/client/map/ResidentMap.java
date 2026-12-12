package io.github.jimbozoomer.jugcraft.client.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A disjoint cover of missing surface tiles. Coordinates are in the map's
 * projected plane. Imagery and discovery must use the very same subrectangle.
 * No world data, GPU objects or discovery bits survive a change of map.
 */
public final class ResidentMap {
    public static final int MAX_LOD = 5, CELLS = 64, MASK = 256;

    public record Tile(int u, int v, int lod) {
        int size() { return 128 << lod; }
        double left() { return (double)u * size(); }
        double top() { return (double)v * size(); }

        Tile child(int quadrant) {
            return new Tile(u * 2 + (quadrant & 1), v * 2 + (quadrant >> 1), lod - 1);
        }

        Tile ancestor(int depth) {
            // Arithmetic shifts implement floor division west and north of zero.
            return new Tile(u >> (depth - lod), v >> (depth - lod), depth);
        }
    }

    @FunctionalInterface
    public interface Coverage {
        float at(int x, int y);
    }

    public record Patch(Tile area, Tile source) {
        float u(double x) { return (float)((x - source.left()) / source.size()); }
        float v(double y) { return (float)((y - source.top()) / source.size()); }

        private static int first(double edge, double origin, double step) {
            return Math.clamp((int)Math.ceil((edge - origin) / step - .5), 0, MASK);
        }

        private static int cell(double coordinate, double origin, int size) {
            return Math.clamp((int)((coordinate - origin) * CELLS / size), 0, CELLS - 1);
        }

        // Match Diorama's pixel centers, red coverage channel and half-open edges.
        // This runs before its normal fog rounding and only when its mask is dirty.
        public void paint(int[] pixels, double left, double top, double step, Coverage coverage) {
            int x0 = first(area.left(), left, step);
            int x1 = first(area.left() + area.size(), left, step);
            int y0 = first(area.top(), top, step);
            int y1 = first(area.top() + area.size(), top, step);
            for (int y = y0; y < y1; y++) {
                int v = cell(top + (y + .5) * step, source.top(), source.size());
                for (int x = x0; x < x1; x++) {
                    int u = cell(left + (x + .5) * step, source.left(), source.size());
                    pixels[y * MASK + x] = 0xff000000 | Math.round(255 * coverage.at(u, v));
                }
            }
        }
    }

    private static final class Node {
        boolean resident, drawable;
        Node[] children;

        void insert(Tile tile, int depth, boolean ready) {
            if (depth == tile.lod()) {
                resident = true;
                drawable = ready;
                return;
            }
            int shift = depth - 1 - tile.lod();
            int q = ((tile.u() >> shift) & 1) | (((tile.v() >> shift) & 1) << 1);
            if (children == null) children = new Node[4];
            if (children[q] == null) children[q] = new Node();
            children[q].insert(tile, depth - 1, ready);
        }

        void collect(Tile here, int target, Tile inherited, List<Patch> out) {
            // The normal draw owns every resident target, even an explicitly blank one.
            if (resident && here.lod() == target) return;
            Tile source = resident ? (drawable ? here : null) : inherited;
            if (children == null || (resident && here.lod() < target)) {
                if (source != null) out.add(new Patch(here, source));
                return;
            }
            for (int q = 0; q < 4; q++) {
                Tile child = here.child(q);
                if (children[q] != null) children[q].collect(child, target, source, out);
                else if (source != null) out.add(new Patch(child, source));
            }
        }
    }

    private final Map<Tile, Node> roots = new HashMap<>();

    public void add(Tile tile, boolean ready) {
        roots.computeIfAbsent(tile.ancestor(MAX_LOD), ignored -> new Node()).insert(tile, MAX_LOD, ready);
    }

    public List<Patch> missing(int target) {
        var result = new ArrayList<Patch>();
        roots.forEach((tile, node) -> node.collect(tile, target, null, result));
        return result;
    }
}
