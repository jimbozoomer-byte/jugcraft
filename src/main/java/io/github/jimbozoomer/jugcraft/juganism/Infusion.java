package io.github.jimbozoomer.jugcraft.juganism;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

/** CORE chemical_conversion amounts. Enriched feed is worth 80 units, independent of the JE buffer. */
public enum Infusion {
    NONE("none", "None"),
    REDSTONE("redstone", "Redstone"),
    CARBON("carbon", "Carbon"),
    DIAMOND("diamond", "Diamond"),
    OBSIDIAN("refined_obsidian", "Refined Obsidian"),
    OXYGEN("oxygen", "Oxygen"),
    OSMIUM("osmium", "Osmium"),
    HYDROGEN_CHLORIDE("hydrogen_chloride", "HCl"),
    BIO("bio", "Bio"),
    FUNGI("fungi", "Fungi"),
    GOLD("gold", "Gold"),
    TIN("tin", "Tin"),
    WATER_VAPOR("water_vapor", "Water vapor"),
    NUTRIENT("nutrient_solution_gas", "Nutrients"),
    UU("uu_matter_gas", "UU-Matter"),
    ANTIMATTER("antimatter", "Antimatter");

    /** The same registered fluid is used for the machine port and the factory planner. */
    public net.minecraft.world.level.material.Fluid pipeFluid() {
        return switch (this) {
            case OXYGEN -> PetroFluids.OXYGEN.fluid();
            case ANTIMATTER -> PetroFluids.GASES.get("antimatter").fluid();
            case UU -> PetroFluids.UU_MATTER.fluid();
            case NUTRIENT -> PetroFluids.NUTRIENT_SOLUTION_GAS.fluid();
            case WATER_VAPOR -> PetroFluids.WATER_VAPOR.fluid();
            case HYDROGEN_CHLORIDE -> PetroFluids.HYDROGEN_CHLORIDE.fluid();
            case NONE, OSMIUM -> throw new IllegalArgumentException(id);
            default -> PetroFluids.GASES.get("infusion_" + id).fluid();
        };
    }

    public record Feed(String id, int units) {
        public Item item() {
            return BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));
        }
    }

    private record Charge(Infusion material, int amount) {}
    private static final IdentityHashMap<Item, Charge> CHARGES = new IdentityHashMap<>();
    public final String id;
    public final String title;
    public final List<Feed> fuels;
    public static final Codec<Infusion> CODEC = Codec.STRING.comapFlatMap(name -> {
        Infusion type = byName(name);
        return type == NONE ? DataResult.error(() -> "Unknown workshop infusion " + name) : DataResult.success(type);
    }, type -> type.id);

    private static final class Table {
        private static final Map<String, List<Feed>> FEEDS = load();

        private static Map<String, List<Feed>> load() {
            Map<String, List<Feed>> feeds = new HashMap<>();
            try (var source = Infusion.class.getResourceAsStream("/jugcraft/juganism_conversions.json");
                 var reader = new InputStreamReader(Objects.requireNonNull(source), StandardCharsets.UTF_8)) {
                for (var group : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                    var list = group.getValue().getAsJsonArray().asList().stream().map(element -> {
                        var row = element.getAsJsonArray();
                        return new Feed(row.get(0).getAsString(), row.get(1).getAsInt());
                    }).toList();
                    if (list.isEmpty() || list.stream().anyMatch(f -> f.units <= 0))
                        throw new IllegalStateException("Invalid workshop conversion " + group.getKey());
                    feeds.put(group.getKey(), list);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read workshop conversions", e);
            }
            return Map.copyOf(feeds);
        }
    }

    Infusion(String id, String title) {
        this.id = id;
        this.title = title;
        this.fuels = id.equals("none") || id.equals("antimatter") || id.equals("water_vapor") || id.equals("nutrient_solution_gas") ? List.of()
                : Objects.requireNonNull(Table.FEEDS.get(id), id);
    }

    public static Infusion byName(String name) {
        for (Infusion type : values()) if (type.id.equals(name)) return type;
        return NONE;
    }

    private static final IdentityHashMap<Item, Integer> POWER = new IdentityHashMap<>();

    public static int energyPerDust() {
        return POWER.getOrDefault(net.minecraft.world.item.Items.REDSTONE, 0);
    }

    /** Only an explicit click on a JE meter can spend this item as power. */
    public static int energyValue(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return 0;
        return POWER.getOrDefault(stack.getItem(), 0);
    }

    private static final IdentityHashMap<Item, Integer> ACID = new IdentityHashMap<>();

    public static int acidValue(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()
                || !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("sulfur")) return 0;
        return ACID.getOrDefault(stack.getItem(), 0);
    }

    private static void bindMeter(String name, IdentityHashMap<Item, Integer> values) {
        for (Feed feed : Table.FEEDS.get(name)) {
            Item item = feed.item();
            if (item == net.minecraft.world.item.Items.AIR || values.put(item, feed.units) != null)
                throw new IllegalStateException("Invalid " + name + " input " + feed.id);
        }
    }

    static void bind() {
        bindMeter("energy", POWER);
        bindMeter("sulfuric_acid", ACID);
        for (Infusion type : values()) {
            for (Feed fuel : type.fuels) {
                Item item = fuel.item();
                if (item == net.minecraft.world.item.Items.AIR || CHARGES.put(item, new Charge(type, fuel.units)) != null) {
                    throw new IllegalStateException("Invalid infusion feed " + fuel.id);
                }
            }
        }
    }

    public static Infusion of(ItemStack stack) {
        Charge charge = CHARGES.get(stack.getItem());
        return charge == null || (charge.material == UU && !stack.getComponentsPatch().isEmpty()) ? NONE : charge.material;
    }

    public int value(ItemStack stack) {
        Charge charge = CHARGES.get(stack.getItem());
        return charge != null && charge.material == this && (this != UU || stack.getComponentsPatch().isEmpty()) ? charge.amount : 0;
    }
}
