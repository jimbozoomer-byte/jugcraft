package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

final class MekaBow extends MekaWeapons.Device {
    private static final int HOLD = 72_000;
    MekaBow(Properties props) { super(props); }

    @Override boolean accepts(Upgrade unit) {
        return switch (unit) {
            case ENERGY_ARROWS, DRAW_SPEED, AUTO_FIRE, GRAVITY_DAMPENER, ARROW_VELOCITY -> true;
            default -> super.accepts(unit);
        };
    }

    @Override String controls(ItemStack stack) {
        String arrow = ENERGY_ARROWS.count(stack) > 0 ? "energy arrows" : "carried arrows";
        return (AUTO_FIRE.count(stack) > 0 ? "Hold for " : "Draw and release ") + arrow
                + " (" + MekaWeapons.drawTicks(stack) + " ticks).";
    }

    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BOW; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return HOLD; }

    private static ItemStack ammo(Player player) {
        // Respect offhand priority, including tipped arrows. Ask the arrow item to construct its own projectile.
        if (player.getOffhandItem().getItem() instanceof ArrowItem) return player.getOffhandItem();
        var inventory = player.getInventory();
        for (int index = 0; index < 36; index++) {
            ItemStack candidate = inventory.getItem(index);
            if (candidate.getItem() instanceof ArrowItem) return candidate;
        }
        return player.hasInfiniteMaterials() ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!MekaWeapons.ready(player, stack)) return missing(player, "Charge the Meka-Bow first.");
        if (ENERGY_ARROWS.count(stack) == 0 && ammo(player).isEmpty())
            return missing(player, "Carry arrows or fit an Energy Arrows Unit.");
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult missing(Player player, String message) {
        if (player instanceof ServerPlayer server) server.sendOverlayMessage(Component.literal(message));
        return InteractionResult.FAIL;
    }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player) || AUTO_FIRE.count(stack) == 0) return;
        int elapsed = HOLD - remaining;
        if (elapsed > 0 && elapsed % MekaWeapons.drawTicks(stack) == 0
                && (!fire(player, stack, 1F) || !MekaWeapons.ready(player, stack)
                || ENERGY_ARROWS.count(stack) == 0 && ammo(player).isEmpty())) player.stopUsingItem();
    }

    @Override public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof ServerPlayer player) || AUTO_FIRE.count(stack) > 0) return false;
        float t = Math.clamp((HOLD - remaining) / (float)MekaWeapons.drawTicks(stack), 0F, 1F);
        float strength = t * (t + 2F) / 3F;
        return strength >= .1F && fire(player, stack, strength);
    }

    private boolean fire(ServerPlayer player, ItemStack stack, float strength) {
        if (!player.isAlive() || player.isSpectator() || !MekaWeapons.ready(player, stack)) return false;
        var level = player.level();
        boolean conjured = ENERGY_ARROWS.count(stack) > 0;
        ItemStack ammo = conjured ? ItemStack.EMPTY : ammo(player);
        AbstractArrow arrow;
        if (conjured) {
            arrow = new MekaArrow(level, player, stack);
        } else if (!ammo.isEmpty() && ammo.getItem() instanceof ArrowItem item) {
            arrow = item.createArrow(level, ammo.copyWithCount(1), player, stack);
            if (player.hasInfiniteMaterials()) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        } else return false;

        float speed = (ARROW_VELOCITY.count(stack) == 0 ? 3F : 3.75F) * strength;
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed, 1F);
        if (strength == 1F && GRAVITY_DAMPENER.count(stack) > 0) arrow.setNoGravity(true);
        // Arrow impact scales with speed. A faster arrow should reach the same target sooner for the same damage.
        arrow.setBaseDamage(MekaWeapons.damage(stack) * strength / Math.max(speed, arrow.getDeltaMovement().length()));
        if (!level.addFreshEntity(arrow)) return false;
        if (!conjured) ammo.consume(1, player);
        MekaWeapons.spend(player, stack);
        player.awardStat(Stats.ITEM_USED.get(this));
        level.playSound(null, player.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1F,
                1F / (.4F * player.getRandom().nextFloat() + 1.2F) + strength * .5F);
        return true;
    }
}
