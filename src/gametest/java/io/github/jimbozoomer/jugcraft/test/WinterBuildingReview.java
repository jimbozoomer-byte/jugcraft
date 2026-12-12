package io.github.jimbozoomer.jugcraft.test;

import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Place the shipped livery and build two samples from the same blocks available to players. */
public final class WinterBuildingReview implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().adjustSettings(cfg -> {
            for (var preset : cfg.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) cfg.setWorldType(preset);
            cfg.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("weather clear");
            server.runCommand("time set 3200");
            server.runCommand("forceload add -32 -32 64 32");
            int floor = server.computeOnServer(s -> {
                var level = s.overworld();
                for (int x = -2; x <= 4; x++) for (int z = -2; z <= 2; z++) level.getChunk(x, z);
                return level.getHeight(Heightmap.Types.WORLD_SURFACE, 0, 0) - 1;
            });
            server.runCommand("fill -29 " + floor + " -24 64 " + floor + " 31 minecraft:snow_block");
            server.runCommand("place template jugcraft:holiday/reindeer_livery 0 " + floor + " 0");
            server.runOnServer(s -> {
                var level = s.overworld();
                var plaque = level.getBlockEntity(new BlockPos(3, floor + 2, 4));
                if (!(plaque instanceof io.github.jimbozoomer.jugcraft.agriculture.ReindeerLivery.NameplateEntity sign)
                        || !sign.text().equals("Juniper"))
                    throw new AssertionError("Missing Juniper stall plaque in the placed livery");
                var gate = level.getBlockState(new BlockPos(4, floor + 1, 5)).getBlock();
                if (!BuiltInRegistries.BLOCK.getKey(gate).getPath().equals("antler_stall_gate"))
                    throw new AssertionError("Missing stall gate");
            });
            var scene = new Sample(world, floor);
            scene.fort();
            scene.storefront();
            scene.view(c, "livery", -.5, 4.0, -8.0, 8.1, 4.1, 4.5);
            scene.view(c, "stalls", 4.8, 1.4, 0.4, 6.1, 1.9, 6.3);
            scene.view(c, "fort", 23.0, 2.85, -2.8, 28.5, 1.7, 5.0);
            scene.view(c, "storefront", 40.5, 2.3, -3.6, 45.0, 3.15, 4.0);
            scene.candy(c);
            System.out.println("WINTER_BUILDING PASS: furnished template and both building kits rendered in a flat test world");
        }
    }

    private record Sample(TestSingleplayerContext world, int base) {
        private void fill(int x, int y, int z, int x2, int y2, int z2, String state) {
            world.getServer().runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s",
                    x, base + y, z, x2, base + y2, z2, state));
        }
        private void put(int x, int y, int z, String state) {
            world.getServer().runCommand(String.format(Locale.ROOT,"setblock %d %d %d %s", x, base + y, z, state));
        }
        private void candy(ClientGameTestContext c) {
            String red="jugcraft:solid_red_candy_cane_block";
            String white="jugcraft:solid_white_candy_cane_block";
            String[] hook={"..####..",".######.","###..###","##....##","##....##","##......"};
            for(int sign:new int[]{1,-1}){
                int foot=sign>0 ? -3 : 19;
                for(int y=1;y<=13;y++)for(int dx=0;dx<8;dx++){
                    if(y<=7 ? dx>=2 : hook[13-y].charAt(dx)!='#')continue;
                    int x=foot+sign*dx;
                    int band=dx<=1 ? y+dx : dx>=6 ? 20-y+dx-6 : 10+dx+(y-11);
                    String color=(band/2)%2==0 ? red : white;
                    String axis=y>=11 && dx>=2 && dx<=5 ? "x" : "y";
                    fill(x,y,-6,x,y,-5,color+"[axis="+axis+"]");
                }
            }
            view(c,"cane_arch",4,5.7,-23,8,6.4,-5);
            view(c,"cane_hook",4,14,-12,1,10.5,-5);
            fill(6,1,-8,10,1,-8,"minecraft:spruce_planks");
            fill(6,2,-8,6,2,-8,red);
            fill(8,2,-8,8,2,-8,"jugcraft:cavern_candy_cane_block");
            fill(10,2,-8,10,2,-8,white);
            view(c,"cane_samples",9.8,3.35,-11.2,8.5,2.55,-7.5);
        }

        private void fort() {
            String wall = "jugcraft:snow_fort_wall[facing=";
            String battlement = "jugcraft:snow_fort_battlement[facing=";
            for (int z : new int[]{3,9}) {
                fill(24,1,z,32,2,z,wall+"north]");
                fill(24,3,z,32,3,z,battlement+"north]");
            }
            for (int x : new int[]{23,33}) {
                fill(x,1,4,x,2,8,wall+"east]");
                fill(x,3,4,x,3,8,battlement+"east]");
            }
            int[] xs={23,33,33,23}, zs={3,3,9,9};
            String[] facing={"south","west","north","east"};
            for (int i=0;i<4;i++) fill(xs[i],1,zs[i],xs[i],2,zs[i],"jugcraft:snow_fort_corner[facing="+facing[i]+"]");
            fill(28,1,2,28,1,5,"jugcraft:snow_fort_tunnel[facing=north]");
            put(28,1,1,"jugcraft:snow_fort_crawl_hatch[half=top,facing=east,open=true]");
            put(25,1,1,"jugcraft:snow_brick_mould[fill=4]");
            put(24,1,1,"jugcraft:ecology_snow_bricks");
        }
        private void storefront() {
            fill(41,1,4,49,4,8,"minecraft:stripped_spruce_wood");
            fill(42,1,5,48,3,7,"minecraft:air");
            fill(41,1,3,49,4,3,"jugcraft:embossed_biscuit_panel[facing=north]");
            for(int x : new int[]{42,43,47,48}) {
                fill(x,2,3,x,3,4,"minecraft:air");
                fill(x,2,4,x,3,4,"jugcraft:boiled_sweet_window[facing=north]");
                put(x,2,6,"minecraft:shroomlight");
            }
            fill(45,1,3,45,2,4,"minecraft:air");
            put(45,1,4,"minecraft:spruce_door[half=lower,facing=north]");
            put(45,2,4,"minecraft:spruce_door[half=upper,facing=north]");
            put(46,2,3,"jugcraft:peppermint_door_handle[face=wall,facing=north]");
            for(int x : new int[]{40,50}) fill(x,1,3,x,4,3,
                    "jugcraft:piped_icing_corner[facing="+(x==40 ? "south" : "west")+"]");
            for (int z=2;z<=10;z++) {
                int rise=Math.min(z-2,10-z);
                fill(40,5+rise/2,z,50,5+rise/2,z,rise==4 ? "jugcraft:chocolate_roof_slab" :
                        rise%2==0 ? "jugcraft:chocolate_roof_stairs[facing="+(z<6?"south":"north")+"]" : "jugcraft:chocolate_roof_tiles");
            }
        }
        private void view(ClientGameTestContext c, String name, double x, double y, double z, double tx, double ty, double tz) {
            double yaw = Math.toDegrees(Math.atan2(x - tx, tz - z));
            double pitch = Math.toDegrees(Math.atan2(y + 1.62 - ty, Math.hypot(tx - x, tz - z)));
            world.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f",x,base + y,z,yaw,pitch));
            c.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x, base + y, z) < .15, 160);
            world.getConnection().waitForClientboundPackets();
            BlockPos focus = BlockPos.containing(tx, base + ty, tz);
            c.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(focus, 0L), 600);
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            c.waitTicks(12);
            c.takeScreenshot("winter_building_"+name);
        }
    }
}

