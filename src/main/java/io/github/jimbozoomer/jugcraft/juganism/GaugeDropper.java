package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

/** One portable gas or liquid, measured in droplets to preserve even fractional machine leftovers. */
public final class GaugeDropper extends Item {
    private static final long CAPACITY = 16_000L * FluidNetworks.DROPLETS_PER_MB;

    GaugeDropper(Properties properties) { super(properties.stacksTo(1)); }

    static boolean move(ItemStack tool, Storage<FluidVariant> port, boolean fillTool) {
        if (!(tool.getItem() instanceof GaugeDropper) || tool.getCount() != 1) return false;
        var old = tool.get(JugcraftFluids.STORED_FLUID);
        long held = old == null ? 0 : old.amount();
        if (old != null && (held < 1 || held > CAPACITY || old.variant().isBlank())) return false;
        FluidVariant fluid = old == null ? FluidVariant.blank() : old.variant();
        long updated;
        try (var tx = Transaction.openOuter()) {
            if (fillTool) {
                if (held >= CAPACITY) return false;
                if (old == null) {
                    for (var view : port.nonEmptyViews()) {
                        if (!view.isResourceBlank()) { fluid = view.getResource(); break; }
                    }
                }
                if (fluid.isBlank()) return false;
                long moved = port.extract(fluid, CAPACITY - held, tx);
                if (moved <= 0 || moved > CAPACITY - held) return false;
                updated = held + moved;
            } else {
                if (old == null) return false;
                long moved = port.insert(fluid, held, tx);
                if (moved <= 0 || moved > held) return false;
                updated = held - moved;
            }
            tx.commit();
        }
        if (updated == 0) tool.remove(JugcraftFluids.STORED_FLUID);
        else tool.set(JugcraftFluids.STORED_FLUID, new StoredFluid(fluid, updated));
        return true;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player)) return InteractionResult.SUCCESS;
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var face = context.getClickedFace();
        var stack = context.getItemInHand();
        if (!Juganism.canModify(player, level, pos, face, stack)) return InteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity block
                && (!block.canOpen(player) || !block.stillValid(player))) return InteractionResult.FAIL;
        var port = FluidStorage.SIDED.find(level, pos, face);
        if (port == null) return InteractionResult.PASS;
        boolean draw = !stack.has(JugcraftFluids.STORED_FLUID);
        if (!move(stack, port, draw)) player.sendOverlayMessage(Component.literal("Check fluid, port and space."));
        else player.sendOverlayMessage(stack.has(JugcraftFluids.STORED_FLUID)
                ? stack.get(JugcraftFluids.STORED_FLUID).describe() : Component.literal("Dropper empty"));
        return InteractionResult.SUCCESS;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return stack.has(JugcraftFluids.STORED_FLUID); }
    @Override public int getBarWidth(ItemStack stack) {
        var fluid = stack.get(JugcraftFluids.STORED_FLUID);
        return fluid == null ? 0 : Math.clamp(Math.round(13.0 * fluid.amount() / CAPACITY), 1, 13);
    }
    @Override public int getBarColor(ItemStack stack) { return 0x5fd2ed; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        var fluid = stack.get(JugcraftFluids.STORED_FLUID);
        tooltip.accept(fluid == null ? Component.literal("Empty   16,000 mB") : fluid.describe());
        tooltip.accept(Component.literal("On a machine gauge, left-click to draw or right-click to fill."));
        tooltip.accept(Component.literal("Sneak-use a port to draw when empty or fill when loaded."));
    }
}
