package io.github.jimbozoomer.jugcraft.guide;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/** Plain search terms shared by JEI and the Field Guide. No registry names or saved data change. */
public enum ContentFamily {
    MATERIALS("JugFactory", "metallurgy", "prospecting"),
    MACHINES("JugFactory", "industry", "machines"),
    JUGANISM("JugFactory", "JUGANISM"),
    JIMTA("JugFactory", "jimtafacts", "industry"),
    FLUIDS("JugFactory", "petrochemistry"),
    ARMORY("JugAdventure", "armory"),
    POWER("JugFactory", "electricity"),
    TRANSPORT("JugFactory", "logistics", "storage"),
    CIRCUITS("JugFactory", "electronics", "automation"),
    SPACE("JugAdventure", "rocketry", "spaceflight"),
    CONSTRUCTION("JugBuild", "construction"),
    AIRCRAFT("JugFactory", "aeronautic", "aircraft"),
    FURNITURE("JugBuild", "furniture", "decor"),
    VEHICLES("JugFactory", "vehicles"),
    FARM("JugLife", "farming", "agriculture"),
    GEOLOGY("JugFactory", "prospecting", "geology"),
    KINETICS("JugFactory", "kinetics", "engineering"),
    TOOLS("JugAdventure", "equipment"),
    PHARMACY("JugLife", "pharmacology"),
    CLOCKWORK("JugAdventure", "clockwork", "Meridian"),
    TOWN("JugLife", "township"),
    CHRISTMAS("JugBuild", "Christmas", "winter"),
    KRAMPUS("JugAdventure", "Krampus", "winter"),
    LAIRS("JugAdventure", "expeditions", "bosses"),
    STYX("JugMagic", "Styx"),
    DRONES("JugFactory", "drones", "aeronautic"),
    TOWER("JugFactory", "drone tower", "engineering"),
    KITCHEN("JugBuild", "kitchen", "furniture"),
    WOOD("JugBuild", "woodworking", "timber"),
    CAVERNS("JugAdventure", "caverns"),
    GARDEN("JugBuild", "landscape", "garden"),
    HOLIDAY("JugBuild", "holidayworks", "festive"),
    ALCHEMY("JugMagic", "transmutation", "alchemy"),
    BLUEPRINTS("JugBuild", "blueprints"),
    WORLD("JugAdventure", "exploration"),
    WILDLIFE("JugLife", "menagerie", "wildlife"),
    MOUNTS("JugLife", "mounts"),
    MAGIC("JugMagic", "spellcraft"),
    NOUVEAU("JugMagic", "Nouveau"),
    TREASURE("JugAdventure", "treasure"),
    WINGS("JugAdventure", "wings"),
    FISHING("JugLife", "aquaculture", "fishing"),
    PIRATES("JugAdventure", "pirates"),
    BOTANY("JugMagic", "Jugtania", "botany"),
    ARCANE("JugMagic", "arcane"),
    NETWORK("JugFactory", "digital", "storage"),
    COMPUTERS("JugFactory", "computing"),
    GAMES("JugLife", "tabletop");

    private final List<String> aliases;
    private final String keywords;

    ContentFamily(String... aliases) {
        this.aliases = List.of(aliases);
        keywords = String.join(" ", aliases);
    }
    public String keywords() { return keywords; }
    public List<String> aliases() { return aliases; }
    public String group() { return aliases.getFirst(); }
    public String topic() { return aliases.get(1); }

    private static final Map<Item, ContentFamily> ITEMS = new IdentityHashMap<>();
    private static final Map<Fluid, ContentFamily> LIQUIDS = new IdentityHashMap<>();

    public static @Nullable ContentFamily of(Item item) { return ITEMS.get(item); }
    public static @Nullable ContentFamily of(Fluid fluid) { return LIQUIDS.get(fluid); }

    // Shared parts registered before the workshop, or in the fluid catalog.
    private static final Set<String> WORKSHOP = Set.of(
            "basic_circuit", "advanced_circuit", "elite_circuit", "ultimate_circuit",
            "steel_casing", "steel_ingot", "steel_dust", "steel_block", "osmium_ingot",
            "osmium_dust", "osmium_block", "raw_osmium", "osmium_ore", "deepslate_osmium_ore",
            "infused_alloy", "reinforced_alloy", "atomic_alloy", "enriched_iron",
            "redstone_alloy", "bronze_blend", "bio_fuel", "hdpe_pellets", "sulfur_dust",
            "oxygen", "hydrogen", "hydrogen_chloride", "sulfur_dioxide", "sulfur_trioxide",
            "brine", "lithium", "deuterium", "heavy_water", "steam", "ethene", "ethylene",
            "chlorine", "sodium", "sulfuric_acid", "water_vapor", "salt", "nutritional_paste");

    private static boolean shared(String path) {
        if (path.endsWith("_bucket")) path = path.substring(0, path.length() - 7);
        if (path.startsWith("flowing_")) path = path.substring(8);
        return WORKSHOP.contains(path) || path.endsWith("_slurry") || path.startsWith("pigment_")
                || path.startsWith("infusion_") || path.endsWith("_vapor") || path.startsWith("liquid_");
    }

    // A few large collections install several unrelated themes in one call.
    private static final Set<String> DECOR = Set.of("bluebell", "chocolate", "cider", "citadel", "college",
            "coquette", "cottage", "cream", "den", "dome", "folio", "kettle", "kitchen", "market", "milkglass",
            "nightbloom", "orchard", "oriel", "patternshop", "rosebow", "stable", "starfall", "sugartea",
            "sunline", "tidal", "vanity", "vesper", "works", "yard");
    private static final Set<String> EXCHANGE = Set.of("philosophers_stone", "assayers_scale", "assay_glass",
            "alchemical_chest", "alchemical_coal", "alchemy_tome", "alchemy_manual", "swiftwolf_rending_gale");

    private ContentFamily specialize(String path) {
        int end = path.indexOf('_');
        String line = end < 0 ? path : path.substring(0, end);
        return switch (this) {
            case MATERIALS, MACHINES, FLUIDS -> shared(path) ? JUGANISM : this;
            case CHRISTMAS -> line.equals("millworks") ? CONSTRUCTION : DECOR.contains(line) ? FURNITURE : this;
            case CONSTRUCTION -> switch (line) {
                case "furnitureworks", "homeworks" -> FURNITURE;
                case "holidayworks" -> HOLIDAY;
                default -> this;
            };
            case FARM -> {
                if (path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_planks")) yield WOOD;
                if (path.endsWith("_cabinet") || path.endsWith("_counter")) yield KITCHEN;
                if (path.endsWith("_settle") || path.endsWith("_chair") || path.endsWith("_bed")
                        || path.endsWith("_chandelier") || path.endsWith("_clock")) yield FURNITURE;
                yield this;
            }
            case WILDLIFE -> switch (line) {
                case "landscape" -> GARDEN;
                case "household" -> KITCHEN;
                case "cavern" -> CAVERNS;
                default -> this;
            };
            case MAGIC -> EXCHANGE.contains(path) || path.endsWith("_alchemical_bag") || path.startsWith("klein_")
                    || path.startsWith("transmutation_") || path.startsWith("collector_mk") || path.startsWith("relay_mk")
                    || path.startsWith("condenser_mk") || path.startsWith("dark_matter") || path.startsWith("red_matter")
                    || path.startsWith("aeternalis_fuel") ? ALCHEMY : this;
            default -> this;
        };
    }

    /**
     * A registration boundary labels only the entries added since the previous one. The raw cursor
     * is local to bootstrap. Identity keys still work after the server remaps registry ids on join.
     */
    public static final class Indexer {
        private int itemCursor, fluidCursor;

        public void through(ContentFamily family) {
            itemCursor = collect(BuiltInRegistries.ITEM, itemCursor, ITEMS, family);
            fluidCursor = collect(BuiltInRegistries.FLUID, fluidCursor, LIQUIDS, family);
        }

        private static <T> int collect(Registry<T> registry, int start, Map<T, ContentFamily> index,
                                       ContentFamily family) {
            int end = registry.size();
            for (int raw = start; raw < end; raw++) {
                T value = registry.byId(raw);
                if (value == null) continue;
                var id = registry.getKey(value);
                if (id == null || !Jugcraft.MOD_ID.equals(id.getNamespace())) continue;
                index.put(value, family.specialize(id.getPath()));
            }
            return end;
        }
    }
}
