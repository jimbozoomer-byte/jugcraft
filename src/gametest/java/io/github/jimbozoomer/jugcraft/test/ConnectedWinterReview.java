package io.github.jimbozoomer.jugcraft.test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Photographs winter building materials and compares their actual emitted geometry after edits. */
public final class ConnectedWinterReview implements FabricClientGameTest {
    private static final String RUG = "jugcraft:red_drivers_rug";
    private static final String BISCUIT = "jugcraft:embossed_biscuit_panel[facing=south]";
    private static final String WINDOW = "jugcraft:boiled_sweet_window[facing=south]";

    @Override
    public void runTest(ClientGameTestContext client) {
        try (var world = client.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("gamerule minecraft:advance_time false");
            server.runCommand("gamerule minecraft:spawn_mobs false");
            server.runCommand("weather clear");
            server.runCommand("time set 4500");
            server.runCommand("forceload add 0 -16 47 31");
            int floor = server.computeOnServer(s ->
                    s.overworld().getHeight(Heightmap.Types.WORLD_SURFACE, 12, 4) - 1);
            var scene = new Scene(client, world, floor);
            boolean hudWasVisible = client.computeOnClient(mc -> !mc.gui.hud.isHidden());
            try {
                if (hudWasVisible) client.runOnClient(mc -> mc.gui.hud.toggle());
                scene.build();
                scene.reviewRugs();
                scene.reviewShop();
            } finally {
                if (hudWasVisible) client.runOnClient(mc -> mc.gui.hud.toggle());
            }
        }
        System.out.println("CONNECTED_WINTER PASS: rug, biscuit and sweet-window meshes followed edits and rejoined");
    }

    private record Scene(ClientGameTestContext client, TestSingleplayerContext world, int floor) {
        private BlockPos pos(int x, int y, int z) {
            return new BlockPos(x, floor + y, z);
        }

        private void fill(int x, int y, int z, int x2, int y2, int z2, String state) {
            world.getServer().runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s",
                    x, floor + y, z, x2, floor + y2, z2, state));
        }

        private void put(int x, int y, int z, String state) {
            world.getServer().runCommand(String.format(Locale.ROOT, "setblock %d %d %d %s", x, floor + y, z, state));
        }

        private void build() {
            fill(0, 0, -10, 44, 0, 23, "minecraft:snow_block");
            fill(6, 0, -2, 21, 0, 8, "minecraft:stripped_dark_oak_wood");
            fill(7, 0, -1, 20, 0, 7, "minecraft:spruce_planks");
            put(9, 1, 2, RUG);
            fill(11, 1, 1, 11, 1, 3, RUG);
            fill(14, 1, 2, 18, 1, 5, RUG);
            fill(12, 1, 5, 13, 1, 5, RUG);
            put(14, 1, 2, "minecraft:air");
            put(8, 1, 6, "minecraft:lantern");
            put(19, 1, 0, "minecraft:lantern");

            // Recess the sugar glass into the opening, with warm timber behind to show its translucency.
            fill(25, 0, -2, 35, 0, 7, "minecraft:stone_bricks");
            fill(26, 1, 0, 34, 4, 4, "minecraft:stripped_spruce_wood");
            fill(27, 1, 1, 33, 3, 3, "minecraft:air");
            fill(27, 2, 4, 29, 3, 4, "minecraft:air");
            fill(31, 1, 4, 31, 2, 4, "minecraft:air");
            fill(26, 1, 5, 30, 1, 5, BISCUIT);
            fill(32, 1, 5, 34, 1, 5, BISCUIT);
            fill(26, 2, 5, 26, 3, 5, BISCUIT);
            fill(30, 2, 5, 30, 3, 5, BISCUIT);
            fill(31, 3, 5, 34, 3, 5, BISCUIT);
            fill(33, 2, 5, 34, 2, 5, BISCUIT);
            fill(26, 4, 5, 34, 4, 5, BISCUIT);
            fill(27, 2, 4, 29, 3, 4, WINDOW);
            fill(27, 2, 0, 29, 3, 0, "minecraft:birch_planks");
            put(28, 3, 1, "minecraft:lantern[hanging=true]");
            put(31, 1, 4, "minecraft:spruce_door[half=lower,facing=south]");
            put(31, 2, 4, "minecraft:spruce_door[half=upper,facing=south]");
            put(32, 2, 5, "jugcraft:peppermint_door_handle[face=wall,facing=south]");
            fill(25, 1, 5, 25, 4, 5, "jugcraft:piped_icing_corner[facing=east]");
            fill(35, 1, 5, 35, 4, 5, "jugcraft:piped_icing_corner[facing=north]");
            for (int z = -2; z <= 6; z++) {
                int rise = Math.min(z + 2, 6 - z);
                int y = 5 + rise / 2;
                String tile = switch (rise) {
                    case 0, 2 -> "jugcraft:chocolate_roof_stairs[facing=" + (z > 2 ? "north" : "south") + "]";
                    case 4 -> "jugcraft:chocolate_roof_slab";
                    default -> "jugcraft:chocolate_roof_tiles";
                };
                fill(25, y, z, 35, y, z, tile);
            }
        }

        private void camera(double x, double eyeHeight, double z, double tx, double targetHeight, double tz) {
            double feet = floor + eyeHeight - 1.62;
            double yaw = Math.toDegrees(Math.atan2(x - tx, tz - z));
            double pitch = Math.toDegrees(Math.atan2(eyeHeight - targetHeight, Math.hypot(tx - x, tz - z)));
            world.getServer().runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f",
                    x, feet, z, yaw, pitch));
            client.waitFor(mc -> mc.player != null && mc.player.distanceToSqr(x, feet, z) < .1, 180);
        }

        private Path picture(String name) {
            // A loaded but distant section can stay unbuilt outside the camera on the stock renderer.
            // Wait for the scene in this shot. The seam assertions below check the actual pixels.
            world.getConnection().waitForClientboundPackets();
            BlockPos subject = switch (name) {
                case "storefront", "windows" -> pos(28, 2, 4);
                default -> pos(15, 1, 4);
            };
            client.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(subject, 0L), 600);
            client.waitTicks(10);
            return client.takeScreenshot("connected_winter_" + name);
        }

        private void await(BlockPos pos, String path) {
            client.waitFor(mc -> mc.level != null &&
                    BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).getPath().equals(path), 240);
        }

        private List<Float> mesh(BlockPos pos) {
            return client.computeOnClient(mc -> vertices(mc, pos));
        }

        private void reviewRugs() {
            camera(13.4, 8.1, 8.3, 13.8, 1.05, 3.3);
            BlockPos patch = pos(16, 1, 4);
            BlockPos side = patch.west();
            BlockPos diagonal = side.north();
            await(patch, "red_drivers_rug");
            var wholeEdge = mesh(side);
            var wholeCorner = mesh(diagonal);
            picture("rugs");

            // Look straight at the edge of the untouched tile one section west of the edit.
            // The center 17 pixels all fall within that tile, on the binding revealed by the cut.
            camera(15.90, 3.1, 4.45, 15.90, 1.0625, 4.4499);
            var closed = centerPixels(picture("seam_closed"));
            put(16, 1, 4, "minecraft:air");
            await(patch, "air");
            if (mesh(side).equals(wholeEdge) || mesh(diagonal).equals(wholeCorner))
                throw new AssertionError("Opening a hole must change both the inner edge and the diagonal woven corner across x=16");
            var opened = centerPixels(picture("seam_open"));
            if (changedPixels(closed, opened) < closed.length / 8)
                throw new AssertionError("The untouched section did not redraw the open rug binding at x=15");
            put(16, 1, 4, RUG);
            await(patch, "red_drivers_rug");
            if (!mesh(side).equals(wholeEdge) || !mesh(diagonal).equals(wholeCorner))
                throw new AssertionError("Replacing a rug must restore its neighbors' original cloth and edging");
            if (changedPixels(closed, centerPixels(picture("seam_rejoined"))) > closed.length / 16)
                throw new AssertionError("The woven field on the other side of the section seam did not return");
            put(16, 1, 4, "minecraft:air");
            await(patch, "air");
            camera(16.2, 5.4, 6.75, 15.95, 1.05, 3.85);
            picture("rug_inset");
        }

        private void reviewShop() {
            camera(26.9, 5.3, 12.4, 30.45, 3.55, 3.5);
            await(pos(28, 2, 4), "boiled_sweet_window");
            for (var position : List.of(pos(25, 2, 5), pos(32, 2, 5), pos(30, 5, 6), pos(30, 5, 5), pos(30, 7, 2))) {
                mesh(position);
            }
            picture("storefront");
            camera(28.3, 3.1, 8.4, 28.7, 2.55, 4.7);
            picture("windows");
            checkPatch(29, 3, 4, WINDOW, "boiled_sweet_window");
            checkPatch(34, 3, 5, BISCUIT, "embossed_biscuit_panel");
        }

        private void checkPatch(int x, int y, int z, String state, String path) {
            BlockPos patch = pos(x, y, z);
            BlockPos neighbor = patch.west();
            var original = mesh(neighbor);
            put(x, y, z, "minecraft:air");
            await(patch, "air");
            if (mesh(neighbor).equals(original)) throw new AssertionError("No exposed edge on " + path);
            put(x, y, z, state);
            await(patch, path);
            if (!mesh(neighbor).equals(original)) throw new AssertionError("Edge did not rejoin on " + path);
        }
    }

    private static int[] centerPixels(Path screenshot) {
        try {
            var image = ImageIO.read(screenshot.toFile());
            return image.getRGB(image.getWidth() / 2 - 8, image.getHeight() / 2 - 8, 17, 17, null, 0, 17);
        } catch (IOException e) {
            throw new AssertionError("Could not read captured seam " + screenshot, e);
        }
    }

    private static int changedPixels(int[] a, int[] b) {
        int changed = 0;
        for (int i = 0; i < a.length; i++) {
            for (int shift : new int[]{0, 8, 16}) {
                if (Math.abs(((a[i] >> shift) & 255) - ((b[i] >> shift) & 255)) > 16) {
                    changed++;
                    break;
                }
            }
        }
        return changed;
    }

    /** Include the emitted face positions and atlas UVs, even when the saved blockstate never changes. */
    private static List<Float> vertices(Minecraft mc, BlockPos pos) {
        var state = mc.level.getBlockState(pos);
        var models = mc.getModelManager().getBlockStateModelSet();
        var model = models.get(state);
        if (state.isAir() || model == models.missingModel()) throw new AssertionError("Missing model for " + state);
        var missing = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
        var positionsAndUv = new ArrayList<Float>();
        var emitter = Renderer.get().quadEmitter(quad -> {
            float u = 0, v = 0;
            for (int i = 0; i < 4; i++) {
                positionsAndUv.add(quad.x(i));
                positionsAndUv.add(quad.y(i));
                positionsAndUv.add(quad.z(i));
                positionsAndUv.add(quad.u(i));
                positionsAndUv.add(quad.v(i));
                u += quad.u(i) * .25F;
                v += quad.v(i) * .25F;
            }
            if (u >= missing.getU0() && u <= missing.getU1() && v >= missing.getV0() && v <= missing.getV1())
                throw new AssertionError("Missing atlas texture on " + state + " at " + pos);
        });
        ((FabricBlockStateModel)model).emitQuads(emitter, mc.level, pos, state, RandomSource.create(0), direction -> false);
        if (positionsAndUv.isEmpty()) throw new AssertionError("Empty mesh for " + state);
        return positionsAndUv;
    }
}
