package io.github.jimbozoomer.jugcraft.client;

/** Working farms from Milkglass to the cloud ports. */
final class FrontierGuides {
    private FrontierGuides() {}

    static void add(GuideAtlas atlas) {
        herd(atlas);
        cheese(atlas);
        grove(atlas);
        canals(atlas);
        belt(atlas);
        venus(atlas);
    }

    private static void herd(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_herd", "Spaceflight", "Milkglass ranch", "moon_milk_can");
        g.step("start", "moon_cow_spawn_egg", "Follow the sparks",
                "In Milkglass, ask the ranch hand at the south pens to call a cow. Follow the sparks with an empty can.").at(0, 0)
                .flow("lunar_field_book|Milkglass", "moon_cow_spawn_egg|South pens", "moon_milk_can|Empty can", "filled_moon_milk_can|Fresh milk")
                .jump("space/farm", "herd");
        g.step("keeper", "milkglass_culture", "Trade for a starter",
                "Take Lunar Selenite to the Milkglass dairy keeper. Buy one culture to keep a vat running.", "start").at(0, 86)
                .flow("lunar_selenite|2 selenite", "milkglass_culture|1 culture")
                .flow("lunar_selenite|2 selenite", "silver_clover_bed|1 bed")
                .flow("lunar_selenite|8 selenite", "moon_calf_carrier|1 carrier");
        g.step("can", "moon_milk_can", "Bring a can",
                "Use a can on a ready cow. Give her 90 seconds between milkings. Dairy keepers also sell empty cans.", "start").at(-74, 0)
                .grid("Empty Moon Milk Can", ".i.", "i.i", ".i.").stock()
                .key('i', "minecraft:iron_nugget|Iron nugget")
                .flow("moon_milk_can|Use", "filled_moon_milk_can|Milk", "minecraft:clock|90 seconds");
        g.step("calf", "moon_calf_carrier", "Start a little herd",
                "Buy a calf carrier and a clover bed from the dairy keeper. Release the calf in a clear space.", "start").at(0, -75)
                .flow("lunar_selenite|Trade", "moon_calf_carrier|Place", "moon_cow_spawn_egg|Calf");
        g.step("bed", "silver_clover_bed", "Give clover room",
                "Give the bed light 9 or higher. Pick mature clover by hand. Leave other beds flowering for silverbees.", "calf").at(-76, -140)
                .plan("A garden outside the pen", "fff..", "f.f.b", "fff.b")
                .key('f', "milkglass_pear_fence|Pen").key('b', "silver_clover_bed|Clover")
                .jump("front_grove", "bees");
        g.step("pair", "silver_clover", "Feed the adults",
                "Give one silver clover to each of two ready adults. Keep the calf inside your pen.", "calf").at(78, -140)
                .flow("silver_clover|Clover", "moon_cow_spawn_egg|Adult A")
                .flow("silver_clover|Clover", "moon_cow_spawn_egg|Adult B", "moon_calf_carrier|New calf");
        g.step("vat", "milkglass_vat", "Start a culture",
                "Put milk and a live culture in the vat. Stay nearby for 45 seconds. A starter stays for the next can.", "start").at(77, 0)
                .grid("Milkglass vat", "g.g", "g.g", "isi").stock()
                .key('g', "minecraft:glass|Glass").key('s', "lunar_selenite|Selenite")
                .key('i', "minecraft:iron_ingot|Iron ingot")
                .flow("filled_moon_milk_can|Milk", "milkglass_culture|Culture", "minecraft:clock|45 seconds", "drained_moon_curds|Curds");
        g.step("collect", "drained_moon_curds", "Clear all three outputs",
                "Check or collect with an empty hand. Sneak with empty hands to get unfinished inputs back.", "vat").at(154, 0)
                .flow("milkglass_vat|Take all", "drained_moon_curds|Curds", "moon_milk_can|Can back", "milkglass_culture|Spare");
        g.step("press", "lunar_cheese_press", "Press a whole wheel",
                "Give a bundle of drained curds 25 seconds in the press. Keep the wheel intact for the aging rack.", "collect").at(226, -57)
                .grid("Lunar cheese press", "ppp", "pip", "psp").stock()
                .key('p', "minecraft:spruce_planks|Spruce").key('i', "minecraft:iron_ingot|Iron")
                .key('s', "lunar_selenite|Selenite")
                .flow("drained_moon_curds|Curds", "minecraft:clock|25 seconds", "crescent_cream_wheel|Fresh wheel")
                .jump("front_cheese", "start");
        g.step("cloth", "milkglass_cheesecloth", "Hang a soft cheese",
                "Find the three cloths under the calf sign in Milkglass. Add drained curds. Collect with an empty hand when the hem turns gold.", "collect").at(226, 57)
                .scene("Milkglass · look beneath the awning", "ccc", "...")
                .tier("bbb", "aaa").tier("...", ".s.")
                .key('s', "milkglass_calf_tile|Calf sign").key('b', "milkglass_pear_log|Beam")
                .key('a', "milkglass_awning|Awning").key('c', "milkglass_cheesecloth|Cloth")
                .flow("drained_moon_curds|Curds", "minecraft:clock|60 seconds", "milkglass_cloud_cheese|Cloud cheese")
                .jump("front_cheese", "rose");
        g.step("auto", "minecraft:hopper", "Feed from above",
                "Let hoppers feed from above or beside the station. Collect every finished output from below.", "vat").at(77, 85)
                .scene("A vat with two hoppers", ".h.")
                .tier(".v.")
                .tier(".h.")
                .key('h', "minecraft:hopper|Hopper").key('v', "milkglass_vat|Vat")
                .flow("filled_moon_milk_can|Input", "milkglass_vat|Vat", "minecraft:hopper|Collect all");
    }

    private static void cheese(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_cheese", "Spaceflight", "Four Moons dairy", "four_moons_board");
        g.step("start", "crescent_cream_wheel", "Keep it whole or cut it?",
                "Gather four lunar curds or press a drained bundle. Leave the wheel whole to age it.").at(0, 0)
                .grid("Crescent Cream wheel", "cc.", "cc.", "...").stock()
                .key('c', "moon_curd|Moon curd")
                .flow("drained_moon_curds|Curds", "lunar_cheese_press|Press", "crescent_cream_wheel|Whole wheel")
                .jump("front_herd", "press");
        g.step("caps", "curd_cap", "A field of cheese",
                "Plant on lunar basalt or regolith at light 8 or higher. Off the Moon, keep Star Glass beside the cap.", "start").at(-78, 0)
                .scene("Star Glass next to the crop", "bbb", "rrr")
                .tier(".cg", ".cg")
                .key('b', "lunar_basalt|Basalt").key('r', "lunar_regolith|Regolith")
                .key('c', "curd_cap|Cap").key('g', "bellmarket_star_glass|Star Glass");
        g.step("more", "moon_curd", "Pick or propagate",
                "Wait for ripe caps. Pick by hand for two curds. Break a ripe cap to expand the patch.", "caps").at(-148, 0)
                .flow("curd_cap|Pick", "moon_curd|2 curds")
                .flow("curd_cap|Break", "curd_cap|2 cuttings");
        g.step("rack", "lunar_aging_rack", "Choose a rind",
                "Set up the rack before adding the wheel. Changed conditions pause aging. Restore them or remove and restart.", "start").at(78, 0)
                .grid("Lunar aging rack", "ppp", "i.i", "psp").stock()
                .key('p', "minecraft:spruce_planks|Spruce").key('i', "minecraft:iron_ingot|Iron")
                .key('s', "lunar_selenite|Selenite");
        g.step("gold", "sunward_gold_wheel", "Sunward Gold",
                "Touch Star Glass to any face of the rack. This takes priority even in a dark cellar.", "rack").at(148, -65)
                .scene("A lit rack", "rg")
                .key('r', "lunar_aging_rack|Rack").key('g', "bellmarket_star_glass|Star Glass")
                .flow("crescent_cream_wheel|Whole", "minecraft:clock|2 minutes", "sunward_gold_wheel|Gold");
        g.step("swiss", "crater_swiss_wheel", "Crater Swiss",
                "Keep Star Glass away. Give the front of the rack a view of the sky or light 8 and above.", "rack").at(168, 0)
                .flow("crescent_cream_wheel|Whole", "lunar_aging_rack|Bright", "minecraft:clock|90 seconds", "crater_swiss_wheel|Swiss");
        g.step("blue", "eclipse_blue_wheel", "Eclipse Blue",
                "Cover the space in front of the rack and keep it at light 7 or less. Keep Star Glass away.", "rack").at(148, 65)
                .scene("Leave the opening shaded", "r.", "..")
                .tier("..", "..")
                .tier("bb", "bb")
                .key('r', "lunar_aging_rack|Rack").key('b', "lunar_basalt|Roof")
                .flow("crescent_cream_wheel|Whole", "minecraft:clock|2 min 30 s", "eclipse_blue_wheel|Blue");
        g.step("slice", "crescent_cream_wedge", "Serve four",
                "Set down a wheel and use an empty hand to take a wedge. Breaking a cut wheel returns the remaining wedges.", "start").at(0, 82)
                .flow("crescent_cream_wheel|Whole", "crescent_cream_wedge|4 portions")
                .flow("crater_swiss_wheel|Whole", "crater_swiss_wedge|4 portions");
        g.step("fair", "milkglass_tasting_desk", "Enter the Four Moons fair",
                "At the north pavilion, check the featured cheese. Submit one plain wedge of each kind. Judges keep all four.", "slice").at(0, 158)
                .flow("crescent_cream_wedge|Cream", "crater_swiss_wedge|Swiss", "eclipse_blue_wedge|Blue", "sunward_gold_wedge|Gold")
                .flow("milkglass_tasting_desk|All four", "four_moons_rosette|Rosette")
                .flow("milkglass_tasting_desk|Daily pick", "milkglass_prize_cabinet|Cabinet")
                .jump("space/farm", "fair");
        g.step("rose", "rose_rind_wheel", "A fifth cheese",
                "Bring Rose Salt from Mars to a batch of Cloud Cheese. Sell the whole wheel at the Bellmarket dairy.", "start").at(0, -80)
                .grid("Rose Rind wheel", ".c.", "csc", ".c.").stock()
                .key('c', "milkglass_cloud_cheese|Cloud cheese").key('s', "rose_salt|Rose salt")
                .flow("rose_rind_wheel|Sell whole", "lunar_selenite|6 selenite")
                .jump("front_herd", "cloth");
    }

    private static void grove(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_grove", "Spaceflight", "Moon orchards", "milkglass_pear_sapling");
        g.step("start", "regolith_pot", "Look for three groves",
                "Keep air in reserve on the open Moon. Look under leaves for hanging crops or buy cuttings in a nursery.").at(0, 0)
                .flow("eva_helmet|Suit", "eva_full_cylinder|Extra air", "lunar_field_book|Field notes")
                .jump("space/orchard", "groves");
        g.step("willow", "bell_willow_sapling", "Listen to the willow",
                "Follow patches of crater moss. The hanging cups sing a higher note as they ripen.", "start").at(-85, -68)
                .flow("crater_moss|Crater moss", "bell_willow_log|Willow", "chiming_seed|Ripe cup", "bell_willow_sapling|Craft");
        g.step("pear", "milkglass_pear_sapling", "A golden pear",
                "Look for pear trees on Silver Pasture. Save one golden pear to craft your own cutting.", "start").at(0, -90)
                .flow("silver_pasture|Pasture", "milkglass_pear_log|Pear tree", "moon_pear|Pick", "milkglass_pear_sapling|Craft");
        g.step("spire", "rift_spire_sapling", "A glow in the basalt",
                "Look along dark basalt for spires. Harvest resin for lights or turn one piece into a cutting.", "start").at(85, -68)
                .flow("lunar_basalt|Basalt", "rift_spire_log|Spire", "ember_resin|Pick", "rift_spire_sapling|Craft");
        g.step("branch", "moon_pear", "Leave the leaves",
                "Pick a full cluster by hand. Each gives one harvest. Leave the leaves above it intact so it flowers again.", "start").at(-84, 0)
                .scene("Look up under the branches", "p..", "...")
                .tier("lll", "lll")
                .key('p', "moon_pear|Ripe fruit").key('l', "milkglass_pear_leaves|Leaves");
        g.step("plant", "lunar_regolith", "Plant at home",
                "Space out the cuttings so branches can grow. Use bone meal to help them along. These four soils work at home.", "branch").at(-155, 0)
                .scene("A choice of soils", "rbms")
                .tier("pppp")
                .key('p', "milkglass_pear_sapling|Cutting").key('r', "lunar_regolith|Regolith")
                .key('b', "lunar_basalt|Basalt").key('m', "crater_moss|Moss")
                .key('s', "silver_pasture|Pasture");
        g.step("bees", "silverbee_hollow", "Start a silverbee orchard",
                "Find hollow trunks by the Milkglass lift or buy a hive from a herder. Move one with an axe to keep nectar.", "start").at(84, 0)
                .flow("silverbee_hollow|Hollow", "minecraft:iron_axe|Move", "silver_clover_bed|Near clover")
                .flow("lunar_selenite|6 selenite", "silverbee_hive|1 hive")
                .jump("space/orchard", "silverbees");
        g.step("flight", "silver_clover_bed", "Leave a flight path",
                "Light a flowering clover bed within six blocks. Clear the entrance and air above the flowers. Bees help pears.", "bees").at(160, 0)
                .plan("Face the hive toward the flowers", "...p..", "h...c.", ".....l")
                .key('p', "milkglass_pear_sapling|Pear").key('h', "silverbee_hive|Hive")
                .key('c', "silver_clover_bed|Bed").key('l', "bellmarket_star_glass|Light");
        g.step("collect", "silver_comb", "Count three returns",
                "Check the hive with an empty hand. The third return fills it. Collect both combs with another empty hand.", "flight").at(160, 75)
                .flow("silver_clover_bed|Flowers", "silverbee_hive|3 returns", "silver_comb|2 combs");
        g.step("expand", "silverbee_hive", "Make another hive",
                "Save one comb and six Milkglass Pear planks for every new hive. Put a comparator beside one to read fullness.", "collect").at(232, 75)
                .grid("Silverbee hive", "ppp", ".c.", "ppp").stock()
                .key('p', "milkglass_pear_planks|Pear planks").key('c', "silver_comb|Comb");
        g.step("tart", "honey_pear_tart", "A tart for the herders",
                "Mix in any order. Eat the tart, sneak to put it on a table, or trade it to a Milkglass herder for tiles.", "collect").at(84, 148)
                .grid("Honey Pear Tart", "cp.", "mw.", "...").stock()
                .key('c', "silver_comb|Comb").key('p', "moon_pear|Pear")
                .key('m', "crescent_cream_wedge|Cream wedge").key('w', "minecraft:wheat|Wheat")
                .jump("front_cheese", "slice");
        g.step("breakfast", "honey_pear_toast", "Breakfast on the porch",
                "Mix a soft cheese from the hanging cloth with bread and two orchard harvests. Makes two toasts.", "collect").at(230, 148)
                .grid("Two Honey Pear Toasts", "cp.", "mb.", "...").stock()
                .key('c', "silver_comb|Comb").key('p', "moon_pear|Pear")
                .key('m', "milkglass_cloud_cheese|Cloud cheese").key('b', "minecraft:bread|Bread")
                .jump("front_herd", "cloth");
    }

    private static void canals(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_canals", "Spaceflight", "Mars by water", "canal_sluice");
        g.step("start", "canal_sluice", "Try the brass handle",
                "At the dry canal south of the plaza, use the handle empty-handed to flood the channel. Use it again to drain.").at(0, 0)
                .flow("canal_sluice|Toggle", "glazed_watercourse|Flood", "canal_sluice|Toggle", "martian_ochre|Drain")
                .jump("space/mars", "sluices");
        g.step("grower", "martian_ochre", "Trade through a drought",
                "Find the grower even when the canal is dry. Bring 16 Ochre to buy your first cactus and reed.", "start").at(-78, 78)
                .flow("martian_ochre|8 ochre each", "spiral_cactus|1 cactus")
                .flow("martian_ochre|8 ochre each", "singing_reed|1 reed")
                .flow("helix_fig|2 figs", "glazed_watercourse|8 channels");
        g.step("well", "glazed_watercourse", "Feed a level channel",
                "Set a sluice on Saltstone on Mars or beside source water anywhere. Join up to 159 channels on one level.", "start").at(-81, 0)
                .scene("Two ways to supply a sluice", "s......")
                .tier("gw..agw")
                .key('s', "martian_saltstone|Mars only").key('g', "canal_sluice|Sluice")
                .key('w', "glazed_watercourse|Channel").key('a', "minecraft:water_bucket|Source")
                .flow("reed_grain|4 grain", "canal_sluice|1 sluice");
        g.step("rows", "martian_saltstone", "Plant across the channel",
                "Use Ochre or Saltstone in light 9+. Keep the channels in place. Check stages by hand. Bone meal helps.", "start").at(78, 0)
                .scene("A beetle garden in two layers", "oogoo", "ggggg")
                .tier("r.b.c", ".....")
                .key('o', "martian_ochre|Ochre").key('g', "glazed_watercourse|Channel")
                .key('r', "singing_reed|Reed").key('b', "mirror_beetle_basin|Basin")
                .key('c', "spiral_cactus|Cactus");
        g.step("cactus", "spiral_cactus", "Wait for dry roots",
                "Start dry. Flood for the second stage and drain for the third. Pick a ripe fig or keep it for the beetle.", "rows").at(151, -66)
                .flow("martian_ochre|Dry", "minecraft:water_bucket|Wet", "martian_ochre|Dry", "helix_fig|Ripe fig")
                .flow("helix_fig|Craft", "spiral_cactus|New plant");
        g.step("reed", "singing_reed", "Give reeds a longer flood",
                "Wait for the cactus to finish its dry start. Then flood for two reed stages. Drain for the last.", "rows").at(151, 66)
                .flow("minecraft:water_bucket|Wet", "minecraft:water_bucket|Wet", "martian_ochre|Dry", "reed_grain|Pick grain")
                .flow("reed_grain|Craft", "singing_reed|New plant");
        g.step("loaf", "reed_flatbread", "Bake two flatbreads",
                "Pick both crops by hand. Put a fig above the grain. Leave another row ripe to attract beetles.", "cactus", "reed").at(234, 0)
                .grid("Two reed flatbreads", ".f.", "ggg", "...").stock()
                .key('g', "reed_grain|Grain").key('f', "helix_fig|Fig");
        g.step("basin", "mirror_beetle_basin", "Set a beetle dish",
                "Buy a basin and pod from the grower. Put the basin on a channel and add the pod, then a fig. Keep light at 9+.", "rows").at(78, -96)
                .flow("glazed_watercourse|Base", "mirror_beetle_basin|On top", "mirror_beetle_pod|Add pod", "helix_fig|Feed fig")
                .flow("reed_grain|2 grain", "mirror_beetle_basin|1 basin")
                .flow("helix_fig|3 figs", "mirror_beetle_pod|1 pod");
        g.step("flight", "mirror_beetle_pod", "Make a straight flight path",
                "Keep ripe plants on opposite sides at dish height, each within five blocks. Leave air above the entire line.", "basin").at(78, -168)
                .plan("Straight across the dish", "r..b..c")
                .key('r', "singing_reed|Ripe reed").key('b', "mirror_beetle_basin|Basin")
                .key('c', "spiral_cactus|Ripe cactus");
        g.step("glass", "glass_fig", "Watch the mirrors",
                "Flood until the mirrors lift, then drain. Keep both plants ripe until the beetle returns. Pick fruit or breed.", "flight").at(156, -168)
                .flow("minecraft:water_bucket|Flood", "mirror_beetle_basin|Mirrors up", "martian_ochre|Drain", "glass_fig|2 glass figs")
                .flow("reed_grain|Offer grain", "mirror_beetle_basin|Returned", "mirror_beetle_pod|New pod")
                .jump("space/mars", "pollen");
        g.step("bird", "canal_chicken_spawn_egg", "A four-second ebb",
                "Drain within nine blocks of an adult. Put grain away. Give it four seconds to peck and watch for a gold bead.", "start").at(0, 90)
                .flow("canal_sluice|Drain", "canal_chicken_spawn_egg|Peck", "minecraft:clock|4 seconds", "delta_egg|Collect");
        g.step("flock", "delta_egg", "Keep a flock",
                "Use an egg on solid ground to hatch it. Feed grain to chicks or a pair of adults. Wait a minute between ebbs.", "bird").at(-74, 155)
                .flow("delta_egg|Hatch", "reed_grain|Feed chick", "canal_chicken_spawn_egg|Adult");
        g.step("tart", "sunwheel_tart", "Bake a Sunwheel Tart",
                "Save a pair of Glass Figs and a canal egg. Combine with grain in any order. Sneak to serve.", "bird").at(77, 155)
                .grid("Sunwheel Tart", "ff.", "eg.", "...").stock()
                .key('f', "glass_fig|Glass fig").key('g', "reed_grain|Grain")
                .key('e', "delta_egg|Egg");
        g.step("date", "wind_date", "A palm on the bank",
                "Plant on Ochre or Saltstone by a wet channel. Leave two blocks above. Grow at light 9+, then drain to pick.", "start").at(-76, -79)
                .flow("minecraft:water_bucket|Flood", "wind_date|Palm", "martian_ochre|Drain", "wind_date|3 dates");
        g.step("serve", "glazier_date_mat", "Set out date squares",
                "Combine the harvest in any order. Place the mat. Take a square with an empty hand.", "date").at(-154, -79)
                .grid("Date squares", "dd.", "gf.", "...").stock()
                .key('d', "wind_date|Wind date").key('g', "reed_grain|Grain")
                .key('f', "helix_fig|Fig");
    }

    private static void belt(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_belt", "Spaceflight", "Belt glasshouse", "tether_root");
        g.step("start", "drift_harbor_chart", "Find a garden in orbit",
                "Pack extra air and fuel. Follow amber lamps from the Belt landing. Buy a harbor chart from the crab salvager.").at(0, 0)
                .flow("eva_full_cylinder|Air", "orbital_fuel|Fuel", "wayfarer_lander|The Belt")
                .flow("amber_mooring_lamp|Follow", "drift_harbor_chart|Chart", "tether_root|Glasshouse")
                .jump("space/belt", "belt");
        g.step("quay", "drift_brine_ice", "Fund the first trip",
                "Trade Brine Ice to the crab salvager for grazer molts. Spend the first pair on a chart to the glasshouse.", "start").at(0, -79)
                .flow("drift_brine_ice|8 brine ice", "grazer_molt|2 molts", "drift_harbor_chart|1 chart")
                .flow("grazer_molt|1 molt", "tether_root|4 roots")
                .flow("eva_air_cylinder|Empty", "grazer_molt|1 molt", "eva_full_cylinder|Full");
        g.step("root", "tether_root", "A garden on the ceiling",
                "Look under Brine Ice and Ice-Seamed Breccia. Pull ripe pink roots by hand for three Tether Roots.", "start").at(-81, 0)
                .scene("Root slings hang under the ice", "hhh")
                .tier("bsb")
                .key('h', "hanging_root_sling|Sling").key('b', "drift_brine_ice|Brine ice")
                .key('s', "ice_seamed_breccia|Ice seam");
        g.step("grazer", "stone_grazer_spawn_egg", "Look for a loose scale",
                "Find a pale plate on an adult stone grazer. Use an empty hand for two molts. Feed a root to grow new plates.", "root").at(-155, -70)
                .flow("stone_grazer_spawn_egg|Loose plate", "grazer_molt|2 molts")
                .flow("tether_root|Feed", "minecraft:clock|2 minutes", "stone_grazer_spawn_egg|New plate");
        g.step("sling", "hanging_root_sling", "Hang another row",
                "Use one molt and two Tether Roots. Anchor the sling directly under ice-seamed rock or brine ice.", "grazer").at(-227, -70)
                .grid("Root sling", "s.s", "rmr", "...").stock()
                .key('s', "minecraft:string|String").key('r', "tether_root|Root")
                .key('m', "grazer_molt|Molt");
        g.step("pasty", "drift_root_pasty", "Bake a pasty",
                "Bring wheat from home. Mix in two roots. Save the third root for feeding an animal.", "root").at(-161, 0)
                .grid("Root pasty", "rr.", ".w.", "...").stock()
                .key('r', "tether_root|Root").key('w', "minecraft:wheat|Wheat");
        g.step("hare", "grip_hare_spawn_egg", "Brush the pale tuft",
                "Look near the windlasses east of the glasshouse. Brush adults when the tuft appears. Breed a pair with roots.", "root").at(-81, 85)
                .flow("tether_windlass|East ledge", "minecraft:brush|Brush", "grip_down|Grip Down", "minecraft:clock|5 min regrow")
                .jump("space/belt", "grip_hares");
        g.step("kit", "grip_nest", "Travel with a kit",
                "Use a Grip Nest on a young hare. Sneak and use the occupied nest on solid ground to release it.", "hare").at(-161, 140)
                .flow("grip_hare_spawn_egg|Young hare", "grip_nest|Pack", "drift_breccia|Release");
        g.step("ladder", "gripfelt_ladder", "Lower a ladder",
                "Craft eight rungs. Use another Gripfelt Ladder on a hanging length to extend it down.", "hare").at(-161, 70)
                .grid("Eight Gripfelt Ladders", "d.d", "rrr", "d.d").stock()
                .key('d', "grip_down|Down").key('r', "tether_root|Root");
        g.step("bed", "mica_fan_bed", "Two beds for one spore",
                "Place both beds on Brine Ice or Ice-Seamed Breccia. Plant a Mica Fan in one. Leave its neighbor bare.", "start").at(77, 0)
                .grid("Two Mica Fan Beds", "...", "bsb", "...").stock()
                .key('b', "drift_breccia|Breccia").key('s', "ice_seamed_breccia|Ice seam");
        g.step("bee", "burrowbee_spawn_egg", "Keep a ripe fan nearby",
                "Burrowbees carry spores from ripe fans into bare beds. Tether Roots help a pair breed.", "bed").at(152, 0)
                .scene("One source and two empty beds", "iii")
                .tier("bfb")
                .key('i', "drift_brine_ice|Brine ice").key('b', "mica_fan_bed|Bare bed")
                .key('f', "mica_fan|Ripe fan")
                .flow("mica_fan|Spores", "burrowbee_spawn_egg|Carrier", "mica_fan_bed|Empty bed");
        g.step("fan", "mica_fan", "Trade at the quay",
                "Pick full fans by hand for two each. Trade six fans for two grazer molts at the quay.", "bee").at(222, -59)
                .flow("mica_fan|6 fans", "amber_mooring_lamp|Quay", "grazer_molt|2 molts");
        g.step("griddle", "mica_fan_griddle", "Breakfast in orbit",
                "Mix a full harvest of fans with a root and a molt. One ripe sling leaves two spare roots for the animals.", "bee").at(222, 59)
                .grid("Mica Fan Griddle", "ff.", "rm.", "...").stock()
                .key('f', "mica_fan|Fan").key('r', "tether_root|Root")
                .key('m', "grazer_molt|Molt");
    }

    private static void venus(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "front_venus", "Spaceflight", "Venus nurseries", "perfume_orchid_basket");
        g.step("start", "marigold_lift_silk", "Follow the balloon",
                "Select Venus. Land on the fan at the bow and walk beneath the marigold balloon. Two paths lead to flowers.").at(0, 0)
                .flow("eva_helmet|Sealed suit", "eva_full_cylinder|Air", "orbital_fuel|Return fuel")
                .flow("marigold_lift_silk|Balloon", "orchid_perfumer_counter|Market", "perfume_orchid_basket|Nurseries")
                .jump("space/venus", "orchid_flotilla");
        g.step("pick", "orchid_nectar", "Harvest the heavy bells",
                "Use an empty hand on a full basket. Save nectar for animals and pollen for the next bloom.", "start").at(-76, 0)
                .flow("perfume_orchid_basket|Heavy bells", "orchid_nectar|2 nectar", "lantern_pollen|1 pollen");
        g.step("roof", "orchid_greenhouse_glass", "Put a roof over the mist",
                "Give baskets light 7+ overhead. Below Y96 on Venus, use greenhouse glass or a pane within eight blocks above.", "pick").at(-151, 0)
                .scene("Keep air below the glass", "bbb")
                .tier("...")
                .tier("...")
                .tier("ggg")
                .key('b', "perfume_orchid_basket|Baskets").key('g', "orchid_greenhouse_glass|Glass");
        g.step("dye", "minecraft:orange_dye", "Set two flower colors",
                "Dye new shoots before they open. Grow both colors so Lantern Moths can carry pollen between them.", "roof").at(-228, -59)
                .flow("minecraft:orange_dye|Orange", "perfume_orchid_basket|New shoot")
                .flow("minecraft:pink_dye|Pink", "perfume_orchid_basket|New shoot");
        g.step("dust", "lantern_pollen", "Pollinate by hand",
                "Wait for a flower to open. Apply Lantern Pollen and keep the basket in good light until the bells hang low.", "roof").at(-228, 59)
                .flow("perfume_orchid_basket|Open bloom", "lantern_pollen|Dust", "minecraft:clock|Ripen", "orchid_nectar|Pick");
        g.step("moth", "lantern_moth_spawn_egg", "A moth for the garden",
                "Sneak-feed nectar to set a home garden. The moth carries pollen to the other color. Feed nectar to breed.", "pick").at(-76, -89)
                .flow("minecraft:orange_dye|Orange bloom", "lantern_moth_spawn_egg|Moth", "minecraft:pink_dye|Pink bloom")
                .flow("orchid_nectar|8 nectar", "orchid_perfumer_counter|Trade", "lantern_moth_spawn_egg|Moth");
        g.step("shop", "orchid_perfumer_counter", "Stock your greenhouse",
                "Take a harvest to the moth at the market counter. Choose starters or shelter for the next garden.", "pick").at(-76, 92)
                .flow("orchid_nectar|3 nectar", "perfume_orchid_basket|1 basket")
                .flow("orchid_nectar|2 nectar", "orchid_greenhouse_pane|6 panes")
                .flow("lantern_pollen|2 pollen", "orchid_greenhouse_glass|4 glass");
        g.step("air", "eva_full_cylinder", "Refill before you leave",
                "Keep an empty cylinder and a nectar bell for the moth. A dozen pollen also buys fuel.", "shop").at(-151, 150)
                .flow("eva_air_cylinder|Empty", "orchid_nectar|1 nectar", "eva_full_cylinder|Full")
                .flow("lantern_pollen|12 pollen", "orbital_fuel|1 fuel");
        g.step("sheep", "balloon_sheep_spawn_egg", "Visit the lower pen",
                "Cross the lower nursery gangplank and go through the fleece gate. Use shears on an adult balloon sheep.", "start").at(76, 0)
                .flow("cloudwillow_deck|Gangplank", "balloon_sheep_spawn_egg|Adult", "minecraft:shears|Shear", "buoyant_fleece|2 or 3 tufts");
        g.step("grow", "buoyant_fleece", "Grow another coat",
                "Feed one Nectar Bell to a shorn adult. Give the coat two minutes to grow back.", "sheep").at(148, -66)
                .flow("orchid_nectar|Feed", "balloon_sheep_spawn_egg|Shorn", "minecraft:clock|2 minutes", "buoyant_fleece|Ready");
        g.step("land", "floating_fleece_cushion", "Soften a landing",
                "Trade two nectar bells for four wicker at the counter. Put two tufts above two wicker to sew a cushion.", "sheep").at(148, 66)
                .grid("Floating fleece cushion", "ff.", "ww.", "...").stock()
                .key('f', "buoyant_fleece|Fleece").key('w', "cloudwillow_wicker|Wicker");
        g.step("burner", "balloon_burner", "Buy a burner",
                "Reserve one extra pollen for the balloon. Buy the burner and charcoal from the same counter.", "start").at(0, -90)
                .flow("lantern_pollen|4 pollen", "balloon_burner|Burner")
                .flow("orchid_nectar|2 nectar", "minecraft:charcoal|4 charcoal");
        g.step("weave", "orchid_trade_balloon", "Weave a trade balloon",
                "Set up on the lower nursery freight quay. Bring charcoal and keep a sealed suit on.", "grow", "burner").at(75, -152)
                .grid("Orchid trade balloon", "fpf", "fbf", "www").stock()
                .key('f', "buoyant_fleece|Fleece").key('p', "lantern_pollen|Pollen")
                .key('b', "balloon_burner|Burner").key('w', "cloudwillow_wicker|Wicker");
        g.step("wind", "cloudwillow_wicker", "Ride the trade winds",
                "Hold jump for heat and back to vent. Read your height from the basket. The next port is about 224 blocks away.", "weave").at(164, -152)
                .plan("Wind direction by basket height", "..n..", ".....", "w.b.e", ".....", "..s..")
                .key('n', "minecraft:compass|N 173 to 181").key('w', "minecraft:compass|W 155 to 166")
                .key('e', "minecraft:compass|E below 149").key('s', "minecraft:compass|S above 187")
                .key('b', "orchid_trade_balloon|Basket")
                .jump("space/venus", "trade_winds");
    }
}
