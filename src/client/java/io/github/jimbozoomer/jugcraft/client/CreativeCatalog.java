package io.github.jimbozoomer.jugcraft.client;

import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;

/** A per-screen index over the actual permitted search stacks, including component variants.
 * A candle can be both a light and a holiday decoration. Never invent stacks from the registry.
 */
public final class CreativeCatalog {
    public enum Group {
        ALL("All", Items.COMPASS, ""),
        WINTER("Winter", Items.SNOW_BLOCK, "christmas coquette bluebell sugarplum winter yuletide festive holiday holly mistletoe santa rudolph reindeer sleigh sled stocking gingerbread peppermint snow snowflake snowman nutcracker krampus tinsel wreath garland ornament bauble yule advent frosted icicle ice cocoa"),
        HOME("Furniture", Items.BOOKSHELF, "sofa couch chair armchair bench seat stool table desk bed cot nightstand dresser wardrobe closet shelf bookshelf cabinet cupboard drawer storage chest rug carpet mat curtain blinds cushion pillow mirror clock bath bathtub shower basin sink toilet vanity furniture tapestry chandelier lamp"),
        KITCHEN("Kitchen", Items.CAULDRON, "kitchen pantry sink counter cupboard cabinet fridge freezer oven stove microwave kettle toaster pot pan crock cutting cutlery bowl plate crockery mug cup jar bottle teapot saucepan mixer dishwasher"),
        FOOD("Food", Items.CAKE, "food meal drink soda juice coffee cocoa tea chocolate candy cookie cake pie bread sandwich soup stew pizza sushi jam jelly pastry salad milk latte cocktail ale"),
        BUILD("Build", Items.BRICKS, "brick bricks tile tiles slab stairs wall planks log wood beam post pillar column trim floor roof shingles shingle siding panel panels wallpaper molding moulding cornice railing fence gate door trapdoor window glass pane concrete terracotta stone cobble cobblestone block paver paving arch"),
        LIGHT("Lights", Items.LANTERN, "light lights lamp lantern torch candle candles chandelier sconce bulb neon glow spotlight fairy nightlight candelabra lampshade"),
        GARDEN("Garden", Items.POPPY, "garden shrub tree sapling leaves flower flowers bouquet planter plant potted pot grass vine vines fern hedge seed seeds rose lily tulip orchid daisy mushroom moss fountain birdbath"),
        MAGIC("Magic", Items.ENCHANTED_BOOK, "magic magical nouveau ars spell glyph composer scribe scribes mana source ritual arcane wand rune runic enchanting enchanted enchantment potion alchemy alchemical grimoire spellbook scroll familiar botanical"),
        TRAVEL("Travel", Items.OAK_BOAT, "vehicle car truck van boat raft yacht ship ferry kayak canoe train rail minecart plane aircraft airship helicopter bike snowbike snowmobile sled sleigh mount saddle wheel racing glider"),
        TECH("Machines", Items.PISTON, "machine machines generator power energy engine motor factory turbine gear press pump pipe wire cable belt tank furnace battery charger conveyor crusher reactor computer monitor redstone piston switch lever hopper sensor"),
        PETS("Creatures", Items.WOLF_SPAWN_EGG, "spawn pet companion animal guard soldier plush plushie kennel aquarium terrarium feeder collar stable");

        public final String title;
        public final Item icon;
        final Set<String> terms;

        Group(String title, Item icon, String words) {
            this.title = title;
            this.icon = icon;
            terms = Set.of(words.split(" "));
        }
    }

    private static final Pattern BREAK = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final List<Set<String>> ALIASES = List.of(
            Set.of("couch","sofa","settee"), Set.of("rug","carpet","mat"),
            Set.of("fridge","refrigerator"), Set.of("cupboard","cabinet"),
            Set.of("shelf","shelves","shelving"), Set.of("lamp","lighting","light","lights","lantern","sconce"),
            Set.of("christmas","xmas","yuletide","coquette","festive"),
            Set.of("coquette","pastel","sugarplum","bluebell","christmas"), Set.of("cocoa","chocolate"),
            Set.of("mug","cup"), Set.of("candy","sweet","sweets"),
            Set.of("curtain","curtains","drapes"), Set.of("sled","sledge","toboggan"),
            Set.of("nouveau","ars","glyph","spell","composer"), Set.of("boat","raft","skiff"),
            Set.of("drawer","drawers"), Set.of("gray","grey"), Set.of("ornament","bauble"),
            Set.of("bookcase","bookshelf"), Set.of("stairs","stair"), Set.of("bricks","brick"));

    private record Entry(EnumSet<Group> groups, String words, String family, String label, int winterOrder) {}
    private final Map<Item,Entry> index = new IdentityHashMap<>();

    private static String words(String s) {
        return BREAK.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
    }

    private Entry entry(ItemStack stack) {
        return index.computeIfAbsent(stack.getItem(), item -> {
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            String label = words(item.getName(stack).getString());
            String text = words(path) + " " + label;
            var tokens = new HashSet<>(Arrays.asList(text.split(" ")));
            var groups = EnumSet.of(Group.ALL);
            String family = "";
            for (Group group : Group.values()) {
                if (!Collections.disjoint(tokens,group.terms)) groups.add(group);
            }
            boolean pastel = path.startsWith("coquette_") || path.startsWith("bluebell_") || path.startsWith("sugarplum_");
            boolean chocolate = path.startsWith("chocolate_shop_");
            if (pastel || chocolate) groups.add(Group.WINTER);
            boolean furnishing = item instanceof BlockItem bi && bi.getBlock() instanceof
                    io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
            if (furnishing) groups.add(Group.HOME);
            if (chocolate || path.startsWith("bluebell_")) {
                if (!furnishing) groups.add(Group.BUILD);
                groups.remove(Group.FOOD);
            }
            if (item.components().has(DataComponents.FOOD)) groups.add(Group.FOOD);
            if (item instanceof SpawnEggItem) groups.add(Group.PETS);
            for (String part : path.split("_")) {
                for (Group group : groups) if (group.terms.contains(part)) family = part;
            }
            StringBuilder keys = new StringBuilder(text);
            if (path.startsWith("citadel_") || path.startsWith("millworks_")) {
                groups.add(Group.BUILD);
                keys.append(path.startsWith("citadel_") ? " castle medieval keep fortress abbey heraldry" : " industrial factory workshop warehouse base");
            }
            if (path.startsWith("fair_")) {
                keys.append(" county fair animal show farm livestock star bred");
                groups.add(Group.GARDEN);
                if (path.endsWith("_toy")) keys.append(" plush stuffed");
                if (path.endsWith("_rosette")) keys.append(" prize ribbon");
                if (path.endsWith("_weave")) groups.add(Group.BUILD);
                else groups.add(Group.HOME);
            }
            if (path.startsWith("starfall_")) {
                keys.append(" falling stars meteor meteorite shower astronomy observatory mineral museum stargazing sky glass star iron");
                groups.add(Group.BUILD);
                groups.add(Group.MAGIC);
                if (path.contains("_lamp") || path.contains("_drop_") || path.endsWith("_chandelier") || path.endsWith("_orrery"))
                    groups.add(Group.LIGHT);
            }
            if (path.startsWith("railway_")) {
                keys.append(" train railroad station platform depot rail travel timetable");
                groups.add(Group.BUILD);
                groups.add(Group.TRAVEL);
                if (Set.of("railway_station_bed","railway_signal","railway_loader","railway_unloader","railway_board","railway_clock").contains(path))
                    groups.add(Group.TECH);
                else groups.add(Group.HOME);
                if (path.equals("railway_lamp") || path.equals("railway_pendant")) groups.add(Group.LIGHT);
            }
            if (path.startsWith("tidal_")) {
                keys.append(" harbor harbour coast nautical maritime dock pier seaside tideworks");
                groups.add(Group.BUILD);
                if (Set.of("tidal_generator","tidal_gauge","tidal_bell").contains(path)) {
                    groups.add(Group.TECH);
                    keys.append(" tide moon forecast almanac");
                } else groups.add(Group.HOME);
                if (Set.of("tidal_buoy","tidal_port","tidal_starboard","tidal_leading","tidal_lighthouse").contains(path))
                    groups.add(Group.LIGHT);
            }
            if (pastel) keys.append(" girl christmas pastel xmas holiday coquette");
            if (tokens.contains("bluebell")) keys.append(" light blue powder blue");
            if (chocolate) keys.append(" candy confection bakery chocolate shop");
            if (path.startsWith("krampus_")) keys.append(" krampus hollow evil christmas");
            if (chocolate) keys.append(" chocolatier chocolate shop cocoa");
            if (path.startsWith("ice_racing_boat_") || path.startsWith("ice_race_")) {
                groups.add(Group.TRAVEL);
                keys.append(" ice race racing track circuit boat");
                if (path.startsWith("ice_racing_boat_")) keys.append(" kart cc racer speed");
                if (path.equals("ice_race_start") || path.equals("ice_race_split")) keys.append(" checkered stripe checkpoint track marking");
                if (path.endsWith("_cup")) keys.append(" trophy podium");
            }
            for (var aliases : ALIASES) {
                if (!Collections.disjoint(tokens,aliases)) for (String alias : aliases) keys.append(' ').append(alias);
            }
            int priority = pastel ? 0 : tokens.contains("christmas") || tokens.contains("krampus") ? 1 : chocolate ? 2 : 3;
            return new Entry(groups, keys.toString(), family, label, priority);
        });
    }

    /** Keep vanilla tooltip matches, tags, namespaces and variant order. Only widen plain word searches. */
    public void filter(List<ItemStack> hits, Collection<ItemStack> available, Group group, String query) {
        String text = query.strip();
        boolean literal = text.startsWith("#") || text.contains(":");
        if (group != Group.ALL) hits.removeIf(stack -> !entry(stack).groups.contains(group));
        var order = Comparator.comparingInt((ItemStack s) -> group == Group.WINTER ? entry(s).winterOrder : 0)
                .thenComparing(s -> entry(s).family).thenComparing(s -> entry(s).label);
        if (group != Group.ALL) hits.sort(order);
        if (literal || text.length() < 2) return;
        String normalized = words(text);
        if (normalized.isBlank()) return;
        String[] terms = normalized.split(" ");
        var extras = new ArrayList<ItemStack>();
        var seen = ItemStackLinkedSet.createTypeAndComponentsSet();
        seen.addAll(hits);
        next: for (ItemStack stack : available) {
            Entry e = entry(stack);
            if (!e.groups.contains(group)) continue;
            for (String term : terms) if (!e.words.contains(term)) continue next;
            if (seen.add(stack)) extras.add(stack);
        }
        extras.sort(order);
        hits.addAll(extras);
    }
}
