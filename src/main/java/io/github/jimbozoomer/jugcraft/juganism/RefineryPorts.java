package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import java.util.Collections;
import java.util.Iterator;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryBlock.Part.*;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryBlock.Mode;

/** A retained Fabric handle cannot become a remote inlet after a port is replaced or reconfigured. */
final class RefineryPorts {
    private final RefineryEntity unit;
    private record Snapshot(long[] tanks, ItemStack[] ore) {}
    private final class Intake extends SnapshotParticipant<Snapshot> {
        void capture(TransactionContext tx) { updateSnapshots(tx); }
        @Override protected Snapshot createSnapshot() {
            var ore = new ItemStack[9];
            for (int i = 0; i < 9; i++) ore[i] = unit.ore.getItem(i).copy();
            return new Snapshot(unit.tanks.clone(), ore);
        }
        @Override protected void readSnapshot(Snapshot snapshot) {
            for (int i = 0; i < 9; i++) unit.ore.getItems().set(i, snapshot.ore[i]);
            System.arraycopy(snapshot.tanks, 0, unit.tanks, 0, 4);
        }
        @Override protected void onFinalCommit() { unit.wake(); }
    }
    private final Intake intake = new Intake();

    RefineryPorts(RefineryEntity unit) { this.unit = unit; }

    private static @Nullable RefineryEntity resolve(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel world) || !world.hasChunkAt(pos)) return null;
        var entity = RefineryLayout.at(world, pos);
        if (entity == null || !entity.ready(world) || !ClaimTransfers.allowed(world, pos, entity.getBlockPos())
                || entity.owner != null && !LandRegistry.mayBuildFor(entity.owner, world, pos)) return null;
        return entity;
    }

    private static @Nullable Mode mode(Level world, BlockPos pos, RefineryEntity unit) {
        var state = world.getBlockState(pos);
        if (!state.is(INPUT_PORT.block())) return null;
        return unit.layout.ends.contains(pos) ? Mode.ITEMS : state.getValue(RefineryBlock.MODE);
    }

    private abstract static class Inlet<T> implements Storage<T> {
        @Override public boolean supportsExtraction() { return false; }
        @Override public long extract(T type, long max, TransactionContext tx) { return 0; }
        @Override public Iterator<StorageView<T>> iterator() { return Collections.emptyIterator(); }
    }

    static @Nullable Storage<ItemVariant> items(Level world, BlockPos port) {
        var pos = port.immutable();
        var unit = resolve(world, pos);
        if (unit == null || mode(world, pos, unit) != Mode.ITEMS) return null;
        return new Inlet<>() {
            @Override public long insert(ItemVariant key, long max, TransactionContext tx) {
                if (max <= 0 || key.isBlank() || resolve(world, pos) != unit || mode(world, pos, unit) != Mode.ITEMS)
                    return 0;
                var sample = key.toStack();
                if (!RefineryRecipes.accepts(sample)) return 0;
                int moved = 0;
                for (int pass = 0; pass < 2 && moved < max; pass++) {
                    for (int i = 0; i < 9 && moved < max; i++) {
                        var stack = unit.ore.getItem(i);
                        if (pass == 0 ? stack.isEmpty() || !key.matches(stack) : !stack.isEmpty()) continue;
                        int n = (int)Math.min(max - moved, sample.getMaxStackSize() - stack.getCount());
                        if (n <= 0) continue;
                        unit.ports.intake.capture(tx);
                        unit.ore.getItems().set(i, sample.copyWithCount(stack.getCount() + n));
                        moved += n;
                    }
                }
                return moved;
            }
        };
    }

    static @Nullable Storage<FluidVariant> fluids(Level world, BlockPos port) {
        var pos = port.immutable();
        var unit = resolve(world, pos);
        if (unit == null) return null;
        var type = mode(world, pos, unit);
        if (type != Mode.FLUIDS && type != Mode.GASES) return null;
        return new Inlet<>() {
            @Override public long insert(FluidVariant key, long max, TransactionContext tx) {
                if (max <= 0 || key.isBlank() || resolve(world, pos) != unit || mode(world, pos, unit) != type)
                    return 0;
                int i = key.equals(FluidVariant.of(Fluids.WATER)) ? 3
                        : key.equals(FluidVariant.of(PetroFluids.OXYGEN.fluid())) ? 0
                        : key.equals(FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid())) ? 1
                        : key.equals(FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid())) ? 2 : -1;
                if (i < 0 || (i == 3) != (type == Mode.FLUIDS)) return 0;
                long moved = Math.min(max, RefineryEntity.capacity(i) * RefineryEntity.MB - unit.tanks[i]);
                if (moved <= 0) return 0;
                unit.ports.intake.capture(tx);
                unit.tanks[i] += moved;
                return moved;
            }
        };
    }

    static @Nullable EnergyStorage energy(Level world, BlockPos port) {
        var pos = port.immutable();
        var unit = resolve(world, pos);
        if (unit == null || !world.getBlockState(pos).is(ENERGY_PORT.block())) return null;
        return new EnergyStorage() {
            @Override public Object transferIdentity() { return unit.energy; }
            @Override public boolean supportsInsertion() { return true; }
            @Override public boolean supportsExtraction() { return false; }
            @Override public long extract(long max, TransactionContext tx) { return 0; }
            @Override public long insert(long max, TransactionContext tx) {
                if (max <= 0 || resolve(world, pos) != unit || !world.getBlockState(pos).is(ENERGY_PORT.block())) return 0;
                return unit.energy.insert(max, tx);
            }
            @Override public long getAmount() { return unit.energy.getAmount(); }
            @Override public long getCapacity() { return unit.energy.getCapacity(); }
        };
    }
}
