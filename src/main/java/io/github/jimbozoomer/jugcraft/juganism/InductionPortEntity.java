package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** An induction matrix owns no second copy of the charge. Ports share a rate limit and use the cells' transactions. */
public final class InductionPortEntity extends BlockEntity {
    private static final Map<ServerLevel, Long> VERSIONS = new WeakHashMap<>();
    private @Nullable Matrix matrix;
    private long retryAt, checkedVersion = -1;
    private long lastTick = -1, lastIn, lastOut;
    private String fault = "Put ports in the flat walls of a complete matrix.";
    private List<Direction> outside = List.of();

    InductionPortEntity(BlockPos pos, BlockState state) { super(Juganism.inductionPortType, pos, state); }
    static void invalidate(ServerLevel server) { VERSIONS.merge(server, 1L, Long::sum); }
    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) invalidate(server);
        matrix = null;
        super.setRemoved();
    }

    private boolean exporting() { return getBlockState().getValue(LIT); }
    public final EnergyStorage storage = new EnergyStorage() {
        @Override public Object transferIdentity() {
            var bus = resolve();
            return bus == null ? this : bus;
        }
        @Override public boolean supportsInsertion() { return !exporting(); }
        @Override public boolean supportsExtraction() { return exporting(); }
        @Override public long insert(long amount, TransactionContext tx) {
            var bus = exporting() ? null : resolve();
            return bus == null ? 0 : bus.move(true, amount, tx);
        }
        @Override public long extract(long amount, TransactionContext tx) {
            var bus = exporting() ? resolve() : null;
            return bus == null ? 0 : bus.move(false, amount, tx);
        }
        @Override public long getAmount() {
            var bus = resolve();
            return bus == null ? 0 : bus.amount;
        }
        @Override public long getCapacity() {
            var bus = resolve();
            return bus == null ? 0 : bus.capacity;
        }
    };

    void push(ServerLevel server) {
        var bus = resolve();
        if (bus == null || bus.amount == 0 || bus.remaining(false) == 0) return;
        EnergyNetworks.pushToNeighbors(server, worldPosition, storage, bus.remaining(false), outside);
    }
    public long rate() {
        var bus = resolve();
        return bus == null ? 0 : bus.rate;
    }
    Component describe() {
        var bus = resolve();
        if (bus == null) return Component.literal(fault);
        return Component.literal(String.format(Locale.ROOT, "%s   %,d / %,d JE   %,d JE/t",
                exporting() ? "Output" : "Input", bus.amount, bus.capacity, bus.rate));
    }

    private @Nullable Matrix resolve() {
        if (isRemoved() || !(level instanceof ServerLevel server)
                || !JugcraftConfig.isFeatureEnabled("machines") || !JugcraftConfig.isFeatureEnabled("lithium")) return null;
        long version = VERSIONS.getOrDefault(server, 0L);
        long now = server.getGameTime();
        if (checkedVersion != version || now >= retryAt) {
            // A missing frame can be repaired within the same tick. Retain its used budget
            // even when this lookup fails, without keeping references to the detached cells.
            if (matrix != null && matrix.tick == now) {
                lastTick = now;
                lastIn = matrix.in;
                lastOut = matrix.out;
            }
            checkedVersion = version;
            retryAt = now + 20;
            matrix = null;
            if (!form(server, version, now)) return null;
        }
        var bus = matrix;
        if (bus != null && (!server.hasChunksAt(bus.box.min(), bus.box.max())
                || !ClaimTransfers.allowed(server, worldPosition, bus.box.min()))) {
            matrix = null;
            fault = "Check land boundaries and loaded chunks.";
            retryAt = now + 20;
            return null;
        }
        return bus;
    }

    private boolean reject(String reason) { fault = reason; return false; }

    private boolean form(ServerLevel server, long version, long now) {
        var shell = WorkshopShell.find(server, worldPosition, block -> block == Juganism.inductionCasing
                || block == Juganism.inductionPort || block == Juganism.structuralGlass);
        if (shell == null) return reject("Use 3 to 18 blocks per side. Put ports on flat walls.");
        var cells = new ArrayList<InductionCellEntity>();
        var ports = new ArrayList<InductionPortEntity>();
        long capacity = 0, amount = 0, rate = 0;
        for (var p : BlockPos.betweenClosed(shell.min(), shell.max())) {
            var state = server.getBlockState(p);
            int edges = shell.edges(p);
            if (edges == 0 && state.isAir()) continue;
            if (!ClaimTransfers.allowed(server, worldPosition, p)) return reject("Keep the matrix within one land owner.");
            if (edges == 0) {
                if (state.getBlock() instanceof InductionBlock.Provider provider) {
                    rate += provider.rate;
                } else if (state.getBlock() instanceof InductionBlock.Cell
                        && server.getBlockEntity(p) instanceof InductionCellEntity cell && !cell.isRemoved()) {
                    cells.add(cell);
                    capacity += cell.energy.getCapacity();
                    amount += cell.stored();
                } else return reject("Only cells and providers go inside.");
            } else if (!state.is(Juganism.inductionCasing)) {
                if (edges > 1) return reject("Keep casing on all edges and corners.");
                if (state.is(Juganism.structuralGlass)) continue;
                if (!state.is(Juganism.inductionPort) || !(server.getBlockEntity(p) instanceof InductionPortEntity port))
                    return reject("Finish the shell with casing, glass or ports.");
                ports.add(port);
            }
        }
        if (cells.isEmpty() || rate == 0) return reject("Enclose at least one Induction Cell and one Provider.");
        var bus = new Matrix(server, shell, cells, capacity, amount, rate);
        for (var port : ports) {
            if (port.matrix != null && port.matrix.tick == now) {
                bus.in = Math.max(bus.in, port.matrix.in);
                bus.out = Math.max(bus.out, port.matrix.out);
            }
            if (port.lastTick == now) {
                bus.in = Math.max(bus.in, port.lastIn);
                bus.out = Math.max(bus.out, port.lastOut);
            }
            port.matrix = bus;
            port.checkedVersion = version;
            port.retryAt = now + 100;
            port.outside = List.of(shell.outside(port.worldPosition));
        }
        return true;
    }

    private record Balance(long tick, long in, long out, long amount, int fillCell, int drawCell) {}

    private static final class Matrix extends SnapshotParticipant<Balance> {
        private final ServerLevel server;
        private final WorkshopShell box;
        private final List<InductionCellEntity> cells;
        private final long capacity, rate;
        private long tick, in, out, amount;
        private int fillCell, drawCell;

        Matrix(ServerLevel server, WorkshopShell box, List<InductionCellEntity> cells, long capacity, long amount, long rate) {
            this.server = server;
            this.box = box;
            this.cells = cells;
            this.capacity = capacity;
            this.rate = rate;
            this.amount = amount;
            tick = server.getGameTime();
        }

        long remaining(boolean insert) {
            return tick == server.getGameTime() ? Math.max(0, rate - (insert ? in : out)) : rate;
        }

        long move(boolean insert, long requested, TransactionContext tx) {
            long limit = Math.min(Math.min(requested, remaining(insert)), insert ? capacity - amount : amount);
            if (limit <= 0) return 0;
            updateSnapshots(tx);
            if (tick != server.getGameTime()) {
                tick = server.getGameTime();
                in = out = 0;
            }
            // Start at the last partially used cell. A full bank needs no per-cell work.
            int index = insert ? fillCell : drawCell;
            long moved = 0;
            for (int i = 0; i < cells.size(); i++) {
                var energy = cells.get(index).energy;
                moved += insert ? energy.insert(limit - moved, tx) : energy.extract(limit - moved, tx);
                if (moved == limit) break;
                if (++index >= cells.size()) index = 0;
            }
            if (insert) {
                in += moved;
                amount += moved;
                fillCell = index;
            } else {
                out += moved;
                amount -= moved;
                drawCell = index;
            }
            return moved;
        }

        @Override protected Balance createSnapshot() { return new Balance(tick, in, out, amount, fillCell, drawCell); }
        @Override protected void readSnapshot(Balance prior) {
            tick = prior.tick;
            in = prior.in;
            out = prior.out;
            amount = prior.amount;
            fillCell = prior.fillCell;
            drawCell = prior.drawCell;
        }
    }
}
