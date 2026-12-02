package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** The view coordinates are local to each structure, with Y measured from the entrance floor. */
public final class FrontierNeighborsWalkthrough implements FabricClientGameTest {
    private record View(String name, double x, double y, double z, double aimX, double aimY, double aimZ) {}
    private record Site(String template, int x, View... views) {}
    private static final Site[] SITES = {
        new Site("goblin_foundry_court_v2", 0,
                new View("freight_yard", 38, 18, -15, 15, 6, 12),
                new View("foundry_lane", 18.0, 3.2, 12.4, 8, 5, 7),
                new View("salvage_bar", 18, 0.9, 24.8, 10, 2.7, 18.4),
                new View("bar_interior", 6.7, 0.55, 14.7, 5.1, 2.45, 21),
                new View("kiln_drum", 13, 6.2, -8, 5, 6, 4),
                new View("dispatch_clock", 17, 11, -12, 19, 7, 13),
                new View("crawler", 28.5, 2.0, -1.5, 23.5, 2.2, 5.0)),
        new Site("goblin_stilt_quay_v2", 160,
                new View("air_station", 36, 21, 51, 16, 16, 12),
                new View("catwalks", 32, 8, 33, 14, 10, 15),
                new View("sail_loft", 15, 5, 34, 8, 8, 23),
                new View("quay_dispatch", 35, 6, 32, 26, 8, 22),
                new View("catwalk_stair", 17, 3.5, 27, 16, 9, 16)),
        new Site("woodland_bridgewright_lodge", 320,
                new View("bridgewright_lodge", 28, 15, 32, 11, 4, 8)),
        new Site("coastal_star_observatory", 480,
                new View("star_observatory", 24, 11, 27, 10, 3, 8))
    };

    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setWorldType(new WorldCreationUiState.WorldTypeEntry(settings.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            var server = world.getServer();
            c.runOnClient(client -> {
                client.options.chatVisibility().set(ChatVisiblity.HIDDEN);
                client.options.fov().set(48);
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            for (var site : SITES) {
                server.runCommand("tp @p " + (site.x + 12) + " 90 10");
                world.getConnection().waitForChunksRender();
                int y = server.computeOnServer(mc -> {
                    var level = mc.overworld();
                    var template = level.getStructureTemplateManager().get(Jugcraft.id("frontier/" + site.template)).orElseThrow();
                    for (int cx = site.x >> 4; cx <= (site.x + template.getSize().getX() - 1) >> 4; cx++) {
                        for (int cz = 0; cz <= (template.getSize().getZ() - 1) >> 4; cz++) level.getChunk(cx, cz);
                    }
                    var pos = new BlockPos(site.x, level.getHeight(Heightmap.Types.WORLD_SURFACE, site.x, 0) - 1, 0);
                    if (!level.getBlockState(pos).is(Blocks.GRASS_BLOCK))
                        throw new AssertionError("Missing flat-world grass at " + pos);
                    if (!template.placeInWorld(level, pos, pos, new StructurePlaceSettings(), level.getRandom(), 2))
                        throw new AssertionError("Could not place " + site.template);
                    return pos.getY();
                });
                for (var view : site.views) {
                    server.runCommand("execute as @p at @s anchored eyes run tp @s " + (site.x + view.x) + " " + (y + view.y) + " " + view.z
                            + " facing " + (site.x + view.aimX) + " " + (y + view.aimY) + " " + view.aimZ);
                    c.waitTicks(35);
                    world.getConnection().waitForChunksRender();
                    c.takeScreenshot("frontier_" + view.name);
                }
                if (site.template.equals("goblin_foundry_court_v2")) {
                    // Bring this yard's actual crew into the same light to compare silhouettes at player scale.
                    server.runCommand("team add freight_review");
                    server.runCommand("team modify freight_review nametagVisibility never");
                    server.runCommand("team join freight_review @e[tag=jugcraft_frontier_neighbor]");
                    photographCrawlerScale(c, world, y);
                    String[] jobs = {"riveter", "trader", "pilot"};
                    for (int i = 0; i < jobs.length; i++) {
                        server.runCommand("tp @e[tag=jugcraft_frontier_" + jobs[i] + "] " + (12.8 + 1.7 * i)
                                + " " + (y+1) + " 33.5 " + (i*12 - 12) + " 0");
                    }
                    server.runCommand("execute as @p at @s anchored eyes run tp @s 14.5 " + (y+0.45)
                            + " 38.1 facing 14.5 " + (y+1.68) + " 33.5");
                    c.waitTicks(40);
                    var group = new AABB(11, y, 32, 18, y + 4, 35);
                    int uniforms = c.computeOnClient(mc -> mc.level.getEntitiesOfClass(Entity.class, group,
                            FrontierNeighbors::hasFreightUniform).size());
                    if (uniforms != 3) throw new AssertionError("Expected all three visible freight uniforms, got " + uniforms);
                    c.takeScreenshot("frontier_freight_crew");
                    server.runCommand("fill 9 " + y + " 30 21 " + y + " 37 minecraft:dark_oak_planks");
                    server.runCommand("fill 9 " + (y + 1) + " 31 21 " + (y + 5) + " 31 minecraft:smooth_sandstone");
                    for (int i = 0; i < jobs.length; i++) {
                        double x = 12.8 + 1.7 * i;
                        server.runCommand("execute as @p at @s anchored eyes run tp @s " + (x + .8) + " " + (y + .35)
                                + " 35.28 facing " + x + " " + (y + 1.68) + " 33.5");
                        c.waitTicks(20);
                        world.getConnection().waitForChunksRender();
                        c.takeScreenshot("frontier_portrait_" + jobs[i]);
                    }
                }
            }
        }
        naturalFreightViews(c);
    }

    /** Both track sets and the human-height mannequin stand on the same paving at the same depth. */
    private static void photographCrawlerScale(ClientGameTestContext c, TestSingleplayerContext world, int y) {
        var server = world.getServer();
        server.runCommand("fill 12 " + y + " -12 30 " + y + " -3 minecraft:andesite");
        server.runOnServer(mc -> {
            var level = mc.overworld();
            String[] machineIds = {"goblin_salvage_crawler", "goblin_heavy_recovery_crawler"};
            int[] frontX = {27, 18};
            for (int i = 0; i < machineIds.length; i++) {
                var block = (MultiDecorationBlock) BuiltInRegistries.BLOCK.getValue(Jugcraft.id(machineIds[i]));
                var front = new BlockPos(frontX[i], y + 1, -5);
                for (int part = 0; part < block.cells().length; part++) {
                    var state = block.defaultBlockState().setValue(MultiDecorationBlock.FACING, Direction.EAST)
                            .setValue(block.partProperty(), part).setValue(MultiDecorationBlock.LIT, true);
                    level.setBlock(block.partPos(front, Direction.EAST, part), state, 2);
                }
            }
        });
        server.runCommand("summon minecraft:mannequin 20.3 " + (y + 1) + " -5.5 {immovable:true,hide_description:true,Rotation:[168f,0f]}");
        server.runCommand("tp @e[tag=jugcraft_frontier_riveter] 22.0 " + (y + 1) + " -5.5 169 0");
        server.runCommand("execute as @p at @s anchored eyes run tp @s 23.3 " + (y + 1.3)
                + " -15.3 facing 21.1 " + (y + 2.0) + " -5.6");
        c.waitTicks(35);
        world.getConnection().waitForChunksRender();
        c.takeScreenshot("frontier_crawler_scale");
    }

    /** Verify the native start, approach depth and crew before photographing the inhabited coastline. */
    private static void naturalFreightViews(ClientGameTestContext c) {
        boolean hudWasHidden = c.computeOnClient(mc -> mc.gui.hud.isHidden());
        try (var world = c.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setSeed("7291351");
            settings.setWorldType(new WorldCreationUiState.WorldTypeEntry(settings.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
            settings.setGenerateStructures(true);
        }).create()) {
            var server = world.getServer();
            c.runOnClient(mc -> {
                mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
                mc.options.fov().set(54);
                mc.options.renderDistance().set(11);
                mc.options.broadcastOptions();
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("time set 3000");
            server.runCommand("weather clear");
            server.runOnServer(mc -> mc.getPlayerList().setViewDistance(11));
            var piece = server.computeOnServer(mc -> {
                var level = mc.overworld();
                var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
                var holder = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Jugcraft.id("goblin_freight_yard")));
                var located = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder),
                        new BlockPos(-3552,63,2032), 2, false);
                if (located == null) throw new AssertionError("Could not locate a coastal freight port");
                var pos = located.getFirst();
                var start = level.structureManager().getStartForStructure(holder.value(),level.getChunkAt(pos));
                if (start == null || !start.isValid()) throw new AssertionError("Native port start missing at " + pos);
                return (PoolElementStructurePiece) start.getPieces().getFirst();
            });
            var box = piece.getBoundingBox();
            var origin = piece.getPosition();
            var rotation = piece.getRotation();
            var middle = origin.offset(new BlockPos(49,19,38).rotate(rotation));
            server.runCommand("tp @p " + middle.getX() + " " + middle.getY() + " " + middle.getZ());
            server.runCommand("forceload add " + box.minX() + " " + box.minZ() + " " + box.maxX() + " " + box.maxZ());
            var bounds = new AABB(box.minX(),box.minY(),box.minZ(),box.maxX()+1,box.maxY()+1,box.maxZ()+1);
            c.waitFor(client -> client.level.getEntitiesOfClass(Entity.class,bounds,FrontierNeighbors::hasFreightUniform).size()==3, 1600);
            server.runOnServer(mc -> {
                var level = mc.overworld();
                for (int z=40; z<=84; z++) {
                    for (int x=48; x<=50; x++) {
                        var water = origin.offset(new BlockPos(x,5,z).rotate(rotation));
                        if (!level.getFluidState(water).is(FluidTags.WATER)
                                || !level.getFluidState(water.below()).is(FluidTags.WATER)
                                || !level.getBlockState(water.above()).getCollisionShape(level,water.above()).isEmpty())
                            throw new AssertionError("Blocked boat channel at " + water);
                    }
                }
                verifyFreightFittings(level, origin, rotation);
                Jugcraft.LOGGER.info("Scrapwater freight route and missing-cargo counter verified at {} facing {} on seed 7291351",origin,rotation);
            });
            for (var v : new View[]{
                    new View("port_approach", 55,33,108, 49,15,26),
                    new View("port_roofs", 96,47,93, 47,14,33),
                    new View("port_west", 1,42,100, 47,17,29),
                    new View("port_water", 51,6.4,73, 49,19,21),
                    new View("port_landing", 63,7,57, 40,15,31),
                    new View("port_dock", 36,11,61, 15,12,46),
                    new View("port_auction", 54,12,65, 80,13,46),
                    new View("port_upper", 31,14,31, 48,24,15),
                    new View("port_pilot", 48,28,16, 49,29,10),
                    new View("port_seaward", 49,32,16, 52,7,55),
                    new View("claim_from_boat", 48,5.9,45, 33,9.7,32),
                    new View("claim_counter", 38.85,8.9,32.85, 33.2,9.4,32.05),
                    new View("claim_window", 38.6,8.0,34.25, 33.2,9.18,32.05),
                    new View("claim_goblin_height", 36.8,7.45,33.9, 32.2,9.0,33.6),
                    new View("claim_casks", 37.9,7.85,31.6, 32.7,9.1,30.1),
                    new View("freight_post", 37.0,8.0,37.1, 34.6,9.8,35.4),
                    new View("freight_fish", 27.5,8.3,60.3, 22.2,9.25,55.8),
                    new View("freight_treads", 30.7,8.15,45.6, 24.2,9.1,42.4),
                    new View("freight_drydock", 70.7,8.4,50.15, 72.1,9.5,54.5),
                    new View("freight_chandlery", 69.7,8.3,34.8, 77.5,10.2,39.65),
                    new View("freight_landing", 57,5.9,64.5, 62.4,6.75,60.6),
                    new View("freight_galley", 58.8,21.7,19.3, 51.1,22.1,16.1),
                    new View("freight_bar", 52.3,21.15,19.65, 48.6,22.25,15.7),
                    new View("freight_bunks", 32.8,21.0,18.4, 36.8,22,15.3),
                    new View("freight_charts", 49.1,28.65,10.0, 46.25,29.0,6.85),
                    new View("freight_chart_detail", 46.85,29.02,8.6, 46.51,28.76,7.5),
                    new View("freight_spyglass", 50.0,28.2,12.0, 53.7,29.05,14.15),
                    new View("claim_dusk", 38.75,8.30,33.45, 33.1,9.45,32.05)}) {
                if (v.name.equals("claim_dusk")) server.runCommand("time set 13000");
                Vec3 eye = point(origin,rotation,v.x,v.y,v.z);
                Vec3 aim = point(origin,rotation,v.aimX,v.aimY,v.aimZ);
                server.runCommand("execute as @p at @s anchored eyes run tp @s " + eye.x + " " + eye.y + " " + eye.z
                        + " facing " + aim.x + " " + aim.y + " " + aim.z);
                // Wait for the harbour in the camera's view. Unrelated terrain at the
                // outer streaming radius can still be decorating while the town is visible.
                var target = BlockPos.containing(aim);
                var farBank = origin.offset(new BlockPos(49,9,-10).rotate(rotation));
                c.waitFor(client -> client.level.hasChunk(target.getX() >> 4, target.getZ() >> 4)
                        && client.level.hasChunk(farBank.getX() >> 4,farBank.getZ() >> 4), 2400);
                c.waitTicks(110);
                c.takeScreenshot("frontier_" + v.name);
            }
            server.runCommand("forceload remove " + box.minX() + " " + box.minZ() + " " + box.maxX() + " " + box.maxZ());
        } finally {
            c.runOnClient(mc -> {
                if (mc.gui.hud.isHidden() != hudWasHidden) mc.gui.hud.toggle();
            });
        }
    }

    /** Check every family, its fastenings and its multipart footprint after native coastal generation. */
    private static void verifyFreightFittings(ServerLevel level, BlockPos origin, Rotation rotation) {
        record Prop(String name, int x, int y, int z) {}
        for (var prop : new Prop[]{
                new Prop("salvage_tun", 34,8,29), new Prop("salvage_tun", 34,8,31),
                new Prop("split_claim_hatch", 33,8,34), new Prop("claim_tag_rail", 31,9,33),
                new Prop("patch_pane_lantern", 34,10,33), new Prop("hanging_key_sign", 34,10,36),
                new Prop("green_seam_crate", 35,8,36), new Prop("rope_bound_pile_sleeve", 34,8,35),
                new Prop("riveted_knee_brace", 35,11,35), new Prop("salt_worn_hull_boards", 83,9,39),
                new Prop("salt_worn_hull_slab", 35,7,51), new Prop("salt_worn_hull_stairs", 30,8,37),
                new Prop("crooked_amber_sash", 75,9,38), new Prop("spliced_sailcloth_awning", 72,11,43),
                new Prop("scrap_flashing", 88,15,57), new Prop("fishing_float_curtain", 80,10,39),
                new Prop("hanging_bottle_sign", 55,24,21), new Prop("hanging_spool_sign", 70,10,45),
                new Prop("hanging_wrench_sign", 28,10,38), new Prop("forwarding_box", 72,9,40),
                new Prop("freight_stencil_plate", 20,8,54), new Prop("freight_stencil_plate_fish", 22,8,54),
                new Prop("freight_stencil_plate_cog", 27,8,47), new Prop("open_ballast_bin", 22,8,59),
                new Prop("tied_provision_sacks", 25,8,59), new Prop("fish_lot_tray", 23,9,57),
                new Prop("spliced_fluke_anchor", 72,8,54), new Prop("snatch_block_hook", 74,16,61),
                new Prop("hawser_coil", 58,8,51), new Prop("rivet_bucking_bench", 26,8,46),
                new Prop("crawler_tread_rack", 27,8,43), new Prop("bilge_pump_outlet", 64,6,53),
                new Prop("hull_rib_bar_front", 47,21,18), new Prop("header_keg", 48,22,16),
                new Prop("bottle_pigeonholes", 47,23,13), new Prop("mess_table", 56,21,15),
                new Prop("rag_hammock", 36,21,16), new Prop("sailcloth_privacy_screen", 38,21,16),
                new Prop("weighted_chart_table", 46,28,7), new Prop("swivel_spyglass", 53,28,13),
                new Prop("tide_staff", 62,6,61), new Prop("sounding_ledger", 45,29,6),
                new Prop("parrot_perch", 51,28,8), new Prop("rag_signal_pennants", 50,30,12)}) {
            var pos = origin.offset(new BlockPos(prop.x, prop.y, prop.z).rotate(rotation));
            var state = level.getBlockState(pos);
            if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(Jugcraft.id(prop.name))
                    || !state.canSurvive(level,pos)) throw new AssertionError("Missing or unsupported " + prop.name + " at " + pos);
            if (state.getBlock() instanceof MultiDecorationBlock fitting) {
                var facing = state.getValue(MultiDecorationBlock.FACING);
                var designedFacing = switch (prop.name) {
                    case "salvage_tun" -> Direction.EAST;
                    case "sailcloth_privacy_screen" -> Direction.SOUTH;
                    default -> Direction.NORTH;
                };
                if (fitting.part(state) != 0 || facing != rotation.rotate(designedFacing))
                    throw new AssertionError("Incorrectly rotated " + prop.name + " at " + pos);
                for (int part = 0; part < fitting.cells().length; part++) {
                    var cell = fitting.partPos(pos,facing,part);
                    if (!level.getBlockState(cell).equals(state.setValue(fitting.partProperty(),part)))
                        throw new AssertionError("Incomplete " + prop.name + " at " + cell);
                }
            }
        }
    }

    private static Vec3 point(BlockPos origin, Rotation rotation, double x, double y, double z) {
        return StructureTemplate.transform(new Vec3(x,y,z),Mirror.NONE,rotation,BlockPos.ZERO)
                .add(origin.getX(),origin.getY(),origin.getZ());
    }
}
