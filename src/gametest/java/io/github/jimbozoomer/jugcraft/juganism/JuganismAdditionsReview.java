package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Daylight and low light checks for the colored model, window seams, cut pieces, gates and item tints. */
public final class JuganismAdditionsReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -8 78 -8 32 79 25 minecraft:smooth_stone");
            server.runCommand("fill -4 80 0 25 88 0 minecraft:polished_deepslate");
            server.runCommand("fill -4 87 0 25 87 2 minecraft:cut_copper");
            server.runCommand("fill -4 79 8 25 79 10 jugcraft:gray_hdpe_road");
            server.runCommand("fill -4 79 7 25 79 7 jugcraft:yellow_hdpe_road");
            server.runCommand("fill -4 79 11 25 79 11 jugcraft:yellow_hdpe_road");
            String[] colors = {"dark_red", "red", "orange", "yellow", "lime", "green", "cyan", "aqua", "light_blue",
                    "blue", "purple", "magenta", "pink", "brown", "black", "gray", "light_gray", "white"};
            String[] finishes = {"hdpe_block", "reinforced_hdpe_block", "slick_hdpe_block", "glowing_hdpe_block"};
            for (int x = 0; x < colors.length; x++) {
                var color = "jugcraft:" + colors[x] + "_";
                for (int row = 0; row < finishes.length; row++)
                    server.runCommand("setblock " + x + " " + (80 + row) + " 1 " + color + finishes[row]);
                server.runCommand("setblock " + x + " 84 1 " + color + "glow_panel[facing=south]");
                server.runCommand("setblock " + x + " 85 1 " + color + "clear_hdpe_block");
            }
            server.runCommand("fill -1 80 1 -1 85 1 minecraft:polished_deepslate");
            server.runCommand("fill 18 80 1 18 85 1 minecraft:polished_deepslate");
            server.runCommand("fill 0 86 1 17 86 1 minecraft:polished_deepslate");
            server.runCommand("fill 3 80 5 7 80 5 jugcraft:blue_hdpe_fence");
            server.runCommand("setblock 5 80 5 jugcraft:blue_hdpe_fence_gate[facing=south]");
            server.runCommand("fill 10 80 3 14 80 5 jugcraft:dark_red_hdpe_block");
            server.runCommand("fill 10 80 6 14 80 6 jugcraft:dark_red_hdpe_stairs[facing=north]");
            server.runCommand("fill 10 81 3 14 81 3 jugcraft:aqua_clear_hdpe_block");
            server.runCommand("fill 10 82 3 14 82 3 jugcraft:aqua_clear_hdpe_slab");
            server.runCommand("fill 10 81 4 10 81 5 jugcraft:aqua_clear_hdpe_stairs[facing=west]");
            server.runCommand("fill 14 81 4 14 81 5 jugcraft:aqua_clear_hdpe_stairs[facing=east]");
            server.runCommand("setblock 12 81 4 jugcraft:white_glow_panel[facing=up]");
            server.runCommand("tp @p 9 80 15 180 -4");
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(30);
            context.takeScreenshot("hdpe_day");
            server.runCommand("tp @p 15.4 80 8.8 153 4");
            context.waitTicks(12);
            context.takeScreenshot("hdpe_clear");
            server.runCommand("tp @p 4.3 80 7.2 -170 5");
            context.waitTicks(12);
            context.takeScreenshot("hdpe_gate");
            server.runCommand("fill 5 81 3 8 81 4 minecraft:polished_andesite");
            server.runCommand("tp @p 6.5 82 4.4 180 -24");
            context.waitTicks(12);
            context.takeScreenshot("hdpe_lights");
            server.runCommand("fill 5 81 3 8 81 4 minecraft:air");
            server.runCommand("time set midnight");
            server.runCommand("tp @p 7.5 80 13.1 -172 -3");
            context.waitTicks(18);
            context.takeScreenshot("hdpe_night");
            server.runCommand("time set noon");
            server.runCommand("fill 0 79 18 19 79 23 minecraft:spruce_planks");
            server.runCommand("fill 0 80 17 19 84 17 minecraft:stone_bricks");
            server.runCommand("fill 0 84 17 19 84 18 minecraft:dark_oak_planks");
            server.runCommand("fill 0 80 18 19 80 18 minecraft:polished_andesite");
            server.runCommand("fill 0 80 19 19 80 19 minecraft:oak_fence");
            server.runCommand("setblock 4 80 19 minecraft:oak_fence_gate[facing=south]");
            server.runCommand("setblock 1 83 18 minecraft:lantern[hanging=true]");
            server.runCommand("setblock 7 83 18 minecraft:lantern[hanging=true]");
            server.runCommand("tp @p 5.5 80 23.8 166 -5");
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int i = 0; i < 9; i++) {
                    var post = new net.minecraft.core.BlockPos(i, 80, 19);
                    if (i == 4) continue;
                    if (!WorkshopBalloon.spawn(level, Hdpe.COLORS.indexOf(colors[i * 2]),
                            net.minecraft.world.phys.Vec3.atBottomCenterOf(post.above(2)), null, post, null))
                        throw new AssertionError("Balloon on post " + i);
                }
            });
            context.waitTicks(18);
            context.takeScreenshot("balloon_fence");
            server.runCommand("tp @p 6.2 80 21.3 184 -19");
            context.waitTicks(12);
            context.takeScreenshot("balloon_close");
            server.runCommand("tp @p 5.5 80 23.8 166 -5");
            for (int i = 0; i < 9; i++)
                server.runCommand("item replace entity @p hotbar." + i + " with jugcraft:" + colors[2 * i] + "_"
                        + new String[]{"hdpe_stairs", "glowing_hdpe_slab", "hdpe_fence_gate", "hdpe_road",
                                "clear_hdpe_block", "glow_panel", "hdpe_fence", "reinforced_hdpe_block", "hdpe_block"}[i]);
            context.waitTicks(215);
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(12);
            context.takeScreenshot("hdpe_items");
            context.runOnClient(mc -> mc.gui.hud.toggle());
            server.runCommand("fill 13 79 20 23 79 25 minecraft:andesite");
            server.runCommand("fill 14 80 20 16 80 20 jugcraft:orange_hdpe_fence");
            server.runCommand("setblock 17 80 21 jugcraft:orange_hdpe_fence");
            server.runCommand("setblock 18 80 22 jugcraft:orange_hdpe_fence");
            server.runCommand("setblock 19 80 23 jugcraft:orange_hdpe_fence");
            server.runCommand("tp @p 16 80 24.7 206 15");
            context.waitTicks(20);
            context.takeScreenshot("hdpe_diagonal");
            server.runCommand("setblock 16 80 22 jugcraft:obsidian_tnt");
            server.runCommand("tp @p 15.65 80 23.9 -149 27");
            context.waitTicks(14);
            context.takeScreenshot("obsidian_tnt");
        }
    }
}
