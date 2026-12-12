package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import static io.github.jimbozoomer.jugcraft.space.LunarReview.view;

/** Photograph newly generated orchards and the view of their surrounding district. */
public final class LunarGroveReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList())
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
        }).create()) {
            var host = world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for (var kind : LunarDistricts.Kind.values()) {
                BlockPos c = host.computeOnServer(server -> {
                    var w = server.getLevel(Spaceflight.MOON);
                    var p = server.getPlayerList().getPlayers().getFirst();
                    var site = LunarGameTests.find(w, kind);
                    var at = site.center();
                    p.teleportTo(w, at.getX()+.5, at.getY()+4, at.getZ()+.5, Set.of(), 180, 0, true);
                    return at;
                });
                ctx.waitTicks(35);
                host.runOnServer(server -> {
                    var w = server.getLevel(Spaceflight.MOON);
                    Lunaryan.staff(w,new LunarDistricts.Site(c,kind));
                });
                view(ctx, world, c, 10, 4, -14, -116, -5, kind.id+"_grove");
                view(ctx, world, c, 14, 2, -14, -145, -21, kind.id+"_fruit");
                view(ctx, world, c, 1, 3, 9, 180, -6, kind.id+"_approach");
                view(ctx, world, c, -4, 17, 11, -163, 37, kind.id+"_plan");
                view(ctx, world, c, 0, 4, 8, 0, 2, kind.id+"_south");
                view(ctx, world, c, -7, 2, -6, 84, -5, kind.id+"_west");
                view(ctx, world, c, 7, 2, -7, -90, -5, kind.id+"_east");
                view(ctx, world, c, 0, 5, -15, 180, 0, kind.id+"_hall");
                view(ctx, world, c, 1, 17, -10, 5, 40, kind.id+"_south_high");
                switch (kind) {
                    case BELL -> {
                        view(ctx, world, c, -13, 2, 0, 90, 12, "punt");
                        view(ctx, world, c, -13, 2, -7, 90, 6, "charted");
                    }
                    case MILK -> {
                        view(ctx, world, c, 5, -1, -22, 90, 5, "cellar");
                        view(ctx, world, c, -2, 2, 14, 24, 8, "cattle");
                    }
                    case GATE -> {
                        view(ctx, world, c, -3, 2, 1, 58, -20, "lookout");
                        view(ctx, world, c, 1, -2, -18, 172, 3, "keeper");
                    }
                }
            }
        }
    }
}
