package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpEntity.Status;

/** Trace actual liquid pipes. Keep a finite well's immersed endpoint until its tributaries run dry. */
final class PumpIntake {
    private static final Direction[] SIDES = { Direction.UP, Direction.NORTH, Direction.EAST,
            Direction.SOUTH, Direction.WEST, Direction.DOWN };
    private FluidNetworks.PipeRun run;
    private Iterator<BlockPos> searching;
    private BlockPos nozzle, origin;
    Fluid fluid = Fluids.EMPTY;
    int rate;
    private int allowance;
    private final ArrayDeque<BlockPos> path = new ArrayDeque<>();
    private final LongOpenHashSet explored = new LongOpenHashSet();

    void clear() {
        run = null;
        searching = null;
        nozzle = origin = null;
        fluid = Fluids.EMPTY;
        allowance = 0;
        path.clear();
        explored.clear();
    }

    Status inspect(ServerLevel world, BlockPos base, BlockPos start, Direction side, BlockPos end, Direction outlet) {
        BlockPos first = start.relative(side);
        if (!world.hasChunkAt(first) || !(world.getBlockState(first).getBlock() instanceof MechanicalPipe)
                || !TransportAttachments.openEdge(world, start, side)) { clear(); return Status.DRY; }
        if (!ClaimTransfers.allowed(world, base, first) || !ClaimTransfers.allowed(world, start, first))
            return Status.PROTECTED;
        var line = FluidNetworks.trace(world, first);
        if (line.truncated()) return Status.LIMIT;
        if (line.pipes().contains(end.relative(outlet)) && TransportAttachments.openEdge(world, end, outlet))
            return Status.SHARED;
        rate = (int)(line.rate() / PumpStock.MB);
        if (origin != null && line.pipes().contains(nozzle) && world.hasChunkAt(origin)
                && PumpSources.source(world.getBlockState(origin), true) == fluid
                && (origin.equals(nozzle) || freeEnd(world, nozzle, line, start))) {
            run = line;
            if (!ClaimTransfers.allowed(world, base, origin)) return Status.PROTECTED;
            return Status.READY;
        }
        boolean lost = origin != null;
        if (lost || line != run || searching == null) {
            clear();
            run = line;
            searching = run.pipes().iterator();
        }
        for (int i = 0; i < 64 && searching.hasNext(); i++) {
            BlockPos pipe = searching.next();
            if (!world.hasChunkAt(pipe)) continue;
            var type = PumpSources.source(world.getBlockState(pipe), true);
            if (type != Fluids.EMPTY && ClaimTransfers.allowed(world, base, pipe)) {
                connect(pipe, pipe, type);
                return Status.READY;
            }
            if (!freeEnd(world, pipe, line, start)) continue;
            for (var dir : SIDES) {
                var other = pipe.relative(dir);
                if (!world.hasChunkAt(other)) continue;
                type = PumpSources.source(world.getBlockState(other), false);
                if (type == Fluids.EMPTY || type == Fluids.WATER || type == Fluids.LAVA
                        || !ClaimTransfers.allowed(world, base, other) || !ClaimTransfers.allowed(world, pipe, other)
                        || !TransportAttachments.openEdge(world, pipe, dir)) continue;
                connect(pipe, other, type);
                return Status.READY;
            }
        }
        if (searching.hasNext()) return Status.SCANNING;
        searching = null;
        return lost ? Status.LOST : Status.DRY;
    }

    private static boolean freeEnd(ServerLevel world, BlockPos pipe, FluidNetworks.PipeRun line, BlockPos start) {
        int joins = 0;
        for (var dir : SIDES) {
            var other = pipe.relative(dir);
            if ((line.pipes().contains(other) || start.equals(other)) && TransportAttachments.openEdge(world, pipe, dir)
                    && ++joins > 1) return false;
        }
        return joins == 1;
    }

    private void connect(BlockPos pipe, BlockPos pos, Fluid type) {
        searching = null;
        nozzle = pipe;
        origin = pos;
        fluid = type;
    }

    boolean immersed(BlockPos pos) { return pos.equals(nozzle); }

    // Basic pipes need four ticks of throughput before they can take a whole source.
    int flow(int requested) {
        int budget = Math.min(rate, requested) + allowance;
        allowance = budget % 1000;
        return Math.min(16, budget / 1000);
    }

    int budget;
    @Nullable BlockPos next(ServerLevel level, BlockPos center) {
        if (path.isEmpty()) {
            if (origin == null || !level.hasChunkAt(origin)
                    || PumpSources.source(level.getBlockState(origin), true) != fluid) return null;
            path.push(origin);
            explored.add(origin.asLong());
        }
        while (budget >= 6 && !path.isEmpty()) {
            var here = path.peek();
            boolean advanced = false;
            for (Direction side : SIDES) {
                budget--;
                BlockPos next = here.relative(side);
                if (next.distSqr(origin) > 32 * 32 || !explored.add(next.asLong()) || !level.hasChunkAt(next)
                        || PumpSources.source(level.getBlockState(next), false) != fluid
                        || !ClaimTransfers.allowed(level, center, next) || !ClaimTransfers.allowed(level, here, next)) continue;
                path.push(next);
                advanced = true;
                break;
            }
            if (!advanced) {
                path.pop();
                if (level.hasChunkAt(here) && PumpSources.source(level.getBlockState(here), immersed(here)) == fluid)
                    return here;
            }
        }
        return null;
    }
}
