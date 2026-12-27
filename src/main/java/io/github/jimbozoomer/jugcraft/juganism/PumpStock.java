package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/** The first tank is the selected outlet. All tanks share one capacity, measured in Fabric droplets. */
final class PumpStock {
    static final long MB = FluidNetworks.DROPLETS_PER_MB, DIGITAL = 1_000_000 * MB;
    static final Codec<List<StoredFluid>> CODEC = StoredFluid.CODEC.listOf(0, 8);
    private final ArrayList<Drum> tanks = new ArrayList<>();
    private final Runnable changed;
    final long capacity;
    final int limit;

    PumpStock(boolean digital, Runnable changed) {
        this.changed = changed;
        limit = digital ? 8 : 1;
        capacity = digital ? DIGITAL : 2_000_000 * MB;
    }

    private final class Drum extends SingleFluidStorage {
        @Override protected long getCapacity(FluidVariant variant) { return capacity; }
        @Override public boolean supportsInsertion() { return false; }
        @Override protected boolean canInsert(FluidVariant resource) { return false; }
        @Override protected boolean canExtract(FluidVariant resource) { return selected() == this; }
        @Override protected void onFinalCommit() {
            if (amount == 0) tanks.remove(this);
            changed.run();
        }
    }

    long room() {
        long left = capacity;
        for (int i = 0; i < tanks.size(); i++) left -= tanks.get(i).amount;
        return left;
    }
    @Nullable SingleFluidStorage selected() { return tank(0); }
    @Nullable SingleFluidStorage tank(int i) { return i >= 0 && i < tanks.size() ? tanks.get(i) : null; }
    boolean select(int i) {
        if (tank(i) == null) return false;
        if (i > 0) tanks.addFirst(tanks.remove(i));
        return true;
    }
    boolean fits(Fluid fluid) {
        if (tanks.size() < limit) return true;
        for (int i = 0; i < tanks.size(); i++) if (tanks.get(i).variant.getFluid() == fluid) return true;
        return false;
    }
    void add(Fluid fluid, long amount) {
        for (int i = 0; i < tanks.size(); i++) if (tanks.get(i).variant.getFluid() == fluid) {
            tanks.get(i).amount += amount;
            return;
        }
        var tank = new Drum();
        tank.variant = FluidVariant.of(fluid);
        tank.amount = amount;
        tanks.add(tank);
    }
    List<StoredFluid> save() {
        return tanks.stream().map(StoredFluid::of).toList();
    }
    void restore(List<StoredFluid> entries) {
        tanks.clear();
        for (var entry : entries) {
            var type = entry.variant().getFluid();
            if (!entry.variant().isBlank() && entry.amount() > 0 && fits(type) && room() > 0)
                add(type, Math.min(room(), entry.amount()));
        }
    }
}
