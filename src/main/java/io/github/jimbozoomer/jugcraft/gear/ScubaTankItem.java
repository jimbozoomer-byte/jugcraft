package io.github.jimbozoomer.jugcraft.gear;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;

/**
 * The scuba tank (batch 27, docs/features/gear-and-plastic.md), worn in the chest slot with the scuba mask on. It holds
 * {@link #CAPACITY} mB of oxygen, filled by using it on anything that holds oxygen (a tank, a gas holder, a machine's
 * output). Under water it keeps the wearer's air full for {@link #OXYGEN_PER_TICK} mB a tick: 24,000 mB is 20 minutes.
 */
public class ScubaTankItem extends Item {
	public static final int CAPACITY = 24_000;
	public static final int OXYGEN_PER_TICK = 1;
	private static final int BAR_COLOR = 0xFF78B4E0;

	public ScubaTankItem(Properties properties) {
		super(properties);
	}

	public static int oxygen(ItemStack stack) {
		return stack.getOrDefault(JugcraftGear.OXYGEN, 0);
	}

	public static void setOxygen(ItemStack stack, int amount) {
		stack.set(JugcraftGear.OXYGEN, Math.max(0, Math.min(CAPACITY, amount)));
	}

	/** Fills from the oxygen in whatever was clicked, in whole millibuckets. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		return io.github.jimbozoomer.jugcraft.juganism.WorkshopGear.refill(context, true);
	}

	/** Worn with the mask, eyes under water and short of air: top the air up from the tank. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.CHEST || !(entity instanceof LivingEntity wearer)
				|| !wearer.getItemBySlot(EquipmentSlot.HEAD).is(JugcraftGear.SCUBA_MASK)
				|| !wearer.isEyeInFluid(FluidTags.WATER) || wearer.getAirSupply() >= wearer.getMaxAirSupply()) {
			return;
		}
		int stored = oxygen(stack);
		if (stored >= OXYGEN_PER_TICK) {
			setOxygen(stack, stored - OXYGEN_PER_TICK);
			wearer.setAirSupply(wearer.getMaxAirSupply());
		}
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13.0F * oxygen(stack) / CAPACITY);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip,
			TooltipFlag flag) {
		tooltip.accept(Component.translatable("tooltip.jugcraft.oxygen", String.format("%,d", oxygen(stack)),
				String.format("%,d", CAPACITY)).withStyle(ChatFormatting.AQUA));
		tooltip.accept(Component.translatable("tooltip.jugcraft.scuba_tank").withStyle(ChatFormatting.GRAY));
	}
}
