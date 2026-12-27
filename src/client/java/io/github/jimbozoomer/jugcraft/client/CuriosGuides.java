package io.github.jimbozoomer.jugcraft.client;

import java.util.List;

/** Working layouts for the Concordance and material alchemy. Costs shown are the bundled defaults. */
final class CuriosGuides {
    private CuriosGuides() {}

    static void add(GuideAtlas atlas) {
        circle(atlas);
        spire(atlas);
        brew(atlas);
        forge(atlas);
        relic(atlas);
        essence(atlas);
    }

    // The boundary and channel coordinates follow concordance/structure/lesser_circle.json.
    private static void circle(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_circle","Magic","Lesser Circle","circle_anchor");
        g.step("start","minecraft:compass","Learn Circle Lore","Understand First Light. Sneak-use a compass and calcite, then study either at the Lampwright's Bench.")
                .at(-162,0).flow("minecraft:compass|Examine","minecraft:calcite|Examine","lampwright_bench|Study one");
        firstLight(g,-162,-76);
        g.step("anchor","circle_anchor","Make one anchor","Choose a level 7×7 clearing. Put the anchor in the middle. Leave two blocks of air above it.","start")
                .at(-85,0).grid("Circle Anchor",".a.","gcg","sss")
                .key('a',"minecraft:amethyst_shard|Shard").key('g',"minecraft:gold_ingot|Gold")
                .key('c',"minecraft:compass|Compass").key('s',"minecraft:chiseled_stone_bricks|Chiseled").stock();
        g.step("posts","ley_pylon","Make four pylons","Each channel needs its own pylon. Place them yourself or have participants supply their own.","anchor")
                .at(-85,-76).grid("Repeat four times",".a.","clc","sss")
                .key('a',"minecraft:amethyst_shard|Shard").key('c',"minecraft:copper_ingot|Copper")
                .key('l',"minecraft:lapis_lazuli|Lapis").key('s',"minecraft:stone_bricks|Stone bricks").stock();
        g.step("stones","warding_stone","Make eight boundary stones","Craft twice. Four stones mark the diagonals and another four sit just beyond the pylons.","anchor")
                .at(-85,76).grid("Four Warding Stones","sas","aca","sas")
                .key('a',"minecraft:amethyst_shard|Shard").key('c',"minecraft:calcite|Calcite")
                .key('s',"minecraft:stone_bricks|Stone bricks").stock();
        g.step("plan","circle_anchor","Count out from the center","Switch to Top for an overhead plan. Each pylon sits two blocks from the anchor on the same level.","posts","stones")
                .at(0,0).scene("One level · leave the gaps","...w...",".w.p.w.",".......","wp.a.pw",".......",".w.p.w.","...w...")
                .key('a',"circle_anchor|Anchor").key('w',"warding_stone|Ward").key('p',"ley_pylon|Pylon").stock();
        g.step("charge","kindled_lantern","Fill every pylon","Pour Radiance with a Kindled Lantern or connect JE. Check all four. Each pylon holds 64 Ley Charge.","plan")
                .at(0,-80).flow("kindled_lantern|3 Radiance","ley_pylon|2 Ley")
                .flow("basic_universal_cable|1,000 JE","ley_pylon|1 Ley");
        g.step("check","minecraft:spyglass","Read the fault marks","Use the empty anchor with an empty hand. Check marked gaps, overhead space and pylon owners before offering.","plan")
                .at(0,80).flow("circle_anchor|Inspect","warding_stone|Boundary","ley_pylon|Supply");
        g.step("offer","minecraft:amethyst_shard","Choose a rite","Use each offering on the anchor, then use it empty-handed. Stay near. The leader can sneak-use to cancel.","charge","check")
                .at(83,0).flow("minecraft:bundle|Offerings","circle_anchor|Empty hand","ley_pylon|Draw / 2 s");
        g.step("wand","adept_wand","Adept's Attunement","Solo. Bring 6 Focus and 10 Ley per pylon. The upgraded wand keeps its inscription and gains a second branch.","offer")
                .at(134,-82).flow("initiate_wand|Wand","minecraft:amethyst_shard|4 shards","minecraft:gold_ingot|2 gold","minecraft:glowstone_dust|4 dust")
                .flow("circle_anchor|5 steps","adept_wand|12 capacity");
        g.step("vigil","minecraft:glow_berries","Lumen Vigil","Use light level 7 or less. Two people need 4 Focus each and the circle needs 3 Ley per pylon.","offer")
                .at(158,-14).flow("minecraft:glow_berries|4 berries","circle_anchor|Start","minecraft:player_head|Join in 30 s")
                .flow("minecraft:shield|Shield 2 min","minecraft:spectral_arrow|Reveal 1 min");
        g.step("root","rooted_thallite_foundation","Root and Rivet","Solo. Bring 6 Focus and 8 Ley per pylon. Turn a Thallite Plate into the base for a Crucible Stand.","offer")
                .at(154,55).flow("thallite_plate|1 plate","minecraft:copper_ingot|4 copper","mendvetch|4 Mendvetch")
                .flow("circle_anchor|4 steps","rooted_thallite_foundation|Foundation","crucible_stand|Stand");
        g.step("spire","spire_heart","Light a Concord Spire","At Master rank, raise a Spire Heart nearby. Its crown needs a separate Kindling rite at this circle.","offer")
                .at(91,108).flow("spire_heart|Heart","circle_anchor|Within 12","lumen_sconce|Crown").jump("arc_spire","start");
    }

    private static void spire(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_spire","Magic","Concord Spire","spire_heart");
        g.step("start","spire_heart","A Master's project","Understand Circle Lore first. Craft a Spire Heart and pick a site within 12 blocks of a working Lesser Circle.")
                .at(-173,0).grid("Spire Heart","gag","scs","sss")
                .key('g',"minecraft:gold_ingot|Gold").key('a',"minecraft:amethyst_shard|Shard")
                .key('s',"minecraft:polished_deepslate|Polished").key('c',"circle_anchor|Anchor").jump("arc_circle","plan");
        g.step("choose","minecraft:compass","Pick a field","Sneak-use the unfounded heart empty-handed to cycle designs. Master the matching study, then use to found.","start")
                .at(-108,0).flow("kindled_lantern|First Light","lumen_sconce|Lantern")
                .flow("minecraft:wheat|Verdant","minecraft:flowering_azalea|Growth")
                .flow("astrolabe|Celestial","minecraft:lightning_rod|Star");
        g.step("base","ley_pylon","Foundation · four corners","Set wards on the corners and pylons halfway along each edge. Inspect the heart empty-handed for missing parts.","choose")
                .at(-44,0).scene("5×5 footing","w.p.w",".....","p.h.p",".....","w.p.w")
                .key('w',"warding_stone|Ward").key('h',"spire_heart|Heart").key('p',"ley_pylon|Pylon").stock();
        g.step("shaft","minecraft:polished_deepslate","Shaft · three courses","Stack three polished deepslate above the heart. Perform your branch's practice twice during this phase.","base")
                .at(18,0).scene("Cycle layers · Lantern example","w.p.w",".....","p.h.p",".....","w.p.w")
                .tier(".....",".....","..s..",".....",".....").tier(".....",".....","..s..",".....",".....")
                .tier(".....",".....","..s..",".....",".....").tier(".....",".....","..g..",".....",".....")
                .tier(".....",".....","..l..",".....",".....")
                .key('w',"warding_stone|Ward").key('p',"ley_pylon|Pylon").key('h',"spire_heart|Heart")
                .key('s',"minecraft:polished_deepslate|Shaft").key('g',"minecraft:glowstone|Crown").key('l',"lumen_sconce|Top");
        crown(g,"lamp","Lantern","First Light","rituals","Lights dark outdoor spaces within 24 blocks.",
                "minecraft:glowstone|Glowstone","lumen_sconce|Sconce","minecraft:glowstone_dust|4 dust",8,-34,-86);
        crown(g,"green","Verdant","Verdant Husbandry","cultivations","Encourages growth within 16 blocks.",
                "minecraft:moss_block|Moss","minecraft:flowering_azalea|Azalea","minecraft:bone_meal|8 bone meal",6,18,92);
        crown(g,"star","Star","Celestial Attunement","observations","Restores Focus and reveals foes within 24.",
                "minecraft:amethyst_block|Amethyst","minecraft:lightning_rod|Rod","minecraft:glow_ink_sac|2 glow ink",8,78,-86);
        g.step("rite","circle_anchor","Crown · kindle it","After fitting the crown, use the nearby Lesser Circle. One keeper needs 8 Focus and 12 Ley per circle pylon.","shaft")
                .at(87,0).flow("minecraft:glowstone_dust|8 dust","minecraft:gold_ingot|2 gold","minecraft:ender_pearl|1 pearl")
                .flow("circle_anchor|6 steps","spire_heart|Kindling");
        g.step("supply","minecraft:hopper","Sustain three days running","Feed your crown's daily item into the heart and keep its own pylons charged. Keep paying after it lights.","rite")
                .at(155,0).flow("minecraft:hopper|Supply","spire_heart|Heart","ley_pylon|Daily Ley");
        g.step("team","minecraft:player_head","Attend once a week","Sneak-use a founded heart empty-handed to share with your party. Members can help with upkeep and practice.","supply")
                .at(145,78).flow("spire_heart|Share","minecraft:player_head|Help","minecraft:clock|Every 7 days");
    }

    private static void crown(PictureGuide g,String id,String name,String study,String practice,String effect,
                              String base,String tip,String upkeep,int ley,int x,int y) {
        g.step(id,tip.substring(0,tip.indexOf('|')),name+" Crown",
                        "Master "+study+". Complete two "+practice+". "+effect,"shaft")
                .at(x,y).scene("Above the shaft","s").tier("b").tier("t")
                .key('s',"minecraft:polished_deepslate|Shaft top").key('b',base).key('t',tip)
                .flow(upkeep,"ley_pylon|"+ley+" Ley","minecraft:clock|Each day");
    }

    private static void firstLight(PictureGuide g,int x,int y) {
        g.step("light","lampwright_bench","First Light · field or lab","Sneak-use a luminous sample in darkness, light 4 or less. Study it here or examine three kinds in the dark.","start")
                .at(x,y).grid("Lampwright's Bench","cac","ppp","s.s")
                .key('a',"minecraft:amethyst_shard|Shard").key('c',"minecraft:copper_ingot|Copper")
                .key('p',"minecraft:oak_planks|Planks").key('s',"minecraft:stick|Stick")
                .flow("minecraft:amethyst_shard|Shard","minecraft:glow_berries|Berries","minecraft:glow_ink_sac|Glow ink");
    }

    // Mixture applies one heat band to each stir. Keep water, raw ingredients and bottle order explicit.
    private static void brew(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_brew","Magic","Alembic Arts","crucible");
        g.step("start","lampwright_bench","Unlock the Alembic Arts","After First Light, sneak-use these three specimens in turn, then study one at the bench.")
                .at(-155,0).flow("minecraft:sugar|Sugar","minecraft:dried_kelp|Dried kelp","minecraft:honeycomb|Honeycomb","lampwright_bench|Study one");
        firstLight(g,-155,-76);
        g.step("pot","crucible","Build a crucible","Place it over a heat source and let it settle. Use it empty-handed to check the batch.","start")
                .at(-85,0).grid("Alembic Crucible","c.c","ckc","bbb")
                .key('c',"minecraft:copper_ingot|Copper").key('k',"minecraft:cauldron|Cauldron")
                .key('b',"minecraft:bricks|Bricks").stock();
        g.step("heat","minecraft:campfire","Pick one setup","Cold protects Rime. Magma warms, a lit campfire runs hot. Direct fire or lava can spoil delicate brews.","pot")
                .at(-85,-78).scene("Three heat sources","s.m.f").tier("c.c.c")
                .key('c',"crucible|Crucible").key('s',"minecraft:stone|Cold · 20")
                .key('m',"minecraft:magma_block|Warm · 60").key('f',"minecraft:campfire|Hot · 120");
        g.step("water","minecraft:potion","Start with water","One water bottle gives one dose. A bucket adds three. More water spreads the same ingredients over more doses.","pot")
                .at(-85,81).flow("minecraft:potion|Water bottle","crucible|1 part")
                .flow("minecraft:water_bucket|Water bucket","crucible|3 parts","minecraft:glass_bottle|6 max");
        g.step("stir","stirring_rod","Brew one dose","Use one water bottle, then add raw ingredients. Stir with a stick or rod at least half a second apart.","heat","water")
                .at(-14,0).flow("minecraft:potion|Water","minecraft:bundle|Add raw","minecraft:stick|Stir")
                .flow("minecraft:glass_bottle|Drink","draught|Draught")
                .flow("minecraft:bowl|Apply","salve|Salve");
        g.step("cold","minecraft:snowball","Winter Brine · cold","Start cold and keep it cold. Three stirs clear the Frostward threshold. A warmer stir melts Rime.","stir")
                .at(22,-100).flow("minecraft:potion|1 water","minecraft:snowball|3 snowballs","stirring_rod|3 cold","minecraft:glass_bottle|Bottle")
                .flow("draught|Frostward","frost_horn|Glacier Hall").jump("trip_lairs","glacier");
        g.step("warm","mendvetch","Stillroot Poultice · warm","Use a bowl at the end for a healing salve. Use on a creature or sneak-use to heal yourself.","stir")
                .at(92,-62).flow("minecraft:potion|1 water","mendvetch|2 Mendvetch","stirring_rod|4 warm","minecraft:bowl|Bowl")
                .flow("salve|Regen II","minecraft:player_head|Sneak-use");
        g.step("kiln","minecraft:sugar","Kiln Draught · hot","Wait for the hot band at 90 or more. Bottle for Fire Resistance. At 160 the batch starts to sear.","stir")
                .at(105,12).flow("minecraft:potion|1 water","minecraft:sugar|2 sugar","stirring_rod|2 hot","minecraft:glass_bottle|Bottle")
                .flow("draught|Drink","minecraft:magma_block|Fire resist");
        g.step("vision","minecraft:glowstone_dust","Night vision · hot","Two hot stirs pull out enough Radiance for about 72 seconds of Night Vision.","stir")
                .at(81,85).flow("minecraft:potion|1 water","minecraft:glowstone_dust|1 dust","stirring_rod|2 hot","minecraft:glass_bottle|Bottle");
        g.step("test","assay_glass","Sample a batch","A spoon checks heat and murk. Use an Assay Glass to see dissolved amounts. Mastery predicts the effects.","stir")
                .at(2,111).flow("sampling_spoon|Heat","assay_glass|Properties","draught|3 outcomes");
        g.step("record","formula","Record before bottling","Use a blank formula on a fresh batch that would give an effect. It remembers ingredients and heat per stir.","vision")
                .at(161,83).flow("minecraft:paper|Paper","minecraft:ink_sac|Ink","minecraft:glass_bottle|Bottle","formula|Blank")
                .flow("formula|Blank","crucible|Before draw","formula|Written");
        g.step("repeat","crucible_stand","Make another batch","Use the formula. Pipe in water. Feed items and bottles by hopper. Sneak-use empty-handed to stop.","record")
                .at(161,-39).scene("Powered stand under the pot","s").tier("c").tier("h")
                .key('s',"crucible_stand|Power stand").key('c',"crucible|Crucible").key('h',"minecraft:hopper|Supplies")
                .jump("arc_circle","root");
    }

    private static void forge(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_forge","Magic","Runesmithing","resonant_ring");
        g.step("start","minecraft:flint","Study smithing stock","After First Light, sneak-use three different samples. Study one at the Lampwright's Bench for Runesmithing.")
                .at(-161,0).flow("minecraft:flint|Flint","minecraft:lapis_lazuli|Lapis","minecraft:iron_nugget|Iron nugget","lampwright_bench|Study one");
        firstLight(g,-161,-75);
        g.step("bench","artificer_bench","Forge a Resonant Ring","Use ingots on the bench with 8 Focus. Choose a metal for its base capacity. Quality also changes capacity.","start")
                .at(-85,0).grid("Artificer's Bench","iai","sbs","s.s")
                .key('i',"minecraft:iron_ingot|Iron").key('a',"minecraft:amethyst_shard|Shard")
                .key('s',"minecraft:smooth_stone|Smooth stone").key('b',"minecraft:smithing_table|Smithing").stock();
        g.step("metals","minecraft:copper_ingot","One gem, one rune","Copper and iron both have one socket and one rune slot. Random properties also use capacity.","bench")
                .at(-81,-76).flow("minecraft:copper_ingot|4 copper","resonant_ring|4 capacity")
                .flow("minecraft:iron_ingot|4 iron","resonant_ring|5 capacity");
        g.step("rare","minecraft:gold_ingot","Two rune slots","Gold has two gem sockets. Netherite has three. Both accept the Rune of Radiance.","bench")
                .at(-81,78).flow("minecraft:gold_ingot|4 gold","resonant_ring|7 capacity")
                .flow("minecraft:netherite_ingot|1 netherite","resonant_ring|9 capacity");
        g.step("hands","resonant_ring","Two hands at the bench","Ring in main hand, enhancement in off-hand. Leave the off-hand empty to inspect first.","bench")
                .at(0,0).flow("resonant_ring|Main hand","minecraft:emerald|Off-hand","artificer_bench|Use bench");
        g.step("rune","minecraft:obsidian","Inscribe a rune","Each inscription costs 4 Focus and its ingredient. Numbers below are the capacity each uses.","hands")
                .at(33,-92).flow("minecraft:sugar|Speed · 2","minecraft:obsidian|Armor · 3")
                .flow("minecraft:golden_carrot|Health · 2","minecraft:glowstone_dust|Arcane · 2");
        g.step("gem","minecraft:emerald","Socket a gem","Fit one gem per free socket if capacity allows. Off-hand shears return the most recent gem intact.","hands")
                .at(94,-39).flow("minecraft:emerald|Luck · 1","minecraft:lapis_lazuli|Armor · 1","minecraft:quartz|Attack · 1")
                .flow("minecraft:diamond|Health · 2","minecraft:amethyst_shard|Arcane · 2","minecraft:shears|Take out");
        g.step("roll","minecraft:redstone","Change the random bonuses","Use redstone and 6 Focus to reroll random properties. Your metal, quality, runes, gems, bond and wear stay.","hands")
                .at(97,39).flow("resonant_ring|Main hand","minecraft:redstone|Off-hand","artificer_bench|Reforge");
        g.step("bond","minecraft:lead","Reserve it for yourself","Use a lead and 10 Focus to bind the ring. Gain one capacity. Only you get its bonuses until unbound.","hands")
                .at(32,99).flow("resonant_ring|Main hand","minecraft:lead|Off-hand","artificer_bench|Toggle bond");
        g.step("wear","minecraft:iron_ingot","Keep a ring working","Equip a ring slot. Wear costs one point per 30 seconds. Repair dull rings with their matching metal.","hands")
                .at(-25,143).flow("resonant_ring|Dull iron","minecraft:iron_ingot|Off-hand","artificer_bench|Repair");
        g.step("salvage","minecraft:flint","Salvage destroys the ring","Use flint in the off-hand twice within 10 seconds. Recover gems and two ingots, or gems alone for netherite.","wear")
                .at(-104,146).flow("minecraft:flint|Use once","minecraft:flint|Confirm","minecraft:emerald|Gems back");
    }

    // Charge, slot and activation conditions are independent. Inventory storage alone never invokes a relic.
    private static void relic(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_relic","Magic","Relics & shrines","reliquary_shrine");
        g.step("start","minecraft:nautilus_shell","Learn Relic Lore","After First Light, sneak-use two different old treasures. Study one at a Lampwright's Bench.")
                .at(-160,0).flow("minecraft:nautilus_shell|Shell","minecraft:ender_eye|Eye","lampwright_bench|Study one");
        firstLight(g,-160,-72);
        g.step("build","reliquary_shrine","Set up a shrine","Only the keeper and their party may install, charge and recover relics at this shrine.","start")
                .at(-84,0).grid("Reliquary Shrine","cac","sls","sss")
                .key('c',"minecraft:candle|Candle").key('a',"minecraft:amethyst_block|Amethyst")
                .key('s',"minecraft:polished_blackstone|Polished").key('l',"minecraft:lodestone|Lodestone").stock();
        g.step("supply","ley_pylon","Bring Ley Charge","Put a charged pylon within two blocks. One Ley supplies four relic charge. Add more pylons for reserves.","build")
                .at(-68,76).scene("Two pylons in reach","p.s.p")
                .key('p',"ley_pylon|Pylon").key('s',"reliquary_shrine|Shrine")
                .flow("kindled_lantern|Pour","ley_pylon|1 Ley","reliquary_shrine|4 charge").jump("arc_circle","charge");
        g.step("install","wardlight","Install or recharge","Use a lantern or stone on an empty shrine to install it. Let it charge, then take it back empty-handed.","supply")
                .at(17,53).flow("wardlight|Lantern","reliquary_shrine|Install","minecraft:clock|8 charge/s")
                .flow("hearthstone|Stone","reliquary_shrine|Install","minecraft:clock|8 charge/s");
        g.step("lantern","wardlight","Wardlight Lantern","Reveal hostiles within 12 blocks in your off-hand. Install for 24 blocks. One charge per pulse.","install")
                .at(86,98).grid("Capacity 64","gag","ala","gag")
                .key('g',"minecraft:gold_nugget|Gold nugget").key('a',"minecraft:amethyst_shard|Shard").key('l',"minecraft:lantern|Lantern")
                .flow("wardlight|Off-hand","minecraft:spectral_arrow|Reveal");
        g.step("stone","hearthstone","Hearthstone","Binds on first service. As a necklace it mends after 10 calm seconds. Installed, it heals allies within 8.","install")
                .at(142,35).grid("Capacity 48",".s.","shs",".b.")
                .key('s',"minecraft:string|String").key('h',"minecraft:heart_of_the_sea|Sea heart").key('b',"minecraft:blaze_powder|Blaze powder")
                .flow("hearthstone|Necklace","minecraft:golden_apple|Recover");
        g.step("held","stormglass","Charge in hand","Use a relic on an occupied shrine to refill it. Orb and circlet can also charge at an empty shrine.","supply")
                .at(-22,-28).flow("stormglass|Orb","reliquary_shrine|Refill")
                .flow("owlsight_circlet|Circlet","reliquary_shrine|Refill");
        g.step("orb","stormglass","Stormglass Orb","Take it into the open. Keep it in your main hand with sky overhead for a burst of speed every two seconds.","held")
                .at(20,-112).grid("Capacity 32","pgp","grg","pgp")
                .key('p',"minecraft:prismarine_shard|Prismarine").key('g',"minecraft:glass|Glass").key('r',"minecraft:lightning_rod|Rod")
                .flow("stormglass|Main hand","minecraft:rabbit_foot|Speed");
        g.step("circlet","owlsight_circlet","Owlsight Circlet","Wear it in your head slot at night. The world outside must be dark for Night Vision to pulse.","held")
                .at(100,-74).grid("Capacity 32","geg","g.g","...")
                .key('g',"minecraft:gold_ingot|Gold").key('e',"minecraft:ender_eye|Eye")
                .flow("owlsight_circlet|Head","minecraft:ender_eye|Night Vision");
        g.step("diagnose","minecraft:spyglass","A quiet relic?","Run /jugcraft concordance relics. It checks slots, charge, bonds and conditions for every relic you carry.","build")
                .at(-84,-94).flow("minecraft:bundle|Check slot","ley_pylon|Charge","minecraft:clock|Conditions");
    }

    // The two workshop inventories look alike but the star moves essence in opposite directions.
    private static void essence(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_essence","Magic","Essence workshops","collector_mk1");
        g.step("start","dark_matter","From coal to Dark Matter","Craft eight Aeternalis Fuel around a diamond block. The two branches show the fuel and the dust it needs.")
                .at(-100,0).grid("One Dark Matter","fff","fdf","fff")
                .key('f',"aeternalis_fuel|Aeternalis").key('d',"minecraft:diamond_block|Diamond").stock();
        g.step("dust","low_covalence_dust","Mix covalence dust","Each pair crafts four dust. Match the grade to the fuel recipe.","start")
                .at(-166,-84).flow("minecraft:cobblestone|Cobble","minecraft:charcoal|Charcoal","low_covalence_dust|4 low")
                .flow("minecraft:iron_ingot|Iron","minecraft:redstone|Redstone","medium_covalence_dust|4 medium")
                .flow("minecraft:diamond|Diamond","minecraft:lapis_lazuli|Lapis","high_covalence_dust|4 high");
        g.step("fuel","aeternalis_fuel","Refine fuel by hand","Each row makes one. Start with ordinary coal and move down the three recipes.","start")
                .at(-166,84).flow("minecraft:coal|4 coal","low_covalence_dust|1 low","alchemical_coal|Alchemical")
                .flow("alchemical_coal|2 alchemical","medium_covalence_dust|1 medium","mobius_fuel|Mobius")
                .flow("mobius_fuel|2 Mobius","high_covalence_dust|1 high","aeternalis_fuel|Aeternalis");
        g.step("sun","collector_mk1","Capture daylight","Leave sky above the collector. It needs daylight of at least 12. Stored essence can still leave at night.","start")
                .at(-28,-51).grid("Collector I","glg","odo","ofo")
                .key('g',"minecraft:glass|Glass").key('l',"minecraft:glowstone|Glowstone")
                .key('o',"minecraft:obsidian|Obsidian").key('d',"dark_matter|Dark Matter").key('f',"minecraft:furnace|Furnace").stock();
        g.step("target","condenser_mk1","Keep a target sample","Place one approved item in Target by hand. The condenser keeps that real sample and pays for each copy.","start")
                .at(-28,51).grid("Condenser I","odo","dcd","odo")
                .key('o',"minecraft:obsidian|Obsidian").key('d',"dark_matter|Dark Matter").key('c',"minecraft:chest|Chest").stock();
        g.step("layout","minecraft:stone","Try making stone","Set the collector to Charge. Touch the two machines face to face. Place a stone in Target and wait for copies.","sun","target")
                .at(40,0).scene("Side by side","cd")
                .key('c',"collector_mk1|Collector").key('d',"condenser_mk1|Condenser")
                .flow("minecraft:stone|Target","condenser_mk1|Spend","minecraft:stone|Copy");
        g.step("star","klein_star_1","Carry a charge","Dock a star in a collector to charge it after nearby consumers. Move it to a condenser to supply essence.","sun")
                .at(20,-114).grid("First Klein Star","glg","ldl","glg")
                .key('g',"minecraft:gold_ingot|Gold").key('l',"minecraft:lapis_lazuli|Lapis").key('d',"dark_matter|Dark Matter")
                .flow("collector_mk1|Charge","klein_star_1|Carry","condenser_mk1|Supply");
        g.step("mode","mobius_fuel","Switch to fuel upgrades","Pick a stop tier and insert coal. Each step spends essence. Return to Charge to resume exports.","star")
                .at(112,-114).flow("minecraft:coal|Coal","alchemical_coal|Alchemical","mobius_fuel|Mobius","aeternalis_fuel|Aeternalis");
        g.step("inputs","minecraft:cobblestone","Mind the dissolve slots","Shift-click sends ordinary items to the condenser's dissolve slots. Only put in stacks you want to spend.","target")
                .at(18,117).flow("minecraft:cobblestone|Spare blocks","condenser_mk1|Dissolve","minecraft:stone|Make target")
                .flow("klein_star_1|Star supply","condenser_mk1|Keep star");
        g.step("sides","minecraft:hopper","Separate intake and output","Feed spare blocks from above or the sides. Take finished copies below. The star and sample stay manual.","inputs")
                .at(107,116).scene("Side view · hoppers point down",".h.").tier(".d.").tier(".h.")
                .key('h',"minecraft:hopper|Hopper").key('d',"condenser_mk1|Condenser");
        g.step("pause","minecraft:lever","Stop the line","Pause the machine or power it with redstone to stop work and hopper transfers. Check sample and output space.","layout")
                .at(132,0).flow("minecraft:lever|Power","condenser_mk1|Paused","minecraft:hopper|Also paused");
        g.step("upgrade","minecraft:smithing_table","Upgrade at a smithing table","At the smithing table, combine high dust, the machine and Dark Matter. Upgrade one tier at a time.","layout")
                .at(81,58).flow("high_covalence_dust|Template","collector_mk1|Base","dark_matter|Addition","collector_mk2|Next tier")
                .flow("high_covalence_dust|Template","condenser_mk1|Base","dark_matter|Addition","condenser_mk2|Next tier");
        g.step("rates","collector_mk3","Match supply to demand","Per second in strong daylight above. Maximum output per second below, if you can pay for every copy.","upgrade")
                .at(169,63).flow("collector_mk1|1 essence","collector_mk2|4 essence","collector_mk3|16 essence")
                .flow("condenser_mk1|1 copy","condenser_mk2|8 copies");
    }
}
