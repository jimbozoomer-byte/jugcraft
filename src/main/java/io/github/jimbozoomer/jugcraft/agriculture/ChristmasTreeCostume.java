package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;

/** Two independent cosmetic slots. The existing clear costume backing suppresses vanilla helmet item rendering. */
public final class ChristmasTreeCostume {
    public static Item HOOD, COAT;
    private ChristmasTreeCostume() {}
    static void register() {
        HOOD=piece("starlight_tree_hood",EquipmentSlot.HEAD);
        COAT=piece("starlight_tree_dress",EquipmentSlot.CHEST);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out->{
            out.accept(HOOD);
            out.accept(COAT);
        });
    }
    static Item piece(String id,EquipmentSlot slot) {
        var key=ResourceKey.create(Registries.ITEM,Jugcraft.id(id));
        var costume=Equippable.builder(slot).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,Jugcraft.id("harvest_costume")))
                .setDamageOnHurt(false).build();
        return Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)
                .component(DataComponents.EQUIPPABLE,costume)));
    }
}
