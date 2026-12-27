package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas.Page;
import io.github.jimbozoomer.jugcraft.concordance.journal.JournalSection;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Goal;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Suggested routes. Lines connect related activities, never grant progress or gate a page. */
final class FieldTrees {
    private FieldTrees() {}

    static void request() {
        if (Minecraft.getInstance().getConnection() == null) return;
        FieldJournalClient.send("read", "");
        JournalClient.request();
    }

    static String quests() {
        String pin = FieldJournalClient.notes().pin();
        return FieldJournal.paths().stream()
                .filter(path -> path.goals().stream().anyMatch(g -> g.id().equals(pin)))
                .map(path -> questTree(path.group())).findFirst().orElse("quests_workshop");
    }

    private static String questTree(String group) {
        return "quests_" + group.toLowerCase(Locale.ROOT);
    }

    static ItemStack icon(String id) {
        var key = id == null || id.isBlank() ? null : Identifier.tryParse(FirstBuilds.key(id));
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return Items.BOOK.getDefaultInstance();
        var stack = BuiltInRegistries.ITEM.getValue(key).getDefaultInstance();
        return stack.isEmpty() ? Items.BOOK.getDefaultInstance() : stack;
    }

    /** Keep the live graph visible behind readers, while giving the text a stable contrast in daylight. */
    static void panel(Screen parent, GuiGraphicsExtractor g, int width, int height, int x, int y, int w, int h, int header, int footer) {
        if (parent instanceof GuideAtlas atlas) atlas.backdrop(g);
        else AtlasArt.grid(g, width / 2, height / 2, width, height);
        g.fill(0, 0, width, height, 0x49101823);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xb4080f1c);
        g.fill(x, y, x + w, y + h, 0xf4252c39);
        g.outline(x - 1, y - 1, w + 2, h + 2, 0xff718197);
        g.fill(x, y, x + w, y + header, 0xff1b222d);
        g.fill(x, y + h - footer, x + w, y + h, 0xff1b222d);
    }

    static void add(GuideAtlas atlas) {
        FirstBuildsScreen.addTrees(atlas);
        journal(atlas);
        projects(atlas);
        workshop(atlas);
        magic(atlas);
        hollow(atlas);
        blackpine(atlas);
    }

    /** The eight selectable skylines of the placed book have the same keys as its wayfinder trails. */
    private static void blackpine(GuideAtlas atlas) {
        var data = BlackpineAtlas.contents();
        var stops = new LinkedHashMap<String, Page>();
        for (Page page : data.stops()) stops.put(page.trail(), page);
        var finds = new LinkedHashMap<String, List<Page>>();
        for (Page page : data.goods()) {
            if (page.group().equals("Supplies and rewards")) stops.put(page.icon().substring("jugcraft:krampus_".length()), page);
            else finds.computeIfAbsent(page.group(), k -> new java.util.ArrayList<>()).add(page);
        }
        var route = atlas.tree("blackpine", "Exploration", "The Long Night", icon("blackpine_atlas"));
        class Route {
            void at(String id, int x, int y, String... links) {
                Page p = stops.get(id);
                blackpinePage(atlas, route, id, p, links);
                route.place(id, x * 33, y * 29);
            }
        }
        var r = new Route();
        r.at("crossing_bell", 0, 0);
        r.at("wayfinder", 0, -2, "crossing_bell");
        r.at("post", 2, 0, "crossing_bell");
        r.at("mill", 2, 2, "post");
        r.at("black_mark", 2, -2, "post");
        r.at("stolen_ribbon", 4, 0, "post", "mill");
        r.at("belfry", 6, 0, "stolen_ribbon");
        r.at("winter_seal", 8, 0, "belfry");
        r.at("rimeheart", 16, -2, "hall");
        r.at("midnight_star", 14, -2, "rimeheart");
        String[] places = {"theatre", "fort", "waxworks", "depot"};
        String[] tokens = {"glass_rose", "brass_key", "living_wick", "false_stamp"};
        String[] rewards = {"glass_slippers", "regent_watch", "kindly_wick", "bottomless_hamper"};
        for (int i = 0; i < places.length; i++) {
            int side = i < 2 ? -1 : 1;
            int dy = side * (i % 2 == 0 ? 6 : 2);
            r.at(places[i], 6, dy, "stolen_ribbon");
            r.at(tokens[i], 8, dy, places[i]);
            r.at(rewards[i], 8, dy + side * 2, tokens[i]);
        }
        r.at("royal_seal", 12, 0, "glass_rose", "brass_key", "living_wick", "false_stamp", "winter_seal");
        r.at("hall", 16, 0, "royal_seal");
        r.at("aurora_bridle", 18, -1, "hall");
        r.at("long_night_crown", 18, 1, "hall");
        route.node("finds", icon("krampus_ledger"), "Hollow finds", "Browse souvenirs, masonry and patrol treasures by source.",
                null, () -> atlas.open("blackpine_finds", ""), "black_mark").place("finds", 66, -116);
        route.node("quests", icon("krampus_standard"), "Hollow quests", "Check collections or pin a goal for the journey.",
                null, () -> atlas.open("quests_hollow", ""), "crossing_bell").place("quests", 0, 58);

        // Fan each collection out from its own hub. Split the larger groups so the medallions stay readable.
        var loot = atlas.tree("blackpine_finds", "Exploration", "Hollow finds", icon("krampus_ledger"));
        loot.node("start", icon("blackpine_atlas"), "The Long Night", "Return to the landmarks and keeper rewards.",
                null, () -> atlas.open("blackpine", "")).place("start", 0, 0);
        int groups = finds.values().stream().mapToInt(pages -> (pages.size() + 7) / 8).sum();
        double step = Math.PI * 2 / groups;
        int hub = (int)Math.ceil(208 / step);
        int n = 0;
        for (var entry : finds.entrySet()) {
            var pages = entry.getValue();
            for (int i = 0; i < pages.size(); i += 8) {
                var batch = pages.subList(i, Math.min(i + 8, pages.size()));
                var first = batch.getFirst();
                double a = n++ * step - Math.PI / 2;
                int cx = (int)Math.round(hub * Math.cos(a)), cy = (int)Math.round(hub * Math.sin(a));
                String key = "finds/" + n;
                String title = entry.getKey() + (pages.size() > 8 ? " " + (i / 8 + 1) : "");
                Page stop = stops.get(first.trail());
                loot.node(key, icon(stop == null ? first.icon() : stop.icon()), title,
                        stop == null ? "Inspect the surrounding items for their sources and recipes." : stop.note(),
                        null, stop == null ? null : () -> atlas.open("blackpine", stop.trail()), "start").place(key, cx, cy);
                for (int k = 0; k < batch.size(); k++) {
                    Page page = batch.get(k);
                    double angle = a + (k - (batch.size() - 1) / 2.0) * Math.PI * 2 / (batch.size() + 1);
                    blackpinePage(atlas, loot, page.icon(), page, key);
                    loot.place(page.icon(), cx + (int)Math.round(77 * Math.cos(angle)), cy + (int)Math.round(77 * Math.sin(angle)));
                }
            }
        }
    }

    private static void blackpinePage(GuideAtlas atlas, GuideAtlas.Tree tree, String id, Page page, String... links) {
        ItemStack stack = icon(page.icon());
        // A souvenir or a landmark can share an icon with an entire collection. Only check individual item goals.
        Goal goal = page.group().equals("Travel") ? null : BlackpineAtlas.contents().goals().stream()
                .filter(p -> p.count() == 1 && p.icon().equals(page.icon()))
                .map(p -> FieldJournal.goal("long_night/" + p.goal())).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        tree.node(id, stack, page.title().isEmpty() ? stack.getHoverName().getString() : page.title(), page.note(),
                goal == null ? null : () -> FieldJournalClient.notes().count(goal) >= goal.total(),
                () -> FieldIndexScreen.openAtlas(atlas, page), links);
    }

    private static final class Trail {
        final GuideAtlas atlas;
        final GuideAtlas.Tree tree;
        final Map<String, String> paths = new LinkedHashMap<>();

        Trail(GuideAtlas atlas, String group, String title, String icon) {
            this.atlas = atlas;
            this.tree = atlas.tree(questTree(group), "Quests", title, icon(icon));
            for (var path : FieldJournal.paths()) {
                if (path.group().equals(group))
                    for (var goal : path.goals()) paths.put(goal.id(), path.title());
            }
        }

        void at(String id, int x, int y, String... parents) {
            Goal goal = FieldJournal.goal(id);
            if (goal == null || !paths.containsKey(id)) return;
            tree.node(id, icon(goal.icon()), FieldIndex.name(goal), FieldIndex.hint(goal) + "\n" + paths.get(id),
                    () -> FieldJournalClient.notes().count(goal) >= goal.total(),
                    () -> Minecraft.getInstance().gui.setScreen(new QuestScreen(atlas, id)), parents);
            tree.place(id, x * 28, y * 25);
        }
    }

    private static void workshop(GuideAtlas atlas) {
        var t = new Trail(atlas, "Workshop", "Workshop", "metallurgic_infuser");
        t.at("root", 0, 0);
        t.at("bronze", 0, -2, "root");
        t.at("hand_crank", 2, -4, "bronze");
        t.at("belt_pulley", 4, -4, "hand_crank");
        t.at("flywheel", 6, -4, "belt_pulley");
        t.at("large_steam_engine", 8, -4, "flywheel");
        t.at("conveyor", 2, -6, "hand_crank");
        t.at("conveyor_splitter", 4, -6, "conveyor");
        t.at("cotton", -2, -4, "bronze");
        t.at("sprinkler", -4, -4, "cotton");
        t.at("fertilizer", -2, -6, "cotton");
        t.at("crop_harvester", -4, -6, "sprinkler", "fertilizer");
        t.at("hydroponic_bay", -6, -6, "crop_harvester");

        t.at("coal_generator", 2, 0, "root");
        t.at("battery_box", 2, -2, "coal_generator");
        t.at("metallurgic_infuser", 4, 0, "coal_generator");
        t.at("first_control_circuit", 4, -2, "metallurgic_infuser");
        t.at("auto_crafter", 6, -2, "first_control_circuit");
        t.at("steel", 6, 0, "metallurgic_infuser");
        t.at("steel_foundry", 8, 0, "steel");
        t.at("steel_armor", 8, -2, "steel");
        t.at("charging_station", 6, 2, "steel");
        t.at("enrichment_chamber", 8, 2, "steel");

        t.at("deposit_drill", 2, 2, "coal_generator");
        t.at("crusher", 4, 2, "deposit_drill", "steel");
        t.at("titanium", 4, 4, "crusher");
        t.at("alumina", 2, 4, "crusher");
        t.at("neodymium_magnet", 0, 4, "alumina");
        t.at("magnet_dynamo", 0, 6, "neodymium_magnet");
        t.at("capacitor_bank", 6, 4, "charging_station");
        t.at("lithium_battery_bank", 8, 4, "capacitor_bank");
        t.at("flow_battery", 10, 4, "lithium_battery_bank");

        t.at("silicon_boule", 4, 6, "titanium");
        t.at("microchip", 4, 8, "silicon_boule");
        t.at("optical_fibre", 2, 8, "microchip");
        t.at("advanced_solar_panel", 6, 8, "microchip");
        t.at("network_terminal", 4, 10, "microchip");
        t.at("logic_controller", 6, 10, "network_terminal");
        t.at("control_monitor", 8, 10, "logic_controller");

        t.at("tank_gauge", -2, 0, "root");
        t.at("fluid_valve", -4, 0, "tank_gauge");
        t.at("fluid_filter", -6, -2, "fluid_valve");
        t.at("gas_holder", -6, 0, "fluid_valve");
        t.at("diesel_generator", -4, 2, "fluid_valve");
        t.at("gas_turbine", -4, 4, "diesel_generator");
        t.at("heat_recovery_unit", -4, 6, "gas_turbine");
        t.at("combined_cycle_power_plant", -4, 8, "heat_recovery_unit");
    }

    private static void magic(GuideAtlas atlas) {
        var t = new Trail(atlas, "Magic", "Magic", "nouveau_novice_spell_book");
        t.at("nouveau_root", 0, 0);
        t.at("nouveau_novice_spell_book", 0, -2, "nouveau_root");
        t.at("nouveau_apprentice_spell_book", 0, -4, "nouveau_novice_spell_book");
        t.at("nouveau_archmage_spell_book", 0, -6, "nouveau_apprentice_spell_book");
        t.at("nouveau_ritual_brazier", 2, 2, "nouveau_root");
        t.at("nouveau_imbuement_chamber", 2, 0, "nouveau_root");
        t.at("nouveau_source_jar", 2, -2, "nouveau_imbuement_chamber");
        t.at("nouveau_enchanting_apparatus", 4, 0, "nouveau_imbuement_chamber");
        t.at("nouveau_potion_jar", 4, 2, "nouveau_enchanting_apparatus");
        t.at("nouveau_potion_flask", 3, 4, "nouveau_potion_jar");
        t.at("nouveau_potion_diffuser", 5, 4, "nouveau_potion_jar");
        t.at("nouveau_magebloom_crop", 6, -2, "nouveau_enchanting_apparatus");
        t.at("nouveau_starby_charm", 4, -4, "nouveau_magebloom_crop");
        t.at("nouveau_whirlisprig_charm", 6, -5, "nouveau_magebloom_crop");
        t.at("nouveau_drygmy_charm", 8, -4, "nouveau_magebloom_crop");
        t.at("nouveau_wixie_charm", 9, -2, "nouveau_magebloom_crop");
        t.at("nouveau_warp_scroll", 8, 0, "nouveau_magebloom_crop");
        t.at("nouveau_create_portal", 8, 2, "nouveau_warp_scroll");

        t.at("concordance_first_light_mastered", -2, 0, "nouveau_root");
        t.at("concordance_assay_mastered", -4, -2, "concordance_first_light_mastered");
        t.at("concordance_stratawrighting_mastered", -6, -2, "concordance_assay_mastered");
        t.at("concordance_rimekeeping_mastered", -4, 0, "concordance_first_light_mastered");
        t.at("concordance_celestial_attunement_mastered", -2, -2, "concordance_first_light_mastered");
        t.at("concordance_garden_regard_mastered", -2, 2, "concordance_first_light_mastered");
        t.at("concordance_verdant_husbandry_mastered", -4, 2, "concordance_garden_regard_mastered");
        t.at("concordance_star_husbandry_mastered", -6, 2, "concordance_verdant_husbandry_mastered");
    }

    private static void hollow(GuideAtlas atlas) {
        var t = new Trail(atlas, "Hollow", "Blackpine Hollow", "minecraft:snowball");
        t.at("long_night/root", 0, 0);
        t.at("long_night/payday", -2, 0, "long_night/root");
        t.at("long_night/camp", -4, -1, "long_night/payday");
        t.at("long_night/colors", -4, 1, "long_night/payday");
        t.at("long_night/snowfall", 0, -2, "long_night/root");
        t.at("long_night/encore", -2, -3, "long_night/snowfall");
        t.at("long_night/seal", 2, 0, "long_night/root");
        t.at("long_night/heart", 4, 0, "long_night/seal");
        t.at("long_night/star", 6, 0, "long_night/heart");
        String[] houses = {"theatre", "fort", "waxworks", "depot"};
        String[] prizes = {"glass_slippers", "regent_watch", "kindly_wick", "bottomless_hamper"};
        for (int i = 0; i < houses.length; i++) {
            int y = (i < 2 ? -1 : 1) * (i % 2 == 0 ? 6 : 4);
            String house = "long_night/" + houses[i];
            t.at(house, 5, y, "long_night/seal");
            t.at("long_night/" + prizes[i], i % 2 == 0 ? 3 : 5, i % 2 == 0 ? y : y / 2, house);
        }
        t.at("long_night/houses", 9, 0, "long_night/theatre", "long_night/fort", "long_night/waxworks", "long_night/depot");
        t.at("long_night/crown", 11, 0, "long_night/houses");
        t.at("long_night/hart", 11, -2, "long_night/houses");
        t.at("long_night/mantel", 13, 0, "long_night/crown");
    }

    /** One sector per trade. Keep every project's stops on a single spoke, with room for a new pack's projects. */
    private static String trade(String id, boolean tech) {
        return switch (id) {
            case "bench", "motion", "mill", "pattern-shop" -> "Mechanical workshop";
            case "steel", "bulk", "casting", "press" -> "Foundry";
            case "power", "storage", "circuits", "harbor" -> "Electricity";
            case "ore", "sands", "ceramics", "alloys" -> "Minerals and alloys";
            case "water", "refining", "recovery" -> "Fluids";
            case "m-light", "m-garden", "m-animals" -> "Night studies";
            case "m-book", "m-source", "m-ritual", "m-travel" -> "Jug Nouveau";
            default -> tech ? "Field machinery" : "Magical workshops";
        };
    }

    private static void spoke(GuideAtlas.Tree tree, String id, int radius, double angle) {
        tree.place(id, (int)Math.round(radius * Math.cos(angle)), (int)Math.round(radius * Math.sin(angle)));
    }

    private static void projects(GuideAtlas atlas) {
        var projects = GuideProjects.load();
        for (String route : List.of("technology", "magic")) {
            boolean tech = route.equals("technology");
            var list = projects.stream().filter(p -> route.equals(p.route())).toList();
            if (list.isEmpty()) continue;
            var groups = new LinkedHashMap<String, List<GuideProjects.Project>>();
            for (var p : list)
                groups.computeIfAbsent(trade(p.id(), tech), k -> new java.util.ArrayList<>()).add(p);
            String name = tech ? "Workshop projects" : "Magic projects";
            var tree = atlas.tree("projects_" + route, "Field projects", name, icon(list.getFirst().icon()));
            tree.node("start", icon(tech ? "workshop_hammer" : "kindled_lantern"), name,
                    "Choose a project, then follow its four steps. Open the centre for the main progression tree.",
                    null, () -> atlas.open(route, "")).place("start", 0, 0);
            double arc = 2 * Math.PI / (list.size() + groups.size() * 0.5);
            int hub = Math.max(64, (int)Math.ceil(37 / arc));
            int inner = Math.max(hub + 58, (int)Math.ceil(48 / arc));
            double angle = -Math.PI / 2;
            for (var group : groups.entrySet()) {
                var branch = group.getValue();
                String key = "trade/" + group.getKey();
                var first = branch.getFirst();
                String tip = branch.stream().map(GuideProjects.Project::title).collect(java.util.stream.Collectors.joining("\n"));
                tree.node(key, icon(first.steps().get(2).item()), group.getKey(), tip, null,
                        () -> atlas.open("projects_" + route, first.id() + "/0"), "start");
                spoke(tree, key, hub, angle + (branch.size() - 1) * arc / 2);
                for (var p : branch) {
                    Goal goal = FieldJournal.goal(p.goal());
                    String id = p.id() + "/";
                    String before = key;
                    int distance = inner;
                    for (int i = 0; i < p.steps().size(); i++) {
                        int stop = i;
                        var step = p.steps().get(i);
                        tree.node(id + i, icon(step.item()), step.title() + " · " + p.title(),
                                "Step " + (i + 1) + " of " + p.steps().size() + "\n" + step.text(), null,
                                () -> Minecraft.getInstance().gui.setScreen(new ProjectScreen(atlas, p, stop)), before);
                        spoke(tree, id + i, distance, angle);
                        distance += 52;
                        before = id + i;
                    }
                    // The associated advancement can be reached separately. Never mark all four steps done for it.
                    if (goal != null) {
                        tree.node(id + "quest", icon(goal.icon()), FieldIndex.name(goal),
                                "Related quest · " + FieldIndex.hint(goal),
                                () -> FieldJournalClient.notes().count(goal) >= goal.total(),
                                () -> atlas.open("quests_" + (tech ? "workshop" : "magic"), goal.id()), before);
                        spoke(tree, id + "quest", distance, angle);
                    }
                    angle += arc;
                }
                angle += arc / 2;
            }
        }
    }

    private static void journal(GuideAtlas atlas) {
        var tree = atlas.tree("concordance_journal", "Magic", "Concordance journal", icon("kindled_lantern"));
        var sections = JournalClient.sections();
        if (sections.isEmpty()) {
            boolean available = Minecraft.getInstance().getConnection() != null && JournalClient.available();
            tree.node("overview", icon("kindled_lantern"), "Concordance journal",
                    !available ? "This server does not provide journal entries." :
                    JournalClient.received() ? "No entries yet." : "Request your current research and stage.",
                    null, available ? JournalClient::request : null);
            return;
        }
        for (var section : sections) {
            String id = section.id();
            String branch = switch (id) {
                case "overview", "disabled" -> "";
                case "logistics", "pacts" -> "workers";
                case "conclave", "spires" -> "stage";
                case "vitae", "sky", "workers", "relics", "hexes", "assay" -> "research";
                default -> "overview";
            };
            String parent = !branch.isEmpty() && sections.stream().noneMatch(s -> s.id().equals(branch)) ? "overview" : branch;
            String item = switch (id) {
                case "research" -> "minecraft:writable_book";
                case "stage" -> "adept_wand";
                case "vitae" -> "thornheart_blade";
                case "sky" -> "astrolabe";
                case "workers" -> "spirit_anchor";
                case "logistics" -> "minecraft:chest";
                case "pacts" -> "pact_perch";
                case "relics" -> "reliquary_shrine";
                case "hexes" -> "scrying_glass";
                case "conclave" -> "minecraft:nether_star";
                case "spires" -> "minecraft:beacon";
                case "assay" -> "assay_glass";
                default -> "kindled_lantern";
            };
            String sample = section.lines().stream().limit(id.equals("overview") ? 3 : 1)
                    .map(l -> l.text().getString()).collect(java.util.stream.Collectors.joining("\n"));
            Runnable open = () -> Minecraft.getInstance().gui.setScreen(new JournalScreen(atlas, id));
            tree.node(id, icon(item), section.title().getString(), sample, null, open,
                    parent.isEmpty() ? new String[0] : new String[]{parent});
            if (id.equals("research")) studies(tree, section, open);
        }
        if (sections.stream().anyMatch(s -> s.id().equals("overview"))) {
            tree.node("compose", icon("nouveau_novice_spell_book"), "Compose a spell",
                    "Choose the form and effect, then save your spell to a slot.",
                    null, () -> ComposerClient.open(Minecraft.getInstance(), atlas), "overview");
        }
    }

    // Use the server's own translation arguments, never translated text or a list of undiscovered research.
    private static void studies(GuideAtlas.Tree tree, JournalSection research, Runnable open) {
        for (var line : research.lines()) {
            if (!(line.text().getContents() instanceof TranslatableContents text)
                    || !text.getKey().startsWith("journal.jugcraft.research.")
                    || text.getArgs().length == 0 || !(text.getArgs()[0] instanceof Component name)
                    || !(name.getContents() instanceof TranslatableContents key)
                    || !key.getKey().startsWith("research.")) continue;
            String id = key.getKey().replaceFirst("^research\\.jugcraft\\.", "");
            Goal known = FieldJournal.goal("concordance_" + id + "_mastered");
            String item = known == null ? switch (id) {
                case "circle_lore" -> "adept_wand";
                case "alembic_arts" -> "assay_glass";
                case "binding_arts" -> "spirit_anchor";
                case "crimson_rites" -> "thornheart_blade";
                case "dreamwalking" -> "dreamglass";
                case "hearthbinding" -> "minecraft:blaze_powder";
                case "nouveau_arcana" -> "nouveau_source_gem";
                case "relic_lore" -> "reliquary_shrine";
                case "runesmithing" -> "artificer_bench";
                case "stolas_regard" -> "observatory";
                case "sympathy" -> "scrying_glass";
                default -> "minecraft:enchanted_book";
            } : known.icon();
            boolean complete = text.getKey().equals("journal.jugcraft.research.complete");
            tree.node("study/" + id, icon(item), name.getString(), line.text().getString(), () -> complete, open, "research");
        }
    }
}
