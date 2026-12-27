package io.github.jimbozoomer.jugcraft.client;

/** At the track, in the bowling alley and on the midway. */
final class RaceGuides {
    private RaceGuides() {}

    static void add(GuideAtlas atlas) {
        trials(atlas);
        courses(atlas);
        bowling(atlas);
        midway(atlas);
        pinatas(atlas);
    }

    private static void courses(GuideAtlas atlas) {
        // RaceSurvey grants a custom-model rod. There is no standalone wand item.
        var wand = net.minecraft.world.item.Items.BLAZE_ROD.getDefaultInstance();
        wand.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, io.github.jimbozoomer.jugcraft.Jugcraft.id("ice_course_wand"));
        wand.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Ice Course Survey Wand"));
        var g = new PictureGuide(atlas, "race_course", "Transport", "Course design · OP", wand);
        g.step("start", "minecraft:blaze_rod", "Survey an existing track",
                "Operators can use /icerace create harbor with one slot free. Pick your own name in place of harbor.").at(0, 0)
                .flow("minecraft:packed_ice|Your track", "minecraft:paper|Free 1 slot", "minecraft:blaze_rod|Survey wand")
                .flow("minecraft:blaze_rod|Mark a pair", "minecraft:writable_book|Auto-save")
                .jump("race_trials", "start");
        g.step("gate", "minecraft:lime_dye", "Face down the track",
                "Click the surface at the left edge, then the right. Sneak-use a block to cancel the pending edit.", "start").at(64, 0)
                .plan("Gate sketch · face up the lane", "iiiii", "LiiiR", "iiiii", "..b..")
                .key('i', "minecraft:packed_ice|Surface").key('L', "minecraft:lime_dye|1 · Left")
                .key('R', "minecraft:green_dye|2 · Right").key('b', "minecraft:oak_boat|Approach")
                .flow("minecraft:blaze_rod|Mark left", "minecraft:blaze_rod|Mark right", "minecraft:arrow|Check arrow");
        g.step("edit", "minecraft:compass", "Turn a gate around",
                "Use the wand in the air. Page to a gate, then Flip a backwards arrow or move just one edge.", "gate").at(64, -72)
                .flow("minecraft:blaze_rod|Use in air", "minecraft:compass|Find gate", "minecraft:arrow|Flip")
                .flow("ice_race_left|Left edge", "minecraft:blaze_rod|Mark again")
                .flow("ice_race_right|Right edge", "minecraft:blaze_rod|Mark again");
        g.step("paint", "ice_race_start", "Paint the starting line",
                "Checkers, flags and the hand-operated light are optional. Only the surveyed line starts the clock.", "gate").at(64, 72)
                .grid("6 checkered tiles", "iii", "drd", "iii")
                .key('i', "minecraft:packed_ice|Packed ice").key('d', "minecraft:black_dye|Black dye")
                .key('r', "minecraft:redstone|Redstone")
                .flow("ice_race_flag|Flag", "ice_race_start|Stripe", "ice_race_signal|Signal");
        g.step("turn", "ice_race_right", "Sweep through a bend",
                "Mark pairs in driving order. If the blue edges cross, insert an extra pair or pull the inside edge in.", "gate").at(136, 0)
                .plan("Three pairs around a bend", "giiiigi", "iiiiiii", "iig..gi", "iii....", "gig....", "ibi....")
                .key('i', "minecraft:packed_ice|Surface").key('g', "minecraft:orange_dye|Gate end")
                .key('b', "minecraft:oak_boat|Approach")
                .flow("ice_race_split|Before", "ice_race_right|At the bend", "ice_race_split|After");
        g.step("bridge", "minecraft:blue_ice", "Stack two crossings",
                "Mark both roads on their own surfaces. Lower the bottom gate's ceiling until it clears the upper deck.", "turn").at(136, -72)
                .scene("Figure eight · crossing", "..i..", "..i..", "p.i.p", "..i..", "..i..")
                .tier(".....", ".....", "p...p", ".....", ".....")
                .tier(".....", ".....", "ttttt", ".....", ".....")
                .key('i', "minecraft:packed_ice|Lower road").key('t', "minecraft:blue_ice|Upper road")
                .key('p', "minecraft:stone_bricks|Pillar")
                .flow("minecraft:packed_ice|Lower gate", "minecraft:blaze_rod|½ block", "minecraft:blue_ice|Next deck");
        g.step("limits", "minecraft:light_blue_dye", "Choose the boundaries",
                "Limits mode checks the whole lane. Gates only lets racers roam between marks. Both check order and direction.", "turn").at(136, 72)
                .plan("Blue lines · continuous limits", "biiib", "biiib", "biiib", "biiib", "biiib")
                .key('b', "minecraft:light_blue_dye|Shoulder").key('i', "minecraft:packed_ice|Lane")
                .flow("minecraft:arrow|Direction", "minecraft:scaffolding|Height", "ice_race_split|Gate order");
        g.step("sprint", "ice_race_flag", "A sprint ends at red",
                "Choose Sprint. Two pairs on a straight are enough. The last gate is the finish.", "turn").at(208, -40)
                .plan("One way · drive upward", "rir", "iii", "iii", "iii", "gig", ".b.")
                .key('r', "minecraft:red_dye|Finish").key('i', "minecraft:packed_ice|Lane")
                .key('g', "minecraft:lime_dye|Start").key('b', "minecraft:oak_boat|Approach");
        g.step("loop", "ice_race_split", "A lap ends back at green",
                "Set at least three gates for a loop and choose 1–99 laps. Mark the shared start and finish just once.", "turn").at(208, 40)
                .plan("Clockwise lap · green counts twice", ".iiaii.", "ii...ii", "g.....a", "ii...ii", ".iiaii.")
                .key('g', "minecraft:lime_dye|Gate 1").key('a', "minecraft:orange_dye|Checkpoint")
                .key('i', "minecraft:packed_ice|Lane")
                .flow("ice_race_start|Gate 1", "ice_race_split|2, 3, 4", "ice_race_start|Gate 1");
        g.step("publish", "minecraft:written_book", "Open the track",
                "Choose Publish, then Confirm. Test a boat and a fast skiff. /icerace edit harbor reopens a draft.", "sprint", "loop").at(280, 0)
                .flow("minecraft:blaze_rod|Publish", "minecraft:lime_dye|Confirm", "minecraft:oak_boat|Test lap", "ice_racing_boat_150cc|Fast lap");
        g.step("sign", "minecraft:oak_sign", "Give the crowd a board",
                "Look at a sign within six blocks. Run /icerace bind harbor to link it or /icerace unbind to unlink it.", "publish").at(352, 0)
                .scene("Pit lane · any sign text", "iii..", "iiisp", "iii..")
                .key('i', "minecraft:packed_ice|Lane").key('s', "minecraft:oak_sign|Bound sign")
                .key('p', "minecraft:smooth_stone|Pit wall")
                .flow("minecraft:oak_sign|Empty hand", "ice_race_gold_cup|Standings")
                .jump("race_trials", "board");
    }

    private static void trials(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "race_trials", "Transport", "Ice time trials", "ice_race_gold_cup");
        g.step("start", "minecraft:compass", "Choose an open course",
                "Run /icerace list. Choose Show to scout or Info to read the gates. /icerace hide ends the preview.").at(0, 0)
                .flow("minecraft:paper|List", "minecraft:compass|Dimension", "ice_race_start|Start coords")
                .flow("minecraft:spyglass|Show", "minecraft:arrow|Trace route", "minecraft:paper|Hide");
        g.step("class", "ice_racing_boat_100cc", "Line up a fair race",
                "Choose the same class as your friends to share a leaderboard. Each driver gets a separate clock.", "start").at(0, -72)
                .flow("minecraft:oak_boat|Boat", "minecraft:oak_chest_boat|Chest boat")
                .flow("ice_racing_boat_50cc|50 cc", "ice_racing_boat_100cc|100 cc", "ice_racing_boat_150cc|150 cc")
                .jump("ride_water", "ice");
        g.step("select", "ice_race_split", "Two routes, one start",
                "Run /icerace select harbor with your course name before starting. /icerace auto clears that choice.", "start").at(0, 72)
                .plan("Shared approach · select a branch", "a...b", ".a.b.", "..s..", "..i..", "..o..")
                .key('a', "ice_race_left|Course A").key('b', "ice_race_right|Course B")
                .key('s', "ice_race_start|Shared line").key('i', "minecraft:packed_ice|Lane")
                .key('o', "minecraft:oak_boat|Driver");
        g.step("clock", "minecraft:clock", "Start from behind the arrow",
                "Cross the green line in the indicated direction. The clock follows your boat's center, even at speed.", "start").at(76, 0)
                .plan("Start together · two clocks", "iiiii", "ggggg", "iiiii", "ioibi")
                .key('g', "minecraft:lime_dye|Start zone").key('i', "minecraft:packed_ice|Track")
                .key('o', "minecraft:oak_boat|Driver A").key('b', "minecraft:birch_boat|Driver B");
        g.step("split", "minecraft:orange_dye", "Watch the next gate",
                "The overlay shows time and distance to your next gate. Pass every amber pair in order and stay in your boat.", "clock").at(148, 0)
                .flow("minecraft:clock|Elapsed", "ice_race_split|Next gate", "minecraft:compass|Meters left")
                .flow("minecraft:orange_dye|Checkpoint", "minecraft:red_dye|Sprint ends")
                .flow("minecraft:orange_dye|Checkpoint", "minecraft:lime_dye|Lap line");
        g.step("retry", "ice_race_left", "Missed the turn?",
                "On bounded runs, crossing a blue shoulder ends the attempt. Use /icerace stop to abandon any run.", "split").at(148, -72)
                .flow("minecraft:light_blue_dye|Went wide", "ice_race_left|Circle back", "ice_race_start|Try again")
                .flow("minecraft:oak_boat|Changed boat", "ice_race_left|Circle back", "ice_race_start|Try again");
        g.step("crowd", "ice_race_flag", "Meet at the finish",
                "Spectators within 24 blocks see the result. Keep driving through a loop finish for another timed attempt.", "split").at(148, 72)
                .flow("ice_race_flag|Sprint ends", "minecraft:clock|Time", "ice_race_gold_cup|Standings")
                .flow("ice_race_start|Loop ends", "minecraft:clock|Time", "ice_race_start|Next run");
        g.step("board", "ice_race_gold_cup", "Compare personal bests",
                "Use a linked sign empty-handed or run /icerace board harbor. Reopen to refresh. Equal times share rank.", "split").at(220, 0)
                .flow("minecraft:oak_sign|Standings", "minecraft:oak_boat|Class tab", "ice_race_gold_cup|Top ten")
                .flow("minecraft:player_head|Your entry", "minecraft:clock|Best time", "minecraft:paper|Rank");
        g.step("editions", "minecraft:book", "Revisit an older record",
                "Changed laps, limits or gates start a new edition. Try /icerace board harbor 1 for the original times.", "board").at(292, 0)
                .flow("minecraft:oak_sign|Bound sign", "minecraft:written_book|Latest")
                .flow("minecraft:book|Edition 1", "minecraft:clock|Old times")
                .jump("race_course", "start");
    }

    private static void bowling(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "play_bowling", "Town life", "Pumpkin bowling", "bowling_pumpkin");
        g.step("start", "bowling_pumpkin", "Open a bowling alley",
                "Try a flat lane. A single board scores the whole lane, so take turns rolling or set up separate alleys.").at(0, 0)
                .plan("Ten pins · roll from the bottom", ".ppp.", ".ppp.", ".ppp.", "..p.b", ".....", ".....", "..o..")
                .key('p', "skeleton_pin|Pin").key('b', "bowling_scoreboard|Scoreboard")
                .key('o', "bowling_pumpkin|Roll here");
        g.step("pins", "skeleton_pin", "Build a rack",
                "The board counts your pins on the first roll. Start with four for a short rack or craft five pairs for ten.", "start").at(64, -64)
                .grid("Two skeleton pins", ".b.", ".b.", "...").key('b', "minecraft:bone|Bone")
                .flow("minecraft:bone|10 bones", "skeleton_pin|10 pins");
        g.step("board", "bowling_scoreboard", "Keep every pin in range",
                "Set the board beside the lane. Keep pins within four blocks along X and Z and one block vertically.", "start").at(64, 64)
                .grid("Craft the chalkboard", "ppp", "pdp", "s.s")
                .key('p', "minecraft:oak_planks|Any planks").key('d', "minecraft:black_dye|Black dye")
                .key('s', "minecraft:stick|Stick");
        g.step("roll", "minecraft:pumpkin", "Roll down the middle",
                "Use the ball within six blocks of the board. It rolls where you face. Pick it up once it comes to rest.", "start").at(80, 0)
                .flow("minecraft:pumpkin|Pumpkin", "minecraft:iron_nugget|Add nugget", "bowling_pumpkin|Ball")
                .flow("bowling_pumpkin|Roll", "skeleton_pin|Knock down", "bowling_scoreboard|Scored", "bowling_pumpkin|Collect");
        g.step("domino", "minecraft:bone", "Start a chain reaction",
                "A falling pin can topple its three neighbors in the next row. Pack the rows close and aim for the front pin.", "roll").at(152, 0)
                .plan("Amber pins can topple", "ppp", "mmm", ".p.", "...", ".o.")
                .key('p', "skeleton_pin|Standing").key('m', "minecraft:orange_dye|May fall")
                .key('o', "bowling_pumpkin|Roll");
        g.step("strike", "minecraft:gold_nugget", "X · Strike",
                "Drop every pin in one roll. Add your next two rolls to that frame. Here's a four-pin example.", "domino").at(224, -64)
                .flow("skeleton_pin|4 down", "bowling_scoreboard|X")
                .flow("bowling_pumpkin|4", "bowling_pumpkin|+2 next", "bowling_pumpkin|+1 next", "bowling_scoreboard|7 points");
        g.step("spare", "minecraft:iron_nugget", "/ · Spare",
                "Clear the rack in two rolls and add just your next roll. Try this on the same four-pin lane.", "domino").at(224, 0)
                .flow("skeleton_pin|3 down", "skeleton_pin|Last one", "bowling_scoreboard|3 /")
                .flow("bowling_pumpkin|3", "bowling_pumpkin|+1", "bowling_pumpkin|+2 next", "bowling_scoreboard|6 points");
        g.step("reset", "minecraft:clock", "Watch the pins stand",
                "Wait two seconds after a frame or clear. Without a board, use each fallen pin empty-handed to stand it up.", "domino").at(224, 64)
                .flow("bowling_scoreboard|Scored", "minecraft:clock|2 seconds", "skeleton_pin|Next rack")
                .flow("skeleton_pin|Fallen pin", "skeleton_pin|Empty hand");
        g.step("ten", "minecraft:written_book", "Finish the tenth frame",
                "A final spare grants one extra roll and a strike grants two. Record the score before using the board to reset.", "spare", "strike").at(296, -32)
                .flow("bowling_scoreboard|Spare", "bowling_pumpkin|1 extra")
                .flow("bowling_scoreboard|Strike", "bowling_pumpkin|Extra 1", "bowling_pumpkin|Extra 2")
                .flow("minecraft:writable_book|Write score", "bowling_scoreboard|Empty hand", "skeleton_pin|New game");
    }

    private static void midway(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "play_carnival", "Town life", "Carnival games", "carnival_mallet");
        g.step("start", "ghost_plush", "Host a midway",
                "Put the ticket booth between the timed games. Set Ring Toss and the High Striker down the other end.").at(0, 0)
                .plan("Midway · booth locations", "g..t..z", ".......", ".......", ".......", "r.....s")
                .key('g', "shooting_gallery|Gallery").key('t', "ticket_booth|Tickets")
                .key('z', "whack_a_zombie|Zombies").key('r', "ring_toss|Ring toss").key('s', "high_striker|Striker");
        g.step("booth", "ticket_booth", "Build the ticket booth",
                "Leave two blocks of height for the booth and room beside it for the queue.", "start").at(0, -76)
                .grid("Ticket booth", "ggg", "pdp", "ppp")
                .key('g', "minecraft:glass_pane|Glass pane").key('p', "minecraft:oak_planks|Any planks")
                .key('d', "minecraft:dispenser|Dispenser");
        g.step("tickets", "midway_ticket", "Turn the crank",
                "Use paper to add two tickets per sheet, up to 32. Use the booth empty-handed to print one at a time.", "booth").at(0, -148)
                .flow("minecraft:paper|1 sheet", "ticket_booth|Load", "midway_ticket|2 on roll")
                .flow("ticket_booth|Empty hand", "midway_ticket|1 ticket", "minecraft:clock|Wait ½ s");
        g.step("gallery", "shooting_gallery", "Set up the gallery",
                "Allow three blocks across and two high. Bring snowballs and use a ticket on the counter.", "tickets").at(-84, -148)
                .grid("Shooting gallery", "www", "pbp", "ppp")
                .key('w', "minecraft:orange_wool|Orange wool").key('p', "minecraft:oak_planks|Any planks")
                .key('b', "minecraft:bow|Bow");
        g.step("targets", "minecraft:snowball", "Catch the moving targets",
                "Stay two blocks or more away. Throw through all eight targets into the back wall in 30 seconds.", "gallery").at(-156, -148)
                .plan("Tin targets · opposite directions", "bbbb", "gggg")
                .key('b', "bat_plush|Upper bats").key('g', "ghost_plush|Lower ghosts")
                .flow("midway_ticket|Start", "minecraft:snowball|Lead target", "shooting_gallery|Back wall");
        g.step("mallet", "carnival_mallet", "Make a padded mallet",
                "One mallet works at both the zombie table and the strength tester.", "start").at(88, 0)
                .grid("Carnival mallet", "wlw", ".s.", ".s.")
                .key('w', "minecraft:red_wool|Red wool").key('l', "minecraft:oak_log|Any log")
                .key('s', "minecraft:stick|Stick");
        g.step("zombie", "whack_a_zombie", "Wire the zombie table",
                "Leave two blocks of height. Start with a ticket, then switch to your mallet. Only the starter can score.", "mallet", "tickets").at(88, -148)
                .grid("Whack-a-Zombie", "ttt", "pfp", "psp")
                .key('t', "minecraft:torch|Torch").key('p', "minecraft:oak_planks|Any planks")
                .key('f', "minecraft:rotten_flesh|Rotten flesh").key('s', "minecraft:piston|Piston");
        g.step("pop", "minecraft:zombie_head", "Light eight lamps",
                "A head stays up for one second. Hit its hole with the mallet. Race the 20-second clock.", "zombie").at(160, -148)
                .plan("Five holes · face the table", ".o.o.", "o.z.o")
                .key('o', "minecraft:black_dye|Empty hole").key('z', "minecraft:zombie_head|Whack here")
                .flow("carnival_mallet|Hit", "minecraft:redstone_lamp|Light lamp", "whack_a_zombie|All 8");
        g.step("tower", "high_striker", "Put up the High Striker",
                "Leave five blocks clear above the ground. The bell sits at the top of the tower.", "mallet").at(160, 0)
                .grid("Strength tester", "pbp", "plp", "plp")
                .key('b', "minecraft:bell|Bell").key('p', "minecraft:oak_planks|Any planks")
                .key('l', "minecraft:redstone_lamp|Lamp");
        g.step("ring", "minecraft:bell", "Ring the bell",
                "Let the puck settle and recharge your swing. Left-click the base with the mallet as you fall for a boost.", "tower").at(232, 0)
                .flow("minecraft:clock|Wait", "carnival_mallet|Full swing", "high_striker|Hit base", "minecraft:bell|Aim high");
        g.step("crate", "ring_toss", "Set out nine bottles",
                "Place the crate with a clear top. Mark a throwing line at least three blocks back.", "start").at(-80, 0)
                .grid("Ring Toss", "ggg", "ggg", "sss")
                .key('g', "minecraft:glass_bottle|Bottle").key('s', "minecraft:oak_slab|Wood slab");
        g.step("throw", "toss_ring", "Drop a ring over a neck",
                "Use a ring to lob it onto the crate. Listen for a chime. A missed ring drops where it lands.", "crate").at(-156, 0)
                .plan("Stand back · aim at the top", "..c..", ".....", ".....", "llrll")
                .key('c', "ring_toss|Crate").key('l', "minecraft:white_carpet|Throw line")
                .key('r', "toss_ring|Throw here")
                .flow("minecraft:stick|2 sticks", "minecraft:string|Add string", "toss_ring|4 rings");
        g.step("prizes", "jumbo_pumpkin_plush", "Show off your prizes",
                "A win gives a random prize. Leave a slot free or check your feet. Try a stepped plush display.", "start").at(0, 76)
                .scene("Prize shelf", "ppppp", "ppppp")
                .tier("ppppp", "a.b.c").tier(".j.g.", ".....")
                .key('p', "minecraft:oak_planks|Shelf").key('a', "bat_plush|Bat")
                .key('b', "pumpkin_plush|Pumpkin").key('c', "black_cat_plush|Cat")
                .key('j', "jumbo_pumpkin_plush|Jumbo").key('g', "ghost_plush|Ghost")
                .jump("play_pinatas", "start");
    }

    private static void pinatas(GuideAtlas atlas) {
        var g = new PictureGuide(atlas, "play_pinatas", "Town life", "Piñata party", "star_pinata");
        g.step("start", "pumpkin_pinata", "Fold a paper piñata",
                "Pick the middle dye to choose the shape. The bat breaks first, the pumpkin next and the star lasts longest.").at(0, 0)
                .grid("Pumpkin · eight hits", "psp", "pdp", ".p.")
                .key('p', "minecraft:paper|Paper").key('s', "minecraft:string|String")
                .key('d', "minecraft:orange_dye|Orange dye");
        g.step("bat", "bat_pinata", "A quick round",
                "Black dye makes a bat. Six charged hits burst it, or just three with a piñata stick.", "start").at(0, -72)
                .grid("Bat · six hits", "psp", "pdp", ".p.")
                .key('p', "minecraft:paper|Paper").key('s', "minecraft:string|String")
                .key('d', "minecraft:black_dye|Black dye");
        g.step("star", "star_pinata", "A longer round",
                "Pink dye makes a star. Pass the stick around so five friends can each take one charged swing.", "start").at(0, 72)
                .grid("Star · ten hits", "psp", "pdp", ".p.")
                .key('p', "minecraft:paper|Paper").key('s', "minecraft:string|String")
                .key('d', "minecraft:pink_dye|Pink dye");
        g.step("hang", "minecraft:oak_log", "Hang it under a beam",
                "Leave two blocks clear below a solid beam. Use the piñata on its underside.", "start").at(80, 0)
                .scene("Garden arch · hang at center", "o...o")
                .tier("o.p.o").tier("ooooo")
                .key('o', "minecraft:oak_log|Beam").key('p', "pumpkin_pinata|Hang here");
        g.step("fill", "candy_corn", "Fill nine slots",
                "Anyone can use an item on the piñata. Each use puts the whole held stack inside. Split your treats first.", "hang").at(156, 0)
                .plan("Party mix · one stack per slot", "aca", "bgb", "aca")
                .key('a', "candy_corn|Candy").key('c', "minecraft:cookie|Cookies")
                .key('b', "caramel_apple|Apples").key('g', "ghost_plush|Surprise")
                .jump("play_carnival", "prizes");
        g.step("move", "minecraft:chest", "Keep the party for later",
                "Whoever hung it can sneak-use it empty-handed to get the piñata and its contents back separately.", "fill").at(156, -72)
                .flow("star_pinata|Sneak-use", "minecraft:chest|Contents", "star_pinata|Piñata");
        g.step("stick", "pinata_stick", "Wrap a striped stick",
                "Give the stick time to recharge between swings. Each strong hit counts twice. A weak hit only rocks it.", "fill").at(236, 0)
                .flow("minecraft:stick|2 sticks", "minecraft:red_dye|Red dye", "minecraft:white_dye|White dye", "pinata_stick|Craft")
                .flow("minecraft:clock|Recharge", "pinata_stick|Swing", "pumpkin_pinata|2 hits");
        g.step("burst", "minecraft:firework_star", "Watch for torn paper",
                "Torn paper means you're halfway there. The last swing scatters the contents in a burst of confetti.", "stick").at(312, 0)
                .flow("pinata_stick|3 swings", "bat_pinata|Burst")
                .flow("pinata_stick|4 swings", "pumpkin_pinata|Burst")
                .flow("pinata_stick|5 swings", "star_pinata|Burst");
        g.step("blind", "blindfold", "Blind Luck",
                "For an extra challenge, equip a blindfold in your head slot and land the final hit while wearing it.", "stick").at(312, 72)
                .flow("minecraft:black_wool|Black wool", "minecraft:string|String", "blindfold|Craft")
                .flow("blindfold|Wear", "pinata_stick|Last swing", "minecraft:firework_star|Blind Luck");
    }
}
