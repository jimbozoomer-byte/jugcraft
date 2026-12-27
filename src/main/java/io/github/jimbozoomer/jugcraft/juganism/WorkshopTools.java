package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.gear.JugcraftGear;
import io.github.jimbozoomer.jugcraft.materials.JugcraftRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/** Supplied TOOLS tiers. Existing Jugcraft materials keep their registry identities and stats. */
public final class WorkshopTools {
    private WorkshopTools() {}

    static void register() {
        var tools = new ArrayList<Item>();
        var combat = new ArrayList<Item>();
        shield(combat, "bronze", 403, JugcraftGear.BRONZE, false);
        shield(combat, "steel", 448, JugcraftGear.STEEL, false);
        tier(tools, combat, "lapis_lazuli", BlockTags.INCORRECT_FOR_STONE_TOOL, 128, 9, 1, 32,
                4, -2.9f, 224, 10, 1, 3, 4, 1, 0, 0);
        tier(tools, combat, "osmium", BlockTags.INCORRECT_FOR_IRON_TOOL, 1_024, 4, 4, 14,
                8, -3.3f, 672, 30, 3, 6, 8, 4, 3, .1f);
        tier(tools, combat, "refined_glowstone", BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 384, 15, 2, 20,
                6, -2.9f, 381, 17, 3, 6, 8, 3, 0, 0);
        tier(tools, combat, "refined_obsidian", BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4_096, 12, 8, 18,
                7, -2.9f, 1_680, 75, 5, 8, 12, 6, 5, .2f);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(tab -> tools.forEach(tab::accept));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
                .register(tab -> combat.forEach(tab::accept));
    }

    private static void tier(List<Item> tools, List<Item> combat, String name, TagKey<Block> drops, int uses,
                             float speed, float attack, int enchant, float axe, float swing, int shield,
                             int wear, int feet, int legs, int body, int head, float toughness, float resistance) {
        boolean fireproof = name.equals("refined_obsidian");
        var repair = TagKey.create(Registries.ITEM, Jugcraft.id("repairs_" + name + "_gear"));
        var material = new ToolMaterial(drops, uses, speed, attack, enchant, repair);
        var armor = new ArmorMaterial(wear, Map.of(ArmorType.BOOTS, feet, ArmorType.LEGGINGS, legs,
                ArmorType.CHESTPLATE, body, ArmorType.HELMET, head, ArmorType.BODY, body),
                enchant, SoundEvents.ARMOR_EQUIP_IRON, toughness, resistance, repair,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Jugcraft.id(name)));
        Function<Item.Properties, Item> make = p -> new Item(fireproof ? p.fireResistant() : p);
        combat.add(JugcraftRegistry.item(name + "_sword", p -> make.apply(p.sword(material, 3, -2.4f))));
        tools.add(JugcraftRegistry.item(name + "_pickaxe", p -> make.apply(p.pickaxe(material, 1, -2.8f))));
        tools.add(JugcraftRegistry.item(name + "_axe", p -> make.apply(p.axe(material, axe, swing))));
        tools.add(JugcraftRegistry.item(name + "_shovel", p -> make.apply(p.shovel(material, 1.5f, -3))));
        tools.add(JugcraftRegistry.item(name + "_hoe", p -> make.apply(p.hoe(material, -attack, attack - 3))));
        var paxel = new ToolMaterial(drops, 2 * uses, speed, attack, enchant, repair);
        tools.add(JugcraftRegistry.item(name + "_paxel", p -> new Paxel((fireproof ? p.fireResistant() : p)
                .tool(paxel, JugcraftGear.MINEABLE_WITH_PAXEL, axe + 1, -2.4f, 5))));
        combat.add(JugcraftRegistry.item(name + "_helmet", p -> make.apply(p.humanoidArmor(armor, ArmorType.HELMET))));
        combat.add(JugcraftRegistry.item(name + "_chestplate", p -> make.apply(p.humanoidArmor(armor, ArmorType.CHESTPLATE))));
        combat.add(JugcraftRegistry.item(name + "_leggings", p -> make.apply(p.humanoidArmor(armor, ArmorType.LEGGINGS))));
        combat.add(JugcraftRegistry.item(name + "_boots", p -> make.apply(p.humanoidArmor(armor, ArmorType.BOOTS))));
        shield(combat, name, shield, material, fireproof);
    }

    /** Resolve the two current world rules on use, including data pack changes to strippable woods. */
    public static final class Paxel extends Item {
        public Paxel(Properties p) { super(p); }

        @Override public InteractionResult useOn(UseOnContext context) {
            var registry = context.getLevel().registryAccess();
            var result = registry.getOrThrow(BlockTransformers.AXE).value().transformBlock(context);
            return result == InteractionResult.PASS
                    ? registry.getOrThrow(BlockTransformers.SHOVEL).value().transformBlock(context) : result;
        }
    }

    private static final class PlatedShield extends ShieldItem {
        PlatedShield(Properties properties) { super(properties); }
    }

    private static void shield(List<Item> combat, String tier, int uses, ToolMaterial metal, boolean fireproof) {
        combat.add(JugcraftRegistry.item(tier + "_shield", p -> {
            p.durability(uses).repairable(metal.repairItems()).enchantable(metal.enchantmentValue())
                    .component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
            p.delayedComponent(DataComponents.BLOCKS_ATTACKS, lookup -> new BlocksAttacks(.25f, 1,
                    List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)),
                    new BlocksAttacks.ItemDamageFunction(3, 1, 1),
                    Optional.of(lookup.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)));
            return new PlatedShield(fireproof ? p.fireResistant() : p);
        }));
    }

    static ItemStack decorate(CraftingInput input) {
        if (input.ingredientCount() != 2) return ItemStack.EMPTY;
        ItemStack shield = ItemStack.EMPTY, banner = ItemStack.EMPTY;
        for (var part : input.items()) {
            if (part.getItem() instanceof PlatedShield) shield = part;
            if (part.getItem() instanceof BannerItem) banner = part;
        }
        if (shield.isEmpty() || shield.has(DataComponents.BASE_COLOR)
                || !(banner.getItem() instanceof BannerItem cloth)) return ItemStack.EMPTY;
        var result = shield.copyWithCount(1);
        result.set(DataComponents.BASE_COLOR, cloth.getColor());
        result.set(DataComponents.BANNER_PATTERNS, banner.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY));
        return result;
    }

    /** The fraction of the donor tools' durability left determines wear. Never repair by crafting. */
    static ItemStack assemble(CraftingInput input, ItemStack result) {
        long total = 0, spent = 0;
        for (var part : input.items()) {
            if (!part.isDamageableItem()) continue;
            total += part.getMaxDamage();
            spent += part.getDamageValue();
            if (part.is(Items.SHIELD) && result.getItem() instanceof PlatedShield) {
                result.copyFrom(DataComponents.BASE_COLOR, part);
                result.copyFrom(DataComponents.BANNER_PATTERNS, part);
                result.copyFrom(DataComponents.CUSTOM_NAME, part);
                result.copyFrom(DataComponents.ENCHANTMENTS, part);
            }
        }
        if (total > 0 && spent > 0 && result.isDamageableItem())
            result.setDamageValue((int)Math.min(result.getMaxDamage() - 1, Math.ceilDiv(spent * result.getMaxDamage(), total)));
        return result;
    }
}
