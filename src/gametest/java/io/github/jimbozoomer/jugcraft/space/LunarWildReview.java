package io.github.jimbozoomer.jugcraft.space;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class LunarWildReview implements FabricClientGameTest {
    private static void view(ClientGameTestContext ctx, TestSingleplayerContext world, BlockPos root, String name,
                             double x, double y, double z, float yaw, float pitch) {
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(
                s.getLevel(Spaceflight.MOON), root.getX()+.5+x, root.getY()+y, root.getZ()+.5+z, Set.of(), yaw, pitch, true));
        ctx.waitTicks(26);
        world.getConnection().waitForChunksRender();
        ctx.waitTicks(9);
        ctx.takeScreenshot(name);
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
        }).create()) {
            var host = world.getServer();
            world.getConnection().waitForChunksRender();
            host.runCommand("gamemode spectator @p");
            host.runCommand("time set noon");
            host.runCommand("gamerule minecraft:advance_time false");
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            for (var tree : LunarTimber.values()) {
                var root = host.computeOnServer(s -> LunarWildGameTests.find(s.getLevel(Spaceflight.MOON),tree).trunk());
                System.out.println("[wild] "+tree+" "+root);
                view(ctx,world,root,tree.id+"_landscape",19,20,25,143,31);
                view(ctx,world,root,tree.id+"_east",8,3,10,141,6);
                view(ctx,world,root,tree.id+"_west",-9,4,-10,-42,10);
                view(ctx,world,root,tree.id+"_fruit",4,1,4,135,0);
            }
        }
    }
}
