package io.github.jimbozoomer.jugcraft.juganism;

import java.util.function.Supplier;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Persistent vault order. Append new modules at the end. Only explicit upgrade bays are addressable. */
public enum UpgradeControllerModule {
    SPEED("Speed", 8, () -> Juganism.speedUpgrade),
    ENERGY("Energy", 8, () -> Juganism.energyUpgrade),
    CHEMICAL("Chemical", 8, () -> Juganism.chemicalUpgrade),
    FILTER("Filter", 1, () -> Juganism.filterUpgrade),
    MUFFLE("Muffling", 4, () -> Juganism.mufflingUpgrade),
    ANCHOR("Anchor", 1, () -> Juganism.anchorUpgrade),
    STONE("Stone", 1, () -> Juganism.stoneUpgrade),
    HYDRO("Hydro", 4, () -> Juganism.hydroCondenser),
    MAGMA("Magma", 4, () -> Juganism.magmaSynthesizer),
    STABILIZER("Stabilizer", 1, () -> Juganism.sourceStabilizer);

    static final UpgradeControllerModule[] ALL = values();
    public final String label;
    public final int limit;
    private final Supplier<Item> item;

    UpgradeControllerModule(String label, int limit, Supplier<Item> item) {
        this.label = label;
        this.limit = limit;
        this.item = item;
    }

    public Item item() { return item.get(); }
    boolean plain(ItemStack stack) {
        return stack.is(item()) && stack.getComponentsPatch().isEmpty();
    }

    static @Nullable UpgradeControllerModule of(ItemStack stack) {
        if (!stack.isEmpty()) for (var mod : ALL) if (mod.plain(stack)) return mod;
        return null;
    }

    static Container inventory(BlockEntity unit) {
        if (unit instanceof ConstructorEntity builder) return builder.gear;
        return unit instanceof DistributorEntity d ? d.buffer : (Container)unit;
    }

    int slot(BlockEntity unit) {
        if (unit instanceof WorkshopEntity w && !w.workshop.station.generator()) return switch (this) {
            case SPEED -> w.workshop.speedSlot();
            case ENERGY -> w.workshop.energySlot();
            case CHEMICAL -> w.workshop.station.usesChemicalUpgrades() ? w.workshop.chemicalSlot() : -1;
            default -> -1;
        };
        if (unit instanceof ForgeEntity) return switch (this) {
            case SPEED -> EngineeringForge.SPEED;
            case ENERGY -> EngineeringForge.ECONOMY;
            case MUFFLE -> EngineeringForge.MUFFLER;
            default -> -1;
        };
        if (unit instanceof IndustrialPumpEntity pump) return switch (this) {
            case SPEED -> IndustrialPumpBlock.SPEED;
            case ENERGY -> IndustrialPumpBlock.ECONOMY;
            case MUFFLE -> IndustrialPumpBlock.MUFFLER;
            case ANCHOR -> IndustrialPumpBlock.ANCHOR;
            case FILTER -> pump.machine.digital ? -1 : IndustrialPumpBlock.FILTER;
            case STABILIZER -> pump.machine.digital ? -1 : IndustrialPumpBlock.STABILIZER;
            default -> -1;
        };
        if (unit instanceof PetrogenicEntity stone) return switch (this) {
            case SPEED -> PetrogenicBlock.SPEED;
            case ENERGY -> PetrogenicBlock.ECONOMY;
            case MUFFLE -> PetrogenicBlock.MUFFLER;
            case HYDRO -> stone.machine.plant ? PetrogenicBlock.HYDRO : -1;
            case MAGMA -> stone.machine.plant ? PetrogenicBlock.MAGMA : -1;
            case ANCHOR -> stone.machine.plant ? PetrogenicBlock.ANCHOR : -1;
            default -> -1;
        };
        if (unit instanceof DigitalMinerEntity miner) return switch (this) {
            case STONE -> DigitalMinerEntity.STONE;
            case ANCHOR -> DigitalMinerEntity.ANCHOR;
            case SPEED -> miner.quantum != null ? QuantumMining.SPEED : -1;
            case ENERGY -> miner.quantum != null ? QuantumMining.ECONOMY : -1;
            default -> -1;
        };
        if (unit instanceof ConstructorEntity) return switch (this) {
            case SPEED -> 1;
            case ENERGY -> 2;
            case MUFFLE -> 3;
            default -> -1;
        };
        if (unit instanceof DistributorEntity) return this == SPEED ? DistributorEntity.SLOTS : -1;
        if (unit instanceof GasProcessEntity || unit instanceof PumpEntity || unit instanceof LiquifierEntity
                || unit instanceof SlurryEntity || unit instanceof SeparatorEntity || unit instanceof PlenisherEntity
                || unit instanceof FormulaEntity) return switch (this) {
            case SPEED -> 0;
            case ENERGY -> unit.getBlockState().getBlock() instanceof GasProcessBlock gas && gas.solar ? -1 : 1;
            case FILTER -> unit instanceof PumpEntity ? 2 : -1;
            default -> -1;
        };
        return -1;
    }
}
