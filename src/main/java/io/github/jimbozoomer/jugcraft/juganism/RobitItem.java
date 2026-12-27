package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

/** Deploying from an empty shell always establishes a new home at the clicked pad. */
final class RobitItem extends Item implements EnergyItems.Reservoir {
    RobitItem(Properties properties) { super(properties.stacksTo(1)); }
    @Override public long baseCapacity() { return RobitEntity.CAPACITY; }
    @Override public boolean isBarVisible(ItemStack stack) { return Chargeable.energy(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return width(stack); }
    @Override public int getBarColor(ItemStack stack) { return 0x52dfce; }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE", Chargeable.energy(stack), baseCapacity())));
        var skin = RobitSkin.read(stack);
        if (skin != RobitSkin.ROBIT) lines.accept(skin.label());
        lines.accept(Component.literal("Use on a Chargepad to set Robit's home."));
        lines.accept(Component.literal("Sneak-use an empty Robit to pack it up."));
        if (Chargeable.energy(stack) > 0)
            lines.accept(Component.literal("Sneak-use on an Energy Cube to drain before crafting."));
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        if (!ChargepadBlock.isPad(level.getBlockState(pos))) {
            if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown())
                return EnergyCubeBlock.transfer(level, pos, ctx.getPlayer(), ctx.getClickedFace(), ctx.getItemInHand());
            return InteractionResult.PASS;
        }
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ItemStack stack = ctx.getItemInHand();
        if (!Juganism.canModify(player, level, pos, ctx.getClickedFace(), stack)) return InteractionResult.FAIL;
        var bot = RobitEntity.TYPE.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (bot == null) return InteractionResult.FAIL;
        bot.install(player, pos, Chargeable.energy(stack));
        var bounds = bot.getBoundingBox();
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noCollision(bot, bounds)
                || !level.getEntitiesOfClass(LivingEntity.class, bounds, LivingEntity::isAlive).isEmpty()) {
            player.sendOverlayMessage(Component.literal("Leave the Chargepad clear for Robit."));
            return InteractionResult.FAIL;
        }
        if (!bot.paint(player, RobitSkin.read(stack))) {
            player.sendOverlayMessage(Component.literal("Have an Allay bring you an item to unlock this costume."));
            return InteractionResult.FAIL;
        }
        if (stack.has(DataComponents.CUSTOM_NAME)) bot.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        if (!level.addFreshEntity(bot)) return InteractionResult.FAIL;
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
