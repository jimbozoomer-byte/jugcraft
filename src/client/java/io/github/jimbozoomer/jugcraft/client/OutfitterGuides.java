package io.github.jimbozoomer.jugcraft.client;

/** In-game gear routes from the first metal tools to specialized equipment. */
final class OutfitterGuides {
    private OutfitterGuides() {}

    static void add(GuideAtlas atlas) {
        metals(atlas);
        power(atlas);
        suits(atlas);
        arts(atlas);
        range(atlas);
        refit(atlas);
    }

    private static void metals(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_field", "Survival", "Tools & armor", "steel_helmet");
        g.step("start", "bronze_blend", "Smelt your first bronze",
                "Combine three copper ingots and one tin ingot anywhere on the grid. Smelt all four portions.").at(0, 0)
                .flow("minecraft:copper_ingot|3 copper", "tin_ingot|1 tin", "bronze_blend|4 blend")
                .flow("bronze_blend|Blend", "minecraft:furnace|Smelt", "bronze_ingot|Bronze");
        g.step("pick", "bronze_pickaxe", "Open the mine",
                "Bronze mines the same blocks as iron. A fresh pick lasts 320 uses. Save three bronze for a replacement.", "start").at(-68, 0)
                .grid("Bronze pickaxe", "bbb", ".s.", ".s.").key('b', "bronze_ingot|Bronze").key('s', "minecraft:stick|Stick");
        g.step("coat", "bronze_chestplate", "Start a suit",
                "Use eight ingots for the breastplate. A full bronze suit gives 15 armor points.", "start").at(-68, -64)
                .grid("Bronze chestplate", "b.b", "bbb", "bbb").key('b', "bronze_ingot|Bronze")
                .flow("bronze_helmet|2 armor", "bronze_chestplate|6 armor", "bronze_leggings|5 armor", "bronze_boots|2 armor");
        g.step("steel", "steel_ingot", "Make steel in two passes",
                "Use carbon in the Metallurgic Infuser. Put the enriched iron back through it, then smelt the dust.", "start").at(68, 0)
                .flow("minecraft:iron_ingot|Iron", "metallurgic_infuser|10 carbon", "enriched_iron|Enriched")
                .flow("enriched_iron|Run again", "metallurgic_infuser|10 carbon", "steel_dust|Dust", "minecraft:furnace|Smelt", "steel_ingot|Steel");
        g.step("iron", "steel_pickaxe", "Change the handle",
                "Use iron ingots for both handle squares. This 900-use pick can collect obsidian and ancient debris.", "steel").at(136, 0)
                .grid("Steel pickaxe", "sss", ".i.", ".i.").key('s', "steel_ingot|Steel").key('i', "minecraft:iron_ingot|Iron")
                .flow("steel_pickaxe|Mine", "minecraft:obsidian|Obsidian", "minecraft:ancient_debris|Or debris");
        g.step("paxel", "steel_paxel", "Carry three tools in one",
                "Start with fresh tools. A paxel inherits wear. Use on a log to strip it or grass to make a path.", "iron").at(202, 0)
                .grid("Steel paxel", "aps", ".i.", ".i.").key('a', "steel_axe|Axe").key('p', "steel_pickaxe|Pick")
                .key('s', "steel_shovel|Shovel").key('i', "minecraft:iron_ingot|Iron")
                .flow("minecraft:oak_log|Oak log", "steel_paxel|Use", "minecraft:stripped_oak_log|Stripped");
        g.step("titanium", "titanium_pickaxe", "Pack for a longer dig",
                "Titanium returns to a stick handle. The pick lasts 1,300 uses and mines at diamond speed.", "iron").at(202, 64)
                .grid("Titanium pickaxe", "ttt", ".s.", ".s.").key('t', "titanium_ingot|Titanium").key('s', "minecraft:stick|Stick")
                .flow("titanium_pickaxe|Worn pick", "titanium_ingot|Titanium", "minecraft:anvil|Repair");
        g.step("helmet", "steel_helmet", "Budget 24 ingots",
                "A full steel suit gives 19 armor points. Pick the pieces you need first.", "steel").at(68, -68)
                .grid("Steel helmet", "sss", "s.s", "...").key('s', "steel_ingot|Steel")
                .flow("steel_helmet|5 ingots", "steel_chestplate|8 ingots", "steel_leggings|7 ingots", "steel_boots|4 ingots");
        g.step("shield", "steel_shield", "Plate a shield",
                "Use a decorated shield to keep its banner. You can also combine an undecorated plated shield with a banner.", "helmet").at(126, -126)
                .grid("Steel shield", "shs", "sss", ".s.").key('s', "steel_ingot|Steel").key('h', "minecraft:shield|Shield")
                .flow("steel_shield|Undecorated", "minecraft:blue_banner|Banner", "steel_shield|Pattern");
        g.step("plate", "titanium_chestplate", "Finish the knight set",
                "A full titanium suit gives 20 armor points. Mend individual pieces with a titanium ingot at an anvil.", "helmet").at(8, -126)
                .grid("Titanium chestplate", "t.t", "ttt", "ttt").key('t', "titanium_ingot|Titanium")
                .flow("titanium_helmet|3 armor", "titanium_chestplate|8 armor", "titanium_leggings|6 armor", "titanium_boots|3 armor");
        g.step("upgrade", "mining_drill", "Move on to powered tools",
                "Save steel plates for a charging station. A drill runs on stored JE and can open a whole tunnel face.", "paxel").at(268, 0)
                .flow("steel_plate|Steel plates", "charging_station|Charge", "mining_drill|Drill")
                .jump("kit_power", "start");
        g.step("guard", "steel_longsword", "Try a parry",
                "Hold Use with a longsword to parry a frontal hit. Compare that with a two-handed swing.", "steel").at(68, 68)
                .flow("steel_longsword|Parry", "steel_greatsword|Cleave", "steel_twinblade|Cyclone")
                .jump("kit_arms", "start");
    }

    private static void power(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_power", "Survival", "Powered tools", "mining_drill");
        g.step("start", "charging_station", "Build a charging station",
                "Leave a block free overhead. Connect power at the base and open either half.").at(0, 0)
                .grid("Charging Station", "sls", "waw", "sbs").key('s', "steel_plate|Steel plate")
                .key('l', "minecraft:redstone_lamp|Lamp").key('w', "copper_cable|Copper cable")
                .key('a', "advanced_circuit|Adv. circuit").key('b', "battery_box|Battery box");
        g.step("bays", "copper_cable", "Divide the charge",
                "Shift-click equipment into the two bays. You can close the menu while charging. Come back for both items.", "start").at(64, 0)
                .scene("Cable at floor level", "bwwc").key('b', "basic_energy_cube|Charged").key('w', "basic_universal_cable|Cable").key('c', "charging_station|Station")
                .flow("charging_station|512 JE/tick", "mining_drill|256 each", "chainsaw|256 each");
        g.step("modules", "capacity_module", "Move a module",
                "Use + to fit a module from your inventory. Use - to recover it. Add capacity before charging.", "bays").at(132, 0)
                .flow("mining_drill|Bay 1 · -", "capacity_module|Cursor", "chainsaw|Bay 2 · +")
                .flow("mining_drill|250,000 JE", "capacity_module|500,000 JE", "capacity_module|1,000,000 JE");
        g.step("room", "battery_box", "Make room to recover it",
                "If - is disabled, spend enough charge to fit the smaller capacity and leave room for the returned part.", "modules").at(194, 0)
                .flow("mining_drill|Use charge", "charging_station|Remove", "capacity_module|Recover");
        g.step("drill", "mining_drill", "Start with one block",
                "A fresh Mining Drill stores 250,000 JE. Shift-use to cycle modes. Sneak while mining to cut one block.", "bays").at(64, -68)
                .grid("Mining Drill", ".t.", "sgs", "als").key('t', "tungsten_plate|Tungsten")
                .key('s', "steel_plate|Steel plate").key('g', "steel_gear|Gear")
                .key('a', "advanced_circuit|Adv. circuit").key('l', "lead_ingot|Lead");
        g.step("face", "minecraft:stone", "Cut a 3×3 tunnel",
                "Start on the wall's center face. The cut follows that face, even if you look away partway through.", "drill").at(0, -128)
                .scene("Wall cut · center first", "sss").tier("scs").tier("sss")
                .key('s', "minecraft:stone|Neighbors").key('c', "minecraft:chiseled_stone_bricks|Start here")
                .flow("mining_drill|3×3", "minecraft:stone|9 blocks", "charging_station|540 JE base");
        g.step("floor", "range_module", "Open a floor",
                "Fit Range for 5×5. Start on a top face for a flat cut. Harder neighbors and protected blocks stay put.", "drill").at(68, -144)
                .scene("Floor cut · from above", "sssss", "sssss", "sscss", "sssss", "sssss")
                .key('s', "minecraft:stone|Neighbors").key('c', "minecraft:chiseled_stone_bricks|Start here")
                .flow("range_module|Fit", "mining_drill|5×5", "minecraft:stone|Up to 25");
        g.step("vein", "minecraft:iron_ore", "Follow the vein",
                "Shift-use to Vein. The block you start on counts toward the limit.", "drill").at(136, -128)
                .scene("Connected ore", "ssos", "soos", "soss").tier("ssos", "ssos", "ssss")
                .key('s', "minecraft:stone|Rock").key('o', "minecraft:iron_ore|Ore")
                .flow("mining_drill|32 blocks", "range_module|With Range", "minecraft:iron_ore|64 blocks");
        g.step("drops", "fortune_module", "Choose the drop",
                "Fortune and Silk Touch conflict. Recover the fitted module before switching. Ordinary enchantments stay put.", "modules").at(192, -66)
                .flow("silk_touch_module|Silk Touch", "minecraft:diamond_ore|Ore block")
                .flow("fortune_module|Fortune", "minecraft:diamond|More drops");
        g.step("speed", "overclock_module", "Pay for speed",
                "Each Overclock adds half the drill's base speed and half its base cost. Each extra block costs power.", "modules").at(194, 66)
                .flow("mining_drill|60 JE", "overclock_module|I · 90 JE", "overclock_module|II · 120 JE")
                .flow("chainsaw|40 JE", "overclock_module|I · 60 JE", "overclock_module|II · 80 JE");
        g.step("saving", "efficiency_module", "Save on each block",
                "Efficiency discounts the final cost by 15% or 30%. With two Overclocks, compare the drill prices below.", "speed").at(260, 66)
                .grid("Efficiency Module", "scs", "cac", "scs").key('s', "steel_plate|Steel plate")
                .key('c', "copper_cable|Copper cable").key('a', "advanced_circuit|Adv. circuit")
                .flow("mining_drill|120 JE", "efficiency_module|I · 102 JE", "efficiency_module|II · 84 JE");
        g.step("saw", "chainsaw", "Change the saw mode",
                "Shift-use to cycle. Sneak while cutting to work on just one block.", "bays").at(64, 68)
                .grid("Chainsaw", "ttt", "sgs", "als").key('t', "tungsten_plate|Tungsten")
                .key('s', "steel_plate|Steel plate").key('g', "steel_gear|Gear")
                .key('a', "advanced_circuit|Adv. circuit").key('l', "lead_ingot|Lead")
                .flow("minecraft:oak_sapling|Fell tree", "minecraft:oak_log|Single log", "minecraft:oak_leaves|Leaves");
        g.step("tree", "minecraft:oak_log", "Check the canopy",
                "Find a rooted tree with natural leaves. Felling follows matching logs. It stops at 128, including the first.", "saw").at(0, 126)
                .scene("Rooted trunk", "...", ".d.", "...").tier("...", ".l.", "...").tier(".f.", "flf", ".f.").tier(".f.", "fff", ".f.")
                .key('d', "minecraft:dirt|Soil").key('l', "minecraft:oak_log|Log").key('f', "minecraft:oak_leaves|Leaves");
    }


    private static void suits(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_suits", "Survival", "Exosuits & flight", "exosuit_helmet");
        g.step("start", "charging_station", "Charge each piece",
                "Each Vanguard piece has its own 500,000 JE reserve. At zero charge the armor still protects you.").at(0, 0)
                .flow("exosuit_helmet|Vision", "exosuit_chestplate|Shield", "charging_station|First pair")
                .flow("exosuit_leggings|Speed", "exosuit_boots|Step", "charging_station|Second pair")
                .jump("kit_power", "bays");
        g.step("helmet", "exosuit_helmet", "See in the dark",
                "Shift-use the helmet in hand to toggle night vision. It spends 2 JE per tick in the dark.", "start").at(0, -72)
                .grid("Vanguard helmet", "tpt", "tgt", "...").key('t', "titanium_plate|Ti plate")
                .key('p', "processor|Processor").key('g', "minecraft:tinted_glass|Tinted glass");
        g.step("pack", "rocket_pack", "Lift off",
                "Charge the pack, equip it on your chest and hold Jump in the air. Thrust uses 20 JE per tick.", "start").at(-72, 0)
                .grid("Rocket Pack", "sas", "flf", "n.n").key('s', "steel_plate|Steel plate")
                .key('a', "advanced_circuit|Adv. circuit").key('f', "fluid_tank|Tank")
                .key('l', "minecraft:leather|Leather").key('n', "tungsten_plate|Tungsten");
        g.step("modes", "minecraft:feather", "Practice a landing",
                "Shift-use the held pack or chestplate to cycle thrust. Start low. Land when the 10% warning appears.", "pack").at(-136, -60)
                .flow("minecraft:feather|Gentle", "rocket_pack|Cruise", "minecraft:firework_rocket|Full")
                .flow("minecraft:redstone_torch|Low charge", "minecraft:hay_block|Land", "charging_station|Recharge");
        g.step("chest", "exosuit_chestplate", "Fly with a shield",
                "Upgrade the Rocket Pack at a crafting table. The chestplate powers both thrust and a four-heart shield.", "pack").at(-140, 0)
                .grid("Vanguard chestplate", "t.t", "lrl", "tct").key('t', "titanium_plate|Ti plate")
                .key('l', "lithium_cell|Lithium cell").key('r', "rocket_pack|Rocket Pack").key('c', "advanced_circuit|Adv. circuit");
        g.step("shield", "minecraft:shield", "Let the shield recover",
                "Avoid damage for three seconds. Each half-second after that restores half a heart for 1,000 JE.", "chest").at(-206, 0)
                .flow("minecraft:clock|3s clear", "exosuit_chestplate|1,000 JE", "minecraft:golden_apple|Half heart")
                .flow("minecraft:clock|4s recharge", "exosuit_chestplate|8,000 JE", "minecraft:shield|4 hearts");
        g.step("legs", "exosuit_leggings", "Cover ground on foot",
                "The leggings boost walking speed by 30% for 1 JE per moving tick. They draw nothing at a standstill.", "start").at(70, 64)
                .grid("Vanguard leggings", "tct", "n.n", "t.t").key('t', "titanium_plate|Ti plate")
                .key('c', "advanced_circuit|Adv. circuit").key('n', "neodymium_magnet|Magnet");
        g.step("boots", "exosuit_boots", "Walk up a block",
                "Charged boots step up full blocks for free. Landing protection uses 100 JE per heart prevented.", "start").at(0, 80)
                .grid("Vanguard boots", "tft", "n.n", "...").key('t', "titanium_plate|Ti plate")
                .key('f', "free_runners|Free Runners").key('n', "neodymium_magnet|Magnet");
        g.step("ronin", "ronin_livery", "Repaint the suit",
                "At a smithing table, add Ronin Livery and red dye. The piece keeps its modules, charge and enchantments.", "start").at(70, 0)
                .grid("Two Ronin Liveries", "rbr", "bpb", "rbr").key('r', "minecraft:red_dye|Red dye")
                .key('b', "minecraft:black_dye|Black dye").key('p', "steel_plate|Steel plate")
                .flow("ronin_livery|Template", "exosuit_helmet|Helmet", "minecraft:red_dye|Red dye", "ronin_exosuit_helmet|Ronin");
        g.step("restore", "vanguard_livery", "Switch back to Vanguard",
                "Use cyan dye and the Vanguard template to reverse the finish. It works on a Ronin Katana too.", "ronin").at(140, 0)
                .grid("Two Vanguard Liveries", "gcg", "cpc", "gcg").key('g', "minecraft:gray_dye|Gray dye")
                .key('c', "minecraft:cyan_dye|Cyan dye").key('p', "steel_plate|Steel plate")
                .flow("vanguard_livery|Template", "ronin_katana|Ronin", "minecraft:cyan_dye|Cyan dye", "power_katana|Restored");
        g.step("blade", "power_katana", "Match the blade",
                "The Power Katana costs 1,000 JE per powered hit. Make it crimson with the same Ronin smithing recipe.", "ronin").at(136, -66)
                .grid("Power Katana", "..t", "lt.", "as.").key('t', "tungsten_plate|Tungsten")
                .key('l', "lithium_cell|Lithium cell").key('a', "advanced_circuit|Adv. circuit").key('s', "steel_ingot|Steel")
                .flow("ronin_livery|Template", "power_katana|Blade", "minecraft:red_dye|Red dye", "ronin_katana|Ronin");
        g.step("bow", "power_bow", "Leave the quiver behind",
                "The Power Bow spends 500 JE to make an arrow. With too little charge, it needs real arrows.", "blade").at(202, -66)
                .grid("Power Bow", ".pw", "law", ".pw").key('p', "steel_plate|Steel plate")
                .key('w', "minecraft:string|String").key('l', "lithium_cell|Lithium cell").key('a', "advanced_circuit|Adv. circuit")
                .flow("charging_station|250,000 JE", "power_bow|500 shots").jump("juganism_gear", "Weapons/Meka-Bow");
    }

    private static void arts(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_arms", "Survival", "Weapon arts", "steel_twinblade");
        g.step("start", "steel_sword", "Pick a fighting style",
                "Face a mob and Attack for a normal strike. Use a weapon in your main hand to try its special move.").at(0, 0)
                .flow("steel_longsword|Parry", "steel_greatsword|Cleave", "steel_twinblade|Cyclone")
                .flow("steel_katar|One foe", "steel_moonblade|A line", "steel_earthbreaker|A crowd");
        g.step("parry", "steel_longsword", "Face the blow",
                "Hold Use before impact. The longsword absorbs 60% of a hit from the front. Watch your flanks.", "start").at(-66, -58)
                .grid("Steel longsword", ".s.", ".s.", "sls").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("minecraft:zombie_head|Facing you", "steel_longsword|Hold Use", "minecraft:shield|60% blocked");
        g.step("quick", "steel_rapier", "Trade guard for quick cuts",
                "The rapier makes two thrusts a second. Hold Use for a lighter 35% frontal parry.", "parry").at(-132, -58)
                .grid("Steel rapier", "..s", ".s.", "l..").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather");
        g.step("heavy", "steel_greatsword", "Free your offhand",
                "Put away your shield before a two-handed swing. A torch is fine. Keep facing the mob until the blow lands.", "start").at(-66, 58)
                .grid("Steel greatsword", ".s.", "sss", "sls").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("minecraft:torch|Offhand", "steel_greatsword|Attack", "minecraft:clock|7 ticks", "minecraft:zombie_head|Hit");
        g.step("combo", "minecraft:clock", "Time a second swing",
                "Click again in the last four ticks of the swing to queue a follow-up. A combo finisher hits 25% harder.", "heavy").at(-132, 58)
                .flow("steel_greatsword|First swing", "minecraft:clock|Last 4 ticks", "steel_greatsword|Finish")
                .flow("steel_twinblade|First", "steel_twinblade|Second", "steel_twinblade|Finish");
        g.step("cyclone", "steel_twinblade", "Cyclone",
                "Use the Twinblade in a crowd. Three spins pull nearby mobs inward. The art takes six seconds to return.", "start").at(0, -84)
                .grid("Steel twinblade", ".ss", ".l.", "ss.").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("steel_twinblade|Use", "minecraft:zombie_head|3 blocks", "minecraft:clock|3 spins");
        g.step("ring", "minecraft:zombie_head", "Stand in the middle",
                "For Cyclone, mobs on every side can be caught. The spinning blade draws them toward your position.", "cyclone").at(0, -150)
                .scene("Cyclone · overhead", "..z..", ".z.z.", "z.p.z", ".z.z.", "..z..")
                .key('z', "minecraft:zombie_head|Mobs").key('p', "steel_twinblade|Stand here");
        g.step("slam", "steel_earthbreaker", "Leap Slam",
                "Use to leap forward. The landing hits hardest at the center and fades toward the edge. Wait 10s to repeat.", "start").at(0, 84)
                .grid("Steel earthbreaker", "sss", "sis", ".ii").key('s', "steel_ingot|Steel").key('i', "minecraft:stick|Stick")
                .flow("steel_earthbreaker|Leap", "minecraft:feather|Land", "minecraft:zombie_head|3.5 blocks");
        g.step("dash", "steel_nodachi", "Iaido",
                "Use to dash along a clear path. Watch the marked mobs take the cut four ticks after the dash ends.", "start").at(68, 0)
                .grid("Steel nodachi", "..s", ".ss", "l..").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("steel_nodachi|Dash", "minecraft:zombie_head|Mark", "minecraft:clock|Delay", "minecraft:clock|8s cooldown");
        g.step("wave", "steel_moonblade", "Crescent",
                "Use to send a wave along level ground. It passes through mobs for up to 12 blocks and stops at walls.", "dash").at(132, 0)
                .grid("Steel moonblade", "ss.", "..s", "ls.").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("steel_moonblade|Wave", "minecraft:zombie_head|First mob", "minecraft:zombie_head|Second mob", "minecraft:stone_bricks|Stops");
        g.step("pull", "steel_kusarigama", "Chain Lash",
                "Use to draw the first mob in a clear line toward you. It reaches nine blocks. The chain resets in six seconds.", "start").at(68, -68)
                .grid("Steel kusarigama", "ss.", "..s", "nn.").key('s', "steel_ingot|Steel").key('n', "minecraft:iron_nugget|Iron nugget")
                .flow("minecraft:zombie_head|Mob", "minecraft:iron_chain|Pull in", "steel_kusarigama|Follow up");
        g.step("jab", "steel_katar", "Flurry",
                "Face the nearest mob and Use for five fast jabs and a finishing knockback. Five seconds until the next flurry.", "start").at(68, 68)
                .grid("Steel katar", "s.s", "sls", "...").key('s', "steel_ingot|Steel").key('l', "minecraft:leather|Leather")
                .flow("steel_katar|Use", "minecraft:zombie_head|Five jabs", "minecraft:feather|Push away");
    }


    private static void range(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_range", "Survival", "Ranged gear", "patchwork_carbine");
        g.step("start", "minecraft:crafting_table", "Match the hotbar icons",
                "Craft a weapon and its matching stack. Carry spare rounds in your inventory for the next mob encounter.").at(0, 0)
                .flow("light_round|Light rounds", "rust_midge|20 loaded", "warden_pistol|12 loaded")
                .flow("rifle_round|Rifle rounds", "patchwork_carbine|10 loaded", "longhorn_rifle|6 loaded")
                .flow("buckshot_shell|Buckshot", "thunderpipe|2 loaded");
        g.step("midge", "rust_midge", "Rust Midge",
                "Hold Attack for repeated shots. A full Rust Midge holds 20 Light Rounds. Craft three batches of eight.", "start").at(-68, -62)
                .grid("Rust Midge", "cci", ".li", "...").key('c', "minecraft:copper_ingot|Copper")
                .key('i', "minecraft:iron_ingot|Iron").key('l', "minecraft:lever|Lever")
                .flow("light_round|24 crafted", "rust_midge|20 loaded", "light_round|4 spare");
        g.step("light", "light_round", "Eight Light Rounds",
                "Several weapons draw from this stack. Check the spare counter near the hotbar when you switch.", "midge").at(-134, -62)
                .grid("Eight Light Rounds", ".c.", ".l.", ".g.").key('c', "minecraft:copper_ingot|Copper")
                .key('l', "lead_nugget|Lead nugget").key('g', "minecraft:gunpowder|Gunpowder")
                .flow("rust_midge|20 max", "warden_pistol|12 max", "riveter_smg|30 max");
        g.step("warden", "warden_pistol", "Keep a hand free",
                "The Warden Pistol uses one hand. Tap Attack for one shot. Keep your other hand empty to practice aiming.", "light").at(-198, -62)
                .grid("Warden Pistol", "iii", ".lb", "...").key('i', "minecraft:iron_ingot|Iron")
                .key('l', "minecraft:lever|Lever").key('b', "brass_ingot|Brass");
        g.step("pair", "warden_pistol", "One in each hand",
                "With a one-handed pair, Attack fires the main hand and Use fires the other. Reload one at a time.", "warden").at(-198, 0)
                .flow("warden_pistol|Main hand", "minecraft:zombie_head|Attack")
                .flow("warden_pistol|Offhand", "minecraft:zombie_head|Use")
                .flow("light_round|R · main", "minecraft:clock|Wait", "light_round|R · offhand");
        g.step("carbine", "patchwork_carbine", "Patchwork Carbine",
                "Tap Attack for one shot per press. Carry Rifle Rounds. The starting capacity is ten.", "start").at(-68, 0)
                .grid("Patchwork Carbine", "iii", "plc", "...").key('i', "minecraft:iron_ingot|Iron")
                .key('p', "minecraft:oak_planks|Any planks").key('l', "minecraft:lever|Lever").key('c', "minecraft:copper_ingot|Copper");
        g.step("rounds", "rifle_round", "Four Rifle Rounds",
                "Two batches supply a Longhorn with two left. Three batches supply a Patchwork Carbine with two left.", "carbine").at(-134, 0)
                .grid("Four Rifle Rounds", ".b.", ".l.", ".g.").key('b', "brass_nugget|Brass nugget")
                .key('l', "lead_nugget|Lead nugget").key('g', "minecraft:gunpowder|Gunpowder")
                .flow("rifle_round|12 crafted", "patchwork_carbine|10 loaded", "rifle_round|2 spare");
        g.step("pipe", "thunderpipe", "Thunderpipe",
                "Watch the counter during a reload. The Thunderpipe takes one Buckshot Shell at a time, up to two.", "start").at(-68, 64)
                .grid("Thunderpipe", "ii.", "plp", "...").key('i', "minecraft:iron_ingot|Iron")
                .key('p', "minecraft:oak_planks|Any planks").key('l', "minecraft:lever|Lever")
                .flow("buckshot_shell|First shell", "buckshot_shell|Second", "thunderpipe|Full");
        g.step("shell", "buckshot_shell", "Four Buckshot Shells",
                "A single batch covers two full Thunderpipe reloads.", "pipe").at(-134, 64)
                .grid("Four shells", "plp", "pgp", ".b.").key('p', "minecraft:paper|Paper")
                .key('l', "lead_nugget|Lead nugget").key('g', "minecraft:gunpowder|Gunpowder").key('b', "brass_nugget|Brass nugget");
        g.step("keys", "minecraft:spyglass", "Read the hotbar",
                "Hold Use to aim at a mob, Attack to fire. H inspects and R reloads by default. Check Controls if rebound.", "start").at(68, 0)
                .flow("patchwork_carbine|Hold Use", "minecraft:zombie_head|Attack")
                .flow("minecraft:spyglass|H · inspect", "rifle_round|R · reload", "minecraft:clock|Wait");
        g.step("empty", "minecraft:clock", "Hear a click?",
                "Press Attack again on an empty weapon to reload if you carry its rounds. Check the tooltip for the right kind.", "keys").at(134, -60)
                .flow("patchwork_carbine|0 loaded", "rifle_round|4 carried", "minecraft:clock|Reload", "patchwork_carbine|4 loaded");
        g.step("fit", "extended_magazine", "Change a part",
                "Craft a compatible weapon with a single attachment. Open the fitting guide for slot swaps and recovery.", "keys").at(134, 0)
                .flow("rust_midge|20 loaded", "extended_magazine|Fit", "rust_midge|30 max")
                .jump("kit_fit", "start");
        g.step("beam", "beam_pistol", "Try an energy weapon",
                "A Beam Pistol reloads from charged cells in your inventory. It holds eight pulses at 400 JE each.", "keys").at(134, 60)
                .grid("Beam Pistol", "ssm", ".ab", "...").key('s', "steel_ingot|Steel").key('m', "minecraft:amethyst_shard|Amethyst")
                .key('a', "advanced_circuit|Adv. circuit").key('b', "brass_ingot|Brass")
                .flow("energy_cell|3,200 JE", "beam_pistol|R · reload", "beam_pistol|8 pulses")
                .jump("kit_fit", "cell");
    }

    private static void refit(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "kit_fit", "Survival", "Parts & cells", "long_scope");
        g.step("start", "minecraft:crafting_table", "Use an empty grid",
                "Place just a compatible weapon and one new part anywhere in the grid. Take the result. Loaded rounds stay.").at(0, 0)
                .flow("rust_midge|Weapon", "extended_magazine|One part", "minecraft:crafting_table|Combine", "rust_midge|Fitted")
                .flow("patchwork_carbine|Weapon", "iron_bayonet|One part", "minecraft:crafting_table|Combine", "patchwork_carbine|Fitted");
        g.step("extra", "extended_magazine", "Increase capacity",
                "An Extended Magazine adds 50% capacity and 15% reload time. Reload after fitting to fill the extra space.", "start").at(-66, 0)
                .grid("Extended Magazine", ".i.", ".b.", ".i.").key('i', "minecraft:iron_ingot|Iron").key('b', "brass_ingot|Brass")
                .flow("rust_midge|20 max", "extended_magazine|Fit", "rust_midge|30 max")
                .flow("patchwork_carbine|10 max", "extended_magazine|Fit", "patchwork_carbine|15 max");
        g.step("swap", "speed_magazine", "Swap in the same slot",
                "The Speed Magazine cuts reload time by 35%. When you swap, the old part stays in the crafting grid.", "extra").at(-132, 0)
                .grid("Speed Magazine", ".b.", ".s.", ".b.").key('b', "brass_ingot|Brass").key('s', "minecraft:slime_ball|Slimeball")
                .flow("rust_midge|Extended", "speed_magazine|Install", "extended_magazine|Take back");
        g.step("remove", "minecraft:shears", "Recover the last part",
                "Craft the fitted weapon with shears. Take the result, then collect the last part and the shears. Repeat.", "swap").at(-198, 0)
                .flow("rust_midge|Fitted", "minecraft:shears|Add shears", "rust_midge|Take result")
                .flow("speed_magazine|Left behind", "minecraft:shears|Reusable");
        g.step("close", "iron_bayonet", "Use the grip slot",
                "Fit this to a Patchwork Carbine. A bayonet replaces its grip. Press V by default to use it on a nearby mob.", "start").at(-68, -68)
                .grid("Iron Bayonet", ".i.", ".n.", "...").key('i', "minecraft:iron_ingot|Iron").key('n', "minecraft:iron_nugget|Iron nugget")
                .flow("patchwork_carbine|Carbine", "iron_bayonet|Fit", "minecraft:zombie_head|V · nearby");
        g.step("scope", "longhorn_rifle", "Find an optic slot",
                "Try the Longhorn Rifle for a sight. Its optic slot takes one scope, reflex sight or laser at a time.", "start").at(0, -68)
                .grid("Longhorn Rifle", "iib", "pl.", "...").key('i', "minecraft:iron_ingot|Iron").key('b', "brass_ingot|Brass")
                .key('p', "minecraft:oak_planks|Any planks").key('l', "minecraft:lever|Lever")
                .flow("rifle_round|6 rounds", "longhorn_rifle|Longhorn", "medium_scope|Fit scope");
        g.step("zoom", "long_scope", "Choose the field of view",
                "Hold Use to look through a fitted scope. Keep a wider view with the Medium Scope.", "scope").at(-60, -130)
                .grid("Long Scope", "bsb", "...", "...").key('b', "brass_ingot|Brass").key('s', "minecraft:spyglass|Spyglass")
                .flow("minecraft:glass_pane|Swap center", "medium_scope|50% view", "long_scope|30% view");
        g.step("dot", "laser_sight", "Look for the red dot",
                "Fit a Laser Sight on the Longhorn or Riveter. The red dot marks where the weapon points.", "scope").at(60, -130)
                .grid("Laser Sight", "itm", "...", "...").key('i', "minecraft:iron_ingot|Iron")
                .key('t', "minecraft:redstone_torch|Red torch").key('m', "minecraft:amethyst_shard|Amethyst")
                .flow("longhorn_rifle|Longhorn", "laser_sight|Optic", "riveter_smg|Or Riveter");
        g.step("cell", "energy_cell", "Recharge a cell",
                "Charge cells at the station. Carry them when you reload a Beam Pistol. Empty cells stay in your inventory.", "start").at(72, 0)
                .grid("Energy Cell", ".c.", "grg", ".b.").key('c', "copper_cable|Copper cable")
                .key('g', "minecraft:glass_pane|Glass pane").key('r', "minecraft:redstone|Redstone").key('b', "brass_ingot|Brass")
                .flow("charging_station|Fill", "energy_cell|10,000 JE", "beam_pistol|25 total")
                .jump("kit_power", "start");
        g.step("rack", "cell_rack", "Charge six at once",
                "Connect power. Use a cell on a free cradle, then point to it and use an empty hand to take it back.", "cell").at(138, 0)
                .grid("Cell Rack", "sws", "sas", "sbs").key('s', "steel_plate|Steel plate").key('w', "copper_cable|Copper cable")
                .key('a', "advanced_circuit|Adv. circuit").key('b', "battery_box|Battery box");
        g.step("shelves", "basic_universal_cable", "Share the current",
                "The rack divides up to 1,024 JE per tick among cells still charging. Each can take at most 512 per tick.", "rack").at(200, -56)
                .scene("Two shelves · three cradles each", "ccc").tier("ccc").key('c', "energy_cell|Cell")
                .flow("basic_universal_cable|1,024 JE/t", "cell_rack|4 charging", "energy_cell|256 each");
        g.step("line", "minecraft:hopper", "Collect only full cells",
                "Point the side hopper into the rack. The hopper below takes only full cells. Feed power from the other side.", "rack").at(200, 56)
                .scene("Intake on the left", ".h.", "...").tier("irc", "...").tier("b..", "...")
                .key('i', "minecraft:hopper|Intake").key('h', "minecraft:hopper|Full only").key('r', "cell_rack|Rack")
                .key('b', "minecraft:barrel|Empty cells").key('c', "basic_universal_cable|Cable");
    }
}
