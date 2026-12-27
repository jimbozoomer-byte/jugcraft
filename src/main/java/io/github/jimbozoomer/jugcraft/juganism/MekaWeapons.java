package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceEffects;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;

/** Equipment in the owner's WEAPONS pack shares the station and JE component with MekaSuit. */
public final class MekaWeapons {
    private MekaWeapons() {}

    private static List<Item> parts;
    static Item bow, tana, gun, magnetizer;
    static final long BASE_COST = 625_000L;
    static final long UNIT_COST = 125_000L;

    static void register() {
        parts = List.of(JugcraftRegistry.item("bow_limb"), JugcraftRegistry.item("bow_riser"),
                JugcraftRegistry.item("katana_blade"), JugcraftRegistry.item("fiber_optic_glass"));
        bow = JugcraftRegistry.item("meka_bow", MekaBow::new);
        tana = JugcraftRegistry.item("meka_tana", MekaTana::new);
        gun = JugcraftRegistry.item("meka_gun", MekaGun::new);
        magnetizer = JugcraftRegistry.item("magnetizer", Magnetizer::new);
        MekaArrow.register();
        MekaGun.register();
        MagnetizerMenu.register();

        // Physical and energy arrows use the bow saved at launch, even after changing hands.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) -> {
            if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return true;
            var used = arrow.getWeaponItem();
            if (used == null || !used.is(bow)) return true;
            return arrow.getOwner() instanceof ServerPlayer player && allowed(player, target);
        });
    }

    static void creative(Consumer<Item> add) {
        parts.forEach(add);
        add.accept(magnetizer);
        if (!JugcraftConfig.isFeatureEnabled("uranium")) return;
        add.accept(bow);
        add.accept(tana);
        add.accept(gun);
    }

    static boolean allowed(ServerPlayer player, LivingEntity target) {
        return !(target instanceof Player) && target.isAlive() && target.isAttackable() && !target.isInvulnerable() && !target.isSpectator()
                && !player.isAlliedTo(target) && ConcordanceEffects.mayHarm(player, target)
                && Authority.mayStrike(player, target);
    }

    public static int drawTicks(ItemStack stack) { return 20 - 5 * DRAW_SPEED.count(stack); }

    static int damage(ItemStack stack) { return 32 + 16 * ADVANCED_ATTACK.count(stack); }

    static long cost(ItemStack stack) {
        int extra = LOOTING.count(stack) > 0 ? 1 : 0;
        if (stack.is(bow)) extra += 5 * ENERGY_ARROWS.count(stack) + AUTO_FIRE.count(stack)
                + GRAVITY_DAMPENER.count(stack) + DRAW_SPEED.count(stack);
        if (stack.is(tana)) extra += SWEEPING.count(stack);
        return (BASE_COST + UNIT_COST * extra) * Math.max(1, ADVANCED_ATTACK.count(stack));
    }

    static boolean ready(Player player, ItemStack stack) {
        return player.hasInfiniteMaterials() || Chargeable.energy(stack) >= cost(stack);
    }

    static void spend(Player player, ItemStack stack) {
        if (!player.hasInfiniteMaterials()) Chargeable.drain(stack, cost(stack));
    }

    abstract static class Device extends MekaEquipment.Gear {
        Device(Properties props) { super(props.stacksTo(1), EquipmentSlot.MAINHAND); }

        boolean accepts(Upgrade unit) {
            return unit == COLOR || unit == ENERGY || unit == ADVANCED_ATTACK || unit == LOOTING;
        }

        @Override public long chargeLimit() { return 350_000; }

        abstract String controls(ItemStack stack);

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.literal(controls(stack)));
            if (baseCapacity() > 0) {
                tooltip.accept(Component.literal(String.format(Locale.ROOT, "%,d JE per attack", cost(stack))));
                tooltip.accept(Component.literal(damage(stack) + " damage to mobs. Cannot hurt players."));
            }
            super.appendHoverText(stack, context, display, tooltip, flag);
        }
    }
}
