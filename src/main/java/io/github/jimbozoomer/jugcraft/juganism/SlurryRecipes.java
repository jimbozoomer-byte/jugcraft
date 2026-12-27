package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.GasRecipes.Dose;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The same batch sizes, item alternatives and feature switches drive gameplay and the recipe viewer. */
final class SlurryRecipes {
    record Job(String id, String feature, @Nullable String requires, Predicate<ItemStack> accepts, int count, @Nullable Dose inlet,
               @Nullable Dose water, @Nullable Dose outlet, @Nullable Item result, int resultCount, int ticks, int cost) {
        boolean enabled() {
            return JugcraftConfig.isFeatureEnabled(feature)
                    && (requires == null || JugcraftConfig.isFeatureEnabled(requires))
                    && (!id.startsWith("synthesize_") || JugcraftConfig.isFeatureEnabled("uranium"));
        }
    }

    // Pigment rows have hundreds of explicit color alternatives. Index those once,
    // while the smaller tag-backed chemical tables stay responsive to data pack reloads.
    private static final EnumMap<Step, java.util.Map<Item, List<Job>>> BY_ITEM = new EnumMap<>(Step.class);
    private static final EnumMap<Step, List<Job>> BY_STEP = load();

    static List<Job> candidates(Step step, ItemStack stack) {
        var map = BY_ITEM.get(step);
        return map == null ? jobs(step) : map.getOrDefault(stack.getItem(), List.of());
    }

    private static void index(java.util.Map<Item, List<Job>> index, JsonElement input, Job job) {
        if (input.isJsonArray()) {
            for (var ref : input.getAsJsonArray()) index(index, ref, job);
        } else {
            index.computeIfAbsent(item(input.getAsString()), unused -> new ArrayList<>()).add(job);
        }
    }

    static List<Job> jobs(Step step) { return BY_STEP.get(step); }

    // Conversion changes the item type. Do not eat a packed container or erase a custom item.
    static boolean safeInput(Step step, ItemStack stack) {
        return step != Step.NUCLEOSYNTHESIZING || stack.getComponentsPatch().isEmpty();
    }

    static boolean accepts(Step step, ItemStack stack) {
        if (!safeInput(step, stack)) return false;
        if (!JugcraftConfig.isFeatureEnabled("machines") || stack.isEmpty()) return false;
        for (var job : candidates(step, stack)) if (job.accepts.test(stack) && job.enabled()) return true;
        return false;
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.parse(name)).orElseThrow();
    }

    static Predicate<ItemStack> matches(JsonElement ref) {
        if (ref.isJsonArray()) {
            Predicate<ItemStack> predicate = stack -> false;
            for (var part : ref.getAsJsonArray()) predicate = predicate.or(matches(part));
            return predicate;
        }
        String name = ref.getAsString();
        if (name.startsWith("#")) {
            var tag = TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1)));
            return stack -> stack.is(tag);
        }
        Item item = item(name);
        return stack -> stack.is(item);
    }

    private static EnumMap<Step, List<Job>> load() {
        var jobs = new EnumMap<Step, List<Job>>(Step.class);
        for (Step step : Step.values()) jobs.put(step, new ArrayList<>());
        try (var stream = SlurryRecipes.class.getResourceAsStream("/jugcraft/juganism_slurry.json");
                var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var row = element.getAsJsonObject();
                var step = Step.valueOf(row.get("step").getAsString().toUpperCase(Locale.ROOT));
                var fluids = row.getAsJsonArray("fluids");
                var output = row.getAsJsonArray("fluid_results");
                JsonArray in = step.takesItems() ? row.getAsJsonArray("items").get(0).getAsJsonArray() : null;
                var items = row.getAsJsonArray("results");
                var result = items.isEmpty() ? null : items.get(0).getAsJsonArray();
                int ticks = row.get("ticks").getAsInt();
                int cost = row.get("energy_per_tick").getAsInt();
                int produced = result == null ? 0 : result.get(1).getAsInt();
                if (ticks < 1 || cost < step.cost || cost > (step == Step.REACTING ? 1005 : step.cost) || (result == null && output.isEmpty())
                        || (step != Step.REACTING && (cost != step.cost || (result != null && produced != 1)))
                        || (result != null && (produced <= 0 || produced > 64)))
                    throw new IllegalArgumentException("Invalid JUGANISM batch " + row);
                var job = new Job(row.get("id").getAsString(), row.get("feature").getAsString(),
                        row.has("requires") ? row.get("requires").getAsString() : null,
                        in == null ? stack -> true : matches(in.get(0)), in == null ? 0 : in.get(1).getAsInt(),
                        step.hasGasInput() ? new Dose(fluids.get(0).getAsJsonArray()) : null,
                        fluids.size() > 1 ? new Dose(fluids.get(1).getAsJsonArray()) : null,
                        output.isEmpty() ? null : new Dose(output.get(0).getAsJsonArray()),
                        result == null ? null : item(result.get(0).getAsString()), produced, ticks, cost);
                jobs.get(step).add(job);
                if (step == Step.PAINTING || step == Step.EXTRACTING) {
                    var index = BY_ITEM.computeIfAbsent(step, unused -> new java.util.IdentityHashMap<>());
                    index(index, in.get(0), job);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load JUGANISM ore processes", e);
        }
        jobs.replaceAll((step, list) -> List.copyOf(list));
        return jobs;
    }

    private SlurryRecipes() {}
}
