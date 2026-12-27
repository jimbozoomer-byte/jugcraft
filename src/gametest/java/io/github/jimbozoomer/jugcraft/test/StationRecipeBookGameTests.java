package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.CookingPotRecipe;
import io.github.jimbozoomer.jugcraft.agriculture.CuttingRecipe;
import io.github.jimbozoomer.jugcraft.chemistry.FluidRecipe;
import io.github.jimbozoomer.jugcraft.chemistry.FluidRecipes;
import io.github.jimbozoomer.jugcraft.machine.MachineInput;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import io.github.jimbozoomer.jugcraft.machine.MachineRecipes;
import io.github.jimbozoomer.jugcraft.machine.MultiMachineRecipe;
import io.github.jimbozoomer.jugcraft.workshop.WorkshopCatalog;
import io.github.jimbozoomer.jugcraft.workshop.WorkshopRecipe;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;

/** Machine jobs remain available by ID and through their stations without becoming vanilla recipe-book entries. */
public final class StationRecipeBookGameTests {
    private static ItemStack item(String name, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Jugcraft.id(name)).orElseThrow(), count);
    }

    private static RecipeHolder<?> byId(GameTestHelper h, String name) {
        return h.getLevel().getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE, Jugcraft.id(name))).orElseThrow();
    }

    private static boolean stationOnly(Recipe<?> job) {
        return job instanceof MultiMachineRecipe || job instanceof FluidRecipe || job instanceof WorkshopRecipe
                || job instanceof CuttingRecipe || job instanceof CookingPotRecipe;
    }

    @GameTest
    public void vanillaPlacementSkipsStationJobsOnly(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        for (var holder : recipes.getRecipes()) {
            var job = holder.value();
            if (stationOnly(job)) {
                h.assertTrue(job.isSpecial() && job.placementInfo().isImpossibleToPlace() && job.display().isEmpty(),
                        "Unexpected vanilla placement for " + holder.id());
            }
        }
        var learnable = recipes.getLearnableRecipes();
        h.assertTrue(learnable.stream().noneMatch(row -> stationOnly(row.value())),
                "Machine recipes should stay out of the vanilla unlock list");
        var heat = byId(h, "juganism/generator/heat");
        h.assertTrue(learnable.contains(heat) && !heat.value().isSpecial() && !heat.value().display().isEmpty()
                && !heat.value().placementInfo().isImpossibleToPlace(), "Keep the Heat Generator in the crafting book");
        h.succeed();
    }

    @GameTest
    public void workbenchAndMachineStillAssembleFourCircuits(GameTestHelper h) {
        var inputs = List.of(item("silicon", 1), item("copper_wire", 3), item("solder_ingot", 1));
        var input = new MachineInput(inputs);
        var workshop = WorkshopCatalog.get(h.getLevel().getServer(), 0);
        var work = workshop.entries().get(workshop.index(Jugcraft.id("starter_workshop/basic_circuit"))).recipe();
        var multi = MachineRecipes.findMulti(h.getLevel(), MachineKind.CIRCUIT_ASSEMBLER, inputs).orElseThrow().recipe();
        h.assertTrue(work == byId(h, "starter_workshop/basic_circuit").value() && work.matches(input, h.getLevel()),
                "The starter workbench must still find the recorded job");
        h.assertTrue(multi == byId(h, "circuit_assembly/basic_circuit").value(), "Assembly Table job still matches");
        var expected = item("basic_circuit", 4);
        h.assertTrue(ItemStack.matches(expected, work.assemble(input)) && ItemStack.matches(expected, multi.assemble(input)),
                "Both station jobs still yield four Basic Circuits");
        h.succeed();
    }

    @GameTest
    public void potBoardAndReactorCanStillSelectTheirJobs(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var pot = CookingPotRecipe.find(server, List.of(item("mason_jar", 1), new ItemStack(Items.APPLE, 3),
                new ItemStack(Items.SUGAR), item("sweet_cider", 1)), Jugcraft.id("pot_cooking/apple_butter")).orElseThrow();
        h.assertTrue(pot.recipe() == byId(h, "pot_cooking/apple_butter").value()
                && ItemStack.matches(pot.recipe().output().create(), item("apple_butter", 1)), "Pot selects apple butter");
        var board = CuttingRecipe.find(server, item("banana", 1), item("iron_knife", 1)).orElseThrow();
        h.assertTrue(board == byId(h, "survival_completion/beast_banana").value()
                && ItemStack.matches(board.cut().getFirst(), item("beast_banana", 1)), "Board still accepts the banana");
        var reactor = FluidRecipes.entries(server, MachineKind.CHEMICAL_REACTOR);
        for (String job : List.of("pharmacy_base", "paracetamol")) {
            var id = "chemical_reaction/" + job;
            var recipe = reactor.stream().filter(row -> row.id().equals(Jugcraft.id(id))).findFirst().orElseThrow().recipe();
            boolean base = job.equals("pharmacy_base");
            h.assertTrue(recipe == byId(h, id).value() && recipe.itemsMatch(List.of(item("pharmaceutical_starch", 2),
                            new ItemStack(base ? Items.SUGAR : Items.REDSTONE)))
                    && recipe.fluids().getFirst().fluid() == Fluids.WATER && recipe.fluids().getFirst().amount() == 250
                    && ItemStack.matches(recipe.results().getFirst().create(), item(base ? "pharmaceutical_base" : job, 4)),
                    "Reactor still finds the original job " + id);
        }
        h.succeed();
    }

    @GameTest
    public void oldInventoryTriggersCompleteWithoutLearningHiddenRecipes(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var server = h.getLevel().getServer();
        player.getInventory().setItem(5, item("banana", 1));
        player.inventoryMenu.broadcastChanges();
        player.getInventory().setItem(6, item("pharmaceutical_starch", 1));
        player.inventoryMenu.broadcastChanges();
        for (String path : List.of("survival_recipes/beast_banana", "recipes/pharmacy_factory/chemical_reaction/pharmacy_base",
                "recipes/pharmacology/chemical_reaction/paracetamol")) {
            var advancement = server.getAdvancements().get(Jugcraft.id(path));
            h.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(),
                    "Preserve the inventory milestone " + path);
        }
        for (String id : List.of("survival_completion/beast_banana", "chemical_reaction/pharmacy_base",
                "chemical_reaction/paracetamol", "circuit_assembly/basic_circuit", "starter_workshop/basic_circuit",
                "pot_cooking/apple_butter")) {
            var row = byId(h, id);
            player.awardRecipes(List.of(row));
            h.assertTrue(!player.getRecipeBook().contains(row.id()), "Do not learn hidden station job " + id);
        }
        h.succeed();
    }
}
