package io.github.jimbozoomer.jugcraft.juganism;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/** Pipes can cache a port longer than its structure exists. Resolve the elected reservoir on every transfer. */
final class PlantPort implements SingleSlotStorage<FluidVariant> {
    private final BooleanSupplier input;
    private final Supplier<? extends @Nullable SingleFluidStorage> target;

    PlantPort(BooleanSupplier input, Supplier<? extends @Nullable SingleFluidStorage> target) {
        this.input = input;
        this.target = target;
    }
    @Override public boolean supportsInsertion() { return input.getAsBoolean(); }
    @Override public long insert(FluidVariant resource, long max, TransactionContext tx) {
        if (!supportsInsertion()) return 0;
        var tank = target.get();
        return tank == null ? 0 : tank.insert(resource, max, tx);
    }
    @Override public long extract(FluidVariant resource, long max, TransactionContext tx) {
        var tank = target.get();
        return tank == null ? 0 : tank.extract(resource, max, tx);
    }
    @Override public FluidVariant getResource() {
        var tank = target.get();
        return tank == null ? FluidVariant.blank() : tank.variant;
    }
    @Override public long getAmount() {
        var tank = target.get();
        return tank == null ? 0 : tank.amount;
    }
    @Override public long getCapacity() {
        var tank = target.get();
        return tank == null ? 0 : tank.getCapacity();
    }
    @Override public boolean isResourceBlank() { return getAmount() == 0; }
}
