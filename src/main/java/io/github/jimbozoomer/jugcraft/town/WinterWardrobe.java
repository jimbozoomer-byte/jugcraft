package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/** Cosmetic equipment sold through the ordinary town shop and Jugs transaction path. */
public final class WinterWardrobe {
    private WinterWardrobe() {}

    public static void register() {
        garments(EquipmentSlot.CHEST, "snowstar_sweater", "fir_bough_sweater", "cable_knit_sweater", "argyle_sweater",
                "candy_stripe_sweater", "snowflake_sweater", "hearth_plaid_sweater", "holly_sweater",
                "herringbone_sweater", "nordic_wave_sweater", "black_peacoat", "brown_duffle_coat",
                "spruce_travel_coat", "fur_lined_parka");
        garments(EquipmentSlot.HEAD, "black_watch_cap", "brown_cable_cap", "cranberry_pom_hat", "cream_fur_cap",
                "candy_cane_scarf", "nutcracker_costume", "snowman_costume", "santa_outfit");
        garments(EquipmentSlot.LEGS, "black_snow_pants", "white_snow_pants");
        garments(EquipmentSlot.FEET, "black_snow_boots", "brown_snow_boots");
    }

    private static void garments(EquipmentSlot slot, String... names) {
        for (String name : names) {
            var id = Jugcraft.id(name);
            var key = ResourceKey.create(Registries.ITEM, id);
            var wearable = Equippable.builder(slot).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
                    .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, id)).build();
            Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)
                    .stacksTo(1).component(DataComponents.EQUIPPABLE, wearable)));
            CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> out.accept(item));
        }
    }
}
