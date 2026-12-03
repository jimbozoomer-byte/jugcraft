package io.github.jimbozoomer.jugcraft.test;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** The counter shows each drink at player scale. The glass shelf exposes the cocoa mug's base and all four facings. */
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
        }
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
