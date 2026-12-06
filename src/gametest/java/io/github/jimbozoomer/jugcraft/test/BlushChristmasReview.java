package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A two-story shop with a standard door for scale and a separate mantel display. */
public final class BlushChristmasReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            CoquetteDecorReview.checkModels(context, java.util.List.of(
                    "pink_christmas_tree", "grand_pink_christmas_tree", "rocking_horse", "porcelain_fawn",
                    "ribbon_teddy", "sugarplum_dancer", "winter_carousel", "pink_poinsettia", "macaron_tree",
                    "strawberry_showcake", "gift_sleigh", "heart_wreath", "ribbon_festoon", "bow_mirror",
                    "heart_mittens", "ribbon_skates", "gilt_star", "sleigh_bells", "crystal_icicles",
                    "snow_cottage", "peppermint_lantern", "pearl_chandelier"));
            world.getServer().runCommand("gamemode spectator @p");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            context.getInput().pressKey(InputConstants.KEY_F1);
            var origin = context.computeOnClient(c -> BlockPos.containing(c.player.position()).above(8));
            new Shop(context, world, origin).show();
            new Shop(context, world, origin.south(20)).shelves();
            context.getInput().pressKey(InputConstants.KEY_F1);
        }
    }

    private record Shop(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at) {
        private String pos(int x,int y,int z) {
            return "%d %d %d".formatted(at.getX()+x,at.getY()+y,at.getZ()+z);
        }

        private void fill(int x,int y,int z,int X,int Y,int Z,String block) {
            world.getServer().runCommand("fill "+pos(x,y,z)+" "+pos(X,Y,Z)+" "+block);
        }

        private void piece(int x,int y,int z,String name) {
            fill(x,y,z,x,y,z,"jugcraft:coquette_"+name+"[facing=south]");
        }

        private void tree(int x,boolean grand) {
            world.getServer().runOnServer(server -> {
                var level = server.overworld();
                var root = at.offset(x,0,2);
                var tree = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("coquette_"+(grand ? "grand_" : "")+"pink_christmas_tree"));
                var state = tree.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
                level.setBlockAndUpdate(root,state);
                tree.setPlacedBy(level,root,state,null,new ItemStack(tree));
            });
        }

        private void shot(String name,double x,double y,double z,double X,double Y,double Z) {
            photograph(context,world,at.getX()+x,at.getY()+y,at.getZ()+z,
                    at.getX()+X,at.getY()+Y,at.getZ()+Z,"blush_"+name);
        }

        void show() {
            fill(-14,-1,-2,14,-1,14,"minecraft:spruce_planks");
            fill(-8,0,1,-8,8,14,"jugcraft:cream_wall_panel[facing=east]");
            fill(9,0,1,9,8,14,"jugcraft:cream_wall_panel[facing=west]");
            fill(-5,-1,2,5,-1,6,"minecraft:pink_wool");
            fill(-5,-1,5,5,-1,5,"minecraft:white_wool");
            fill(-7,-1,-5,8,-1,-1,"minecraft:snow_block");
            fill(-7,0,-5,8,8,-5,"minecraft:cyan_terracotta");
            fill(-14,0,0,14,8,0,"jugcraft:cream_wall_panel[facing=south]");
            for (int x : new int[]{-8,-5,1,6,9}) {
                fill(x,0,0,x,8,0,"minecraft:stripped_cherry_log");
            }
            for (int x : new int[]{-6,-3,3,7}) {
                fill(x-1,1,0,x+1,6,0,"minecraft:light_blue_stained_glass_pane");
                fill(x,1,0,x,6,0,"minecraft:stripped_dark_oak_log");
                fill(x-1,3,0,x+1,3,0,"minecraft:dark_oak_planks");
                fill(x-1,0,-4,x+1,2,-4,"minecraft:spruce_leaves[persistent=true]");
                fill(x-1,3,-4,x+1,3,-4,"minecraft:snow_block");
                fill(x,3,-4,x,5,-4,"minecraft:spruce_leaves[persistent=true]");
                fill(x,6,-4,x,6,-4,"minecraft:snow_block");
            }
            fill(-14,4,0,14,4,0,"minecraft:cherry_planks");
            fill(-14,7,0,14,7,0,"minecraft:cherry_planks");
            fill(-14,8,0,14,8,13,"minecraft:birch_planks");
            fill(-12,6,4,12,6,4,"minecraft:light[level=13]");
            fill(-12,2,5,12,2,5,"minecraft:light[level=12]");
            fill(-1,0,0,-1,1,0,"minecraft:air");
            world.getServer().runCommand("setblock "+pos(-1,0,0)+" minecraft:cherry_door[facing=south,half=lower] replace");
            world.getServer().runCommand("setblock "+pos(-1,1,0)+" minecraft:cherry_door[facing=south,half=upper] replace");
            for (int x=-6;x<=5;x++) piece(x,4,1,"ribbon_festoon");
            piece(-1,2,1,"heart_wreath");
            fill(-1,7,3,-1,7,3,"minecraft:iron_chain");
            fill(-1,6,3,-1,6,3,"minecraft:cherry_planks");
            piece(-1,5,3,"pearl_chandelier");
            fill(6,0,1,8,2,1,"jugcraft:carved_mantel[facing=south]");
            fill(6,0,1,7,1,1,"minecraft:polished_blackstone");
            fill(6,0,1,7,0,1,"jugcraft:brick_firebox[lit=true]");
            fill(6,3,1,8,3,1,"minecraft:cherry_planks");
            piece(6,4,1,"peppermint_lantern");
            piece(7,4,1,"winter_carousel");
            piece(8,4,1,"pink_poinsettia");
            piece(5,0,3,"hatbox_gifts");
            piece(0,0,1,"rocking_horse");
            piece(-4,0,2,"hatbox_gifts");
            piece(-6,0,2,"winter_carousel");
            tree(-3,false);
            tree(3,true);
            fill(-5,0,1,-4,0,1,"minecraft:cherry_planks");
            piece(-5,1,1,"pink_poinsettia");
            piece(-4,1,1,"snow_cottage");
            piece(-4,0,3,"ribbon_teddy");
            piece(-2,0,3,"gift_sleigh");
            piece(1,0,3,"peppermint_lantern");
            shot("trees",.22,1.14,7.63,.28,2.87,2.31);
            shot("parlor",-1.42,.31,5.84,-2.61,1.36,2.39);
            shot("grand",5.14,1.65,7.65,3.48,2.94,2.41);
            world.getServer().runCommand("time set midnight");
            fill(-12,6,4,12,6,4,"minecraft:air");
            fill(-12,2,5,12,2,5,"minecraft:air");
            shot("evening",-.45,1.15,8.5,.26,2.8,2.35);
            world.getServer().runCommand("time set noon");
        }

        void shelves() {
            fill(-12,-1,0,12,-1,8,"minecraft:spruce_planks");
            fill(-12,0,0,12,5,0,"jugcraft:cream_wall_panel[facing=south]");
            fill(-10,3,4,10,3,4,"minecraft:light[level=14]");
            fill(-9,0,1,9,0,1,"minecraft:cherry_planks");
            fill(-9,3,1,9,3,1,"minecraft:cherry_planks");
            String[] shelf = {"rocking_horse","ribbon_teddy","sugarplum_dancer","winter_carousel","porcelain_fawn",
                    "snow_cottage","pink_poinsettia","peppermint_lantern","macaron_tree","strawberry_showcake","gift_sleigh"};
            String[] trim = {"ribbon_skates","heart_mittens","bow_mirror","pearl_chandelier","heart_wreath",
                    "crystal_icicles","gilt_star","sleigh_bells","ribbon_festoon","ribbon_festoon","ribbon_festoon"};
            for (int i=0;i<shelf.length;i++) {
                piece(i-5,1,1,shelf[i]);
                piece(i-5,2,1,trim[i]);
            }
            shot("toys",-3.04,.37,4.12,-2.5,1.94,1.54);
            shot("lights",1.84,.34,3.85,1.48,1.95,1.54);
            shot("sweets",4.05,.32,3.58,4.23,1.85,1.53);
        }
    }
}
