package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jspecify.annotations.Nullable;

/** Passive segments. Active heaters retain only immutable routes, never chunk or block entity references. */
public final class HeatConductor extends PipeBlock {
    private static final double[] INSULATION = {0, 10, 400, 8000, 100000};
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();
    private static final Direction[] SIDES = Direction.values();
    private final double efficiency;

    HeatConductor(Properties properties, int tier) {
        super(6.0F, properties);
        efficiency = 1 - 1 / INSULATION[tier];
        var state = stateDefinition.any();
        for (var side : SIDES) state = state.setValue(PROPERTY_BY_DIRECTION.get(side), false);
        registerDefaultState(state);
    }

    static void invalidate(Level level) {
        if (level instanceof ServerLevel server) VERSIONS.merge(server, 1L, Long::sum);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    private static boolean connects(BlockState state) {
        return state.getBlock() instanceof HeatConductor || state.getBlock() instanceof HeaterBlock
                || state.is(Juganism.evaporationValve) || state.is(Juganism.boilerValve) || state.getBlock() instanceof QuantumBlock
                || state.getBlock() instanceof WirelessBlock.Transmitter;
    }

    private BlockState shape(BlockGetter world, BlockPos pos) {
        var state = defaultBlockState();
        for (var side : SIDES) state = state.setValue(PROPERTY_BY_DIRECTION.get(side),
                connects(world.getBlockState(pos.relative(side))));
        return state;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return shape(context.getLevel(), context.getClickedPos());
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(neighbor));
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (old.is(this)) return;
        invalidate(level);
        if (level instanceof ServerLevel server) server.scheduleTick(pos, this, 1);
    }
    @Override protected void tick(BlockState state, ServerLevel server, BlockPos pos, RandomSource random) {
        var actual = shape(server, pos);
        if (actual != state) server.setBlock(pos, actual, Block.UPDATE_ALL);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        invalidate(level);
    }

    private record Step(BlockPos pos, @Nullable Step previous, int length, double efficiency) {}
    record Route(BlockPos valve, Step path) {
        @Nullable HeatSink resolve(ServerLevel server) {
            if (!ClaimTransfers.allowed(server, path.pos, valve)) return null;
            var endpoint = server.getBlockEntity(valve);
            HeatSink tower = endpoint instanceof EvaporationValveEntity end ? end.controller()
                    : endpoint instanceof SteamPlant boiler ? boiler.boiler()
                    : endpoint instanceof TransmissionEntity antenna ? antenna
                    : endpoint instanceof QuantumEntity port ? port.heatInput() : null;
            if (tower == null || !tower.needsHeat()) return null;
            // Claims and chunk availability can change without any conductor changing state.
            for (Step step = path; step.previous != null; step = step.previous) {
                if (!ClaimTransfers.allowed(server, step.pos, step.previous.pos)
                        || !(server.getBlockState(step.pos).getBlock() instanceof HeatConductor)) return null;
            }
            return tower;
        }
        double efficiency() { return path.efficiency; }
        double resistance() { return 10 + 5.0 * path.length; }
    }

    static final class Network {
        private long version = -1, refresh;
        private Direction firstSide;
        private final List<Route> routes = new ArrayList<>();

        List<Route> routes(ServerLevel level, BlockPos from) {
            return routes(level, from, null);
        }

        List<Route> routes(ServerLevel level, BlockPos from, @Nullable Direction side) {
            long now = level.getGameTime();
            long topology = VERSIONS.getOrDefault(level, 0L);
            if (version == topology && now < refresh && side == firstSide) return routes;
            firstSide = side;
            version = topology;
            refresh = now + 100;
            routes.clear();
            var seen = new HashSet<BlockPos>();
            var queue = new ArrayDeque<Step>();
            queue.add(new Step(from, null, 0, 1));
            while (!queue.isEmpty()) {
                var here = queue.remove();
                for (var d : SIDES) {
                    if (here.previous == null && side != null && d != side) continue;
                    var next = here.pos.relative(d);
                    if (seen.contains(next) || !level.hasChunkAt(next)) continue;
                    var block = level.getBlockState(next).getBlock();
                    if (!(block instanceof HeatConductor) && block != Juganism.evaporationValve && block != Juganism.boilerValve
                            && !(block instanceof WirelessBlock.Transmitter) && !(block instanceof QuantumBlock && side == null)) continue;
                    if (!ClaimTransfers.allowed(level, here.pos, next)) continue;
                    seen.add(next);
                    if (block instanceof HeatConductor line) {
                        queue.add(new Step(next, here, here.length + 1, here.efficiency * line.efficiency));
                    } else {
                        routes.add(new Route(next, here));
                    }
                    if (seen.size() >= 2048 || routes.size() >= 64) return routes;
                }
            }
            return routes;
        }
    }
}
