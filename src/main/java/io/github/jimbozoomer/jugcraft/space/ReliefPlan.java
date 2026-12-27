package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

import static io.github.jimbozoomer.jugcraft.space.Relief.*;

/** The Seven Sisters. A fan of folded light opens over the bow. The two horns
 * of the crescent shelter an open stern where visitors rise from Bellmarket. */
final class ReliefPlan {
    static final int DECK = 140, EAST = 32;
    private static final int EDGE = 26, WIDTH = EDGE * 2 + 1;
    private static final int BOTTOM = -6, TOP = 26;
    private static final int[] SIDES = {-1, 1};

    static BlockPos center(LunarDistricts.Site site) { return site.center().east(EAST).atY(DECK); }
    static BlockPos worker(BlockPos c, int role) {
        return switch (role) {
            case 0 -> c.offset(0, 1, -8);
            case 1 -> c.offset(-10, 1, 0);
            case 2 -> c.offset(10, 1, 0);
            default -> throw new IllegalArgumentException("Unknown relief role " + role);
        };
    }
    static float facing(int role) { return role == 0 ? 0 : role == 1 ? -90 : 90; }
    static BlockPos calf(BlockPos c) { return c.offset(-14, 1, 0); }
    static BlockPos orchard(BlockPos c, int i) { return c.offset(14, 1, i * 2 - 2); }
    static BlockPos patch(BlockPos c) { return c.offset(4, 2, 10); }

    static boolean place(LunarDistricts districts, WorldGenLevel w, ChunkPos chunk, BlockPos origin) {
        if (!districts.enabled() || !districts.relief() || !w.getLevel().dimension().equals(Spaceflight.MOON)) return false;
        // Find the parent in district coordinates, even at negative sector edges.
        var site = districts.nearby(w.getSeed(), origin.west(EAST));
        return site.kind() == LunarDistricts.Kind.BELL && writeChunk(w, chunk, center(site));
    }

    // Only immutable, world-independent block states are cached. Delay construction
    // until our first matching chunk, after the block registry has been populated.
    private static final class Layout {
        static final ReliefPlan SHIP = new ReliefPlan();
    }
    private record Column(int low, BlockState[] cells) {}
    private final Column[] columns = new Column[WIDTH * WIDTH];

    static boolean writeChunk(LevelAccessor w, ChunkPos chunk, BlockPos c) {
        int dx = (chunk.x() << 4) - c.getX(), dz = (chunk.z() << 4) - c.getZ();
        if (dx > EDGE || dz > EDGE || dx + 15 < -EDGE || dz + 15 < -EDGE
                || c.getY() + BOTTOM < w.getMinY() || c.getY() + TOP > w.getMaxY()) return false;
        var plan = Layout.SHIP;
        boolean[] clear = {true}, touched = {false};
        var cursor = new BlockPos.MutableBlockPos();
        TownBuilder.eachColumn(chunk, c, (wx, wz, x, z) -> {
            if (!clear[0]) return;
            var col = plan.column(x, z);
            if (col == null) return;
            touched[0] = true;
            // Include the cabin air and the four blocks above the open deck.
            int end = Math.max(4, col.low + col.cells.length - 1);
            for (int y = col.low; y <= end; y++) {
                if (!w.isEmptyBlock(cursor.set(wx, c.getY() + y, wz))) {
                    clear[0] = false;
                    return;
                }
            }
        });
        if (!clear[0] || !touched[0]) return false;
        TownBuilder.eachColumn(chunk, c, (wx, wz, x, z) -> {
            var col = plan.column(x, z);
            if (col == null) return;
            for (int i = 0; i < col.cells.length; i++) {
                var state = col.cells[i];
                if (state != null) w.setBlock(new BlockPos(wx, c.getY() + col.low + i, wz),
                        state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return true;
    }

    private Column column(int x, int z) {
        return Math.abs(x) > EDGE || Math.abs(z) > EDGE ? null : columns[(z + EDGE) * WIDTH + x + EDGE];
    }

    static BlockState at(int x, int y, int z) {
        var col = Layout.SHIP.column(x, z);
        if (col == null || y < col.low || y >= col.low + col.cells.length) return Blocks.AIR.defaultBlockState();
        var s = col.cells[y - col.low];
        return s == null ? Blocks.AIR.defaultBlockState() : s;
    }

    private void put(int x, int y, int z, BlockState state) {
        if (Math.abs(x) > EDGE || Math.abs(z) > EDGE || y < BOTTOM || y > TOP)
            throw new IllegalArgumentException("Relief ferry outside bounds at " + x + "," + y + "," + z);
        int index = (z + EDGE) * WIDTH + x + EDGE;
        if (columns[index] == null) columns[index] = new Column(BOTTOM, new BlockState[TOP - BOTTOM + 1]);
        columns[index].cells[y - BOTTOM] = state;
    }
    private void put(int x, int y, int z, Block b) { put(x, y, z, b.defaultBlockState()); }
    private void stack(int x, int y, int high, int z, Block b) {
        for (int i = y; i <= high; i++) put(x, i, z, b);
    }
    private void step(int x, int y, int z, Direction back, boolean inverted) {
        put(x, y, z, PEARL_STAIR.defaultBlockState().setValue(StairBlock.FACING, back)
                .setValue(StairBlock.HALF, inverted ? Half.TOP : Half.BOTTOM));
    }

    private ReliefPlan() {
        for (int z = -16; z <= 20; z++) for (int x = -23; x <= 23; x++) {
            if (inside(x, z)) hull(x, z);
        }
        landing();
        rotunda();
        bridge();
        infirmary();
        luggage();
        rigging();
        // Discard empty spans above and below the actual hull and sails.
        for (int i = 0; i < columns.length; i++) {
            if (columns[i] == null) continue;
            var cells = columns[i].cells;
            int lo = 0, hi = cells.length;
            while (cells[lo] == null) lo++;
            while (cells[hi - 1] == null) hi--;
            columns[i] = new Column(BOTTOM + lo, Arrays.copyOfRange(cells, lo, hi));
        }
    }

    // Cross sections from the centreline out. The narrow stern is flanked by
    // two tapering horns, with real wedges of open sky between hull and jetty.
    private static final int[] BOW = {-16,-16,-16,-16,-15,-15,-14,-14,-13,-13,-12,-11,
                                      -11,-10, -9, -8, -7, -6, -5, -3,  0,  3,  7, 11};
    private static final int[] AFT = {20,20,20,19,18,16,12, 9, 7, 7, 7, 7,
                                       7, 8, 8, 9,10,11,12,13,15,16,17,16};
    private static boolean inside(int x, int z) {
        int a = Math.abs(x);
        return a < BOW.length && z >= BOW[a] && z <= AFT[a];
    }
    private static boolean room(int x, int z) { return inside(x, z) && Math.abs(x) <= 18 && z <= 7; }

    private static int roofHeight(int x, int z) {
        int a = Math.abs(x);
        if (!room(x, z)) return 5;
        int inset = Math.min(18 - a, Math.min(7 - z, z - BOW[a]));
        return 5 + Math.min(2, inset / 3);
    }

    private void hull(int x, int z) {
        int a = Math.abs(x);
        int margin = Math.min(Math.min(23 - a, z - BOW[a]), AFT[a] - z);
        boolean rim = false, wall = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int u = x + d.getStepX(), v = z + d.getStepZ();
            rim |= !inside(u, v);
            wall |= !room(u, v);
        }
        // A recessed blue keel, twin golden sweeps under the horns and a luminous
        // lens. Approaching from the ground, the hull stays bright against the dark.
        int radius = x * x + z * z;
        int depth = rim ? 1 : 1 + Math.min(3, (margin + 1) / 3);
        if (radius <= 25) depth = radius < 10 ? 6 : 5;
        Block belly = rim ? INLAY : a == 1 || margin == 2 ? AZURE : PEARL;
        if (radius <= 25) belly = radius >= 17 ? INLAY : radius >= 10 ? AZURE : radius <= 2 ? LAMP : SAIL;
        else if ((a == 12 || a == 13) && z >= -5 && z <= 4) belly = a == 12 ? SAIL : AZURE;
        else if (a > 16 && margin == 1) belly = SAIL;
        stack(x, -depth + 1, -1, z, PEARL);
        put(x, -depth, z, belly);
        put(x, 0, z, rim ? AZURE : PEARL);

        if (!room(x, z)) {
            if (a <= 7) {
                // Open arrival deck. Two full courses of parapet guard every edge.
                if (rim) {
                    put(x, 1, z, (z == 16 || z == 12 || a == 0) ? LAMP : INLAY);
                    put(x, 2, z, GLASS);
                } else if (a == 2) put(x, 0, z, z % 4 == 0 ? LAMP : INLAY);
            } else {
                int fin = Math.min(5, Math.max(1, (a + z - 16) / 4));
                stack(x, 1, fin - 1, z, AZURE);
                put(x, fin, z, rim ? PEARL_SLAB : margin == 1 ? INLAY : PEARL);
                if (z == 15 && a >= 21) put(x, fin, z, LAMP);
            }
            return;
        }

        if (wall && !(z == 7 && a <= 3)) {
            boolean rib = (a == 6 || a == 13 || z == 0 || z == 4);
            put(x, 1, z, rib ? INLAY : PEARL);
            stack(x, 2, 4, z, rib ? PEARL : GLASS);
            if (!rib && a < 7 && z < 0) step(x, 4, z, Direction.NORTH, true);
        }
        if (radius <= 5) return; // Open eye in the middle of the ship.
        int h = roofHeight(x, z);
        Block roof = radius <= 10 ? INLAY : radius <= 16 ? GLASS : h == 5 ? PEARL : h == 6 ? INLAY : PEARL;
        if (a >= 13 && a <= 15 && Math.abs(z) <= 3) roof = x > 0 ? LunarMaterials.CLEAR : GLASS;
        // The drop at a cabin's edge faces outward. The inside is vaulted.
        int low = h;
        for (Direction d : Direction.Plane.HORIZONTAL)
            low = Math.min(low, roofHeight(x + d.getStepX(), z + d.getStepZ()));
        stack(x, low, h, z, roof);
        if (radius <= 10) put(x, h - 1, z, SAIL);
        else if (a == 10 && Math.abs(z) <= 3) put(x, h, z, z == 0 ? LAMP : SAIL);
    }

    private void landing() {
        for (int x = -2; x <= 2; x++) for (int z = 14; z <= 18; z++) {
            int r = x * x + (z - 16) * (z - 16);
            if (r == 4 || r == 5) put(x, 0, z, r == 4 ? LAMP : INLAY);
            else if (r < 4) put(x, 0, z, AZURE);
        }
        put(0, 0, 16, DOCK);
        for (int side : SIDES) {
            // Cantilevered boarding canopy with a light under either eave.
            for (int z = 7; z <= 9; z++) {
                int span = 12 - z;
                for (int x = 0; x <= span; x++)
                    put(x * side, 5, z, x == span ? INLAY : z == 9 ? PEARL_SLAB : PEARL);
            }
            stack(side * 4, 1, 4, 8, PEARL);
            put(side * 4, 3, 8, LAMP);
            step(side * 3, 4, 8, side < 0 ? Direction.WEST : Direction.EAST, true);
        }
        // Starboard pressure skin peeled back to the blue liner. A damaged
        // pipe and a warm inspection light frame the reachable patch.
        stack(5, 1, 3, 10, AZURE);
        stack(4, 1, 4, 9, LunarMaterials.BRASS);
        put(5, 3, 9, LunarMaterials.PATINA);
        put(4, 1, 10, LunarMaterials.CUT);
        put(4, 3, 10, LAMP);
        put(4, 2, 10, PATCH);
        step(5, 2, 11, Direction.NORTH, false);
        put(5, 1, 11, LunarMaterials.BRASS);
        put(4, 0, 11, LunarMaterials.CUT);
        put(3, 0, 10, LunarMaterials.PATINA);
        // Waiting passengers sit in the protected lee of the port bulkhead.
        for (int z = 9; z <= 11; z++) {
            put(-5, 1, z, LunarTimber.WILLOW.planks);
            step(-4, 1, z, Direction.WEST, false);
        }
        put(-4, 1, 12, INLAY);
        put(-4, 2, 12, GuildDecor.facing(GuildDecor.AIR_RACK, Direction.EAST));
    }

    private void rotunda() {
        // A ring beneath the eye forks into two broad arcs. Each wing has
        // separate forward and aft entrances, with no dead end at a patient.
        for (int z = -6; z <= 6; z++) for (int x = -6; x <= 6; x++) {
            int r = x*x + z*z;
            if (r <= 4) put(x, 0, z, r == 0 ? LAMP : AZURE);
            else if (r <= 8 || r >= 20 && r <= 25) put(x, 0, z, INLAY);
            else if (x == 0 || z == 0) put(x, 0, z, SAIL);
        }
        for (int side : SIDES) {
            // Lunar glass stripes distinguish the cool nursery and warm infirmary.
            Block colour = side < 0 ? LunarMaterials.AMBER : LunarMaterials.TEAL;
            for (int z = -6; z <= 6; z++) {
                int x = side * (Math.abs(z) <= 1 ? 5 : 6);
                if (Math.abs(z) <= 1 || Math.abs(z) == 6) {
                    stack(x, 1, 5, z, PEARL);
                    stack(x, 2, 4, z, z == 0 ? LAMP : colour);
                } else if (Math.abs(z) == 2 || Math.abs(z) == 5)
                    step(x, 4, z, z == 2 || z == -5 ? Direction.NORTH : Direction.SOUTH, true);
                put(x, 5, z, z % 3 == 0 ? INLAY : PEARL);
                put(x, 6, z, PEARL);
            }
            for (int z : new int[]{-4, 4}) for (int a = 5; a <= 10; a++)
                put(a * side, 0, z, a == 6 ? LAMP : side < 0 ? LunarMaterials.HONEY : LunarMaterials.SEA);
        }
    }

    private void bridge() {
        // Wrap the watch desk around a crescent of forward glass. The seven
        // lights on its fascia repeat the seven sails on the roof overhead.
        for (int x = -6; x <= 6; x++) {
            int a = Math.abs(x);
            int z = -12 + (a * a + 3) / 10;
            put(x, 1, z, a % 2 == 0 ? (x == 0 ? LAMP : SAIL) : AZURE);
            if (a == 5 || a == 2) put(x, 2, z, GuildDecor.facing(GuildDecor.MAP, Direction.SOUTH));
            else if (a == 3) put(x, 2, z, LunarMaterials.AMBER);
            else if (a >= 4) put(x, 2, z, PEARL_SLAB);
            if (a > 3) {
                stack(x, 1, 5, -6, PEARL);
                stack(x, 2, 4, -6, a == 5 ? GLASS : INLAY);
            } else if (a == 3) step(x, 4, -6, x < 0 ? Direction.WEST : Direction.EAST, true);
            put(x, 5, -6, a == 0 ? LAMP : PEARL);
            put(x, 6, -6, INLAY);
        }
        for (int side : SIDES) {
            put(side * 4, 1, -8, LunarTimber.WILLOW.mapTable);
            step(side * 3, 1, -9, Direction.SOUTH, false);
            put(side * 2, 0, -8, INLAY);
            put(side, 0, -9, AZURE);
        }
        put(0, 0, -8, HELM);
    }

    private void infirmary() {
        // The transparent calf pen leaves a three-by-three bed of local cloth.
        for (int x = -16; x <= -12; x++) for (int z = -2; z <= 2; z++) {
            if (x == -16 || x == -12 || Math.abs(z) == 2) {
                boolean post = Math.abs(z) == 2 && (x == -16 || x == -12);
                put(x, 1, z, post ? INLAY : LunarMaterials.CLEAR);
                put(x, 2, z, post ? PEARL : LunarMaterials.CLEAR);
            } else put(x, 0, z, LunarMaterials.HONEY);
        }
        // Port bunks, rolled blankets and medical breathing sets.
        for (int x = -14; x <= -10; x++) {
            put(x, 1, 5, x == -14 ? LunarMaterials.PEARL : x == -10 ? INLAY : LunarMaterials.SEA);
            put(x, 1, 4, LunarTimber.WILLOW.slab);
            if (x == -14 || x == -10) put(x, 2, 5, PEARL_SLAB);
        }
        for (int x = -13; x <= -9; x++) {
            put(x, 1, -6, x == -10 ? LunarTimber.WILLOW.workbench : LunarTimber.WILLOW.planks);
            if (x == -13 || x == -9) put(x, 2, -6, GuildDecor.facing(GuildDecor.AIR_RACK, Direction.SOUTH));
        }
        for (int x = -12; x <= -10; x++) for (int y = 2; y <= 4; y++)
            put(x, y, -7, x == -11 || y == 3 ? SAIL : LunarMaterials.CRIMSON);
        stack(-11, 5, 6, -7, PEARL);
    }

    private void luggage() {
        // A pair of former luggage racks become a craft bench and a seed library.
        for (int x = 8; x <= 12; x++) {
            put(x, 1, -6, x == 9 ? LunarTimber.PEAR.workbench : LunarTimber.PEAR.planks);
            if (x % 2 == 0) put(x, 2, -6, GuildDecor.facing(GuildDecor.MAP, Direction.SOUTH));
            put(x, 1, 5, x == 12 ? LAMP : LunarTimber.WILLOW.shelf);
            put(x, 2, 5, x == 12 ? LunarMaterials.TEAL : LunarTimber.PEAR.slab);
        }
        for (int z = -3; z <= 3; z++) {
            put(12, 0, z, z % 2 == 0 ? LunarMaterials.MOSAIC : LunarMaterials.TEAL);
            put(16, 1, z, LunarTimber.PEAR.slab);
            put(14, 4, z, z % 2 == 0 ? SAIL : LunarMaterials.BRASS);
        }
        for (int end : new int[]{-4, 4}) {
            stack(14, 1, 4, end, LunarTimber.WILLOW.stripped);
            put(14, 2, end, LAMP);
        }
        for (int i = 0; i < 3; i++) {
            BlockPos p = orchard(BlockPos.ZERO, i);
            put(p.getX(), 1, p.getZ(), ORCHARD.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
        }
    }

    private void rigging() {
        // A single tall pennon and three mirrored pairs. The outer leaves
        // sweep back and lose height, exposing the folds from the quay.
        leaf(0, -6, 0, -26, 25);
        for (int side : SIDES) {
            leaf(2 * side, -5, 12 * side, -24, 22);
            leaf(5 * side, -3, 24 * side, -15, 18);
            leaf(6 * side, 0, 26 * side, 1, 14);
        }
    }

    private void leaf(int baseX, int baseZ, int tipX, int tipZ, int peak) {
        int dx = tipX - baseX, dz = tipZ - baseZ;
        double length = Math.hypot(dx, dz);
        // Project each column onto this spar. Two sloping facets meet at a
        // gilt crease. The curved trailing edge retreats before the next sail.
        for (int z = -EDGE; z <= 7; z++) for (int x = -EDGE; x <= EDGE; x++) {
            double t = ((x - baseX) * dx + (z - baseZ) * dz) / (length * length);
            if (t < 0 || t > 1.00001) continue;
            double v = ((z - baseZ) * dx - (x - baseX) * dz) / length;
            if (tipX < 0) v = -v;
            if (tipX != 0) v -= 1.4 * Math.sin(Math.PI * t);
            double half = .55 + Math.min(6.2 * t, 12 * (1 - t));
            double edge = half - Math.abs(v);
            if (edge < -.001) continue;
            int y = (int)Math.round(8 + (peak - 8) * t - .62 * Math.abs(v));
            boolean vein = Math.abs(v) < .68;
            Block face = vein ? INLAY : edge < .78 ? AZURE : SAIL;
            put(x, y, z, face);
            put(x, y - 1, z, vein ? INLAY : edge < .78 ? GLASS : SAIL);
        }
        put(tipX, peak, tipZ, LAMP);
    }
}
