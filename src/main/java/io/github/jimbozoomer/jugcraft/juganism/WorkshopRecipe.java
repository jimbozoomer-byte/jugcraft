package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.machine.MachineRecipe.Byproduct;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** A counted input plus an optional priced infusion. Power is charged only while advancing. */
public final class WorkshopRecipe extends SingleItemRecipe {
    private static final java.util.Map<RecipeType<WorkshopRecipe>, Juganism.Station> STATIONS =
            new java.util.IdentityHashMap<>();
    public static final RecipeType<WorkshopRecipe> INFUSING = type("metallurgic_infusing", Juganism.Station.INFUSER);
    public static final RecipeType<WorkshopRecipe> COMPRESSING = type("compressing", Juganism.Station.COMPRESSOR);
    public static final RecipeType<WorkshopRecipe> INJECTING = type("injecting", Juganism.Station.INJECTOR);
    public static final RecipeType<WorkshopRecipe> PURIFYING = type("purifying", Juganism.Station.PURIFIER);
    public static final RecipeType<WorkshopRecipe> ENRICHING = type("enriching", Juganism.Station.CHAMBER);
    public static final RecipeType<WorkshopRecipe> CRUSHING = type("juganism_crushing", Juganism.Station.CRUSHER);
    public static final RecipeType<WorkshopRecipe> PLANTING = type("juganism_planting", Juganism.Station.PLANTER);
    public static final RecipeType<WorkshopRecipe> RECYCLING = type("juganism_recycling", Juganism.Station.RECYCLER);
    public static final RecipeType<WorkshopRecipe> LATHING = type("juganism_lathing", Juganism.Station.LATHE);
    public static final RecipeType<WorkshopRecipe> ROLLING = type("juganism_rolling_mill", Juganism.Station.ROLLING_MILL);
    public static final RecipeType<WorkshopRecipe> SAWING = type("juganism_sawing", Juganism.Station.SAWMILL);
    private static final java.util.Map<RecipeType<WorkshopRecipe>, RecipeSerializer<WorkshopRecipe>> SERIALIZERS =
            new java.util.IdentityHashMap<>();
    private final RecipeType<WorkshopRecipe> type;
    public final float chance;
    public final int count;
    public final int ticks;
    public final Infusion material;
    public final int units;
    public final Optional<Byproduct> secondary;

    private WorkshopRecipe(RecipeType<WorkshopRecipe> type, Recipe.CommonInfo info, Ingredient input, ItemStackTemplate result, int count,
                           int ticks, Infusion material, int units, Optional<Byproduct> secondary, float chance) {
        super(info, input, result);
        this.type = type;
        this.count = count;
        this.ticks = ticks;
        this.material = material;
        this.units = units;
        this.secondary = secondary;
        this.chance = chance;
    }

    public ItemStackTemplate output() { return result(); }

    /** Concrete feed for guide grids. A player can also spend credit from an earlier batch. */
    public int feedCount() {
        return material.fuels.isEmpty() ? 0 : Math.ceilDiv(units, material.fuels.getFirst().units());
    }

    public Ingredient feedExample() {
        if (material.fuels.isEmpty()) throw new IllegalStateException(material.title + " has no solid feed");
        return Ingredient.of(material.fuels.getFirst().item());
    }

    @Override public boolean matches(SingleRecipeInput input, Level level) {
        return input.item().getCount() >= count && super.matches(input, level);
    }
    @Override public RecipeSerializer<WorkshopRecipe> getSerializer() {
        return SERIALIZERS.get(type);
    }
    @Override public RecipeType<WorkshopRecipe> getType() {
        return type;
    }
    @Override public String group() { return ""; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.CRAFTING_MISC; }

    public Juganism.Station station() { return STATIONS.get(type); }

    private static RecipeType<WorkshopRecipe> type(String name, Juganism.Station station) {
        RecipeType<WorkshopRecipe> key = new RecipeType<>() {
            @Override public String toString() { return "jugcraft:" + name; }
        };
        STATIONS.put(key, station);
        return key;
    }

    static void register() {
        register("metallurgic_infusing", INFUSING);
        register("enriching", ENRICHING);
        register("purifying", PURIFYING);
        register("injecting", INJECTING);
        register("compressing", COMPRESSING);
        register("juganism_crushing", CRUSHING);
        register("juganism_sawing", SAWING);
        register("juganism_planting", PLANTING);
        register("juganism_recycling", RECYCLING);
        register("juganism_lathing", LATHING);
        register("juganism_rolling_mill", ROLLING);
    }

    private static void register(String name, RecipeType<WorkshopRecipe> type) {
        Registry.register(BuiltInRegistries.RECIPE_TYPE, Jugcraft.id(name), type);
        var station = STATIONS.get(type);
        boolean infused = station.hasGasPort();
        var feed = Infusion.CODEC.validate(m -> infused && station.acceptsMaterial(m)
                ? com.mojang.serialization.DataResult.success(m)
                : com.mojang.serialization.DataResult.error(() -> "Invalid feed " + m.id + " for " + name));
        var material = infused ? feed.fieldOf("infusion") : com.mojang.serialization.MapCodec.unit(Infusion.NONE);
        var units = infused ? Codec.intRange(1, 1_000).fieldOf("units") : com.mojang.serialization.MapCodec.unit(0);
        var chance = type == RECYCLING ? Codec.floatRange(0, 1).fieldOf("chance") : com.mojang.serialization.MapCodec.unit(1f);
        StreamCodec<RegistryFriendlyByteBuf, Float> chanceStream = type == RECYCLING
                ? ByteBufCodecs.FLOAT.cast() : StreamCodec.unit(1f);
        var secondary = type == SAWING || type == PLANTING ? Byproduct.CODEC.optionalFieldOf("secondary")
                : com.mojang.serialization.MapCodec.unit(Optional.<Byproduct>empty());
        var codec = RecordCodecBuilder.<WorkshopRecipe>mapCodec(i -> i.group(
                Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                Ingredient.CODEC.fieldOf("ingredient").forGetter(SingleItemRecipe::input),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(WorkshopRecipe::output),
                Codec.intRange(1, 64).optionalFieldOf("input_count", 1).forGetter(r -> r.count),
                Codec.intRange(1, 32_767).optionalFieldOf("time", 200).forGetter(r -> r.ticks),
                material.forGetter(r -> r.material), units.forGetter(r -> r.units), secondary.forGetter(r -> r.secondary),
                chance.forGetter(r -> r.chance)
        ).apply(i, (info, in, out, n, time, key, cost, by, rate) -> new WorkshopRecipe(type, info, in, out, n, time, key, cost, by, rate)));
        StreamCodec<RegistryFriendlyByteBuf, WorkshopRecipe> stream = StreamCodec.composite(
                Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
                Ingredient.CONTENTS_STREAM_CODEC, SingleItemRecipe::input,
                ItemStackTemplate.STREAM_CODEC, WorkshopRecipe::output,
                ByteBufCodecs.VAR_INT, r -> r.count,
                ByteBufCodecs.VAR_INT, r -> r.ticks,
                ByteBufCodecs.STRING_UTF8, r -> r.material.id,
                ByteBufCodecs.VAR_INT, r -> r.units,
                ByteBufCodecs.optional(Byproduct.STREAM_CODEC), r -> r.secondary,
                chanceStream, r -> r.chance,
                (info, in, out, n, time, key, cost, by, rate) ->
                        new WorkshopRecipe(type, info, in, out, n, time, Infusion.byName(key), cost, by, rate));
        SERIALIZERS.put(type, Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Jugcraft.id(name), new RecipeSerializer<>(codec, stream)));
    }
}
