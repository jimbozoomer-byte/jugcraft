package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaScribing;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaSpellbooks;

/** The visitor maps use the bridge as south, matching tools/winterhold_layout.json. */
final class CampusGuides {
    private CampusGuides() {}

    static void add(GuideAtlas atlas) {
        college(atlas);
        labs(atlas);
        books(atlas);
        scrolls(atlas);
        portals(atlas);
    }

    private static void college(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_college","Magic","Frostward College","college_relief");
        g.step("start","college_relief","A visitor's map","If your world has a College, face in from the bridge. The teaching hall is straight across the courtyard.")
                .at(-32,78).plan("Bridge at bottom · west to the left","..h.a.r",".......","w.c.e..",".......","..b....")
                .key('b',"minecraft:stone_brick_stairs|Bridge").key('c',"minecraft:amethyst_block|Court")
                .key('w',"college_relief|Residence").key('e',"college_flower|Faculty")
                .key('h',"lampwright_bench|Hall").key('a',"college_index|Arcanaeum").key('r',"college_orrery|Reading hall");
        g.step("hall","lampwright_bench","Hall of Elements · Arctus Vale","Talk to Vale for your journal. Bring your own supplies to study at either bench along the far wall.","start")
                .at(-32,-5).plan("Vale teaches by the west bench","w...e","v....",".....","..d..")
                .key('v',"minecraft:player_head|Vale").key('w',"lampwright_bench|West").key('e',"lampwright_bench|East")
                .key('d',"minecraft:spruce_door|From court")
                .flow("minecraft:player_head|Talk","college_diary|Journal","lampwright_bench|Study");
        g.step("sample","college_diary","Six field lessons","Ask each teacher for a question. Sneak and talk for a hint. Show your sample in either hand to keep it.","start")
                .at(-32,153).flow("college_diary|Question","minecraft:bundle|Find sample","minecraft:player_head|Show it","college_diary|Record");
        g.step("attainment","college_notes","West residence · Jori Fen","Find the miniature campus in the Hall of Attainment. Jori needs a way to get bearings in the Overworld.","start")
                .at(-133,45).flow("college_relief|Find Jori","minecraft:map|Navigation","minecraft:redstone|Clue");
        g.step("kitchen","college_cookbook","Kitchen · Quartermaster Heda","Head downstairs in the west residence. Look for Heda's book. What goes into the loaf before it takes shape?","attainment")
                .at(-133,124).flow("college_cookbook|Kitchen","minecraft:wheat_seeds|Grow grain","minecraft:bread|Loaf");
        g.step("countenance","college_flower","East residence · Valenne Moss","Visit the teaching blossom. Listen for the flower's nickname. Look around for two more workstations here.","start")
                .at(69,86).plan("Hall of Countenance","a....c","......","...f..","......","..e...")
                .key('a',"artificer_bench|Artifice").key('c',"crucible|Alchemy")
                .key('f',"college_flower|Valenne").key('e',"minecraft:enchanting_table|Enchant");
        g.step("archive","college_index","Arcanaeum · Meren Quill","Walk east from the teaching hall to the coloured index. Quill's lesson starts on a riverbank.","hall")
                .at(69,-5).flow("college_index|Find Quill","minecraft:sugar_cane|Gather 3","minecraft:crafting_table|One row");
        g.step("reading","college_orrery","Reading Hall · Orren Thale","Keep going east. Find the model planets on the upper gallery. Thale wants a closer look at the real sky.","archive")
                .at(159,-51).flow("college_index|Go east","minecraft:stone_brick_stairs|Upstairs","college_orrery|Orrery")
                .flow("minecraft:amethyst_shard|Lens","minecraft:copper_ingot|Tube","minecraft:crafting_table|Assemble");
        g.step("study","college_snow_dome","Arch-Mage study · Elowen Vey","Climb above the teaching gallery. Look for Elowen's globe. Her sample comes from the last growth stage.","hall")
                .at(-32,-78).flow("minecraft:small_amethyst_bud|Bud","minecraft:medium_amethyst_bud|Growing","minecraft:large_amethyst_bud|Nearly","minecraft:amethyst_cluster|Ready");
        g.step("practice","college_lab_radiance","Try the instruments","The eight school practicals have their own record. Open the lab map to pick a station.","hall")
                .at(-126,-49).flow("college_manual_radiance|Read","college_lab_radiance|Try","college_diary|Record")
                .jump("arc_labs","start");
    }

    private static void labs(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_labs","Magic","Eight practicals","college_lab_echo");
        g.step("start","college_lecture_slate","Pick any instrument","Bring your materials. Read a school manual at the College for directions. The journal suggests a missing mark.")
                .at(0,0).flow("college_manual_echo|Directions","college_lab_echo|Use station","college_diary|8 marks")
                .jump("arc_college","start");
        g.step("top","college_balustrade","Upper teaching gallery","Climb above the Hall of Elements. On one side, measure light. On the other, listen for a melody.","start")
                .at(0,-71).plan("Upper gallery","w...e").key('w',"college_lab_radiance|West").key('e',"college_lab_echo|East");
        g.step("radiance","college_lab_radiance","West · Lumen Comparator","Show a block with at least 12 light in its default state. Compare these two readings. Keep the blocks.","top")
                .at(-93,-93).flow("minecraft:redstone_torch|Dim","college_lab_radiance|Measure")
                .flow("minecraft:torch|Bright","college_lab_radiance|Measure");
        g.step("echo","college_lab_echo","East · Memory Carillon","Play the carillon. Read or hear all four notes. Repeat them on the small bells within one minute.","top")
                .at(93,-93).plan("Match the marks on the bases","l.m.h")
                .key('l',"college_note_low|I · Low").key('m',"college_note_mid|II · Middle").key('h',"college_note_high|III · High");
        g.step("tempest","college_lab_tempest","West roof · Open Sky Register","Use it under open sky. The register reads world weather, even when snow drifts through the College.","start")
                .at(-131,-8).flow("minecraft:sunflower|Open sky","college_lab_tempest|Read sky","minecraft:lightning_rod|Weather");
        g.step("verdance","college_lab_verdance","East roof · Harvest Lens","Leave one ripe crop standing. The lens scans three blocks out, two down and one up.","start")
                .at(131,-8).plan("Top view · example crop positions",".......","..w....","......c","...l...",".......","p......",".......")
                .key('l',"college_lab_verdance|Lens").key('w',"minecraft:wheat|Wheat")
                .key('c',"minecraft:carrot|Carrot").key('p',"minecraft:potato|Potato");
        g.step("under","minecraft:stone_brick_stairs","Down to the undercroft","Four labs share the floor below the teaching hall. On this plan the courtyard is behind you.","start")
                .at(0,69).plan("Undercroft · north up","e...r",".....",".....","s...h")
                .key('e',"college_lab_ember|Ember").key('r',"college_lab_rime|Rime")
                .key('s',"college_lab_strata|Strata").key('h',"college_lab_hollow|Hollow");
        g.step("ember","college_lab_ember","Northwest · Calorimeter","Compare two fuels. One piece needs to last for at least eight smelts. You keep both samples.","under")
                .at(-105,73).flow("minecraft:stick|Short burn","college_lab_ember|Test")
                .flow("minecraft:coal|Long burn","college_lab_ember|Test");
        g.step("rime","college_lab_rime","Northeast · Ice Trial Cabinet","Show ordinary ice, then a denser sample. Which one stays solid in the light?","under")
                .at(105,73).flow("minecraft:ice|Ordinary","college_lab_rime|Warm up")
                .flow("minecraft:packed_ice|Packed","college_lab_rime|Warm up");
        g.step("strata","college_lab_strata","Southwest · Keystone Frame","Face the arch. Check the stones on both sides face the same way as the frame. Use the centre.","under")
                .at(-59,144).plan("Front view","lkr").key('l',"college_arch_left|Left")
                .key('k',"college_lab_strata|Use frame").key('r',"college_arch_right|Right");
        g.step("hollow","college_lab_hollow","Southeast · Shadow Lantern","Activate the lantern to see a silhouette. Show your answer in a bucket while it shines. Try again if it fades.","under")
                .at(59,144).flow("college_lab_hollow|Light it","minecraft:clock|6 seconds","minecraft:bucket|Show sample");
    }

    private static void books(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_books","Magic","First spellbook","jimta_spellbooks_rotten_spell_book");
        g.step("start","jimta_spellbooks_arcane_essence","Start with arcane essence","Craft three batches for cloth and ink. A spellbook draws on your shared Focus. No research is required.")
                .at(-189,0).grid("4 essence · any order","alg","...","...")
                .key('a',"minecraft:amethyst_shard|Shard").key('l',"minecraft:lapis_lazuli|Lapis")
                .key('g',"minecraft:glowstone_dust|Glow dust").stock();
        g.step("cloth","jimta_spellbooks_magic_cloth","Wrap the wool","Use any colour. Save the remaining essence for ink or blank runes.","start")
                .at(-114,-51).grid("Magic Cloth","eee","ewe","eee")
                .key('e',"jimta_spellbooks_arcane_essence|Essence").key('w',"minecraft:white_wool|Any wool").stock();
        g.step("ink","jimta_spellbooks_common_ink","Bottle the ink","One bottle yields enough ink for a book and a common scroll.","start")
                .at(-114,51).grid("2 Common Ink · any order","ise","...","...")
                .key('i',"minecraft:ink_sac|Ink sac").key('s',"minecraft:glass_bottle|Bottle")
                .key('e',"jimta_spellbooks_arcane_essence|Essence").stock();
        g.step("bind","jimta_spellbooks_rotten_spell_book","Bind eight spells","Use rotten flesh for eight slots. Swap it for string to make a one-slot book, or an emerald for ten.","cloth","ink")
                .at(-38,0).grid("Rotten Spell Book · any order","bf.","ci.","...")
                .key('b',"minecraft:book|Book").key('f',"minecraft:rotten_flesh|Flesh")
                .key('c',"jimta_spellbooks_magic_cloth|Cloth").key('i',"jimta_spellbooks_common_ink|Common ink").stock();
        var sizes = g.step("compare","jimta_spellbooks_villager_spell_book","Choose a binding","Craft a fresh book with the listed fourth ingredient. Hover over a finished book to check its slots.","bind")
                .at(-40,-94);
        for (String name : new String[]{"wimpy","rotten","blaze","villager"}) {
            String material = switch(name) {
                case "wimpy" -> "String";
                case "rotten" -> "Rotten flesh";
                case "blaze" -> "Blaze rod";
                default -> "Emerald";
            };
            String id=name+"_spell_book";
            if (JimtaSpellbooks.ITEMS.get(id) instanceof JimtaSpellbooks.Book book)
                sizes.measure("Starting slots by ingredient",JimtaSpellbooks.PREFIX+id+"|"+material,book.slots);
        }
        g.step("find","minecraft:chest","A lucky find","Look for scrolls in dungeon, stronghold library, woodland mansion and ancient city chests. Or forge one.","bind")
                .at(-40,94).display("Four places to search",java.util.List.of("minecraft:mossy_cobblestone|Dungeon","minecraft:bookshelf|Library",
                        "minecraft:dark_oak_log|Mansion","minecraft:sculk|Ancient city")).jump("arc_forge_scrolls","start");
        g.step("hands","jimta_spellbooks_scroll_shield","Use the book to keep a spell","Put a new scroll in your off hand and use the book in your main hand. Check for a free slot first.","bind")
                .at(36,0).flow("jimta_spellbooks_scroll_shield|Off hand","jimta_spellbooks_rotten_spell_book|Use book","jimta_spellbooks_scroll_shield|Inscribed");
        g.step("once","jimta_spellbooks_scroll_heal","Need it just once?","Using a scroll alone can consume it in one cast. Use the book first if you want to keep the spell.","find")
                .at(43,108).flow("jimta_spellbooks_scroll_heal|Use alone","minecraft:glistering_melon_slice|One heal");
        g.step("table","jimta_spellbooks_inscription_table","Preview at a table","Put the book first and the scroll second. Check the preview, click Inscribe and take the book from slot one.","hands")
                .at(43,-96).grid("Inscription Table","..b","sss","f.f")
                .key('b',"minecraft:book|Book").key('s',"minecraft:oak_slab|Wood slab").key('f',"minecraft:oak_fence|Wood fence").stock()
                .flow("jimta_spellbooks_rotten_spell_book|Left slot","jimta_spellbooks_scroll_shield|Right slot","jimta_spellbooks_inscription_table|Inscribe");
        g.step("cast","jimta_spellbooks_rotten_spell_book","Cast from your main hand","Hold your book. Select an inscribed spell on the casting HUD. Check Focus and cooldown before recasting.","hands")
                .at(116,0).flow("jimta_spellbooks_rotten_spell_book|Main hand","jimta_spellbooks_scroll_shield|Choose","minecraft:clock|Cooldown");
        g.step("school","jimta_spellbooks_archevoker_helmet","Dress for your school","Each pair matching the spell's school saves one Focus, down to a minimum of one. Try Shield with evocation.","cast")
                .at(120,-91).flow("jimta_spellbooks_scroll_shield|Shield","jimta_spellbooks_rotten_spell_book|4 Focus")
                .flow("jimta_spellbooks_archevoker_helmet|Helmet","jimta_spellbooks_archevoker_boots|Boots","jimta_spellbooks_rotten_spell_book|3 Focus");
        g.step("upgrade","jimta_spellbooks_lesser_spell_slot_upgrade","Fit one more spell","Use an upgrade while holding the book in your other hand. Add up to four slots, capped at sixteen total.","cast")
                .at(196,0).grid("Lesser Spell Slot Upgrade","hch","hch","hch")
                .key('h',"jimta_spellbooks_hogskin|Hogskin").key('c',"jimta_spellbooks_magic_cloth|Magic Cloth").stock()
                .flow("minecraft:leather|Leather","minecraft:rotten_flesh|Add flesh","jimta_spellbooks_hogskin|Hogskin");
        g.step("anvil","jimta_spellbooks_arcane_anvil","Upgrade at the Arcane Anvil","Put the book on the left and an upgrade on the right. Click Improve. Arcane ingots repair damaged mage gear.","upgrade")
                .at(198,86).grid("Arcane Anvil","aaa",".d.","svs")
                .key('a',"minecraft:amethyst_block|Amethyst").key('d',"minecraft:diamond|Diamond")
                .key('s',"minecraft:polished_deepslate|Polished").key('v',"minecraft:anvil|Anvil").stock();
    }

    private static void scrolls(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_forge_scrolls","Magic","Scroll Forge","jimta_spellbooks_scroll_forge");
        g.step("start","jimta_spellbooks_scroll_forge","Build the Scroll Forge","Open the forge. Use the arrows to pick a spell. Match the four preview slots left to right, then click Create.")
                .at(-177,0).grid("Scroll Forge","ddd",".o.","ooo")
                .key('d',"minecraft:polished_deepslate|Polished").key('o',"minecraft:crying_obsidian|Crying").stock();
        g.step("ink","jimta_spellbooks_common_ink","Paper and ink go first","Use common ink for these beginner spells. For each higher tier craft three matching inks with one essence.","start")
                .at(-108,-55).flow("minecraft:ink_sac|Ink sac","minecraft:glass_bottle|Bottle","jimta_spellbooks_arcane_essence|Essence","jimta_spellbooks_common_ink|2 common")
                .flow("jimta_spellbooks_common_ink|Common","jimta_spellbooks_uncommon_ink|Uncommon","jimta_spellbooks_rare_ink|Rare","jimta_spellbooks_epic_ink|Epic","jimta_spellbooks_legendary_ink|Legendary")
                .jump("arc_books","start");
        g.step("rune","jimta_spellbooks_evocation_rune","A rune in the third slot","Make two blanks with stone and arcane essence. Surround one blank with eight matching materials.","start")
                .at(-108,55).grid("Example · Evocation Rune","eee","ere","eee")
                .key('r',"jimta_spellbooks_blank_rune|Blank").key('e',"minecraft:emerald|Emerald").stock()
                .flow("minecraft:stone|Stone","jimta_spellbooks_arcane_essence|Essence","jimta_spellbooks_blank_rune|2 blanks");
        g.step("school","jimta_spellbooks_evocation_rune","Pick a school","Swap the eight outer ingredients to change schools. Craft each Divine Pearl from gold and an amethyst shard.","ink","rune")
                .at(-34,0).flow("minecraft:emerald|8 emeralds","jimta_spellbooks_evocation_rune|Evocation")
                .flow("jimta_spellbooks_divine_pearl|8 pearls","jimta_spellbooks_holy_rune|Holy")
                .flow("minecraft:ender_pearl|8 pearls","jimta_spellbooks_ender_rune|Ender");
        example(g,"shield","Shield","Evocation","Shard","Raise a shield ahead of you for up to 20 seconds. It can absorb 15 damage.","school",30,-64)
                .jump("arc_books","hands");
        example(g,"summon_horse","Summon Horse","Evocation","Saddle","Only you can ride it. Sneak-use the book with your other hand empty to dismiss companions.","shield",101,-91);
        example(g,"heal","Heal","Holy","Apple","Restore five health to yourself.","school",39,0);
        example(g,"healing_circle","Healing Circle","Holy","Pink petals","Gather allies in the circle. It pulses every two seconds for ten seconds.","heal",124,0);
        example(g,"teleport","Teleport","Ender","Chorus fruit","Aim at a clear spot up to sixteen blocks away. You need permission to land.","school",30,64);
        example(g,"summon_ender_chest","Summon Ender Chest","Ender","Ender chest","Open your personal ender chest on the move. The forge uses the chest to make this scroll.","teleport",101,91);
        example(g,"portal","Portal","Ender","Eye of Ender","Inscribe Portal in a book so you can cast it at both ends. Follow the map for permanent links.","teleport",172,62)
                .jump("arc_portals","start");
    }

    // Keep display order identical to the station's four real input slots.
    private static PictureGuide.Step example(PictureGuide g,String spell,String title,String rune,String material,
                                              String hint,String parent,int x,int y) {
        var inputs=JimtaScribing.RECIPES.get(spell);
        String icon=JimtaSpellbooks.PREFIX+"scroll_"+spell;
        var step=g.step(spell,icon,title,hint,parent).at(x,y);
        if (inputs==null || inputs.size()<4)
            return step.flow("jimta_spellbooks_scroll_forge|Pick spell",icon+"|Preview");
        String ink = switch (inputs.get(1)) {
            case "jugcraft:jimta_spellbooks_rare_ink" -> "Rare ink";
            case "jugcraft:jimta_spellbooks_uncommon_ink" -> "Uncommon";
            default -> "Common ink";
        };
        return step.flow(inputs.get(0)+"|Paper",inputs.get(1)+"|"+ink,inputs.get(2)+"|"+rune,inputs.get(3)+"|"+material,icon+"|Create");
    }

    private static void portals(GuideAtlas atlas) {
        var g = new PictureGuide(atlas,"arc_portals","Magic","Doors between places","jimta_spellbooks_portal_frame");
        g.step("start","jimta_spellbooks_scroll_portal","A shortcut or a doorway?","Inscribe Portal in a spellbook. Cast at both ends within two minutes. Keep both places loaded and permitted.")
                .at(-160,0).flow("jimta_spellbooks_scroll_portal|Portal","minecraft:grass_block|Two sites","minecraft:clock|5 minutes")
                .flow("jimta_spellbooks_scroll_portal|Portal","jimta_spellbooks_portal_frame|Two frames","minecraft:iron_door|Permanent")
                .jump("arc_forge_scrolls","portal");
        g.step("field","minecraft:grass_block","Field shortcut","Aim at two clear patches with solid footing at least two blocks apart. You can target up to 48 blocks away.","start")
                .at(-59,-74).scene("Leave space for arrivals","sss.sss","sss.sss","sss.sss")
                .tier(".......",".a...b.",".......")
                .key('s',"minecraft:grass_block|Solid floor").key('a',"jimta_spellbooks_scroll_portal|Cast here")
                .key('b',"minecraft:player_head|Other end");
        g.step("metal","jimta_spellbooks_arcane_ingot","Make four Arcane Ingots","For a permanent pair, repeat this recipe four times. Iron, copper or gold goes in the middle.","start")
                .at(-56,0).grid("1 Arcane Ingot","eee","eie","eee")
                .key('e',"jimta_spellbooks_arcane_essence|Essence").key('i',"minecraft:iron_ingot|Iron").stock();
        g.step("frames","jimta_spellbooks_portal_frame","Craft both frames at once","Each item stands two blocks tall. Place both before you start casting.","metal")
                .at(17,0).grid("2 Portal Frames","mpm","a.a","a.a")
                .key('m',"jimta_spellbooks_mithril_ingot|Mithril").key('p',"minecraft:ender_pearl|Ender pearl")
                .key('a',"jimta_spellbooks_arcane_ingot|Arcane").stock();
        g.step("link","jimta_spellbooks_scroll_portal","Aim at the frames","Use unlinked frames you or your party own. Place each from the spot where you want to arrive.","frames")
                .at(88,0).plan("Top view · keep both exits open",".......",".f...f.",".p...p.",".......")
                .key('f',"jimta_spellbooks_portal_frame|Frame").key('p',"minecraft:player_head|Exit")
                .flow("jimta_spellbooks_scroll_portal|Cast at A","minecraft:clock|2 minutes","jimta_spellbooks_scroll_portal|Cast at B");
        g.step("colour","minecraft:blue_dye","Colour-code a pair","Dye each linked frame separately so you can recognise its partner. Sneak-use an empty hand to disconnect.","link")
                .at(177,-39).plan("Example · two matched pairs","a...a",".....","b...b")
                .key('a',"minecraft:blue_dye|Blue route").key('b',"minecraft:orange_dye|Orange route");
        g.step("repair","minecraft:lantern","If a door stays dark","Have a friend stay at the far end. Keep both chunks loaded, check permissions and clear the exit.","link")
                .at(177,40).flow("minecraft:player_head|Friend at B","jimta_spellbooks_portal_frame|Check link","minecraft:feather|Clear exit");
        example(g,"recall","Recall","Ender","Ender pearl","Dismount and go ten seconds without taking damage. Return to your respawn point from outside a pocket room.","start",-164,-87);
        example(g,"pocket_dimension","Pocket Dimension","Echo shard","Nether star","Dismount. Stay clear of damage for ten seconds, then cast where you can build. Your personal room persists.","start",-164,82);
        g.step("arrival","minecraft:player_head","Leave the landing clear","Keep this patch free for guests. Use the room's return frame or type /pocketroom leave to get back.","pocket_dimension")
                .at(-85,110).plan("Return gate behind your arrival","..g..",".gag.","..r..")
                .key('a',"minecraft:player_head|Arrival").key('g',"minecraft:feather|Guest space")
                .key('r',"jimta_spellbooks_scroll_pocket_dimension|Return");
        g.step("invite","minecraft:paper","Host a visit","Type /pocketroom invite <player> and stay inside. Guests can look around but can't build or open chests.","arrival")
                .at(0,110).flow("minecraft:player_head|Host inside","minecraft:paper|Invite","minecraft:spyglass|Tour");
        g.step("visit","minecraft:spyglass","Visit as a guest","Dismount, leave combat and stand where you can build. Type /pocketroom accept <host> from outside.","invite")
                .at(77,85).flow("minecraft:saddle|Dismount","minecraft:clock|10 seconds","minecraft:paper|Accept","minecraft:spyglass|Visit");
        g.step("revoke","minecraft:iron_door","Close the guest list","Use /pocketroom revoke <player> for one guest or /pocketroom clear for everyone. Leaving ends the visit.","invite")
                .at(77,147).flow("minecraft:paper|Invite list","minecraft:iron_door|Revoke","minecraft:compass|Guest home");
    }
}
