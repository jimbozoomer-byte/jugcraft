package io.github.jimbozoomer.jugcraft.client;

import com.klikli_dev.modonomicon.client.gui.BookGuiManager;
import com.klikli_dev.modonomicon.client.gui.book.BookAddress;
import com.klikli_dev.modonomicon.data.BookDataManager;
import io.github.jimbozoomer.jugcraft.client.compat.CodexLinks;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.EncyclopediaPayload;
import io.github.jimbozoomer.jugcraft.guide.encyclopedia.ProgressionRoutes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shared trees built from the live, per-player Encyclopedia and the same recipes used by Trace.
 * A green tick on a material means it is in the player's inventory now. Only the server can
 * mark research steps complete. Links between reference topics suggest related reading. */
final class EncyclopediaTrees {
    private EncyclopediaTrees() {}

    static void add(GuideAtlas atlas) {
        var pages = EncyclopediaClient.navigator().pages();
        for (var route : ProgressionRoutes.routes()) {
            var page = pages.stream().filter(p -> p.id().equals(route.page())).findFirst().orElse(null);
            route(atlas, route, page);
        }
        concordance(atlas);
        for (var page : pages) if (ProgressionRoutes.byPage(page.id()) == null) topics(atlas, page);
    }

    static void index(GuideAtlas atlas, int mode) {
        Minecraft.getInstance().gui.setScreen(new FieldIndexScreen(atlas, mode));
    }

    static void openStep(Screen parent, String route, String step) {
        GuideAtlas.show(parent, route, step);
    }

    private static ItemStack icon(String id) {
        Identifier key = Identifier.tryParse(id);
        return new ItemStack(key == null ? Items.BOOK : BuiltInRegistries.ITEM.getValue(key));
    }

    private static boolean carrying(ItemStack stack) {
        var player = Minecraft.getInstance().player;
        return player != null && player.getInventory().countItem(stack.getItem()) > 0;
    }

    private static void route(GuideAtlas atlas, ProgressionRoutes.Route path, EncyclopediaPayload.Page page) {
        boolean tech = path.id().equals("technology");
        var tree = atlas.tree(path.id(), tech ? "Technology" : "Magic",
                tech ? "Power & metallurgy" : "Magical materials", icon(path.icon().toString()));
        var states = page == null ? List.<EncyclopediaPayload.StepState>of() : page.rows().stream()
                .filter(row -> row.kindOf() == EncyclopediaPayload.Kind.STEP).map(EncyclopediaPayload.Row::stateOf).toList();
        int at = 0;
        for (var step : path.steps()) {
            ItemStack stack = icon(step.item().toString());
            List<String> parents = new ArrayList<>(step.needs());
            parents.addAll(step.altNeeds());
            boolean blocked = at < states.size() && states.get(at) == EncyclopediaPayload.StepState.BLOCKED;
            String hint = blocked ? "This recipe is unavailable on this server." : step.advice();
            if (hint.isBlank() && step.machine() != null) {
                String station = icon(step.machine().toString()).getHoverName().getString();
                String input = String.join(", ", step.inputs().stream()
                        .map(p -> (p.count() > 1 ? p.count() + " × " : "") + icon(p.item().toString()).getHoverName().getString())
                        .toList());
                hint = input.isEmpty() ? "Make this at the " + station + "." : "Use " + input + " at the " + station + ".";
            }
            if (!step.altNeeds().isEmpty()) {
                var alternative = path.step(step.altNeeds().getFirst());
                if (alternative != null) hint += " Alternative via " + EncyclopediaRouteMap.name(alternative).getString() + ".";
            }
            tree.node(step.id(), stack, EncyclopediaRouteMap.name(step).getString(), hint,
                    step.milestone() || stack.isEmpty() ? null : () -> carrying(stack),
                    () -> new EncyclopediaRoutesScreen(atlas).fromAtlas(path.id(), step.id()), parents.toArray(String[]::new));
            at++;
        }
        if (tech) workshopLayout(tree); else magicLayout(tree);
    }

    // Keep long shared links into steel casings and circuits clear of unrelated machines.
    private static void workshopLayout(GuideAtlas.Tree t) {
        t.place("raw_osmium", -180, -32).place("osmium_ingot", -124, 0)
                .place("heat_generator", -124, -56).place("first_power", -103, -108)
                .place("metallurgic_infuser", -64, -29).place("first_machine", -48, -108)
                .place("basic_circuit", 60, 0).place("first_circuit", 100, -56)
                .place("enriched_iron", -161, 99).place("steel_dust", -92, 76)
                .place("infused_steel", -112, 132).place("first_steel", -166, 157)
                .place("basic_universal_cable", -50, 180).place("steel_casing", 0, 118)
                .place("enrichment_chamber", 60, 57).place("enriched_redstone", 166, 0)
                .place("energized_smelter", 150, 57).place("juganism_crusher", 128, 118)
                .place("crushed_iron", 182, 164);
        t.place("raw_tin", -206, -165)
                .place("tin_ingot", -150, -165).place("raw_zinc", -102, -332)
                .place("zinc_ingot", -46, -332).place("bronze_blend", -168, -221)
                .place("bronze_ingot", -112, -221).place("machine_casing", -114, -278);
        t.place("workshop_bench", 163, -195).place("workshop_hammer", 163, -114)
                .place("iron_plate", 218, -155).place("copper_cable", -76, -159)
                .place("alloy_smelter", -44, -281).place("crucible_furnace", 66, -345)
                .place("brass_ingot", 24, -300).place("metal_press", -32, -211)
                .place("wire_drawer", 45, -212);
        t.place("jimta_assembly_table", -24, 47);
        t.place("coke_oven", 160, -310).place("coke", 216, -310)
                .place("steel_foundry", 230, -212).place("steel_ingot", 256, -268);
    }

    // The branches are independent. In particular transmutation requires neither Source nor a wand.
    private static void magicLayout(GuideAtlas.Tree t) {
        t.place("glowstone_dust", -58, -92).place("amethyst_shard", -58, 0)
                .place("first_light", 2, 5).place("initiate_wand", 2, -47)
                .place("lampwright_bench", -122, -46).place("first_spell", 62, -22)
                .place("dominion_wand", -113, 44).place("ley_pylon", -119, -6)
                .place("archwood_log", -111, 99).place("archwood_planks", -53, 99)
                .place("imbuement_chamber", 4, 99).place("source_gem", 12, 50)
                .place("source_jar", -53, 152).place("first_source", 69, 76)
                .place("novice_spell_book", 66, 141).place("assayers_scale", 128, -82)
                .place("philosophers_stone", 128, -22).place("transmutation_table", 128, 52);
    }

    /** Group related traditions under their practice, independently of the book's translated names. */
    private static final Map<String,String> PRACTICE = Map.ofEntries(
            Map.entry("composition","radiance"), Map.entry("invocations","composition"),
            Map.entry("winter","hearth"), Map.entry("stone","hearth"),
            Map.entry("sky","circles"), Map.entry("conclave","sky"), Map.entry("wonders","conclave"),
            Map.entry("binding","garden"), Map.entry("nouveau","binding"),
            Map.entry("equivalence","alembic"), Map.entry("artifice","equivalence"),
            Map.entry("relics","artifice"), Map.entry("hexes","vigil"));

    private static void concordance(GuideAtlas atlas) {
        var paths = EncyclopediaRoutesScreen.readRoutes();
        for (var path : paths) if (path.id().equals("magic")) {
            var tree = atlas.tree("concordance", "Magic", "Arcane Concordance", icon(path.icon()));
            for (var entry : path.chapters()) {
                var category = entry.link().category();
                if (category == null) continue;
                String name = category.getPath();
                tree.node(name, icon(entry.icon()), entry.title(), entry.text(), null,
                        () -> school(category), name.equals("foundations") ? new String[0] :
                                new String[]{PRACTICE.getOrDefault(name, "foundations")});
            }
            tree.place("foundations", 0, 0)
                    .place("radiance", -56, -42).place("composition", -112, -42).place("invocations", -169, -42)
                    .place("hearth", 0, -64).place("winter", -42, -107).place("stone", 42, -107)
                    .place("circles", 56, -42).place("sky", 112, -42).place("conclave", 165, -86).place("wonders", 209, -42)
                    .place("garden", -60, 29).place("binding", -116, 29).place("nouveau", -171, 29)
                    .place("alembic", 60, 29).place("equivalence", 116, 29).place("artifice", 166, 74).place("relics", 209, 29)
                    .place("vigil", 0, 65).place("hexes", -46, 102);
            milestones(atlas, path);
        }
    }

    // StageProgress already names the player's stage and describes the routes that are visible
    // to them. Read its translation keys, never the rendered text or undiscovered requirements.
    private static final List<String> STAGES = List.of("initiate", "practitioner", "adept", "master", "architect");

    private record Standing(int held, int topic, String hint) {}

    private static Standing standing() {
        var page = EncyclopediaClient.navigator().pages().stream().filter(p -> p.id().equals("discover")).findFirst().orElse(null);
        var topics = EncyclopediaScreen.topics(page);
        for (int at = 0; at < topics.size(); at++) {
            for (var row : topics.get(at).rows()) {
                if (!(row.text().getContents() instanceof TranslatableContents text)) continue;
                if (text.getKey().equals("message.jugcraft.concordance.stage.none"))
                    return new Standing(-1, at, row.text().getString());
                if (text.getKey().equals("message.jugcraft.concordance.stage.current") && text.getArgs().length == 1
                        && text.getArgs()[0] instanceof Component name && name.getContents() instanceof TranslatableContents stage) {
                    int held = STAGES.indexOf(stage.getKey().replace("compose.jugcraft.stage.", ""));
                    return new Standing(held, at, row.text().getString() + ". Check your research here.");
                }
            }
        }
        return new Standing(-1, -1, "");
    }

    private static void milestones(GuideAtlas atlas, EncyclopediaRoutesScreen.Route path) {
        var tree = atlas.tree("magic_ranks", "Magic", "Magic milestones", icon("jugcraft:spire_heart"));
        Standing stage = standing();
        String previous = "";
        for (var entry : path.milestones()) {
            var category = entry.link().category();
            if (category == null) continue;
            String id = switch (entry.icon()) {
                case "minecraft:amethyst_shard" -> "initiate";
                case "jugcraft:lampwright_bench" -> "practitioner";
                case "minecraft:compass" -> "adept";
                case "jugcraft:conclave_lectern" -> "master";
                case "jugcraft:spire_heart" -> "architect";
                default -> entry.title();
            };
            int rank = STAGES.indexOf(id);
            String hint = switch (id) {
                case "initiate" -> "Hold a glowing specimen, sneak and use it while looking into the air.";
                case "practitioner" -> "Study First Light at a bench or examine three different luminous specimens in the dark.";
                case "adept" -> "Try mastering two research entries. Your stage report lists the other paths open to you.";
                case "master" -> "One path to Master is to master five entries across three traditions.";
                case "architect" -> "Help raise a Concord Spire or follow the Conclave route in your stage report.";
                default -> entry.icon().equals("jugcraft:initiate_wand")
                        ? "Carry a wand to cast what you learn. You can study First Light before making one."
                        : entry.text();
            };
            String name = rank == 0 || rank == 1 ? Component.translatable("compose.jugcraft.stage." + id).getString()
                    + " · " + entry.title() : entry.title();
            tree.node(id, icon(entry.icon()), name, hint,
                    rank < 0 || stage.held() < 0 ? null : () -> rank <= stage.held(),
                    () -> school(category), previous.isEmpty() ? new String[0] : new String[]{previous});
            // A wand helps with casting but isn't a gate on the Adept stage.
            if (rank >= 0) previous = id;
        }
        if (stage.topic() >= 0) tree.node("standing", icon("minecraft:writable_book"), "Your stage report", stage.hint(),
                null, () -> read(atlas, "discover", stage.topic()), STAGES.get(Math.max(0, stage.held())));
    }

    private static void school(Identifier category) {
        var book = BookDataManager.get().getBook(CodexLinks.BOOK);
        if (book != null && book.getCategory(category) != null) {
            BookGuiManager.get().openBook(BookAddress.of(CodexLinks.BOOK, category, null, -1));
        } else {
            var player = Minecraft.getInstance().player;
            if (player != null) player.sendOverlayMessage(Component.translatable("encyclopedia.jugcraft.codex_unavailable"));
        }
    }

    private static String group(String page) {
        return switch (page) {
            case "discover", "magic_start", "spellcraft", "alchemy_start", "nouveau", "botanical", "botanical_flowers" -> "Magic";
            case "technology_start", "jimta_network" -> "Technology";
            case "jimta_guides" -> "Magic";
            case "night_garden" -> "Farming";
            case "mentors" -> "Town life";
            case "household" -> "Building";
            case "find_content", "keys", "inspect" -> "Reference";
            default -> "Exploration";
        };
    }

    private static void topics(GuideAtlas atlas, EncyclopediaPayload.Page page) {
        String id = page.id();
        ItemStack cover = fallback(id, 0, icon(EncyclopediaScreen.chapterIcon(id, page)));
        String title = switch (id) {
            case "discover" -> "First Light";
            case "botanical" -> "Jugtania";
            case "botanical_flowers" -> "Jugtania flowers";
            case "jimta_network" -> "Digital storage";
            case "jimta_guides" -> "Jimtafacts spells";
            case "technology_start" -> "Your first circuit";
            case "magic_start" -> "First magic";
            case "alchemy_start" -> "Tablet & equipment";
            default -> page.title().getString();
        };
        var tree = atlas.tree("read/" + id, group(id), title, cover);
        var topics = EncyclopediaScreen.topics(page);
        for (int i = 0; i < topics.size(); i++) {
            int at = i;
            var section = topics.get(i);
            var rows = section.rows();
            var stack = rows.stream().filter(r -> !r.icons().isEmpty())
                    .map(r -> new ItemStack(r.icons().getFirst())).findFirst().orElseGet(() -> fallback(id, at, cover));
            String hint = rows.stream().filter(row -> row.kindOf() == EncyclopediaPayload.Kind.FACT)
                    .map(row -> row.text().getString()).filter(text -> !text.isBlank()).findFirst().orElse(title);
            BooleanSupplier status = null;
            for (var row : rows) if (row.kindOf() == EncyclopediaPayload.Kind.STEP && row.stateOf() != EncyclopediaPayload.StepState.NONE) {
                status = () -> row.stateOf() == EncyclopediaPayload.StepState.DONE;
                break;
            }
            tree.node("topic" + i, stack, section.title().getString(), hint, status,
                    () -> read(atlas, id, at), parent(id, i, rows));
        }
    }

    private static void read(GuideAtlas atlas, String page, int section) {
        var book = new EncyclopediaScreen(EncyclopediaScreen.Back.GAME);
        book.returnTo(atlas);
        book.showTopic(page, section);
        Minecraft.getInstance().gui.setScreen(book);
    }

    // Some chapters only carry prose, e.g. the network, mentor and housing guides.
    // Use the same materials as the lessons whenever the server supplies no icon.
    private static final Map<String,String> ICONS = Map.ofEntries(
            Map.entry("technology_start","crafting_table"),
            Map.entry("magic_start","enchanted_book amethyst_shard lectern jugcraft:philosophers_stone enchanting_table target"),
            Map.entry("alchemy_start","jugcraft:assayers_scale jugcraft:transmutation_table emerald jugcraft:philosophers_stone"),
            Map.entry("mentors","spyglass bell crafting_table poppy ender_pearl map"),
            Map.entry("discover","lantern spyglass glow_ink_sac glowstone jugcraft:initiate_wand blaze_powder writable_book shield golden_chestplate skeleton_skull enchanted_book beacon"),
            Map.entry("spellcraft","jugcraft:initiate_wand enchanted_book feather"),
            Map.entry("keys","compass tripwire_hook redstone"),
            Map.entry("menagerie","saddle sunflower pumpkin"),
            Map.entry("woodland","oak_sapling red_mushroom lead"),
            Map.entry("habitats","oak_sapling gold_ingot lingering_potion"),
            Map.entry("household","writable_book item_frame copper_ingot stonecutter jugcraft:household_workbench smoker lantern cake"),
            Map.entry("beasts","turtle_scute lead saddle ominous_bottle egg"),
            Map.entry("caverns","jugcraft:cavern_cave_book piston iron_pickaxe bat_spawn_egg"),
            Map.entry("jimta_guides","jugcraft:jimta_guide map writable_book ink_sac jugcraft:jimta_spellbooks_archevoker_helmet amethyst_shard chest jugcraft:jimta_spellbooks_arcane_anvil book crafting_table"),
            Map.entry("jimta_network","jugcraft:jimta_terminal jugcraft:jimta_drive jugcraft:jimta_pattern_encoding_terminal jugcraft:jimta_wireless_terminal jugcraft:jimta_spatial_io_port jugcraft:jimta_controller"));

    private static ItemStack fallback(String page, int at, ItemStack cover) {
        String list = ICONS.get(page);
        if (list == null) return cover;
        String[] names = list.split(" ");
        return at < names.length ? icon(names[at]) : cover;
    }

    // First Light can be studied while someone else makes the wand. Both paths meet
    // when a spell can actually be cast. The final lair step is optional on some servers.
    private static String[] parent(String id, int at, List<EncyclopediaPayload.Row> rows) {
        if (at == 0) return new String[0];
        if (id.equals("discover") && rows.stream().anyMatch(r -> r.kindOf() == EncyclopediaPayload.Kind.STEP))
            return switch (at) {
                case 4 -> new String[0];
                case 5, 6 -> new String[]{"topic3","topic4"};
                case 7, 9 -> new String[]{"topic6"};
                case 8 -> new String[]{"topic3"};
                default -> new String[]{"topic" + (at-1)};
            };
        int parent = switch (id) {
            case "technology_start", "night_garden" -> at - 1;
            case "discover" -> Math.min(at-1,3);
            case "botanical" -> switch (at) {
                case 2 -> 1;
                case 3,4,6,12,19,20 -> 2;
                case 5 -> 3;
                case 7,11,13,24 -> 6;
                case 8,10,30 -> 7;
                case 9 -> 8;
                case 14,15,17 -> 13;
                case 16 -> 15;
                case 18 -> 17;
                case 21,28 -> 4;
                case 22 -> 21;
                case 23 -> 20;
                case 25,35 -> 14;
                case 26 -> 24;
                case 27 -> 26;
                case 29 -> 28;
                case 31,32 -> 30;
                case 33,34,38 -> 3;
                case 36,37 -> 35;
                default -> 0;
            };
            case "botanical_flowers" -> switch(at) {
                case 3,4,5 -> 2;
                case 6 -> 5;
                case 8,9,10 -> 7;
                case 12,13 -> 11;
                case 15 -> 14;
                case 17,18 -> 16;
                case 22,23 -> 21;
                default -> 0;
            };
            case "jimta_network" -> switch(at) { case 2,4 -> 1; case 5 -> 2; default -> 0; };
            case "jimta_guides" -> switch(at) { case 2,5,6,8 -> 1; case 3,4 -> 2; case 7 -> 3; default -> 0; };
            case "household" -> switch(at) { case 1,2 -> 0; case 4 -> 3; case 5,6 -> 4; case 7 -> 5; default -> 0; };
            case "nouveau" -> switch (at) {
                case 2,5,7,8,12 -> 1;
                case 4 -> 2;
                case 6,15 -> 5;
                case 10 -> 9;
                case 11,14 -> 3;
                case 13 -> 12;
                default -> 0;
            };
            case "magic_start" -> at == 4 ? 1 : 0;
            case "find_content" -> at == 7 ? 6 : 0;
            case "mentors" -> at < 2 ? 0 : 1;
            default -> 0;
        };
        return new String[]{"topic" + parent};
    }
}
