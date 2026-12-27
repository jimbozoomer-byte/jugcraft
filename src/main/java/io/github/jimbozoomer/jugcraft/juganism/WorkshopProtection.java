package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import io.github.jimbozoomer.jugcraft.nuclear.HazmatItem;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/** Lead workshop equipment uses the existing Jugcraft dose tracker and suit protection. */
public final class WorkshopProtection {
    private WorkshopProtection() {}
    private static final int PURIFY_COST = 40_000;
    private static Item mask, gown, pants, boots, dosimeter;

    static void register() {
        mask = suit("mask", EquipmentSlot.HEAD);
        gown = suit("gown", EquipmentSlot.CHEST);
        pants = suit("pants", EquipmentSlot.LEGS);
        boots = suit("boots", EquipmentSlot.FEET);
        dosimeter = JugcraftRegistry.item("dosimeter", p -> new Item(p.stacksTo(1)) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                                  Consumer<Component> tooltip, TooltipFlag flag) {
                tooltip.accept(Component.literal("Hold to check your accumulated dose without clicks."));
            }
        });
    }

    private static Item suit(String part, EquipmentSlot slot) {
        return JugcraftRegistry.item("juganism_hazmat_" + part, props -> new HazmatItem(props.durability(400)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(slot)
                        .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Jugcraft.id("juganism_hazmat"))).build())));
    }

    static void creative(Consumer<Item> add) {
        add.accept(mask);
        add.accept(gown);
        add.accept(pants);
        add.accept(boots);
        add.accept(dosimeter);
    }

    public static boolean doseDisplay(Player player) {
        return player.getMainHandItem().is(dosimeter) || player.getOffhandItem().is(dosimeter)
                || MekaEquipment.Upgrade.DOSIMETER.count(player.getItemBySlot(EquipmentSlot.CHEST)) > 0;
    }

    static void purify(ServerPlayer player, ItemStack helmet) {
        if (Chargeable.energy(helmet) < PURIFY_COST) return;
        for (var effect : player.getActiveEffects()) {
            if (effect.getDuration() <= 1 || effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL)
                continue;
            if (!Chargeable.drain(helmet, PURIFY_COST)) break;
            // Advance only the countdown. Leave expiry, hidden-effect changes and attribute cleanup
            // to the regular server tick. Replaying effect ticks could apply damage nine more times.
            for (int i = 0; i < 9 && effect.getDuration() > 1; i++) effect.tickClient();
            if (player.tickCount % 10 == 0 || effect.getDuration() == 1)
                player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect, false));
        }
    }
}
