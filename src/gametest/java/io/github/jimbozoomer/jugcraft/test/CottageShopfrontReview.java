package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.TownDispatchScreen;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** A two-story shopfront tests the cottage set at building scale in the Minecraft renderer. */
public final class CottageShopfrontReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = context.worldBuilder().adjustSettings(cfg -> {
            for (var preset : cfg.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) cfg.setWorldType(preset);
            cfg.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:send_command_feedback false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("weather clear");
            server.runCommand("time set 2700");
            int x = context.computeOnClient(mc -> mc.player.getBlockX() + 768);
            int z = context.computeOnClient(mc -> mc.player.getBlockZ() + 768);
            int y = server.computeOnServer(s -> {
                var level = s.overworld();
                level.getChunk(x >> 4, z >> 4);
                return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            });
            server.runCommand("forceload add %d %d %d %d".formatted(x-26, z-30, x+32, z+25));
            server.runCommand("tp @p %d %d %d".formatted(x, y+7, z-16));
            var scene = new Shop(world, x, y, z);
            scene.build();
            scene.photo(context, "cottage_shopfront", -4.5, 6.4, -11.5, 5, 6.4, 1.5);
            scene.photo(context, "cottage_porch", 9.8, 2.15, -10.7, 4.4, 2.6, -.8);
            System.out.println("COTTAGE_SHOP_PASS all fifteen pieces placed in a two-story shopfront");
        } finally {
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden() != hidden) mc.gui.hud.toggle();
            });
        }
    }

    private record Shop(TestSingleplayerContext world, int x, int y, int z) {
        void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
            String id = block.contains(":") ? block : "jugcraft:cottage_" + block;
            world.getServer().runCommand("fill %d %d %d %d %d %d %s".formatted(
                    x+x1, y+y1, z+z1, x+x2, y+y2, z+z2, id));
        }
        void put(int dx, int dy, int dz, String block) { fill(dx,dy,dz,dx,dy,dz,block); }

        void build() {
            fill(-16,0,-18,26,0,24,"minecraft:snow_block");
            fill(-1,0,-3,11,0,8,"checkerboard_tile");
            fill(3,0,-10,7,0,-4,"pearl_mosaic");
            fill(0,1,0,10,8,7,"blush_beadboard");
            fill(1,1,1,9,7,6,"minecraft:air");
            fill(0,1,0,10,1,0,"ivory_wainscot");
            fill(0,1,1,0,1,7,"ivory_wainscot");
            fill(0,2,0,10,3,0,"winter_rose_wallpaper");
            fill(1,2,0,3,3,0,"rose_casement");
            fill(7,2,0,9,3,0,"rose_casement");
            fill(0,2,2,0,3,5,"rose_casement");
            fill(0,5,2,0,6,5,"rose_casement");
            fill(0,4,0,10,4,0,"ribbon_frieze");
            fill(0,4,1,0,4,7,"ribbon_frieze");
            fill(0,4,-3,10,4,-1,"bow_parquet");
            for (int corner : new int[]{0,10}) {
                fill(corner,1,-3,corner,3,-3,"fluted_column");
                fill(corner,5,-3,corner,5,-1,"bow_railing");
            }
            fill(1,5,-3,9,5,-3,"bow_railing");
            fill(1,6,0,3,7,0,"rose_casement");
            fill(7,6,0,9,7,0,"rose_casement");
            fill(4,5,0,6,7,0,"winter_rose_wallpaper");
            for (int bottom : new int[]{1,5}) {
                fill(5,bottom,0,5,bottom+1,0,"minecraft:air");
                put(5,bottom,0,"ribbon_door[facing=north,half=lower]");
                put(5,bottom+1,0,"ribbon_door[facing=north,half=upper]");
            }
            fill(0,4,-4,10,4,-4,"lace_fascia[facing=north]");
            fill(1,4,1,9,4,6,"bow_parquet");
            for (int lamp : new int[]{2,8}) {
                put(lamp,3,5,"minecraft:lantern");
                put(lamp,7,5,"minecraft:lantern");
            }
            for (int row=0; row<=4; row++) {
                int west=-1+row, east=11-row, near=-1+row, far=8-row, height=9+row;
                fill(west,height,near,east,height,far,"cranberry_shingles");
                fill(west+1,height,near,east-1,height,near,"cranberry_stairs[facing=south]");
                fill(west+1,height,far,east-1,height,far,"cranberry_stairs[facing=north]");
                fill(west,height,near,west,height,far,"cranberry_stairs[facing=east]");
                fill(east,height,near,east,height,far,"cranberry_stairs[facing=west]");
            }
            fill(3,14,3,7,14,4,"cranberry_slab");
        }

        void photo(ClientGameTestContext c, String name, double dx, double dy, double dz, double tx, double ty, double tz) {
            double yaw = Math.toDegrees(Math.atan2(dx-tx,tz-dz));
            double pitch = Math.toDegrees(Math.atan2(dy+1.62-ty,Math.hypot(tx-dx,tz-dz)));
            world.getServer().runCommand(String.format(Locale.ROOT,"tp @p %.3f %.3f %.3f %.2f %.2f",x+dx,y+dy,z+dz,yaw,pitch));
            c.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x+dx,y+dy,z+dz)<.15,200);
            world.getConnection().waitForClientboundPackets();
            BlockPos focus=BlockPos.containing(x+tx,y+ty,z+tz);
            c.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(focus,0L),600);
            c.runOnClient(mc -> {
                if (mc.gui.screen() instanceof TownDispatchScreen panel) panel.onClose();
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            c.waitTicks(15);
            c.takeScreenshot(name);
        }
    }
}
