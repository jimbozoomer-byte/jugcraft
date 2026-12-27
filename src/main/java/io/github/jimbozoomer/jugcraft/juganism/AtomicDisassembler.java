package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** CORE's single-block mining settings. Chain mining is disabled in the supplied defaults. */
public final class AtomicDisassembler extends Item implements EnergyItems.Reservoir {
    enum Mode {
        NORMAL("Normal", 20), SLOW("Slow", 8), FAST("Fast", 128), OFF("Off", 0);

        final String label;
        final int speed;
        Mode(String label, int speed) { this.label = label; this.speed = speed; }

        int price() { return 10 * speed; }
        String describe() { return this == OFF ? label : label + " · " + price() + " JE per block"; }
    }
    private static final Mode[] MODES = Mode.values();
    private static final String KEY = "disassembler_mode";

    AtomicDisassembler(Properties properties) { super(properties.stacksTo(1)); }

    @Override public long baseCapacity() { return 1_000_000; }
    @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return width(stack); }
    @Override public int getBarColor(ItemStack stack) { return 0xff993e; }

    static Mode mode(ItemStack stack) {
        return MODES[Math.floorMod(EquipmentSettings.number(stack, KEY, 0), MODES.length)];
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        if (player instanceof ServerPlayer server) {
            var held = server.getItemInHand(hand);
            int next = (mode(held).ordinal() + 1) % MODES.length;
            EquipmentSettings.setNumber(held, KEY, next);
            server.sendOverlayMessage(Component.literal("Atomic Disassembler · " + MODES[next].describe()));
        }
        return InteractionResult.SUCCESS;
    }

    private static int price(Mode mode, BlockState state) {
        return state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == 0 ? mode.price() / 2 : mode.price();
    }

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
        var mode = mode(stack);
        return mode != Mode.OFF && Chargeable.energy(stack) >= price(mode, state) ? mode.speed : 1;
    }

    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        var mode = mode(stack);
        return mode != Mode.OFF && !state.is(BlockTags.INCORRECT_FOR_NETHERITE_TOOL)
                && Chargeable.energy(stack) >= price(mode, state);
    }

    @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        var mode = mode(stack);
        if (!level.isClientSide() && mode != Mode.OFF) Chargeable.drain(stack, price(mode, state));
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        stored(stack, tooltip);
        tooltip.accept(Component.literal(mode(stack).describe()));
        tooltip.accept(Component.literal("Sneak-use in air to change mining speed."));
    }
}
