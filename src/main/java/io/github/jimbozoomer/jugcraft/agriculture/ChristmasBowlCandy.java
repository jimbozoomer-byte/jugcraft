package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;

final class ChristmasBowlCandy {
	private static final TagKey<Item> CANES = TagKey.create(Registries.ITEM, Jugcraft.id("christmas_bowl/canes"));
	private static final TagKey<Item> ASSORTED = TagKey.create(Registries.ITEM, Jugcraft.id("christmas_bowl/assorted"));
	private static Item pinwheel;

	private ChristmasBowlCandy() {}

	static void register() {
		var key = ResourceKey.create(Registries.ITEM, Jugcraft.id("peppermint_pinwheel"));
		var food = new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().build();
		var properties = new Item.Properties().setId(key).food(food, Consumables.defaultFood().consumeSeconds(Candies.EAT_SECONDS).build());
		pinwheel = Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> entries.accept(pinwheel));
	}

	/** Zero uses the original Halloween pile. Only sweets present in the inventory decorate a Christmas bowl. */
	static int visibleKinds(List<ItemStack> stock) {
		int kinds = 0;
		boolean ordinary = false;
		for (ItemStack stack : stock) {
			if (stack.is(pinwheel)) {
				kinds |= 1;
			} else if (stack.is(CANES)) {
				kinds |= 2;
			} else if (stack.is(ASSORTED)) {
				kinds |= 4;
			} else {
				ordinary = true;
			}
		}
		return kinds != 0 && ordinary ? kinds | 4 : kinds;
	}
}
