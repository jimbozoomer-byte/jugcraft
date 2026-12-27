package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class EnergyCubeEntity extends BlockEntity {
    private final EnergyCubeBlock cube;
    private final SimpleEnergyStorage energy;
    private final Port input = new Port(false);
    private final Port output = new Port(true);
    private List<Direction> direction;
    private int lastSignal;

    EnergyCubeEntity(BlockPos pos, BlockState state) {
        super(Juganism.cubeType, pos, state);
        cube = (EnergyCubeBlock) state.getBlock();
        energy = new SimpleEnergyStorage(cube.capacity, cube.rate, cube.rate, this::changed);
        direction = List.of(state.getValue(FACING));
    }

    public SimpleEnergyStorage energy() { return energy; }
    int signal() {
        return energy.getAmount() == 0 ? 0 : 1 + (int) (14L * energy.getAmount() / cube.capacity);
    }

    void changed() {
        if (level == null) return;
        level.blockEntityChanged(worldPosition);
        int now = signal();
        if (now != lastSignal) {
            lastSignal = now;
            level.updateNeighbourForOutputSignal(worldPosition, cube);
        }
    }

    int received(long tick) { return input.lastTick(tick); }
    int delivered(long tick) { return output.lastTick(tick); }

    EnergyStorage port(Direction side) {
        return side == getBlockState().getValue(FACING) ? output : input;
    }

    void tick(ServerLevel server, BlockState state) {
        if (energy.getAmount() == 0 || !JugcraftConfig.isFeatureEnabled("machines")) return;
        if (direction.getFirst() != state.getValue(FACING)) direction = List.of(state.getValue(FACING));
        EnergyNetworks.pushToNeighbors(server, worldPosition, output, cube.rate, direction);
    }

    /** A wraparound cable must never see its source as a second battery. */
    private record Flow(long tick, int used, int previous) {}

    // The meter and the rate limit share a ledger. All five inputs share the same
    // Port. A simulated insertion or cancelled nested transfer costs no bandwidth.
    private final class Port extends SnapshotParticipant<Flow> implements EnergyStorage {
        private long tick = Long.MIN_VALUE;
        private int used, previous;

        int lastTick(long now) {
            return now == tick ? previous : now - 1 == tick ? used : 0;
        }

        private long transfer(long requested, TransactionContext transaction) {
            if (requested <= 0 || !(level instanceof ServerLevel world) || isRemoved()) return 0;
            long now = world.getGameTime();
            long limit = Math.min(requested, cube.rate - (now == tick ? used : 0));
            if (limit <= 0) return 0;
            long amount = exporting ? energy.extract(limit, transaction) : energy.insert(limit, transaction);
            if (amount > 0) {
                updateSnapshots(transaction);
                if (now != tick) {
                    previous = lastTick(now);
                    used = 0;
                    tick = now;
                }
                used += (int) amount;
            }
            return amount;
        }

        @Override protected Flow createSnapshot() { return new Flow(tick, used, previous); }
        @Override protected void readSnapshot(Flow snapshot) {
            tick = snapshot.tick();
            used = snapshot.used();
            previous = snapshot.previous();
        }

        private final boolean exporting;
        private Port(boolean exporting) { this.exporting = exporting; }
        @Override public Object transferIdentity() { return energy; }
        @Override public boolean supportsInsertion() { return !exporting; }
        @Override public boolean supportsExtraction() { return exporting; }
        @Override public long insert(long amount, TransactionContext transaction) {
            return exporting ? 0 : transfer(amount, transaction);
        }
        @Override public long extract(long amount, TransactionContext transaction) {
            return exporting ? transfer(amount, transaction) : 0;
        }
        @Override public long getAmount() { return energy.getAmount(); }
        @Override public long getCapacity() { return energy.getCapacity(); }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("je", energy.getAmount());
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.setAmount(input.getLongOr("je", 0));
        lastSignal = signal();
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (energy.getAmount() > 0) components.set(JugcraftTools.ENERGY, energy.getAmount());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy.setAmount(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        lastSignal = signal();
    }
}
