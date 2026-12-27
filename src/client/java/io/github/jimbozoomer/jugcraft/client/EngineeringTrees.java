package io.github.jimbozoomer.jugcraft.client;

import com.google.gson.JsonObject;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopAliases;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A reading order for both handbook editions. Connect ideas by name so adding
 * a page doesn't silently move every later link. These are suggestions only.
 * Recipes, packing lists, instructions and icons still come from the book.
 */
final class EngineeringTrees {
    private final GuideAtlas atlas;
    private final List<JsonObject> chapters;
    private final boolean workshop;
    private final Map<String, Integer> numbers = new HashMap<>();
    private final Map<String, String> destinations = new HashMap<>();

    private EngineeringTrees(GuideAtlas atlas, JsonObject book, boolean workshop) {
        this.atlas = atlas;
        this.workshop = workshop;
        chapters = HandbookScreen.edition(book, workshop);
        for (int i = 0; i < chapters.size(); i++) numbers.put(title(chapters.get(i)), i);
    }

    static void add(GuideAtlas atlas) {
        var book = HandbookScreen.readBook();
        if (book.has("engineering")) new EngineeringTrees(atlas, book, true).workshop();
        if (book.has("chapters")) new EngineeringTrees(atlas, book, false).industry();
    }

    private static String title(JsonObject o) {
        return o.get("title").getAsString();
    }

    private static ItemStack stack(String name) {
        var key = Identifier.tryParse(name);
        var item = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
        return new ItemStack(item == Items.AIR ? Items.BOOK : item);
    }

    private static ItemStack icon(JsonObject page) {
        return stack(page.get("icon").getAsString());
    }

    private static String tip(JsonObject page) {
        // Avoid referring to the old table of contents on the map.
        switch (title(page)) {
            case "The Road Ahead": return "Start with the Infuser. Branch out into rotation, oil or electronics.";
            case "Engineering Guide": return "Smelt three osmium, seven iron and two copper. Save one coal for power.";
            case "Which machine first?": return "Put a Heat Generator against a Metallurgic Infuser. One coal powers the pair.";
            case "Your First Power": return "Smelt three raw osmium with seven iron and two copper. Keep three furnaces for the two machines.";
            case "Your First Circuit": return "Put two redstone dust in Feed and one osmium ingot in Input. Run for ten seconds.";
        }
        var text = page.getAsJsonArray("text");
        if (text == null || text.isEmpty()) return title(page);
        var first = text.get(0).getAsString();
        int end = first.indexOf(". ");
        if (end >= 0 && (end >= 40 || first.length() > 150)) first = first.substring(0, end + 1);
        if (first.length() > 160) {
            int space = first.lastIndexOf(' ', 157);
            first = first.substring(0, space > 0 ? space : 157) + "…";
        }
        return first;
    }

    private record Topic(String name, String from, List<String> paths) {}
    private static Topic topic(String name, String from, String... paths) {
        return new Topic(name, from, List.of(paths));
    }

    private void branch(String id, String label, Topic... topics) {
        var first = numbers.get(topics[0].name);
        if (first == null) return;
        var tree = atlas.tree(id, "Technology", label, icon(chapters.get(first)));
        var forks = new HashMap<String, Fork>();
        for (var topic : topics) {
            var number = numbers.get(topic.name);
            if (number == null) continue;
            destinations.put(topic.name, id);
            var pages = chapters.get(number).getAsJsonArray("pages");
            var links = new HashMap<String, String>();
            for (var path : topic.paths) {
                var steps = path.split(" > ");
                for (int i = 1; i < steps.length; i++) links.put(steps[i], steps[i - 1]);
            }
            var names = new HashMap<String, String>();
            for (var el : pages) {
                var name = title(el.getAsJsonObject());
                names.put(name, names.isEmpty() ? topic.name : topic.name + "/" + name);
            }
            for (int i = 0; i < pages.size(); i++) {
                var page = pages.get(i).getAsJsonObject();
                String name = title(page);
                String parent = i == 0 ? topic.from : names.getOrDefault(links.get(name), topic.name);
                String[] parents = parent.isEmpty() ? new String[0] : new String[] {parent};
                String key = names.get(name);
                addPage(tree, number, i, key, page, parents);
                var fork = forks.computeIfAbsent(key, Fork::new);
                if (!parent.isEmpty()) forks.computeIfAbsent(parent, Fork::new).children.add(fork);
            }
        }
        var root = forks.get(topics[0].name);
        if (root != null) root.arrange(tree);
    }

    /**
     * Keep a working line through the middle. Place short side routes either
     * above or below, reserving one lane per endpoint. Wide branches get more
     * vertical space so a link can't disappear behind an adjacent ingredient.
     * The books have one parent per page and never impose an unlock order.
     */
    private static final class Fork {
        private static final int HALF_LANE = 24;
        final String key;
        final List<Fork> children = new ArrayList<>();
        int lanes;

        Fork(String key) { this.key = key; }

        int measure() {
            for (var page : children) lanes += page.measure();
            return lanes = Math.max(lanes, 1);
        }

        int priority() {
            // Prefer the next chapter hub unless another line is substantially larger.
            return lanes + (key.contains("/") ? 0 : 3);
        }

        void arrange(GuideAtlas.Tree tree) {
            measure();
            int left = 0;
            for (Fork step = this; step != null;) {
                step.children.sort(Comparator.comparingInt((Fork page) -> page.lanes).reversed());
                var next = step.children.stream().max(Comparator.comparingInt(Fork::priority)).orElse(null);
                var above = new ArrayList<Fork>();
                var below = new ArrayList<Fork>();
                int up = 0, down = 0;
                for (var child : step.children) {
                    if (child == next) continue;
                    if (up <= down) {
                        above.add(child);
                        up += child.lanes;
                    } else {
                        below.add(child);
                        down += child.lanes;
                    }
                }
                int span = Math.max(1, Math.max(up, down));
                int x = left + (span - 1) * HALF_LANE;
                tree.place(step.key, x, 0);
                place(tree, above, x, 0, -1, up);
                place(tree, below, x, 0, 1, down);
                left += span * 2 * HALF_LANE;
                step = next;
            }
        }

        private static void place(GuideAtlas.Tree tree, List<Fork> pages, int x, int y, int direction, int lanes) {
            int edge = x - lanes * HALF_LANE;
            for (var page : pages) {
                int px = edge + HALF_LANE * page.lanes;
                int py = y + direction * Math.max(52, lanes * 18 - Math.abs(px - x) / 2);
                tree.place(page.key, px, py);
                place(tree, page.children, px, py, direction, page.lanes);
                edge += page.lanes * 2 * HALF_LANE;
            }
        }
    }

    private static BooleanSupplier carrying(ItemStack stack) {
        var item = stack.getItem();
        return () -> {
            var player = Minecraft.getInstance().player;
            return player != null && player.getInventory().countItem(item) > 0;
        };
    }

    private void addPage(GuideAtlas.Tree tree, int chapter, int index, String key, JsonObject page, String... parents) {
        var icon = switch (key) {
            case "First steps/Enrichment Chamber" -> stack("jugcraft:enriched_redstone");
            case "Upgrades/Managed at 0 means take out" -> stack("minecraft:hopper");
            case "Upgrades/A new kind starts left alone" -> stack("minecraft:redstone_lamp");
            case "Upgrades/Speed Upgrades in the Controller" -> stack("minecraft:clock");
            case "Upgrades/Any vault line takes your hand" -> stack("minecraft:chest");
            case "Upgrades/Set all to max: one upgrade only" -> stack("minecraft:comparator");
            case "Upgrades/Numbers are remembered" -> stack("jugcraft:configuration_card");
            case "Upgrades/Hover a row: who is reachable" -> stack("jugcraft:network_reader");
            case "Upgrades/Stop is safe" -> stack("minecraft:lever");
            default -> icon(page);
        };
        String hint = tip(page);
        BooleanSupplier check = null;
        if (key.equals("First steps/Enrichment Chamber") || key.equals("First steps/Which machine first?")) {
            check = carrying(icon);
        } else if ((page.has("craft") && page.getAsJsonObject("craft").get("result").equals(page.get("icon")))
                || (page.has("products") && page.getAsJsonArray("products").contains(page.get("icon")))) {
            // An illustration alone isn't evidence of progress. For real products, report only what is in the bag.
            check = carrying(icon);
        } else if (WorkshopAliases.retiredStation(Identifier.tryParse(page.get("icon").getAsString()))) {
            hint = "Retired machine. " + hint;
        }
        String name = title(page);
        if (name.startsWith("Milestones (") && hint.contains(": ")) {
            int split = hint.indexOf(": ");
            name = hint.substring(0, split);
            hint = hint.substring(split + 2);
        }
        tree.node(key, icon, name, hint, check,
                () -> Minecraft.getInstance().gui.setScreen(new HandbookScreen(chapter, index, atlas, workshop, chapters)), parents);
    }

    private void sign(GuideAtlas.Tree tree, String name, String from, int x, int y) {
        var number = numbers.get(name);
        if (number == null || !destinations.containsKey(name)) return;
        var ch = chapters.get(number);
        var item = name.equals("First steps") ? stack("jugcraft:basic_circuit") : icon(ch);
        var hint = ch.has("hint") ? ch.get("hint").getAsString() : name;
        tree.node(name, item, name, hint, carrying(item), () -> atlas.open(destinations.get(name), name),
                from.isEmpty() ? new String[0] : new String[] {from});
        tree.place(name, x * 52, y * 48);
    }

    /** The opening circuit, steel, and first lines share one junction. Keep the
     * tier families parallel, and leave room for the controller's branch of settings. */
    private void firstMachines() {
        var tree = atlas.tree("juganism_start", "Technology", "First machines", stack("jugcraft:heat_generator"));
        String engineeringGuide = at(tree, "First steps", "Engineering Guide", "", 0, 0);
        tree.node("diagram",stack("jugcraft:basic_circuit"),"Watch a circuit being made",
                "See which slot takes each item, then follow the ten-second job.",null,
                ()->atlas.open("tech_first","circuit"),engineeringGuide).place("diagram",-53,0);
        String yourFirstPower = at(tree, "First steps", "Your First Power", engineeringGuide, 1, 0);
        String yourFirstCircuit = at(tree, "First steps", "Your First Circuit", yourFirstPower, 2, 0);
        String whichMachineFirst = at(tree, "First steps", "Which machine first?", yourFirstCircuit, 3, 0);
        at(tree, "First steps", "Power from Redstone", yourFirstPower, 1, 1);
        String infusingSteel = at(tree, "First steps", "Infusing Steel", yourFirstCircuit, 2, -1);
        String basicUniversalCable = at(tree, "First steps", "Basic Universal Cable", infusingSteel, 2, -2);
        String redstoneLesson = at(tree, "First steps", "Enrichment Chamber", infusingSteel, 3, -1);
        String startALine = at(tree, "First steps", "Start a line", basicUniversalCable, 2, -3);
        String machineSides = at(tree, "First steps", "Machine sides", startALine, 1, -4);
        String fourMoreCircuits = at(tree, "First steps", "Four more circuits", whichMachineFirst, 3, 1);
        String wireTheSquare = at(tree, "First steps", "Wire the square", fourMoreCircuits, 3, 2);
        at(tree, "First steps", "Feed the Infuser", wireTheSquare, 3, 3);
        String stockTheGlassLine = at(tree, "First steps", "Stock the glass line", redstoneLesson, 4, -2);
        String stackTheGlassLine = at(tree, "First steps", "Stack the glass line", stockTheGlassLine, 4, -3);
        at(tree, "First steps", "Power the glass line", stackTheGlassLine, 4, -4);
        at(tree, "First steps", "Automatic output", machineSides, 0, -4);
        at(tree, "First steps", "Sizing your power", yourFirstPower, 0, 1);

        String enrichmentChamber = at(tree, "First machines", "Enrichment Chamber", whichMachineFirst, 4, 0);
        String energizedSmelter = at(tree, "First machines", "Energized Smelter", enrichmentChamber, 5, -1);
        String juganismCrusher = at(tree, "First machines", "JUGANISM Crusher", enrichmentChamber, 5, 1);
        String dustForUpgrades = at(tree, "First machines", "Dust for upgrades", juganismCrusher, 5, 2);
        String infusedAlloy = at(tree, "First machines", "Infused Alloy", enrichmentChamber, 6, 0);
        String advancedCircuit = at(tree, "First machines", "Advanced Circuit", infusedAlloy, 7, 0);
        String reinforcedAlloy = at(tree, "First machines", "Reinforced Alloy", advancedCircuit, 8, 0);
        String eliteCircuit = at(tree, "First machines", "Elite Circuit", reinforcedAlloy, 9, 0);
        String refinedObsidianDust = at(tree, "First machines", "Refined Obsidian Dust", eliteCircuit, 10, 0);
        String atomicAlloy = at(tree, "First machines", "Atomic Alloy", refinedObsidianDust, 11, 0);
        at(tree, "First machines", "Ultimate Circuit", atomicAlloy, 12, 0);
        String energyTablet = at(tree, "First machines", "Energy Tablet", infusedAlloy, 6, 1);
        String energyCube = at(tree, "First machines", "Energy Cube", energyTablet, 7, 1);
        String advancedEnergyCube = at(tree, "First machines", "Advanced Energy Cube", energyCube, 8, 1);
        String eliteEnergyCube = at(tree, "First machines", "Elite Energy Cube", advancedEnergyCube, 9, 1);
        at(tree, "First machines", "Ultimate Energy Cube", eliteEnergyCube, 10, 1);
        String parallelProcessing = at(tree, "First machines", "Parallel Processing", energizedSmelter, 5, -2);
        at(tree, "First machines", "Tier Installers", parallelProcessing, 5, -3);
        at(tree, "First machines", "Assembly Table", infusedAlloy, 6, -1);

        String alloyForge = at(tree, "Alloy Forge", "Alloy Forge", infusedAlloy, 7, -1);
        at(tree, "Alloy Forge", "Forge batches", alloyForge, 7, -2);
        at(tree, "Alloy Forge", "Forge connections", alloyForge, 8, -2);
        String basicAlloyFactory = at(tree, "Alloy Forge", "Basic Alloy Factory", alloyForge, 8, -1);
        String advancedAlloyFactory = at(tree, "Alloy Forge", "Advanced Alloy Factory", basicAlloyFactory, 9, -1);
        String eliteAlloyFactory = at(tree, "Alloy Forge", "Elite Alloy Factory", advancedAlloyFactory, 10, -1);
        at(tree, "Alloy Forge", "Ultimate Alloy Factory", eliteAlloyFactory, 11, -1);

        String circuitForge = at(tree, "Circuit Forge", "Circuit Forge", energyCube, 7, 2);
        at(tree, "Circuit Forge", "Forge batches", circuitForge, 7, 3);
        at(tree, "Circuit Forge", "Forge connections", circuitForge, 8, 3);
        String basicCircuitFactory = at(tree, "Circuit Forge", "Basic Circuit Factory", circuitForge, 8, 2);
        String advancedCircuitFactory = at(tree, "Circuit Forge", "Advanced Circuit Factory", basicCircuitFactory, 9, 2);
        String eliteCircuitFactory = at(tree, "Circuit Forge", "Elite Circuit Factory", advancedCircuitFactory, 10, 2);
        at(tree, "Circuit Forge", "Ultimate Circuit Factory", eliteCircuitFactory, 11, 2);

        String upgradeController = at(tree, "Upgrades", "Upgrade Controller", dustForUpgrades, 5, 3);
        String onePerMachine = at(tree, "Upgrades", "One per machine", upgradeController, 4, 4);
        String mufflingUpgrade = at(tree, "Upgrades", "Muffling Upgrade", upgradeController, 5, 4);
        String collectExtras = at(tree, "Upgrades", "Collect extras", mufflingUpgrade, 5, 5);
        String speedUpgrade = at(tree, "Upgrades", "Speed Upgrade", upgradeController, 4, 3);
        at(tree, "Upgrades", "Energy Upgrade", upgradeController, 6, 3);
        String chemicalUpgrade = at(tree, "Upgrades", "Chemical Upgrade", upgradeController, 6, 4);
        String tierInstallers = at(tree, "Upgrades", "Tier Installers", chemicalUpgrade, 7, 4);
        String advancedTierInstaller = at(tree, "Upgrades", "Advanced Tier Installer", tierInstallers, 8, 4);
        String eliteTierInstaller = at(tree, "Upgrades", "Elite Tier Installer", advancedTierInstaller, 9, 4);
        at(tree, "Upgrades", "Ultimate Tier Installer", eliteTierInstaller, 10, 4);
        String scan = at(tree, "Upgrades", "A new kind starts left alone", onePerMachine, 3, 5);
        String remove = at(tree, "Upgrades", "Managed at 0 means take out", scan, 3, 6);
        at(tree, "Upgrades", "Speed Upgrades in the Controller", speedUpgrade, 4, 2);
        at(tree, "Upgrades", "Any vault line takes your hand", collectExtras, 5, 6);
        String oneUpgrade = at(tree, "Upgrades", "Set all to max: one upgrade only", remove, 4, 6);
        at(tree, "Upgrades", "Numbers are remembered", oneUpgrade, 4, 7);
        String inspectReach = at(tree, "Upgrades", "Hover a row: who is reachable", collectExtras, 6, 6);
        at(tree, "Upgrades", "Stop is safe", inspectReach, 7, 6);

        String multiblockConstructor = at(tree, "Construction", "Multiblock Constructor", wireTheSquare, 2, 3);
        String buildAndRepair = at(tree, "Construction", "Build and repair", multiblockConstructor, 1, 3);
        String blueprintTable = at(tree, "Construction", "Blueprint Table", multiblockConstructor, 2, 4);
        String blueprintBuilder = at(tree, "Construction", "Blueprint Builder", blueprintTable, 2, 5);
        String atTheStake = at(tree, "Construction", "At the stake", blueprintBuilder, 1, 5);
        at(tree, "Construction", "Builder supplies", atTheStake, 0, 5);
        at(tree, "Construction", "Builder speed", blueprintBuilder, 2, 6);
        at(tree, "Construction", "Running large plants", buildAndRepair, 0, 3);
        at(tree, "Construction", "Cardboard Box", multiblockConstructor, 1, 4);
    }

    private String at(GuideAtlas.Tree tree, String topic, String name, String parent, int x, int y) {
        var chapter = numbers.get(topic);
        if (chapter == null) return parent;
        var pages = chapters.get(chapter).getAsJsonArray("pages");
        for (int i = 0; i < pages.size(); i++) {
            var page = pages.get(i).getAsJsonObject();
            if (!title(page).equals(name)) continue;
            var key = i == 0 ? topic : topic + "/" + name;
            addPage(tree, chapter, i, key, page, parent.isEmpty() ? new String[0] : new String[] {parent});
            tree.place(key, x * 53, y * 48);
            destinations.put(topic, "juganism_start");
            return key;
        }
        return parent;
    }

    private void workshop() {
        var map = atlas.tree("juganism", "Technology", "JUGANISM", stack("jugcraft:metallurgic_infuser"));
        firstMachines();
        branch("juganism_automation", "Automation",
                topic("Machine sides", "", "Machine sides > Automatic output",
                        "Machine sides > Start a line > Four more circuits > Wire the square > Feed the Infuser",
                        "Start a line > Stock the glass line > Stack the glass line > Power the glass line",
                        "Machine sides > Gauge Dropper", "Machine sides > Configuration Card",
                        "Machine sides > Network Reader > Dictionary"),
                topic("Item routing", "Machine sides",
                        "Precision Distributor > Splitting a stack > A purple face does both jobs > Your counts survive Balanced > Ctrl-click: most or least",
                        "Splitting a stack > A trickle shares like a stack > Eight Speed Upgrades: 0.2 s",
                        "Precision Distributor > Logistical Transporter > Logistical Sorter > Sorting a barrel > Sort by tag",
                        "Logistical Transporter > Restrictive Transporter",
                        "Logistical Transporter > Diversion Transporter", "Logistical Transporter > Faster lines",
                        "Precision Distributor > Bins > Packing a bin",
                        "A purple face does both jobs > Nothing pulls from it > A full output does not catch up",
                        "Bins > Fill it by hand", "Splitting a stack > An empty face is not waited for"),
                topic("Storage", "Item routing", "Security Desk > Personal Chest",
                        "Security Desk > Personal Barrel",
                        "Security Desk > Fluid Tanks > Dynamic Tank > Structural Glass",
                        "Dynamic Tank > Dynamic Valve",
                        "Security Desk > Chemical Tanks > Mid Chemical Tank > Max Chemical Tank > Larger tanks"),
                topic("QIO storage", "Storage",
                        "QIO Drive Array > QIO Drive > Hyper-Dense QIO Drive > Time-Dilating QIO Drive > Supermassive Drive",
                        "QIO Drive Array > QIO Dashboard > Portable QIO Dashboard > Craft in QIO",
                        "QIO Dashboard > QIO Importer", "QIO Dashboard > QIO Exporter",
                        "QIO Dashboard > QIO Redstone Adapter"),
                topic("Auto crafting", "QIO storage", "QIO Autocrafter > Order a craft > Check your queue",
                        "QIO Autocrafter > Formulaic Assemblicator > Repeating a formula > Reserve supplies"),
                topic("Digital mining", "Item routing", "Digital Miner > Seismic Vibrator > Seismic Reader",
                        "Digital Miner > Quantum Digital Miner > Plan a dig > Supply the miner",
                        "Plan a dig > Search for blocks > Backfill by rule", "Search for blocks > Filter library",
                        "Plan a dig > Miner warnings", "Digital Miner > Digital Miner Companion",
                        "Digital Miner > Dimensional Stabilizer > Anchor Upgrade",
                        "Backfill by rule > Stone Generator Upgrade"));
        branch("juganism_materials", "Ore & fluids",
                topic("Pumps", "",
                        "Electric Pump > Industrial Fluid Pump > Quantum Digital Pump > Drain a lake > Choose the outlet",
                        "Electric Pump > How much water? > Source Stabilizer",
                        "Electric Pump > Fluidic Plenisher", "Electric Pump > Mechanical Pipe"),
                topic("Stone", "Pumps", "Petrogenic Synthesizer > Supply and speed",
                        "Petrogenic Synthesizer > Synthesis Plant > Plant connections > Eight at once",
                        "Petrogenic Synthesizer > Hydro Condenser", "Petrogenic Synthesizer > Magma Synthesizer",
                        "Petrogenic Synthesizer > Precision Sawmill > Sawdust paper",
                        "Petrogenic Synthesizer > Combiner"),
                topic("Chemistry", "Pumps",
                        "Electrolytic Separator > Pressurized Tube > Chemical Infuser > Making sulfuric acid",
                        "Electrolytic Separator > Rotary Condensentrator > Bottling steam",
                        "Rotary Condensentrator > Liquid Hydrogen",
                        "Electrolytic Separator > Thermal Evaporation > Evaporation Controller > Evaporation Valve",
                        "Thermal Evaporation > Lithium from water", "Thermal Evaporation > Salt from brine"),
                topic("Ore processing", "Chemistry",
                        "Triple ore > Four ingots per ore > Five ingots per ore > Acid by hand > Dissolution Chamber > Chemical Washer > Chemical Crystallizer",
                        "Triple ore > Osmium Compressor", "Triple ore > Oredictionificator",
                        "Triple ore > Chemical Oxidizer",
                        "Triple ore > Tin and lead > Choosing a feed > Steel and osmium blocks",
                        "Chemical Crystallizer > Fluorite"),
                topic("Machining", "Ore processing", "CNC Rolling Mill > CNC Lathe",
                        "CNC Rolling Mill > CNC Stamper",
                        "CNC Rolling Mill > Presser > Print circuits > Network chips", "Presser > Silver backing",
                        "Presser > Workshop dolls",
                        "Presser > Press circuits > Pressing Factories > Nine at a time"),
                topic("Plastic and dye", "Chemistry",
                        "Pressurized Reaction Chamber > From plants to plastic > HDPE Pellets > HDPE Sheet > HDPE Rod",
                        "From plants to plastic > Recovering hydrogen",
                        "Pressurized Reaction Chamber > Building with gases > Ancient debris",
                        "Pressurized Reaction Chamber > Mixing dyes > Pigment Extractor > Pigment Mixer > Dye Base > Painting Machine",
                        "HDPE Sheet > Colored HDPE > HDPE Fences", "Colored HDPE > Slick HDPE > HDPE Roads",
                        "Colored HDPE > Glow Panels"));
        branch("juganism_power", "Generators",
                topic("Generators", "", "Your First Power > Bio Generator",
                        "Your First Power > Electrolytic Core > Gas Burner",
                        "Your First Power > Solar Cell > Solar Generator > Advanced Solar Generator",
                        "Your First Power > Wind Generator", "Your First Power > Sizing your power"),
                topic("Large plants", "Generators", "Large Heat Generator > Large Gas Burner",
                        "Large Heat Generator > Large Wind Generator",
                        "Large Heat Generator > Solar Heat Generator > Connect the trough > Look after the mirrors",
                        "Large Heat Generator > Running large plants"),
                topic("Wireless power", "Generators", "Wireless power > Receiver upgrades",
                        "Wireless power > Chargepad > Quantum Chargepad > Wireless Charging",
                        "Wireless power > Wireless Transmission > Connector > Network Controller > Network Tablet",
                        "Wireless power > Quantum Entangloporter > Separate gas links > Drain before moving"),
                topic("Steam and storage", "Generators", "Fuelwood Heater > Resistive Heater",
                        "Fuelwood Heater > Thermodynamic Conductor > Build a boiler > Superheating Element",
                        "Build a boiler > Boiler valves", "Build a boiler > Sodium cooling > Return the coolant",
                        "Build a boiler > Build a turbine > Cap the shaft > Steam to JE > Return the water",
                        "Fuelwood Heater > Induction Matrix > Induction Cell > Advanced Induction Cell > Elite Induction Cell > Ultimate Induction Cell",
                        "Induction Matrix > Induction Provider > Advanced Induction Provider > Elite Induction Provider > Ultimate Induction Provider",
                        "Induction Matrix > Induction Port"),
                topic("Fission", "Steam and storage", "Reprocessing fuel > Isotopic Centrifuge",
                        "Reprocessing fuel > Solar Neutron Activator",
                        "Reprocessing fuel > Fission Reactor Casing > Fission Reactor Port",
                        "Fission Reactor Casing > Fission Fuel Assembly > Control Rod Assembly",
                        "Fission Reactor Casing > Reactor Logic Adapter",
                        "Fission Reactor Casing > Radioactive Waste Barrel > Polonium Pellet",
                        "Radioactive Waste Barrel > Plutonium Pellet",
                        "Reprocessing fuel > Dosimeter > Geiger Counter"),
                topic("Fusion reactor", "Fission", "Fusion Reactor Frame > Reactor Glass > Laser Focus Matrix",
                        "Fusion Reactor Frame > Fusion Reactor Port",
                        "Fusion Reactor Frame > Making D-T Fuel > Heavy water",
                        "Fusion Reactor Frame > Fusion Reactor Controller > Fusion Reactor Logic Adapter"));
        branch("juganism_gear", "Meka gear",
                topic("Robit and tools", "", "Robit > Paint Robit", "Robit > Dictionary > Gauge Dropper",
                        "Dictionary > Network Reader > Industrial Alarm", "Robit > Lift Balloons",
                        "Robit > Walkie-Talkie", "Robit > Obsidian TNT"),
                topic("Travel", "Robit and tools",
                        "Teleportation Core > Teleporter Frame > Teleporter > Checking a landing",
                        "Teleportation Core > Portable Teleporter > Quantum Portable Teleporter"),
                topic("Movement", "Robit and tools", "Free Runners > Armored Free Runners",
                        "Free Runners > Scuba Mask > Scuba Tank", "Free Runners > Jetpack > Armored Jetpack",
                        "Jetpack > HDPE Reinforced Elytra"),
                topic("Meka-Tool", "Robit and tools",
                        "Atomic Disassembler > Meka-Tool > Modification Station > Module Base > Mining a vein > Shaping a tunnel",
                        "Module Base > Farming with the tool > Shearing", "Module Base > Attack Amplification",
                        "Module Base > Tool teleportation"),
                topic("MekaSuit", "Meka-Tool",
                        "MekaSuit > Modification Station > Module Base > Geothermal Generator Unit > Solar Recharging Unit",
                        "Module Base > Hydraulic Propulsion Unit > Locomotive Boosting Unit",
                        "Module Base > Gyroscopic Stabilization > Hydrostatic Repulsor",
                        "Module Base > Motorized Servo > Soul Surfer > Frost Walker",
                        "Module Base > Magnetic Attraction", "Module Base > Nutritional Injection",
                        "Module Base > Jetpack Unit > Gravitational Modulation", "Jetpack Unit > Elytra Unit",
                        "Module Base > Color Modulation", "Module Base > Laser Dissipation"),
                topic("Weapons", "Meka-Tool",
                        "Flamethrower > Electric Bow > Fiberglass Bow Limb > Bow Riser > Meka-Bow > Energy arrows",
                        "Meka-Bow > Bow handling", "Flamethrower > Katana Blade > Meka-Tana",
                        "Flamethrower > Fiber Optic Glass > Meka-Gun", "Flamethrower > Weapon upgrades",
                        "Flamethrower > Magnetizer"));
        branch("juganism_advanced", "Factories",
                topic("Factory lines", "", "Planting Station > Indoor harvest", "Planting Station > Kitchen cuts",
                        "Planting Station > More lanes > Shared tanks > Chemical factories",
                        "Planting Station > Food by the stack > Make nutrient gas > Nutritional Liquifier > Canteen"),
                topic("Bulk processing", "Factory lines",
                        "Large machines > Advanced electrolysis > Large Separator",
                        "Large machines > Large Pigment Mixer", "Large machines > Large Rotary",
                        "Large machines > Large solar array", "Large machines > Bulk synthesis"),
                topic("Ore refinery", "Bulk processing",
                        "Quantum Ore Refinery > Ore Refinery Casing > Refinery frame > Refinery ports",
                        "Quantum Ore Refinery > Refinery levels > Sending ingots"),
                topic("Overclockers", "Factory lines", "Time Overclockers > Faster factories > Factory limits",
                        "Time Overclockers > Clock targets",
                        "Time Overclockers > Supraquantum speed > Digital Overclocker"),
                topic("Radiation", "Bulk processing", "Dosimeter > Geiger Counter",
                        "Dosimeter > Lead Hazmat Mask > Lead Hazmat Gown > Lead Hazmat Pants > Lead Hazmat Boots",
                        "Dosimeter > Radiation Shielding > Geiger Unit", "Radiation Shielding > Dosimeter Unit",
                        "Radiation Shielding > Inhalation Purification"),
                topic("Antimatter", "Radiation", "SPS Casing > SPS Port", "SPS Casing > Supercharged Coil",
                        "SPS Casing > Antimatter Pellet > Nucleosynthesizer",
                        "SPS Casing > Laser > Laser Amplifier > Laser Tractor Beam",
                        "Nucleosynthesizer > Workshop Recycler > Collect unstable gas > Make UU-Matter > Copy a sample",
                        "Make UU-Matter > Fluid Replicator", "Make UU-Matter > Chemical Replicator"));
        sign(map, "First steps", "", 0, 0);
        sign(map, "First machines", "First steps", 1, 0);
        sign(map, "Machining", "First machines", 1, -1);
        sign(map, "Alloy Forge", "First machines", 2, -1);
        sign(map, "Circuit Forge", "Alloy Forge", 3, -1);
        sign(map, "Upgrades", "Circuit Forge", 4, -1);
        sign(map, "Overclockers", "Upgrades", 5, -1);
        sign(map, "Robit and tools", "Alloy Forge", 2, -2);
        sign(map, "Travel", "Robit and tools", 1, -2);
        sign(map, "Movement", "Robit and tools", 2, -3);
        sign(map, "Meka-Tool", "Robit and tools", 3, -2);
        sign(map, "MekaSuit", "Meka-Tool", 4, -2);
        sign(map, "Weapons", "Meka-Tool", 4, -3);
        sign(map, "Machine sides", "First machines", 2, 0);
        sign(map, "Item routing", "Machine sides", 3, 0);
        sign(map, "Storage", "Item routing", 4, 0);
        sign(map, "QIO storage", "Storage", 5, 0);
        sign(map, "Auto crafting", "QIO storage", 6, 0);
        sign(map, "Generators", "First steps", 0, 1);
        sign(map, "Pumps", "First machines", 1, 1);
        sign(map, "Ore processing", "First machines", 2, 1);
        sign(map, "Digital mining", "Ore processing", 3, 1);
        sign(map, "Factory lines", "Item routing", 4, 1);
        sign(map, "Bulk processing", "Factory lines", 5, 1);
        sign(map, "Ore refinery", "Bulk processing", 6, 1);
        sign(map, "Large plants", "Generators", 0, 2);
        sign(map, "Stone", "Pumps", 1, 2);
        sign(map, "Chemistry", "Pumps", 2, 2);
        sign(map, "Plastic and dye", "Chemistry", 3, 2);
        sign(map, "Construction", "Factory lines", 4, 2);
        sign(map, "Wireless power", "Construction", 5, 2);
        sign(map, "Steam and storage", "Large plants", 0, 3);
        sign(map, "Fission", "Steam and storage", 1, 3);
        sign(map, "Radiation", "Fission", 2, 3);
        sign(map, "Antimatter", "Radiation", 3, 3);
        sign(map, "Fusion reactor", "Fission", 2, 4);
    }

    private void industry() {
        var map = atlas.tree("engineering", "Technology", "Engineering", stack("jugcraft:engineers_handbook"));
        branch("engineering_mechanical", "Mechanics",
                topic("Starter workshop", "",
                        "From clay to alloys > A bench and three tools > Quartz and starter silicon",
                        "A bench and three tools > Connecting the first machine",
                        "From clay to alloys > Cast at a bulk foundry > Run a batch press"),
                topic("Materials", "Starter workshop", "Ores > Geo-Resonance Prospector > Deposit Drill",
                        "Geo-Resonance Prospector > Ore Drill", "Ores > Ore Processing > Parts"),
                topic("Ore Processing", "Materials", "Pulverizer > Ore Washer", "Pulverizer > Sieve",
                        "Pulverizer > Sawmill"),
                topic("Processing", "Starter workshop",
                        "Electric Furnace > Crusher > Alloy Smelter > Arc Furnace Controller",
                        "Electric Furnace > Metal Press > Wire Drawer > Circuit Assembler > Auto-Crafter"),
                topic("Power", "Starter workshop",
                        "Coal Generator > Solar Panel > Advanced Solar Panel > Solar Tracker > Heliostat > Solar Receiver",
                        "Coal Generator > Steam Generator > Steam Engine > Large Steam Engine",
                        "Coal Generator > Geothermal Generator", "Coal Generator > Wind Turbine",
                        "Coal Generator > Battery Box > Copper Cable > Silver Cable > Aluminum Cable",
                        "Coal Generator > Hand Crank > Iron Shaft > Brass Gearbox > Belt Pulley > Drive Belt",
                        "Iron Shaft > Dynamo > Electric Motor", "Dynamo > Magnet Dynamo > Magnet Motor",
                        "Brass Gearbox > Flywheel"),
                topic("Renewables", "Power", "Water Wheel > Cobblestone Generator", "Water Wheel > Tree Farm"),
                topic("Upgrades", "Processing", "Speed Upgrade > Efficiency Upgrade",
                        "Speed Upgrade > Automation Upgrade > Comparators"),
                topic("Powered Ore Surveys", "Materials", "Ore Scanner > Advanced Ore Scanner"));
        branch("engineering_distribution", "Logistics",
                topic("Logistics", "", "Factory lines > Your first line > When a line stops",
                        "Your first line > Read a running line > Measure delivery",
                        "Your first line > Power a wire line > Stack a steam line",
                        "Factory lines > Build a first line > Run a pump > Read joined tanks > Read a reserve",
                        "Build a first line > Mark a machine socket > Read a conversion > Choose a drive",
                        "Build a first line > From a build list > Use earlier leftovers",
                        "Run a pump > Walk a fluid line",
                        "Read a reserve > One bell per shortage > Refill while away",
                        "Read a running line > Follow a sample > Find a weak cable",
                        "Follow a sample > Follow rotation", "Build a first line > Reuse a machine",
                        "Factory lines > Machine Sides > Brass Item Pipe > Pneumatic Extractor > High-Pressure Extractor",
                        "Brass Item Pipe > Item Sorter", "Machine Sides > Conveyor > Conveyor Splitter",
                        "Conveyor > Conveyor Slope", "Machine Sides > Brass Wrench"),
                topic("Storage Crates", "Logistics",
                        "Bronze Storage Crate > Steel Storage Crate > Invar Storage Crate > Stainless Steel Storage Crate",
                        "Steel Storage Crate > Aluminum Storage Crate > Titanium Storage Crate > Tungsten Storage Crate"),
                topic("Storage", "Storage Crates", "Item Crate > Capacitor Bank", "Item Crate > Steel Tank",
                        "Item Crate > Gas Holder"),
                topic("Fluids", "Logistics", "Bronze Fluid Pipe > Steel Fluid Pipe",
                        "Bronze Fluid Pipe > Fluid Valve > Fluid Filter",
                        "Bronze Fluid Pipe > Tinplate Tank > Joined Tanks and Gauges",
                        "Bronze Fluid Pipe > Electric Pump > Heavy Pump"),
                topic("Electronics", "Logistics", "From Sand to Silicon > Lithography Station > Processors",
                        "From Sand to Silicon > Network Terminal > Control Networks > Logic Controller > The Control Room"),
                topic("Advanced Electronics and Automation", "Electronics",
                        "From silicon to a polished wafer > Wafer reagents and waste > Exposure and useful chips > Recipe priorities and stock targets"));
        branch("engineering_metals", "Steel & tools",
                topic("Steel", "",
                        "Coke Oven > Steel Foundry > Charging Station > Mining Drill > Silk Touch Module",
                        "Mining Drill > Fortune Module", "Charging Station > Chainsaw",
                        "Charging Station > Rocket Pack",
                        "Charging Station > Efficiency Module > Overclock Module",
                        "Efficiency Module > Range Module", "Efficiency Module > Capacity Module",
                        "Steel Foundry > Bronze and Steel Gear > Steampunk and Kaiser Armor > Kaiser Pattern",
                        "Bronze and Steel Gear > Thallite Gear > Earthbound Armor",
                        "Bronze and Steel Gear > Arms: Swords > Arms: Maces and Hammers",
                        "Arms: Swords > Arms: Polearms",
                        "Arms: Swords > Arms: Blades of Skill > Arms: Twinblade, Nodachi, Earthbreaker",
                        "Arms: Blades of Skill > Arms: Katar, Moonblade, Kusarigama",
                        "Arms: Blades of Skill > Arms: Katana and Brazier Mace",
                        "Arms: Swords > Arms: Heavy and Long > Arms: Two Hands > Arms: The Two-Handers > Arms: Masterworks",
                        "Arms: Heavy and Long > Arms: Kama and War Pick",
                        "Arms: Swords > Arms: Weapon Arts > Arms: Styles > Arms: Trophies > Arms: Armor Sets",
                        "Arms: Swords > Arms: Longbow and Arbalest", "Arms: Swords > Arms: Shields",
                        "Arms: Swords > Arms: Thrown Arms", "Bronze and Steel Gear > Paxels",
                        "Steel Foundry > Workshop Equipment > Scuba Gear",
                        "Workshop Equipment > Free Runners > Power Katana and Power Bow",
                        "Workshop Equipment > Powered Exosuit > Liveries",
                        "Workshop Equipment > Pneumatic Grapple",
                        "Workshop Equipment > Chemical Grenades > Gas Mask",
                        "Workshop Equipment > Foam Sprayer > Concrete", "Workshop Equipment > Medicines"),
                topic("Stainless and Structural Alloys", "Steel",
                        "Regional chromite to stainless steel > Chemical vessels and precision valves",
                        "Regional chromite to stainless steel > Lightweight structural alloy > Alloy cladding and drone propellers"),
                topic("Ceramics and Precision", "Steel",
                        "Ceramics: powder to finished part > Precision parts and their uses > Specialist zirconia tooling",
                        "Precision parts and their uses > Precision Finishing Station"),
                topic("Mineral Sand Processing", "Ceramics and Precision",
                        "Start here: find and choose a sand > Four sands, familiar machines > Short zirconia tooling",
                        "Four sands, familiar machines > Independent rare-earth recovery",
                        "Four sands, familiar machines > Garnet abrasives"),
                topic("Batteries and Power Management", "Stainless and Structural Alloys",
                        "Lead-acid workshop storage > Expanded lithium cells",
                        "Lead-acid workshop storage > Paired flow modules and mineral electrolyte",
                        "Lead-acid workshop storage > Local battery controls"));
        branch("engineering_industry", "Chemistry",
                topic("Chemistry", "",
                        "Industrial Chemistry > Electrolytic Cell > Electrolytic Separator > Bulk Electrolytic Separator",
                        "Electrolytic Cell > Chemical Reactor > Chemical Oxidizer > Bulk Chemical Oxidizer",
                        "Chemical Reactor > Bulk Chemical Reactor", "Chemical Reactor > Electroplating Bath",
                        "Chemical Reactor > Rubber > Glass Chemistry", "Rubber > Plastic Blocks",
                        "Electrolytic Cell > Chlorine and Lye",
                        "Industrial Chemistry > Industrial Fermenter > Bulk Fermenter",
                        "Industrial Fermenter > Anaerobic Digester > Biogas Cleaner > Digestate Separator",
                        "Industrial Fermenter > Heated Mashing Station > Chemical Distillation Station",
                        "Industrial Chemistry > Coal Gasifier > Gas Cleanup and Separation Rack > Fuel Cell",
                        "Gas Cleanup and Separation Rack > Gas Burning Generator > Large Gas Burning Generator > Combined Cycle Power Plant",
                        "Gas Cleanup and Separation Rack > Gas Scrubber",
                        "Industrial Fermenter > Bio Generator > Large Bio Generator",
                        "Industrial Chemistry > Nitrogen Chemistry > Air Separation Unit > Synthesis Converter > Chemical Infuser > Bulk Chemical Infuser",
                        "Nitrogen Chemistry > Ammonia Chiller > Cryogenic Liquefier > Gas Cylinders > Grenades",
                        "Nitrogen Chemistry > Fertilizer",
                        "Industrial Chemistry > Aluminum, the Real Way > Titanium",
                        "Aluminum, the Real Way > Leaching > Lithium Battery Bank > Flow Battery",
                        "Aluminum, the Real Way > Bauxite Digestion Vessel > Filter Press > Industrial Oven > Aluminum Reduction Cell",
                        "Titanium > Coastal Seawater Intake > Concentrator > Mineral Conditioning Station > Chloride Drying Oven > Magnesium Electrolysis Cell",
                        "Titanium > Titanium Chlorination Vessel > Titanium Reduction Retort",
                        "Industrial Chemistry > Monomer Preparation Unit > Polymerization Kettle > Polymer Extruder > Polymer Molding Press",
                        "Polymer Extruder > Clean Polymer Reclaimer",
                        "Industrial Chemistry > Acid Concentrator > Chemical Dissolution Chamber",
                        "Acid Concentrator > Fluorocarbon Reactor > Fluoromonomer Cracker > PTFE Sintering Oven > Lined Fluorochemical Reactor",
                        "PTFE Sintering Oven > Precision Finishing Station > Wafer Wet-processing Bench > Release Coater",
                        "Industrial Chemistry > Four shared process machines"));
        branch("engineering_fuels", "Oil & farming",
                topic("Oil", "",
                        "Crude Oil > Pumpjack > Distillation Tower > Catalytic Cracker > Cracking Catalyst",
                        "Pumpjack > Fracking Rig", "Pumpjack > Settling Plant",
                        "Distillation Tower > Fuel Values > Diesel Generator", "Fuel Values > Gas Turbine",
                        "Fuel Values > Diesel Engine > Advanced Combustion Engine",
                        "Distillation Tower > Polymerization Reactor > Asphalt",
                        "Distillation Tower > Hydrotreater > Premium Fuels",
                        "Diesel Generator > Heat Recovery Unit"),
                topic("Rocketry", "Oil", "Rocket Fuel > Rocket Workshop > Rockets > Rocket Post",
                        "Rocket Workshop > Ziplines", "Rocket Workshop > Rocket Launcher",
                        "Rocket Fuel > Liquid Fuels", "Rocket Fuel > Booster Rails"),
                topic("Cryogenics and Rocket Fuels", "Oil",
                        "One liquefier, three cooling stages > Insulated storage and gas recovery",
                        "One liquefier, three cooling stages > Storable propellants and residue > MMH: the second storable fuel > Loaded motors for rockets you already have"),
                topic("Synthetic Fuels and Recovery", "Oil",
                        "Independent cobalt supply > Clean gases to synthetic crude > One refinery, standard finished fuels",
                        "Clean gases to synthetic crude > Recover process water, contain residues"),
                topic("Phosphate Processing and Fertilizers", "Oil",
                        "Phosphate into useful supplies > Choose a fertilizer for your farm > Sprinklers and hydroponics",
                        "Phosphate into useful supplies > Gypsum and battery integration",
                        "Phosphate into useful supplies > Food-grade acid and cola"),
                topic("Farming", "Phosphate Processing and Fertilizers",
                        "Crop Harvester > Hydroponic Bay > Sprinkler", "Crop Harvester > Cotton"));
        branch("engineering_pharmacy", "Pharmacy",
                topic("Pharmacology", "",
                        "Coffee and Caffeine > Early Pharmacy > Dosing and Side Effects > Strain and Redosing > Drug Display Settings",
                        "Early Pharmacy > Laboratory Analyzer > Pharmaceutical Separator > Formulation Press",
                        "Early Pharmacy > Building a Pharmacy > Autoclave > Sterile Filler > Cultures and Sterile Stocks > Sterile Medicine Effects",
                        "Building a Pharmacy > Precision Pharmacy > Precision Drug Effects",
                        "Coffee and Caffeine > Mash and Conditioning Barrel > Moonshine Still > Alcohol and Spirits > Masterwork Reserve",
                        "Precision Pharmacy > Controlled-release Materials > Extended-release Pharmacy",
                        "Coffee and Caffeine > Botanical Perception Crops > Perception Manufacturing > Perception Effects and Dream Study > Reverie Workshop > The Underchoir > Collect a sky > Weave your own tiles > The paper theatre",
                        "The Underchoir > A second shore > Mirror duets",
                        "A second shore > Meridian Market > The Thirteenth Hour > Keeper patterns"));
        branch("engineering_rail", "Rail & port",
                topic("Railways", "", "Trains > Coupling and fuel"),
                topic("Railway Stations", "Railways", "Make a stop > Set departures > Read the platform",
                        "Make a stop > Move goods > Sort deliveries", "Make a stop > Furnish a station",
                        "Make a stop > Lay a broad curve"),
                topic("Harbor Tideworks", "Railways", "Read the tide > Build an intake > Wire a harbor",
                        "Read the tide > Dress the pier"));
        branch("engineering_build", "Millworks",
                topic("Millworks and Factory Building", "",
                        "Set out a mill > Cast the foundations > Raise the steel frame > Glaze and roof",
                        "Raise the steel frame > Open a loading bay > Read a production line",
                        "Raise the steel frame > Fit out the shop"),
                topic("Pattern Shop", "Millworks and Factory Building",
                        "Fit a casting floor > Keep the tools to hand", "Fit a casting floor > Hang the hoist",
                        "Fit a casting floor > Open the shift office"),
                topic("Sunline Works", "Millworks and Factory Building", "Build a daylight hall > Let in light",
                        "Build a daylight hall > Round the street corner > Number the bays"),
                topic("Winter County Fair", "Millworks and Factory Building",
                        "Hold a county fair > Read a family > Northern Hart sewing",
                        "Read a family > Bramble sewing", "Read a family > Buttercup sewing",
                        "Read a family > Moon Garden sewing"),
                topic("Falling Stars", "Millworks and Factory Building",
                        "Catch a falling star > Keep a collection > Use spare stones",
                        "Keep a collection > Fit out the museum > Glaze the dome > Build the gallery"),
                topic("Castles of the Three Banners", "Millworks and Factory Building",
                        "Lay the curtain wall > Build the gatehouse > Roof and upper rooms",
                        "Lay the curtain wall > Choose a house > Set the great hall > Furnish the gallery"));
        // The older edition repeats the JUGANISM pages. Give these a single destination.
        var stage = numbers.get("Progression");
        var intro = numbers.get("Getting Started");
        if (stage == null || intro == null) return;
        lesson(map, stage, "The Road Ahead", "", 0, 0);
        lesson(map, intro, "Welcome, Engineer", "The Road Ahead", 0, -1);
        lesson(map, stage, "1. JUGANISM", "The Road Ahead", 1, 0);
        lesson(map, intro, "Milestones", "1. JUGANISM", 1, 1);
        lesson(map, stage, "2. Workshop", "1. JUGANISM", 2, -1);
        jump(map, "Starter workshop", "2. Workshop", 1, -2);
        jump(map, "Millworks and Factory Building", "Starter workshop", 0, -2);
        lesson(map, stage, "3. Rotation and Logistics", "2. Workshop", 2, -2);
        jump(map, "Railways", "3. Rotation and Logistics", 2, -3);
        jump(map, "Logistics", "3. Rotation and Logistics", 3, -2);
        lesson(map, intro, "Milestones (2)", "2. Workshop", 1, -1);
        lesson(map, intro, "Milestones (3)", "Starter workshop", 1, -3);
        lesson(map, intro, "Milestones (4)", "Railways", 3, -3);
        lesson(map, intro, "Milestones (19)", "Logistics", 3, -1);
        lesson(map, stage, "4. Steel", "1. JUGANISM", 2, 0);
        jump(map, "Steel", "4. Steel", 2, 1);
        lesson(map, intro, "Milestones (5)", "Steel", 2, 2);
        lesson(map, intro, "Milestones (6)", "Milestones (5)", 1, 3);
        lesson(map, intro, "Milestones (7)", "Milestones (5)", 2, 3);
        lesson(map, intro, "Milestones (8)", "Milestones (7)", 3, 3);
        lesson(map, intro, "Milestones (9)", "Milestones (6)", 0, 3);
        lesson(map, stage, "5. Oil", "4. Steel", 3, 0);
        jump(map, "Oil", "5. Oil", 3, 1);
        lesson(map, intro, "Milestones (10)", "Oil", 3, 2);
        lesson(map, intro, "Milestones (11)", "Milestones (10)", 4, 2);
        lesson(map, intro, "Milestones (13)", "Milestones (11)", 4, 3);
        lesson(map, stage, "6. Chemistry", "5. Oil", 4, 0);
        jump(map, "Chemistry", "6. Chemistry", 4, 1);
        lesson(map, intro, "Milestones (12)", "Chemistry", 5, 1);
        lesson(map, intro, "Milestones (20)", "Milestones (13)", 5, 2);
        lesson(map, intro, "Milestones (21)", "Milestones (20)", 5, 3);
        lesson(map, stage, "9. Special Materials", "6. Chemistry", 5, 0);
        jump(map, "Pharmacology", "9. Special Materials", 6, 0);
        lesson(map, intro, "Milestones (15)", "Pharmacology", 6, 1);
        lesson(map, intro, "Milestones (14)", "9. Special Materials", 6, -1);
        lesson(map, intro, "Milestones (16)", "9. Special Materials", 5, -1);
        lesson(map, intro, "Milestones (22)", "6. Chemistry", 4, -1);
        lesson(map, stage, "7. Electronics", "Milestones (16)", 5, -2);
        lesson(map, stage, "8. Late Game", "7. Electronics", 4, -2);
        lesson(map, intro, "Milestones (17)", "7. Electronics", 6, -2);
        lesson(map, intro, "Milestones (18)", "Milestones (17)", 6, -3);
    }

    private void lesson(GuideAtlas.Tree tree, int chapter, String name, String parent, int x, int y) {
        var pages = chapters.get(chapter).getAsJsonArray("pages");
        for (int i = 0; i < pages.size(); i++) {
            var page = pages.get(i).getAsJsonObject();
            if (!title(page).equals(name)) continue;
            if (name.equals("1. JUGANISM") && numbers.containsKey("JUGANISM")) {
                var item = icon(page);
                tree.node(name, item, "JUGANISM", "Follow power, circuits and machines into the workshop.",
                        carrying(item), () -> atlas.open("juganism", ""), parent);
            } else addPage(tree, chapter, i, name, page, parent.isEmpty() ? new String[0] : new String[] {parent});
            tree.place(name, x * 52, y * 48);
            return;
        }
    }

    private void jump(GuideAtlas.Tree tree, String name, String parent, int x, int y) {
        if (!destinations.containsKey(name)) return;
        var chapter = chapters.get(numbers.get(name));
        var first = chapter.getAsJsonArray("pages").get(0).getAsJsonObject();
        var item = switch (name) {
            case "Steel" -> stack("jugcraft:coke_oven");
            case "Oil" -> stack("jugcraft:pumpjack");
            default -> icon(chapter);
        };
        tree.node(name, item, name, tip(first), carrying(item), () -> atlas.open(destinations.get(name), name), parent);
        tree.place(name, x * 52, y * 48);
    }
}
