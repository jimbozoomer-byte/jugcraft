package io.github.jimbozoomer.jugcraft.client;

/** Routes and worked examples for getting around and making a place to come home to. */
final class TravelGuides {
    private TravelGuides() {}

    static void add(GuideAtlas atlas) {
        aircraft(atlas);
        airships(atlas);
        railway(atlas);
        water(atlas);
        snow(atlas);
        cables(atlas);
        bays(atlas);
        walkers(atlas);
        plans(atlas);
        drones(atlas);
        rooms(atlas);
        winter(atlas);
    }

    private static void aircraft(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_aircraft", "Transport", "Flight school", "aircraft_biplane");
        g.step("start", "aircraft_hull", "Start with a hull",
                "Sandwich iron between two rows of logs. Make three hulls for a biplane.").at(0, 0)
                .grid("Hull", "lll", "iii", "lll").key('l', "minecraft:oak_log|Any log").key('i', "minecraft:iron_ingot|Iron")
                .flow("aircraft_hull|3 hulls", "aircraft_biplane|1 seat");
        g.step("prop", "aircraft_propeller", "Spin up a propeller",
                "Use five iron ingots. Save four propellers if you want a vertical takeoff.", "start").at(-64, 0)
                .grid("Propeller", "ii.", ".i.", ".ii").key('i', "minecraft:iron_ingot|Iron")
                .flow("aircraft_propeller|1 propeller", "aircraft_gyrodyne|Pedal")
                .flow("aircraft_propeller|4 propellers", "aircraft_quadrocopter|Powered");
        g.step("pedals", "aircraft_gyrodyne", "Fly by pedal power",
                "Eat first. Hold Forward to spin up, then Jump to climb. Pedals stop at 5 food points or less.", "prop", "start").at(-64, -68)
                .grid("Gyrodyne", ".s.", "hph", ".s.").key('h', "aircraft_hull|Hull")
                .key('p', "aircraft_propeller|Propeller").key('s', "aircraft_sail|Sail")
                .flow("minecraft:bread|Eat", "aircraft_gyrodyne|Forward", "minecraft:feather|Jump")
                .jump("ride_airships", "sails");
        g.step("boiler", "aircraft_boiler", "Wrap a furnace in copper",
                "Leave the center empty. This boiler becomes part of the engine.", "start").at(0, 68)
                .grid("Boiler", "ccc", "c.c", "cfc").key('c', "minecraft:copper_ingot|Copper").key('f', "minecraft:furnace|Furnace");
        g.step("engine", "aircraft_engine", "Build the engine",
                "Fit a piston on each side of a blast furnace. Place the boiler underneath.", "boiler").at(64, 68)
                .grid("Engine", ".c.", "pfp", "cbc").key('c', "minecraft:cobblestone|Cobblestone")
                .key('p', "minecraft:piston|Piston").key('f', "minecraft:blast_furnace|Blast furnace").key('b', "aircraft_boiler|Boiler");
        g.step("biplane", "aircraft_biplane", "Leave room for a runway",
                "Use the plane on clear ground. Face down a long, level strip with a clear path beyond it.", "start", "engine").at(64, 0)
                .grid("Biplane", ".h.", "hep", ".h.").key('h', "aircraft_hull|Hull")
                .key('e', "aircraft_engine|Engine").key('p', "aircraft_propeller|Propeller");
        g.step("hopper", "aircraft_bamboo_hopper", "Bring two passengers",
                "Combine two biplanes into a three-seat Bamboo Hopper. Use blocks of bamboo in the lower frame.", "biplane").at(64, -68)
                .grid("Bamboo Hopper", "php", "beb", "bbb").key('p', "aircraft_biplane|Biplane")
                .key('h', "aircraft_hull|Hull").key('b', "minecraft:bamboo_block|Bamboo block").key('e', "aircraft_engine|Engine");
        g.step("quad", "aircraft_quadrocopter", "Lift straight up",
                "Short runway? Use bamboo stalks and four propellers. Fuel the boiler, board and hold Jump.", "engine").at(128, 116)
                .grid("Quadrocopter", "pbp", "beb", "pbp").key('b', "minecraft:bamboo|Bamboo")
                .key('p', "aircraft_propeller|Propeller").key('e', "aircraft_engine|Engine");
        g.step("takeoff", "minecraft:coal", "Take off and touch down",
                "Sneak-use to load the boiler. Board and build speed before climbing. Turn with Left and Right.", "biplane").at(128, 0)
                .flow("minecraft:coal|Furnace fuel", "aircraft_boiler|Boiler slot", "aircraft_biplane|Board")
                .flow("aircraft_propeller|Forward", "minecraft:feather|Jump rises", "minecraft:hay_block|Sprint sinks");
        g.step("repair", "aircraft_hull_reinforcement", "Patch a damaged hull",
                "Stand outside and use the damaged craft empty-handed. Keep patching to 100%. Each repair costs hunger.", "takeoff").at(184, -62)
                .flow("aircraft_biplane|Land", "minecraft:leather_boots|Dismount", "aircraft_biplane|Empty hand", "minecraft:bread|Eat");
        g.step("tune", "aircraft_eco_engine", "Range or speed?",
                "Fit one of each upgrade at most. An Eco Engine saves fuel. A Nether Engine trades fuel for speed.", "takeoff").at(192, 0)
                .flow("aircraft_eco_engine|Eco", "minecraft:coal|75% less", "aircraft_propeller|20% slower")
                .flow("aircraft_nether_engine|Nether", "minecraft:coal|30% more", "aircraft_propeller|30% faster");
        g.step("look", "aircraft_telescope", "Scout or boost",
                "Hold Use with a telescope in the weapon slot to zoom. Remove it to use boosters on the biplane.", "takeoff").at(184, 62)
                .flow("aircraft_telescope|Telescope", "minecraft:spyglass|Hold Use")
                .flow("minecraft:firework_rocket|Booster slot", "aircraft_biplane|Up to speed", "aircraft_propeller|Use for 3s");
        g.step("instruments", "aircraft_gyroscope", "Fly by instruments",
                "Choose a gyroscope with dials or a HUD for flight readouts. Fit it in an upgrade slot.", "tune").at(256, 0)
                .grid("Gyroscope", "rcr", "...", "...").key('r', "minecraft:comparator|Comparator").key('c', "minecraft:compass|Compass")
                .flow("aircraft_gyroscope|Gyroscope", "aircraft_gyroscope_dials|Dials")
                .flow("aircraft_gyroscope|Gyroscope", "aircraft_gyroscope_hud|HUD");
    }

    private static void airships(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_airships", "Transport", "Airship docks", "zeppelin");
        g.step("start", "minecraft:chest", "Pick your airship",
                "Take a cargo airship for a long shopping list, or a Zeppelin to bring three friends.").at(0, 0)
                .flow("minecraft:coal|Boiler fuel", "aircraft_airship|16 slots", "aircraft_cargo_airship|80 slots")
                .flow("diesel_bucket|Diesel", "zeppelin|4 seats", "minecraft:chest|27 slots");
        g.step("sails", "aircraft_sail", "Sew six sails",
                "Use white carpet and string. Each airship needs six sails. A Gyrodyne takes two.", "start").at(-60, -50)
                .grid("One sail", "ccs", "ccs", "ccs").key('c', "minecraft:white_carpet|White carpet").key('s', "minecraft:string|String");
        g.step("airship", "aircraft_airship", "Fly a two-seater",
                "Sneak-use to put fuel in the boiler. Board and use Jump to rise or Sprint to descend.", "sails").at(-128, -50)
                .grid("Airship", "sss", "sss", "hhe").key('s', "aircraft_sail|Sail")
                .key('h', "aircraft_hull|Hull").key('e', "aircraft_engine|Engine")
                .jump("ride_aircraft", "engine");
        g.step("cargo", "aircraft_cargo_airship", "Pack an eighty-slot hold",
                "Add four chests and a spare hull at a crafting table. Sneak-use the placed ship to load cargo.", "airship").at(-196, -50)
                .grid("Cargo Airship", "cac", "chc", "...").key('c', "minecraft:chest|Chest")
                .key('a', "aircraft_airship|Airship").key('h', "aircraft_hull|Hull");
        g.step("colors", "minecraft:blue_banner", "Mark your freighter",
                "Sneak-use an airship or cargo airship to fit your own banner and dye. Match colors to your route.", "airship").at(-128, 14)
                .flow("minecraft:loom|Pattern", "minecraft:blue_banner|Banner slot", "aircraft_airship|Airship")
                .flow("minecraft:blue_dye|Dye slot", "aircraft_cargo_airship|Freighter");
        g.step("cell", "hydrogen_lift_cell", "Fill five lift cells",
                "Each cell needs two plastic sheets and 1,000 mB of hydrogen. Repeat five times for one Zeppelin.", "start").at(60, -50)
                .flow("plastic_sheet|2 sheets", "hydrogen_tank|1,000 mB", "chemical_reactor|Reactor", "hydrogen_lift_cell|1 cell");
        g.step("zeppelin", "zeppelin", "Launch a Zeppelin",
                "Place it in a clearing. Face the direction you want to fly. The first rider pilots.", "cell").at(128, -50)
                .grid("Zeppelin", "hhh", "heh", "pcp").key('h', "hydrogen_lift_cell|Lift cell")
                .key('e', "diesel_engine|Diesel motor").key('p', "steel_plate|Steel plate").key('c', "minecraft:chest|Chest");
        g.step("fuel", "diesel_bucket", "Top up by bucket",
                "Use diesel, premium diesel or kerosene on the Zeppelin. The tank holds eight buckets.", "zeppelin").at(196, -50)
                .flow("diesel_bucket|1 bucket", "zeppelin|+1,000 mB", "minecraft:bucket|Returned")
                .flow("premium_diesel_bucket|Premium", "zeppelin|Same fill")
                .flow("kerosene_bucket|Kerosene", "zeppelin|Same fill");
        g.step("hover", "minecraft:feather", "Wait above the clouds",
                "Release the controls to hover without burning fuel. An empty Zeppelin sinks. Sneak-use to open its hold.", "zeppelin").at(128, 14)
                .flow("minecraft:feather|Jump rises", "zeppelin|Let go", "minecraft:hay_block|Sprint sinks")
                .flow("zeppelin|Sneak-use", "minecraft:chest|27 slots");
    }



    private static void railway(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_rail", "Transport", "Rail & freight", "locomotive");
        g.step("start", "minecraft:rail", "Lay a siding",
                "Leave a straight stretch for the whole train. Face down the track and use each car on a clear rail.").at(0, 0)
                .scene("Straight track", "bbbbb").key('b', "minecraft:stone_bricks|Support")
                .tier("rrrrr").key('r', "minecraft:rail|Rail")
                .flow("locomotive|Lead", "passenger_car|4 riders", "cargo_wagon|27 slots");
        g.step("bend", "rail_bender", "Round a corner",
                "Use the Rail Bender on the first support. Set heading, turn and size. Check each ! before laying.", "start").at(-52, -58)
                .grid("Rail Bender", ".ci", "ci.", "..s").key('c', "minecraft:copper_ingot|Copper")
                .key('i', "minecraft:iron_ingot|Iron").key('s', "minecraft:stick|Stick")
                .flow("rail_bender|5×5 or 9×9", "minecraft:rail|Lay curve", "minecraft:rail|Extend ends");
        g.step("engine", "locomotive", "Build a locomotive",
                "The first rider drives. A second rider can share the cab.", "start").at(64, 0)
                .grid("Diesel locomotive", "pgp", "pep", "wmw").key('p', "steel_plate|Steel plate")
                .key('g', "minecraft:glass_pane|Glass pane").key('e', "diesel_engine|Engine")
                .key('w', "steel_gear|Steel gear").key('m', "minecraft:minecart|Minecart");
        g.step("driving", "diesel_bucket", "Set the throttle",
                "Use a fuel bucket on the cab. Forward steps up, Back steps down. Jump brakes and sets idle.", "engine").at(64, -68)
                .flow("diesel_bucket|Diesel", "locomotive|+1,000 mB")
                .flow("kerosene_bucket|Kerosene", "locomotive|+1,000 mB")
                .flow("minecraft:red_dye|2 reverse", "minecraft:light_gray_dye|Idle", "minecraft:lime_dye|4 forward");
        g.step("couple", "coupler", "Add a car to the tail",
                "Park a coach or wagon just behind the last car. Use the Coupler on the new car. Repeat up to eight.", "engine").at(128, 0)
                .grid("Coupler", ".h.", "p..", "...").key('h', "minecraft:tripwire_hook|Hook").key('p', "steel_plate|Steel plate")
                .flow("locomotive|Engine", "coupler|Couple", "passenger_car|Coach", "cargo_wagon|Wagon");
        g.step("split", "passenger_car", "Split a train",
                "Sneak-use the Coupler on the first car you want to leave behind. Everything after it detaches too.", "couple").at(128, -68)
                .flow("locomotive|Keep", "passenger_car|Keep", "coupler|Sneak-use", "cargo_wagon|Leave", "cargo_wagon|Leave");
        g.step("station", "railway_station_bed", "Where the engine stops",
                "Replace the support under a level rail with a Station Bed. Stand the board two blocks to the side.", "couple").at(192, 0)
                .scene("An ordinary rail above the bed", "..b..", "..b..", "bbsbb", "..b..", "..b..")
                .key('b', "minecraft:stone_bricks|Support").key('s', "railway_station_bed|Station bed")
                .tier("..r..", "..r..", "d.r.l", "..r..", "..r..")
                .key('r', "minecraft:rail|Rail").key('d', "railway_board|Departures").key('l', "railway_signal|Signal");
        g.step("time", "railway_clock", "Make the train wait",
                "Use the board empty-handed to name the stop and save. On demand waits only for boarding and redstone.", "station").at(252, -58)
                .flow("railway_board|On demand", "railway_clock|Boarding", "locomotive|Resume")
                .flow("minecraft:redstone_torch|Power bed", "railway_signal|Held", "minecraft:lever|Cut power", "locomotive|Resume");
        g.step("signals", "railway_signal", "Read the platform lights",
                "A dark signal needs one nearest bed with a rail, 1–4 blocks across. Check for tied distances.", "time").at(316, -58)
                .flow("minecraft:green_dye|Green", "minecraft:rail|Clear")
                .flow("minecraft:orange_dye|Amber", "locomotive|Stopped")
                .flow("minecraft:red_dye|Red", "minecraft:redstone|Held");
        g.step("load", "railway_loader", "Meet the freight wagon",
                "Face the loader toward the rail under the wagon center, two blocks away. Put a barrel behind it.", "station").at(252, 50)
                .scene("Park the wagon opposite the loader", "...r", "bl.r", "...r")
                .key('b', "minecraft:barrel|Supplies").key('l', "railway_loader|Loader").key('r', "minecraft:rail|Track")
                .flow("minecraft:barrel|Storage", "railway_loader|Gold arrow", "cargo_wagon|Park here");
        g.step("allow", "cargo_wagon", "Enable freight on the wagon",
                "Crouch and use a loader or unloader item on the wagon. Its permission travels to every station.", "load").at(316, 50)
                .flow("railway_loader|Hold", "cargo_wagon|Sneak-use", "minecraft:lime_dye|Enabled")
                .flow("cargo_wagon|Full stop", "railway_unloader|Red arrow", "minecraft:barrel|Delivery");
        g.step("filter", "railway_unloader", "Sort at the platform",
                "Use a sample to filter the port. Sneak-use it empty-handed to clear. Redstone pauses transfer.", "allow").at(380, 50)
                .flow("minecraft:wheat|Sample", "railway_unloader|Filter", "minecraft:barrel|Wheat only")
                .flow("minecraft:redstone|Power port", "railway_unloader|Paused");
    }

    private static void cables(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_cables", "Transport", "Grapples & lines", "pneumatic_grapple");
        g.step("start", "minecraft:tripwire_hook", "Cross a ravine",
                "Take a grapple for one climb. For a return trip, set a zipline anchor on each bank.").at(0, 0)
                .flow("gas_holder|Nitrogen", "pneumatic_grapple|32 blocks")
                .flow("zipline_anchor|Two anchors", "line_rocket|96 blocks");
        g.step("grapple", "pneumatic_grapple", "Build a grapple",
                "The grapple draws compressed nitrogen from a tank when you use it on the tank.", "start").at(-66, 0)
                .grid("Pneumatic Grapple", "gch", "spt", "s..").key('g', "gasket|Gasket")
                .key('c', "minecraft:iron_chain|Iron chain").key('h', "minecraft:tripwire_hook|Hook")
                .key('s', "steel_plate|Steel plate").key('p', "minecraft:piston|Piston").key('t', "fluid_tank|Fluid tank");
        g.step("tank", "gas_holder", "Charge the line",
                "Use the grapple on stored nitrogen. A full 4,000 mB gives 160 shots.", "grapple").at(-128, 0)
                .flow("air_separation_unit|Separate air", "gas_holder|Nitrogen", "pneumatic_grapple|25 mB/shot");
        g.step("reel", "minecraft:ladder", "Clear the lip",
                "Aim near the top edge within 32 blocks. Keep holding the grapple for the little hop on arrival.", "tank").at(-190, -50)
                .scene("Leave space over the ledge", "...ss", "....s").key('s', "minecraft:stone|Cliff")
                .tier("...ss", "....s").tier("...ts", "....s").key('t', "minecraft:chiseled_stone_bricks|Aim here")
                .flow("pneumatic_grapple|Use", "minecraft:ladder|Reel in", "minecraft:feather|Hop");
        g.step("release", "minecraft:hay_block", "Let go on purpose",
                "Use the grapple again to release. Switching away also drops the line. Check the landing first.", "tank").at(-190, 50)
                .flow("pneumatic_grapple|Attached", "pneumatic_grapple|Use again", "minecraft:hay_block|Land");
        g.step("anchors", "zipline_anchor", "Make a pair of anchors",
                "Place one on each side. Clear the line between the posts and leave space to hang beneath it.", "start").at(66, 0)
                .grid("Two zipline anchors", "php", ".b.", "pbp").key('p', "steel_plate|Steel plate")
                .key('h', "minecraft:tripwire_hook|Hook").key('b', "minecraft:iron_bars|Iron bars");
        g.step("rocket", "line_rocket", "String the crossing",
                "Stand within four blocks of the free post. Aim at the other free post within 96 blocks and use the rocket.", "anchors").at(128, 0)
                .flow("rocket_motor|1 motor", "aluminum_wire|4 wire", "minecraft:string|8 string", "rocket_workshop|Workshop", "line_rocket|Line rocket");
        g.step("ride", "minecraft:leather_boots", "Ride either way",
                "Use a post empty-handed. Wait for the far end, even uphill. Sneaking lets go midair.", "rocket").at(190, 0)
                .scene("Clear both landings", "ss...ss", "ss...ss").key('s', "minecraft:spruce_planks|Deck")
                .tier(".a...a.", ".......").key('a', "zipline_anchor|Anchor")
                .flow("zipline_anchor|Empty hand", "minecraft:feather|Hang below", "zipline_anchor|Auto release");
    }


    private static void water(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_water", "Transport", "Boats & regattas", "pumpkin_racer");
        g.step("start", "minecraft:oak_boat", "Choose a course",
                "Race a carved pumpkin around numbered buoys, follow arrows on ice, or take a powered hull exploring.").at(0, 0)
                .flow("giant_pumpkin|Carve", "pumpkin_racer|Solo", "regatta_flag|Regatta")
                .flow("minecraft:packed_ice|Ice track", "ice_racing_boat_50cc|50 cc", "ice_race_start|Time trial")
                .flow("jimta_carbon_plate|Reinforce", "jimta_carbon_boat|Row", "jimta_electric_boat|Add power");
        g.step("rubber", "jimta_rubber_boat", "Mend a dented hull",
                "A hard crash can break a rubber boat. Combine the damaged hull with three rubber to repair it.", "start").at(-64, 62)
                .flow("rubber|5 rubber", "minecraft:wooden_shovel|1 shovel", "jimta_rubber_boat|Light hull")
                .flow("jimta_broken_rubber_boat|After crash", "rubber|3 rubber", "jimta_rubber_boat|Repaired");
        g.step("carbon", "jimta_carbon_boat", "Row faster",
                "Craft five carbon plates together in any shape. Sneak-use the empty boat empty-handed to pack it.", "start").at(-64, 0)
                .flow("jimta_carbon_plate|5 plates", "jimta_carbon_boat|Faster hull", "minecraft:chest|Pack away");
        g.step("power", "jimta_electric_boat", "Motor across lava",
                "Combine all five parts. Forward thrust draws 4 JE per tick from the driver's equipped powered armor.", "carbon").at(-132, 0)
                .flow("jimta_carbon_boat|Hull", "electric_motor|Motor", "basic_circuit|Circuit", "copper_wire|Wire", "steel_plate|Steel plate")
                .flow("jimta_electric_boat|4 JE/tick", "minecraft:water_bucket|Water", "minecraft:lava_bucket|Or lava");
        g.step("carve", "carving_knife", "Hollow out a boat",
                "Sneak and use a Carving Knife on top of a giant pumpkin. Pick the size before carving.", "start").at(64, 0)
                .scene("A solo racer's pumpkin", "pp", "pp").key('p', "giant_pumpkin|Pumpkin").tier("pp", "pp")
                .flow("giant_pumpkin|2×2×2", "carving_knife|On top", "pumpkin_racer|1 rider");
        g.step("barge", "pumpkin_barge", "Bring the whole crew",
                "The big barge keeps its carved face and torch. Lighter pumpkins make faster boats.", "carve").at(64, 64)
                .scene("Four seats", "ppp", "ppp", "ppp").key('p', "giant_pumpkin|Pumpkin")
                .tier("ppp", "ppp", "ppp").tier("ppp", "ppp", "ppp")
                .flow("giant_pumpkin|3×3×3", "carving_knife|On top", "pumpkin_barge|4 riders");
        g.step("buoys", "regatta_buoy", "Number the turns",
                "Place buoys in still water. Use to count up from 1 to 16, sneak-use to count down. Give each a unique number.", "carve").at(128, 0)
                .grid("Four buoys", ".r.", "pwp", "...").key('r', "minecraft:red_dye|Red dye")
                .key('p', "minecraft:oak_planks|Any planks").key('w', "minecraft:white_wool|White wool")
                .flow("regatta_buoy|1", "regatta_buoy|2", "regatta_buoy|3", "regatta_flag|Return");
        g.step("flag", "regatta_flag", "Check the shore flag",
                "Keep the buoys within 64 blocks of the flag. Use the flag on foot to see the route and fastest three.", "buoys").at(190, -50)
                .grid("Regatta flag", "swb", "sbw", "s..").key('s', "minecraft:stick|Stick")
                .key('w', "minecraft:white_wool|White wool").key('b', "minecraft:black_wool|Black wool");
        g.step("regatta", "pumpkin_racer", "Run the regatta",
                "Use the flag as driver. Wait three seconds, pass within five blocks of each buoy in order, then the flag.", "flag").at(250, 0)
                .scene("From shore and back", "...b.", ".a..c", "..r..", "ssfss").key('s', "minecraft:sand|Shore")
                .key('a', "regatta_buoy|1").key('b', "regatta_buoy|2").key('c', "regatta_buoy|3")
                .key('r', "pumpkin_racer|Race").key('f', "regatta_flag|Start / end");
        g.step("ice", "ice_racing_boat_50cc", "Pick your ice class",
                "Change just the dye in the top slot. Start with cyan while you learn the turns.", "start").at(0, -68)
                .grid("50 cc", ".d.", "ibi", ".p.").key('d', "minecraft:cyan_dye|Cyan dye").key('i', "minecraft:iron_ingot|Iron")
                .key('b', "minecraft:oak_boat|Oak boat").key('p', "minecraft:packed_ice|Packed ice")
                .flow("minecraft:orange_dye|Orange", "ice_racing_boat_100cc|100 cc")
                .flow("minecraft:purple_dye|Purple", "ice_racing_boat_150cc|150 cc");
        g.step("sprint", "ice_race_start", "Follow the gate colors",
                "Try /icerace list. Cross with the arrows and stay in the same boat. For laps, cross green again.", "ice").at(64, -116)
                .flow("ice_race_start|Green start", "ice_race_split|Amber gates", "ice_race_flag|Red finish")
                .flow("ice_race_start|Lap start", "ice_race_split|In order", "ice_race_start|Next lap")
                .jump("race_trials", "start");
        g.step("lift", "minecraft:soul_sand", "Stay aboard the lift",
                "Put source water all the way up the shaft. Center your boat over rising bubbles and leave a wet exit.", "ice").at(-66, -116)
                .scene("Upward bubble column", "sss", "sss", "sss").key('s', "minecraft:soul_sand|Soul sand")
                .tier("www", "www", "www").tier("www", "www", "www").key('w', "minecraft:water_bucket|Water source")
                .flow("minecraft:soul_sand|Base", "minecraft:water_bucket|No gaps", "minecraft:oak_boat|Ride up");
    }

    private static void snow(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_snow", "Transport", "Snow & sleds", "red_runner_sled");
        g.step("start", "minecraft:snow_block", "Find a stretch of snow",
                "Use a kit on flat ground. Board empty-handed. Sneak-use your empty parked ride with a free hand to pack it.").at(0, 0)
                .flow("red_runner_sled|Downhill", "lantern_hill_start_gate|Race", "tow_handle|Tow up")
                .flow("tracked_snowbike_kit|Tight turns", "twin_ski_snowmobile_kit|More speed", "crew_snowcat_kit|More riders");
        g.step("runner", "red_runner_sled", "Take the hairpin",
                "This solo sled turns quickly. In free riding, use Back or Jump to brake.", "start").at(-68, 0)
                .grid("Red Runner", "r.s", "ppp", "i.i").key('r', "minecraft:red_dye|Red dye").key('s', "minecraft:string|String")
                .key('p', "minecraft:spruce_slab|Spruce slab").key('i', "minecraft:iron_ingot|Iron");
        g.step("tandem", "wooden_toboggan", "Lean early",
                "The long toboggan carries speed through bends. Seat a friend behind you and try the wider tunnel line.", "start").at(-68, -68)
                .grid("Toboggan", "s.l", "w.w", "ppp").key('s', "minecraft:string|String").key('l', "minecraft:leather|Leather")
                .key('w', "minecraft:red_wool|Red wool").key('p', "minecraft:spruce_slab|Spruce slab");
        g.step("kick", "standing_kicksled", "Kick across flat snow",
                "Stand behind the chair. Tap and release Forward for each kick. A passenger rides in front.", "start").at(-68, 68)
                .grid("Kicksled", "s.s", "pps", "i.i").key('s', "minecraft:stick|Stick")
                .key('p', "minecraft:spruce_slab|Spruce slab").key('i', "minecraft:iron_ingot|Iron");
        g.step("races", "lantern_hill_start_gate", "Race Lantern Hill",
                "Ride through a gate on the upper western terrace. Follow one color, then the shared flags to the bell.", "runner").at(-136, 0)
                .flow("lantern_hill_start_gate|Start", "minecraft:red_banner|Hairpin", "minecraft:yellow_banner|Shared", "minecraft:bell|Finish")
                .flow("lantern_hill_start_gate|Start", "minecraft:blue_banner|Tunnel", "minecraft:yellow_banner|Shared", "minecraft:bell|Finish");
        g.step("records", "lantern_hill_record_board", "Chase a time",
                "Compare like with like. The board keeps a time for each sled on each route.", "races").at(-194, -50)
                .flow("minecraft:red_banner|Hairpin", "red_runner_sled|Runner", "wooden_toboggan|Toboggan", "standing_kicksled|Kicksled")
                .flow("minecraft:blue_banner|Tunnel", "red_runner_sled|Runner", "wooden_toboggan|Toboggan", "standing_kicksled|Kicksled");
        g.step("tow", "tow_handle", "Catch the tow back up",
                "Stay seated. Use a numbered brass handle empty-handed at the lower station. Jump lets go early.", "races").at(-194, 50)
                .flow("red_runner_sled|Stay aboard", "tow_handle|Hook on", "tow_drive_wheel|Ride uphill", "tow_summit_handle|Auto release");
        g.step("bike", "tracked_snowbike_kit", "Weave through trees",
                "The compact snowbike takes a tighter line than the twin ski. Both are solo rides.", "start").at(66, -64)
                .grid("Snowbike", ".hs", "ime", "bib").key('h', "minecraft:iron_bars|Iron bars").key('s', "minecraft:saddle|Saddle")
                .key('i', "minecraft:iron_ingot|Iron").key('m', "minecraft:furnace_minecart|Furnace cart")
                .key('e', "minecraft:green_dye|Green dye").key('b', "minecraft:leather|Leather");
        g.step("ski", "twin_ski_snowmobile_kit", "Open up on a straight",
                "Use the wider twin ski for speed on open snow. Save a spare kit to build a crew vehicle.", "start").at(66, 0)
                .grid("Snowmobile", "rhs", "imi", "cbc").key('r', "minecraft:red_dye|Red dye").key('h', "minecraft:iron_bars|Iron bars")
                .key('s', "minecraft:saddle|Saddle").key('i', "minecraft:iron_ingot|Iron").key('m', "minecraft:furnace_minecart|Furnace cart")
                .key('b', "minecraft:leather|Leather").key('c', "minecraft:spruce_slab|Spruce slab");
        g.step("drift", "minecraft:ice", "Slide into a turn",
                "Forward gives throttle. Back brakes, then reverses. Turn with Jump held to drift. Release and straighten.", "bike", "ski").at(130, -64)
                .flow("minecraft:powder_snow_bucket|Slows down", "minecraft:snow_block|Grips", "minecraft:ice|Long slide");
        g.step("cat", "crew_snowcat_kit", "Take a party of four",
                "Clear about four blocks across, six long and four high. The driver's seat is reserved for the owner.", "ski").at(134, 0)
                .grid("Snowcat", "ghg", "wdw", "isi").key('g', "minecraft:glass|Glass").key('h', "minecraft:lantern|Lantern")
                .key('w', "minecraft:red_wool|Red wool").key('d', "minecraft:orange_dye|Orange dye")
                .key('i', "minecraft:iron_block|Iron block").key('s', "twin_ski_snowmobile_kit|Twin ski");
        g.step("coach", "expedition_snowcoach_kit", "Seat an expedition",
                "Eight riders fit in the coach, driver included. Allow about four blocks across, eight long and four high.", "ski").at(134, 64)
                .grid("Snowcoach", "ghg", "wdw", "isi").key('g', "minecraft:glass|Glass").key('h', "minecraft:iron_bars|Iron bars")
                .key('w', "minecraft:cyan_wool|Cyan wool").key('d', "minecraft:yellow_dye|Yellow dye")
                .key('i', "minecraft:iron_block|Iron block").key('s', "twin_ski_snowmobile_kit|Twin ski");
    }


    private static void bays(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_bays", "Transport", "Assembly bays", "mecha_workbench");
        g.step("start", "mecha_workbench", "Mark a clear corner",
                "Stand in front. The bay unfolds six blocks to the right and six back, including the front-left controller.").at(0, 0)
                .scene("Floor plan only", ".dddddd", ".dddddd", ".dddddd", ".dddddd", ".dddddd", "cmddddd")
                .key('m', "mecha_workbench|Place here").key('d', "minecraft:light_gray_carpet|Keep clear").key('c', "basic_universal_cable|Power here");
        g.step("mecha", "mecha_workbench", "Make a walker bay",
                "Leave six blocks of height clear. All three walkers share this bench.", "start").at(-64, -50)
                .grid("Mecha workbench", "prp", "ece", "bbb").key('p', "steel_plate|Steel plate").key('r', "minecraft:piston|Piston")
                .key('e', "diesel_engine|Engine").key('c', "basic_circuit|Circuit").key('b', "steel_block|Steel block")
                .flow("mecha_workbench|6×6×6", "diesel_walker|Drill", "armoured_walker|Ram", "howitzer_walker|Stomp");
        g.step("tank", "tank_workbench", "Make a tank bay",
                "Three blocks of height are enough. Swap the bottom middle steel block for a plate.", "start").at(-64, 50)
                .grid("Tank workbench", "prp", "ece", "bpb").key('p', "steel_plate|Steel plate").key('r', "minecraft:piston|Piston")
                .key('e', "diesel_engine|Engine").key('c', "basic_circuit|Circuit").key('b', "steel_block|Steel block")
                .flow("tank_workbench|6×6×3", "landship|Landship");
        g.step("socket", "basic_universal_cable", "Wire the cyan socket",
                "Run power to the controller's outside left face. Open the console from any part of the frame.", "start").at(68, 0)
                .flow("basic_energy_cube|Charged", "basic_universal_cable|Left face", "mecha_workbench|64 JE/tick")
                .flow("minecraft:lever|Power lost", "minecraft:clock|Paused", "basic_universal_cable|Reconnect", "tank_workbench|Resumes");
        g.step("select", "minecraft:crafting_table", "Pick the chassis",
                "Choose a vehicle, armor and gearing. Load the previewed parts into the nine input slots, then press Build.", "socket").at(132, 0)
                .flow("mecha_workbench|Select", "steel_plate|Load parts", "minecraft:clock|200 ticks", "diesel_walker|Take kit")
                .flow("tank_workbench|Select", "imperial_crest|Load parts", "minecraft:clock|12,800 JE", "landship|Take kit");
        g.step("armor", "steel_plate", "Add reinforced armor",
                "The walker or landship can take 50% more damage before breaking down. Speed drops by 10%.", "select").at(132, -68)
                .flow("steel_plate|8 plates", "minecraft:shield|1.5× hull", "minecraft:leather_boots|0.9× speed");
        g.step("gears", "steel_gear", "Trade speed for range",
                "Both gear sets cost two steel gears and four redstone. Their speed changes stack with armor.", "select").at(132, 68)
                .flow("steel_gear|Overdrive", "minecraft:leather_boots|1.2× speed", "diesel_bucket|2× fuel")
                .flow("steel_gear|Economy", "minecraft:leather_boots|0.85× speed", "diesel_bucket|0.5× fuel");
        g.step("refit", "minecraft:iron_nugget", "Change an existing kit",
                "Put the kit in REFIT. Pay four nuggets plus new upgrades. You keep its fuel and name but lose removed parts.", "select").at(202, -52)
                .flow("diesel_walker|Refit slot", "minecraft:iron_nugget|4 nuggets", "steel_gear|New parts", "minecraft:clock|6,400 JE")
                .flow("minecraft:clock|100 ticks", "diesel_walker|Same kit", "diesel_bucket|Fuel kept", "minecraft:name_tag|Name kept");
        g.step("deploy", "landship", "Roll out",
                "Take the kit outside and use it on clear ground. Carry fuel for the trip.", "select").at(202, 52)
                .flow("tank_workbench|Build", "landship|Place kit", "diesel_bucket|Fill", "minecraft:leather_boots|Board")
                .jump("ride_walkers", "start");
    }

    private static void walkers(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "ride_walkers", "Transport", "Walkers & tanks", "diesel_walker");
        g.step("start", "diesel_walker", "Pick a chassis",
                "Make a kit at a crafting table or assembly bay. Face your route and use the kit on open ground.").at(0, 0)
                .flow("minecraft:crafting_table|Craft", "diesel_walker|Solo walker")
                .flow("tank_workbench|Build", "landship|Crew of 3")
                .jump("ride_bays", "start");
        g.step("miner", "diesel_walker", "Build a mining walker",
                "Keep one Diesel Walker for drilling. The two conversions below replace that arm.", "start").at(68, 0)
                .grid("Diesel Walker", "rer", "dpa", "l.l").key('r', "riveted_rust_plate|Rust plate")
                .key('e', "diesel_engine|Engine").key('d', "mining_drill|Mining drill")
                .key('p', "steel_plate|Steel plate").key('a', "minecraft:anvil|Anvil").key('l', "minecraft:piston|Piston");
        g.step("fuel", "diesel_bucket", "Fuel from outside",
                "Each bucket adds 1,000 mB. Use it on the hull before boarding. Walkers take four buckets, landships six.", "start").at(-68, 0)
                .flow("diesel_bucket|Diesel", "diesel_walker|4,000 mB")
                .flow("premium_diesel_bucket|Premium", "armoured_walker|4,000 mB")
                .flow("kerosene_bucket|Kerosene", "landship|6,000 mB");
        g.step("stride", "minecraft:leather_boots", "Climb a ledge",
                "Use to board. Turn with Left and Right. Walk over single steps, Jump for more height. Back is half speed.", "fuel").at(-68, -68)
                .scene("A walkable step", "sssss", "sssss").key('s', "minecraft:stone|Ground")
                .tier(".w.ss", "...ss").key('w', "diesel_walker|Keep moving");
        g.step("drill", "minecraft:iron_ore", "Follow the amber edge",
                "Aim within five blocks and hold Use on the outlined block. Stay on one block until it breaks.", "miner").at(68, -68)
                .scene("Drill one block at a time", ".....ss", ".w...os", ".....ss")
                .key('s', "minecraft:stone|Stone").key('w', "diesel_walker|Walker").key('o', "minecraft:iron_ore|Aim here")
                .flow("minecraft:orange_dye|Amber edge", "mining_drill|Hold Use", "minecraft:clock|Keep aim");
        g.step("hatch", "armoured_walker", "Convert to armor",
                "Craft the Diesel Walker into the armored variant. The cockpit shows the cannon arc and the ram footprint.", "miner").at(128, 60)
                .grid("Armoured Walker", "psp", "pwp", "r.r").key('p', "steel_plate|Steel plate").key('s', "steel_block|Steel block")
                .key('w', "diesel_walker|Diesel kit").key('r', "minecraft:piston|Piston")
                .flow("heavy_shell|Carry", "armoured_walker|Hold Use", "minecraft:piston|Attack rams");
        g.step("spring", "howitzer_walker", "Take a spring step",
                "Press Jump early. This walker crouches before it springs up. Attack makes it stomp.", "miner").at(68, 90)
                .grid("Howitzer Walker", "sds", "pwp", "r.r").key('s', "steel_block|Steel block").key('d', "minecraft:dispenser|Dispenser")
                .key('p', "steel_plate|Steel plate").key('w', "diesel_walker|Diesel kit").key('r', "minecraft:piston|Piston");
        g.step("sight", "range_finder", "Read the cockpit lights",
                "The Howitzer follows your Range Finder mark first, then your view. Hold Use to fire when ready.", "spring").at(68, 154)
                .flow("minecraft:orange_dye|Amber", "minecraft:clock|Aim / reload")
                .flow("minecraft:lime_dye|Green", "howitzer_walker|On target")
                .flow("minecraft:red_dye|Red", "heavy_shell|Check shells", "diesel_bucket|Check fuel");
        g.step("tracks", "landship", "Build for three",
                "The first rider drives. Two friends ride on the engine deck. Use Left or Right to turn in place.", "start").at(-68, 68)
                .grid("Landship", "pcp", "ede", "bgb").key('p', "steel_plate|Steel plate").key('c', "imperial_crest|Crest")
                .key('e', "diesel_engine|Engine").key('d', "minecraft:dispenser|Dispenser")
                .key('b', "belt|Belt").key('g', "steel_gear|Steel gear");
        g.step("pack", "minecraft:iron_pickaxe", "Recover a kit",
                "In Survival, dismount and hit your vehicle until it drops as a kit. Long pauses let the hull recover.", "fuel").at(-134, 0)
                .flow("diesel_walker|Dismount", "minecraft:iron_pickaxe|Break down", "diesel_walker|Kit")
                .flow("minecraft:chest|Store kit", "diesel_bucket|Fuel kept", "steel_gear|Fit kept");
    }


    private static void plans(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "build_plans", "Building", "Blueprints", "blueprint_table");
        g.step("start", "blueprint_table", "Set up a drafting table",
                "Leave the block to your right clear for the second half. Open the table to browse plans.").at(0, 0)
                .grid("Blueprint Table", "ppp", "lcl", "l.l").key('p', "minecraft:paper|Paper")
                .key('l', "minecraft:oak_planks|Any planks").key('c', "minecraft:copper_ingot|Copper");
        g.step("print", "blueprint", "Print a drawing",
                "Pick a folder and a drawing. Check the dimensions and materials. PRINT gives you a free copy.", "start").at(64, 0)
                .flow("minecraft:bricks|Individual", "minecraft:blue_dye|Whole build")
                .flow("minecraft:bookshelf|Set", "minecraft:blue_dye|Entire set")
                .flow("minecraft:brick|Partial", "minecraft:green_dye|One section");
        g.step("import", "minecraft:writable_book", "Bring your own drawing",
                "Under Import, choose + New Import. Paste the text from a .jugbp.json file and press Import.", "print").at(64, -68)
                .flow("minecraft:paper|Paste", "blueprint_table|Import", "minecraft:red_dye|Red plan", "blueprint|Print");
        g.step("site", "survey_stake", "Walk the footprint",
                "Hold a print and aim. The amber marker is the stake. Use the print to place it. The build extends away.", "print").at(128, 0)
                .scene("Face the build from the front", ".bbb.", ".b.b.", ".b.b.", "..s..", ".....", "..p..")
                .key('b', "minecraft:stone_bricks|Example wall").key('s', "survey_stake|Stake").key('p', "minecraft:leather_boots|Stand here");
        g.step("colors", "minecraft:blue_stained_glass", "Read the hologram",
                "Open the stake to see what's missing. Fill blue gaps, fit amber parts yourself and inspect red outlines.", "site").at(128, -68)
                .flow("minecraft:blue_stained_glass|Missing", "minecraft:stone_bricks|Place block")
                .flow("minecraft:orange_stained_glass|By hand", "drone_tower_core|Special part")
                .flow("minecraft:red_stained_glass|Blocked", "minecraft:iron_pickaxe|Check block");
        g.step("share", "minecraft:player_head", "Invite your party",
                "Sneak-use the stake to switch between Personal and Party. Rotate from its menu. Remove consumes the plan.", "site").at(128, 68)
                .flow("survey_stake|Personal", "minecraft:player_head|Sneak-use", "survey_stake|Party")
                .flow("survey_stake|Remove", "blueprint_table|Print again", "blueprint|Fresh copy");
        g.step("meter", "minecraft:comparator", "Watch from the workshop",
                "Put a comparator next to the stake. It reads 0 before work starts, then 1 to 15 as blocks go in.", "share").at(68, 120)
                .scene("Point away from the stake", "scwll").key('s', "survey_stake|Stake")
                .key('c', "minecraft:comparator|Read").key('w', "minecraft:redstone|Dust").key('l', "minecraft:redstone_lamp|Lamps");
        g.step("drones", "drone_t1", "Call in the fleet",
                "For large builds, supply a Drone Tower. Its crews carry materials to the stake and build from below.", "site").at(196, -68)
                .flow("drone_tower_core|Tower", "cargo_exchange_port|Stock", "drone_t1|Delivery", "survey_stake|Build")
                .jump("build_drones", "start");
        g.step("machine", "blueprint_builder", "Automate a small build",
                "Print first. The Builder recipe uses up your table. Choose a dry plan of at most 8,192 cells and 48 per side.", "site").at(196, 0)
                .grid("Blueprint Builder", "rsr", "cxc", "iti").key('r', "reinforced_alloy|Reinforced")
                .key('s', "blueprint_table|Table").key('c', "advanced_circuit|Adv. circuit")
                .key('x', "steel_casing|Steel casing").key('i', "steel_ingot|Steel").key('t', "energy_tablet|JE tablet");
        g.step("line", "minecraft:compass", "Face your stake",
                "Stand between the two spots to place the Builder. Its front must face your stake 1–8 blocks away, level.", "machine").at(260, 0)
                .scene("Straight sight line", ".....w", "eb.ps.", ".c...w").key('e', "basic_universal_cable|Cable")
                .key('b', "blueprint_builder|Builder").key('p', "minecraft:leather_boots|Stand here")
                .key('s', "survey_stake|Stake").key('c', "minecraft:barrel|Supply").key('w', "minecraft:oak_planks|Build area");
        g.step("stock", "minecraft:barrel", "Keep the crew supplied",
                "Load plain blocks into the 18 slots. Pause to change Slots only. An adjacent barrel or single chest works.", "line").at(260, -68)
                .flow("minecraft:oak_slab|Two halves", "blueprint_builder|Supply pair", "minecraft:oak_slab|Double slab")
                .flow("minecraft:barrel|Adjacent", "blueprint_builder|After slots")
                .flow("portable_qio_dashboard|Use on idle", "blueprint_builder|Link drives");
        g.step("power", "energy_tablet", "Start construction",
                "Supply power and click Build. Stay within 64 blocks. Matching blocks cost nothing. Add machines yourself.", "line").at(324, 0)
                .flow("energy_tablet|JE slot", "blueprint_builder|Build", "minecraft:bricks|5,000 JE new")
                .flow("basic_universal_cable|Or cable", "blueprint_builder|10.24M JE", "survey_stake|Bottom up");
        g.step("tune", "speed_upgrade", "Tune the batch",
                "Speed sets the delay. Each SPD adds one block per batch. Each ECO saves 250 JE per new block.", "power").at(386, -52)
                .flow("minecraft:clock|1 · 20 ticks", "minecraft:clock|2 · 10 ticks", "minecraft:clock|3 · 3 ticks")
                .flow("juganism_speed_upgrade|8 SPD", "minecraft:bricks|9 per batch")
                .flow("juganism_energy_upgrade|8 ECO", "energy_tablet|3,000 each");
        g.step("retry", "minecraft:spyglass", "Find the stopped cell",
                "Check the displayed coordinates and missing item. Clear the problem and Retry. Restart after a world reload.", "power").at(386, 52)
                .flow("minecraft:barrel|Restock", "blueprint_builder|Retry")
                .flow("minecraft:red_stained_glass|Obstruction", "minecraft:iron_pickaxe|Check site", "blueprint_builder|Resume")
                .flow("drone_t1|Reserved", "minecraft:clock|Let it work", "blueprint_builder|Retry");
    }


    private static void drones(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "build_drones", "Building", "Drone crews", "drone_t1");
        g.step("start", "blueprint", "Preview the skyline",
                "Print Drone Tower Foundation. Hold it and Shift-scroll to see every stage. Build clear of existing rooms.").at(0, 0)
                .flow("blueprint_table|Print", "blueprint|Shift-scroll", "drone_tower_core|Foundation", "drone_t9|215 high")
                .jump("build_plans", "print");
        g.step("terminal", "drone_depot_terminal", "Craft the console",
                "Keep the terminal as an ingredient. The tower will place a working one in its command room.", "start").at(-64, 0)
                .grid("Depot Terminal", "pgp", "ama", "pcp").key('p', "aluminum_plate|Al plate")
                .key('g', "minecraft:glass|Glass").key('a', "advanced_circuit|Adv. circuit")
                .key('m', "machine_casing|Casing").key('c', "copper_cable|Copper cable");
        g.step("core", "drone_tower_core", "Place the heart",
                "Fill a level 15×15 square with 224 chiseled stone bricks. The core goes in the middle at the same height.", "terminal").at(-64, -68)
                .grid("Tower Core", "apa", "ctc", "apa").key('a', "aluminum_plate|Al plate")
                .key('p', "processor|Processor").key('c', "advanced_circuit|Adv. circuit").key('t', "drone_depot_terminal|Terminal")
                .flow("minecraft:chiseled_stone_bricks|7 bricks", "drone_tower_core|Center", "minecraft:chiseled_stone_bricks|7 bricks");
        g.step("modules", "structural_module", "Feed the first tier",
                "Use each module on the core. Open it empty-handed and press Upgrade Drone Tower to start the Command Post.", "core").at(0, -68)
                .flow("structural_module|13 frame", "hangar_module|50 hangar", "armor_module|9 armor", "avionics_module|19 avionics")
                .flow("drone_tower_core|Upgrade", "landing_pad|8 pads", "drone_depot_terminal|Command");
        g.step("frame", "structural_module", "Make the frame",
                "Five steel blocks, two girders and two reinforced concrete make one Structural Module.", "modules").at(-56, -132)
                .grid("Structural Module", "bgb", "cbc", "bgb").key('b', "steel_block|Steel block")
                .key('g', "steel_girder|Girder").key('c', "reinforced_concrete|Reinforced");
        g.step("hangar", "hangar_module", "Build a hangar module",
                "Put the doors in the four corners. The first tier needs 50 of these modules.", "modules").at(0, -148)
                .grid("Hangar Module", "dpd", "pmp", "dpd").key('d', "hangar_bay_door|Bay door")
                .key('p', "steel_plate|Steel plate").key('m', "drone_motor|Drone motor");
        g.step("armor", "armor_module", "Reinforce the shell",
                "Use armor plates in the corners and a titanium plate at the center.", "modules").at(56, -132)
                .grid("Armor Module", "aba", "btb", "aba").key('a', "steel_armor_plate|Armor plate")
                .key('b', "steel_block|Steel block").key('t', "titanium_plate|Ti plate");
        g.step("nav", "avionics_module", "Fit the electronics",
                "Alternate red light strips and advanced circuits around a processor.", "modules").at(68, -68)
                .grid("Avionics Module", "lcl", "cxc", "lcl").key('l', "red_light_strip|Light strip")
                .key('c', "advanced_circuit|Adv. circuit").key('x', "processor|Processor");
        g.step("field", "landing_pad", "Find the two exchanges",
                "The core builds tier one by itself. Face north. Power goes in on your left, building supplies on your right.", "modules").at(68, 0)
                .scene("Command Post · overview", "..p.p..", ".p...p.", "e..t..c", ".p...p.", "..p.p..")
                .key('p', "landing_pad|Pad").key('t', "drone_depot_terminal|Terminal")
                .key('e', "energy_exchange_port|West").key('c', "cargo_exchange_port|East")
                .jump("drone_tower_manual", "4");
        g.step("west", "energy_exchange_port", "Power the west edge",
                "Connect a cable or generator directly to the striped Energy Exchange Port. Check Power in the terminal.", "field").at(132, -60)
                .flow("basic_energy_cube|Power", "basic_universal_cable|Cable", "energy_exchange_port|West port", "drone_t1|8 JE/tick");
        g.step("east", "cargo_exchange_port", "Stock the east dock",
                "Aim a hopper into the Cargo Exchange Port. Fill it with the blocks missing from your survey.", "field").at(132, 60)
                .scene("A compact intake", ".hp").key('h', "minecraft:hopper|Aim at port").key('p', "cargo_exchange_port|East port")
                .tier(".b.").key('b', "minecraft:barrel|Materials")
                .flow("cargo_packager|Depot stock", "drone_t1|Collect", "survey_stake|Build");
        g.step("quad", "drone_t1", "Link a Courier Quad",
                "As owner, use the drone on a landing pad. Sneak-use a pad empty-handed to get a docked drone back.", "field").at(132, 0)
                .grid("Courier Quad", "rbr", "bfb", "rpr").key('r', "rotor_assembly|Rotor").key('b', "bronze_plate|Bronze plate")
                .key('f', "flight_controller|Controller").key('p', "lead_acid_pack|Lead pack")
                .flow("drone_t1|Use", "landing_pad|Link", "drone_depot_terminal|Fleet");
        g.step("job", "survey_stake", "Build for a friend",
                "Keep the site loaded. Both owners must be in the same party. Sneak-use the terminal and stake to set Party.", "quad", "east").at(198, 52)
                .flow("drone_depot_terminal|Party", "drone_t1|Delivery", "survey_stake|Party")
                .flow("drone_depot_terminal|Personal", "drone_t1|Delivery", "survey_stake|Own job");
        g.step("deck", "drone_t2", "Raise the hangar deck",
                "Feed modules to the terminal. Press Tower, then Upgrade. From tier two on, the fleet flies the new floor in.", "quad", "west").at(198, -52)
                .flow("structural_module|30 frame", "hangar_module|12 hangar", "armor_module|2 armor", "avionics_module|2 avionics")
                .flow("drone_t1|32 berths", "drone_t2|56 berths", "drone_t9|133 berths");
        g.step("fleet", "drone_t9", "Match the flight to the load",
                "A tower unlocks drones up to its own tier. Compare the number of blocks each carries per trip.", "deck").at(264, -52)
                .flow("drone_t1|1 block", "drone_t2|2 blocks", "drone_t3|4 blocks")
                .flow("drone_t4|4 blocks", "drone_t5|8 blocks", "drone_t6|16 blocks")
                .flow("drone_t7|32 blocks", "drone_t8|32 blocks", "drone_t9|64 blocks");
    }


    private static void rooms(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "build_rooms", "Building", "Rooms & furniture", "crafted_oak_chair");
        g.step("start", "crafted_oak_table", "Plan a room for two",
                "Keep an aisle between the oven and chairs. Use the left path for ready-made furniture or design your own.").at(0, 0)
                .scene("Five blocks wide", "ckocd", ".....", "htth.", ".....", ".....")
                .key('c', "crafted_oak_counter|Counter").key('k', "crafted_oak_cupboard|Cupboard")
                .key('o', "crafted_oven|Oven").key('d', "crafted_oak_drawer|Drawer")
                .key('t', "crafted_oak_table|Table").key('h', "crafted_oak_chair|Chair");
        g.step("pair", "crafted_oak_chair", "Seat two",
                "Use the Crafted oak pieces for this room. Put chairs on opposite sides and use one to sit.", "start").at(-68, 0)
                .grid("Two oak chairs", "s..", "pp.", "ii.").key('s', "minecraft:oak_slab|Oak slab")
                .key('p', "minecraft:oak_planks|Oak planks").key('i', "minecraft:stick|Stick");
        g.step("extend", "crafted_oak_table", "Join a tabletop",
                "Set two matching tables edge to edge. The shared seam fills in as the top grows.", "pair").at(-132, 0)
                .grid("Two oak tables", "ppp", "s.s", "...").key('p', "minecraft:oak_planks|Oak planks").key('s', "minecraft:stick|Stick")
                .flow("crafted_oak_chair|Left", "crafted_oak_table|Table", "crafted_oak_table|Join", "crafted_oak_chair|Right");
        g.step("turn", "crafted_hammer", "Turn a chair",
                "Sneak-use the hammer to turn a Crafted piece. A normal tap cycles styles where available.", "pair").at(-68, -68)
                .grid("Furniture hammer", ".i.", ".si", "s..").key('i', "minecraft:iron_ingot|Iron").key('s', "minecraft:stick|Stick")
                .flow("crafted_hammer|Sneak-use", "crafted_oak_chair|Quarter turn");
        g.step("color", "crafted_red_cushion", "Dress the seats",
                "Use a cushion or dye on a chair. Match a couch before lining up sections along the wall.", "extend").at(-196, 0)
                .grid("16 red cushions", "www", "fff", "www").key('w', "minecraft:red_wool|Red wool").key('f', "minecraft:feather|Feather")
                .flow("crafted_red_cushion|Apply", "crafted_oak_chair|Red seat")
                .flow("minecraft:green_dye|Apply", "crafted_oak_couch|Green seat");
        g.step("bed", "crafted_oak_fancy_bed", "Match the bedding",
                "Use a sheet or dye on either half to recolor the whole bed.", "color").at(-260, 0)
                .grid("Fancy bed", ".cs", "pww", "ppp").key('c', "crafted_red_cushion|Any cushion")
                .key('s', "crafted_red_sheet|Any sheet").key('p', "minecraft:oak_planks|Oak planks").key('w', "minecraft:red_wool|Any wool")
                .flow("minecraft:red_wool|3 red wool", "minecraft:string|1 string", "crafted_red_sheet|8 sheets");
        g.step("gallery", "crafted_fancy_painting", "Frame the wall",
                "Combine a painting with gold. Use it on the wall. The largest fitting size wins, so frame a small gap first.", "bed").at(-260, -68)
                .scene("Leave a small opening", "sssss").key('s', "minecraft:spruce_planks|Wall")
                .tier("sspss").tier("sssss").key('p', "crafted_fancy_painting|Art")
                .flow("minecraft:painting|Painting", "minecraft:gold_ingot|Gold", "crafted_fancy_painting|Fancy art");
        g.step("counter", "crafted_oak_counter", "Make a pantry",
                "Craft three counters. Each stores 27 stacks. Use a compatible block such as granite to change the worktop.", "pair").at(-132, 64)
                .grid("Three counters", "ccc", "php", "...").key('c', "minecraft:calcite|Calcite")
                .key('p', "minecraft:oak_planks|Oak planks").key('h', "minecraft:chest|Chest")
                .flow("minecraft:granite|Use on top", "crafted_oak_counter|Stone finish");
        g.step("oven", "crafted_oven", "Bake beside the pantry",
                "Fit the oven between your counters. It runs like a furnace, so stock fuel and ingredients nearby.", "counter").at(-196, 64)
                .grid("Oven", "bib", "bsb", "bbb").key('b', "minecraft:brick|Brick")
                .key('i', "minecraft:iron_bars|Iron bars").key('s', "minecraft:smoker|Smoker")
                .flow("minecraft:potato|Potato", "minecraft:coal|Fuel", "crafted_oven|Oven", "minecraft:baked_potato|Supper");
        g.step("artisan", "artisans_workstation", "Open your own workshop",
                "Pick a Stool, Table, Lamp or Cabinet preset. Give it a name before you save.", "start").at(68, 0)
                .grid("Artisan's workstation", "ipi", "pcp", "p.p").key('i', "minecraft:iron_ingot|Iron")
                .key('p', "minecraft:oak_planks|Any planks").key('c', "minecraft:crafting_table|Craft table");
        g.step("stock", "furniture_material", "Build from materials",
                "Keep furniture materials in your inventory. The cost changes with size, parts and functions. Press Build.", "artisan").at(132, 0)
                .grid("Eight materials", "pp.", "s..", "...").key('p', "minecraft:oak_planks|Any planks").key('s', "minecraft:stick|Stick")
                .flow("furniture_material|Stock up", "artisans_workstation|Build", "artisan_furniture|Take home");
        g.step("lamp", "minecraft:lantern", "Rework the lamp",
                "Select the shade and cycle its material. Try glass. Use Light to pick brightness. Sneak-use to switch it.", "artisan").at(68, -68)
                .scene("Lamp preset · parts", "b").key('b', "minecraft:iron_block|Iron base")
                .tier("s").key('s', "minecraft:iron_bars|Stem").tier("w").key('w', "minecraft:white_wool|Shade")
                .flow("minecraft:white_wool|Shade", "minecraft:glass|Try glass", "minecraft:glowstone|Light 15");
        g.step("seat", "artisan_furniture", "Make a stool that works",
                "Choose Stool and set Seat to 10 for the default top. Turn storage off to sit. Storage opens first.", "artisan").at(68, 68)
                .scene("Stool preset · parts", "l.l", "...", "l.l").key('l', "minecraft:oak_fence|Leg")
                .tier("...", ".s.", "...").key('s', "minecraft:oak_slab|Top")
                .flow("minecraft:chest|Storage on", "minecraft:barrel|27 slots");
        g.step("save", "minecraft:writable_book", "Keep a design library",
                "Save up to 64 designs locally. Save under a new name to keep the original. Read held copies a custom piece.", "stock").at(196, -52)
                .flow("artisan_furniture|Main hand", "artisans_workstation|Read held", "minecraft:name_tag|Rename", "minecraft:book|Save design")
                .flow("minecraft:bookshelf|Library >", "artisans_workstation|Edit", "artisan_furniture|Build");
        g.step("recycle", "minecraft:composter", "Reuse an old piece",
                "Hold custom furniture in your main hand. Recycle held consumes it and returns 75% of its cost, rounded down.", "stock").at(196, 52)
                .flow("artisan_furniture|Main hand", "artisans_workstation|Recycle held", "furniture_material|Materials");
    }


    private static void winter(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "build_winter", "Building", "Winter builds", "boiled_sweet_window");
        g.step("start", "cottage_ribbon_door", "Lay out a snowy square",
                "These pieces work year-round. Try a sweet shop across from the fort, with a stable by the sled run.").at(0, 0)
                .scene("Ideas for a village square", "s...f", ".....", "c.r.c", ".....", "h...t")
                .key('s', "boiled_sweet_window|Sweet shop").key('f', "snow_fort_corner|Snow fort")
                .key('c', "cavern_candy_cane_block|Candy arch").key('r', "cottage_checkerboard_tile|Square")
                .key('h', "antler_stall_gate|Stables").key('t', "red_runner_sled|Sled run");
        g.step("candy", "cavern_candy_cane_block", "Cut two solid colors",
                "Use Candy Cavity canes for the striped block. Choose red or white at the stonecutter.", "start").at(0, -68)
                .grid("Striped block", "cc.", "cc.", "...").key('c', "cavern_candy_cane|Candy cane")
                .flow("cavern_candy_cane_block|Striped", "minecraft:stonecutter|Cut", "solid_red_candy_cane_block|Red")
                .flow("cavern_candy_cane_block|Striped", "minecraft:stonecutter|Cut", "solid_white_candy_cane_block|White");
        g.step("twist", "solid_red_candy_cane_block", "Twist a giant cane",
                "Offset one column by a row. Repeat every four layers. Place against a side to bend the grain around a hook.", "candy").at(0, -136)
                .scene("Four rows · repeat upward", "rr").tier("rw").tier("ww").tier("wr")
                .key('r', "solid_red_candy_cane_block|Red").key('w', "solid_white_candy_cane_block|White")
                .flow("solid_red_candy_cane_block|1 red", "solid_white_candy_cane_block|1 white", "cavern_candy_cane_block|2 striped");
        g.step("store", "embossed_biscuit_panel", "Ice a shop front",
                "Mount panels along the same wall face to join the icing. Click the desired corner to stand a trim piece.", "start").at(-66, -58)
                .grid("Six panels", "ccc", "sss", "...").key('c', "gingerbread_cookie|Gingerbread").key('s', "minecraft:oak_slab|Oak slab")
                .flow("piped_icing_corner|Trim", "embossed_biscuit_panel|Panel", "embossed_biscuit_panel|Join", "piped_icing_corner|Trim");
        g.step("pane", "boiled_sweet_window", "Join four candy panes",
                "Keep all four windows in one plane. They share an outer frame even when placed from opposite sides.", "store").at(-128, -114)
                .grid("Four windows", "csc", "bgb", "csc").key('c', "gingerbread_cookie|Gingerbread")
                .key('s', "minecraft:sugar|Sugar").key('g', "minecraft:glass_pane|Glass pane").key('b', "minecraft:sweet_berries|Berries");
        g.step("button", "peppermint_door_handle", "Give the door a mint handle",
                "Put the handle on a solid block beside the door. Press it to power the frame and swing the door open.", "store").at(-132, -52)
                .grid("Two handles", "rs.", ".b.", "...").key('r', "minecraft:red_dye|Red dye")
                .key('s', "minecraft:sugar|Sugar").key('b', "minecraft:stone_button|Stone button")
                .flow("peppermint_door_handle|Press", "minecraft:bricks|Jamb", "cottage_ribbon_door|Open");
        g.step("ridge", "chocolate_roof_tiles", "Pitch a chocolate roof",
                "Face the low edge of each stair outward. Cap the ridge with slabs. Extend the same profile down the shop.", "pane").at(-196, -114)
                .scene("Roof cross-section", "sttts").tier(".sts.").tier("..l..")
                .key('s', "chocolate_roof_stairs|Stairs").key('t', "chocolate_roof_tiles|Tiles").key('l', "chocolate_roof_slab|Slab")
                .flow("minecraft:cocoa_beans|2 cocoa", "minecraft:brick|2 bricks", "chocolate_roof_tiles|4 tiles");
        g.step("porch", "cottage_fluted_column", "Frame a cottage porch",
                "Click the ends of columns to run a horizontal beam. Hang lace on the side of the eave, scallops down.", "store").at(-130, 10)
                .scene("A porch bay", "ctttc").tier("c...c").tier("c...c").tier("ccccc")
                .key('c', "cottage_fluted_column|Column").key('t', "cottage_checkerboard_tile|Tile")
                .flow("cottage_ivory_wainscot|Low wall", "cottage_rose_casement|Window", "cottage_ribbon_frieze|Frieze", "cottage_lace_fascia|Lace");
        g.step("fort", "snow_brick_mould", "Pack snow into bricks",
                "Use four snowballs or one full snow block on the placed mould. Empty it by hand. Leftover snowballs come back.", "start").at(68, -56)
                .grid("Brick mould", "s.s", "pbp", "...").key('s', "minecraft:stick|Stick")
                .key('p', "minecraft:oak_planks|Any planks").key('b', "minecraft:oak_slab|Wood slab")
                .flow("minecraft:snowball|4 snowballs", "snow_brick_mould|Pack", "ecology_snow_bricks|Empty hand");
        g.step("wall", "snow_fort_wall", "Wrap the corners",
                "Craft three wall pieces in an L for three corners. Leave the center of one side open for a tunnel.", "fort").at(130, -114)
                .scene("Gate on the near side", "cwwwc", "w...w", "w...w", "cw.wc").key('c', "snow_fort_corner|Corner").key('w', "snow_fort_wall|Wall")
                .flow("ecology_snow_bricks|2×2 square", "snow_fort_wall|6 walls");
        g.step("crawl", "snow_fort_tunnel", "Crawl into the fort",
                "Line up the tunnels. Put a top-half hatch outside with the hinge to one side. Step in and close it overhead.", "fort").at(134, -52)
                .scene("Enter from the near end", ".t.", ".t.", ".h.", ".p.")
                .key('t', "snow_fort_tunnel|Tunnel").key('h', "snow_fort_crawl_hatch|Hatch").key('p', "minecraft:leather_boots|Walk in")
                .flow("snow_fort_crawl_hatch|Open", "minecraft:leather_boots|Step in", "snow_fort_crawl_hatch|Close", "snow_fort_tunnel|Crawl");
        g.step("portal", "snow_fort_crawl_hatch", "Craft the passage",
                "Make an arch of five snow bricks for four tunnel pieces. Add a hatch at either end.", "crawl").at(198, -52)
                .grid("Two crawl hatches", "s.s", "ppp", "...").key('s', "minecraft:snowball|Snowball").key('p', "minecraft:spruce_slab|Spruce slab")
                .flow("ecology_snow_bricks|5 in an arch", "snow_fort_tunnel|4 tunnels");
        g.step("stable", "antler_stall_gate", "Furnish a reindeer stall",
                "Lead a reindeer in with wheat. Hand or redstone opens the gate. Use a renamed name tag on the brass plate.", "start").at(-62, 62)
                .scene("Leave a central aisle", "fffff", "fb..f", "f...f", "ffggf", "..rr.")
                .key('f', "minecraft:spruce_fence|Fence").key('g', "antler_stall_gate|Gate")
                .key('b', "reindeer_feed_bin|Feed bin").key('r', "red_drivers_rug|Rug")
                .flow("minecraft:anvil|Rename", "minecraft:name_tag|Use tag", "brass_stall_nameplate|Hang name");
        g.step("feed", "reindeer_feed_bin", "Store feed and tack",
                "Use wheat or a lead to stock the fittings. Use them empty-handed to take one portion or the lead back.", "stable").at(-124, 92)
                .flow("minecraft:wheat|Up to 3", "reindeer_feed_bin|Bin", "minecraft:wheat|Take one")
                .flow("minecraft:lead|1 lead", "stable_harness_hook|Hook", "minecraft:lead|Take back");
        g.step("rug", "red_drivers_rug", "Weave a runner",
                "Lay mats edge to edge. The trim follows both sides of an aisle and wraps around inside corners.", "stable").at(-62, 128)
                .grid("Two rugs", "sts", "crc", "...").key('s', "minecraft:string|String")
                .key('t', "minecraft:yellow_dye|Yellow dye").key('c', "minecraft:red_carpet|Red carpet").key('r', "minecraft:green_dye|Green dye")
                .flow("red_drivers_rug|Aisle", "red_drivers_rug|Runner", "red_runner_sled|Sled run")
                .jump("ride_snow", "runner");
    }

}
