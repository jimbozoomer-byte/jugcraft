package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Complete bills, including skipped alloy steps and nine-piece storage-block batches. */
final class ForgeRecipes {
    record Job(int id, Item input, Item result, int count, int target, int ticks, int[] cost) {}
    private final Map<Item, Job[]> plans = new IdentityHashMap<>();
    private final Item[] outputs;
    private final Job[] ingots;
    private static final ForgeRecipes ALLOY = new ForgeRecipes(3), CIRCUIT = new ForgeRecipes(4);
    private static final List<Job> JOBS = new ArrayList<>();

    static {
        try (var stream = ForgeRecipes.class.getResourceAsStream("/jugcraft/juganism_forging.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var row = element.getAsJsonObject();
                ForgeRecipes group = switch (row.get("kind").getAsString()) {
                    case "circuit" -> CIRCUIT;
                    case "alloy" -> ALLOY;
                    default -> throw new IllegalArgumentException("Unknown forge family");
                };
                Item input = item(row.get("input").getAsString()), result = item(row.get("result").getAsString());
                int target = row.get("target").getAsInt(), ticks = row.get("ticks").getAsInt();
                int count = row.get("count").getAsInt();
                int[] costs = row.getAsJsonArray("costs").asList().stream().mapToInt(v -> v.getAsInt()).toArray();
                var byTarget = group.plans.computeIfAbsent(input, ignored -> new Job[group.outputs.length]);
                if (count < 1 || count > 64 || ticks <= 0 || costs.length != 4 || byTarget[target] != null
                        || group.outputs[target] != null && result != group.outputs[target])
                    throw new IllegalArgumentException("Invalid forging plan for " + input);
                var job = new Job(JOBS.size(), input, result, count, target, ticks, costs);
                byTarget[target] = job;
                if (row.get("input").getAsString().endsWith("_ingot")) group.ingots[target] = job;
                group.outputs[target] = result;
                JOBS.add(job);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load Engineering recipes", e);
        }
    }

    private ForgeRecipes(int tiers) {
        outputs = new Item[tiers + 1];
        ingots = new Job[tiers + 1];
    }
    private static Item item(String id) {
        Item value = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        if (value == Items.AIR) throw new IllegalArgumentException("Missing forge item " + id);
        return value;
    }
    static ForgeRecipes of(boolean circuit) { return circuit ? CIRCUIT : ALLOY; }
    static Item alloy(int tier) { return ALLOY.outputs[tier]; }
    Job ingot(int tier) { return ingots[tier]; }
    Item output(int tier) { return outputs[tier]; }
    static Job saved(int index) { return index >= 0 && index < JOBS.size() ? JOBS.get(index) : null; }
    boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.getComponentsPatch().isEmpty() && plans.containsKey(stack.getItem());
    }
    Job find(ItemStack stack, int target) {
        var choices = plans.get(stack.getItem());
        return choices == null || !stack.getComponentsPatch().isEmpty() ? null : choices[target];
    }
}
