package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.menagerie.PocketPets;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

/** Farm plans and short field demonstrations. The arrows suggest a workflow, never a research gate. */
final class HomesteadGuides {
    private HomesteadGuides() {}

    static void add(GuideAtlas atlas) {
        crops(atlas);
        orchard(atlas);
        bees(atlas);
        ranch(atlas);
        kitchen(atlas);
        pantry(atlas);
        horses(atlas);
        pets(atlas);
        pocket(atlas);
        companions(atlas);
        jobs(atlas);
        routes(atlas);
    }

    private static void crops(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_crops", "Farming", "Field crops", "corn");
        g.step("start", "wild_corn", "Your first patch",
                "Break wild plants for seeds. Shears lift the whole plant instead.").at(0, 0)
                .flow("wild_cabbage|Wild cabbage", "cabbage_seeds|Sow", "cabbage|Harvest")
                .flow("wild_corn|Wild corn", "corn_kernels|Sow", "corn|Pick")
                .flow("wild_tomato|Wild tomato", "tomato_seeds|Seeds", "trellis|Climb", "tomato|Pick");
        g.step("trellis", "trellis", "Room to climb",
                "Stack two trellises on farmland. Use tomato seeds on the lower one. Pick the fruit while red.", "start").at(64, -62)
                .scene("Two supports per vine", "fff", "www")
                .tier("ttt", "...")
                .tier("ttt", "...")
                .key('f', "minecraft:farmland|Tilled row").key('w', "minecraft:water_bucket|Water")
                .key('t', "trellis|Trellis")
                .flow("tomato_seeds|Plant", "tomato|Pick now", "rotten_tomato|Too late");
        g.step("tall", "corn", "A tall cornfield",
                "Leave three blocks clear above the furrow. Pick ripe ears and leave the stalks for another crop.", "trellis").at(128, -62)
                .flow("corn_kernels|Plant", "minecraft:bone_meal|Speed growth", "corn|2–3 ears", "corn|Regrow");
        g.step("paddy", "wild_rice", "Flood a rice paddy",
                "Break wild rice in rivers or swamps. Plant the grains in shallow, still water with air above.", "start").at(-64, -62)
                .scene("One layer of water over mud", "mmm", "mmm", "mmm")
                .tier("www", "www", "www")
                .key('m', "minecraft:mud|Mud").key('w', "minecraft:water_bucket|Still water")
                .flow("wild_rice|Wild rice", "rice|Plant", "rice_panicle|Pick 2–3", "rice|Thresh");
        g.step("berries", "cranberries", "A bog beside the rice",
                "Use cranberries in the same shallows. Leave the top open to light. Pick the ripe bushes to keep them.", "paddy").at(-128, -62)
                .flow("minecraft:mud|Bog soil", "minecraft:water_bucket|One deep", "cranberries|Plant", "cranberries|Pick 2–3");
        g.step("sow", "seed_pouch", "Sow nine squares",
                "Mix wool colours to avoid making a sheet. Use in air to gather seeds, then aim at the centre. Sneak-use in air to empty.", "start").at(0, 67)
                .grid("Craft a seed pouch", ".s.", "w.w", ".b.").stock()
                .key('s', "minecraft:string|String").key('w', "minecraft:white_wool|White wool").key('b', "minecraft:brown_wool|Brown wool")
                .flow("minecraft:wheat_seeds|Carry seeds", "seed_pouch|Gather", "minecraft:farmland|Sow 3 × 3");
        g.step("pour", "watering_can", "A can in each field",
                "Fill at a water source. Each pour wets a 3 × 3 patch of ordinary farmland and can boost growth.", "sow").at(-67, 67)
                .grid("Craft a watering can", "t..", "tbt", ".t.").stock()
                .key('t', "tin_ingot|Tin").key('b', "minecraft:bucket|Bucket")
                .flow("minecraft:water_bucket|Source", "watering_can|16 pours", "minecraft:farmland|Wet 3 × 3");
        g.step("spray", "sprinkler", "Let the sprinkler work",
                "Set at crop height. It sprays four blocks each way every five seconds. Fertilizer covers the inner 5 × 5.", "pour").at(-134, 67)
                .flow("minecraft:water_bucket|Up to 4", "sprinkler|50 mB", "minecraft:wheat|9 × 9")
                .flow("fertilizer|Optional", "sprinkler|6 sprays", "cotton|5 × 5");
        g.step("soil", "organic_compost", "Make rich soil",
                "Place the compost against water. Once rich, hoe the top for faster crops.", "start").at(-76, 0)
                .grid("Mix in any order", "sss", "sdd", "bbr").stock()
                .key('s', "straw|Straw").key('d', "minecraft:rotten_flesh|Flesh")
                .key('b', "minecraft:bone_meal|Bone meal").key('r', "minecraft:dirt|Dirt")
                .flow("organic_compost|Set down", "minecraft:water_bucket|Beside water", "rich_soil|Wait", "minecraft:iron_hoe|Till");
        g.step("ward", "scarecrow", "Keep crows out",
                "Dress a scarecrow to widen its guard radius. The crops can be up to six blocks above or below it.", "start").at(72, 0)
                .flow("scarecrow|4 blocks", "minecraft:pumpkin|8 blocks", "minecraft:jack_o_lantern|12 blocks");
        g.step("harvest", "flint_sickle", "One swing at harvest",
                "Use a sickle on a crop. It picks ripe neighbours and replants single crops from their drops.", "sow", "ward").at(68, 67)
                .grid("Craft a flint sickle", ".f.", "..f", "sf.").stock()
                .key('f', "minecraft:flint|Flint").key('s', "minecraft:stick|Stick")
                .flow("flint_sickle|3 × 3", "bronze_sickle|5 × 5", "steel_sickle|7 × 7");
        g.step("pot", "cooking_pot", "From field to pot",
                "Bring the day's harvest into the kitchen. Start with a hot stove and a cooking pot.", "harvest").at(136, 67)
                .flow("cabbage|Harvest", "cooking_pot|Kitchen")
                .jump("farm_kitchen", "start");
    }

    private static void orchard(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_orchard", "Farming", "Orchard & cider", "cider_press");
        g.step("start", "pear_seeds", "A fruit tree from a single fruit",
                "Craft a fruit into its seed and plant on grass or dirt. The first fruit can start your next row.").at(-120, 0)
                .flow("pear|Pear", "pear_seeds|Seeds", "minecraft:grass_block|Plant", "pear_leaves|Tree")
                .flow("peach|Peach", "peach_pit|Pit", "minecraft:dirt|Plant", "peach_leaves|Tree")
                .flow("banana|Banana", "banana_pup|Pup", "minecraft:dirt|Plant", "banana_leaves|Tree");
        g.step("pick", "apple_leaves", "Why is my tree bare?",
                "Keep air below naturally grown leaves. Placed leaves never fruit. Pick ripe fruit and let it grow again.", "start").at(-56, 0)
                .scene("Leave room under the crown", "...", ".l.", "...")
                .tier("...", ".l.", "...")
                .tier("aaa", "ala", "aaa")
                .tier("...", ".a.", "...")
                .key('l', "minecraft:oak_log|Trunk").key('a', "apple_leaves|Open below")
                .flow("apple_leaves|Blossoms", "minecraft:apple|Pick 1–3", "apple_leaves|Next bloom");
        g.step("ladder", "orchard_ladder", "Reach high branches",
                "Stand the orchard ladder beside the tree. Clear a space one block wide, two deep and three high.", "pick").at(-56, -62)
                .grid("Craft a freestanding ladder", "s.s", "sps", "s.s").stock()
                .key('s', "minecraft:stick|Stick").key('p', "minecraft:oak_planks|Planks")
                .flow("orchard_ladder|Climb", "pear_leaves|Pick", "pear|1–3 pears");
        g.step("bag", "picking_bag", "A wall by the orchard",
                "Hang a bag on a solid wall. Add apples or pears by hand. Click empty-handed to take fruit back.", "ladder").at(8, -62)
                .grid("Craft a picking bag", "sis", "w.w", ".w.").stock()
                .key('s', "minecraft:string|String").key('i', "minecraft:iron_nugget|Nugget")
                .key('w', "minecraft:white_wool|Wool")
                .flow("minecraft:apple|Apples", "picking_bag|16 fruit");
        g.step("bin", "apple_bin", "Make room for a bumper crop",
                "Set a 2 × 2 bin beside the press. Add a handful at a time. Use an empty hand to withdraw a stack.", "pick").at(8, 0)
                .grid("Craft a bulk bin", "s.s", "s.s", "ppp").stock()
                .key('s', "minecraft:oak_slab|Slab").key('p', "minecraft:oak_planks|Planks")
                .flow("picking_bag|16 fruit", "orchard_handcart|128 fruit", "apple_bin|256 fruit");
        g.step("press", "cider_press", "Turn the crank, then the screw",
                "Load up to eight apples or pears. Use an empty hand once per fruit to grind, then four times to press.", "bin").at(72, 0)
                .grid("Craft a cider press", "pip", "pgp", "sss").stock()
                .key('p', "minecraft:oak_planks|Planks").key('i', "minecraft:iron_ingot|Iron")
                .key('g', "minecraft:grindstone|Grindstone").key('s', "minecraft:oak_slab|Slab")
                .flow("minecraft:apple|Load one", "cider_press|Grind + 4", "minecraft:glass_bottle|Draw", "sweet_cider|Sweet cider");
        g.step("seeds", "apple_pomace", "Grow an apple orchard",
                "The last press drops pomace. Craft it into apple seeds. Plant them on dirt to close the loop.", "press").at(136, -62)
                .flow("cider_press|Last turn", "apple_pomace|Pomace", "apple_seeds|Craft", "minecraft:apple|New crop");
        g.step("barrel", "cider_barrel", "A little patience",
                "Pour in up to 16 sweet ciders. Topping up resets the clock. Draw with a bottle at the stage you want.", "press").at(136, 0)
                .grid("Craft a cider barrel", ".g.", "nbn", "s.s").stock()
                .key('g', "minecraft:gold_nugget|Gold nugget").key('n', "minecraft:iron_nugget|Iron nugget")
                .key('b', "minecraft:barrel|Barrel").key('s', "minecraft:stick|Stick")
                .flow("sweet_cider|Fill", "sparkling_cider|Day 1", "aged_cider|Day 3");
        g.step("citrus", "lemonade", "Juice for the trip home",
                "Turn spare citrus into drinks at a crafting grid. Bring an empty glass bottle for each batch.", "start").at(-56, 62)
                .flow("minecraft:glass_bottle|Bottle", "lemon|1 lemon", "minecraft:sugar|2 sugar", "lemonade|Lemonade")
                .flow("minecraft:glass_bottle|Bottle", "orange|2 oranges", "orange_juice|Orange juice");
        g.step("pantry", "peach_preserves", "Save the harvest",
                "For longer projects, follow the orchard fruit into jars of preserves.", "citrus").at(8, 62)
                .flow("peach|Pick", "peach_preserves|Preserves")
                .jump("farm_pantry", "start");
    }

    private static void bees(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_bees", "Farming", "Hives & candles", "minecraft:beehive");
        g.step("start", "minecraft:beehive", "Smoke below the hive",
                "Wait for a full hive. Keep the campfire lit with a clear smoke path. Leave a safe tile beside the hive.").at(-100, 0)
                .scene("A working hive in section", "ggg", "gcg", "...")
                .tier("f.f", "...", "...")
                .tier("...", ".h.", "...")
                .key('g', "minecraft:grass_block|Ground").key('c', "minecraft:campfire|Lit fire")
                .key('h', "minecraft:beehive|Full hive").key('f', "minecraft:poppy|Flowers")
                .flow("minecraft:bee_nest|Level 5", "minecraft:campfire|Smoke", "minecraft:shears|Shear", "minecraft:honeycomb|3 combs");
        g.step("bottle", "minecraft:honey_bottle", "Bottle the honey",
                "Use an empty glass bottle on the smoked hive. Combine the honey with wheat for four cookies.", "start").at(-100, -67)
                .flow("minecraft:glass_bottle|Bottle", "minecraft:beehive|Full hive", "minecraft:honey_bottle|Honey")
                .flow("minecraft:honey_bottle|1 bottle", "minecraft:wheat|2 wheat", "honey_cookie|4 cookies");
        g.step("worker", "peepo_companion:beekeeper_uniform", "A beekeeper on the rounds",
                "Assign the hive. Filter for honey and supply bottles, or select honeycomb and equip shears. Both need smoke.", "start").at(-166, 0)
                .flow("minecraft:glass_bottle|Supply", "peepo_companion:companion_planner|Honey", "minecraft:honey_bottle|Output")
                .flow("minecraft:shears|Tool slot", "peepo_companion:companion_planner|Honeycomb", "minecraft:honeycomb|Output")
                .jump("farm_jobs", "hive");
        g.step("wax", "wax_melting_pot", "Melt beeswax",
                "Set the pot on a lit campfire. Each honeycomb takes five seconds to melt. Use an empty hand to check.", "start").at(-38, 0)
                .grid("Hammer out a wax pot", "c.c", "c.c", "ccc").stock()
                .key('c', "minecraft:copper_ingot|Copper")
                .flow("minecraft:campfire|Lit below", "wax_melting_pot|On top", "minecraft:honeycomb|Add comb");
        g.step("wick", "aura_candle", "Dip a wick",
                "Stir scent into molten wax, then use string. Wait two seconds between dips or the new layer slips off.", "wax").at(25, 0)
                .scene("Pot over heat", "...", ".f.", "...")
                .tier("...", ".p.", "...")
                .key('f', "minecraft:campfire|Heat").key('p', "wax_melting_pot|Wax pot")
                .flow("minecraft:honeycomb|Melt", "minecraft:bone_meal|Harvest", "minecraft:string|Dip", "aura_candle|Cool");
        g.step("mix", "minecraft:sugar", "Scent pairings",
                "Choose at most two scents. A third scent leaves the candle with light alone.", "wick").at(25, -67)
                .flow("minecraft:sugar|Speed", "minecraft:rabbit_foot|Jump boost", "aura_candle|Travel")
                .flow("minecraft:golden_carrot|Night vision", "minecraft:amethyst_shard|Haste", "aura_candle|Caves")
                .flow("minecraft:bone_meal|Crop growth", "aura_candle|Garden");
        g.step("light", "minecraft:flint_and_steel", "Light the garden",
                "Light a placed candle with flint and steel. Dip up to four layers for wider reach. Snuff with an empty hand.", "wick").at(90, 0)
                .flow("aura_candle|1 layer · 5", "aura_candle|2 · 8", "aura_candle|3 · 12", "aura_candle|4 · 16")
                .flow("minecraft:flint_and_steel|Light", "aura_candle|Harvest", "minecraft:wheat|More growth");
        g.step("silver", "silverbee_hollow", "Meet the Moon's silverbees",
                "Look near the Milkglass lift for hollow trunks. Leave the hive entrance and air over the clover bed open.", "start").at(-38, 70)
                .scene("Flowering clover within six blocks", "h....b", "......", "....l.")
                .key('h', "silverbee_hollow|Hollow").key('b', "silver_clover_bed|Clover bed")
                .key('l', "minecraft:lantern|Light")
                .flow("silver_clover|Flower", "silverbee_hollow|3 returns", "silver_comb|Take 2")
                .jump("space/orchard", "silverbees");
        g.step("hive", "silverbee_hive", "Start a second colony",
                "Use a full hive empty-handed to take two silver combs. Build another hive and keep the second comb.", "silver").at(25, 70)
                .grid("A hive from pear planks", "ppp", ".c.", "ppp").stock()
                .key('p', "milkglass_pear_planks|Pear planks").key('c', "silver_comb|Silver comb")
                .flow("silverbee_hive|New hive", "silver_clover_bed|Grow nearby", "moon_pear|Pears ripen");
        g.step("toast", "honey_pear_toast", "Breakfast on the Moon",
                "Craft the four ingredients together. One silver comb tops two slices of honey pear toast.", "hive").at(90, 70)
                .grid("Mix in any order", "cp.", "hb.", "...").stock()
                .key('c', "milkglass_cloud_cheese|Cloud cheese").key('p', "moon_pear|Moon pear")
                .key('h', "silver_comb|Silver comb").key('b', "minecraft:bread|Bread")
                .flow("silver_comb|1 comb", "honey_pear_toast|2 slices");
    }

    private static void ranch(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_ranch", "Farming", "Barnyard", "feed_trough");
        g.step("start", "minecraft:oak_fence_gate", "Make a yard",
                "Build a small pen and leave the gate clear. Bring a transport crate or lead the herd in by hand.").at(0, 0)
                .scene("Example pen with a gate", "fffff", "f...f", "f...f", "f...f", "ffgff")
                .key('f', "minecraft:oak_fence|Fence").key('g', "minecraft:oak_fence_gate|Gate")
                .flow("minecraft:wheat|Lure cattle", "minecraft:oak_fence_gate|Walk in", "minecraft:oak_fence_gate|Close gate");
        g.step("crate", "peepo_companion:mob_transport_crate", "A four-seat ride",
                "Use the crate on calm, friendly animals. Use on the ground to release one or sneak-use to pick a passenger.", "start").at(-65, 0)
                .grid("Mob transport crate", "sls", "p.p", "ppp").stock()
                .key('s', "minecraft:stick|Stick").key('l', "minecraft:lead|Lead")
                .key('p', "minecraft:oak_planks|Planks");
        g.step("iron", "peepo_companion:iron_mob_transport_crate", "Move eight at a time",
                "You can upgrade a full crate. The passengers and names stay with it.", "crate").at(-130, 0)
                .grid("Iron transport crate", "iii", "ici", "iii").stock()
                .key('i', "minecraft:iron_ingot|Iron").key('c', "peepo_companion:mob_transport_crate|Crate");
        g.step("trough", "feed_trough", "Stock the stable",
                "Leave two blocks side by side. The trough stores up to 128 horse feed items for you to fetch later.", "start").at(-68, -67)
                .grid("Feed trough", "p.p", "ppp", "s.s").stock()
                .key('p', "minecraft:oak_planks|Planks").key('s', "minecraft:stick|Stick")
                .flow("minecraft:apple|Horse feed", "feed_trough|Store", "minecraft:apple|Take out")
                .jump("farm_horses", "start");
        g.step("hens", "corn_kernels", "Find a flock",
                "Look for turkeys by day in woods and meadows. Lure and breed them with corn kernels or wheat seeds.", "start").at(0, -94)
                .flow("corn_kernels|Lure", "turkey_statuette|Turkey", "minecraft:wheat_seeds|Breed")
                .flow("turkey_statuette|Hen", "minecraft:clock|5–10 min", "minecraft:egg|Egg");
        g.step("roast", "roast_turkey", "Carve six portions",
                "Place the roast to share. Hungry players can eat a serving or cut a slice to carry away.", "hens").at(72, -68)
                .flow("raw_turkey|Raw turkey", "minecraft:furnace|Roast", "roast_turkey|Set down")
                .flow("carving_knife|Carve", "turkey_slice|6 slices", "minecraft:bone|Last piece")
                .jump("farm_kitchen", "start");
        g.step("milk", "milk_bottle", "Bottle a bucket",
                "Milk a cow. Craft the bucket of milk with four empty bottles for smaller portions.", "start").at(72, 0)
                .flow("minecraft:bucket|Milk a cow", "minecraft:milk_bucket|Full bucket", "minecraft:glass_bottle|4 bottles", "milk_bottle|4 portions");
        g.step("churn", "butter_churn", "Churn your own butter",
                "Use a bucket of milk on the churn. Work it eight times with an empty hand.", "milk").at(144, 0)
                .grid("Butter churn", ".s.", "pnp", "ppp").stock()
                .key('s', "minecraft:stick|Stick").key('p', "minecraft:oak_planks|Planks")
                .key('n', "minecraft:iron_nugget|Iron nugget")
                .flow("minecraft:milk_bucket|Pour", "butter_churn|8 strokes", "butter|2 butter");
        g.step("roost", "bat_house", "Rent out the rafters",
                "Hang a bat house on a wall for up to four bats. Each bat that comes home at dawn leaves guano.", "start").at(-68, 68)
                .grid("Bat house", "ppp", "psp", "p.p").stock()
                .key('p', "minecraft:oak_planks|Planks").key('s', "minecraft:stick|Stick")
                .flow("bat_house|Roost", "minecraft:clock|Dawn", "bat_guano|Collect");
        g.step("guano", "bat_guano", "Feed nine plants at once",
                "Collect guano with an empty hand. Use it in the middle of a bed to reach all nine spaces.", "roost").at(-133, 68)
                .scene("Aim for the center", "www", "wgw", "www")
                .key('w', "minecraft:wheat|Crops").key('g', "bat_guano|Use here")
                .jump("farm_crops", "start");
        g.step("rancher", "peepo_companion:ranch_hand_uniform", "Hire a hand",
                "Mark a pen in the planner and choose what to collect. A worker can bring back eggs, wool or milk.", "start").at(68, 68)
                .flow("peepo_companion:companion_planner|Mark pen", "minecraft:shears|Shear", "minecraft:chest|Wool")
                .flow("peepo_companion:companion_planner|Mark pen", "minecraft:bucket|Milk", "minecraft:chest|Full buckets")
                .jump("farm_jobs", "pen");
    }

    private static void kitchen(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_kitchen", "Farming", "Farmhouse kitchen", "cooking_pot");
        g.step("start", "cooking_pot", "Get a pot bubbling",
                "Place the pot directly above a lit campfire or stove. Add ingredients in any order. Heat must stay on.").at(0, 0)
                .scene("Two ways to cook", "f.s")
                .tier("p.p")
                .key('f', "minecraft:campfire|Campfire").key('s', "kitchen_stove|Lit stove")
                .key('p', "cooking_pot|Pot")
                .flow("minecraft:stick|2 sticks", "minecraft:iron_ingot|5 iron", "cooking_pot|Pot");
        g.step("pot", "cooking_pot", "Craft a cooking pot",
                "A pot takes six ingredients at a time. Keep its four output slots clear for food and returned containers.", "start").at(-80, -52)
                .grid("Cooking pot", "s.s", "i.i", "iii").stock()
                .key('s', "minecraft:stick|Stick").key('i', "minecraft:iron_ingot|Iron");
        g.step("soup", "tomato_soup", "Tomato soup",
                "The bowl goes in with the vegetables. Leave it over heat for 10 seconds.", "start").at(0, -88)
                .flow("minecraft:bowl|1 bowl", "tomato|2 tomatoes", "onion|1 onion", "tomato_soup|Soup")
                .jump("farm_crops", "trellis");
        g.step("tea", "mint_tea", "Mint tea",
                "Swap the bowl for an empty glass bottle for a mint drink. It takes 10 seconds.", "start").at(80, -52)
                .flow("minecraft:glass_bottle|1 bottle", "mint|2 mint", "minecraft:sugar|1 sugar", "mint_tea|Tea");
        g.step("rolls", "cabbage_rolls", "Dinner for two",
                "Use a whole cabbage and raw beef in the pot. This recipe takes 15 seconds and needs no bowl.", "soup").at(0, -151)
                .flow("cabbage|1 cabbage", "minecraft:beef|1 raw beef", "onion|1 onion", "garlic|1 garlic", "cabbage_rolls|2 rolls");
        g.step("stove", "kitchen_stove", "A six-place hob",
                "Light the stove and leave the top clear. Use up to six campfire foods on it. Put it out with a shovel.", "start").at(-80, 25)
                .grid("Kitchen stove", "iii", "bcb", "bbb").stock()
                .key('i', "minecraft:iron_ingot|Iron").key('b', "minecraft:brick|Brick")
                .key('c', "minecraft:campfire|Campfire")
                .flow("minecraft:flint_and_steel|Light", "minecraft:potato|Add on top", "minecraft:baked_potato|Baked");
        g.step("board", "cutting_board", "Knife work",
                "Set one item on the board, then use a kitchen or carving knife. Try these cuts.", "start").at(80, 25)
                .grid("Cutting board", "...", "s..", "ppp").stock()
                .key('p', "minecraft:oak_planks|Planks").key('s', "minecraft:stick|Stick")
                .flow("minecraft:porkchop|Pork", "carving_knife|Cut", "bacon|2 bacon")
                .flow("minecraft:bread|Loaf", "carving_knife|Slice", "household_bread_slice|6 slices");
        g.step("pan", "skillet", "Breakfast in one pan",
                "Set the pan on the lit stove. Fry up to 16 pieces of one food in order. Empty hand takes the whole batch.", "stove", "board").at(0, 84)
                .grid("Skillet", "...", "iii", ".s.").stock()
                .key('i', "minecraft:iron_ingot|Iron").key('s', "minecraft:stick|Stick")
                .flow("bacon|Raw bacon", "skillet|Fry", "cooked_bacon|Collect");
        g.step("sandwich", "household_cheese_sandwich", "Stack a sandwich",
                "Craft cheese with sea salt and milk. Save a slice of cheese for your next sandwich.", "board").at(150, 25)
                .flow("household_sea_salt|Sea salt", "minecraft:milk_bucket|1 bucket", "household_cheese|2 cheese")
                .flow("household_bread_slice|1 slice", "household_cheese|1 cheese", "household_bread_slice|1 slice", "household_cheese_sandwich|Sandwich");
        g.step("press", "milkglass_press", "Close the blue press",
                "Load a cheese sandwich. Close the lid empty-handed. Use again when ready to take your toastie.", "sandwich").at(150, 94)
                .grid("Sandwich press", "tbt", "ini", ".r.").stock()
                .key('t', "minecraft:jungle_slab|Jungle slab").key('b', "minecraft:blue_dye|Blue dye")
                .key('i', "minecraft:iron_ingot|Iron").key('n', "minecraft:iron_nugget|Iron nugget")
                .key('r', "minecraft:redstone|Redstone")
                .flow("household_cheese_sandwich|Load", "milkglass_press|Press", "household_cheese_toastie|Take");
        g.step("oven", "hearth_oven", "Brick hearth",
                "Stoke the oven with a log, charcoal or coal. Put in a raw pie, then take it out with an empty hand.", "stove").at(-150, 25)
                .grid("Hearth oven", "bbb", "b.b", "bfb").stock()
                .key('b', "minecraft:brick|Brick").key('f', "minecraft:furnace|Furnace")
                .flow("minecraft:coal|Feed fire", "raw_apple_pie|Load", "hearth_oven|Bake", "apple_pie|Remove");
        g.step("pie", "apple_pie", "Catch it before it burns",
                "Make two portions of dough and fill one. A comparator reads 15 when the pie is ready and 1 if it burns.", "oven").at(-150, 94)
                .flow("minecraft:wheat|2 wheat", "minecraft:egg|1 egg", "pastry_dough|2 dough")
                .flow("pastry_dough|1 dough", "minecraft:apple|2 apples", "minecraft:sugar|1 sugar", "raw_apple_pie|Raw pie")
                .flow("hearth_oven|Baking", "minecraft:comparator|Signal 15", "apple_pie|Take now");
        g.step("jars", "mason_jar", "Put up your harvest",
                "For fruit preserves, cook with an empty mason jar. Move the full jar to a boiling canning kettle.", "tea").at(154, -52)
                .flow("mason_jar|Fill in pot", "peach_preserves|Fresh", "canning_kettle|Seal", "pantry_shelf|Store")
                .jump("farm_pantry", "start");
    }

    private static void pantry(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_pantry", "Farming", "Pickles & preserves", "peach_preserves");
        g.step("start", "mason_jar", "Two pots, two jobs",
                "Cook fruit into jars in the cooking pot. Seal them in a separate canning kettle before they spoil.").at(0, 0)
                .scene("A preserving bench", "fpf")
                .tier("c.k")
                .key('f', "minecraft:campfire|Lit fire").key('c', "cooking_pot|Cook")
                .key('k', "canning_kettle|Seal").key('p', "minecraft:oak_planks|Counter")
                .flow("mason_jar|Empty", "cooking_pot|Fill", "canning_kettle|Seal", "pantry_shelf|Store");
        g.step("glass", "mason_jar", "Make three mason jars",
                "The glass forms the jar. An iron nugget makes the lid.", "start").at(-72, 0)
                .grid("Three mason jars", ".n.", "g.g", "ggg").stock()
                .key('n', "minecraft:iron_nugget|Iron nugget").key('g', "minecraft:glass|Glass");
        g.step("fruit", "pear_butter", "Two ways to save fruit",
                "Pick one row for the cooking pot. Heat for 15 seconds to fill a jar.", "glass").at(-140, -54)
                .flow("mason_jar|1 jar", "pear|4 pears", "minecraft:sugar|1 sugar", "pear_butter|Pear butter")
                .flow("mason_jar|1 jar", "peach|3 peaches", "minecraft:sugar|2 sugar", "peach_preserves|Peaches")
                .jump("farm_orchard", "start");
        g.step("pickles", "pickled_peppers", "From apples to pickles",
                "Save pomace from the press. Cook it with aged cider to get vinegar, then cook a second batch with peppers.", "glass").at(-140, 54)
                .flow("aged_cider|Aged cider", "apple_pomace|Pomace", "cooking_pot|10 seconds", "cider_vinegar|Vinegar")
                .flow("mason_jar|1 jar", "pepper|4 peppers", "cider_vinegar|1 vinegar", "cooking_pot|15 seconds", "pickled_peppers|Pickles")
                .jump("farm_orchard", "barrel");
        g.step("kettle", "canning_kettle", "Build a boiling bath",
                "Craft the kettle from these three items in any order. Place it over heat and add water with a bucket.", "start").at(72, 0)
                .flow("minecraft:cauldron|Cauldron", "minecraft:blue_dye|Blue dye", "minecraft:iron_bars|Iron bars", "canning_kettle|Kettle")
                .flow("minecraft:campfire|Light", "canning_kettle|Set on top", "minecraft:water_bucket|Fill");
        g.step("seal", "minecraft:water_bucket", "Seal up to four jars",
                "Use full, fresh jars on the kettle. Once boiling, each needs 20 seconds. Use an empty hand for sealed jars.", "kettle").at(140, 0)
                .flow("peach_preserves|Add jar", "canning_kettle|Boil", "minecraft:clock|20 seconds", "peach_preserves|Take sealed");
        g.step("shelf", "pantry_shelf", "Six places on the shelf",
                "Aim at a place on the shelf to store a jar. Use an empty hand to take it back. Sealed jars keep indefinitely.", "seal").at(140, -70)
                .grid("Pantry shelf", "sss", "p.p", "sss").stock()
                .key('p', "minecraft:oak_planks|Planks").key('s', "minecraft:oak_slab|Wood slab");
        g.step("eat", "strawberry_jam", "The lid comes off",
                "Fresh jars spoil after three game days. Sealing pauses spoilage. The first bite starts three new days.", "seal").at(140, 70)
                .flow("strawberry_jam|Sealed", "strawberry_jam|Open", "minecraft:clock|3 days")
                .flow("strawberry_jam|4 servings", "mason_jar|Jar returned");
        g.step("dry", "drying_rack", "Hang herbs and peppers",
                "Allow two blocks of height. Hang up to four items per hook on four hooks. Wait two minutes, then take by hand.", "start").at(0, 78)
                .grid("Drying rack", "sts", "s.s", "s.s").stock()
                .key('s', "minecraft:stick|Stick").key('t', "minecraft:string|String")
                .flow("basil|Basil", "drying_rack|Hang", "dried_herbs|Dried herbs")
                .flow("pepper|Pepper", "drying_rack|Hang", "dried_chili|Dried chili");
        g.step("grind", "quern", "Grind spices by hand",
                "Load up to 16 of one ingredient. Turn the stone twice per item with an empty hand. Sneak-use to unload.", "dry").at(0, 145)
                .grid("Quern", ".s.", "mmm", "p.p").stock()
                .key('s', "minecraft:stick|Stick").key('m', "minecraft:smooth_stone_slab|Smooth slab")
                .key('p', "minecraft:oak_planks|Planks")
                .flow("dried_chili|Dried chili", "quern|Turn twice", "paprika|Paprika")
                .flow("minecraft:wheat|Wheat", "quern|Turn twice", "flour|Flour");
    }

    private static void horses(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_horses", "Farming", "Horse trails", "stable_reins");
        g.step("start", "minecraft:saddle", "Pick a riding partner",
                "Look for wild horses in daylight. Mount an adult empty-handed until hearts appear, then fit a saddle.").at(0, 0)
                .flow("minecraft:grass_block|Find a herd", "stable_reins|Mount", "minecraft:saddle|Saddle", "minecraft:lead|Bring home");
        g.step("snow", "minecraft:snow_block", "Icelandic snow trails",
                "Search snowy or windswept ground. Icelandics walk on powder snow, resist freezing and step over higher ledges.", "start").at(-76, -60)
                .flow("minecraft:snow_block|Snowfield", "icelandic_horse_spawn_egg|Icelandic", "minecraft:powder_snow_bucket|Safe steps");
        g.step("range", "minecraft:acacia_sapling", "Mongolian endurance",
                "Search plains and savannas. After 15 seconds unhurt, a pure Mongolian regains 1 health every 10 seconds.", "start").at(-85, 0)
                .flow("minecraft:acacia_sapling|Savanna", "mongolian_horse_spawn_egg|Mongolian", "minecraft:clock|Stay calm", "minecraft:red_bed|Recover");
        g.step("road", "minecraft:cornflower", "Friesian express",
                "Check plains and flower fields. Pure Friesians get a 10% speed bonus on roads. Try any of these surfaces.", "start").at(-76, 60)
                .scene("Three rideable lanes", "ggggg", "ccccc", "bbbbb")
                .key('g', "minecraft:gravel|Gravel").key('c', "minecraft:cobblestone|Cobble")
                .key('b', "minecraft:stone_bricks|Stone brick")
                .flow("minecraft:cornflower|Flowers", "friesian_horse_spawn_egg|Friesian", "minecraft:gravel|Ride faster");
        g.step("shire", "minecraft:hay_block", "Shire freight",
                "Shires are rare on plains. A big, slow hauler with room for three rows of supplies.", "start").at(68, -52)
                .flow("minecraft:grass_block|Plains", "shire_horse_spawn_egg|Shire", "minecraft:chest|27 slots");
        g.step("giant", "minecraft:spruce_sapling", "Giant Finnhorse",
                "Search taigas for a lone giant or a pair. Leave a three-block gap and plenty of headroom for the rider.", "start").at(68, 52)
                .scene("Room for a giant", "f...f", "f...f", "f...f")
                .key('f', "minecraft:spruce_fence|Fence")
                .flow("minecraft:spruce_sapling|Taiga", "giant_finnhorse_spawn_egg|Finnhorse", "minecraft:chest|9 slots");
        g.step("bags", "minecraft:chest", "Fit saddlebags",
                "Use a chest on your adult Shire, Giant Finnhorse or saddled Pegasus. Sneak-use a stick to open.", "shire", "giant").at(145, 0)
                .flow("minecraft:chest|Fit pack", "minecraft:stick|Sneak-use", "stable_panniers|Open bags");
        g.step("wings", "minecraft:feather", "Find a Pegasus",
                "Try mountain meadows and cherry groves at Y 100 or higher. A Pegasus can wear a saddle but no armor.", "start").at(0, -96)
                .flow("minecraft:cherry_sapling|Y 100+", "pegasus_spawn_egg|Pegasus", "minecraft:saddle|Saddle", "minecraft:chest|9 slots");
        g.step("flight", "minecraft:elytra", "A longer press for takeoff",
                "Default keys shown. A short Space press jumps. Hold it a full second to lift off and stay mounted to land.", "wings").at(0, -161)
                .flow("minecraft:saddle|Ride", "minecraft:clock|Space 1 s", "minecraft:feather|Lift off")
                .flow("minecraft:feather|Space up", "minecraft:elytra|Left Ctrl", "minecraft:grass_block|Land");
        g.step("stall", "stable_stall_front", "A stall at the gate",
                "Try two gates for smaller breeds. Leave the top open and set a ledger beside the stall.", "start").at(0, 96)
                .scene("Small mount stall", "ffff", "f..f", "f..f", "fggf", "...l")
                .tier("....", "....", "....", "t..t", "....")
                .key('f', "stable_stall_front|Stall front").key('g', "minecraft:oak_fence_gate|Gate")
                .key('l', "stable_ledger|Ledger").key('t', "stable_stall_grille|Grille");
        g.step("ledger", "stable_ledger", "Compare your mounts",
                "Empty hand shows the nearest three mounts within six blocks. Compare stats and check growth or rest.", "stall").at(0, 161)
                .flow("minecraft:writable_book|Book & quill", "minecraft:leather|Leather", "minecraft:feather|Feather", "minecraft:gold_nugget|Gold nugget", "stable_ledger|Ledger");
        g.step("silk", "minecraft:brush", "A fine coat",
                "Check the ledger for adults showing Silk Down. Sneak-use a brush when ready. Silk regrows in one game day.", "ledger").at(73, 161)
                .flow("stable_ledger|Ready", "minecraft:brush|Sneak-use", "minecraft:string|1–3 string", "star_manger|Breed")
                .jump("trip_show", "start");
    }

    private static void pets(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_pets", "Companions", "Pet journal", "minecraft:bone");
        g.step("start", "minecraft:book", "Your pet journal",
                "Tamed pets join automatically. Open Pets in your inventory or type /pets. Use Refresh after a new tame.").at(0, 0)
                .flow("minecraft:bone|Tame wolf", "minecraft:book|Pet journal", "minecraft:name_tag|Select pet")
                .flow("minecraft:saddle|Mount", "minecraft:book|Mounts", "minecraft:name_tag|Select mount");
        g.step("pin", "minecraft:name_tag", "Find a favorite",
                "Find a pet by name and Pin it in one of three slots. Click the slot to jump back. Unpin to free it.", "start").at(-76, -64)
                .flow("minecraft:book|Pick tab", "minecraft:name_tag|Search", "minecraft:nether_star|Pin", "minecraft:compass|Jump back");
        g.step("recall", "minecraft:ender_chest", "Recall to stable",
                "Dismount, unload riders and remove leads before recall. A distant recall waits until the area loads.", "start").at(-90, 0)
                .flow("minecraft:saddle|Dismount", "minecraft:lead|Unleash", "minecraft:book|Recall", "minecraft:ender_chest|Stabled");
        g.step("deploy", "minecraft:grass_block", "Deploy on safe ground",
                "Press Deploy with a level, solid floor 2–5 blocks away. Leave room over it and make sure you can build there.", "recall").at(-161, 0)
                .scene("Example landing ring", "ggggg", "g...g", "g.c.g", "g...g", "ggggg")
                .key('g', "minecraft:grass_block|Clear floor").key('c', "minecraft:compass|You");
        g.step("swim", "minecraft:water_bucket", "A pool for swimmers",
                "Stand level with the water. The whole animal must fit in its native fluid. Make the pool wide and deep.", "deploy").at(-161, 68)
                .scene("Room to deploy", "ggwww", "ggwww", "gcwww", "ggwww", "ggwww")
                .key('g', "minecraft:grass_block|Bank").key('w', "minecraft:water_bucket|Water")
                .key('c', "minecraft:compass|You");
        g.step("recover", "minecraft:clock", "Recover a knocked-out pet",
                "Wait up to one game minute. Once the journal says Recovered, choose Deploy. Your pet returns at half health.", "start").at(-77, 68)
                .flow("minecraft:book|Recovering", "minecraft:clock|60 seconds", "minecraft:book|Deploy", "minecraft:red_bed|Rest");
        g.step("follow", "minecraft:lead", "Travel or wait",
                "Use the journal icons to give orders. Stay holds the current position. Follow gets your pet moving again.", "start").at(0, -85)
                .flow("minecraft:lead|Follow", "minecraft:leather_boots|Walk along")
                .flow("minecraft:campfire|Stay", "minecraft:oak_fence_gate|Hold here");
        g.step("orders", "minecraft:white_tulip", "Fight or avoid trouble",
                "Both orders follow you. Passive avoids combat. Defend lets pets that can fight guard you from hostiles.", "start").at(80, -58)
                .flow("minecraft:white_tulip|Passive", "minecraft:lead|Follow")
                .flow("minecraft:shield|Defend", "minecraft:iron_sword|Protect");
        g.step("bond", "minecraft:leather_boots", "Level up together",
                "Keep a moving pet within 16 blocks. Six seconds of movement earn a point. Bond levels improve health and pace.", "start").at(80, 58)
                .flow("minecraft:leather_boots|Travel", "minecraft:clock|6 seconds", "minecraft:experience_bottle|1 point")
                .flow("minecraft:experience_bottle|120 points", "minecraft:gold_ingot|Next level", "minecraft:nether_star|Max 20");
        g.step("warning", "minecraft:shield", "Get an early warning",
                "A level 5 defender makes nearby monsters glow when they target you. Watch for their outlines.", "orders", "bond").at(155, 0)
                .flow("minecraft:experience_bottle|Level 5", "minecraft:shield|Defend", "minecraft:spectral_arrow|Glow");
        g.step("helpers", "peepo_companion:peepo_summoner", "Working companions",
                "Peepo and Jughead keep their own Orders controls. Use a planner to assign their work. Bond levels still apply.", "start").at(0, 97)
                .flow("peepo_companion:peepo_summoner|Peepo", "peepo_companion:companion_planner|Assign", "minecraft:chest|Collect")
                .flow("peepo_companion:jughead_summoner|Jughead", "peepo_companion:companion_planner|Assign", "minecraft:chest|Collect")
                .jump("farm_companions", "start");
        g.step("pocket", "pocket_pet_ocelot", "A friend in your hotbar",
                "Pocket pets are items. Carry one in a hotbar slot and bring its favorite snack for the trip.", "helpers").at(0, 165)
                .flow("pocket_pet_ocelot|Ocelot", "minecraft:wheat|Feed", "minecraft:torch|Night vision")
                .jump("farm_pocket", "start");
    }

    private static void pocket(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_pocket", "Companions", "Pocket pets", "pocket_pet_ocelot");
        g.step("start", "pocket_pet_ocelot", "Carry a tiny companion",
                "Hover to see a pet's food. Keep snacks in your inventory. Hotbar effects cost one snack per minute.").at(0, 0)
                .flow("minecraft:crafting_table|Craft", "pocket_pet_ocelot|In hotbar", "minecraft:wheat|1 per minute", "minecraft:torch|Night vision")
                .flow("minecraft:chest|Find loot", "pocket_pet_chicken|In hotbar", "minecraft:wheat|1 per minute", "minecraft:leather_boots|Speed");
        // The ability map also holds ordinary food sharing a pet's name. Index the registered pets themselves.
        var foods = BuiltInRegistries.ITEM.stream()
                .filter(item -> item instanceof PocketPets.Pet
                        && BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("pocket_pet_"))
                .collect(Collectors.groupingBy(item -> PocketPets.food(((PocketPets.Pet) item).kind),
                        Collectors.mapping(item -> BuiltInRegistries.ITEM.getKey(item).toString(), Collectors.toList())));
        g.step("food", "minecraft:gold_nugget", "Pack gold nuggets",
                "Checks show the pets you carry. Follow another food branch to see the pets that eat it.", "start").at(0, -103)
                .display("Pets that eat gold nuggets", foods.getOrDefault(Items.GOLD_NUGGET, List.of())).stock();
        g.step("wheat", "minecraft:wheat", "Pack wheat",
                "Save some wheat for a cow pet. In the hotbar, a fed cow clears harmful effects. Using it clears all effects.", "food").at(-131, -156)
                .display("Pets that eat wheat", foods.getOrDefault(Items.WHEAT, List.of())).stock();
        g.step("coal", "minecraft:coal", "Pack coal",
                "Try a magma cube for fire resistance, a blaze for strength or a creeper for resistance. Keep it on the hotbar.", "food").at(131, -156)
                .display("Pets that eat coal", foods.getOrDefault(Items.COAL, List.of())).stock();
        g.step("quartz", "minecraft:quartz", "Pack Nether quartz",
                "Keep a black hole pet on your hotbar to draw in nearby drops. Leave room for them.", "food").at(-51, -196)
                .display("Pets that eat quartz", foods.getOrDefault(Items.QUARTZ, List.of())).stock();
        g.step("pearl", "minecraft:ender_pearl", "Pack ender pearls",
                "Sneak and use the house pet to mark home. Use it again to return while home is loaded. Each use costs a pearl.", "food").at(51, -196)
                .display("Pets that eat ender pearls", foods.getOrDefault(Items.ENDER_PEARL, List.of())).stock();
        g.step("dark", "pocket_pet_ocelot", "See in the dark",
                "Use raw cod in the top middle slot. Carry the ocelot with wheat to see through dark caves.", "start").at(-75, -85)
                .grid("Ocelot pet", "gtg", "gdg", "geg").stock()
                .key('g', "minecraft:gold_nugget|Gold nugget").key('t', "minecraft:cod|Raw cod")
                .key('d', "minecraft:diamond|Diamond").key('e', "minecraft:emerald|Emerald")
                .flow("pocket_pet_ocelot|Ocelot", "minecraft:wheat|Wheat", "minecraft:torch|Night vision");
        g.step("mine", "pocket_pet_cheetah", "Mine faster",
                "Swap the fish for a rabbit's foot to make a cheetah. Use it for a short burst of Haste II at an extra wheat.", "start").at(-90, 0)
                .grid("Cheetah pet", "gtg", "gdg", "geg").stock()
                .key('g', "minecraft:gold_nugget|Gold nugget").key('t', "minecraft:rabbit_foot|Rabbit foot")
                .key('d', "minecraft:diamond|Diamond").key('e', "minecraft:emerald|Emerald")
                .flow("pocket_pet_cheetah|Cheetah", "minecraft:wheat|Wheat", "minecraft:iron_pickaxe|Haste");
        g.step("swim", "pocket_pet_squid", "Breathe underwater",
                "For a dive, craft the squid and pack gold nuggets. Watch the food supply before swimming into caves.", "start").at(-75, 85)
                .grid("Squid pet", "gtg", "gdg", "geg").stock()
                .key('g', "minecraft:gold_nugget|Gold nugget").key('t', "minecraft:ink_sac|Ink sac")
                .key('d', "minecraft:diamond|Diamond").key('e', "minecraft:emerald|Emerald")
                .flow("pocket_pet_squid|Squid", "minecraft:gold_nugget|Gold nugget", "minecraft:water_bucket|Breathe");
        g.step("jump", "pocket_pet_spider", "Jump and spin",
                "Carry a spider for Jump Boost. Using it spends another nugget for a piece of string.", "start").at(0, 104)
                .grid("Spider pet", "gtg", "gdg", "geg").stock()
                .key('g', "minecraft:gold_nugget|Gold nugget").key('t', "minecraft:spider_eye|Spider eye")
                .key('d', "minecraft:diamond|Diamond").key('e', "minecraft:emerald|Emerald")
                .flow("pocket_pet_spider|Spider", "minecraft:gold_nugget|Use", "minecraft:string|1 string");
        g.step("cache", "minecraft:chest", "Loot a pocket dungeon",
                "Watch for spawners and check the chests. A pocket dungeon can supply both pet and food.", "start").at(77, 0)
                .flow("minecraft:netherrack|Nether", "minecraft:blaze_rod|Blazes", "minecraft:chest|Pet loot")
                .flow("minecraft:kelp|Sea cave", "minecraft:trident|Drowned", "minecraft:chest|Pet loot");
        g.step("stock", "pocket_pet_sheep", "Pocket farm",
                "Use one of these pets with wheat in your inventory. Each makes a different item.", "cache").at(150, -66)
                .flow("pocket_pet_sheep|Sheep", "minecraft:wheat|Use", "minecraft:white_wool|Wool")
                .flow("pocket_pet_chicken|Chicken", "minecraft:wheat|Use", "minecraft:egg|Egg")
                .flow("pocket_pet_pig|Pig", "minecraft:wheat|Use", "minecraft:carrot|Carrot");
        g.step("bench", "pocket_pet_crafting_table", "A traveling workbench",
                "Hold the pet while using its menu. Each opening costs a gold nugget.", "cache").at(150, 0)
                .flow("pocket_pet_crafting_table|Table pet", "minecraft:gold_nugget|Use", "minecraft:crafting_table|Craft")
                .flow("pocket_pet_anvil|Anvil pet", "minecraft:gold_nugget|Use", "minecraft:anvil|Repair");
        g.step("smelt", "pocket_pet_furnace", "Smelt on the road",
                "Keep coal in your inventory. Use the furnace pet to smelt one item from the first eligible hotbar slot.", "cache").at(150, 66)
                .flow("minecraft:raw_iron|First slot", "pocket_pet_furnace|Furnace pet", "minecraft:coal|Use", "minecraft:iron_ingot|1 iron");
        g.step("repair", "pocket_pet_anvil", "A little upkeep",
                "Leave the anvil pet on your hotbar. It mends the first damaged tool in your inventory by one point a second.", "bench").at(222, 0)
                .flow("pocket_pet_anvil|In hotbar", "minecraft:gold_nugget|1 per minute", "minecraft:clock|Each second", "minecraft:iron_pickaxe|+1 repair");
    }

    private static void companions(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_companions", "Companions", "Peepo & Jughead", "peepo_companion:peepo_summoner");
        g.step("start", "minecraft:bread", "Share a meal",
                "Look in the Overworld. Right-click a wild companion once with edible food. Hearts mean they're yours.").at(0, 0)
                .flow("minecraft:lily_pad|Swamps", "peepo_companion:peepo_summoner|Peepo", "minecraft:bread|Feed")
                .flow("minecraft:sand|Beaches", "peepo_companion:jughead_summoner|Jughead", "minecraft:apple|Feed");
        g.step("commands", "minecraft:lead", "Give an order",
                "Sneak-right-click without a planner. Set Follow to travel, Stay to wait, Home to return or Work for jobs.", "start").at(-74, 0)
                .flow("minecraft:lead|Follow", "minecraft:oak_fence|Stay")
                .flow("peepo_companion:red_companion_bed|Home", "peepo_companion:companion_planner|Work");
        g.step("pack", "minecraft:chest", "Eight places for cargo",
                "Put a tool in Hand and an optional outfit in Costume. Eight slots hold food, supplies and finished work.", "commands").at(-147, 0)
                .flow("minecraft:iron_hoe|Hand", "peepo_companion:farmer_uniform|Costume")
                .flow("minecraft:wheat_seeds|Supplies", "minecraft:bread|Meals", "minecraft:wheat|Harvest");
        g.step("routine", "minecraft:clock", "A shift that suits you",
                "Use Routine to choose Auto, Day or Night and set break and return thresholds. Shifts follow Overworld time.", "commands").at(-74, -72)
                .flow("minecraft:clock|Shift", "peepo_companion:wooden_stool|Rest", "minecraft:bread|Eat", "peepo_companion:companion_planner|Resume");
        g.step("journal", "minecraft:book", "Keep track of your helper",
                "Look in /pets to recall or deploy. Peepo and Jughead keep their own commands when you change pet orders.", "commands").at(-74, 72)
                .flow("minecraft:book|Pet journal", "peepo_companion:peepo_summoner|Select", "minecraft:ender_chest|Recall")
                .jump("farm_pets", "start");
        g.step("planner", "peepo_companion:companion_planner", "Choose a worker",
                "Right-click a tamed companion with the planner. Check its name before marking anything.", "start").at(75, 0)
                .grid("Companion planner", ".i.", "ppp", ".s.").stock()
                .key('i', "minecraft:iron_nugget|Iron nugget").key('p', "minecraft:paper|Paper")
                .key('s', "minecraft:stick|Stick")
                .flow("peepo_companion:companion_planner|Select", "peepo_companion:jughead_summoner|Jughead", "minecraft:name_tag|Check name");
        g.step("home", "peepo_companion:red_companion_bed", "Set home",
                "Right-click one bed with the planner. For bunks, select one bed and leave the bottom entrance open.", "planner").at(75, -78)
                .grid("Small red companion bed", "...", "ww.", "pp.").stock()
                .key('w', "minecraft:red_wool|Red wool").key('p', "minecraft:oak_planks|Planks")
                .flow("peepo_companion:companion_planner|Assign", "peepo_companion:red_companion_bed|Home", "minecraft:clock|Sleep nights");
        g.step("lunch", "peepo_companion:lunch_crate", "Pack lunch separately",
                "Assign a lunch crate. Put meals here and ingredients in Supply. Routine can reserve 0–4 meals.", "home", "routine").at(0, -121)
                .grid("Lunch crate", "ppp", "pbp", "ppp").stock()
                .key('p', "minecraft:oak_planks|Planks").key('b', "minecraft:bowl|Bowl")
                .flow("peepo_companion:companion_planner|Assign", "peepo_companion:lunch_crate|Lunch", "minecraft:bread|Stock food");
        g.step("energy", "peepo_companion:wooden_stool", "Restore energy",
                "Rest refills a 128,000 JE reserve. A companion accepts food when hurt or under 95% energy.", "lunch").at(0, -190)
                .flow("minecraft:leather_boots|Passive", "minecraft:redstone|2 JE/t")
                .flow("peepo_companion:wooden_stool|Sitting", "minecraft:redstone|8 JE/t")
                .flow("peepo_companion:red_companion_bed|Night sleep", "minecraft:redstone|16 JE/t");
        g.step("work", "minecraft:furnace", "Assign the first job",
                "Right-click a workstation with the planner. Work starts automatically. Keep up to four jobs within 64 blocks.", "planner").at(147, 0)
                .scene("Example workshop", "sfo", "...", ".b.")
                .key('s', "minecraft:chest|Supply").key('f', "minecraft:furnace|Furnace")
                .key('o', "minecraft:barrel|Output").key('b', "peepo_companion:red_companion_bed|Home")
                .flow("peepo_companion:companion_planner|Assign", "minecraft:furnace|Station", "peepo_companion:baker_uniform|Work")
                .jump("farm_jobs", "start");
        g.step("supply", "minecraft:chest", "Two chests, two colors",
                "Click a new chest once with the planner, another twice. Check the blue Supply and yellow Output marks.", "work").at(221, 0)
                .flow("minecraft:chest|One click", "minecraft:blue_wool|Supply")
                .flow("minecraft:chest|Two clicks", "minecraft:yellow_wool|Output")
                .jump("farm_routes", "start");
        g.step("access", "minecraft:oak_fence_gate", "When work stalls",
                "Hover over the job status first. Check access to the station, owner permissions, energy and space in Output.", "supply").at(221, 72)
                .scene("Leave the aisle open", "sfo", "...", "...")
                .key('s', "minecraft:chest|Stocked").key('f', "minecraft:furnace|Job")
                .key('o', "minecraft:barrel|Space")
                .flow("minecraft:oak_fence_gate|Clear path", "minecraft:bread|Energy", "minecraft:barrel|Room");
        g.step("priority", "minecraft:arrow", "Choose what goes first",
                "Use the arrows in Jobs. The first available job wins. Move a Staff Post last so it fills spare time.", "work").at(147, -73)
                .flow("minecraft:furnace|1 · Cook", "minecraft:beehive|2 · Harvest", "peepo_companion:wooden_stool|3 · Staff")
                .jump("farm_jobs", "post");
        g.step("zones", "peepo_companion:farmer_uniform", "Mark a whole area",
                "Sneak-right-click to choose a mode. Mark two opposite ground corners for crops, orchards or livestock.", "planner").at(75, 79)
                .flow("peepo_companion:companion_planner|Pick mode", "minecraft:farmland|Corner 1", "minecraft:farmland|Corner 2", "peepo_companion:farmer_uniform|Work")
                .jump("farm_jobs", "garden");
    }

    private static void jobs(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_jobs", "Companions", "A day's work", "peepo_companion:farmer_uniform");
        g.step("start", "peepo_companion:companion_planner", "Give a job",
                "Right-click a station in Normal mode or sneak-right-click for zones. Each worker has four job slots.").at(0, 0)
                .flow("peepo_companion:companion_planner|Select", "minecraft:furnace|Station", "minecraft:chest|Link stores")
                .flow("peepo_companion:companion_planner|Modes", "minecraft:farmland|Corner 1", "minecraft:farmland|Corner 2")
                .jump("farm_companions", "planner");
        g.step("garden", "peepo_companion:farmer_uniform", "A garden in two clicks",
                "Pick Farmland. Mark opposite corners up to 16 × 16, no more than three blocks apart in height. Till first.", "start").at(-80, 0)
                .scene("Example garden with water", "affff", "ffwff", "ffffb")
                .key('a', "minecraft:gold_block|Corner 1").key('b', "minecraft:emerald_block|Corner 2")
                .key('f', "minecraft:farmland|Tilled soil").key('w', "minecraft:water_bucket|Water")
                .flow("minecraft:wheat_seeds|Seed choice", "minecraft:chest|Stock seeds", "minecraft:wheat|Harvest", "minecraft:barrel|Output")
                .jump("farm_crops", "start");
        g.step("trees", "peepo_companion:orchard_keeper_uniform", "Keep the orchard picked",
                "Mark opposite ground corners in Orchard mode. Ripe leaves up to eight blocks above the higher corner count.", "garden").at(-154, -55)
                .flow("peepo_companion:companion_planner|Orchard", "apple_leaves|Ripe leaves", "minecraft:apple|Harvest", "apple_bin|Output")
                .jump("farm_orchard", "start");
        g.step("water", "minecraft:water_bucket", "Haul water",
                "Use the planner on source water beside a dry bank. Bottles leave the source intact. Buckets take it away.", "garden").at(-154, 55)
                .scene("Water collection", "sswww", "....w", "oo...")
                .key('s', "minecraft:chest|Supply").key('w', "minecraft:water_bucket|Water")
                .key('o', "minecraft:barrel|Output")
                .flow("minecraft:bucket|Supply", "minecraft:water_bucket|Collect", "minecraft:barrel|Output")
                .flow("minecraft:glass_bottle|Supply", "minecraft:potion|Water", "minecraft:barrel|Output");
        g.step("fish", "peepo_companion:fisherman_uniform", "Cast from the shore",
                "In Fishing, mark a dry seat, then source water up to 10 across and 0–3 below. Give a rod and link Output.", "water").at(-154, 128)
                .scene("Clear casting lane", "ggwww", "gswwt", "ggwww")
                .key('g', "minecraft:grass_block|Bank").key('s', "minecraft:oak_planks|Seat first")
                .key('w', "minecraft:water_bucket|Water").key('t', "minecraft:fishing_rod|Aim here")
                .flow("minecraft:fishing_rod|Hand", "minecraft:cod|Catch", "minecraft:barrel|Output");
        g.step("pen", "peepo_companion:ranch_hand_uniform", "Livestock Management",
                "Mark opposite ground corners up to 16 × 16. Use the job gear to switch Eggs, Shearing and Milking separately.", "start").at(0, 91)
                .flow("minecraft:shears|Hand", "minecraft:white_wool|Shear", "minecraft:barrel|Output")
                .flow("minecraft:bucket|Supply", "minecraft:milk_bucket|Milk", "minecraft:barrel|Output")
                .flow("minecraft:egg|Gather eggs", "minecraft:barrel|Output")
                .jump("farm_ranch", "start");
        g.step("breed", "minecraft:wheat", "Grow a herd",
                "Under Population, add a type and set Breed toward. Turn Breeding on. Keep pairs within eight blocks.", "pen").at(0, 160)
                .flow("minecraft:wheat|Supply", "peepo_companion:ranch_hand_uniform|Feed a pair", "minecraft:hay_block|Grow herd")
                .flow("minecraft:wheat_seeds|Supply", "minecraft:feather|Breed hens", "minecraft:egg|Collect");
        g.step("hive", "peepo_companion:beekeeper_uniform", "Harvest a smoked hive",
                "Assign a hive or nest. Choose Honey or Honeycomb in Filter. Keep it smoked and let it fill to level 5.", "start").at(80, 0)
                .scene("Smoke under the hive", "..f")
                .tier("...")
                .tier("..h")
                .key('f', "minecraft:campfire|Lit fire").key('h', "minecraft:beehive|Full hive")
                .flow("minecraft:glass_bottle|Supply", "minecraft:honey_bottle|Honey", "minecraft:barrel|Output")
                .flow("minecraft:shears|Hand", "minecraft:honeycomb|3 comb", "minecraft:barrel|Output")
                .jump("farm_bees", "start");
        g.step("roost", "bat_house", "Collect the night shift",
                "Assign a bat house and an Output. Let the bats fly at night and come home at dawn.", "hive").at(154, 55)
                .flow("bat_house|Assign", "minecraft:clock|Dawn", "bat_guano|Collect", "minecraft:barrel|Output")
                .jump("farm_ranch", "roost");
        g.step("pot", "peepo_companion:chef_uniform", "Keep soup on the stove",
                "Assign a heated cooking pot. Put tomato soup in Filter and fill Supply with bowls, tomatoes and onions.", "start").at(0, -91)
                .scene("A soup station", "sfo", ".p.")
                .tier(".c.", "...")
                .key('s', "minecraft:chest|Supply").key('f', "kitchen_stove|Lit stove")
                .key('o', "minecraft:barrel|Output").key('c', "cooking_pot|Pot")
                .key('p', "minecraft:oak_planks|Approach")
                .flow("minecraft:bowl|1 bowl", "tomato|2 tomatoes", "onion|1 onion", "tomato_soup|Filter")
                .jump("farm_kitchen", "soup");
        g.step("board", "cutting_board", "Chop for breakfast",
                "Assign a board. Give a knife in Hand and put pork in Supply. Allow bacon in Filter.", "pot").at(75, -153)
                .flow("minecraft:porkchop|Supply", "carving_knife|Hand", "cutting_board|Chop", "bacon|Output")
                .jump("farm_kitchen", "board");
        g.step("oven", "peepo_companion:baker_uniform", "Tend a pie oven",
                "Assign a hearth oven. Stock pies and fuel. Choose the baked pie in Filter and leave Output space.", "pot").at(-75, -153)
                .flow("minecraft:coal|Fuel", "raw_apple_pie|Raw pie", "hearth_oven|Bake", "apple_pie|Output")
                .jump("farm_kitchen", "pie");
        g.step("post", "peepo_companion:wooden_stool", "Staff a counter",
                "Choose Staff Post and click a stool or standing spot. Use the job gear for pose and facing. Leave an approach.", "hive").at(155, -55)
                .scene("A counter with a seat", "bbb", ".s.", "...")
                .key('b', "minecraft:barrel|Counter").key('s', "peepo_companion:wooden_stool|Seat")
                .flow("peepo_companion:companion_planner|Staff Post", "peepo_companion:wooden_stool|Pick seat", "minecraft:compass|Face counter")
                .jump("farm_companions", "priority");
        g.step("supplies", "peepo_companion:porter_uniform", "Put goods on display",
                "Supply can take goods from another worker's Output. A porter route can carry them to a separate sales chest.", "post").at(230, -55)
                .flow("minecraft:chest|Supply", "peepo_companion:porter_uniform|Delivery", "minecraft:barrel|Output")
                .jump("farm_routes", "porter");
    }

    private static void routes(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "farm_routes", "Companions", "Supplies & routes", "peepo_companion:porter_uniform");
        g.step("start", "minecraft:chest", "Follow a delivery",
                "Mark a station and two containers. Check Supplies for blue inputs and yellow outputs.").at(0, 0)
                .scene("One station, two stores", "c.f.b", ".....")
                .key('c', "minecraft:chest|1 click").key('f', "minecraft:furnace|Job")
                .key('b', "minecraft:barrel|2 clicks")
                .flow("minecraft:blue_wool|Supply", "minecraft:furnace|Process", "minecraft:yellow_wool|Output")
                .jump("farm_companions", "supply");
        g.step("names", "minecraft:oak_sign", "Give your stores names",
                "Attach a sign to a container. Its text appears under Supplies. Use up to four Supplies and four Outputs.", "start").at(-70, 0)
                .flow("minecraft:oak_sign|Write seeds", "minecraft:chest|Attach", "minecraft:blue_wool|Supply 1")
                .flow("minecraft:oak_sign|Write grain", "minecraft:barrel|Attach", "minecraft:yellow_wool|Output 1");
        g.step("links", "minecraft:tripwire_hook", "Keep deliveries apart",
                "In Job links, pick store numbers for each job. All includes future stores. Try separate food and ore routes.", "names").at(-142, 0)
                .flow("minecraft:potato|Supply 1", "minecraft:smoker|Job 1", "minecraft:baked_potato|Output 1")
                .flow("minecraft:raw_iron|Supply 2", "minecraft:blast_furnace|Job 2", "minecraft:iron_ingot|Output 2");
        g.step("tools", "minecraft:shears", "Let a helper fetch tools",
                "Enable Tools on a Supply and set Hand to Auto tools. Keep cargo space to swap. Locked holds the current tool.", "names").at(-76, -68)
                .flow("minecraft:shears|Tools", "minecraft:white_wool|Shearing")
                .flow("carving_knife|Tools", "cutting_board|Chop")
                .flow("minecraft:fishing_rod|Tools", "minecraft:cod|Fish")
                .jump("farm_jobs", "pen");
        g.step("auto", "minecraft:hopper", "Mix pipes and helpers",
                "Each job has Supply and Out controls. Auto yields to detected automation. On forces delivery. Off disables it.", "links").at(-150, -68)
                .flow("minecraft:hopper|Auto pipes", "minecraft:furnace|Input")
                .flow("minecraft:furnace|Output", "peepo_companion:porter_uniform|On · helper", "minecraft:barrel|Store");
        g.step("filter", "minecraft:item_frame", "Ask for a finished product",
                "Click a Filter slot with a finished sample. It stays yours. Right-click to clear. Nine choices fit.", "start").at(0, -90)
                .flow("minecraft:baked_potato|Sample", "minecraft:hopper|Filter", "minecraft:furnace|Station")
                .flow("minecraft:potato|Stock raw", "minecraft:coal|Stock fuel", "minecraft:baked_potato|Output");
        g.step("craft", "minecraft:stick", "Give a helper a recipe",
                "Assign a crafting table. Choose sticks in Filter and supply planks. One batch takes three seconds.", "filter").at(-72, -160)
                .grid("Example recipe for sticks", "...", ".p.", ".p.").stock()
                .key('p', "minecraft:oak_planks|Planks")
                .flow("minecraft:oak_planks|Supply", "minecraft:crafting_table|3 seconds", "minecraft:stick|4 sticks");
        g.step("target", "minecraft:comparator", "Refill only when low",
                "Click the product with an empty cursor. Switch Unlimited to Maintain stock. Type item counts and press Enter.", "filter").at(72, -160)
                .flow("minecraft:baked_potato|Target 64", "minecraft:barrel|32 left", "minecraft:furnace|Restock", "minecraft:baked_potato|Back to 64");
        g.step("count", "minecraft:barrel", "Which items count?",
                "Use linked Outputs sets the shared stores to count. Products in transit count too. Supply ingredients don't.", "target").at(148, -160)
                .flow("minecraft:baked_potato|At station", "peepo_companion:porter_uniform|In transit", "minecraft:barrel|In Output")
                .flow("minecraft:chest|24 stored", "minecraft:baked_potato|8 underway", "minecraft:comparator|32 counted");
        g.step("porter", "peepo_companion:porter_uniform", "Send goods directly",
                "In Supplies, choose Porter routes. Pick a Supply and an Output, set a Filter, switch On and choose Work.", "start").at(75, 0)
                .flow("minecraft:chest|Source", "peepo_companion:porter_uniform|Worker", "minecraft:barrel|Destination")
                .flow("minecraft:hopper|Filter", "minecraft:lime_dye|Turn on", "peepo_companion:companion_planner|Work");
        g.step("limit", "minecraft:wheat", "Leave some for the mill",
                "Set Leave to reserve each item at the source. Keep sets the target at the far end. Start with an empty Output.", "porter").at(146, 0)
                .flow("minecraft:wheat|64 wheat", "minecraft:chest|Leave 16", "peepo_companion:porter_uniform|Move 48", "minecraft:barrel|Keep 64");
        g.step("switch", "minecraft:lever", "When a route goes quiet",
                "Changing either end switches a route off. Turn it on again. New deliveries wait behind ready workstation jobs.", "porter").at(75, 76)
                .flow("minecraft:barrel|New Output", "minecraft:red_dye|Off", "minecraft:lime_dye|Turn on")
                .flow("minecraft:furnace|Jobs first", "peepo_companion:porter_uniform|Then routes");
        g.step("outfit", "peepo_companion:porter_uniform", "Faster deliveries",
                "Equip this in Costume. The porter travels 25% faster with a delivery and spends 25% less energy on it.", "limit").at(219, 0)
                .grid("Porter's outfit", "scs", "wlw", ".w.").stock()
                .key('s', "minecraft:string|String").key('c', "minecraft:chest|Chest")
                .key('w', "minecraft:green_wool|Green wool").key('l', "minecraft:leather|Leather")
                .flow("peepo_companion:porter_uniform|Costume", "minecraft:chest|Pickup", "minecraft:barrel|Drop off");
    }
}
