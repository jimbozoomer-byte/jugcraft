package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

/** Read the operating values for a recipe viewer without constructing machines or ticking a world. */
public final class WorkshopOperations {
    private WorkshopOperations() {}

    public static final int PUMP_TICKS = PumpEntity.TICKS;
    public static final int PUMP_COST = PumpEntity.POWER * PUMP_TICKS;
    public static final int FILTERED_MB = PumpEntity.FILTERED_MB;
    public static final int IGNITION = FusionPlant.START;
    public static final int FUSION_PAIR = 2 * FusionPlant.YIELD;
    public static final int MAX_BLADES = SteamLayout.MAX_BLADES;
    public static final int PER_COIL = SteamLayout.PER_COIL;
    public static final int STEAM_YIELD = SteamLayout.FULL_YIELD;
    public static final int DECAY_TICKS = WasteBarrel.INTERVAL;

    public record Solid(Item item, int ticks, int rate) {}
    public record Liquid(Fluid fluid, String name, int energy, int rate, int peak) {}

    public static Item filter() { return Juganism.filterUpgrade; }

    public static List<Solid> bio() {
        return List.of(new Solid(Juganism.bioFuel, GeneratorFuel.BIO_TICKS, GeneratorFuel.BIO_RATE),
                new Solid(Juganism.bioFuelBlock, GeneratorFuel.BIO_TICKS * GeneratorFuel.BLOCK_UNITS, GeneratorFuel.BIO_RATE));
    }

    public static final int LAVA_JE = LargeGeneratorFuel.HEAT_PER_MB;
    public static final int LAVA_MAX = LargeGeneratorFuel.lavaRate(1);

    public static List<Liquid> largeGas() {
        return fuels(Station.GAS).stream().map(fuel -> new Liquid(fuel.fluid(), fuel.name(), fuel.energy(), fuel.rate(),
                LargeGeneratorFuel.gasRate(1, fuel.rate()))).toList();
    }

    public static List<Liquid> fuels(Station generator) {
        var rows = new ArrayList<Liquid>();
        for (var fluid : List.of(PetroFluids.BIOETHANOL.source(), PetroFluids.BIOGAS.fluid(),
                PetroFluids.CLEAN_BIOGAS.fluid(), PetroFluids.HYDROGEN.fluid(), PetroFluids.METHANE.fluid(),
                PetroFluids.ETHYLENE.fluid())) {
            var fuel = GeneratorFuel.fuel(generator, FluidVariant.of(fluid));
            if (fuel != GeneratorFuel.Fuel.NONE)
                rows.add(new Liquid(fluid, fuel.title, fuel.energy, fuel.rate, fuel.rate * (fuel.ramps() ? GeneratorFuel.MAX_BURN : 1)));
        }
        return List.copyOf(rows);
    }
}
