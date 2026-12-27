package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class JuganismRecipeBookGameTests {
    private static boolean knows(ServerPlayer player, String name) {
        return player.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, Jugcraft.id("juganism/" + name)));
    }

    private static void discover(GameTestHelper h, ServerPlayer player, String item, String... recipes) {
        var sample = BuiltInRegistries.ITEM.getValue(Jugcraft.id(item));
        h.assertTrue(sample != null && sample != Items.AIR, "Registered discovery item " + item);
        player.getInventory().setItem(5, new ItemStack(sample));
        player.inventoryMenu.broadcastChanges();
        for (var name : recipes) {
            var id = ResourceKey.create(Registries.RECIPE, Jugcraft.id("juganism/" + name));
            var recipe = player.level().getServer().getRecipeManager().byKey(id).orElseThrow().value();
            h.assertTrue(!recipe.isSpecial() && !recipe.display().isEmpty(), "Recipe book can display " + name);
            h.assertTrue(knows(player, name), "Obtaining " + item + " should teach " + name);
        }
    }

    @GameTest
    public void discoverGlassLineInSurvival(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        player.getInventory().setItem(5, new ItemStack(Items.IRON_INGOT));
        player.inventoryMenu.broadcastChanges();
        h.assertTrue(!knows(player, "generator/heat") && !knows(player, "metallurgic_infuser"),
                "Ordinary iron should not unlock a whole workshop");
        discover(h, player, "raw_osmium", "processing/osmium/ingot/from_raw_smelting", "processing/osmium/ingot/from_raw_blasting");
        h.assertTrue(!knows(player, "generator/heat"), "Learn how to smelt the ore first");
        discover(h, player, "osmium_ingot", "generator/heat", "metallurgic_infuser");
        discover(h, player, "basic_circuit", "bin/basic", "transmitter/logistical_transporter/basic",
                "tier_installer/basic", "factory/basic/infusing");
        h.assertTrue(!knows(player, "control_circuit/basic") && !knows(player, "energized_smelter"),
                "Machine jobs stay in the guide, and the smelter waits for a casing");
        discover(h, player, "steel_dust", "processing/steel/ingot/from_dust_smelting", "processing/steel/ingot/from_dust_blasting");
        discover(h, player, "steel_ingot", "steel_casing", "transmitter/universal_cable/basic", "configurator");
        discover(h, player, "steel_casing", "enrichment_chamber", "energized_smelter", "crusher", "blueprint_builder");
        discover(h, player, "enrichment_chamber", "factory/basic/enriching");
        discover(h, player, "energized_smelter", "factory/basic/smelting");
        discover(h, player, "juganism_crusher", "factory/basic/crushing");
        h.succeed();
    }

    @GameTest
    public void discoverComponentsWithoutEarlierMilestones(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        discover(h, player, "deepslate_osmium_ore", "processing/osmium/ingot/from_ore_smelting",
                "processing/osmium/ingot/from_ore_blasting");
        discover(h, player, "infused_alloy", "juganism_engineering_guide", "control_circuit/advanced", "energy_tablet", "solar_panel");
        discover(h, player, "energy_tablet", "energy_cube/basic", "generator/wind");
        discover(h, player, "solar_cell", "generator/solar");
        discover(h, player, "solar_generator", "generator/advanced_solar");
        discover(h, player, "bio_fuel", "generator/bio");
        discover(h, player, "osmium_dust", "processing/osmium/ingot/from_dust_smelting", "processing/osmium/ingot/from_dust_blasting",
                "upgrade/speed", "electrolytic_core");
        discover(h, player, "gold_dust", "upgrade/energy");
        discover(h, player, "reinforced_alloy", "control_circuit/elite");
        discover(h, player, "atomic_alloy", "control_circuit/ultimate");
        h.assertTrue(!knows(player, "generator/heat"), "Trading components should not reveal unrelated recipes");
        h.succeed();
    }
}
