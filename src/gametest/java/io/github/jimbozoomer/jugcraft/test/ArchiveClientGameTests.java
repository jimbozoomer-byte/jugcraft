package io.github.jimbozoomer.jugcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/** Close views complement the full campus walkthrough. */
public final class ArchiveClientGameTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        String[] rows = {"armillary atlas_globe transit", "star_chart sandglass moon_lamp",
                "folio_stack catalogue book_trolley", "binding_press wax_seals map_drawers",
                "lecture_slate chalk_tray scholar_bust", "tea_service candelabrum violet_urn",
                "pressed_fern cloche"};
        try (var world = c.worldBuilder().adjustSettings(s ->
                s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 8 249 7 180 27");
            world.getConnection().waitForChunksRender();
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill 1 246 1 46 246 10 minecraft:spruce_planks");
            server.runCommand("fill 1 247 2 46 252 2 minecraft:white_terracotta");
            c.getInput().pressKey(o -> o.keyToggleGui);
            int old = c.computeOnClient(mc -> mc.options.fov().get());
            c.runOnClient(mc -> mc.options.fov().set(44));
            for (int i = 0; i < rows.length; i++) {
                int x = 5 + 6*i;
                String[] ids = rows[i].split(" ");
                for (int j = 0; j < ids.length; j++) {
                    server.runCommand("setblock "+(x+j)+" 247 4 minecraft:stripped_dark_oak_log");
                    server.runCommand("setblock "+(x+j)+" 248 4 jugcraft:college_"+ids[j]+"[facing="+
                            (ids[j].equals("transit") ? "east" : "south")+"]");
                }
                server.runCommand("tp @p "+(x+ids.length*.5+.83)+" 248.12 7.04 162 25");
                world.getConnection().waitForChunksRender();
                c.waitTicks(16);
                c.takeScreenshot("study_"+i);
            }
            c.runOnClient(mc -> mc.options.fov().set(old));
            c.getInput().pressKey(o -> o.keyToggleGui);
        }
    }
}
