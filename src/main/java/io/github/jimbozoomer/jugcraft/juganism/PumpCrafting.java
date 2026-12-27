package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;

/** Only the central machine is a donor. Secondary pumps and the frame's tank must be empty. */
final class PumpCrafting {
    static boolean empty(ItemStack part) {
        return Chargeable.energy(part) == 0 && !part.has(JugcraftFluids.STORED_FLUID)
                && part.getOrDefault(Juganism.pumpStock, List.<StoredFluid>of()).isEmpty()
                && part.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                        .nonEmptyItemCopyStream().findAny().isEmpty();
    }

    static boolean accepts(CraftingInput grid, ItemStack result) {
        if (grid.size() != 9) return false;
        for (int i = 0; i < 9; i++) if (i != 4 && !empty(grid.getItem(i))) return false;
        var source = grid.getItem(4);
        if (result.is(Juganism.digitalPump.asItem())) {
            var contents = source.getOrDefault(Juganism.pumpStock, List.<StoredFluid>of());
            return source.is(Juganism.industrialPump.asItem()) && contents.size() <= 1
                    && (contents.isEmpty() || contents.getFirst().amount() <= PumpStock.DIGITAL);
        }
        return source.is(Juganism.pump.asItem());
    }

    static ItemStack upgrade(CraftingInput grid, ItemStack output) {
        if (!accepts(grid, output)) return ItemStack.EMPTY;
        var donor = grid.getItem(4);
        output.copyFrom(DataComponents.CUSTOM_NAME, donor);
        output.copyFrom(JugcraftTools.ENERGY, donor);
        var tank = donor.get(JugcraftFluids.STORED_FLUID);
        if (tank != null) output.set(Juganism.pumpStock, List.of(tank));
        else output.copyFrom(Juganism.pumpStock, donor);
        var parts = contents(donor);
        var target = output.is(Juganism.digitalPump.asItem()) ? Juganism.digitalPump : Juganism.industrialPump;
        for (int i = 0; i < parts.size(); i++) if (i == IndustrialPumpBlock.POWER || !target.accepts(i, parts.get(i)))
            parts.set(i, ItemStack.EMPTY);
        if (parts.stream().anyMatch(s -> !s.isEmpty()))
            output.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(parts));
        return output;
    }

    static void returnItems(CraftingInput grid, ItemStack result, NonNullList<ItemStack> rest) {
        if (!accepts(grid, result)) return;
        var target = result.is(Juganism.digitalPump.asItem()) ? Juganism.digitalPump : Juganism.industrialPump;
        var parts = contents(grid.getItem(4));
        int slot = 0;
        for (int i = 0; i < parts.size(); i++) {
            var item = parts.get(i);
            if (!item.isEmpty() && (i == IndustrialPumpBlock.POWER || !target.accepts(i, item))) {
                while (!rest.get(slot).isEmpty()) slot++;
                rest.set(slot++, item);
            }
        }
    }

    private static NonNullList<ItemStack> contents(ItemStack donor) {
        var slots = NonNullList.withSize(IndustrialPumpBlock.SLOTS, ItemStack.EMPTY);
        donor.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        return slots;
    }
}
