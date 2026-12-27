package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import io.github.jimbozoomer.jugcraft.town.HalloweenQuests;

/** Field routes built from the same items players see in the world. No unlocks or teleport actions. */
final class AdventureGuides {
    private AdventureGuides() {}

    static void add(GuideAtlas atlas) {
        bells(atlas);
        lairs(atlas);
        pirates(atlas);
        graveyard(atlas);
        bloodMoon(atlas);
        calendar(atlas);
        harvest(atlas);
        halloween(atlas);
        errands(atlas);
        pumpkins(atlas);
        winter(atlas);
        signs(atlas);
        show(atlas);
    }

    // DreamStudyMenu, MeridianVisits and Hours. Compass positions match the view looking north.
    private static void bells(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_bells","Adventures","Mother of Bells","meridian_vesper_box");
        g.step("start","dream_folio","How to meet Vesper","Vesper watches the west bridge beneath Meridian. Start by crafting a Dream Folio.")
                .at(-168,0).flow("minecraft:book|Book","minecraft:compass|Compass","minecraft:amethyst_shard|Shard","dream_folio|Folio")
                .jump("reverie","folio");
        g.step("plinth","dream_study_plinth","Set up a Dream Study Plinth","Carry the folio. Place the plinth in the Overworld and use it with an empty hand.","start")
                .at(-112,-39).grid("Craft the plinth",".A.","CBC","SSS")
                .key('A',"minecraft:amethyst_shard|Amethyst").key('B',"minecraft:book|Book")
                .key('C',"minecraft:copper_ingot|Copper").key('S',"minecraft:stone|Stone");
        g.step("canvas","study_canvas","Pack spare canvases","Craft four canvases. Each finished lesson uses one. Keep room in your pack for the imprint.","start")
                .at(-112,39).flow("minecraft:paper|3 paper","minecraft:lapis_lazuli|1 lapis","minecraft:amethyst_shard|1 shard","study_canvas|4 canvases");
        g.step("reverie","oneiric_imprint","Earn an Oneiric Imprint","Choose Reverie during the Clockwork vision. For each symbol, press the next one in the cycle.","plinth","canvas")
                .at(-56,0).flow("dmt|DMT effect","dream_study_plinth|Reverie","oneiric_imprint|Imprint")
                .flow("minecraft:sunflower|Sun","minecraft:water_bucket|Wave","minecraft:oak_leaves|Leaf","minecraft:nether_star|Star","minecraft:sunflower|Sun");
        g.step("dial","meridian_dial","Craft a Dream Dial","Place it on land you can build on. Stand on solid ground in the Overworld during an active vision.","reverie")
                .at(0,0).grid("Dream Dial",".A.","BCB",".I.")
                .key('A',"minecraft:amethyst_shard|Amethyst").key('B',"brass_ingot|Brass")
                .key('C',"minecraft:clock|Clock").key('I',"oneiric_imprint|Imprint");
        g.step("market","meridian_tower_clock","Cross to Meridian","Use the dial once per Clockwork vision. You have up to three minutes. Follow the gold arch north.","dial")
                .at(56,0).plan("Market from above  ·  north at top","..D..","..G..","W.S.E",".....","..P..")
                .key('D',"meridian_dial|North dial").key('G',"meridian_brass_frame|Gold arch")
                .key('S',"minecraft:compass|Arrival").key('W',"meridian_telescope|Nella")
                .key('E',"meridian_mantel_clock|Brindle").key('P',"meridian_tea_service|Pip");
        g.step("trade","meridian_bearing","A stop at Brindle's counter","Bring a second imprint for Brindle on the east side. Save a bearing for the Clockmaker's Press.","market")
                .at(0,63).flow("oneiric_imprint|1 imprint","minecraft:gold_ingot|2 gold","meridian_bearing|4 bearings");
        g.step("arch","meridian_hourglass","Descend to the Thirteenth Hour","Sneak and use the north dial. Stay close as the hall opens. Ordinary use sends you home.","market")
                .at(56,-60).plan("Bridges  ·  north at top","..K..","..B..","VBCBM","..B..","..S..")
                .key('K',"meridian_unwound_box|King").key('V',"meridian_vesper_box|Vesper")
                .key('M',"meridian_looking_glass_box|Glass").key('B',"meridian_brass_frame|Bridge")
                .key('C',"minecraft:compass|Centre").key('S',"meridian_dial|South dial");
        g.step("vesper","meridian_vesper_box","Vesper, Mother of Bells","Walk west. Sneak and use any key for your clue. Play your own three marks left to right, at any pace.","arch")
                .at(-8,-104).plan("Key symbols · use your own order","a.b.c")
                .key('a',"meridian_chord_i|I").key('b',"meridian_chord_ii|II").key('c',"meridian_chord_iii|III")
                .flow("minecraft:paper|Your clue","meridian_vesper_box|Carillon");
        g.step("glass","meridian_looking_glass_box","East bridge  ·  Looking Glass","Read the clue from right to left. Swap I and III. Keep II unchanged.","arch")
                .at(115,-98).flow("meridian_chord_i|I","meridian_chord_iii|Play III")
                .flow("meridian_chord_ii|II","meridian_chord_ii|Play II")
                .flow("meridian_chord_iii|III","meridian_chord_i|Play I");
        g.step("king","meridian_unwound_box","North bridge  ·  Unwound King","Move the dial to your target, then use III. Counting past 12 wraps back to zero.","arch")
                .at(53,-136).flow("meridian_chord_i|Add 1","meridian_chord_ii|Add 4","meridian_chord_iii|Confirm");
        g.step("workshop","meridian_impossible_clock","South dial  ·  Iona's Workshop","Sneak and use the south dial to meet Iona. You can go straight there without winning a music box.","arch")
                .at(120,-31).flow("meridian_chord_i|Set core","meridian_chord_iii|Set sky","meridian_chord_ii|Finish")
                .flow("meridian_chord_ii|Sneak + II","meridian_tide_world|Next order");
        g.step("home","meridian_pocket_watch","Take your gifts home","Use /meridian leave from any floor. If your pack was full, make space and run /meridian gifts.","market")
                .at(82,62).flow("meridian_hourglass|Check time","meridian_pocket_watch|Leave","minecraft:chest|Claim gifts");
    }

    // Use the entrance tokens as landmarks. More about a keeper is revealed by the server's expedition dossier.
    private static void lairs(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_lairs","Adventures","Lair entrances","death_knell");
        g.step("start","minecraft:compass","Choose a lair","Branches are different entrances. Carry a token and reopen the guide for its expedition notes.")
                .at(0,0).flow("minecraft:map|Find a site","minecraft:crafting_table|Make token","minecraft:book|Expeditions");
        g.step("exit","minecraft:recovery_compass","Bring friends and get home","Gather first. Friends can follow while the gate is open. Leave the lair with /jugcraft lair leave.","start")
                .at(0,62).flow("minecraft:player_head|Group up","minecraft:light_gray_stained_glass|Mist gate","minecraft:compass|Return");
        g.step("night","minecraft:clock","After dark","These paths start at night in the Overworld. For the Moonlit Ring, any moon phase works.","start")
                .at(-85,0).flow("minecraft:clock|Night","minecraft:grass_block|Overworld","minecraft:map|Pick a site");
        g.step("ring","howling_totem","Moonlit Ring","Find open sky in the woods. Stand on woodland soil and use the totem at least 7 blocks from wolfsbane.","night")
                .at(-145,-80).flow("minecraft:oak_sapling|Woods","minecraft:podzol|Soil","howling_totem|Howl");
        g.step("fen","hag_stone","Lantern Fen","Stand in shallow swamp water or on swamp mud at night. Look through the stone.","night")
                .at(-163,-28).flow("minecraft:lily_pad|Swamp","minecraft:mud|Mud","hag_stone|Look");
        g.step("glacier","frost_horn","Glacier Hall","Stand on snow or ice at night and blow the horn. Even a thin layer of snow works.","night")
                .at(-163,28).flow("minecraft:snow|Snow","frost_horn|Blow horn","minecraft:packed_ice|Glacier")
                .grid("Craft a Frost Horn","LGL","SHS",".G.")
                .key('L',"minecraft:leather|Leather").key('G',"minecraft:gold_ingot|Gold")
                .key('S',"minecraft:snow_block|Snow block").key('H',"minecraft:goat_horn|Goat horn");
        g.step("sanctum","altar_keystone","Cydonian Sanctum","Find Adam-ondi-Ahman's Ancient Altar at night. Set the keystone and stay within 8 blocks as it kindles.","night")
                .at(-145,80).flow("minecraft:oxeye_daisy|Valley","altar_keystone|Top altar","minecraft:red_stained_glass|Red mist");
        g.step("rites","minecraft:jack_o_lantern","Witching season","Try these three at night. Some servers limit the rites to Halloween. The Horseman has a separate rule.","start")
                .at(0,-73).flow("minecraft:clock|Night","minecraft:grass_block|Overworld","minecraft:jack_o_lantern|Check dates")
                .jump("trip_halloween","start");
        g.step("acre","death_knell","Hollow Acre","Light four candles. Set a wreath beside the headstone and ring the Death Knell within 4 blocks.","rites")
                .at(-70,-136).scene("One example  ·  night","C.C",".G.","CWC")
                .key('C',"minecraft:candle|Lit candle").key('G',"gothic_headstone|Headstone").key('W',"mourning_wreath|Wreath")
                .flow("minecraft:calcite|Calcite","minecraft:stonecutter|Stonecut","gothic_headstone|Headstone");
        g.step("loft","spinning_wheel","Spindle Loft","Use the spindle on a spinning wheel at night. Friends can use the turning wheel with an empty hand.","rites")
                .at(0,-148).flow("minecraft:clock|After dark","cursed_spindle|Spindle","spinning_wheel|Use here")
                .grid("Craft a spinning wheel",".P.","PSP","STS")
                .key('P',"minecraft:oak_planks|Planks").key('S',"minecraft:stick|Stick").key('T',"minecraft:string|String");
        g.step("field","harvest_crown","Crowfield","Crown a headed scarecrow under open sky at night. Place 8 harvest blocks within 6 blocks of its base.","rites")
                .at(70,-136).scene("A pumpkin patch with room to approach","P.P.P",".....","P.S.P",".....","P.P.P")
                .key('P',"minecraft:pumpkin|Pumpkin").key('S',"scarecrow|Scarecrow")
                .flow("scarecrow|Scarecrow","minecraft:carved_pumpkin|Add head","harvest_crown|Crown");
        g.step("bridge","hessians_bridle","Church Bridge","Outside Halloween season, use the bridle on a jack o'lantern atop a fence at night. Leave the sky open.","night")
                .at(-76,80).scene("Lantern post",".F.").tier(".J.")
                .key('F',"minecraft:oak_fence|Fence").key('J',"minecraft:jack_o_lantern|Lantern")
                .flow("hessians_bridle|Use bridle","minecraft:jack_o_lantern|Target");
        g.step("sky","minecraft:spyglass","Watch the sky","Pick a clear day for the chapel or climb into mountain rain for the Crown.","start")
                .at(84,-42).flow("minecraft:sunflower|Sun","glass_accord|Glass Chapel")
                .flow("minecraft:water_bucket|Rain","thunder_vane|High peak");
        g.step("chapel","glass_accord","Glass Chapel","Stand in clear daylight under glass up to 16 blocks above you. Raise the accord. Avoid tinted glass.","sky")
                .at(152,-82).scene("Clear or stained glass","...","..P","...").tier("...","...","...").tier("...","..G","...")
                .key('P',"minecraft:player_head|Stand here").key('G',"minecraft:glass|Glass");
        g.step("peak","thunder_vane","Crown of Thunder","Raise the vane on a hill or mountain at Y 120 or higher, under open sky in rain or thunder.","sky")
                .at(158,-23).flow("minecraft:stone|Y 120+","minecraft:water_bucket|Storm","thunder_vane|Raise vane");
        g.step("sites","minecraft:stone_bricks","Built entrances","These three work by day or night. The crypt needs a roof. The telephone needs open sky.","start")
                .at(84,45).flow("minecraft:stone_brick_slab|Covered","stone_brick_sarcophagus|Tomb")
                .flow("minecraft:sunflower|Open sky","field_telephone|Telephone");
        g.step("archive","exhumation_writ","Archive of Last Names","Cover both ends of a stone sarcophagus with a roof. Use the Writ of Exhumation on it.","sites")
                .at(158,45).flow("stone_brick_sarcophagus|Tomb","minecraft:stone_bricks|Roof","exhumation_writ|Serve writ");
        g.step("trench","sealed_orders","Foundry Trench","Use Sealed Orders on a Field Telephone under open sky. Place four trench blocks within 3 blocks.","sites")
                .at(126,114).scene("One trench layout","S.S",".T.","S.S")
                .key('S',"sandbags|Sandbags").key('T',"field_telephone|Telephone")
                .flow("sealed_orders|Orders","field_telephone|Ring");
        g.step("kiln","kiln_seal","Cinder Kiln","Use the seal on a magma block in the Nether, a Volcano or the Cinder Barrens.","sites")
                .at(52,118).flow("minecraft:netherrack|Nether","minecraft:magma_block|Magma","kiln_seal|Press seal")
                .grid("Craft the seal","BOB","OMO","GOG")
                .key('B',"minecraft:blaze_powder|Blaze powder").key('O',"minecraft:obsidian|Obsidian")
                .key('M',"minecraft:magma_block|Magma").key('G',"minecraft:gold_ingot|Gold");
    }

    // PirateFairness, PirateSeas and PirateCrew. These are the patrolling ships, distinct from wrecks.
    private static void pirates(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_pirates","Adventures","Pirate patrols","naval_cutlass");
        g.step("start","minecraft:oak_boat","Sail into open water","Take a boat out past the claims and towns. Look for moving sails on deep Overworld seas.")
                .at(-160,0).flow("minecraft:oak_boat|Sail out","minecraft:kelp|Deep water","minecraft:spyglass|Watch sails");
        g.step("quiet","minecraft:leather_chestplate","Slip past","Below 10 armor points, crews ignore you until provoked. Boarding counts as a challenge for 5 minutes.","start")
                .at(-114,65).flow("minecraft:leather_chestplate|Under 10","minecraft:oak_boat|Keep clear","minecraft:compass|Sail on");
        g.step("patrol","minecraft:iron_chestplate","Draw a patrol","Patrols can appear 48–96 blocks away with at least 10 armor points. Each new ship gives you a day's break.","start")
                .at(-80,0).flow("minecraft:iron_chestplate|10–14 pts","supps_plunderer_spawn_egg|3 pirates")
                .flow("minecraft:iron_leggings|15–19 pts","supps_plunderer_spawn_egg|4 pirates")
                .flow("minecraft:diamond_chestplate|20+ pts","supps_plunderer_spawn_egg|5 pirates");
        g.step("crew","supps_plunderer_spawn_egg","Read the deck","Look for a captain at the stern and a gunner on each side. Up to two extra hands wait near the bow.","patrol")
                .at(-40,-60).scene("Five pirates · bow at the far end","..d..",".hdh.",".ddd.","gdddg",".ddd.","..c..")
                .key('d',"minecraft:spruce_planks|Deck").key('h',"naval_cutlass|Deckhand")
                .key('g',"supps_cannon|Gunner").key('c',"minecraft:golden_helmet|Captain");
        g.step("guns","supps_cannon","Dodge the broadside","Gunners fire sideways at 5–40 blocks. Approach from ahead or astern. Each gun needs 4 seconds to reload.","patrol")
                .at(0,0).scene("Stay off the flanks","...b...","...d...","..ddd..","xxgdgxx","...d...","...b...")
                .key('d',"minecraft:spruce_planks|Deck").key('b',"minecraft:oak_boat|Approach")
                .key('g',"supps_cannon|Cannon").key('x',"supps_cannonball|Danger");
        g.step("board","minecraft:shield","Come alongside","Bring your boat within 12 blocks of the deck. The ship stops and the crew can come aboard to fight.","guns")
                .at(80,0).flow("minecraft:oak_boat|Close in","minecraft:spruce_planks|Ship stops","minecraft:shield|Brace");
        g.step("wheel","minecraft:golden_helmet","Watch the wheel","Take out the captain and another pirate can take the wheel after 3 seconds. Check the water for stragglers.","board")
                .at(40,-60).flow("minecraft:golden_helmet|Captain","minecraft:clock|3 seconds","naval_cutlass|New captain");
        g.step("hold","minecraft:chest","Claim the hold","Keep the hull afloat. Defeat the entire crew, then use the ship. Its hold fills just once.","board")
                .at(160,0).flow("naval_cutlass|Clear deck","minecraft:black_banner|Flag down","minecraft:chest|27 slots");
    }

    // BloodMoon, Wisps and HorsemanSummoning. The red sky is a bonus, not a summoning condition.
    private static void bloodMoon(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_blood","Adventures","Blood Moon","horseman_lantern");
        g.step("start","minecraft:red_stained_glass","Read the red sky","During Halloween, expect a Blood Moon every fourth night and every night on October 31.")
                .at(-72,0).flow("minecraft:clock|Dusk","minecraft:red_stained_glass|Red haze","minecraft:sunflower|Until dawn");
        g.step("trail","corn","Follow the lights","On Halloween nights, look over open swamps or cornfields. Red skies bring more wisps.","start")
                .at(-132,-52).flow("minecraft:lily_pad|Swamp","wisp_in_a_jar|Wisps")
                .flow("corn|Cornfield","wisp_in_a_jar|Wisps");
        g.step("jar","wisp_in_a_jar","Bottle a wisp","Sneak close and use a glass bottle before sunrise. Hang the jar or set it down for year-round light.","trail")
                .at(-65,-92).flow("minecraft:leather_boots|Sneak","minecraft:glass_bottle|Catch","wisp_in_a_jar|Light 13");
        g.step("costumes","minecraft:skeleton_skull","Hunt the costumed dead","Spot dressed-up zombies and skeletons. On a Blood Moon each player kill of a costumed mob rolls candy twice.","start")
                .at(-134,52).flow("minecraft:zombie_head|Costume","minecraft:iron_sword|Defeat","candy_corn|Two rolls");
        g.step("sighting","minecraft:saddle","A phantom passes","A rider racing by is a harmless sighting. You can call the real Horseman on any Halloween night.","start")
                .at(0,0).flow("minecraft:saddle|Ride-by","scarecrow|Your call","horseman_lantern|Boss");
        g.step("bridge","hessians_bridle","Outside Halloween","For a trip to the Horseman's lair, build a lantern post and use the bridle on the light after dark.","sighting")
                .at(0,76).flow("minecraft:oak_fence|Post","hessians_bridle|Bridle").jump("trip_lairs","bridge");
        g.step("straw","scarecrow","Build the flannel scarecrow","Craft the one with a wool shirt. Stand it under open sky in the Overworld, then give it a lit head.","sighting")
                .at(70,-60).grid("Scarecrow recipe",".w.","shs",".s.")
                .key('w',"minecraft:red_wool|Any wool").key('h',"minecraft:hay_block|Hay").key('s',"minecraft:stick|Stick")
                .flow("scarecrow|Place","minecraft:jack_o_lantern|Add head");
        g.step("summon","minecraft:jack_o_lantern","Trade a head for a duel","Around midnight, sneak-use the scarecrow empty-handed. The head vanishes and the rider comes for you.","straw")
                .at(132,-20).flow("minecraft:clock|17000–19000","scarecrow|Sneak-use","minecraft:saddle|Ride-in")
                .flow("minecraft:barrier|No Peaceful","minecraft:map|128 apart");
        g.step("fan","minecraft:fire_charge","Dodge the fan","Stay mobile. At half health he speeds up and throws three flaming pumpkins at a time.","summon")
                .at(132,56).scene("Second half · volleys every 1.5 s","..h..",".....",".....","p.p.p")
                .key('h',"minecraft:saddle|Horseman").key('p',"minecraft:jack_o_lantern|Danger");
        g.step("dawn","horseman_lantern","Beat the sunrise","Finish before dawn. Leave the arena empty for 30 seconds and the rider slips away.","fan")
                .at(66,92).flow("minecraft:diamond_sword|Victory","horseman_lantern|Lantern","horseman_cloak|Cloak","king_size_candy_bar|Candy");
    }

    // Lineage, StarManger and the Concordance patterns. The two ways to raise a line meet at the sign chart.
    private static void signs(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_signs","Seasons","Star-bred animals","astrawand");
        g.step("start","astrawand","Read a family line","Point the Astrawand at a farm animal and use it. Chat shows its birth sign, four scores and visible gifts.")
                .at(-165,0).grid("Astrawand","..a",".b.","g..")
                .key('a',"minecraft:amethyst_shard|Shard").key('b',"minecraft:bone|Bone").key('g',"minecraft:gold_ingot|Gold")
                .flow("astrawand|Read","minecraft:sheep_spawn_egg|Animal","minecraft:paper|Chat");
        g.step("copies","minecraft:wheat","Two parents, two grades","Each parent passes one grade from 0 to 5 per trait. Add the pair for a score out of ten.","start")
                .at(-100,-64).flow("minecraft:white_wool|Parent A · 2","minecraft:brown_wool|Parent B · 4","fair_yield_rosette|Yield 6/10");
        g.step("birth","minecraft:nether_star","Time the birth","Breed under open sky. An active sign can raise the baby's lower grade by one. For eggs, time the hatch.","copies")
                .at(-26,-64).flow("minecraft:egg|Grade 2 + 4","minecraft:nether_star|Birth sign","minecraft:feather|Grade 3 + 4");
        g.step("research","lampwright_bench","Study Star Husbandry","Understand Celestial Attunement. Examine three farm products, then study one at a Lampwright's Bench.","start")
                .at(-100,64).flow("minecraft:egg|Egg","minecraft:leather|Leather","minecraft:feather|Feather","lampwright_bench|Study one");
        g.step("manger","star_manger","Set up a Star Manger","Keep one animal in view within two blocks of the trough. Leave the Overworld sky above it clear.","research")
                .at(-26,64).grid("Star Manger","gag","bbb","s.s")
                .key('g',"minecraft:gold_nugget|Gold nugget").key('a',"minecraft:amethyst_shard|Shard")
                .key('b',"minecraft:birch_planks|Birch").key('s',"minecraft:stick|Stick");
        g.step("chart","astrolabe","Match the sky to the trait","Births need only the right sky. At a manger, offer the food shown on a branch and use a charged Astrolabe.","birth","manger")
                .at(38,0).flow("minecraft:clock|Sign rises","star_manger|Offer food","astrolabe|Use");
        g.step("yield","fair_yield_rosette","Yield · more produce","Aim for 6 or better for extra wool and meat. A Full Moon comes every eight nights.","chart")
                .at(83,-89).flow("minecraft:snowball|Full Moon","minecraft:golden_carrot|Gold carrot","minecraft:white_wool|Yield")
                .flow("harvest_moon_lamp|Harvest Moon","minecraft:wheat|Wheat","minecraft:egg|Yield");
        g.step("vigour","fair_vigour_rosette","Vigour · faster growth","Watch for the Lantern Star at dusk every third day. It needs clear skies and sets early.","chart")
                .at(146,-42).flow("minecraft:lantern|Lantern Star","minecraft:glow_berries|Glow berries","minecraft:rabbit_foot|Vigour");
        g.step("fertility","fair_fertility_rosette","Fertility · less rest","The New Moon shortens the wait between litters. It comes every eight nights, even in rain.","chart")
                .at(146,42).flow("minecraft:black_dye|New Moon","minecraft:beetroot|Beetroot","minecraft:wheat|Breed sooner");
        g.step("hardiness","fair_hardiness_rosette","Hardiness · protection","Aim for 6 to shrug off freezing. The Echo Comet comes every 19 days and can also reveal a carried gift.","chart")
                .at(83,89).flow("minecraft:firework_rocket|Echo Comet","minecraft:amethyst_shard|Shard","minecraft:shield|Hardiness")
                .flow("minecraft:packed_ice|Winter Crown","minecraft:sweet_berries|Berries","minecraft:shield|Hardiness");
        g.step("fix","minecraft:golden_carrot","Raise or match","Once per animal per rising. Use to raise the lower grade, or sneak-use to match the higher.","manger")
                .at(-26,132).flow("star_manger|2 + 4","astrolabe|Use","fair_yield_rosette|3 + 4")
                .flow("star_manger|2 + 4","astrolabe|Sneak-use","fair_yield_rosette|4 + 4");
        g.step("recall","minecraft:spyglass","Call a sign back","Witness births under three signs within 16 blocks. Mastery lets you recall a sign you've seen at higher cost.","fix")
                .at(46,145).flow("minecraft:spyglass|3 signs","astrolabe|Recall","star_manger|Off-night");
        g.step("fair","fair_desk","Take your best to the fair","Compare adults with your Astrawand. Bring a high scorer to the judging desk to earn rosettes.","copies")
                .at(-168,-112).flow("astrawand|Compare","minecraft:lead|Choose one","fair_desk|Show").jump("trip_show","start");
    }

    // WinterFair. The local scoreboard belongs to the desk, awards to the competitor.
    private static void show(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_show","Seasons","Winter County Fair","fair_champion");
        g.step("start","fair_desk","Open a county fair","Craft the judging desk in any order. Pick a permanent site. Moving the desk clears its local standings.")
                .at(-120,0).grid("Five ingredients · any order","qpg","bw.","...")
                .key('q',"minecraft:writable_book|Book + quill").key('p',"minecraft:spruce_planks|Spruce")
                .key('g',"minecraft:gold_nugget|Nugget").key('b',"minecraft:bell|Bell").key('w',"minecraft:blue_wool|Blue wool");
        g.step("read","astrawand","Choose a contender","Use an Astrawand on livestock or mounts to compare their four scores. Breed for a stronger line.","start")
                .at(-120,-76).flow("minecraft:horse_spawn_egg|Horse","astrawand|Check traits","star_manger|Improve")
                .jump("trip_signs","start");
        g.step("ring","minecraft:lead","Lead one adult","Keep one eligible adult in sight within five blocks. In a crowd, hold only your entrant's lead.","start")
                .at(-50,0).scene("Judging ring · clear view","p...p","..h..",".....","p.d.p")
                .key('p',"fair_pole|Pole").key('d',"fair_desk|Desk").key('h',"minecraft:horse_spawn_egg|Adult");
        g.step("judge","fair_bell","Enter all four classes","Use the desk empty-handed. Pick a color for its top three, then enter. Sneak-use for quick entry.","ring")
                .at(28,0).flow("fair_yield_rosette|Produce","fair_vigour_rosette|Growth")
                .flow("fair_fertility_rosette|Breeding","fair_hardiness_rosette|Endurance");
        g.step("win","fair_champion","Take home the cup","Enter for free, any season. Score at least 8 in every class on the same animal for the grand prize.","judge")
                .at(109,-48).flow("fair_desk|One 6/10","fair_yield_rosette|Rosette")
                .flow("fair_desk|Four 8/10s","fair_champion|Champion");
        g.step("replace","minecraft:gold_ingot","Lost a prize?","Use a gold ingot on any judging desk to replace a set of awards you've earned.","win")
                .at(109,28).flow("minecraft:gold_ingot|One ingot","fair_desk|Any desk","fair_champion|Earned set");
        g.step("brush","minecraft:brush","Find a showing gift","Check adults for a visible gift. Crouch and brush a gifted coat once a game day. Yield sets the bundle count.","read")
                .at(-42,-76).flow("astrawand|Read gift","minecraft:brush|Sneak-use","fair_winter_velvet|1–3 bundles");
        g.step("down","fair_sunny_down","Collect down and fleece","Two matching copies make a gift show. A single copy can pass silently to the next generation.","brush")
                .at(-88,-140).flow("wildlife_duck_spawn_egg|Duck","fair_sunny_down|Sunny Down","fair_duck_toy|Duck toy")
                .flow("wildlife_hedgehog_spawn_egg|Hedgehog","fair_hearth_fleece|Hearth","fair_hedgehog_rug|Rug");
        g.step("velvet","fair_winter_velvet","Collect velvet and flake","Look for Winter Velvet on reindeer or Pearl Flake on wildlife snails. Both furnish matching show stalls.","brush")
                .at(28,-140).flow("reindeer_spawn_egg|Reindeer","fair_winter_velvet|Velvet","fair_hart_lamp|Hart lamp")
                .flow("wildlife_snail_spawn_egg|Snail","fair_pearl_flake|Pearl Flake","fair_snail_hamper|Hamper");
        g.step("lamp","fair_hart_lamp","Light the winners' stand","Combine these four pieces in any order. Substitute another fair bundle for a different animal lamp.","velvet")
                .at(109,-122).flow("fair_winter_velvet|Velvet","minecraft:lantern|Lantern","minecraft:stick|Stick","minecraft:gold_nugget|Nugget");
    }

    // SeasonColors holds the last day sent by the server. Hemisphere and preview settings can shift this
    // relative to the festival calendar, so event dates below are defaults, never client-clock predictions.
    private static void calendar(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_calendar","Seasons","Season wheel","minecraft:clock");
        int day = SeasonColors.day();
        String season = SeasonCalendar.seasonName(day);
        String title = day > 0 ? "Day " + day + " of " + SeasonCalendar.DAYS + " · " + season : "Server calendar";
        g.step("start","minecraft:clock",title,"Run /jugcraft season for today's events and weather rules. This wheel shows the usual server dates.")
                .at(0,0).flow("minecraft:oak_sapling|Spring","minecraft:sunflower|Summer","minecraft:pumpkin|Autumn","minecraft:snowball|Winter");
        g.step("woods","minecraft:oak_sapling","Watch the treetops","In four-season biomes, visit the same grove through the year. Autumn colors gather in patches.","start")
                .at(-94,-42).flow("minecraft:lime_dye|Spring","minecraft:green_dye|Summer","minecraft:orange_dye|Autumn","minecraft:cyan_dye|Winter");
        g.step("halloween","candy_bag","October 20 – November 3","Spend the first half of the night knocking on lit village doors. Save midnight for the Horseman.","start")
                .at(-98,32).flow("minecraft:oak_door|Dusk","candy_bag|Treats","scarecrow|Midnight").jump("trip_halloween","start");
        g.step("red","horseman_lantern","October 31 · two moons","Every night on Halloween brings both a Blood Moon and a Harvest Moon. Head out to hunt or stay and grow.","halloween")
                .at(-164,0).flow("minecraft:red_stained_glass|Blood Moon","candy_corn|Extra candy")
                .flow("harvest_moon_lamp|Harvest Moon","giant_pumpkin|Fast growth").jump("trip_blood","start");
        g.step("feast","giant_turkey_feast","Harvest Feast","The usual US feast runs from Thanksgiving Thursday through Sunday. The raid truce lasts only on the holiday.","start")
                .at(-44,89).flow("minecraft:shield|Thursday","giant_turkey_feast|Feast","minecraft:clock|Sunday").jump("trip_harvest","start");
        g.step("storm","minecraft:water_bucket","November 25 – March 10","Natural Overworld storms last 30–50 minutes at normal speed. Sleep can cut one short.","start")
                .at(94,32).flow("minecraft:water_bucket|30–50 min","minecraft:sunflower|7½–17½ clear","minecraft:water_bucket|Next storm");
        g.step("snow","minecraft:snow","December 1 – March 14","Even deserts get snow in Overworld storms. Seasonal layers thaw from March 15. Shovel to clear them early.","storm")
                .at(161,0).scene("Default cover · up to two layers","ssd","ssd","ssd").tier("ff.","ff.","ff.")
                .key('s',"minecraft:sand|Open sand").key('d',"minecraft:dirt_path|Path").key('f',"minecraft:snow|Snow")
                .flow("minecraft:lantern|Snow stays","minecraft:iron_shovel|Clear it");
        g.step("december","pocket_santa_sleigh","December 1 – January 6","Watch an open stretch of night sky for Santa during the December event. Exchange gifts at a fir.","start")
                .at(44,89).flow("pocket_santa_sleigh|Watch skies","harbour_gift_fir|Give gifts").jump("trip_winter","start");
        g.step("any","minecraft:compass","Any time of year","These routes work even in summer. Follow a branch to start a livestock show or cross into Krampus Hollow.","start")
                .at(0,-73).flow("fair_desk|County fair","krampus_crossing_bell|Hollow");
        g.step("fair","fair_champion","Winter County Fair","Compete in four classes at any judging desk. A fair can be as small as a single pen.","any")
                .at(-64,-121).flow("astrawand|Read","minecraft:lead|Lead","fair_desk|Show").jump("trip_show","start");
        g.step("hollow","krampus_crossing_bell","Pack for the Long Night","Dismount on solid Overworld ground and ring the Crossing Bell into the air. Keep the bell for the return.","any")
                .at(64,-121).flow("krampus_crossing_bell|Ring","blackpine_atlas|Find a trail","krampus_crossing_bell|Return")
                .jump("blackpine","crossing_bell");
    }

    // All three counters work away from West Gate. A public pile and the named inbox are separate systems.
    private static void winter(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_winter","Seasons","Winter market","winter_wrapping_counter");
        g.step("start","peppermint_lane_lamp","Set up a winter market","Make the counters at home. Use a counter or its keeper. Leave a walkway between the stalls.")
                .at(-68,0).scene("Try this layout","b...t",".....","l...l",".....","..w..")
                .key('b',"winter_bakery_counter|Bakery").key('t',"winter_toy_counter|Toys")
                .key('w',"winter_wrapping_counter|Wrapping").key('l',"peppermint_lane_lamp|Lamps");
        g.step("bake","winter_bakery_counter","Oskar's bakery","Prices in Jugs. Open the red counter and choose a treat.","start")
                .at(-138,-64).grid("Bakery counter","crc","ppp","s.s")
                .key('c',"minecraft:cookie|Cookie").key('r',"minecraft:red_wool|Red wool")
                .key('p',"minecraft:spruce_planks|Spruce").key('s',"minecraft:stick|Stick")
                .flow("gingerbread_cookie|3 for 8","apple_cider_donut|2 for 10","mulled_cider|1 for 15");
        g.step("toys","winter_toy_counter","Marta's toys","Prices in Jugs. Pick a keepsake at the blue counter to take home or send as a gift.","start")
                .at(-138,64).grid("Toy counter","obo","ppp","s.s")
                .key('o',"minecraft:oak_button|Oak button").key('b',"minecraft:blue_wool|Blue wool")
                .key('p',"minecraft:spruce_planks|Spruce").key('s',"minecraft:stick|Stick")
                .flow("spinning_top|35 Jugs","turkey_pull_toy|60 Jugs","mayflower_model_ship|125 Jugs");
        g.step("wrap","winter_wrapping_counter","Inga's wrapping counter","Split off the amount to give first. Wrapping takes your whole main-hand stack and costs no Jugs.","start")
                .at(18,0).grid("Wrapping counter","pgp","www","s.s")
                .key('p',"minecraft:paper|Paper").key('g',"minecraft:green_wool|Green wool")
                .key('w',"minecraft:spruce_planks|Spruce").key('s',"minecraft:stick|Stick");
        g.step("post","minecraft:writable_book","Send a private gift","Pick a player from the address book, even offline. Wrap & post delivers straight to their inbox.","wrap")
                .at(82,-62).flow("gingerbread_cookie|Hold stack","minecraft:book|Pick name","winter_wrapping_counter|Wrap & post");
        g.step("carry","addressed_winter_gift","Hand it over","Wrap & carry gives you a labelled parcel. Only the recipient can open it, even if left at a public fir.","wrap")
                .at(82,62).flow("spinning_top|Hold stack","minecraft:book|Pick name","addressed_winter_gift|Carry");
        g.step("claim","minecraft:chest","Lost the parcel?","The recipient can collect at any wrapping counter. Parcel and inbox share one claim.","post","carry")
                .at(148,0).flow("addressed_winter_gift|Open","spinning_top|Contents")
                .flow("winter_wrapping_counter|Inbox","spinning_top|Contents");
        g.step("fir","harbour_gift_fir","Plant a public gift fir","Clear a solid 3×3 base and five blocks of headroom. Anyone with access can collect ordinary stacks.","start")
                .at(-20,82).grid("Harbour Gift Fir",".g.","lsl","wrw")
                .key('g',"minecraft:gold_nugget|Nugget").key('l',"minecraft:spruce_leaves|Spruce leaf")
                .key('s',"minecraft:spruce_sapling|Sapling").key('w',"minecraft:red_wool|Red wool")
                .key('r',"minecraft:spruce_log|Spruce log");
        g.step("piles","holidayworks_red_present","Eight piles, two gifts each","Sneak-use to leave a stack. Use empty-handed to collect. Pick a pile or let the trunk choose one.","fir")
                .at(36,131).scene("16 places around the skirt","ppp","ptp","ppp")
                .key('p',"holidayworks_red_present|Pile").key('t',"minecraft:spruce_log|Auto-pick");
        g.step("sky","pocket_santa_sleigh","Hear those bells?","Spend 30 seconds in the world during the December event, then face open sky at night in the Overworld.","start")
                .at(-20,-82).flow("minecraft:clock|13000–23000","minecraft:bell|Listen","pocket_santa_sleigh|Watch");
        g.step("return","folded_santa_cap","Catch another pass","After a sighting, try again two or three calendar days later. Christmas Day brings an extra chance.","sky")
                .at(36,-131).flow("minecraft:spyglass|Sighting","minecraft:clock|2–3 days","pocket_santa_sleigh|Again");
    }

    // The porch rules for knocking and hosting differ. Only the visitor needs the resident's bed nearby.
    private static void halloween(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_halloween","Seasons","Trick or treat","candy_bag");
        g.step("start","minecraft:jack_o_lantern","Light the porch","During Halloween, choose a role from dusk to midnight. Visit a village with a bag or host children at home.")
                .at(0,0).flow("candy_bag|Visit","minecraft:oak_door|Village")
                .flow("candy_bowl|Host","minecraft:oak_door|Home");
        g.step("bag","candy_bag","Make a Candy Bag","Combine two paper, string and orange dye in any order. The bag also stores candy and cookies year-round.","start")
                .at(-62,-42).flow("minecraft:paper|2 paper","minecraft:string|String","minecraft:orange_dye|Orange","candy_bag|Bag");
        g.step("wear","witch_hat","Dress for the door","Wear a carved pumpkin or paint your face. A costume hat gives a 1 in 4 chance of a second treat roll.","start")
                .at(-62,42).grid("Witch Hat",".w.",".w.","wdw")
                .key('w',"minecraft:black_wool|Black wool").key('d',"minecraft:purple_dye|Purple dye");
        g.step("knock","minecraft:oak_door","Knock with the bag","Use the bag on a wooden door. Keep a lit pumpkin within 4 blocks and a villager's home bed within 12.","bag","wear")
                .at(-132,0).scene("Village house and porch","..b..",".....","..d..",".p...","..a..")
                .key('b',"minecraft:red_bed|Home bed").key('d',"minecraft:oak_door|Door")
                .key('p',"minecraft:jack_o_lantern|Porch light").key('a',"candy_bag|You");
        g.step("full","candy_corn","Visit ten homes","Knock once per home. Repeat visits earn tricks. The bag tracks your night and keeps treats across nights.","knock")
                .at(-154,-72).flow("minecraft:oak_door|1 home","candy_corn|Treat","candy_bag|10 for Full");
        g.step("bowl","candy_bowl","Set out a bowl","Put the bowl near a wooden door with a lit porch. Use candy or cookies on the bowl to fill it.","start")
                .at(76,0).grid("Candy Bowl","t.t",".t.","...")
                .key('t',"minecraft:orange_terracotta|Orange clay")
                .flow("minecraft:cookie|Treat","candy_bowl|Fill","minecraft:oak_door|By door");
        g.step("guests","ghost_sheet","Wait for the knock","Stay within 48 blocks and leave a clear walk to the bowl. Up to six groups may visit in one night.","bowl")
                .at(146,-50).scene("Leave a path to the bowl","ld..","..b.","....",".c.c")
                .key('l',"turnip_lantern|Porch light").key('d',"minecraft:spruce_door|Door")
                .key('b',"candy_bowl|Bowl").key('c',"ghost_sheet|Visitors");
        g.step("thanks","toilet_paper_streamer","Feed the whole group","Leave up to three treats per group. Each child takes one and leaves a gift. Run out and expect streamers.","guests")
                .at(146,30).flow("candy_bowl|Full bowl","minecraft:chest|Thanks")
                .flow("candy_bowl|Empty bowl","toilet_paper_streamer|Prank");
        g.step("town","town_commission_board","Spend the day in town","Take spare candy, lanterns or bottled wisps to the Halloween page of the commission board.","start")
                .at(0,-92).flow("candy_corn|16 pieces","town_commission_board|Baker","candy_bag|New bag").jump("trip_errands","start");
        g.step("night","horseman_lantern","Stay out past midnight","Sneak up on wisps with a glass bottle, or give a scarecrow a glowing head to call the Horseman.","start")
                .at(0,92).flow("minecraft:glass_bottle|Gentle","wisp_in_a_jar|Wisp")
                .flow("scarecrow|Dangerous","horseman_lantern|Horseman").jump("trip_blood","start");
        g.step("contest","judging_stand","Show a carved face","Carve by hand any time of year. During Halloween, enter the contest and vote for a neighbor's carving.","start")
                .at(78,92).flow("carving_knife|Carve","judging_stand|Enter","first_prize_ribbon|Prize").jump("trip_pumpkins","start");
    }

    private static void pumpkins(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_pumpkins","Seasons","Pumpkin games","hand_carved_pumpkin");
        g.step("start","minecraft:pumpkin","Pick your pumpkin","A small pumpkin can become a glowing face or a flying one. Save a giant for the regatta.")
                .at(-52,0).flow("carving_knife|Carve","hand_carved_pumpkin|A face")
                .flow("trebuchet|Launch","minecraft:pumpkin|A pumpkin")
                .flow("giant_pumpkin|Hollow","pumpkin_barge|A boat");
        g.step("knife","carving_knife","Open a carving face","Craft an iron ingot over a stick. Use the knife on a pumpkin's side. Each side gets its own design.","start")
                .at(20,-36).grid("Carving Knife","i..","s..","...")
                .key('i',"minecraft:iron_ingot|Iron").key('s',"minecraft:stick|Stick");
        g.step("carve","hand_carved_pumpkin","Try a mirrored grin","Turn Mirror on. Left-drag to cut, right-drag to undo fresh strokes. Done makes the cuts permanent.","knife")
                .at(90,-36).plan("A simple face · cut the eyes, shave the smile","ooooo","oXoXo","ooooo","ososo","oosoo")
                .key('o',"minecraft:orange_concrete|Skin").key('X',"minecraft:black_concrete|Cut")
                .key('s',"minecraft:yellow_concrete|Shave");
        g.step("trace","pumpkin_stencil","Copy a favorite face","Make a blank stencil from two paper. Use it on a carved side. Hold the traced stencil off-hand when carving.","carve")
                .at(148,-96).flow("minecraft:paper|2 paper","blank_stencil|Blank","hand_carved_pumpkin|Trace","pumpkin_stencil|Off-hand");
        g.step("lamp","minecraft:torch","Bring the face to life","Use a torch to light it. Shaved skin glows softly and holes shine brightly. An empty hand removes the torch.","carve")
                .at(166,-16).flow("hand_carved_pumpkin|Carved","minecraft:torch|Light","minecraft:oak_door|Porch").jump("trip_halloween","knock");
        g.step("enter","judging_stand","Enter your carving","Put your pumpkin on the stand and use the stand empty-handed. Taking the pumpkin off withdraws the entry.","carve")
                .at(90,48).grid("Judging Stand","www",".p.","ppp")
                .key('w',"minecraft:purple_wool|Purple wool").key('p',"minecraft:oak_planks|Planks")
                .flow("hand_carved_pumpkin|Place on top","judging_stand|Use stand");
        g.step("vote","first_prize_ribbon","One vote per Halloween","Use another carver's entered stand to vote. Using a new stand moves your vote. Sneak-use for standings.","enter")
                .at(158,96).flow("judging_stand|Vote","minecraft:clock|Event ends","first_prize_ribbon|Top three");
        g.step("launch","trebuchet","Set a throwing line","The trebuchet fires the way you face when placing it. Leave a long clear field and load a pumpkin.","start")
                .at(-128,-42).grid("Trebuchet","..s","lli","ppp")
                .key('s',"minecraft:string|String").key('l',"minecraft:oak_log|Log")
                .key('i',"minecraft:iron_ingot|Iron").key('p',"minecraft:oak_planks|Planks");
        g.step("angle","minecraft:carved_pumpkin","Aim for 50 blocks","Sneak-use empty-handed to change the angle. Use normally to fire. Try a lighter carved pumpkin for distance.","launch")
                .at(-150,36).flow("minecraft:carved_pumpkin|Load","trebuchet|30°–60°","minecraft:map|Mark lands");
        g.step("board","third_prize_ribbon","See the leaderboard","Use the empty trebuchet to see the best three throwers. Check the landing flag before it vanishes.","angle")
                .at(-116,107).flow("minecraft:clock|30 seconds","trebuchet|Unloaded","first_prize_ribbon|Top three");
        g.step("regatta","pumpkin_barge","Launch a pumpkin boat","Sneak-use the knife on top of a 2-wide or 3-wide giant. Hollowing consumes the pumpkin.","start")
                .at(-14,81).flow("giant_pumpkin|2 wide","pumpkin_racer|1 seat")
                .flow("giant_pumpkin|3 wide","pumpkin_barge|4 seats").jump("ride_water","regatta");
    }

    // Read the commission board's actual costs and rewards. The spokes cover where to get them.
    private static void errands(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_errands","Seasons","Halloween errands","town_commission_board");
        g.step("start","town_commission_board","Eight town errands","Use the Halloween tab on the commission board or talk to a resident. Each job pays once per Halloween.")
                .at(0,0).flow("minecraft:chest|Take items","minecraft:bundle|Unpack","town_commission_board|Hand in");
        g.step("plain","minecraft:anvil","Why doesn't it count?","Keep plain items in your main inventory. Named items, equipped gear and treats inside bags stay yours.","start")
                .at(0,82).flow("candy_bag|Bag","candy_corn|Move out","town_commission_board|Turn in");
        for (HalloweenQuests.Quest q : HalloweenQuests.QUESTS) {
            switch (q.job()) {
                case "baker" -> trade(g,q,-145,-36,"Baker · candy run","Knock on lit village doors in costume or hunt costumed undead at night.")
                        .jump("trip_halloween","knock");
                case "decorator" -> trade(g,q,-94,-104,"Decorator · street lights","Use shears on pumpkins. Craft each carved pumpkin above a torch for the street crew.")
                        .jump("trip_halloween","start");
                case "lamplighter" -> trade(g,q,0,-132,"Lamplighter · bottled light","Sneak up on lights in an open cornfield or swamp. Bring one glass bottle per wisp.")
                        .jump("trip_blood","jar");
                case "watch" -> trade(g,q,94,-104,"Watch · ghost samples","Hold a Spirit Lantern to reveal spirits over graves at night. Catch each with a glass bottle.")
                        .jump("trip_graves","bottle");
                case "priest" -> trade(g,q,145,-36,"Priest · Reaper's Shade","Bring back Reaper's Shade from Vesperine in the Hollow Acre. Save the wreath for another visit.")
                        .jump("trip_lairs","acre");
                case "vendor" -> trade(g,q,145,44,"Vendor · Gossamer Silk","Use a Cursed Spindle to reach the Spindle Loft. Return with silk from Madame Tatterlace.")
                        .jump("trip_lairs","loft");
                case "mayor" -> trade(g,q,83,112,"Mayor · proof of the hunt","Call the Horseman at midnight. The mayor keeps his lantern, so bring one you're ready to part with.")
                        .jump("trip_blood","summon");
                case "gardener" -> trade(g,q,-103,86,"Gardener · King's Ember","Follow the Harvest Crown route to Crowfield and defeat the Pumpkin King.")
                        .jump("trip_lairs","field");
            }
        }
    }

    private static PictureGuide.Step trade(PictureGuide g, HalloweenQuests.Quest q, int x, int y,
                                           String title, String hint) {
        return g.step(q.id(),q.item(),title,hint,"start").at(x,y)
                .flow(q.item()+"|Bring "+q.count(),"town_commission_board|"+q.reward()+" Jugs",q.gift()+"|Gift ×"+q.gifts());
    }

    private static void graveyard(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_graves","Adventures","Graveyard nights","spirit_lantern");
        g.step("start","grave_mound","Watch over a grave","Make a grave mound and leave room above it. Stay nearby at night for a chance to see a restless spirit.")
                .at(-155,0).flow("minecraft:dirt|2 dirt","minecraft:rotten_flesh|1 flesh","grave_mound|Mound");
        g.step("lantern","spirit_lantern","Reveal the invisible","Hold a Spirit Lantern in either hand. Everyone nearby sees the spirits you reveal within 12 blocks.","start")
                .at(-81,-46).grid("Spirit Lantern",".n.","pap","ncn")
                .key('n',"minecraft:gold_nugget|Nugget").key('p',"minecraft:glass_pane|Glass pane")
                .key('a',"minecraft:amethyst_shard|Shard").key('c',"minecraft:candle|Candle");
        g.step("bottle","ectoplasm","Catch one in a bottle","Hold the lantern off-hand. Sneak up on a revealed spirit and use a glass bottle. The spirit becomes ectoplasm.","lantern")
                .at(-44,-116).flow("spirit_lantern|Off-hand","minecraft:glass_bottle|Catch","ectoplasm|Ectoplasm");
        g.step("pet","hand_carved_pumpkin","Wake a Pumpkling","Use ectoplasm or a bottled wisp on a hand-carved face. The pumpkin grows feet and follows you.","bottle")
                .at(29,-116).flow("ectoplasm|Spark","hand_carved_pumpkin|Wake")
                .flow("wisp_in_a_jar|Or a wisp","hand_carved_pumpkin|Wake").jump("trip_pumpkins","carve");
        g.step("sit","minecraft:pumpkin_seeds","Set a garden guard","Use an empty hand to make it stay near your crops. Sneak-use a glass bottle to get the spark back.","pet")
                .at(104,-116).flow("minecraft:wheat|Guard crops","minecraft:pumpkin_seeds|Heal","minecraft:glass_bottle|Settle");
        g.step("board","spirit_board","Ask instead of catching","Craft a Spirit Board. Set it within 16 blocks of a spirit. Place a lit candle within 4 blocks of the board.","lantern")
                .at(0,-29).grid("Spirit Board",".g.","bib","...")
                .key('g',"minecraft:glass_pane|Pane").key('b',"minecraft:birch_slab|Birch slab").key('i',"minecraft:ink_sac|Ink sac");
        g.step("listen","minecraft:candle","Wait for a name","Use the board empty-handed and stay within 3 blocks. Watch for YES, a name, a wish, then GOODBYE.","board")
                .at(81,-29).scene("Up to four readers","..m..","..p..","cpbpc","..p..")
                .key('p',"minecraft:player_head|Reader").key('b',"spirit_board|Board")
                .key('m',"grave_mound|Grave").key('c',"minecraft:candle|Lit candle");
        g.step("wishes","minecraft:poppy","Match the wish","Give the revealed spirit its wish to earn experience and five minutes of Luck. Here is one example per wish.","listen")
                .at(152,14).display("What did the board spell?",java.util.List.of("apple_pie|PIE","minecraft:candle|CANDLE",
                        "sweet_cider|CIDER","knit_sweater|SWEATER","rock_candy|CANDY","minecraft:apple|APPLE",
                        "minecraft:poppy|ROSE","minecraft:pumpkin|PUMPKIN"));
        g.step("rising","minecraft:bell","Start a Graveyard Rising","On a Halloween night, place six graves within 16 blocks of an Overworld bell. Leave space for the dead.","start")
                .at(-90,66).scene("Six graves around a bell","g.g.g",".....","..b..",".....","g.g.g")
                .key('g',"grave_mound|Grave").key('b',"minecraft:bell|Bell");
        g.step("confirm","minecraft:clock","Ring twice","Ring once to stir the graves. Wait 1–10 seconds and ring again to commit. Stay within 48 blocks.","rising")
                .at(-15,88).flow("minecraft:bell|Ring","minecraft:clock|1–10 seconds","minecraft:bell|Ring again","minecraft:shield|Brace");
        g.step("waves","minecraft:skeleton_skull","Three waves before dawn","Solo counts below. Each extra player adds a zombie per wave, up to four extra. Watch for archers.","confirm")
                .at(61,88).flow("minecraft:zombie_spawn_egg|4 zombies","minecraft:shield|Wave 1")
                .flow("minecraft:zombie_spawn_egg|3 zombies","minecraft:skeleton_spawn_egg|3 archers","minecraft:shield|Wave 2")
                .flow("minecraft:zombie_spawn_egg|3 zombies","minecraft:skeleton_spawn_egg|2 archers","minecraft:husk_spawn_egg|2 husks","minecraft:stray_spawn_egg|1 stray");
        g.step("shift","skeleton_suit","Graveyard Shift","Finish near the bell for a nightly reward. If everyone leaves for 30 seconds, the rising ends early.","waves")
                .at(142,88).flow("minecraft:shield|Hold ground","minecraft:bell|Stay near","skeleton_suit|Prize chance");
    }

    // Feasts scores the table before taking a serving. Keep the giant roast separate from the serving slots.
    private static void harvest(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"trip_harvest","Seasons","Harvest Feast","giant_turkey_feast");
        g.step("start","harvest_bell","Invite the neighbors","Host a feast any time. Set up a serving table, give the giant roast its own space and leave a lawn for games.")
                .at(0,0).scene("An outdoor gathering","tttt...",".......","..b..c.",".......","..r....")
                .key('t',"feast_table|Table").key('b',"harvest_bell|Bell")
                .key('c',"corn_toss_set|Game").key('r',"giant_turkey_feast|Roast");
        g.step("table","feast_table","Join the trestles","Craft two lengths. Place them end to end on the same axis. Each length holds two dishes.","start")
                .at(-76,0).grid("Two Feast Tables","sss","l.l","...")
                .key('s',"minecraft:oak_slab|Wood slab").key('l',"minecraft:oak_log|Log");
        g.step("cloth","autumn_leaf_table_runner","Change the cloth","Use a runner or white carpet on a section. Shears recover the cloth without disturbing dinner.","table")
                .at(-124,-69).flow("bat_table_runner|Bats","feast_table|Dress")
                .flow("minecraft:white_carpet|Linen","feast_table|Dress")
                .flow("autumn_leaf_table_runner|Leaves","feast_table|Dress");
        g.step("serve","minecraft:bread","Aim at one half","Use food to stock up to eight servings per dish. Eat empty-handed or sneak-use to take the dish back.","table")
                .at(-156,0).plan("Two lengths · four dishes","abcp")
                .key('a',"minecraft:apple|Left").key('b',"minecraft:bread|Right")
                .key('c',"minecraft:carrot|Left").key('p',"minecraft:potato|Right");
        g.step("score","minecraft:golden_apple","Mix foods and invite friends","Add distinct foods to diners from the last two minutes. Stay within 16 blocks to share each new blessing.","serve")
                .at(-132,76).flow("minecraft:apple|2 foods","minecraft:player_head|1 diner","minecraft:glistering_melon_slice|3 · Regen")
                .flow("minecraft:bread|4 foods","minecraft:player_head|1 diner","minecraft:golden_apple|5 · Absorb");
        g.step("bless","minecraft:golden_pickaxe","Aim for a grand feast","At 8 points add Haste and Luck. At 11 add Health Boost. Keep extra portions on each plate to hold your score.","score")
                .at(-51,114).flow("feast_table|7 foods","minecraft:player_head|1 diner","minecraft:golden_pickaxe|8 points")
                .flow("feast_table|8 foods","minecraft:player_head|3 diners","minecraft:golden_apple|11 points");
        g.step("turkey","giant_turkey_feast","Room for a giant roast","Smelt four raw turkeys. Combine the four roasts in any order. Clear a 3×3 area two blocks high.","start")
                .at(0,68).flow("raw_turkey|4 birds","minecraft:furnace|Cook","roast_turkey|4 roasts","giant_turkey_feast|Combine");
        g.step("carve","turkey_slice","Serve 24 portions","Use the giant roast empty-handed while hungry, or carve a slice with a knife to take away.","turkey")
                .at(36,137).flow("giant_turkey_feast|Roast","iron_knife|Carve","turkey_slice|Take away");
        g.step("toss","corn_toss_set","Play corn toss","Stand 2–5 blocks in front. Aim at the hole and use the board. Rust and cream alternate four throws each.","start")
                .at(-28,-82).flow("minecraft:target|Hole · 3","corn_toss_set|Board · 1","minecraft:grass_block|Miss · 0")
                .flow("corn_toss_set|Sneak-use","minecraft:clock|Reset");
        g.step("race","sack_race_sack","Mark a hopping lane","Combine three flax with string. Wear the sack on your legs. Hop over low obstacles between the fences.","toss")
                .at(48,-116).scene("One-block hurdles","fffff","..h..","s.h..","..h..","fffff")
                .key('f',"minecraft:oak_fence|Boundary").key('h',"minecraft:hay_block|Hurdle").key('s',"sack_race_sack|Start");
        g.step("weigh","giant_pumpkin_seeds","Grow a prize pumpkin","A Halloween Peddler can sell giant seeds. Plant on farmland. Leave a clear 3×3×3 beside the vine.","start")
                .at(78,-34).scene("Space for a full-size fruit","..ggg","wvggg","..ggg")
                .key('g',"minecraft:grass_block|Free ground").key('w',"minecraft:water_bucket|Water")
                .key('v',"giant_pumpkin_seeds|Plant");
        g.step("water","gourd_canteen","Keep the vine attached","Moisten the soil and water the fruit daily. Carving stops weight gain. A giant can reach 1,000 kg.","weigh")
                .at(157,-68).flow("minecraft:water_bucket|Source","gourd_canteen|Fill","giant_pumpkin|Water");
        g.step("scale","harvest_scale","Bring the scale to the fruit","Place a Harvest Scale touching the fully grown pumpkin. Use the scale empty-handed. It records the top three.","water")
                .at(157,14).grid("Harvest Scale",".c.","iii","ppp")
                .key('c',"minecraft:clock|Clock").key('i',"minecraft:iron_ingot|Iron").key('p',"minecraft:oak_planks|Planks");
        g.step("ribbon","prize_ribbon_board","Hang a prize","Use a ribbon on the board to hang it on its numbered hook. Aim at a hook empty-handed to get the ribbon back.","scale")
                .at(110,87).flow("first_prize_ribbon|First","second_prize_ribbon|Second","third_prize_ribbon|Third")
                .flow("prize_ribbon_board|Display","trebuchet|More games").jump("trip_pumpkins","launch");
    }
}
