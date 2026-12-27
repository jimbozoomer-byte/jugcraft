package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

final class EnergyItems {
    private EnergyItems() {}

    /** Fixed capacities keep all JE portable through placement and crafting. */
    interface Reservoir extends Chargeable {
        @Override default boolean acceptsCapacityModules() { return false; }
        default int width(ItemStack stack) {
            return Math.clamp(Math.round(13.0 * Chargeable.energy(stack) / baseCapacity()), 0, 13);
        }
        default void stored(ItemStack stack, Consumer<Component> tooltip) {
            tooltip.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE", Chargeable.energy(stack), baseCapacity())));
        }
    }

    static final class Tablet extends Item implements Reservoir {
        Tablet(Properties properties) { super(properties.stacksTo(1)); }
        @Override public long baseCapacity() { return 1_000_000; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42E5B1; }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Use on a Heat Generator or Energy Cube to charge."));
            tooltip.accept(Component.literal("Use on a processor or sneak-use on a cube to supply JE."));
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getPlayer() == null) return InteractionResult.PASS;
            return EnergyCubeBlock.transfer(context.getLevel(), context.getClickedPos(), context.getPlayer(),
                    context.getClickedFace(), context.getItemInHand());
        }
    }

    static final class Builder extends BlockItem implements Reservoir {
        Builder(BlueprintBuilderBlock block, Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
        }
        @Override public long baseCapacity() { return BlueprintBuilderEntity.CAPACITY; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42E5B1; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Face your Survey Stake within 8 blocks at the same height."));
            tooltip.accept(Component.literal("Supply 5,000 JE per block before Energy Upgrades."));
        }
    }

    static final class Cell extends BlockItem implements Reservoir {
        private final long capacity;
        Cell(InductionBlock.Cell cell, Properties properties) {
            super(cell, properties.useBlockDescriptionPrefix().stacksTo(1));
            capacity = cell.capacity;
        }
        @Override public long baseCapacity() { return capacity; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42E5B1; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal("Install inside an Induction Matrix. Keeps its JE when mined."));
        }
    }

    static final class Cube extends BlockItem implements Reservoir {
        private final long capacity;
        Cube(EnergyCubeBlock block, Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
            capacity = block.capacity;
        }
        @Override public long baseCapacity() { return capacity; }
        @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
        @Override public int getBarWidth(ItemStack stack) { return width(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0x42E5B1; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            tooltip.accept(Component.literal(String.format(Locale.ROOT, "Gold output  %,d JE/t", ((EnergyCubeBlock) getBlock()).rate)));
            tooltip.accept(Component.literal("Empty hand opens the panel. Sneak-use to set the output face."));
            tooltip.accept(Component.literal("Keeps its charge when mined or upgraded."));
        }
    }

    static void move(ServerPlayer player, ItemStack stack, SimpleEnergyStorage buffer, boolean toItem) {
        long before = buffer.getAmount();
        if (toItem) {
            long taken = Chargeable.charge(stack, before);
            buffer.setAmount(before - taken);
        } else {
            long amount = Math.min(Chargeable.energy(stack), buffer.getCapacity() - before);
            if (amount > 0 && Chargeable.drain(stack, amount)) buffer.setAmount(before + amount);
        }
        player.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%s  %,d / %,d JE",
                stack.getHoverName().getString(), Chargeable.energy(stack), Chargeable.capacity(stack))));
    }
}
