package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.jspecify.annotations.Nullable;

/** The four chemical stages come from the same source rows as the individual machines. */
public final class RefineryRecipes {
    private RefineryRecipes() {}
    public record Recipe(Item output, int input, int amount, int oxygen, int chloride, int acid, int water) {
        public int dose(int tank) {
            return switch (tank) {
                case 0 -> oxygen;
                case 1 -> chloride;
                case 2 -> acid;
                case 3 -> water;
                default -> throw new IndexOutOfBoundsException();
            };
        }

        int batches(int available, long[] tanks) {
            int max = Math.min(64, available) / input;
            for (int i = 0; i < 4; i++) {
                long dose = dose(i) * RefineryEntity.MB;
                if (dose != 0) max = (int)Math.min(max, tanks[i] / dose);
            }
            return max;
        }
    }
    private record Line(Predicate<ItemStack> accepts, String feature, List<Recipe> levels) {}
    private static final List<Line> LINES = load();

    private static List<Line> load() {
        var list = new ArrayList<Line>();
        try (var stream = RefineryRecipes.class.getResourceAsStream("/jugcraft/juganism_refinery.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var row = element.getAsJsonObject();
                var stages = new ArrayList<Recipe>();
                var output = BuiltInRegistries.ITEM.getOptional(Identifier.parse(row.get("result").getAsString()));
                if (output.isEmpty()) continue;
                for (var data : row.getAsJsonArray("levels")) {
                    var e = data.getAsJsonArray();
                    stages.add(new Recipe(output.get(), e.get(0).getAsInt(), e.get(1).getAsInt(),
                            e.get(2).getAsInt(), e.get(3).getAsInt(), e.get(4).getAsInt(), e.get(5).getAsInt()));
                }
                list.add(new Line(SlurryRecipes.matches(row.get("ingredient")), row.get("feature").getAsString(),
                        List.copyOf(stages)));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot load refinery lines", e);
        }
        return List.copyOf(list);
    }

    public static boolean accepts(ItemStack ore) { return recipe(null, ore, 2) != null; }

    public static @Nullable Recipe recipe(@Nullable ServerLevel world, ItemStack ore, int tier) {
        if (tier < 1 || tier > 5 || ore.isEmpty() || !ore.getComponentsPatch().isEmpty()
                || !JugcraftConfig.isFeatureEnabled("machines")) return null;
        for (var line : LINES) {
            if (!line.accepts.test(ore) || !JugcraftConfig.isFeatureEnabled(line.feature)) continue;
            if (tier > 1) return line.levels.get(tier - 2);
            if (world == null) return null;
            var probe = new SingleRecipeInput(ore.copyWithCount(1));
            var result = world.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, probe, world)
                    .map(recipe -> recipe.value().assemble(probe)).orElse(ItemStack.EMPTY);
            if (result.isEmpty() || !result.getComponentsPatch().isEmpty()) return null;
            return new Recipe(result.getItem(), 1, result.getCount(), 0, 0, 0, 0);
        }
        return null;
    }

    public static int ticks(int tier, int accelerators) {
        return Math.max(1, (int)Math.round(50 * (tier - 1) * Math.pow(50, -accelerators / 8.0)));
    }
}
