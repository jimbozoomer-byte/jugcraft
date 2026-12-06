package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.TabletopDrinkClientGameTests.photograph;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Reuse the same sunlit counter for each course, then inspect the bases through glass. */
public final class TabletopMealClientGameTests implements FabricClientGameTest {
    private record Course(String name, String dishes) {}

    private static final List<Course> COURSES = List.of(
            new Course("bakery", "honey_cookie santa_cookie_plate sweet_berry_cookie food_serving/jugcraft/apple_cider_donut"),
            new Course("fair", "popcorn caramel_popcorn corn_dog classic_corn_dog"),
            new Course("corn", "corn_popsicle melon_popsicle boiled_corn roasted_corn"),
            new Course("sides", "cornbread creamed_corn tortilla tortilla_chip"),
            new Course("lunch", "hamburger chicken_sandwich bacon_sandwich egg_sandwich"),
            new Course("grill", "barbecue_stick taco mutton_wrap stuffed_potato"),
            new Course("supper", "ham smoked_ham grilled_salmon pasta_with_mutton_chop"),
            new Course("vegetables", "ratatouille cabbage_rolls dumplings mushroom_rice"),
            new Course("sushi", "salmon_roll cod_roll kelp_roll kelp_roll_slice"),
            new Course("bowls", "beef_stew chicken_soup baked_cod_stew fish_stew"),
            new Course("soups", "bone_broth corn_soup noodle_soup onion_soup"),
            new Course("garden", "vegetable_soup pumpkin_soup fruit_salad nether_salad"),
            new Course("rice", "cooked_rice fried_rice dog_food horse_feed"),
            new Course("dessert", "glow_berry_custard honey_cookie sweet_berry_cookie fruit_salad"));

    private static Course vanilla(String name,String items) {
        return new Course(name,"food_serving/minecraft/"+items.replace(" "," food_serving/minecraft/"));
    }

    private static final List<Course> PANTRY = List.of(
            vanilla("apples","apple golden_apple enchanted_golden_apple chorus_fruit"),
            vanilla("orchard","melon_slice sweet_berries glow_berries honey_bottle"),
            vanilla("roots","carrot golden_carrot beetroot dried_kelp"),
            vanilla("oven","bread potato poisonous_potato baked_potato"),
            vanilla("stew","mushroom_stew suspicious_stew beetroot_soup rabbit_stew"),
            vanilla("butcher","beef cooked_beef porkchop cooked_porkchop"),
            vanilla("poultry","chicken cooked_chicken rabbit cooked_rabbit"),
            vanilla("chops","mutton cooked_mutton rotten_flesh spider_eye"),
            vanilla("catch","cod salmon tropical_fish pufferfish"),
            new Course("fillets","food_serving/minecraft/cooked_cod food_serving/minecraft/cooked_salmon grilled_salmon steak_and_potatoes"),
            new Course("saucers","food_serving/minecraft/cookie santa_cookie_plate food_serving/jugcraft/bat_wing_cookie food_serving/jugcraft/gingerbread_cookie"),
            new Course("biscuits","food_serving/jugcraft/ecology_maple_cookie food_serving/jugcraft/pocket_holiday_cookie food_serving/jugcraft/jugtania_mana_cookie sweet_berry_cookie"));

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
            var origin = context.computeOnClient(c -> BlockPos.containing(c.player.position()).above(8));
            int x = origin.getX(), y = origin.getY(), z = origin.getZ();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            context.getInput().pressKey(InputConstants.KEY_F1);
            server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_planks"
                    .formatted(x - 4, y - 2, z - 3, x + 7, y, z + 1));
            server.runCommand("fill %d %d %d %d %d %d minecraft:green_terracotta"
                    .formatted(x - 6, y, z - 3, x + 9, y + 5, z - 3));
            for (int edge : List.of(x - 1, x + 4)) {
                server.runCommand("setblock %d %d %d minecraft:lantern".formatted(edge, y + 1, z - 1));
            }
            server.runCommand("fill %d %d %d %d %d %d minecraft:glass"
                    .formatted(x, y + 5, z + 9, x + 3, y + 5, z + 12));
            String[] directions = {"south", "west", "north", "east"};
            var courses = new java.util.ArrayList<>(COURSES);
            courses.addAll(PANTRY);
            String filter = System.getProperty("jugcraft.mealPhotos","");
            // Supply a comma-separated list of namespace/item paths to photograph a large
            // catalog in groups of four. Only place the extra angle grids for the close reviews.
            String gallery = System.getProperty("jugcraft.servingPhotos","");
            if (!gallery.isBlank()) {
                courses.clear();
                String[] paths = gallery.split(",");
                for (int start=0;start<paths.length;start+=4) {
                    var row = new java.util.ArrayList<String>();
                    for (int i=start;i<Math.min(paths.length,start+4);i++) {
                        if (!paths[i].matches("[a-z0-9_]+/[a-z0-9_]+"))
                            throw new IllegalArgumentException("Expected namespace/item, got "+paths[i]);
                        row.add("food_serving/"+paths[i]);
                    }
                    courses.add(new Course("tray_"+start+"_"+paths[start].split("/")[1],String.join(" ",row)));
                }
            }
            for (var course : courses) {
                if (!filter.isEmpty() && !List.of(filter.split(",")).contains(course.name())) continue;
                String[] dishes = course.dishes().split(" ");
                if (!gallery.isBlank()) {
                    server.runCommand("fill %d %d %d %d %d %d minecraft:air"
                            .formatted(x,y+1,z,x+3,y+1,z));
                }
                for (int i = 0; i < dishes.length; i++) {
                    server.runCommand("setblock %d %d %d jugcraft:%s[facing=south]"
                            .formatted(x + i, y + 1, z, dishes[i]));
                    if (!gallery.isBlank()) continue;
                    for (int row = 0; row < directions.length; row++) {
                        server.runCommand("setblock %d %d %d jugcraft:%s[facing=%s]"
                                .formatted(x + i, y + 6, z + 9 + row, dishes[i], directions[row]));
                    }
                }
                photograph(context, world, x + 2.06, y + .81, z + 2.05,
                        x + 2, y + 1.18, z + .5, "meals_" + course.name());
                if (!gallery.isBlank()) continue;
                if (PANTRY.contains(course)) {
                    for (int half=0;half<2;half++) {
                        int mid = x+1+2*half;
                        photograph(context, world, mid+.19, y+.40, z+1.38,
                                mid, y+1.27, z+.5, "detail_"+course.name()+"_"+half);
                    }
                }
                photograph(context, world, x + 2, y + 8.45, z + 12.8,
                        x + 2, y + 6.18, z + 11, "facings_" + course.name());
                photograph(context, world, x + 2, y + .15, z + 12.3,
                        x + 2, y + 6.01, z + 11, "bases_" + course.name());
            }
        }
    }
}
