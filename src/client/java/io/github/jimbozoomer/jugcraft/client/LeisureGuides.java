package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.BoardPractice.Demo;

final class LeisureGuides {
    static void add(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"play_tables","Town life","Table games","chess_table");
        g.step("start","chess_table","Invite a neighbour",
                "Use the same table and each take an open seat. Leave the stake at zero for free play. The boards in this guide are local practice.")
                .at(0,0).scene("Sit across from a friend",".w.","...","sbs","...",".r.")
                .key('w',"minecraft:white_carpet|White side").key('r',"minecraft:black_carpet|Black side")
                .key('b',"chess_table|Table").key('s',"minecraft:lantern|Lighting")
                .flow("chess_table|Open table","minecraft:oak_stairs|Take a seat","minecraft:emerald|Free at zero");
        g.step("chess","chess_table","Make a chess table",
                "Use quartz to mark the light squares. Open the pawn, knight or king branch below to try moving a piece.","start")
                .at(-95,0).grid("Chess table","wbw","ppp","s.s")
                .key('w',"minecraft:quartz|Quartz").key('b',"minecraft:ink_sac|Ink")
                .key('p',"minecraft:oak_planks|Planks").key('s',"minecraft:stick|Stick");
        g.step("checkers","checkers_table","Make a checkers table",
                "Use white dye for checkers. Select one of the two connected examples to practise jumping and crowning.","start")
                .at(95,0).grid("Checkers table","wbw","ppp","s.s")
                .key('w',"minecraft:white_dye|Dye").key('b',"minecraft:ink_sac|Ink")
                .key('p',"minecraft:oak_planks|Planks").key('s',"minecraft:stick|Stick");
        g.step("pawn","minecraft:quartz","Advance a pawn",
                "Step forward one square or two on the first move. Capture diagonally. Play either side here. Practice pawns promote to queens.","chess")
                .at(-160,-50).practice(Demo.PAWN);
        g.step("knight","minecraft:iron_horse_armor","Jump with a knight",
                "Two squares in one direction, then one sideways. Try leaping past the pawn to take the black rook.","chess")
                .at(-160,6).practice(Demo.KNIGHT);
        g.step("castle","minecraft:golden_helmet","Castle with a rook",
                "Move the king two squares towards a rook. Neither may have moved. The king cannot start in, cross or land in check.","chess")
                .at(-160,62).practice(Demo.CASTLE);
        g.step("jump","minecraft:black_dye","Chain two jumps",
                "Jump diagonally over a checker. If another capture appears, keep jumping with that same piece. Captures are compulsory.","checkers")
                .at(160,-40).practice(Demo.JUMP);
        g.step("crown","minecraft:gold_nugget","Crown a checker",
                "Reach the far edge. Crowning ends the turn. Move a black piece, then try going backwards with the new king.","checkers")
                .at(160,40).practice(Demo.CROWN);
        g.step("seats","minecraft:oak_stairs","Save the game for later",
                "Closing the table keeps your seat. Leaving an active game forfeits it. After the game both players can request a rematch.","start")
                .at(0,70).flow("chess_table|Close","minecraft:clock|Return later","chess_table|Continue")
                .flow("chess_table|Game over","minecraft:white_dye|Request","minecraft:black_dye|Both agree","chess_table|Rematch");
        tackle(atlas);
    }

    private static void tackle(GuideAtlas atlas) {
        var g=new PictureGuide(atlas,"life_tackle","Farming","Fishing tackle","aquatic_iron_fishing_rod");
        g.step("start","aquatic_iron_fishing_rod","Rig your rod",
                "Reel in before you change tackle. Sneak and use the rod to open its four sockets. Select a fish on the Fishing waters map to plan a trip.")
                .at(0,0).display("Sockets from left to right",java.util.List.of("aquatic_iron_hook|Hook",
                        "aquatic_worm|Bait","aquatic_fishing_line|Line","aquatic_bobber|Bobber"))
                .jump("wild_waters","start");
        g.step("rod","aquatic_iron_fishing_rod","Make the rod",
                "Use two iron ingots along the diagonal, with a stick for the grip and string down the side.","start")
                .at(-70,-52).grid("Iron fishing rod","..i",".is","t.s").key('t',"minecraft:stick|Stick")
                .key('i',"minecraft:iron_ingot|Iron").key('s',"minecraft:string|String");
        g.step("line","aquatic_fishing_line","Make a line","Wrap four strings around an iron ingot. The finished line belongs in the third socket.","start")
                .at(-85,0).grid("Fishing line",".s.","sis",".s.").key('i',"minecraft:iron_ingot|Iron").key('s',"minecraft:string|String");
        g.step("worms","aquatic_worm_farm","Build a worm farm","Fence in one dirt block over a plank base. Use compostable scraps to grow bait.","start")
                .at(0,-65).grid("Worm farm","f.f","fdf","ppp").key('f',"minecraft:oak_fence|Fence")
                .key('d',"minecraft:dirt|Dirt").key('p',"minecraft:oak_planks|Planks");
        g.step("bait","aquatic_worm","Trade scraps for bait","As the compost rises, use an empty hand to harvest a worm per level. Put it in the bait socket.","worms")
                .at(70,-65).flow("minecraft:wheat_seeds|Compost","aquatic_worm_farm|Use empty hand","aquatic_worm|Collect bait","aquatic_iron_fishing_rod|Second socket");
        g.step("box","aquatic_tackle_box","Store a fitted rod","The box has 17 storage slots and four sockets for the rod inside. Kelp or algae also work in the two green corners.","start")
                .at(-70,56).grid("Tackle box","gig","ici","ibi").key('g',"minecraft:green_dye|Green").key('i',"minecraft:iron_ingot|Iron")
                .key('c',"minecraft:chest|Chest").key('b',"minecraft:iron_block|Iron block");
        g.step("knife","aquatic_wooden_fillet_knife","Make a fillet knife",
                "Use spruce to avoid the oak tree tap recipe. The knife returns after each cut until it breaks.","start")
                .at(76,0).grid("Wooden fillet knife","..p",".p.","s..").key('p',"minecraft:spruce_planks|Spruce").key('s',"minecraft:stick|Stick");
        g.step("supper","aquatic_fish_fillet_raw","From hook to supper",
                "Craft one suitable fish with a fillet knife. The species and weight affect the yield.","knife")
                .at(134,42).flow("aquatic_atlantic_cod|One catch","aquatic_wooden_fillet_knife|Fillet","aquatic_fish_fillet_raw|Raw portions",
                        "minecraft:furnace|Cook","aquatic_fish_fillet_cooked|Dinner");
    }
}
