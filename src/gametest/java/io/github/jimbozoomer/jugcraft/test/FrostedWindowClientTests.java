package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FrostedWindowClientTests implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = context.worldBuilder().adjustSettings(s -> {
            s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server = world.getServer();
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            BlockPos gallery = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var level = p.level();
                var origin = p.blockPosition();
                var names = new String[]{"rime_glass", "rime_oak_window", "rime_abbey_glass"};
                for (int x = -8; x <= 8; x++) {
                    for (int z = -3; z <= 2; z++)
                        level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                    for (int y = 0; y < 5; y++) {
                        int column = x + 6;
                        if (column < 0 || column > 12) continue;
                        var pos = origin.offset(x, y, 0);
                        if (column % 4 == 0 || y == 4) {
                            level.setBlockAndUpdate(pos, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                        } else if (y == 0) {
                            level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
                        } else {
                            var name = names[column / 4] + (column / 4 == 1 ? "" : "_pane");
                            level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name)).defaultBlockState());
                        }
                    }
                }
                // Evergreen boughs beyond the glass make clear patches and opaque frost easy to distinguish.
                for (int x = -8; x <= 8; x += 4) {
                    for (int y = 0; y < 5; y++) {
                        int radius = (5 - y) / 2;
                        for (int dx = -radius; dx <= radius; dx++)
                            level.setBlockAndUpdate(origin.offset(x + dx, y - 1, -4),
                                    (y < 4 ? Blocks.SPRUCE_LEAVES : Blocks.SNOW_BLOCK).defaultBlockState());
                    }
                }
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(level, origin.getX() + .5, origin.getY() + .7, origin.getZ() + 8.7,
                        Set.of(), 180, 0, true);
                return origin;
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitFor(mc -> mc.level != null && mc.player != null && mc.player.getZ() > gallery.getZ() + 8
                    && mc.level.getBlockState(gallery.offset(-4, 2, 0)).is(
                            BuiltInRegistries.BLOCK.getValue(Jugcraft.id("rime_glass_pane")))
                    && mc.level.getBlockState(gallery.offset(4, 2, 0)).is(
                            BuiltInRegistries.BLOCK.getValue(Jugcraft.id("rime_abbey_glass_pane"))));
            context.waitTicks(25);
            WinterPreview.capture(context, "winter_glaziers_windows");
        } finally {
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle(); });
        }
    }
}
