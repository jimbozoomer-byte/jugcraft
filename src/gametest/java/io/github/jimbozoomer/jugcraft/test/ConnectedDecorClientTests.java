package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * Screenshot gallery for the 13 November decor geometry review, in a disposable world: connected cozyhome tables
 * and fountains in their joined states (including a lone diagonal neighbour, which the blockstates now ignore as the
 * source does), the Christmas tree stacks whose bulb caps and inner branch ring were closed, and the bathtub taps
 * (reviewed, unchanged). It renders and captures; it asserts only that the blocks exist and the shots are taken.
 */
public final class ConnectedDecorClientTests implements FabricClientGameTest {
    private static final String TABLE="homeworks_oak_table",FOUNTAIN="homeworks_andesite_fountain";
    /** Joined layouts as (x,z) cells relative to the group's origin. */
    private static final List<int[][]> LAYOUTS=List.of(
        new int[][]{{0,0}},                                                    // single
        new int[][]{{0,0},{1,0},{2,0}},                                        // row of three
        new int[][]{{0,0},{1,0},{0,1}},                                        // L: one concave corner
        new int[][]{{0,0},{1,0},{0,1},{1,1}},                                  // 2x2: four inner fills
        new int[][]{{0,0},{1,0},{2,0},{0,1},{2,1},{0,2},{1,2},{2,2}},          // ring round an empty cell
        new int[][]{{0,0},{1,1}});                                             // lone diagonal neighbours
    private static final String[] NAMES={"single","row","l","square","ring","diagonal"};

    @Override public void runTest(ClientGameTestContext c){
        for(String name:List.of(TABLE,FOUNTAIN,"homeworks_birch_table","homeworks_andesite_bathtub",
                "holidayworks_christmas_tree_base","holidayworks_christmas_tree_bottom","holidayworks_christmas_tree_middle","holidayworks_christmas_tree_top",
                "holidayworks_red_decorated_christmas_tree_base","holidayworks_red_decorated_christmas_tree_bottom",
                "holidayworks_red_decorated_christmas_tree_middle","holidayworks_red_decorated_christmas_tree_top")){
            var id=Identifier.fromNamespaceAndPath("jugcraft",name);
            if(!BuiltInRegistries.BLOCK.containsKey(id))throw new AssertionError("Missing block "+id);
        }
        // Welcome chat covered the first several joins. Preserve the HUD setting for later fixtures.
        boolean hidden = c.computeOnClient(client -> client.gui.hud.isHidden());
        try(var world=c.worldBuilder().create()){
            world.getConnection().waitForChunksRender();var server=world.getServer();
            c.runOnClient(client -> { if (!client.gui.hud.isHidden()) client.gui.hud.toggle(); });
            server.runCommand("weather clear");
            // Spectator: the camera stays exactly where each tp puts it (no falling between shots).
            server.runCommand("gamemode spectator @a");server.runCommand("time set noon");server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("fill -16 79 -8 16 79 16 minecraft:smooth_stone");
            server.runCommand("fill -16 80 -8 16 90 16 minecraft:air");
            // A one-deep trench in front of the groups lets the low shots look up under table tops and bowls.
            server.runCommand("fill -6 79 -1 9 79 1 minecraft:air");
            for(String block:List.of(TABLE,FOUNTAIN)){
                for(int i=0;i<LAYOUTS.size();i++){
                    for(int[] cell:LAYOUTS.get(i))server.runCommand("setblock "+cell[0]+" 80 "+(4+cell[1])+" jugcraft:"+block);
                    c.waitTicks(20);
                    // Frame the joined footprint. The old fixed camera left single taps and seams tiny.
                    double width=1+Arrays.stream(LAYOUTS.get(i)).mapToInt(p -> p[0]).max().orElseThrow();
                    double depth=1+Arrays.stream(LAYOUTS.get(i)).mapToInt(p -> p[1]).max().orElseThrow();
                    double x=width/2, z=4+depth/2, offset=.8+.53*Math.max(width,depth);
                    String name="nov13_"+block+"_"+NAMES[i];
                    photograph(c,world,x-offset,79.1+offset,z-offset,x,80.52,z,name+"_front");
                    photograph(c,world,x+offset,79.1+offset,z+offset,x,80.52,z,name+"_back");
                    photograph(c,world,x+offset,78.48,1.85,x,80.43,z,name+"_low");
                    server.runCommand("fill -4 80 0 8 83 10 minecraft:air");
                }
            }
            // A filled fountain basin stays open to the top on purpose; the water sits inside the joined rim.
            for(int[] cell:LAYOUTS.get(2))server.runCommand("setblock "+cell[0]+" 80 "+(4+cell[1])+" jugcraft:"+FOUNTAIN+"[contains=water]");
            c.waitTicks(20);photograph(c,world,-.85,81.4,3.15,1,80.52,5,"nov13_"+FOUNTAIN+"_l_water");
            server.runCommand("fill -4 80 0 8 83 10 minecraft:air");
            // Different woods retain their own closed edges; matching tables alone join.
            server.runCommand("setblock 0 80 4 jugcraft:"+TABLE);server.runCommand("setblock 1 80 4 jugcraft:homeworks_birch_table");
            c.waitTicks(20);photograph(c,world,-.5,80.7,3,1,80.52,4.5,"nov13_table_oak_birch_join");
            server.runCommand("fill -4 80 0 8 83 10 minecraft:air");
            // Christmas trees: full stacks (plain and red), and a base and a bottom left as the top of the stack.
            String[] sections={"base","bottom","middle","top"};
            for(int s=0;s<4;s++){
                server.runCommand("setblock 0 "+(80+s)+" 4 jugcraft:holidayworks_christmas_tree_"+sections[s]+"[facing=south]");
                server.runCommand("setblock 4 "+(80+s)+" 4 jugcraft:holidayworks_red_decorated_christmas_tree_"+sections[s]+"[facing=south]");
            }
            server.runCommand("setblock 8 80 4 jugcraft:holidayworks_red_decorated_christmas_tree_base[facing=south]");
            server.runCommand("setblock 11 80 4 jugcraft:holidayworks_red_decorated_christmas_tree_base[facing=south]");
            server.runCommand("setblock 11 81 4 jugcraft:holidayworks_red_decorated_christmas_tree_bottom[facing=south]");
            c.waitTicks(30);
            photograph(c,world,2.5,80.2,.45,2.5,82,4.5,"nov13_trees_eye_level");
            photograph(c,world,4.5,79.5,2.5,4.5,82.4,4.5,"nov13_red_tree_from_below");
            photograph(c,world,10,81.8,2.4,10,81,4.5,"nov13_tree_tops_base_and_bottom");
            photograph(c,world,2.5,83.5,8,2.5,82,4.5,"nov13_trees_back_above");
            server.runCommand("fill -4 80 0 14 86 10 minecraft:air");
            // Bathtub with running taps (back part triggered): the taps' 0.4 px overhang was reviewed and left as supplied.
            server.runCommand("setblock 0 80 4 jugcraft:homeworks_andesite_bathtub[facing=south,part=front]");
            server.runCommand("setblock 0 80 5 jugcraft:homeworks_andesite_bathtub[facing=south,part=back,triggered=true]");
            c.waitTicks(20);
            photograph(c,world,1.9,80.55,3.15,.5,80.48,5,"nov13_bathtub_taps_front");
            // Worst case for the overhang: a pit behind the tub puts the eye (about 80.1) under the taps (80.75).
            server.runCommand("fill -1 79 7 2 79 9 minecraft:air");
            photograph(c,world,.9,78.55,7.1,.5,80.72,5.85,"nov13_bathtub_taps_behind_low");
        } finally {
            c.runOnClient(client -> { if (client.gui.hud.isHidden() != hidden) client.gui.hud.toggle(); });
        }
    }
}
