package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/** Right-click a mushroom to rake a 10 by 10 patch, following the ground one block up or down. */
public final class MushroomRakeItem extends Item {
	public static final TagKey<Block> MUSHROOMS = TagKey.create(Registries.BLOCK, Jugcraft.id("rakeable_mushrooms"));

	public MushroomRakeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		BlockPos center = context.getClickedPos();
		if (context.getHand() != InteractionHand.MAIN_HAND || !context.getLevel().getBlockState(center).is(MUSHROOMS)) {
			return InteractionResult.PASS;
		}
		if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
		if (!(context.getPlayer() instanceof ServerPlayer player) || !player.mayBuild() || player.isSpectator()) {
			return InteractionResult.FAIL;
		}
		var level = player.level();
		if (!Authority.mayChange(level, player, center)) return InteractionResult.FAIL;
		boolean harvested = false;
		for (BlockPos at : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(5, 1, 5))) {
			if (level.hasChunkAt(at) && level.getBlockState(at).is(MUSHROOMS) && Authority.mayChange(level, player, at)) {
				harvested |= player.gameMode.destroyBlock(at.immutable());
			}
		}
		if (!harvested) return InteractionResult.PASS;
		context.getItemInHand().hurtAndBreak(1, player, context.getHand());
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, tooltip, flag);
		tooltip.accept(Component.translatable("item.jugcraft.mushroom_rake.hint").withStyle(ChatFormatting.GRAY));
	}
}
