package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryBlock.Part.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Coordinates run left to right looking at the machine. The controller is the origin. */
public final class RefineryLayout {
    private static final String[] ROWS = {
            "P C G F C G G E C P", "I C C C C C C C C O", "P K Di Wa Cr In Pu En Sm P",
            "P C C C C C C C C P", ". . a w . h o . . Q", "P T T T T T T T T P",
            "P A A A A A A A A P", ". . a w . h o . . .", "P V V V V V V V V P",
            "P B B B B B B B B P", "B . . . . . . . . B", "P B B B B B B B B P"
    };
    private static final List<Cell> CELLS = template();
    // Server thread only. No retained levels, entities or chunk tickets.
    private static final Map<ServerLevel,Map<BlockPos,BlockPos>> LINKS = new WeakHashMap<>();

    private record Cell(int x, int y, int z, String token) {
        BlockPos offset(Direction front) {
            return BlockPos.ZERO.relative(front.getCounterClockWise(), x - 1)
                    .relative(front.getOpposite(), z).above(y);
        }
        boolean back() { return y < 2 && z == 2 && x > 0 && x < 9; }
        boolean end() { return y == 0 && z == 1 && (x == 0 || x == 9); }
        boolean optional() { return token.equals(".") || token.equals("Q"); }

        BlockState state(Direction front, int speed, boolean module) {
            var part = switch (token) {
                case "P" -> PILLAR;
                case "K" -> CONTROLLER;
                case "B" -> GIRDER;
                case "T" -> CONVEYOR;
                case "V" -> GLASS;
                case "C" -> CASING;
                case "A" -> x <= speed ? ACCELERATOR : CASING;
                case "I", "G", "F" -> INPUT_PORT;
                case "O" -> OUTPUT_PORT;
                case "E" -> ENERGY_PORT;
                case "Di" -> MODULE_DISSOLUTION;
                case "Wa" -> MODULE_WASHING;
                case "Cr" -> MODULE_CRYSTALLIZATION;
                case "In" -> MODULE_INJECTION;
                case "Pu" -> MODULE_PURIFICATION;
                case "En" -> MODULE_ENRICHMENT;
                case "Sm" -> MODULE_SMELTING;
                case "a" -> TANK_SULFURIC_ACID;
                case "w" -> TANK_WATER;
                case "h" -> TANK_HYDROGEN_CHLORIDE;
                case "o" -> TANK_OXYGEN;
                case "Q" -> module ? MODULE_QUANTUM : null;
                case "." -> null;
                default -> throw new IllegalStateException(token);
            };
            if (part == null) return Blocks.AIR.defaultBlockState();
            var state = part.block().defaultBlockState();
            if (state.hasProperty(HORIZONTAL_FACING)) {
                var dir = z == 2 ? front.getOpposite() : z == 0 ? front
                        : x == 0 ? front.getClockWise() : front.getCounterClockWise();
                state = state.setValue(HORIZONTAL_FACING, dir);
            }
            if (state.hasProperty(HORIZONTAL_AXIS)) state = state.setValue(HORIZONTAL_AXIS,
                    z == 1 ? front.getAxis() : front.getClockWise().getAxis());
            if (state.hasProperty(DOWN)) state = state.setValue(DOWN, y > (part == PILLAR ? 0 : 1))
                    .setValue(UP, y < (part == PILLAR ? 3 : 2));
            if (part == INPUT_PORT) state = state.setValue(RefineryBlock.MODE, switch (token) {
                case "G" -> RefineryBlock.Mode.GASES;
                case "F" -> RefineryBlock.Mode.FLUIDS;
                default -> RefineryBlock.Mode.ITEMS;
            });
            return state;
        }
        boolean accepts(BlockState found, BlockState expected) {
            if (found.is(expected.getBlock())) return true;
            if (back() || end()) return found.is(INPUT_PORT.block()) || found.is(OUTPUT_PORT.block())
                    || found.is(CASING.block()) || back() && (found.is(ENERGY_PORT.block()) || y == 1 && found.is(GLASS.block()))
                    || token.equals("O") && found.is(MODULE_QUANTUM.block());
            if (token.equals("A")) return found.is(CASING.block());
            if (optional()) return found.isAir() || found.is(CASING.block()) || found.is(GLASS.block())
                    || token.equals("Q") && found.is(MODULE_QUANTUM.block());
            return false;
        }
    }

    private static List<Cell> template() {
        var list = new ArrayList<Cell>(120);
        Cell controller = null;
        for (int i = 0; i < ROWS.length; i++) {
            int x = 0;
            for (String token : ROWS[i].split(" ")) {
                var cell = new Cell(x++, i / 3, 2 - i % 3, token);
                if (token.equals("K")) controller = cell;
                else list.add(cell);
            }
        }
        list.add(controller);
        return List.copyOf(list);
    }

    public static List<ConstructorPlan.Site> plan(Direction front, int speed, boolean module) {
        return CELLS.stream().map(c -> new ConstructorPlan.Site(c.offset(front), c.state(front, speed, module))).toList();
    }

    /** The placement guide and validation walk the same immutable cells in the same order. */
    public static boolean allowed(int index, ConstructorPlan.Site site, BlockState found) {
        return CELLS.get(index).accepts(found, site.state());
    }

    static @Nullable RefineryEntity at(ServerLevel world, BlockPos pos) {
        var origin = LINKS.getOrDefault(world, Map.of()).get(pos);
        if (origin == null || !world.hasChunkAt(origin)) return null;
        return world.getBlockEntity(origin) instanceof RefineryEntity entity && !entity.isRemoved() ? entity : null;
    }

    static void changed(ServerLevel world, BlockPos pos) {
        var entity = at(world, pos);
        if (entity != null) entity.invalidateLayout();
    }

    enum Fault { NONE, CHUNK, BLOCK, CLAIM, OVERLAP, INPUTS, ENERGY, OUTPUT, MODULE }
    final List<BlockPos> positions = new ArrayList<>(120);
    private final List<BlockState> targets = new ArrayList<>(120);
    final List<BlockPos> corners = new ArrayList<>(4);
    final List<BlockPos> ends = new ArrayList<>(2);
    final BlockPos origin;
    final Direction front;
    Fault fault = Fault.NONE;
    @Nullable BlockPos problem, output;
    RefineryBlock.@Nullable Part expected;
    boolean module;
    int accelerators;

    RefineryLayout(BlockPos origin, Direction front) {
        this.origin = origin;
        this.front = front;
        for (var cell : CELLS) {
            var p = origin.offset(cell.offset(front));
            positions.add(p);
            targets.add(cell.state(front, 8, false));
            if (cell.y == 0 && cell.z != 1 && (cell.x == 0 || cell.x == 9)) corners.add(p);
            if (cell.end()) ends.add(p);
        }
    }

    void unlink(ServerLevel world) {
        var links = LINKS.get(world);
        if (links != null) for (var p : positions) links.remove(p, origin);
    }

    boolean loaded(ServerLevel world) {
        for (var pos : corners) if (!world.hasChunkAt(pos)) return false;
        return true;
    }

    boolean check(ServerLevel world, RefineryEntity entity) {
        fault = Fault.NONE;
        output = problem = null;
        expected = null;
        module = false;
        accelerators = 0;
        var links = LINKS.computeIfAbsent(world, ignored -> new HashMap<>());
        boolean powered = false;
        int inputs = 0;
        for (int i = 0; i < positions.size(); i++) {
            var cell = CELLS.get(i);
            problem = positions.get(i);
            if (!world.hasChunkAt(problem)) { fault = Fault.CHUNK; return false; }
            var found = world.getBlockState(problem);
            var want = targets.get(i);
            if (!cell.accepts(found, want)) {
                expected = want.getBlock() instanceof RefineryBlock b ? b.part() : null;
                fault = Fault.BLOCK;
                return false;
            }
            if (!ClaimTransfers.allowed(world, origin, problem)
                    || entity.owner != null && !LandRegistry.mayBuildFor(entity.owner, world, problem)) {
                fault = Fault.CLAIM;
                return false;
            }
            if (links.containsKey(problem) && !origin.equals(links.get(problem))) {
                fault = Fault.OVERLAP;
                return false;
            }
            if (found.is(ACCELERATOR.block())) accelerators++;
            if (found.is(ENERGY_PORT.block())) powered = true;
            if (found.is(INPUT_PORT.block())) inputs++;
            if (found.is(OUTPUT_PORT.block())) {
                if (output != null) { fault = Fault.OUTPUT; return false; }
                output = problem;
            }
            if (found.is(MODULE_QUANTUM.block())) {
                if (module) { fault = Fault.MODULE; return false; }
                module = true;
            }
        }
        problem = null;
        if (inputs < 5) { fault = Fault.INPUTS; return false; }
        if (!powered) { fault = Fault.ENERGY; return false; }
        for (var pos : positions) links.putIfAbsent(pos, origin);
        return true;
    }
}
