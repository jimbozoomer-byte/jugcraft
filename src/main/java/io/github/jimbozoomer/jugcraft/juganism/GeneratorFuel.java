package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** JUGANISM solids and the existing industrial fluid fuels share one generator buffer.
 * Preserve paid fuel through partial ticks, full batteries and chunk reloads. */
final class GeneratorFuel extends SingleFluidStorage {
    static final int CAPACITY_MB = 16_000;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final long CAPACITY = MB * CAPACITY_MB;
    static final int BLOCK_UNITS = 9, MAX_BURN = 256;
    static final int BIO_TICKS = 200;
    static final int BIO_RATE = 350;

    enum Fuel {
        NONE("", 0, 0), ETHANOL("Bioethanol", 192, 96), BIOGAS("Biogas", 268, 64),
        CLEAN("Clean Biogas", 268, 64), HYDROGEN("Hydrogen", 200, 200), METHANE("Methane", 448, 256),
        ETHYLENE("Ethylene", 40 * 705, 705);
        boolean ramps() { return this == HYDROGEN || this == ETHYLENE; }
        final String title;
        final int energy, rate;
        Fuel(String title, int energy, int rate) {
            this.title = title;
            this.energy = energy;
            this.rate = rate;
        }
    }

    private final WorkshopEntity owner;
    private final Station station;
    private int remainder;
    private int lastRate;

    GeneratorFuel(WorkshopEntity owner, Station station) {
        this.owner = owner;
        this.station = station;
    }

    static Fuel fuel(Station station, FluidVariant variant) {
        if (variant.isBlank()) return Fuel.NONE;
        Fluid fluid = variant.getFluid();
        if (station == Station.BIO) {
            if (fluid == PetroFluids.BIOETHANOL.source()) return Fuel.ETHANOL;
            if (fluid == PetroFluids.BIOGAS.fluid()) return Fuel.BIOGAS;
            if (fluid == PetroFluids.CLEAN_BIOGAS.fluid()) return Fuel.CLEAN;
        } else if (station == Station.GAS) {
            if (fluid == PetroFluids.HYDROGEN.fluid()) return Fuel.HYDROGEN;
            if (fluid == PetroFluids.METHANE.fluid()) return Fuel.METHANE;
            if (fluid == PetroFluids.ETHYLENE.fluid()) return Fuel.ETHYLENE;
        }
        return Fuel.NONE;
    }

    Fuel current() { return fuel(station, variant); }
    int millibuckets() { return (int) (amount / MB); }

    @Override protected boolean canInsert(FluidVariant offered) { return fuel(station, offered) != Fuel.NONE; }
    @Override protected long getCapacity(FluidVariant offered) { return CAPACITY; }
    @Override protected void onFinalCommit() { owner.setChanged(); }

    static boolean accepts(Station station, ItemStack stack) {
        if (station == Station.BIO && (stack.is(Juganism.bioFuel) || stack.is(Juganism.bioFuelBlock))) return true;
        var stored = stack.get(JugcraftFluids.STORED_FLUID);
        return stored != null && stored.amount() > 0 && fuel(station, stored.variant()) != Fuel.NONE;
    }

    /** Return the same tank with any excess. Wait if the return slot is occupied. */
    boolean unload(ItemStack stack) {
        if (stack.isEmpty() || amount >= CAPACITY) return false;
        var stored = stack.get(JugcraftFluids.STORED_FLUID);
        if (stored == null || stored.amount() <= 0 || !canInsert(stored.variant())
                || (amount > 0 && !variant.equals(stored.variant()))) return false;
        // A backed-up return hopper must not allocate a replacement tank every tick.
        var output = owner.getItem(WorkshopEntity.OUTPUT);
        if (!output.isEmpty() && (!output.is(stack.getItem()) || output.getCount() >= owner.getMaxStackSize(output)))
            return true;
        long taken = Math.min(CAPACITY - amount, stored.amount());
        ItemStack tank = stack.copyWithCount(1);
        if (taken == stored.amount()) tank.remove(JugcraftFluids.STORED_FLUID);
        else tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(stored.variant(), stored.amount() - taken));
        if (!owner.fits(WorkshopEntity.OUTPUT, tank)) return true;
        stack.shrink(1);
        owner.give(WorkshopEntity.OUTPUT, tank);
        variant = stored.variant();
        amount += taken;
        owner.setChanged();
        return false;
    }

    int generate(int room) {
        if (room <= 0) return 0;
        Fuel source = current();
        int limit = lastRate;
        if (source != Fuel.NONE && amount >= MB) {
            // GENERATORS accelerates from one to 256 burn ticks as the tank fills.
            // Methane and the older liquid fuels retain their original flat rates.
            int ticks = source.ramps() ? (int) Math.ceilDiv(MAX_BURN * amount, CAPACITY) : 1;
            if (remainder == 0 || lastRate == source.rate) {
                limit = ticks * source.rate;
                int wanted = Math.min(room, limit) - remainder;
                if (wanted > 0) {
                    int count = (int) Math.min(amount / MB, Math.ceilDiv(wanted, source.energy));
                    amount -= count * MB;
                    if (amount == 0) variant = FluidVariant.blank();
                    remainder += count * source.energy;
                    lastRate = source.rate;
                }
            }
        }
        int result = Math.min(remainder, Math.min(room, limit));
        remainder -= result;
        return result;
    }

    void save(ValueOutput output) {
        writeValue(output);
        output.putInt("fuel_je", remainder);
        output.putInt("fuel_rate", lastRate);
    }

    void load(ValueInput input) {
        readValue(input);
        amount = Math.clamp(amount, 0L, CAPACITY);
        remainder = Math.clamp(input.getIntOr("fuel_je", 0), 0, Fuel.ETHYLENE.energy - 1);
        lastRate = Math.clamp(input.getIntOr("fuel_rate", 0), 0, Fuel.ETHYLENE.rate);
    }
}
