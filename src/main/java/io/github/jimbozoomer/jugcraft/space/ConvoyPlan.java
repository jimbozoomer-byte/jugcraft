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

import static io.github.jimbozoomer.jugcraft.space.Convoy.*;
import static io.github.jimbozoomer.jugcraft.space.LunarMaterials.*;
import static io.github.jimbozoomer.jugcraft.space.Relief.AZURE;
import static io.github.jimbozoomer.jugcraft.space.Relief.INLAY;
import static io.github.jimbozoomer.jugcraft.space.Relief.LAMP;
import static io.github.jimbozoomer.jugcraft.space.Relief.PEARL;
import static io.github.jimbozoomer.jugcraft.space.Relief.PEARL_SLAB;

/** The Ship That Came Home Twice. Two berths share a customs pier south of the Seven Sisters. */
final class ConvoyPlan {
    private static final int EAST_WEST = 32, NORTH = -16, SOUTH = 37, LOW = -6, HIGH = 14;
    private static final int WIDTH = EAST_WEST * 2 + 1;
    private static final int[] SIDES = {-1, 1};

    static BlockPos center(LunarDistricts.Site site) { return ReliefPlan.center(site).south(48); }

    static boolean place(LunarDistricts districts, WorldGenLevel w, ChunkPos chunk, BlockPos origin) {
        if (!districts.enabled() || !districts.relief() || !w.getLevel().dimension().equals(Spaceflight.MOON))
            return false;
        var site = districts.nearby(w.getSeed(), origin.north(48).west(ReliefPlan.EAST));
        return site.kind() == LunarDistricts.Kind.BELL && writeChunk(w, chunk, center(site));
    }

    // Defer the single, seed-independent blueprint until the lunar blocks have registered.
    private static final class Layout {
        static final ConvoyPlan BERTH = new ConvoyPlan();
    }

    private record Column(int low, BlockState[] states) {}
    private final Column[] columns = new Column[WIDTH * (SOUTH - NORTH + 1)];

    static boolean writeChunk(LevelAccessor w, ChunkPos chunk, BlockPos c) {
        int x0 = (chunk.x() << 4) - c.getX(), z0 = (chunk.z() << 4) - c.getZ();
        if (x0 > EAST_WEST || x0 + 15 < -EAST_WEST || z0 > SOUTH || z0 + 15 < NORTH
                || c.getY() + LOW < w.getMinY() || c.getY() + HIGH > w.getMaxY()) return false;
        var plan = Layout.BERTH;
        var cursor = new BlockPos.MutableBlockPos();
        // Test the whole slice, including the air in each cabin, before making a single change.
        // Gaps between the ships and geometry outside the decorating chunk are never touched.
        boolean touched = false;
        for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            var col = plan.column(x, z);
            if (col == null) continue;
            touched = true;
            int top = Math.max(4, col.low + col.states.length - 1);
            for (int y = col.low; y <= top; y++)
                if (!w.isEmptyBlock(cursor.set(c.getX() + x, c.getY() + y, c.getZ() + z))) return false;
        }
        if (!touched) return false;
        TownBuilder.eachColumn(chunk, c, (wx, wz, x, z) -> {
            var col = plan.column(x, z);
            if (col == null) return;
            for (int i = 0; i < col.states.length; i++) {
                var state = col.states[i];
                if (state != null) w.setBlock(new BlockPos(wx, c.getY() + col.low + i, wz), state,
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return true;
    }

    private Column column(int x, int z) {
        return x < -EAST_WEST || x > EAST_WEST || z < NORTH || z > SOUTH
                ? null : columns[(z - NORTH) * WIDTH + x + EAST_WEST];
    }

    static BlockState at(int x, int y, int z) {
        var col = Layout.BERTH.column(x, z);
        if (col == null || y < col.low || y >= col.low + col.states.length) return Blocks.AIR.defaultBlockState();
        var state = col.states[y - col.low];
        return state == null ? Blocks.AIR.defaultBlockState() : state;
    }

    private void put(int x, int y, int z, BlockState state) {
        if (Math.abs(x) > EAST_WEST || z < NORTH || z > SOUTH || y < LOW || y > HIGH)
            throw new IllegalArgumentException("Outside lunar berth at " + x + "," + y + "," + z);
        int index = (z - NORTH) * WIDTH + x + EAST_WEST;
        if (columns[index] == null) columns[index] = new Column(LOW, new BlockState[HIGH - LOW + 1]);
        columns[index].states[y - LOW] = state;
    }

    private void put(int x, int y, int z, Block block) { put(x, y, z, block.defaultBlockState()); }
    private void stack(int x, int low, int high, int z, Block block) {
        for (int y = low; y <= high; y++) put(x, y, z, block);
    }
    private void chair(int x, int z, Direction back) {
        put(x, 1, z, LunarTimber.PEAR.stairs.defaultBlockState().setValue(StairBlock.FACING, back));
    }

    private ConvoyPlan() {
        pier();
        shuttle(-1);
        shuttle(1);
        rescueBell();
        saucer();
        barge();
        cells();
        // Keep the final cache compact. Each nonempty column remembers only its actual vertical span.
        for (int i = 0; i < columns.length; i++) {
            if (columns[i] == null) continue;
            var states = columns[i].states;
            int lo = 0, hi = states.length;
            while (states[lo] == null) lo++;
            while (states[hi - 1] == null) hi--;
            columns[i] = new Column(LOW + lo, Arrays.copyOfRange(states, lo, hi));
        }
    }

    private static boolean pierFloor(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        return a <= 12 && b <= 3 || a <= 5 && b <= 5 && a + b <= 8
                || a >= 7 && a <= 11 && b == 4 || a <= 3 && z >= 4 && z <= 16;
    }

    private void pier() {
        for (int z = -5; z <= 15; z++) for (int x = -12; x <= 12; x++) {
            if (!pierFloor(x, z)) continue;
            boolean rail = false;
            for (var d : Direction.Plane.HORIZONTAL)
                rail |= !pierFloor(x + d.getStepX(), z + d.getStepZ());
            int r = x*x + z*z;
            boolean warning = z >= 10;
            Block light = warning ? GRATE : x > 4 ? DISCHARGE : LAMP;
            Block trim = warning ? BRONZE : INLAY;
            put(x, -1, z, rail ? trim : r <= 4 ? LAMP : AZURE);
            put(x, 0, z, rail ? trim : r <= 2 ? AZURE : r <= 5 ? LAMP : r <= 9 ? INLAY : PEARL);
            if (z > 3 && Math.abs(x) == 2) put(x, 0, z, z % 3 == 0 ? light : trim);
            if (Math.abs(x) > 4 && Math.abs(z) == 2) put(x, 0, z, x % 3 == 0 ? light : x < 0 ? HONEY : SEA);
            // The end row is also the shuttle threshold. Its cabin wall frames the opening.
            if (rail && Math.abs(x) < 12) {
                put(x, 1, z, (x + z) % 3 == 0 ? light : trim);
                put(x, 2, z, warning ? AMBER : x > 4 ? ECHO : LunarMaterials.CLEAR);
            }
        }
        put(0, 0, 0, PORT);
        // An open-sided, timber customs counter. Above it a free-standing awning frames the invoice.
        for (int x = -2; x <= 2; x++) {
            boolean post = Math.abs(x) == 2;
            stack(x, 1, post ? 4 : 3, -4, post ? LunarTimber.WILLOW.stripped : LunarTimber.WILLOW.planks);
            put(x, 4, -4, post ? INLAY : PEARL);
            put(x, 4, -3, post ? PEARL_SLAB : x == 0 ? LAMP : AZURE);
            if (Math.abs(x) == 1) {
                put(x, 1, -3, LunarTimber.WILLOW.planks);
                put(x, 2, -3, GuildDecor.facing(GuildDecor.MAP, Direction.SOUTH));
            }
        }
        put(0, 2, -4, INVOICE);
    }

    // Western brass rescue bell, open along the long axis of the gangway. Two glass cheeks
    // face the mooring, with a small clapper and a selenite light above the survivor.
    private void rescueBell() {
        put(-9, 0, 0, SURVIVOR);
        for (int side : SIDES) for (int dx = -2; dx <= 2; dx++) {
            boolean rim = Math.abs(dx) == 2;
            stack(-9 + dx, 1, 4, side * 4, rim ? BRASS : AMBER);
            put(-9 + dx, 4, side * 3, rim ? BRASS : LAMP);
        }
        for (int dx = -3; dx <= 3; dx++) for (int z = -3; z <= 3; z++) {
            int ring = Math.max(Math.abs(dx), Math.abs(z));
            if (dx*dx + z*z > 13) continue;
            int top = ring == 3 ? 5 : ring == 2 ? 6 : 8;
            stack(-9 + dx, ring >= 2 ? 5 : 6, top, z, ring == 2 ? AMBER : BRASS);
            if (ring == 3) put(-9 + dx, 4, z, INLAY);
        }
        stack(-9, 4, 5, 0, LAMP);
        put(-9, 9, 0, BRASS);
        put(-9, 10, 0, FINIAL);
    }

    // The disc has an illuminated equator and a hollow viewing bell. The room below is
    // transparent on the north and south sides, open to the pier and to the recorded breakfast.
    private void saucer() {
        put(9, 0, 0, OBSERVER);
        for (int side : SIDES) for (int dx = -2; dx <= 2; dx++) {
            int x = 9 + dx;
            stack(x, 1, 4, side * 4, Math.abs(dx) == 2 ? AZURE : ECHO);
            put(x, 4, side * 4, DISCHARGE);
        }
        for (int dx = -6; dx <= 6; dx++) for (int z = -6; z <= 6; z++) {
            int x = 9 + dx, r = dx*dx + z*z;
            if (r > 38) continue;
            if (r >= 29) {
                put(x, 5, z, DISCHARGE);
                put(x, 6, z, PEARL_SLAB);
            } else if (r >= 12) {
                put(x, 5, z, r < 22 ? AZURE : PEARL);
                put(x, 6, z, r < 18 ? DISCHARGE : PEARL);
                if (r < 18) put(x, 7, z, PEARL_SLAB);
            } else {
                int top = r <= 2 ? 10 : r <= 6 ? 9 : 8;
                stack(x, r <= 2 ? 9 : r <= 6 ? 8 : 6, top, z, ECHO);
                if (r > 6) put(x, 5, z, DISCHARGE);
            }
        }
        stack(9, 11, 12, 0, DISCHARGE);
        put(9, 13, 0, FINIAL);
    }

    private static final int[] BEAM = {1,2,3,4,4,5,6,6,7,7,7,7,7,7,7,7,7,7,7,7,7,7,6,6,5,5,4,3};
    private static int beam(int z) {
        return z < NORTH || z >= NORTH + BEAM.length ? -1 : BEAM[z - NORTH];
    }

    // Two copies of the same airframe. The west boat has lost the outer wingtip and
    // a strip of pressure skin above the pilot. The exposed liner still seals the cabin.
    private void shuttle(int side) {
        boolean wreck = side < 0;
        Block skin = wreck ? GuildDecor.CHALK : PEARL;
        Block glazing = wreck ? AMBER : ECHO;
        Block trim = wreck ? BRASS : AZURE;
        Block light = wreck ? LAMP : DISCHARGE;
        for (int z = NORTH; z <= 11; z++) for (int dx = -beam(z); dx <= beam(z); dx++) {
            int x = side * (19 + dx), a = Math.abs(dx);
            boolean edge = a == beam(z) || a > beam(z - 1) || a > beam(z + 1);
            boolean hatch = dx == -7 && Math.abs(z) <= 2;
            boolean rib = z == -8 || z == -4 || z == 4 || z == 8;
            int depth = edge ? 1 : a >= 4 ? 2 : a >= 2 ? 3 : 4;
            stack(x, -depth, -1, z, skin);
            put(x, -depth, z, edge || a == 1 ? trim : a == 0 && rib ? light : skin);
            put(x, 0, z, edge ? trim : a == 4 ? rib ? light : trim
                    : Math.abs(z) <= 3 && a <= 3 ? LunarTimber.PEAR.planks : skin);
            if (edge && !hatch) {
                put(x, 1, z, rib ? trim : skin);
                stack(x, 2, 3, z, rib ? trim : z > 7 ? skin : glazing);
                put(x, 4, z, a < 4 && z < -11 ? glazing : skin);
            }
            if (hatch) put(x, 4, z, z == 0 ? light : trim);
            int top = edge ? 5 : a >= 4 || z < -11 || z > 7 ? 6 : 7;
            Block roof = rib ? trim : z < -9 && a <= 2 ? glazing : skin;
            stack(x, 5, top, z, roof);
            if (a == 3 && z % 4 == 0) put(x, 5, z, light);
            if (wreck && z >= -9 && z <= -5 && Math.abs(dx + z + 4) <= 1) {
                // Staggered splinter through the roof seam, down to the dark inner glass.
                put(x, 5, z, BLACK);
                if (top >= 6) put(x, 6, z, dx + z == -4 ? GRATE : CUT);
                if (top == 7) put(x, 7, z, BRICK_SLAB);
            }
            // Twin registration marks on the side and the keel: one long dash and two dots.
            if (z == -3 || z == -2 || z == 0 || z == 2) {
                if (dx == 7) put(x, 3, z, light);
                if (dx == 4) put(x, -depth, z, light);
            }
        }
        // A swept stub wing and its outsized engine bell, carried high above the trailing edge.
        for (int a = 8; a <= 13; a++) {
            int x = side * (19 + a);
            int first = a - 13, last = 8;
            if (wreck && a > 10) { first = a - 8; last = 15 - a; }
            for (int z = first; z <= last; z++) {
                boolean wound = wreck && a >= 10;
                put(x, -1, z, wound ? CUT : trim);
                put(x, 0, z, wound ? z == first ? GRATE : BRICK : z == first || z == 7 ? trim : skin);
                if (z == last) put(x, 1, z, wound ? BRICK_SLAB : PEARL_SLAB);
            }
        }
        for (int dx = -1; dx <= 1; dx++) for (int y = -2; y <= 2; y++) {
            if (Math.abs(dx) + Math.abs(y) > 2) continue;
            int x = side * (28 + dx);
            for (int z = 4; z <= 12; z++) {
                boolean flare = z == 12 && Math.abs(dx) + Math.abs(y) <= 1;
                put(x, y, z, flare ? wreck ? GRATE : light : z == 11 || z == 6 ? trim : skin);
            }
        }
        for (int z = 6; z <= 12; z++) {
            int x = side * 28, height = wreck ? 4 + z % 3 : 3 + z - 6;
            stack(x, 3, height, z, wreck ? CUT : trim);
            put(x, height, z, wreck ? BRICK_SLAB : z == 12 ? light : PEARL_SLAB);
        }
        // Pair of milk tanks above the hold with lipped shoulders, sight glasses and a single feed line.
        for (int flank : SIDES) {
            int mid = side * (19 + flank * 3);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                int z = 4 + dz, r = dx*dx + dz*dz;
                if (r > 5) continue;
                int x = mid + dx;
                stack(x, 7, 9, z, skin);
                put(x, 8, z, dx == 0 && dz == -2 ? glazing : trim);
                put(x, 10, z, r <= 2 ? trim : PEARL_SLAB);
            }
            put(mid, 11, 4, light);
        }
        stack(side * 19, 8, 9, 4, trim);
        cabin(side, trim, light);
    }

    private void cabin(int side, Block trim, Block light) {
        int mid = side * 19;
        // Crew stand between the seats and the table. Keep both the aisle and the table sightline open.
        put(mid, 1, 0, side < 0 ? WRECK : RECORD);
        for (int flank : SIDES) {
            int z = flank * 3;
            for (int off = -1; off <= 1; off++) chair(mid + off, z, flank < 0 ? Direction.NORTH : Direction.SOUTH);
            put(mid + 2 * flank, 1, -10, LunarTimber.WILLOW.mapTable);
            put(mid + 2 * flank, 2, -10, GuildDecor.facing(GuildDecor.MAP, Direction.SOUTH));
            put(mid + 3 * flank, 1, 7, LunarTimber.PEAR.planks);
            put(mid + 3 * flank, 2, 7, GuildDecor.facing(GuildDecor.AIR_RACK, Direction.NORTH));
        }
        chair(mid, -8, Direction.SOUTH);
        for (int dx = -1; dx <= 1; dx++) {
            put(mid + dx, 1, -11, dx == 0 ? light : trim);
            put(mid + dx, 1, 8, LunarTimber.PEAR.planks);
            put(mid + dx, 2, 8, dx == 0 ? HONEY : LunarTimber.PEAR.slab);
        }
        // The freight rack remains neat in the recording. The crash threw a crate into the aisle.
        for (int z = -3; z <= 3; z++) {
            int x = mid + side * 6;
            put(x, 1, z, z == 0 ? light : LunarTimber.PEAR.planks);
            if (z % 3 == 0) stack(x, 2, 4, z, trim);
            else {
                put(x, 2, z, z == 2 && side < 0 ? CUT : HONEY);
                put(x, 3, z, LunarTimber.PEAR.slab);
            }
        }
        if (side < 0) {
            put(mid - 4, 1, 2, LunarTimber.PEAR.log);
            put(mid - 4, 2, 2, GuildDecor.facing(GuildDecor.AIR_RACK, Direction.WEST));
        } else chair(mid + 3, 0, Direction.EAST);
    }

    // Black delta, point towards the rescue pier. Two rows of amber ports wrap under
    // the knife edges. The open central fighting circle has no steps, spikes or furniture.
    private void barge() {
        for (int z = 16; z <= 37; z++) {
            int half = z - 13;
            for (int x = -half; x <= half; x++) {
                int a = Math.abs(x), inset = half - a;
                int dz = z - 25, r = x*x + dz*dz;
                int depth = Math.min(6, 1 + Math.min(inset, 37 - z));
                boolean rim = inset == 0 || z == 37;
                stack(x, -depth, -1, z, VOID);
                put(x, -depth, z, rim || inset == 3 ? BRONZE : inset == 1 || a == 0 ? GRATE : VOID);
                Block paving = r < 4 || r >= 42 && r <= 52 ? BRONZE : VOID;
                if (r > 4 && r <= 42 && (a == 0 || a == Math.abs(dz))) paving = BRONZE;
                if (r >= 42 && r <= 52 && (a <= 1 || Math.abs(dz) <= 1)) paving = GRATE;
                if (z < 19 && a == 2 || z > 30 && a == 1) paving = GRATE;
                put(x, 0, z, rim ? BRONZE : paving);
                if (rim) {
                    put(x, 1, z, z % 3 == 0 ? GRATE : VOID);
                    put(x, 2, z, BRONZE);
                }
                // The stern sweeps up into two serrated fins. Long hot vents show through the plated edge.
                if (a >= 9 && inset < 4) {
                    int high = 3 + (a - 9) / 3 + (inset == 1 ? 2 : 0);
                    stack(x, 1, high, z, VOID);
                    if (z % 4 != 0 && inset == 0) put(x, 2, z, GRATE);
                    put(x, high, z, inset == 1 ? BRONZE : BRICK_SLAB);
                }
            }
        }
        put(0, 0, 16, RAMP);
        put(0, 0, 25, CELL);
        for (int side : SIDES) {
            // Angled sentry posts narrow the light as the visitor leaves the open public jetty.
            for (int n = 0; n < 4; n++) {
                int x = side * (3 + n), z = 16 + n;
                stack(x, 1, n + 3, z, VOID);
                put(x, n + 3, z, BRONZE);
                put(x, 2, z, GRATE);
                if (n < 3) stack(x, 3, n + 3, z + 1, BRONZE);
            }
            // Longitudinal outboard thrusters, with the exhaust recessed between bronze lips.
            for (int a = 12; a <= 16; a++) {
                int x = side * a, h = 7 - Math.abs(a - 14);
                for (int z = 32; z <= 37; z++) {
                    stack(x, 1, h, z, z == 32 || z == 36 ? BRONZE : VOID);
                    if (a >= 13 && a <= 15 && z == 37) stack(x, 2, 4, z, GRATE);
                }
            }
        }
    }

    private void cells() {
        // Two independent, sealed windows. Faces are visible across the arena, with the
        // release panel on the central mullion and a lamp over each bunk.
        for (int z = 33; z <= 37; z++) for (int x = -6; x <= 6; x++) {
            int a = Math.abs(x);
            if (a == 0 || a == 6 || z == 37) stack(x, 1, 4, z, VOID);
            else if (z == 33) stack(x, 1, 4, z, a == 1 || a == 5 ? BRONZE : AMBER);
            if (z == 36 && a >= 2 && a <= 4) put(x, 1, z, a == 2 ? ASH : CRIMSON);
            put(x, 5, z, z == 33 ? BRONZE : VOID);
            if (a == 3 && z == 35) put(x, 4, z, GRATE);
        }
        put(0, 1, 33, HOLD);
        put(0, 4, 33, GRATE);
        // The jailer's split crest forms two slanted eyes above the cells, with a real
        // notch between the horns and an amber throat visible from the far end of the pier.
        for (int side : SIDES) for (int a = 1; a <= 11; a++) {
            int x = side * a, brow = 6 + (a - 1) / 2;
            for (int z = 32; z <= 36; z++) {
                int top = brow + (z - 32) - (a > 9 ? a - 9 : 0);
                if (z == 32 && a <= 6) {
                    stack(x, 5, brow, z, VOID);
                    put(x, brow - 1, z, a > 1 ? GRATE : BRONZE);
                } else {
                    stack(x, a <= 6 ? 6 : 1, top, z, VOID);
                    put(x, top, z, BRONZE);
                    if (z == 32 && a == 8) stack(x, 3, 7, z, GRATE);
                }
            }
        }
    }
}
