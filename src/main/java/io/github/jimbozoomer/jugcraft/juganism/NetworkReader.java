package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.CableBlock;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidPipeBlock;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** A single player-requested reading. Never run a transfer, even a simulated one. */
final class NetworkReader {
    private static final int LIMIT = 256;
    private static final Direction[] SIDES = Direction.values();

    private NetworkReader() {}

    static @Nullable String read(ServerLevel level, BlockPos start, BlockState state, Direction face) {
        if (!level.hasChunkAt(start)) return null;
        String unit;
        if (state.getBlock() instanceof CableBlock cable) {
            if (!cable.conducts(state)) return "Cable closed here. Check the switch or redstone signal.";
            unit = "JE/t";
        } else if (state.getBlock() instanceof Transport.Pipe) unit = "mB per push";
        else if (state.getBlock() instanceof Transport.Conveyor) unit = "items per move";
        else {
            var power = EnergyStorage.SIDED.find(level, start, face);
            if (power == null) return null;
            String mode = power.supportsExtraction() ? (power.supportsInsertion() ? "Input and output" : "Output")
                    : power.supportsInsertion() ? "Input" : "Inactive";
            long amount = power.getAmount(), capacity = power.getCapacity();
            String report = String.format(Locale.ROOT, "%s face   %s\n%,d / %,d JE   %,d free",
                    face.getSerializedName(), mode, amount, capacity, Math.max(0, capacity - amount));
            if (state.getBlock() instanceof EnergyCubeBlock cube)
                report += String.format(Locale.ROOT, "\nOutput faces %s at %,d JE/t",
                        state.getValue(BlockStateProperties.FACING).getSerializedName(), cube.rate);
            return report;
        }

        // Keep the tool's limit independent of the larger transport caches. Never retain a world or buffer.
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        var power = new Power();
        queue.add(start);
        seen.add(start);
        long low = Long.MAX_VALUE, high = 0;
        BlockPos slowest = start;
        boolean capped = false, unloaded = false;
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            var own = level.getBlockState(pos);
            long rate = switch (own.getBlock()) {
                case CableBlock cable -> cable.transferRate(own);
                case Transport.Pipe pipe -> pipe.transferRate() / FluidNetworks.DROPLETS_PER_MB;
                case Transport.Conveyor conveyor -> conveyor.transferLimit();
                default -> 0;
            };
            if (rate < low) {
                low = rate;
                slowest = pos;
            }
            high = Math.max(rate, high);
            for (Direction side : SIDES) {
                var next = pos.relative(side);
                if (seen.contains(next)) continue;
                if (!level.hasChunkAt(next)) {
                    unloaded = true;
                    continue;
                }
                var other = level.getBlockState(next);
                if (own.getBlock() instanceof CableBlock && !(other.getBlock() instanceof CableBlock)) {
                    if ((other.getBlock() instanceof EnergyConnectable || other.getBlock() instanceof EngineeringForge)
                            && ClaimTransfers.allowed(level, pos, next)
                            && TransportAttachments.openEnergyEdge(level, pos, side))
                        power.check(level, next, other, side.getOpposite());
                    continue;
                }
                if (!(other.getBlock() instanceof CableBlock || other.getBlock() instanceof Transport.Pipe
                        || other.getBlock() instanceof Transport.Conveyor) || !ClaimTransfers.allowed(level, pos, next)) continue;
                // A diversion gate may sample redstone up to two blocks away, through a solid neighbor.
                if ((own.getBlock() instanceof Transport.Diversion && !signalLoaded(level, pos))
                        || (other.getBlock() instanceof Transport.Diversion && !signalLoaded(level, next))) {
                    unloaded = true;
                    continue;
                }
                if (!linked(level, pos, side, own, other)) continue;
                if (seen.size() == LIMIT) { capped = true; continue; }
                seen.add(next);
                queue.addLast(next);
            }
        }
        String report = String.format(Locale.ROOT, "%d%s loaded section%s   %,d%s %s", seen.size(), capped ? "+" : "",
                seen.size() == 1 ? "" : "s", low, high == low ? "" : String.format(Locale.ROOT, " to %,d", high), unit);
        if (high != low) report += "\nSlowest section at " + slowest.toShortString();
        if (state.getBlock() instanceof CableBlock) report += power.report(capped || unloaded);
        if (capped) report += "\nScan limit reached. Read farther along the line.";
        else if (unloaded) report += "\nAt the edge of loaded chunks. Walk farther and check again.";
        return report;
    }

    private static boolean signalLoaded(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos.offset(-2, 0, -2)) && level.hasChunkAt(pos.offset(2, 0, -2))
                && level.hasChunkAt(pos.offset(-2, 0, 2)) && level.hasChunkAt(pos.offset(2, 0, 2));
    }

    private static boolean linked(ServerLevel level, BlockPos from, Direction side, BlockState a, BlockState b) {
        if (a.getBlock() instanceof CableBlock && b.getBlock() instanceof CableBlock other)
            return other.conducts(b) && CableBlock.connectsTo(level, from, side, b);
        if (a.getBlock() instanceof Transport.Pipe && b.getBlock() instanceof Transport.Pipe)
            return FluidPipeBlock.connectsTo(level, from, side, b);
        return a.getBlock() instanceof Transport.Conveyor line && b.getBlock() instanceof Transport.Conveyor next
                && line.allowsTravel(level, from, side) && next.allowsTravel(level, from.relative(side), side.getOpposite())
                && ItemPipeBlock.connectsTo(level, from, side, b);
    }

    static String closedPort(BlockPos pos, Direction face) {
        return "Power off on " + face.getSerializedName() + " face at " + pos.toShortString()
                + ". Enable Power with the Configurator.";
    }

    private static final class Power {
        private static final int INPUT = 1, OUTPUT = 2;
        private final IdentityHashMap<Object, Integer> buffers = new IdentityHashMap<>();
        private long stored, capacity;
        private int sources, receivers;
        private boolean charged, room, otherPorts;
        private @Nullable String closed;

        void check(ServerLevel level, BlockPos pos, BlockState state, Direction face) {
            var block = state.getBlock();
            if (block instanceof EnergyConnectable socket && !socket.connectsEnergy(state, face)) return;
            // Multiblock and private network ports can start an assembly scan or reveal remote storage.
            // Inspect ordinary local buffers here. A deliberate direct reading still uses the full sided API.
            if (!(block instanceof WorkshopBlock || block instanceof EnergyCubeBlock
                    || block instanceof SolarGeneratorBlock || block instanceof FluidWorkshopBlock
                    || block instanceof HeaterBlock || block instanceof ChargepadBlock
                    || block instanceof EngineeringForge || block instanceof CrafterBlock
                    || block instanceof ConstructorBlock || block instanceof SeismicBlock
                    || block instanceof UpgradeControllerBlock || block instanceof WorkshopLaser)) {
                otherPorts = true;
                return;
            }
            var port = EnergyStorage.SIDED.find(level, pos, face);
            if (port == null) {
                if (closed == null && level.getBlockEntity(pos) instanceof WorkshopEntity machine
                        && !machine.ports.energy(face)) closed = closedPort(pos, face);
                return;
            }
            // A cube can touch a loop with both its output and several input faces.
            Object key = port.transferIdentity();
            int roles = buffers.getOrDefault(key, 0);
            long amount = port.getAmount(), limit = port.getCapacity();
            if (!buffers.containsKey(key)) {
                stored += amount;
                capacity += limit;
            }
            if (port.supportsInsertion() && (roles & INPUT) == 0) {
                receivers++;
                room |= amount < limit;
                roles |= INPUT;
            }
            if (port.supportsExtraction() && (roles & OUTPUT) == 0) {
                sources++;
                charged |= amount > 0;
                roles |= OUTPUT;
            }
            buffers.put(key, roles);
        }

        String report(boolean partial) {
            String result = String.format(Locale.ROOT, "\nSources %d   Receivers %d   %,d / %,d JE",
                    sources, receivers, stored, capacity);
            if (closed != null) return result + "\n" + closed;
            if (otherPorts) return result + "\nLocal buffers only. Read other ports directly.";
            if (partial) return result;
            if (sources == 0) return result + "\nConnect a generator or point a cube's output at the cable.";
            if (receivers == 0 || buffers.size() == 1)
                return result + "\nConnect a machine input or another cube's input.";
            if (!charged) return result + "\nSources are empty. Check fuel or generation.";
            if (!room) return result + "\nReceivers are full.";
            return result;
        }
    }
}
