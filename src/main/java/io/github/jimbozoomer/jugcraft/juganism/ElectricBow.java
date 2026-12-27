package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Vanilla arrows and draw behavior. A volley pays once, even when enchanted. */
final class ElectricBow extends BowItem implements EnergyItems.Reservoir {
    ElectricBow(Properties properties) { super(properties.stacksTo(1).enchantable(1)); }

    @Override public long baseCapacity() { return 120_000; }
    private static boolean flame(ItemStack stack) { return EquipmentSettings.number(stack, "bow_flame", 0) == 1; }
    private static int cost(ItemStack stack) { return flame(stack) ? 1_200 : 120; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                EquipmentSettings.setNumber(stack, "bow_flame", flame(stack) ? 0 : 1);
                player.sendOverlayMessage(Component.literal(mode(stack)));
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.hasInfiniteMaterials() && Chargeable.energy(stack) < cost(stack)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.literal("Need " + cost(stack) + " JE per shot"));
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override public boolean releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        if (!(shooter instanceof Player player) || !player.hasInfiniteMaterials() && Chargeable.energy(stack) < cost(stack))
            return false;
        return super.releaseUsing(stack, level, shooter, timeLeft);
    }

    @Override protected void shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack stack,
                                   List<ItemStack> projectiles, float speed, float spread, boolean critical,
                                   @Nullable LivingEntity target) {
        if (projectiles.isEmpty()) return;
        if (!(shooter instanceof Player player && player.hasInfiniteMaterials()) && !Chargeable.drain(stack, cost(stack))) return;
        super.shoot(level, shooter, hand, stack, projectiles, speed, spread, critical, target);
    }

    @Override protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon,
                                                     ItemStack ammo, boolean critical) {
        var arrow = super.createProjectile(level, shooter, weapon, ammo, critical);
        if (flame(weapon)) arrow.igniteForSeconds(5);
        return arrow;
    }

    private static String mode(ItemStack stack) {
        return (flame(stack) ? "Flame" : "Standard") + " · " + cost(stack) + " JE per shot";
    }
    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return width(stack); }
    @Override public int getBarColor(ItemStack stack) { return flame(stack) ? 0xff9542 : 0x42e5b1; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                           Consumer<Component> tooltip, TooltipFlag flag) {
        stored(stack, tooltip);
        tooltip.accept(Component.literal(mode(stack)));
        tooltip.accept(Component.literal("Uses arrows. Sneak and use to switch modes."));
    }
}
