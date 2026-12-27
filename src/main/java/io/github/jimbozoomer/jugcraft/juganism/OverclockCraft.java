package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;

/** An installed battery belongs to its own grid square. Do not duplicate it on the output. */
final class OverclockCraft {
    private OverclockCraft() {}

    static ItemStack upgrade(CraftingInput input, ItemStack result) {
        if (!(Block.byItem(result.getItem()) instanceof OverclockBlock target) || input.size() != 9) return ItemStack.EMPTY;
        long total = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack part = input.getItem(i);
            boolean clock = Block.byItem(part.getItem()) instanceof OverclockBlock;
            if (!clock && (i != 4 || target.tier.zone())) {
                if (!part.getComponentsPatch().isEmpty()) return ItemStack.EMPTY;
                continue;
            }
            if (!part.getComponentsPatch().forget(key -> key == JugcraftTools.ENERGY
                    || key == DataComponents.CUSTOM_NAME && !target.tier.zone()
                    || clock && (key == Juganism.clockSettings || key == DataComponents.CONTAINER)).isEmpty())
                return ItemStack.EMPTY;
            if (clock && part.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .nonEmptyItemCopyStream().limit(2).count() > 1) return ItemStack.EMPTY;
            long je = part.getOrDefault(JugcraftTools.ENERGY, 0L);
            if (je < 0 || je > target.tier.capacity - total) return ItemStack.EMPTY;
            total += je;
            if (i == 4) {
                result.copyFrom(DataComponents.CUSTOM_NAME, part);
                var panel = part.get(Juganism.clockSettings);
                if (panel != null) result.set(Juganism.clockSettings, new OverclockEntity.Settings(
                        target.tier.initial(), panel.mask(), panel.redstone(), 16, -16, 16, false, java.util.List.of()));
            }
        }
        if (total > 0) result.set(JugcraftTools.ENERGY, total);
        return result;
    }

    static void returnItems(CraftingInput input, NonNullList<ItemStack> rest) {
        for (int i = 0; i < input.size(); i++) {
            var part = input.getItem(i);
            if (Block.byItem(part.getItem()) instanceof OverclockBlock) {
                var contents = part.get(DataComponents.CONTAINER);
                if (contents != null) rest.set(i, contents.copyOne());
            }
        }
    }
}
