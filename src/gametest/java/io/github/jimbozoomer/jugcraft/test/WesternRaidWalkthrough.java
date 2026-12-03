package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.raiders.WesternRaidRouteGameTests;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Replays both approaches against a fresh copy of the installed coast. */
public final class WesternRaidWalkthrough implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        String reference=System.getenv("JUGCRAFT_WESTERN_RAID_SAVE");
        if(reference==null) return;
        var save=HarbourWalkthroughWorlds.furnishedSave(context,Path.of(reference).toAbsolutePath().normalize());
        try (var world=save.open()) {
            world.getServer().runOnServer(server->WesternRaidRouteGameTests.checkInstalledCoast(server.overworld()));
        }
    }
}
