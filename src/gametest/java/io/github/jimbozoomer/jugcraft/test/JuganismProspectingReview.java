package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.FirstBuildsScreen;
import io.github.jimbozoomer.jugcraft.prospecting.OsmiumCheck;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Pre-circuit survey on real new terrain. Never require the client to know where any ore is. */
public final class JuganismProspectingReview implements FabricClientGameTest {
    private static void press(ClientGameTestContext test, String label) {
        test.runOnClient(mc -> mc.gui.screen().children().stream()
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.active && b.visible && label.equals(b.getMessage().getString())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing control " + label))
                .onPress(new MouseButtonInfo(0, 0)));
    }

    @Override public void runTest(ClientGameTestContext test) {
        try (var session = test.worldBuilder().adjustSettings(s -> {
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
            s.setSeed("10311012");
            s.setGenerateStructures(false);
        }).create()) {
            var server = session.getServer();
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode survival @p");
            session.getConnection().waitForChunksRender();
            test.waitTicks(30);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var result = OsmiumCheck.sample(player, 1);
                if (!result.trace() || result.coverage() != 9)
                    throw new AssertionError("Fresh Overworld spawn at " + player.chunkPosition() + " returned " + result);
            });
            test.runOnClient(mc -> mc.gui.setScreen(new FirstBuildsScreen(mc.gui.screen())));
            press(test, "Power");
            press(test, "Look for osmium");
            press(test, "Check for osmium");
            test.waitFor(mc -> mc.gui.screen().getNarrationMessage().getString().contains("Osmium nearby"));
            test.waitTicks(5);
            test.takeScreenshot("osmium_new_terrain");
            test.runOnClient(mc -> mc.gui.screen().onClose());
        }
    }
}
