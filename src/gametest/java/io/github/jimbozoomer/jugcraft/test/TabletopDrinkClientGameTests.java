package io.github.jimbozoomer.jugcraft.test;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Drinks on a café counter and on glass shelving for rotation and underside checks. */
public final class TabletopDrinkClientGameTests implements FabricClientGameTest {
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
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
            var drinks = List.of("jugcraft:hot_cocoa", serving("coffee"), serving("iced_coffee"),
                    serving("dark_coffee"), serving("beer"), serving("empty"));
            for (int i = 0; i < drinks.size(); i++) {
                int row = i / 3;
                int dx = x + 1 - (i % 3);
                server.runCommand("setblock %d %d %d minecraft:stripped_spruce_wood".formatted(dx, y + row, z - row));
                server.runCommand("setblock %d %d %d %s[facing=south]".formatted(dx, y + row + 1, z - row, drinks.get(i)));
            }
            photograph(context, world, x + .65, y + 1.9, z + 3.65, x + .5, y + 1.85, z, "tabletop_drinks_counter");
            photograph(context, world, x + 2.1, y + 1.1, z + 1.75, x + 1.5, y + 1.23, z + .5, "tabletop_hot_chocolate");
            var facings = List.of("south", "west", "north", "east");
            for (int i = 0; i < facings.size(); i++) {
                int dx = x + 8 + i;
                server.runCommand("setblock %d %d %d minecraft:glass".formatted(dx, y + 2, z));
                server.runCommand("setblock %d %d %d jugcraft:hot_cocoa[facing=%s]".formatted(dx, y + 3, z, facings.get(i)));
            }
            photograph(context, world, x + 10, y + 2.65, z + 3.7, x + 10, y + 3.2, z + .5, "tabletop_drinks_facings");
            photograph(context, world, x + 10, y, z + 2.6, x + 10, y + 3.04, z + .5, "tabletop_drinks_bases");
            int barX = x - 16;
            server.runCommand("fill %d %d %d %d %d %d minecraft:dark_oak_planks"
                    .formatted(barX - 3, y - 1, z - 2, barX + 6, y, z));
            server.runCommand("fill %d %d %d %d %d %d minecraft:gray_terracotta"
                    .formatted(barX - 5, y, z - 3, barX + 8, y + 6, z - 3));
            for (int frameX : List.of(barX - 3, barX + 2)) {
                server.runCommand("fill %d %d %d %d %d %d minecraft:stripped_spruce_wood"
                        .formatted(frameX, y + 1, z - 3, frameX + 4, y + 4, z - 3));
                server.runCommand("fill %d %d %d %d %d %d minecraft:shroomlight"
                        .formatted(frameX + 1, y + 2, z - 4, frameX + 3, y + 3, z - 4));
                server.runCommand("fill %d %d %d %d %d %d minecraft:yellow_stained_glass"
                        .formatted(frameX + 1, y + 2, z - 3, frameX + 3, y + 3, z - 3));
                server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_fence"
                        .formatted(frameX + 2, y + 2, z - 3, frameX + 2, y + 3, z - 3));
            }
            for (int edge : List.of(barX - 1, barX + 4)) {
                server.runCommand("setblock %d %d %d minecraft:lantern".formatted(edge, y + 1, z - 1));
            }
            var cafe = List.of("jugcraft:mulled_cider", "jugcraft:food_serving/jugcraft/pumpkin_spice_latte",
                    "jugcraft:food_serving/jugcraft/mint_tea", "jugcraft:food_serving/jugcraft/pocket_egg_nog");
            for (int i = 0; i < cafe.size(); i++) {
                server.runCommand("setblock %d %d %d %s[facing=south]".formatted(barX + i, y + 1, z, cafe.get(i)));
            }
            photograph(context, world, barX + 2, y + .43, z + 2.44,
                    barX + 2, y + 1.22, z + .5, "cafe_drinks_counter");
            photograph(context, world, barX + .94, y + .38, z + 1.84,
                    barX + 1, y + 1.21, z + .5, "cafe_cider_latte");
            photograph(context, world, barX + 3.06, y + .38, z + 1.84,
                    barX + 3, y + 1.21, z + .5, "cafe_tea_eggnog");
            int shelfX = x + 18;
            int shelfZ = z + 8;
            photographShelf(context, world, cafe, facings, shelfX, y, shelfZ, "cafe_drinks");

            var pantry = List.of("jugcraft:creamy_corn_drink", "jugcraft:melon_juice", "jugcraft:milk_bottle",
                    "jugcraft:orange_juice", "jugcraft:lemonade", "jugcraft:food_serving/jugcraft/cavern_hot_chocolate_bottle");
            for (int edge : List.of(barX - 1, barX + 4)) {
                server.runCommand("setblock %d %d %d minecraft:air".formatted(edge, y + 1, z - 1));
            }
            for (int edge : List.of(barX - 2, barX + 5)) {
                server.runCommand("setblock %d %d %d minecraft:lantern".formatted(edge, y + 1, z - 1));
            }
            for (int i = 0; i < pantry.size(); i++) {
                server.runCommand("setblock %d %d %d %s[facing=south]".formatted(barX - 1 + i, y + 1, z, pantry.get(i)));
            }
            photograph(context, world, barX + 2, y + .65, z + 2.90,
                    barX + 2, y + 1.25, z + .5, "pantry_drinks_counter");
            for (int i = 0; i < pantry.size(); i += 2) {
                photograph(context, world, barX + i + .05, y + .43, z + 1.91,
                        barX + i, y + 1.26, z + .5, "pantry_drinks_pair_" + (1 + i / 2));
            }
            server.runCommand("fill %d %d %d %d %d %d minecraft:air"
                    .formatted(barX - 1, y + 1, z, barX + 4, y + 1, z));
            server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_planks"
                    .formatted(barX - 1, y + 1, z - 2, barX + 3, y + 1, z - 1));
            for (int i = 0; i < pantry.size(); i++) {
                int row = i / 3;
                server.runCommand("setblock %d %d %d %s[facing=south]"
                        .formatted(barX + i % 3, y + 1 + row, z - row, pantry.get(i)));
            }
            photograph(context, world, barX + 1.58, y + 1.16, z + 2.32,
                    barX + 1.5, y + 1.67, z, "pantry_drinks_tiers");
            photographShelf(context, world, pantry.subList(0, 3), facings, shelfX + 9, y, shelfZ, "pantry_milk_and_juices");
            photographShelf(context, world, pantry.subList(3, 6), facings, shelfX + 17, y, shelfZ, "pantry_citrus_and_cocoa");
        }
    }

    private static void photographShelf(ClientGameTestContext context, TestSingleplayerContext world, List<String> drinks,
            List<String> facings, int x, int y, int z, String name) {
        var server = world.getServer();
        server.runCommand("fill %d %d %d %d %d %d minecraft:glass"
                .formatted(x, y + 4, z, x + facings.size() - 1, y + 4, z + drinks.size() - 1));
        for (int row = 0; row < drinks.size(); row++) {
            for (int column = 0; column < facings.size(); column++) {
                server.runCommand("setblock %d %d %d %s[facing=%s]"
                        .formatted(x + column, y + 5, z + row, drinks.get(row), facings.get(column)));
            }
        }
        double centerZ = z + drinks.size() / 2.0;
        photograph(context, world, x + 2.05, y + 7.90, centerZ + 3.12, x + 2, y + 5.18, centerZ, name + "_facings");
        photograph(context, world, x + 2.05, y - .35, centerZ + 2.20, x + 2, y + 5.02, centerZ, name + "_bases");
    }

    private static String serving(String name) {
        return "jugcraft:food_serving/jugcraft/jimta_" + name + "_mug";
    }

    private static void photograph(ClientGameTestContext context, TestSingleplayerContext world,
            double x, double y, double z, double focusX, double focusY, double focusZ, String name) {
        double dx = focusX - x;
        double dz = focusZ - z;
        double eye = context.computeOnClient(client -> client.player.getEyeHeight());
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = Math.toDegrees(Math.atan2(y + eye - focusY, Math.hypot(dx, dz)));
        world.getServer().runCommand(String.format(Locale.ROOT,
                "tp @p %.2f %.2f %.2f %.2f %.2f", x, y, z, yaw, pitch));
        context.waitTicks(16);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot(name);
    }
}
