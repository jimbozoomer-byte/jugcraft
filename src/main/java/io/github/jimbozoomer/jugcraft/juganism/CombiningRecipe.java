package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import java.util.EnumMap;
import java.util.Optional;
import io.github.jimbozoomer.jugcraft.machine.MachineInput;
import io.github.jimbozoomer.jugcraft.machine.MultiMachineRecipe.Part;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The main ingredient belongs to one lane. Other inputs are shared across the machine. */
public record CombiningRecipe(Station station, Recipe.CommonInfo info, Ingredient main, int count, Part extra,
                              Optional<Part> third, ItemStackTemplate result, int ticks) implements Recipe<MachineInput> {
    private static final Map<Station, RecipeType<CombiningRecipe>> TYPES = new EnumMap<>(Station.class);
    private static final Map<Station, RecipeSerializer<CombiningRecipe>> SERIALIZERS = new EnumMap<>(Station.class);

    static void register() {
        register(Station.COMBINER, "combining");
        register(Station.STAMPER, "juganism_stamping");
        register(Station.PRESSER, "juganism_pressing");
    }

    private static void register(Station station, String name) {
        var id = Jugcraft.id(name);
        var type = new RecipeType<CombiningRecipe>() {
            @Override public String toString() { return id.toString(); }
        };
        TYPES.put(station, Registry.register(BuiltInRegistries.RECIPE_TYPE, id, type));
        var part = Part.CODEC.validate(p -> p.count() > 0 && p.count() <= 64
                ? com.mojang.serialization.DataResult.success(p)
                : com.mojang.serialization.DataResult.error(() -> "Shared input must fit one stack"));
        com.mojang.serialization.MapCodec<Optional<Part>> third = station == Station.PRESSER
                ? part.fieldOf("third_input").xmap(Optional::of, Optional::orElseThrow)
                : com.mojang.serialization.MapCodec.unit(Optional.empty());
        StreamCodec<RegistryFriendlyByteBuf, Optional<Part>> wire = station == Station.PRESSER
                ? Part.STREAM_CODEC.map(Optional::of, Optional::orElseThrow) : StreamCodec.unit(Optional.empty());
        var codec = RecordCodecBuilder.<CombiningRecipe>mapCodec(i -> i.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(CombiningRecipe::info),
                Ingredient.CODEC.fieldOf("ingredient").forGetter(CombiningRecipe::main),
                Codec.intRange(1, 64).optionalFieldOf("input_count", 1).forGetter(CombiningRecipe::count),
                part.fieldOf("extra_input").forGetter(CombiningRecipe::extra),
                third.forGetter(CombiningRecipe::third),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(CombiningRecipe::result),
                Codec.intRange(1, 32_767).optionalFieldOf("time", 200).forGetter(CombiningRecipe::ticks)
        ).apply(i, (info, input, n, feed, last, output, time) ->
                new CombiningRecipe(station, info, input, n, feed, last, output, time)));
        // No extra bytes on the original two-slot Combiner protocol.
        StreamCodec<RegistryFriendlyByteBuf, CombiningRecipe> stream = StreamCodec.composite(
                Recipe.CommonInfo.STREAM_CODEC, CombiningRecipe::info,
                Ingredient.CONTENTS_STREAM_CODEC, CombiningRecipe::main,
                ByteBufCodecs.VAR_INT, CombiningRecipe::count,
                Part.STREAM_CODEC, CombiningRecipe::extra, wire, CombiningRecipe::third,
                ItemStackTemplate.STREAM_CODEC, CombiningRecipe::result,
                ByteBufCodecs.VAR_INT, CombiningRecipe::ticks,
                (info, input, n, feed, last, output, time) -> new CombiningRecipe(station, info, input, n, feed, last, output, time));
        SERIALIZERS.put(station, Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, new RecipeSerializer<>(codec, stream)));
    }

    @Override public boolean matches(MachineInput input, Level level) {
        if (input.size() != (third.isPresent() ? 3 : 2) || input.getItem(0).getCount() < count || !main.test(input.getItem(0))
                || input.getItem(1).getCount() < extra.count() || !extra.ingredient().test(input.getItem(1))) return false;
        return third.isEmpty() || input.getItem(2).getCount() >= third.get().count() && third.get().ingredient().test(input.getItem(2));
    }
    @Override public ItemStack assemble(MachineInput input) { return result.create(); }
    @Override public boolean showNotification() { return info.showNotification(); }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<CombiningRecipe> getSerializer() { return SERIALIZERS.get(station); }
    @Override public RecipeType<CombiningRecipe> getType() { return TYPES.get(station); }
    @Override public PlacementInfo placementInfo() {
        return PlacementInfo.create(third.isPresent() ? List.of(main, extra.ingredient(), third.get().ingredient())
                : List.of(main, extra.ingredient()));
    }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }

    // Hoppers ask about partial stacks before the second input exists. Index once per recipe reload.
    record Entry(String id, CombiningRecipe recipe) {}
    static final class Index {
        private final Map<Item, List<Entry>> mains = new IdentityHashMap<>();
        private final List<Entry> all = new ArrayList<>();

        Index(RecipeManager recipes, Station station) {
            for (var holder : recipes.getRecipes()) {
                if (!(holder.value() instanceof CombiningRecipe recipe) || recipe.station != station) continue;
                var entry = new Entry(holder.id().identifier().toString(), recipe);
                all.add(entry);
                recipe.main.items().forEach(h -> mains.computeIfAbsent(h.value(), key -> new ArrayList<>()).add(entry));
            }
            mains.values().forEach(rows -> rows.sort(Comparator.comparing(Entry::id)));
        }

        boolean main(ItemStack stack) { return mains.containsKey(stack.getItem()); }

        /** Insertion may start with any one of the three inputs. Never accept an incompatible partner. */
        boolean accepts(ItemStack input, ItemStack feed, ItemStack third) {
            var rows = input.isEmpty() ? all : mains.get(input.getItem());
            if (rows == null) return false;
            for (var row : rows) {
                var recipe = row.recipe;
                if (!feed.isEmpty() && !recipe.extra.ingredient().test(feed)) continue;
                if (third.isEmpty() || recipe.third.isPresent() && recipe.third.get().ingredient().test(third)) return true;
            }
            return false;
        }

        @Nullable Entry match(ItemStack input, ItemStack feed, ItemStack third) {
            var rows = mains.get(input.getItem());
            if (rows == null || feed.isEmpty()) return null;
            for (var row : rows) {
                var recipe = row.recipe;
                if (recipe.extra.ingredient().test(feed) && (recipe.third.isEmpty()
                        || !third.isEmpty() && recipe.third.get().ingredient().test(third))) return row;
            }
            return null;
        }
    }

    private static final Map<RecipeManager, Map<Station, Index>> INDEX = new java.util.WeakHashMap<>();
    static Index index(ServerLevel level, Station station) {
        var recipes = level.getServer().getRecipeManager();
        var indexes = INDEX.computeIfAbsent(recipes, ignored -> new EnumMap<>(Station.class));
        return indexes.computeIfAbsent(station, kind -> new Index(recipes, kind));
    }
    static void invalidate() { INDEX.clear(); }
}
