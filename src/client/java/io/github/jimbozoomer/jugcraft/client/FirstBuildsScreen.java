package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.guide.FirstBuilds;
import io.github.jimbozoomer.jugcraft.guide.FirstBuilds.Path;
import io.github.jimbozoomer.jugcraft.prospecting.OsmiumCheck;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Worked examples beside the technology map. Quantities use the stock pack. */
public final class FirstBuildsScreen extends Screen {
    private record Card(String title,String note,String icon,String diagram,String caption,String body) {}
    private static final Card KIT=new Card("Packing list","Stock pack estimate","minecraft:bundle","","","");
    private static final Card GENERATOR=new Card("Build the generator","One furnace inside","heat_generator",
            "minecraft:iron_ingot minecraft:iron_ingot minecraft:iron_ingot / minecraft:oak_planks osmium_ingot minecraft:oak_planks / minecraft:copper_ingot minecraft:furnace minecraft:copper_ingot",
            "Heat Generator","Set it down with one free side. Let it burn coal when your infuser is ready. One coal produces 16,000 JE.");
    private static final Card INFUSER=new Card("Add the infuser","Place beside the generator","metallurgic_infuser",
            "minecraft:iron_ingot minecraft:furnace minecraft:iron_ingot / minecraft:redstone osmium_ingot minecraft:redstone / minecraft:iron_ingot minecraft:furnace minecraft:iron_ingot",
            "Metallurgic Infuser","Place the two machines against each other. Put fuel in the generator. The green bar on the infuser shows its charge. Keep the output slot free.");
    private static final Card CARBON=new Card("Infuse twice","Move the result back to Input","enriched_iron",
            "minecraft:coal minecraft:iron_ingot enriched_iron / minecraft:coal enriched_iron steel_dust","Two coal per steel",
            "Put coal in Feed and iron in Input. Take the Enriched Iron and put it back into Input. Collect the Steel Dust. The two passes together use 20 carbon units. One charcoal can replace both feed coal.");
    private static final Card SMELT=new Card("Smelt the dust","Keep a spare furnace","minecraft:furnace",
            "steel_dust minecraft:furnace steel_ingot","One ingot per dust",
            "Use your fourth furnace to smelt the Steel Dust. Save enough fuel for this last firing. If you plan to build a cable, smelt both dust together.");
    private static final Card CIRCUIT_JOB=new Card("Make a circuit","Two dust per osmium","basic_circuit",
            "minecraft:redstone minecraft:redstone . / osmium_ingot metallurgic_infuser basic_circuit","One circuit in ten seconds",
            "Put redstone dust in Feed and osmium ingots in Input. Each circuit uses 20 redstone units and 10,000 JE. Look at the status line if the arrow stops.");
    private static final Card FIND=new Card("Look for osmium","Try Y 12 or high mountains","osmium_ore",
            "osmium_ore raw_osmium osmium_ingot","Stone pick or better",
            "Look for pale blue flecks around Y 12 or in high mountains in new terrain. Bring an iron pickaxe for redstone. Tools and a crafting table are extra. Smelt all metal in one furnace before using it in a recipe.");
    private static final List<Card> POWER=List.of(KIT,FIND,
        new Card("Smelt twelve ores","Use two coal in one furnace","minecraft:furnace",
            "minecraft:raw_iron minecraft:raw_copper raw_osmium","Seven iron, two copper, three osmium",
            "Feed each ore in turn before the fire dies. Set aside one osmium ingot and two redstone dust for your first circuit. Save the last coal for the generator."),
        GENERATOR,INFUSER,CIRCUIT_JOB);
    private static final List<Card> STEEL=List.of(KIT,FIND,
        new Card("Reserve fuel","Two power jobs","heat_generator",
            "minecraft:coal heat_generator metallurgic_infuser","Seven coal from scratch",
            "Keep two coal for smelting the metals, two for the Heat Generator, two for carbon and one for smelting Steel Dust. Build four furnaces and save one for the end."),
        GENERATOR,INFUSER,CARBON,SMELT);
    private static final List<Card> CABLE=List.of(KIT,
        new Card("Prepare two steel","Two passes for each ingot","steel_ingot",
            "heat_generator metallurgic_infuser steel_ingot","Four infusions",
            "Smelt nine iron, two copper and two osmium before assembling your machines. Budget three coal for power and four for Feed. Keep a fourth furnace for the dust."),
        GENERATOR,INFUSER,CARBON,SMELT,
        new Card("Connect machines","Eight cables at a time","basic_universal_cable",
            "steel_ingot minecraft:redstone steel_ingot","Basic Universal Cable",
            "Lay a continuous line from the generator to the next machine. Check its energy bar. For a larger factory machine, connect to the power socket."));
    private static final List<Card> CIRCUIT=List.of(KIT,FIND,
        new Card("Reserve four ingots","Allow three coal for power","osmium_ingot",
            "osmium_ingot minecraft:redstone basic_circuit","Four osmium and eight dust",
            "Smelt six osmium, seven iron and two copper in one furnace. Keep four osmium ingots and eight redstone dust for the batch. Three coal in the generator cover all four jobs."),
        GENERATOR,INFUSER,CIRCUIT_JOB,
        new Card("Enrich next time","Save seven redstone dust","enrichment_chamber",
            "minecraft:redstone enrichment_chamber enriched_redstone","80 units from one piece",
            "After you make a Steel Casing, use two circuits to build an Enrichment Chamber. Enrich one redstone dust and put it into Feed. That gives enough units for another four circuits."));
    private static final List<Card> OLD_STEEL=List.of(KIT,
        new Card("Fire the bricks","Two heats for stone","minecraft:bricks",
            "minecraft:clay_ball minecraft:brick minecraft:bricks","Eleven brick blocks",
            "Start with a table, mining tools and two ordinary furnaces. The list includes those furnaces. Use them before assembly.\nFire 44 clay balls and combine the bricks in squares. Smelt 17 iron. Smelt three cobblestone to stone, then again to smooth stone. These 67 smelts assume continuous loads. Reserve a separate coal for coke."),
        new Card("Make the bench","Cold metal work","workshop_bench",
            "minecraft:crafting_table minecraft:oak_planks minecraft:cobblestone workshop_bench","One extra table",
            "Combine an extra crafting table, four planks and two cobblestone. This is a hand workshop. Leave room at the front to work. If you traded for two iron plates you can skip the bench and hammer."),
        new Card("Hammer two plates","Start Work at the bench","workshop_hammer",
            "minecraft:iron_ingot workshop_hammer iron_plate","One iron per plate",
            "Place two iron ingots side by side with a stick below the right one. Put the hammer in the bench tool slot. Select Iron Plate, supply iron and choose Start Work. Stay at the bench. Collect two plates. No power or hot insert is needed."),
        new Card("Bake the coke","Reserve one coal","coke_oven",
            "minecraft:bricks minecraft:iron_ingot minecraft:bricks / minecraft:bricks minecraft:furnace minecraft:bricks / minecraft:bricks minecraft:iron_ingot minecraft:bricks","Crafting table",
            "Leave a two-by-two base and three clear blocks of height for the chimney. One placement builds the oven. Give it real coal and collect one coke after about 30 seconds. Traded coke also works."),
        new Card("Raise the foundry","Leave five blocks high","steel_foundry",
            "minecraft:bricks minecraft:hopper minecraft:bricks / iron_plate minecraft:blast_furnace iron_plate / minecraft:bricks minecraft:bricks minecraft:bricks","Crafting table",
            "Make a hopper from a chest and five iron. Make a blast furnace with the second ordinary furnace, five iron and three smooth stone. Assemble as shown. Clear a two-by-two footprint five blocks high before placing."),
        new Card("Pour the first ingot","Heat without electricity","steel_ingot",
            "minecraft:iron_ingot coke steel_ingot","Iron and coke make steel",
            "Feed one iron ingot and one coke into the foundry. Leave the output free. A normal heat takes about 20 seconds. You can do the entire run before building a generator.\nExplore the mechanical workshop, construction materials or ore recovery at your own pace. Return to the technology map for the next machine."));
    private static final List<Card> OLD_CABLE=List.of(KIT,
        new Card("Build a small kiln","Keep one furnace","small_ceramic_kiln",
            "minecraft:bricks minecraft:furnace small_ceramic_kiln","Four brick blocks and a furnace",
            "Use an ordinary furnace to make 16 bricks. Make four brick blocks. Place them above, below and either side of the furnace in a crafting table. Finish smelting your copper and tin before using up the furnace."),
        new Card("Fire the insulation","Two pieces in one job","ceramic_insulator",
            "minecraft:clay_ball unfired_insulator ceramic_insulator","One ball makes a pair",
            "Craft one clay ball alone. Put both unfired pieces in the kiln. Choose ceramic insulators, supply fuel and take both finished pieces. Bought insulators skip the kiln."),
        new Card("Cut six wires","Two runs at the bench","wire_cutters",
            "minecraft:iron_ingot minecraft:stick wire_cutters / minecraft:copper_ingot copper_wire","One ingot gives three wires",
            "Make cutters with two iron ingots above two sticks, leaving the middle column empty. At the Workshop Bench select copper wire, fit the cutters, load two copper ingots and start work. Keep the menu open while you work."),
        new Card("Wrap the cable","Craft eight together","copper_cable",
            "copper_wire copper_wire copper_wire / ceramic_insulator tin_ingot ceramic_insulator / copper_wire copper_wire copper_wire","Any arrangement",
            "Craft six wires with two fired insulators and one tin ingot. This makes eight lengths of the same copper cable as the shorter three-ingot recipe. Use them in a generator line or keep a spare run for expansion."));
    private static final List<Card> OLD_CIRCUIT=List.of(KIT,
        new Card("Fire the pottery","Two linings and a pot","small_ceramic_kiln",
            "unfired_ceramic_lining basic_ceramic_lining / unfired_ceramic_crucible ceramic_crucible","Use the small kiln",
            "Make two T shapes of four clay balls for linings. Fill the outside of a grid with seven clay balls, leaving the top middle and centre empty for a pot. Fire each in the kiln. One lining installs directly. The other goes into the heat insert."),
        new Card("Fit the crucible","Install both ceramics","small_crucible_furnace",
            "minecraft:bricks minecraft:furnace small_crucible_furnace / basic_ceramic_lining ceramic_crucible crucible_heat_insert","Three separate fittings",
            "Craft a furnace between two brick blocks. Add another brick block above each side. Fit the pot and one basic lining. For silicon, craft the other lining with two brick blocks and fit that insert. Bought silicon skips the insert and air supply."),
        new Card("Pump for silicon","Aim the bellows inward","crucible_bellows",
            "minecraft:leather iron_shaft crucible_bellows / minecraft:quartz minecraft:charcoal silicon","One quartz and one charcoal",
            "Craft bellows with four planks, two leather and one iron shaft. Place beside the crucible with the nozzle facing into it. Select silicon, load quartz and charcoal as ingredients, add separate fuel and start pumping. Stay in the menu or drive the bellows from behind."),
        new Card("Alloy the solder","One batch leaves a spare","solder_ingot",
            "tin_ingot lead_ingot solder_ingot","Tin and lead make two",
            "Smelt raw tin and lead. Put one ingot of each into the fitted crucible furnace. Select solder and supply heat. Keep the second bar. Bought solder and silicon together skip the entire crucible setup."),
        new Card("Wire the bench","One cut gives three","wire_cutters",
            "minecraft:copper_ingot wire_cutters copper_wire","Keep a second copper ingot",
            "Select wire on a Workshop Bench. Fit wire cutters and work one copper ingot into three wires. Craft the soldering tool separately with one copper ingot, a stick and a clay ball."),
        new Card("Finish four circuits","Use wire and solder","soldering_tool",
            "silicon copper_wire solder_ingot basic_circuit","One silicon, three wires, one solder",
            "At the bench choose the four-circuit job. Fit the soldering tool, supply fuel and add the parts. Start work and stay at the bench. Other circuit jobs use different ingredients and give fewer boards."));
    private static final List<Card> CAST=List.of(KIT,
        new Card("Save the old foundry","Make steel before upgrading","steel_foundry",
            "minecraft:iron_ingot coke steel_ingot steel_block","Steel tab, then Unpowered",
            "Keep four loose bricks for the two blanks. Make 27 steel ingots for three blocks before picking up the ordinary foundry. Keep two more for basin plates and four for the first pour. If a bulk foundry is already available, mark it under Placed. It can handle fresh heats too."),
        new Card("Build the bulk shell","Five across and six deep","bulk_steel_foundry",
            "steel_block minecraft:hopper steel_block / minecraft:blast_furnace steel_foundry minecraft:blast_furnace / minecraft:bricks steel_block minecraft:bricks","Allow six clear blocks above the floor",
            "Craft around the recovered foundry as shown. Face into a clear bay. Place at the front left. Leave room outside the lowest course for a basin and bellows."),
        new Card("Attach a basin","Touch the lowest course","casting_basin",
            "steel_plate . steel_plate / minecraft:bricks ceramic_crucible minecraft:bricks / minecraft:bricks minecraft:furnace minecraft:bricks","Four brick blocks in all",
            "Hammer two steel ingots into plates on the bench. Fire a ceramic crucible in the small kiln. At the table put plates in the top corners, a brick on either side of the pot in the middle and bricks either side of the bottom furnace. Place the basin with its back touching the foundry."),
        new Card("Make the lining","Fireclay for the basin","fired_fireclay_lining",
            "minecraft:clay_ball minecraft:sand minecraft:brick fired_fireclay_lining","Hammer, then fire",
            "At the bench choose the unfired fireclay lining. Work four clay balls, one sand and two loose bricks with the hammer. Fire the blank in the kiln. Fit it in the basin. The basic crucible lining is a different part."),
        new Card("Shape a gear mould","Same mix, different job","steel_gear_mould",
            "green_gear_mould small_ceramic_kiln steel_gear_mould","Keep the finished mould",
            "Repeat the bench mix but select the gear mould. Fire it and fit it in the basin. Place bellows beside the basin facing into it. Craft them from four planks, two leather and an iron shaft."),
        new Card("Pour a gear","Four ingots per gear","steel_gear",
            "steel_ingot casting_basin steel_gear","Supply the basin itself",
            "Select the gear job. Add four steel ingots and fuel directly to the basin. Start pumping and keep the menu open, or supply 8 KE per tick from behind the bellows. Keep the output clear. Both fittings stay for the next pour."));
    private static final List<Card> PRESS=List.of(KIT,
        new Card("Stock the press","Steel tab, then Unpowered","steel_ingot",
            "steel_ingot workshop_hammer steel_plate steel_gear","34 steel for a fresh start",
            "Make 34 ingots. Reserve 18 for two steel blocks and four for the test. Hammer twelve plates at the bench. Craft two gears from four plates each in a cross around an empty centre. Save two plates for the machine and two for its die."),
        new Card("Reserve the shafts","One pair makes four","iron_shaft",
            "minecraft:iron_ingot iron_shaft hand_crank","Save one spare shaft",
            "Craft two iron ingots vertically for four shafts. One goes inside the press. One links the socket to the drive. Craft a plank beside a third shaft for a hand crank. A powered drive can replace that crank."),
        new Card("Install the press","Leave the drive side open","batch_metal_press",
            "steel_gear minecraft:piston steel_gear / steel_plate . steel_plate / steel_block iron_shaft steel_block","Leave the centre slot empty",
            "Make the press as shown. Put the two plates on the sides of the middle row. Stand facing into a bay three wide, two deep and three high. Place at the front left. Run the shaft out to your left from the brass socket. Attach the crank to its end."),
        new Card("Fire the plate die","A reusable fitting","plate_die",
            "steel_plate green_plate_die small_ceramic_kiln plate_die","Two plates, four clay balls and sand",
            "At the bench use a hammer and select the unfired plate die. Work the ingredients, then fire the die in a small kiln. Fit the finished die to the press."),
        new Card("Run a batch","Keep the crank turning","hand_crank",
            "hand_crank iron_shaft batch_metal_press steel_plate","Supply 16 KE per tick",
            "Choose steel plates, load the four reserved ingots and leave output room. Turn the crank to drive the press. Take four plates. If motion stalls, check the shaft axis, crank direction and supply under load."));
    private static final Set<String> installed=new HashSet<>();
    private static Path last=Path.POWER;
    private static boolean pack;
    private static boolean unpowered;
    private static int sequence, nextCheck;
    private OsmiumCheck.Report report;
    private int request;
    private net.minecraft.world.level.ChunkPos sampledArea;
    private Button check;
    private static final String CHECK = "Check for osmium";
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(OsmiumCheck.Report.TYPE, (reply, context) -> {
            if (context.client().gui.screen() instanceof FirstBuildsScreen screen && screen.card() == FIND
                    && screen.sampledArea != null && reply.sequence() == screen.request) {
                screen.report = reply;
                screen.page = 0;
                screen.refresh(CHECK);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            installed.clear(); last=Path.POWER; pack=unpowered=false; nextCheck=0;
        });
    }
    private final Screen parent;
    private final List<FormattedCharSequence> lines=new ArrayList<>();
    private List<FormattedCharSequence> caption=List.of();
    private FirstBuilds.Basket bill;
    private int left,top,widthBook,heightBook,l,r,span,foot,index,page,capacity,start;
    public FirstBuildsScreen(Screen parent) { super(Component.literal("First builds")); this.parent=parent; }
    // The map and the recipe reader share the same cards.
    static void addTrees(GuideAtlas atlas) {
        var power = atlas.tree("first_builds", "Getting started", "First builds", FieldTrees.icon("heat_generator"));
        power.node("start", FieldTrees.icon("workshop_bench"), "Power a workshop",
                "Choose a kit. Open its packing list and select Still need to count your supplies.",
                null, () -> Minecraft.getInstance().gui.setScreen(new BuildListScreen(atlas)));
        power.place("start", 0, 0);
        // Smelting, generation and the infuser are shared. Each branch still opens its own complete kit.
        example(atlas, power, Path.POWER, 0, 0,-1, "minecraft:bundle", "start");
        example(atlas, power, Path.POWER, 1, 1,-1, "", "POWER/0");
        example(atlas, power, Path.POWER, 2, 2,-1, "", "POWER/1");
        example(atlas, power, Path.POWER, 3, 2, 0, "", "POWER/2");
        example(atlas, power, Path.POWER, 4, 3, 0, "", "POWER/3");
        example(atlas, power, Path.POWER, 5, 4, 0, "", "POWER/4");

        example(atlas, power, Path.STEEL, 0, 0, 1, "steel_ingot", "start");
        example(atlas, power, Path.STEEL, 2, 1, 1, "minecraft:coal", "STEEL/0");
        example(atlas, power, Path.STEEL, 5, 2, 1, "", "POWER/4", "STEEL/2");
        example(atlas, power, Path.STEEL, 6, 3, 1, "steel_dust", "STEEL/5");
        example(atlas, power, Path.CABLE, 0, 1, 2, "basic_universal_cable", "STEEL/0");
        example(atlas, power, Path.CABLE, 1, 3, 2, "", "STEEL/6", "CABLE/0");
        example(atlas, power, Path.CABLE, 6, 4, 2, "", "CABLE/1");

        example(atlas, power, Path.CIRCUIT, 0, 3,-2, "minecraft:redstone", "POWER/1");
        example(atlas, power, Path.CIRCUIT, 2, 4,-2, "", "CIRCUIT/0");
        example(atlas, power, Path.CIRCUIT, 5, 4,-1, "", "POWER/4", "CIRCUIT/2");
        example(atlas, power, Path.CIRCUIT, 6, 5,-1, "", "CIRCUIT/5");
        power.node("alternative", FieldTrees.icon("workshop_hammer"), "Build without electricity",
                "Use the hand workshop for cables, foundry steel, circuits, casting and pressing.",
                null, () -> atlas.open("hand_workshop", ""), "start").place("alternative", -52, 0);

        var hand = atlas.tree("hand_workshop", "Getting started", "Hand workshop", FieldTrees.icon("workshop_hammer"));
        hand.node("start", FieldTrees.icon("workshop_bench"), "Start with hand tools",
                "Open a kit to see tools, supplies and a job tally. Count machines already in use under Placed.",
                null, () -> Minecraft.getInstance().gui.setScreen(new BuildListScreen(atlas)));
        kit(atlas, hand, Path.STEEL, true, OLD_STEEL, "steel_ingot");
        kit(atlas, hand, Path.CABLE, true, OLD_CABLE, "copper_cable");
        kit(atlas, hand, Path.CIRCUIT, true, OLD_CIRCUIT, "basic_circuit");
        kit(atlas, hand, Path.CAST, false, CAST, "steel_gear");
        kit(atlas, hand, Path.PRESS, false, PRESS, "steel_plate");
    }

    private static void example(GuideAtlas atlas, GuideAtlas.Tree tree, Path path, int stop, int x, int y,
                                String icon, String... parents) {
        Card card = cards(path, false).get(stop);
        String id = addStep(atlas,tree,path,false,stop,card,icon,parents);
        tree.place(id, x*52, y*52);
    }

    private static void kit(GuideAtlas atlas, GuideAtlas.Tree tree, Path path, boolean manual, List<Card> cards, String output) {
        String before = "start";
        for (int i = 0; i < cards.size(); i++)
            before = addStep(atlas,tree,path,manual,i,cards.get(i),i==0 ? output : "",before);
    }

    private static String addStep(GuideAtlas atlas, GuideAtlas.Tree tree, Path path, boolean manual, int stop,
                                  Card card, String icon, String... parents) {
        String id = path.name() + "/" + stop;
        String name = path == Path.CABLE && manual ? "Insulated copper cable" : path.title;
        String hint = stop == 0 ? "Check the packing list for " + name.toLowerCase(Locale.ROOT) + ". Pin the supplies you still need."
                : card.body;
        boolean equipment = icon.isEmpty() && FirstBuilds.CREDIT.contains(card.icon);
        tree.node(id, FieldTrees.icon(icon.isEmpty() ? card.icon : icon), stop == 0 ? name : card.title,
                hint, equipment ? () -> installed.contains(card.icon) : null, () -> {
                    last = path;
                    unpowered = manual;
                    var detail = new FirstBuildsScreen(atlas);
                    detail.index = stop;
                    Minecraft.getInstance().gui.setScreen(detail);
                }, parents);
        return id;
    }

    private List<Card> cards() { return cards(last,unpowered); }
    private static List<Card> cards(Path last, boolean unpowered) {
        if(unpowered) return switch(last) {
            case STEEL->OLD_STEEL;case CABLE->OLD_CABLE;case CIRCUIT->OLD_CIRCUIT;
            default->throw new IllegalStateException(last.name());
        };
        return switch(last) {
        case POWER->POWER;case STEEL->STEEL;case CABLE->CABLE;case CIRCUIT->CIRCUIT;case CAST->CAST;case PRESS->PRESS;
    }; }
    private Card card() { return cards().get(index); }
    @Override public Component getNarrationMessage() {
        String clue = card() == FIND ? ". " + findings() : "";
        if (index == 0 && bill != null) {
            clue = ". " + (unpowered ? "Unpowered " + last.label : last.title)
                    + (BuildListScreen.showingKit() ? ". Supplies pinned" : "")
                    + (pack ? ". Still need" : ". Full kit")
                    + (bill.missing().isEmpty() ? ". Supplies covered" : ". " + bill.missing().size() + " supplies");
        }
        return Component.literal("First builds. " + card().title + clue);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    private static final class Supplies {
        static final Set<String> TRACKED = FirstBuilds.tracked();
    }

    // Both Still need and the HUD count exactly the same bag, plank variants and placed equipment.
    private static FirstBuilds.Basket price(Path path, boolean manual, Map<Item,Long> bag, Set<String> placed) {
        Map<String,Integer> stock = new HashMap<>();
        for (var id : Supplies.TRACKED) {
            long n = WorkshopPlan.countForKit(bag, FirstBuilds.item(id));
            if (n > 0) stock.put(id, (int)n);
        }
        return FirstBuilds.price(path, stock, placed, manual);
    }

    private FirstBuilds.Basket basket() {
        return pack && minecraft.player != null ? price(last, unpowered, WorkshopPlan.inventory(minecraft.player), installed)
                : FirstBuilds.price(last, Map.of(), Set.of(), unpowered);
    }

    /** Keep the selected job while other routes are browsed. No screen, world or player references. */
    static final class Pin implements BuildListScreen.SupplyPin {
        private final Path path = last;
        private final boolean manual = unpowered;
        private Map<Item,Long> bag;
        private Set<String> placed;
        private BuildListScreen.Note note;

        boolean selected() { return path == last && manual == unpowered; }
        @Override public BuildListScreen.Note update(Minecraft mc) {
            var current = WorkshopPlan.inventory(mc.player);
            if (!current.equals(bag) || !installed.equals(placed)) {
                bag = current;
                placed = Set.copyOf(installed);
                var missing = price(path, manual, bag, placed).missing();
                String target = switch (path) {
                    case POWER, CIRCUIT -> "basic_circuit";
                    case STEEL -> "steel_ingot";
                    case CABLE -> manual ? "copper_cable" : "basic_universal_cable";
                    case CAST -> "steel_gear";
                    case PRESS -> "steel_plate";
                };
                var lines = missing.entrySet().stream().limit(3).map(e -> new BuildListScreen.Supply(
                        FirstBuilds.item(e.getKey()).getDefaultInstance(), e.getValue()+" × "+name(e.getKey()))).toList();
                note = new BuildListScreen.Note(FirstBuilds.item(target).getDefaultInstance(),
                        manual ? "Unpowered " + path.label : path.title, "Supplies covered", missing.size(), lines);
            }
            return note;
        }
    }

    private void checkArea() {
        if (minecraft.player == null || !ClientPlayNetworking.canSend(OsmiumCheck.Request.TYPE)) return;
        sampledArea = minecraft.player.chunkPosition();
        request = ++sequence;
        nextCheck = minecraft.player.tickCount + OsmiumCheck.INTERVAL;
        report = null;
        page = 0;
        ClientPlayNetworking.send(new OsmiumCheck.Request(request));
        updateCheck();
    }

    private void updateCheck() {
        if (check == null || minecraft.player == null) return;
        int ticks = nextCheck - minecraft.player.tickCount;
        boolean waiting = ticks > 0 && ticks <= OsmiumCheck.INTERVAL;
        check.active = !waiting;
        String label = waiting ? "Check in " + Math.ceilDiv(ticks, 20) + " s" : CHECK;
        if (!label.equals(check.getMessage().getString())) check.setMessage(Component.literal(label));
    }

    private String findings() {
        if (report == null) return FIND.body;
        int n = report.coverage();
        if (n == OsmiumCheck.WRONG_WORLD) return "Look for osmium in the Overworld. Try Y 12 in new terrain.";
        if (n == OsmiumCheck.UNAVAILABLE) return "This check is unavailable. Ask a trader about osmium ingots.";
        if (n == 0) return "No accessible ground. Move to loaded terrain where you can mine.";
        return (report.trace() ? "Osmium nearby. Look for pale blue flecks around Y 12."
                : "No trace in this sample. Try again 50 blocks farther into new terrain.")
                + "\nChecked " + n + " of 9 chunks. " + (n < 9 ? "Only loaded land you can mine counts."
                : "Small veins can be missed.")
                + "\nLow deposits only. Bring a stone pick for osmium, an iron pick for redstone and a crafting table.";
    }

    @Override public void tick() {
        if (check != null && minecraft.player != null) {
            updateCheck();
            if (sampledArea != null && !sampledArea.equals(minecraft.player.chunkPosition())) {
                sampledArea = null;
                report = null;
                page = 0;
                refresh(CHECK);
            }
        }
        if(index==0 && pack && minecraft.player!=null && minecraft.player.tickCount%10==0 && !basket().equals(bill))
            refresh(getFocused() instanceof Button b?b.getMessage().getString():section());
    }
    private enum View { SUPPLIES, JOBS, PLACED }
    private View view=View.SUPPLIES;
    private record Row(String id,String text,String hint,boolean on) {}
    private final List<Row> rows=new ArrayList<>();
    private String focusAfter;
    private String focusName;

    private Button tab(int x,int y,int w,int h,String name,String sub,String icon,boolean active,Runnable action) {
        var button=new BookArt.Tab(x,y,w,h,Component.literal(name),Component.literal(sub),icon,active,true,b->action.run());
        addRenderableWidget(button);
        if(name.equals(focusAfter) && getFocused()==null)setFocused(button);
        return button;
    }
    private void refresh(String focus) {
        focusAfter=focus;
        rebuildWidgets();
        focusAfter=null;
    }
    private void select(Path path,int step) {
        boolean changed=last!=path;
        if(changed)unpowered=false;
        last=path;index=step;page=0;
        report=null;
        sampledArea=null;
        if(changed || step!=0)view=View.SUPPLIES;
        refresh(step==0 && changed?path.label:card().title);
    }
    private void flip(int delta) {
        int n=Math.clamp(page+delta,0,pages()-1);
        if(n!=page) { page=n;refresh(index==0?section():card().title); }
    }
    private int size() { return index==0?rows.size():lines.size(); }
    private int pages() { return Math.max(1,Math.ceilDiv(size(),capacity)); }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) {
        if(dy==0)return false;
        flip(dy<0?1:-1);
        return true;
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        switch(e.key()) {
            case InputConstants.KEY_PAGEDOWN -> flip(1);
            case InputConstants.KEY_PAGEUP -> flip(-1);
            case InputConstants.KEY_HOME -> flip(-pages());
            case InputConstants.KEY_END -> flip(pages());
            default -> {return super.keyPressed(e);}
        }
        return true;
    }
    private static String name(String id) {
        return id.equals("minecraft:oak_planks")?"Planks":WorkshopPlan.name(FirstBuilds.item(id));
    }
    private String section() {
        return switch(view) { case SUPPLIES -> "Stock"; case JOBS -> "Jobs"; case PLACED -> "Placed"; };
    }
    private void toggle(String id) {
        if(!installed.remove(id))installed.add(id);
        pack=true;
        refresh(index==0?(installed.contains(id)?"✓ ":"")+name(id):installed.contains(id)?"Counted   /   Undo":"Count one in use");
    }
    private void fillRows() {
        rows.clear();
        switch(view) {
            case SUPPLIES -> bill.missing().forEach((id,n)->rows.add(new Row(id,n+" × "+name(id),"Find this supply",false)));
            case JOBS -> {
                bill.fuel().forEach((id,n)->rows.add(new Row(id,n+" coal · "+switch(id) {
                    case "small_ceramic_kiln" -> "Kiln";
                    case "small_crucible_furnace" -> "Crucible";
                    case "casting_basin" -> "Basin";
                    case "workshop_bench" -> "Bench";
                    default -> name(id);
                },name(id)+" heating fuel included in Stock",false)));
                bill.batches().forEach((id,n)->{
                    // Both jobs make the same item. The press cannot make its own starting plates.
                    if(last==Path.PRESS && id.equals("steel_plate")) {
                        if(n>1)rows.add(new Row(id,(n-1)+" × Bench plates","Hammer one steel ingot per plate",false));
                    } else rows.add(new Row(id,n+" × "+name(id),"Recipe runs, including parts used by later steps",false));
                });
                if(last==Path.PRESS)rows.add(new Row("steel_plate","1 × Press batch","Press the last four ingots together",false));
            }
            case PLACED -> {
                var choices=new LinkedHashSet<>(FirstBuilds.price(last,Map.of(),Set.of()).equipment());
                choices.addAll(bill.equipment());
                choices.add("minecraft:furnace");
                if((last==Path.STEEL && unpowered) || last==Path.PRESS)choices.add("bulk_steel_foundry");
                for(String id:choices) {
                    boolean on=installed.contains(id);
                    rows.add(new Row(id,(on?"✓ ":"")+name(id),
                            (on?"Undo credit":"Count one already in use")+". Do not count the same item in your pack. Pick up parts needed for upgrades.",on));
                }
            }
        }
    }
    private void stockPanel() {
        tab(r,top+30,span/2-1,18,"Full kit","","",!pack,()->{pack=false;page=0;refresh("Full kit");});
        tab(r+span/2+1,top+30,span-span/2-1,18,"Still need","","",pack,()->{pack=true;page=0;refresh("Still need");});
        for(var part:View.values()){
            int i=part.ordinal();
            String title=switch(part){case SUPPLIES->"Stock";case JOBS->"Jobs";case PLACED->"Placed";};
            tab(r+i*span/3,top+50,(i+1)*span/3-i*span/3-1,18,title,"","",view==part,()->{view=part;page=0;refresh(title);});
        }
        fillRows();
        start=top+93;
        // Use the page-control space for supplies if the last row is all that would spill over.
        capacity=Math.max(1,(foot-(rows.size()*19<=foot-start?0:20)-start)/19);
        page=Math.min(page,pages()-1);
        int y=start;
        for(var row:rows.stream().skip(page*capacity).limit(capacity).toList()) {
            tab(r,y,span,18,row.text,row.hint,FirstBuilds.key(row.id),row.on,()->{
                if(view==View.PLACED)toggle(row.id);
                else {
                    focusName=row.text;
                    minecraft.gui.setScreen(new ItemSourcesScreen(this,List.of(FirstBuilds.item(row.id))));
                }
            });
            y+=19;
        }
    }
    @Override protected void init() {
        AtlasArt.prepare();
        widthBook=Math.min(618,width-Math.clamp(width-400,8,52));
        heightBook=Math.min(373,height-12);
        left=(width-widthBook)/2;top=(height-heightBook)/2;span=widthBook/2-34;
        l=left+18;r=left+widthBook/2+15;foot=top+heightBook-32;
        if(focusAfter==null)focusAfter=focusName;
        focusName=null;
        bill=basket();
        for(var path:Path.values()){
            int i=path.ordinal()%3,y=top+30+20*(path.ordinal()/3);
            var button=(BookArt.Tab)tab(l+i*span/3,y,(i+1)*span/3-i*span/3-1,19,path.label,path.title,"",last==path,()->select(path,0));
            button.narrow(switch(path){case CAST->"Cast";case CIRCUIT->"Circuit";default->path.label;});
        }
        int row=(foot-top-73)/cards().size();
        for(int i=0;i<cards().size();i++) {
            int n=i;
            var c=cards().get(i);
            var step = (BookArt.Tab)tab(l,top+73+i*row,span,row-1,c.title,c.note,
                    row>=18?FirstBuilds.key(c.icon):"",index==i,()->select(last,n));
            step.narrow(switch(c.title) {
                case "Smelt twelve ores" -> "Smelt 12 ores";
                case "Build the generator" -> "Heat Generator";
                case "Reserve four ingots" -> "Save 4 ingots";
                case "Prepare two steel" -> "Make 2 steel";
                case "Connect machines" -> "Run cable";
                case "Hammer two plates" -> "Make 2 plates";
                case "Raise the foundry" -> "Build foundry";
                case "Pour the first ingot" -> "Pour an ingot";
                case "Build a small kiln" -> "Build a kiln";
                case "Fire the insulation" -> "Fire insulation";
                case "Finish four circuits" -> "Make 4 circuits";
                case "Save the old foundry" -> "Keep foundry";
                case "Build the bulk shell" -> "Build the shell";
                case "Shape a gear mould" -> "Mould a gear";
                case "Reserve the shafts" -> "Keep shafts";
                case "Install the press" -> "Fit the press";
                case "Fire the plate die" -> "Fire the die";
                default -> c.title;
            });
        }
        boolean option=last==Path.STEEL || last==Path.CABLE || last==Path.CIRCUIT;
        int back=option?span/3:span;
        tab(l,foot,back,18,"Back","","",false,this::onClose);
        if(option)tab(l+back+2,foot,span-back-2,18,unpowered?"JUGANISM":"Unpowered",
                "Switch recipe path","",false,()->{
                    unpowered=!unpowered;
                    view=View.SUPPLIES;
                    select(last,0);
                });
        check = null;
        lines.clear();
        if(index==0)stockPanel();
        else {
            caption = font.split(Component.literal(card().caption), span);
            start=top+53+card().diagram.split(" / ").length*18+(caption.size()-1)*11;
            String body = card() == FIND ? findings() : card().body;
            for(String p:body.split("\n"))lines.addAll(font.split(Component.literal(p),span));
            if (card() == FIND && ClientPlayNetworking.canSend(OsmiumCheck.Request.TYPE)) {
                check = tab(r, foot-42, span, 18, CHECK, "Sample nearby ground around Y 12", "", false, this::checkArea);
                updateCheck();
            }
            boolean creditable=FirstBuilds.CREDIT.contains(card().icon);
            if(creditable) {
                boolean credit=installed.contains(card().icon);
                tab(r,foot-42,span,18,credit?"Counted   /   Undo":"Count one in use","",
                        FirstBuilds.key(card().icon),credit,()->toggle(card().icon));
            }
            boolean expand = card() == CIRCUIT_JOB && last == Path.POWER;
            if (expand) tab(r,foot-42,span,18,"Four more circuits","Open the guide to your first automated line",
                    "jugcraft:enrichment_chamber",false,()->minecraft.gui.setScreen(HandbookScreen.followFirstCircuit(this)));
            capacity=Math.max(1,(foot-((creditable || check != null || expand)?45:22)-start)/11);
        }
        page=Math.min(page,pages()-1);
        if(pages()>1) {
            tab(r,foot-20,31,17,"<","","",false,()->flip(-1)).active=page>0;
            tab(r+span-31,foot-20,31,17,">","","",false,()->flip(1)).active=page+1<pages();
        }
        int pinWidth = index == 0 ? span / 2 : 0;
        if (index == 0) {
            boolean pinned = BuildListScreen.showingKit();
            String hint = pinned ? "Hide this packing list while playing"
                    : "Show Still need while playing. Replaces any other supply pin.";
            var pin = (BookArt.Tab)tab(r,foot,pinWidth-2,18,pinned?"Unpin supplies":"Pin supplies",hint,"",pinned,()->{
                BuildListScreen.pinKit(pinned ? null : new Pin());
                if (!pinned) { pack=true; view=View.SUPPLIES; page=0; }
                refresh(pinned?"Pin supplies":"Unpin supplies");
            });
            pin.narrow(pinned?"Unpin":"Pin list");
        }
        var next = (BookArt.Tab)tab(r+pinWidth,foot,span-pinWidth,18,index+1==cards().size()?"Packing list":"Next step","","",false,
                ()->select(last,(index+1)%cards().size()));
        if (index == 0) next.narrow("Next");
        focusAfter=null;
    }
    private void text(GuiGraphicsExtractor g,String s,int a,int b,int color) {
        g.text(font,BookArt.fit(font,s,span),a,b,color,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {
        FieldTrees.panel(parent,g,width,height,left,top,widthBook,heightBook,29,36);
        int ink=0xfff4f6fa,sea=0xff83e9e9;
        text(g,"First builds",l,top+16,sea);
        text(g,index==0?(unpowered?"Unpowered "+last.label:last.title):card().title,r,top+16,ink);
        if(index==0) {
            String first=switch(view) {
                case SUPPLIES -> bill.smelts()+" ordinary smelts";
                case JOBS -> "Fuel and recipe runs";
                case PLACED -> "Count one in use";
            };
            String second=switch(view) {
                case SUPPLIES -> pack?"Pack + placed gear":"Tools for mining extra";
                case JOBS -> "Fuel included in stock";
                case PLACED -> "Applies to Still need";
            };
            text(g,first,r,top+72,sea);
            text(g,second,r,top+82,ink);
            if(rows.isEmpty())text(g,"Supplies covered",r,start,sea);
        } else {
            int y=top+30;
            for(String row:card().diagram.split(" / ")) {
                int x=r;
                for(String id:row.split(" ")) {
                    if(id.equals(".")){x+=18;continue;}
                    g.fill(x,y,x+17,y+17,0xff141c28);
                    BookArt.icon(g,FirstBuilds.key(id),x+1,y+1);
                    if(mx>=x&&mx<x+17&&my>=y&&my<y+17)
                        g.setTooltipForNextFrame(font,FirstBuilds.item(id).getDefaultInstance().getHoverName(),mx,my);
                    x+=18;
                }
                y+=18;
            }
            for (int i=0; i<caption.size(); i++)
                g.text(font, caption.get(i), r, y+4+11*i, sea, false);
            for(int i=0;i<capacity && page*capacity+i<lines.size();i++)
                g.text(font,lines.get(page*capacity+i),r,start+11*i,ink,false);
        }
        if(pages()>1) {
            String s=(page+1)+" / "+pages();
            g.text(font,s,r+(span-font.width(s))/2,foot-15,ink,false);
        }
    }
}
