package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Rebuild the owner's reference angles at player scale, with repeatable lighting. */
public final class HomeInteriorsClientGameTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            world.getConnection().waitForChunksRender();
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            context.getInput().pressKey(InputConstants.KEY_F1);
            var origin = context.computeOnClient(c -> BlockPos.containing(c.player.position()).above(8));
            var scene = new Room(context, world, origin);
            scene.fireside();
            scene.entryway();
            scene.kitchen();
            scene.lounge();
            scene.loft();
            scene.office();
        }
    }

    private record Room(ClientGameTestContext context, TestSingleplayerContext world, BlockPos at) {
        private String id(String block) { return block.contains(":") ? block : "jugcraft:" + block; }

        private void set(int x,int y,int z,String block) {
            world.getServer().runCommand("setblock %d %d %d %s".formatted(
                    at.getX()+x,at.getY()+y,at.getZ()+z,id(block)));
        }

        private void fill(int x,int y,int z,int X,int Y,int Z,String block) {
            world.getServer().runCommand("fill %d %d %d %d %d %d %s".formatted(
                    at.getX()+x,at.getY()+y,at.getZ()+z,at.getX()+X,at.getY()+Y,at.getZ()+Z,id(block)));
        }

        private void shot(String name,double x,double y,double z,double X,double Y,double Z) {
            photograph(context, world, at.getX()+x,at.getY()+y,at.getZ()+z,
                    at.getX()+X,at.getY()+Y,at.getZ()+Z,"home_"+name);
        }

        void fireside() {
            fill(-7,-1,-2,7,-1,8,"grouted_terracotta");
            fill(-7,0,-1,-7,5,8,"cream_wall_panel[facing=east]");
            fill(7,0,-1,7,5,8,"cream_wall_panel[facing=west]");
            fill(-7,5,-2,7,5,8,"minecraft:oak_planks");
            fill(-6,4,3,6,4,3,"minecraft:light[level=14]");
            fill(-3,0,1,-2,0,1,"iron_scroll_screen[facing=south]");
            fill(-4,0,2,-1,0,5,"coral_dot_rug");
            set(-1,0,5,"minecraft:air");
            set(-1,0,1,"woven_fireside_pouf");
            set(0,0,1,"parlor_gramophone[facing=south,has_record=true]");
            set(1,0,1,"cream_base_cabinet[facing=south]");
            set(2,0,1,"cream_kitchen_drawers[facing=south]");
            set(3,0,1,"cream_base_cabinet[facing=south]");
            set(1,1,1,"minecraft:potted_fern");
            set(2,1,1,"hamburger[facing=south]");
            set(3,1,1,"minecraft:lantern");
            fill(-7,0,-1,7,5,-1,"cream_wall_panel[facing=south]");
            fill(-4,0,0,-1,3,0,"carved_mantel[facing=south]");
            fill(-3,0,0,-2,1,0,"minecraft:polished_blackstone");
            fill(-3,0,0,-2,0,0,"brick_firebox[lit=true]");
            set(-4,4,0,"mantel_tower[facing=south]");
            set(-3,4,0,"mantel_houses[facing=south]");
            set(-2,4,0,"trailing_jade_vase[facing=south]");
            set(-1,4,0,"mantel_houses[facing=south]");
            set(1,1,1,"potted_hall_shrub");
            set(0,2,0,"brass_reading_sconce[facing=south]");
            shot("fireside",.11,.48,3.03,.03,.46,1.53);
            shot("hall",2.65,.15,6.6,-.45,.79,1.2);
            shot("brass",1.07,-.5,2.68,.5,.53,1.45);
            shot("joinery",2.04,-.51,3.35,2.21,.72,1.5);
            shot("rug",-1.92,2.3,5.17,-2,.04,4);
            shot("mantel",-2.31,2.93,3.37,-2,4.36,.55);
        }

        void door(int x,int z,String name,String hinge,boolean open) {
            for (int y=0;y<2;y++) set(x,y,z,name+"[facing=north,half="+(y==0?"lower":"upper")
                    +",hinge="+hinge+",open="+open+"]");
        }

        void tall(int x,int y,int z,String name,String facing) {
            for (int row=0;row<2;row++) set(x,y+row,z,name+"[facing="+facing+",part="+row+"]");
        }

        void office() {
            fill(-26,-1,13,-11,-1,23,"minecraft:oak_planks");
            fill(-26,0,13,-11,5,13,"honey_timber_plaster[facing=south]");
            fill(-11,0,14,-11,5,23,"honey_timber_plaster[facing=west]");
            fill(-26,5,14,-11,5,23,"minecraft:oak_planks");
            for (int z : new int[]{16,20}) fill(-25,4,z,-12,4,z,"minecraft:light[level=14]");
            fill(-22,0,14,-20,0,14,"oak_computer_desk[facing=south]");
            set(-22,1,14,"twin_bell_clock[facing=south]");
            set(-21,1,14,"desktop_keyboard_station[facing=south]");
            set(-20,1,14,"desktop_mouse_station[facing=south]");
            set(-20,0,16,"padded_recliner[facing=west]");
            fill(-22,3,14,-20,3,14,"slatted_book_cubby[facing=south]");
            fill(-22,1,13,-20,2,13,"minecraft:glass");
            tall(-19,0,14,"oak_file_drawers","south");
            set(-19,2,14,"desk_globe[facing=south]");
            set(-19,0,15,"colorful_floor_books[facing=south]");
            set(-18,0,14,"cream_office_drawers[facing=south]");
            set(-18,1,14,"office_sprout[facing=south]");
            tall(-17,0,14,"walnut_coat_tree","south");
            set(-16,0,14,"grille_amplifier[facing=south]");
            set(-16,1,14,"pink_skateboard[facing=south]");
            tall(-15,0,14,"ebony_file_drawers","south");
            set(-15,0,15,"striped_floor_case[facing=south]");
            fill(-17,0,15,-16,0,19,"moss_stripe_runner");
            // Cut a stairwell through the landing and leave a clear arrival at its high end.
            fill(-16,5,15,-14,5,15,"minecraft:air");
            fill(-17,4,15,-17,4,16,"minecraft:oak_planks");
            fill(-17,5,15,-17,6,15,"minecraft:air");
            fill(-16,5,16,-14,5,16,"white_loft_rail");
            for (int i=0;i<5;i++) set(-12-i,i,15,"open_oak_treads[facing=east]");
            set(-12,2,17,"botanical_wall_scroll[facing=west]");
            set(-23,0,14,"oak_computer_desk[facing=south]");
            set(-23,1,14,"monitor_input_mat[facing=south]");
            shot("office",-19.49,.24,18.64,-18.17,1.36,14.71);
            shot("screens",-20.52,.37,16.19,-20.46,1.38,14.44);
            shot("recliner",-21.28,-.18,17.25,-19.57,.63,16.49);
            shot("filing",-17.68,.13,17.39,-17.11,1.28,14.43);
            shot("globe",-19.93,1.25,15.82,-18.54,2.24,14.48);
            shot("deck",-15.6,-.12,16.42,-15.5,1.01,14.49);
            shot("treads",-13.74,.4,18.46,-13.72,1.74,15.49);
            shot("scroll",-12.91,1.26,18.18,-11.09,2.49,17.47);
            shot("filecase",-15.91,-.52,16.87,-14.53,.29,15.52);
            shot("deskclock",-22.04,.11,15.51,-21.52,1.27,14.5);
            shot("inputs",-23.14,.46,15.26,-22.44,1.05,14.52);
            shot("cubbies",-21,1.49,16.06,-20.5,3.24,14.17);
        }

        void loft() {
            fill(-26,-1,-4,-10,-1,6,"minecraft:birch_planks");
            fill(-26,0,-4,-10,4,-4,"honey_timber_plaster[facing=south]");
            fill(-10,0,-3,-10,4,6,"honey_timber_plaster[facing=west]");
            fill(-26,4,-3,-10,4,6,"minecraft:birch_planks");
            fill(-23,3,-1,-11,3,-1,"minecraft:light[level=14]");
            fill(-23,3,3,-11,3,3,"minecraft:light[level=14]");
            fill(-20,0,-3,-20,0,5,"white_loft_rail[facing=east]");
            fill(-24,0,-3,-24,3,6,"honey_timber_plaster[facing=east]");
            for (int i=0;i<4;i++) {
                fill(-23+i,1+i,-3,-23+i,1+i,6,"minecraft:dark_oak_planks");
                for (int z=-3;z<=5;z+=2) set(-23+i,i,z,"sloping_oak_rafter[facing=west]");
            }
            set(-19,0,-3,"potted_split_leaf");
            tall(-18,0,-3,"birch_wardrobe","south");
            set(-18,2,-3,"mint_shelf_doll[facing=south]");
            tall(-18,0,-2,"lemon_guitar","south");
            set(-19,0,-1,"wooden_toy_engine[facing=south]");
            set(-17,0,-3,"birch_display_shelf[facing=south]");
            set(-16,0,-3,"birch_desk_extension[facing=south]");
            set(-15,0,-3,"birch_desk_extension[facing=south]");
            set(-14,0,-3,"birch_desk_extension[facing=south]");
            set(-13,0,-3,"birch_writing_desk[facing=south]");
            for (int x=-16;x<=-13;x+=3) fill(x,1,-4,x,2,-4,"attic_casement[facing=south]");
            set(-16,1,-3,"hardback_stack[facing=south]");
            set(-15,1,-3,"white_study_lamp[lit=true]");
            set(-14,1,-3,"blue_desk_clock[facing=south]");
            set(-13,1,-3,"open_laptop[facing=south,lit=true]");
            set(-14,0,-2,"steel_school_chair[facing=west]");
            for (int x=-12;x<=-11;x++) tall(x,0,-3,"birch_drawer_bookcase","south");
            for (int i=0;i<4;i++) set(-16+i%2,0,-1+i/2,"oatmeal_round_rug[facing=north,part="+i+"]");
            set(-12,0,1,"teal_quilt_bed[facing=east,part=foot]");
            set(-11,0,1,"teal_quilt_bed[facing=east,part=head]");
            shot("attic",-16.21,.26,2.35,-16.03,1.29,-2.36);
            shot("study",-15.11,.32,.65,-14.12,1.17,-2.52);
            shot("guitar",-17.05,-.23,-.05,-17.61,.78,-1.68);
            shot("engine",-18.31,-.76,.29,-18.52,.29,-.49);
            shot("doll",-17.12,1.14,-1.28,-17.52,2.28,-2.47);
            shot("quilt",-13.09,.94,3.16,-11.07,.36,1.48);
            shot("oatmeal",-15.36,1.85,.62,-15,.03,.02);
            shot("rafters",-17.91,.04,2.03,-20.67,2.52,.22);
            shot("split",-18.22,-.16,-1.34,-18.49,.51,-2.56);
            shot("laptop",-13.81,.25,-1.4,-12.75,1.21,-2.5);
        }

        void lounge() {
            fill(12,-1,13,24,-1,22,"grouted_terracotta");
            fill(12,0,13,24,4,13,"cream_wall_panel[facing=south]");
            fill(12,0,14,12,4,22,"cream_wall_panel[facing=east]");
            fill(24,0,14,24,4,22,"cream_wall_panel[facing=west]");
            fill(12,4,13,24,4,22,"minecraft:oak_planks");
            for (int z : new int[]{16,20}) fill(13,3,z,23,3,z,"minecraft:light[level=14]");
            for (int x=15;x<=19;x++) {
                fill(x,0,13,x,2,13,"minecraft:light_blue_stained_glass");
                set(x,2,14,(x==15 || x==19 ? "gathered_side_curtain" : "gold_window_fringe")+"[facing=south]");
                set(x,3,14,(x%2==0 ? "tea_tin_ledge" : "floral_plate_ledge")+"[facing=south]");
            }
            set(17,1,14,"red_curtain_pull[facing=south]");
            set(17,0,14,"window_bench[facing=south]");
            set(16,0,14,"ochre_window_seat[facing=south]");
            set(18,0,14,"red_window_seat[facing=south]");
            tall(15,0,14,"parlor_tree","south");
            set(19,0,14,"willow_knitting_basket[facing=south]");
            fill(20,0,14,20,2,14,"narrow_bookcase[facing=south]");
            set(21,0,14,"floor_speaker[facing=south]");
            set(21,1,14,"framed_cassettes[facing=south]");
            fill(22,0,14,23,0,14,"cream_base_cabinet[facing=south]");
            set(22,1,14,"wood_cased_tv[facing=south,lit=true]");
            set(23,1,14,"gold_sunflower_vase[facing=south]");
            fill(22,2,14,23,2,14,"pantry_book_shelf[facing=south]");
            set(14,0,14,"white_iron_radiator[facing=south]");
            set(14,1,14,"walnut_wall_telephone[facing=south]");
            set(14,2,14,"sunflower_wall_basket[facing=south]");
            set(16,0,15,"pink_check_side_table[facing=south]");
            set(16,1,15,"divided_tray[facing=south]");
            for (int i=0;i<2;i++) set(16,0,17-i,"gingham_settee[facing=west,part="+i+"]");
            for (int z=15;z<=17;z++) {
                String table = z==16 ? "striped_runner_table" : "draped_runner_table";
                set(18,0,z,table+(z==17 ? "[facing=south]" : "[facing=north]"));
                set(19,0,z,"painted_dining_table[facing=south]");
            }
            set(19,1,15,"lemon_saucer");
            tall(20,0,17,"butterfly_vitrine","south");
            for (int i=0;i<3;i++) set(22,i,17,"basket_ribbon_fir[facing=south,part="+i+"]");
            set(21,0,17,"wicker_gift_basket[facing=south]");
            fill(21,0,18,23,0,20,"coral_dot_rug");
            shot("lounge",17.3,.78,20.24,18.7,1.15,15.9);
            shot("television",20.74,.14,16.77,22.09,1.58,14.21);
            shot("sofa",18.02,.29,18.42,16.36,.63,16.74);
            shot("linen",20.13,1.47,18.84,18.67,.82,16.41);
            shot("butterfly",20.29,.09,18.93,20.51,1.25,17.48);
            shot("presents",21.55,-.37,18.74,21.58,.41,17.42);
            shot("telephone",15.31,.4,16.27,14.53,1.91,14.08);
            shot("window",17.38,.52,17.36,17.52,2.04,14.24);
            shot("yarn",19.03,.09,14.97,19.48,.36,14.46);
            shot("trays",17.71,.23,16.1,16.54,1.08,15.52);
            shot("beads",16.53,1.34,15.81,17.05,2.99,14.11);
        }

        void kitchen() {
            fill(-8,-1,13,8,-1,23,"herringbone_parquet");
            fill(-8,0,13,8,4,13,"minecraft:smooth_sandstone");
            fill(-8,0,14,-8,4,23,"cream_wall_panel[facing=east]");
            fill(8,0,14,8,4,23,"cream_wall_panel[facing=west]");
            fill(-8,4,13,8,4,23,"minecraft:oak_planks");
            fill(-7,3,16,7,3,16,"minecraft:light[level=14]");
            fill(-7,3,20,7,3,20,"minecraft:light[level=14]");
            fill(-6,0,14,-1,0,14,"cream_base_cabinet[facing=south]");
            set(-4,0,14,"cream_kitchen_drawers[facing=south]");
            set(-4,2,14,"market_kitchen_shelf[facing=south]");
            set(-3,2,14,"kitchen_cutlery_board[facing=south]");
            set(-2,2,14,"crockery_shelf[facing=south]");
            tall(-1,1,14,"paneled_larder","south");
            set(-4,1,14,"berry_preserve_jars[facing=south]");
            set(-3,1,14,"citrus_preserve_jars[facing=south]");
            set(-2,1,14,"blue_rim_plates[facing=south]");
            set(-3,3,17,"wheel_chandelier");
            for (int x : new int[]{-6,-5,0,1}) {
                fill(x,1,13,x,3,13,"minecraft:glass");
                set(x,3,14,x<0 ? "gingham_valance[facing=south]" : "tasseled_swag[facing=south]");
            }
            fill(0,0,14,1,0,14,"cream_base_cabinet[facing=south]");
            set(0,1,14,"plaid_counter_cloth[facing=south]");
            set(1,1,14,"glazed_counter_cabinet[facing=south]");
            set(1,2,14,"slotted_dish_rack[facing=south]");
            set(0,0,15,"open_wicker_hamper[facing=south]");
            tall(2,0,14,"red_enamel_fridge","south");
            fill(3,0,13,3,1,13,"minecraft:air");
            door(3,13,"brass_lever_door","right",false);
            set(4,0,14,"slatted_carrot_crate[facing=south]");
            tall(5,1,14,"arched_stained_glass","south");
            for (int x : new int[]{6,7}) {
                set(x,0,14,"cream_kitchen_drawers[facing=south]");
                set(x,1,14,"floating_oak_shelf[facing=south]");
                set(x,2,14,"berry_preserve_jars[facing=south]");
            }
            shot("kitchen",-5.32,1.13,19.38,-2.78,2.63,15.27);
            shot("rack",-3.01,.86,16.04,-3.03,2.31,14.38);
            shot("china",-2.86,-.02,15.79,-2.71,1.19,14.5);
            shot("wheel",-3.85,.94,19.32,-2.5,3.39,17.5);
            shot("pantry",2.81,-.06,18.52,3.19,1.35,14.4);
            shot("glass",5.14,.32,16.28,5.51,2,14.18);
            shot("hamper",1.64,-.48,16.51,.58,.52,15.42);
            shot("carrots",4.93,-.71,15.65,4.5,.32,14.45);
            shot("plates",.52,.96,16.36,1.49,1.89,14.6);
            shot("swag",.4,1.8,16.17,1,3.73,14.18);
        }

        void entryway() {
            fill(10,-1,-6,27,-1,10,"herringbone_parquet");
            fill(10,0,0,27,5,0,"cream_wall_panel[facing=south]");
            fill(10,0,-6,27,5,-6,"minecraft:stripped_spruce_wood");
            fill(10,0,-5,10,5,9,"cream_wall_panel[facing=east]");
            fill(27,0,-5,27,5,9,"cream_wall_panel[facing=west]");
            fill(10,5,-6,27,5,9,"minecraft:oak_planks");
            for (int z : new int[]{-3,3,7}) fill(11,4,z,26,4,z,"minecraft:light[level=14]");
            fill(14,0,-5,18,1,-5,"hall_book_cubby[facing=south]");
            set(16,0,-5,"cream_kitchen_drawers[facing=south]");
            set(16,1,-5,"minecraft:air");
            fill(15,0,0,16,2,0,"minecraft:air");
            for (int x : new int[]{14,17}) fill(x,0,0,x,2,0,"cream_door_casing[facing=south]");
            fill(15,2,0,16,2,0,"gingham_valance[facing=south]");
            door(15,-1,"divided_light_door","left",false);
            door(16,-1,"divided_light_door","right",true);
            set(17,1,1,"woven_diamond_hanging[facing=south]");
            set(16,3,1,"gilt_hall_clock[facing=south]");
            set(16,0,-4,"potted_topiary");
            fill(11,0,1,12,0,1,"white_iron_radiator[facing=south]");
            for (int row=0;row<3;row++) set(13,row,2,"basket_ribbon_fir[facing=south,part="+row+"]");
            fill(14,0,2,17,0,5,"coral_dot_rug");
            fill(18,0,1,21,2,1,"carved_mantel[facing=south]");
            set(18,3,1,"mantel_tower[facing=south]");
            set(19,3,1,"mantel_houses[facing=south]");
            set(20,3,1,"trailing_jade_vase[facing=south]");
            fill(19,0,1,20,1,1,"minecraft:polished_blackstone");
            fill(19,0,1,20,0,1,"brick_firebox[lit=true]");
            fill(19,0,2,20,0,2,"iron_scroll_screen[facing=south]");
            set(11,1,1,"sunflower_wall_basket[facing=south]");
            set(12,1,1,"brass_reading_sconce[facing=south]");
            shot("entry",15.72,.11,6.24,15.83,1.45,1.1);
            shot("tree",13.7,.06,5.46,13.5,1.48,2.5);
            shot("ribbon",11.5,-.18,3.34,13.5,1.43,2.5);
            shot("basket",14.65,-.77,3.76,13.5,.39,2.5);
            shot("textiles",16.98,.79,3.38,16.93,2.15,1);
            shot("floor",16.17,1.18,-1.09,16,.15,-3.43);
            fill(22,0,0,26,1,0,"minecraft:air");
            fill(24,0,0,24,1,0,"cream_door_casing[facing=south]");
            door(22,0,"paneled_entry_door","left",false);
            door(23,0,"paneled_entry_door","right",false);
            door(25,0,"ivory_filigree_door","left",false);
            door(26,0,"ivory_filigree_door","right",false);
            set(24,0,0,"hall_book_cubby[facing=south]");
            set(24,1,0,"hall_flower_cubby[facing=south]");
            set(24,2,0,"hall_book_cubby[facing=south]");
            fill(21,2,1,23,2,1,"gallery_lattice[facing=south]");
            fill(25,2,1,26,2,1,"framed_pinboard[facing=south]");
            set(21,1,2,"brass_reading_sconce[facing=south]");
            set(22,0,2,"potted_hall_shrub");
            shot("doors",24.5,-.18,4.73,24.5,1.46,1);
            shot("arrival",23.63,.03,6.3,22.5,1.23,1);
            shot("gallery",24.27,.49,2.66,24.2,2.05,1);
            shot("flowers",11.59,.14,2.69,11.77,1.48,1.44);
        }
    }
}
