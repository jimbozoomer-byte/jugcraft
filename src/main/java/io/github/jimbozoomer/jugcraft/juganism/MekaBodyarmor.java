package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.assay.AlchemyArtifacts;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import static io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade.*;
import static io.github.jimbozoomer.jugcraft.juganism.WorkshopGear.*;

/** Uses the same hydrogen store as a Pack. Gravity and gliding are billed against JE. */
final class MekaBodyarmor extends MekaEquipment.Gear implements HydrogenJet {
    private static final int GLIDE_PER_SECOND = 32_000;
    private static final int GRAVITY_PER_TICK = 1_000;

    MekaBodyarmor(Properties props) {
        super(props.humanoidArmor(JugcraftGear.MEKASUIT, ArmorType.CHESTPLATE)
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE), EquipmentSlot.CHEST);
    }

    @Override public int thrust(ItemStack stack) { return JETPACK.count(stack); }

    @Override public InteractionResult use(Level world, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && JETPACK.count(stack) > 0) return Pack.cycle(world, player, stack);
        return super.use(world, player, hand);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        return JETPACK.count(context.getItemInHand()) > 0 ? WorkshopGear.refill(context, false) : InteractionResult.PASS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        if (JETPACK.count(stack) > 0) Pack.tip(stack, tooltip);
        else if (Pack.fuel(stack) > 0) tooltip.accept(Component.literal(Pack.fuel(stack) + " mB hydrogen retained"));
    }

    static void flight(ServerPlayer player, ItemStack armor) {
        if (GRAVITY.count(armor) > 0 && !player.isCreative() && !player.isSpectator()
                && !player.isPassenger() && Chargeable.energy(armor) >= GRAVITY_PER_TICK) {
            // Use the shared short flight lease, including its disconnect and safe-landing handling.
            if (!player.getAbilities().flying || Chargeable.drain(armor, GRAVITY_PER_TICK))
                AlchemyArtifacts.grantRitualFlight(player, 2);
        }

        boolean open = ELYTRA.count(armor) > 0 && !player.isShiftKeyDown() && !player.getAbilities().flying
                && Chargeable.energy(armor) >= GLIDE_PER_SECOND
                && !(JETPACK.count(armor) > 0 && Pack.mode(armor) == Flight.HOVER && Pack.fuel(armor) > 0);
        if (open) {
            if (!armor.has(DataComponents.GLIDER)) armor.set(DataComponents.GLIDER, Unit.INSTANCE);
            if (player.isFallFlying() && player.getFallFlyingTicks() > 0 && player.getFallFlyingTicks() % 20 == 0)
                Chargeable.drain(armor, GLIDE_PER_SECOND);
        } else if (armor.has(DataComponents.GLIDER)) {
            armor.remove(DataComponents.GLIDER);
            if (player.isFallFlying()) player.stopFallFlying();
        }
    }
}
