package io.github.jimbozoomer.jugcraft.client;

/** The errands that happen between the big projects. Commands here are captions, never actions. */
final class EverydayGuides {
    static void add(GuideAtlas atlas) {
        recovery(atlas);
        neighborhood(atlas);
        signals(atlas);
    }

    private static void recovery(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"life_graves","Survival","Retrieve your gear","minecraft:recovery_compass");
        g.step("start","minecraft:recovery_compass","Where did I die?",
                "Type /jugcraft graves. Match the dimension and coordinates to the gear you lost.").at(0,0)
                .flow("minecraft:player_head|Respawn","minecraft:written_book|List graves","minecraft:compass|Find the spot");
        g.step("visit","minecraft:stone_brick_wall","Walk back for free",
                "Use your own marker. Short on space? Take what fits and come back for the rest.","start").at(64,-46)
                .flow("minecraft:recovery_compass|Return","minecraft:stone_brick_wall|Use marker","minecraft:bundle|Free pickup");
        g.step("command","minecraft:paper","No marker in sight",
                "Use the recover command from the list within eight blocks. A record with no marker works anywhere.","visit").at(136,-72)
                .flow("minecraft:written_book|Pick record","minecraft:paper|Copy command","minecraft:chest|Recover");
        g.step("office","minecraft:skeleton_skull","Death's Office",
                "Find an office arch in town. Follow the skull rug to the Reaper or use the open ledger.","start").at(64,48)
                .flow("minecraft:chiseled_stone_bricks|Arch","minecraft:skeleton_skull|Skull rug","minecraft:lectern|Ledger");
        g.step("price","minecraft:gold_nugget","The recovery fee",
                "A marked grave costs 5 Jugs per remaining stack, up to 100. Unmarked graves are free.","office").at(132,82)
                .flow("minecraft:bundle|1 stack","minecraft:gold_nugget|5 Jugs")
                .flow("minecraft:chest|8 stacks","minecraft:gold_ingot|40 Jugs")
                .flow("minecraft:ender_chest|20 or more","minecraft:gold_block|100 Jugs");
        g.step("desk","minecraft:lectern","Bring it all home",
                "Check the price and make space for the whole remainder before paying. Leave through the arch.","office","price").at(188,42)
                .flow("minecraft:book|Preview","minecraft:bundle|Make room","minecraft:emerald|Pay once","minecraft:chest|All gear");
        g.step("armor","minecraft:diamond_chestplate","What gets equipped?",
                "Worn armor returns to empty slots. If you wore a replacement, the old piece goes into your inventory.","visit","desk").at(132,0)
                .flow("minecraft:armor_stand|Empty slot","minecraft:diamond_chestplate|Restored")
                .flow("minecraft:iron_chestplate|Occupied","minecraft:bundle|Old piece");
        g.step("lair","minecraft:shield","Inside boss lairs",
                "Boss lair dimensions keep your inventory on death. Check your gear when you respawn.","start").at(-57,0)
                .flow("minecraft:shield|Lair","minecraft:red_bed|Respawn","minecraft:diamond_sword|Still yours");
    }

    private static void neighborhood(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"town_neighbors","Town life","Friends & land","minecraft:oak_sign");
        g.step("start","minecraft:oak_sign","Meet at spawn",
                "Use /spawn to regroup. Type /warp for the server's list, then /warp followed by a destination.").at(0,0)
                .flow("minecraft:compass|/spawn","minecraft:oak_sign|/warp","minecraft:map|Pick a place");
        g.step("claims","minecraft:grass_block","Claim a chunk",
                "Stand in the Overworld. Check /claim, then /claim buy. Your first four starter claims are free.","start").at(53,-56)
                .scene("Four starter chunks · one tile per chunk","aa.","aa.","...")
                .key('a',"minecraft:grass_block|Claimed")
                .flow("minecraft:map|/claim","minecraft:gold_nugget|Check price","minecraft:oak_fence|/claim buy")
                .jump("exchange","");
        g.step("water","minecraft:water_bucket","When the stream stops",
                "Stand in the receiving claim. Use /claim water true and update the edge. This opens all four sides.","claims").at(108,-97)
                .scene("Water entering from outside","gggss","wwwww","gggss")
                .key('g',"minecraft:grass_block|Outside").key('w',"minecraft:water_bucket|Water").key('s',"minecraft:moss_block|Your land")
                .flow("minecraft:compass|Stand inside","minecraft:lever|Allow water","minecraft:water_bucket|Update edge");
        g.step("trust","minecraft:oak_door","One trusted builder",
                "On your land, use /claim trust with a player name. Use /claim untrust with the same name to remove access.","claims").at(121,-46)
                .flow("minecraft:player_head|Choose friend","minecraft:oak_door|Trust","minecraft:bricks|Build");
        g.step("party","minecraft:campfire","Start a party",
                "Type /party invite followed by an online name. They can click Accept in chat. Check /party for members.","start").at(65,0)
                .flow("minecraft:player_head|Invite","minecraft:paper|Accept","minecraft:campfire|Party");
        g.step("share","minecraft:bricks","Build as a party",
                "Stand in a chunk you own. Use /claim party true to share it with your current party. Use false to stop.","party","claims").at(150,8)
                .flow("minecraft:campfire|Party","minecraft:map|Your chunk","minecraft:lever|Share","minecraft:bricks|Build");
        g.step("radio","walkie_talkie","Nine open channels",
                "Sneak-use to switch power. Use to tune and send text. Anyone carrying a powered radio on that channel can listen.","party").at(105,59)
                .flow("walkie_talkie|Power on","minecraft:comparator|Channel 1–9","minecraft:paper|Send text","walkie_talkie|Same channel");
        g.step("trade","minecraft:emerald","Trade face to face",
                "Hold the stacks in your main hands. Stand in sight within eight blocks. Use /trade followed by their name.","start").at(10,64)
                .flow("minecraft:bread|Your stack","minecraft:emerald|Check offer","minecraft:iron_ingot|Their stack");
        g.step("confirm","minecraft:clock","Two confirmations",
                "Both players must confirm the unchanged offers within 30 seconds. Use /trade cancel to back out.","trade").at(59,104)
                .flow("minecraft:player_head|You confirm","minecraft:player_head|They confirm","minecraft:bundle|Swap stacks");
        g.step("directory","market_directory","Find a workplace",
                "Use /neighbors. Search for a trade and pin a workplace. Look for the market board when you arrive.","start").at(-54,42)
                .flow("market_directory|Directory","minecraft:compass|Pin","town_commission_board|Jobs")
                .jump("market_studies","");
    }

    private static void signals(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"tech_signals","Technology","Signal networks","logic_controller");
        g.step("start","logic_controller","Make a low-stock lamp",
                "Put a sensor on the chest. Connect it to the controller and relay with data cable. Put a lamp beside the relay.")
                .at(0,0).scene("One input · one switched output","..l....","hscccra",".......")
                .key('h',"minecraft:chest|Chest").key('s',"sensor|Sensor").key('c',"data_cable|Data cable")
                .key('l',"logic_controller|Controller").key('r',"relay|Relay").key('a',"minecraft:redstone_lamp|Lamp")
                .flow("sensor|Read","logic_controller|Decide","relay|Switch","minecraft:redstone_lamp|Light");
        g.step("cable","data_cable","Carry a signal",
                "Sandwich three optical fibres between six sheets of plastic. A data line carries readings and switches.","start").at(-60,-52)
                .grid("Data cable × 12","ppp","fff","ppp").key('p',"plastic_sheet|Plastic").key('f',"optical_fibre|Optical fibre")
                .flow("plastic_sheet|6 sheets","optical_fibre|3 fibres","data_cable|12 cables");
        g.step("read","sensor","Read one container",
                "Use the sensor to see its reading. When a block holds several things, it checks energy first, then fluids, then items.","start").at(-66,10)
                .scene("Mount directly on the container","ccc","chc","ccc").tier("...",".s.","...")
                .key('h',"minecraft:chest|Chest").key('s',"sensor|Sensor").key('c',"minecraft:stone_bricks|Floor");
        g.step("channels","minecraft:cyan_dye","Choose two colours",
                "Use cyan dye on the sensor and red dye on the relay. Each use consumes one dye.","start").at(59,0)
                .flow("minecraft:cyan_dye|Cyan","sensor|Read stock")
                .flow("minecraft:red_dye|Red","relay|Switch lamp");
        g.step("low","minecraft:redstone_lamp","Switch on under 25%",
                "Enable a rule on the controller. Choose cyan below 25% and turn red on. Empty the chest to test it.","channels").at(115,-47)
                .flow("minecraft:cyan_dye|Cyan","minecraft:chest|Below 25%","minecraft:red_dye|Red on","minecraft:glowstone|Lit");
        g.step("high","minecraft:lever","Switch off above 75%",
                "Add a second rule. Between the two thresholds the lamp keeps its last state, even as stock moves.","low").at(175,-4)
                .flow("minecraft:cyan_dye|Cyan","minecraft:chest|Above 75%","minecraft:red_dye|Red off","minecraft:redstone_lamp|Dark");
        g.step("debug","control_monitor","Wrong reading?",
                "Sensors of the same colour report their average. Separate them with different dyes to test one chest at a time.","channels").at(116,47)
                .flow("minecraft:chest|Empty","minecraft:chest|Full","control_monitor|Average 50%");
        g.step("override","control_remote","Flip a channel",
                "Bind the remote on the controller. Sneak-use in air to tune it, then use in air. An active rule may switch it back.","start").at(15,62)
                .flow("logic_controller|Bind","control_remote|Tune","relay|Toggle");
    }
}
