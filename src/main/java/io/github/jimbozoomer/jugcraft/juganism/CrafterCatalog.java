package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;

/** Shared server recipe index. Catalog construction is demand-driven and sliced across ticks. */
final class CrafterCatalog {
    private static final Map<RecipeManager, CrafterCatalog> CACHE = new WeakHashMap<>();
    private final int generation = Juganism.recipeGeneration;
    private Iterator<RecipeHolder<?>> remaining;
    private final Map<Item, List<Route>> recipes = new LinkedHashMap<>();
    private final Map<Ingredient, List<Item>> choices = new HashMap<>();
    private final Map<Item, ItemVariant> variants = new IdentityHashMap<>();
    private List<Item> items = List.of();
    private int indexedAt = -1;
    private int tick = -1, budget;

    private CrafterCatalog(RecipeManager manager) {
        remaining = manager.getRecipes().iterator();
    }

    static CrafterCatalog get(ServerLevel world) {
        RecipeManager manager = world.getServer().getRecipeManager();
        var index = CACHE.get(manager);
        if (index == null || index.generation != Juganism.recipeGeneration) {
            index = new CrafterCatalog(manager);
            CACHE.put(manager, index);
        }
        int now = world.getServer().getTickCount();
        if (!index.ready() && index.indexedAt != now) {
            index.indexedAt = now;
            index.advance(world, 512);
        }
        return index;
    }

    boolean ready() { return remaining == null; }
    List<Item> items() { return items; }
    List<Route> recipes(Item item) { return recipes.getOrDefault(item, List.of()); }
    ItemVariant variant(Item item) { return variants.computeIfAbsent(item, i -> ItemVariant.of(i)); }

    // Limit concurrent requests across machines and dimensions. Each slice resumes at its last choice.
    int allowance(ServerLevel world) {
        int now = world.getServer().getTickCount();
        if (tick != now) {
            tick = now;
            budget = 512;
        }
        int n = Math.min(budget, 32);
        budget -= n;
        return n;
    }

    void advance(ServerLevel world, int limit) {
        if (ready()) return;
        while (limit-- > 0 && remaining.hasNext()) {
            RecipeHolder<?> holder = remaining.next();
            var route = read(holder, world);
            if (route != null) recipes.computeIfAbsent(route.output(), k -> new ArrayList<>()).add(route);
        }
        if (remaining.hasNext()) return;
        remaining = null;
        choices.clear();
        items = List.copyOf(recipes.keySet());
    }

    static boolean plain(ItemStack stack) {
        return !stack.isEmpty() && stack.getComponentsPatch().isEmpty() && QioStorage.accepts(ItemVariant.of(stack));
    }

    private List<Item> options(Ingredient ingredient) {
        return choices.computeIfAbsent(ingredient, key -> key.items().limit(129).map(h -> h.value())
                .filter(i -> i != Items.AIR && i.canFitInsideContainerItems()).distinct().toList());
    }

    private Route read(RecipeHolder<?> holder, ServerLevel world) {
        Recipe<?> value = holder.value();
        // Only deterministic, component-free transformations. No repair, maps, dyes on equipment,
        // portable inventories, dynamic mod recipes or processing-machine outputs.
        if (value.getClass() != ShapedRecipe.class && value.getClass() != ShapelessRecipe.class
                && value.getClass() != StonecutterRecipe.class && !(value instanceof EnergyCubeRecipe)) return null;
        var placement = value.placementInfo();
        if (placement.isImpossibleToPlace()) return null;
        int count = placement.slotsToIngredientIndex().size();
        if (count < 1 || count > 9) return null;
        int width = value instanceof ShapedRecipe shape ? shape.getWidth() : Math.min(3, count);
        int height = value instanceof ShapedRecipe shape ? shape.getHeight() : (count + 2) / 3;
        if (width <= 0 || height <= 0 || width > 3 || height > 3) return null;
        var slots = new ArrayList<List<Item>>();
        var sample = new ArrayList<Item>();
        int used = 0;
        for (int i = 0; i < width * height; i++) {
            int entry = i < count ? placement.slotsToIngredientIndex().getInt(i) : PlacementInfo.EMPTY_SLOT;
            if (entry == PlacementInfo.EMPTY_SLOT) {
                slots.add(List.of());
                sample.add(Items.AIR);
            } else {
                var group = options(placement.ingredients().get(entry));
                if (group.isEmpty()) return null;
                slots.add(group);
                sample.add(group.getFirst());
                used++;
            }
        }
        if (used == 0) return null;
        Result result = evaluate(value, world, width, height, sample);
        if (result == null) return null;
        return new Route(holder.id().identifier(), value, List.copyOf(slots), width, height, used,
                result.item(), result.count());
    }

    record Result(Item item, int count, Map<Item, Integer> returns) {}

    record Route(Identifier id, Recipe<?> recipe, List<List<Item>> slots, int width, int height, int used,
                 Item output, int yield) {
        int ticks() { return 3 + (used + 2) / 3; }

        Result craft(ServerLevel world, List<Item> grid) {
            var result = evaluate(recipe, world, width, height, grid);
            if (result == null || result.item != output || result.count != this.yield) return null;
            return result;
        }
    }

    private static Result evaluate(Recipe<?> recipe, ServerLevel world, int width, int height, List<Item> grid) {
        ItemStack result;
        Map<Item, Integer> returns = new LinkedHashMap<>();
        if (recipe instanceof StonecutterRecipe cutter) {
            var input = new SingleRecipeInput(new ItemStack(grid.getFirst()));
            if (!cutter.matches(input, world)) return null;
            result = cutter.assemble(input);
        } else {
            var stacks = new ArrayList<ItemStack>(grid.size());
            for (var item : grid) stacks.add(item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item));
            var input = CraftingInput.of(width, height, stacks);
            var crafting = (CraftingRecipe)recipe;
            if (!crafting.matches(input, world)) return null;
            result = crafting.assemble(input);
            for (ItemStack part : crafting.getRemainingItems(input)) {
                if (part.isEmpty()) continue;
                if (!plain(part)) return null;
                returns.merge(part.getItem(), part.getCount(), Integer::sum);
            }
        }
        if (!plain(result) || !result.isItemEnabled(world.enabledFeatures()) || result.getCount() > result.getMaxStackSize())
            return null;
        return new Result(result.getItem(), result.getCount(), returns);
    }
}
