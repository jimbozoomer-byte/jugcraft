package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.client.BotanicalGeometryChecks;
import io.github.jimbozoomer.jugcraft.client.WingRenderChecks;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Exercise both directions of an in-world resource pack change with the full production mod present. */
public final class FullClientReloadTests implements FabricClientGameTest {
    private static final String MARKER = "test.jugcraft.reload_stability";
    private static final String VALUE = "Jugcraft reload test pack active";

    @Override
    public void runTest(ClientGameTestContext client) {
        String citySave = System.getenv("JUGCRAFT_RELOAD_CITY_SAVE");
        int previousDistance = client.computeOnClient(mc -> mc.options.renderDistance().get());
        try (var world = openWorld(client, citySave)) {
            if (citySave != null) {
                var server = world.getServer();
                client.runOnClient(mc -> {
                    mc.options.renderDistance().set(16);
                    mc.options.broadcastOptions();
                });
                world.getConnection().waitForServerboundPackets();
                if (server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().requestedViewDistance()) != 16) {
                    throw new AssertionError("The integrated server did not receive the 16-chunk view distance");
                }
                int roof = server.computeOnServer(s -> {
                    var level = s.overworld();
                    level.getChunk(1156 >> 4, 505 >> 4);
                    return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 1156, 505);
                });
                if (roof < 1) throw new AssertionError("Furnished waterfront terrain missing at the test viewpoint");
                server.runCommand("gamemode creative @p");
                server.runCommand("tp @p 1156 " + (roof + 5) + " 505 90 18");
                client.waitFor(mc -> mc.player != null && mc.player.blockPosition().getX() == 1156, 1200);
            }
            waitForScene(client, world, citySave != null);
            var original = client.computeOnClient(mc -> List.copyOf(mc.getResourcePackRepository().getSelectedIds()));
            var folder = client.computeOnClient(mc -> mc.getResourcePackDirectory());
            Path zip = makePack(folder);
            String id = "file/" + zip.getFileName();
            try (Closeable cleanup = () -> Files.deleteIfExists(zip)) {
                client.runOnClient(mc -> {
                    WingRenderChecks.verify(mc);
                    if (!I18n.get(MARKER).equals(MARKER)) throw new AssertionError("Test marker already present");
                    var repository = mc.getResourcePackRepository();
                    repository.reload();
                    if (!repository.addPack(id)) throw new AssertionError("Could not select " + id);
                });
                reload(client);
                client.runOnClient(mc -> {
                    if (!mc.getResourcePackRepository().getSelectedIds().contains(id)
                            || !I18n.get(MARKER).equals(VALUE)) {
                        throw new AssertionError("Minecraft discarded the test pack or reused stale language data");
                    }
                    BotanicalGeometryChecks.verify(mc);
                    WingRenderChecks.verify(mc);
                    mc.getResourcePackRepository().setSelected(original);
                });
                reload(client);
                client.runOnClient(mc -> {
                    if (!List.copyOf(mc.getResourcePackRepository().getSelectedIds()).equals(original)
                            || !I18n.get(MARKER).equals(MARKER)) {
                        throw new AssertionError("Previous pack selection or language data was not restored");
                    }
                    BotanicalGeometryChecks.verify(mc);
                    WingRenderChecks.verify(mc);
                });
                waitForScene(client, world, citySave != null);
                client.runOnClient(mc -> System.out.println("FULL_CLIENT_RELOAD scene="
                        + (citySave == null ? "flat" : "waterfront") + " renderDistance=" + mc.options.renderDistance().get()
                        + " simulationDistance=" + mc.options.simulationDistance().get() + " mip=" + mc.options.mipmapLevels().get()
                        + " loadedChunks=" + mc.level.getChunkSource().getLoadedChunksCount()));
                client.takeScreenshot("full_client_after_two_reloads");
            } finally {
                client.runOnClient(mc -> mc.getResourcePackRepository().setSelected(original));
            }
        } catch (IOException e) {
            throw new AssertionError("Could not prepare or clean up the local test pack", e);
        } finally {
            if (citySave != null) client.runOnClient(mc -> {
                mc.options.renderDistance().set(previousDistance);
                mc.options.broadcastOptions();
            });
        }
        var loader = FabricLoader.getInstance();
        System.out.println("FULL_CLIENT_RELOAD PASS heapMiB=" + Runtime.getRuntime().maxMemory() / (1024*1024)
                + " sodium=" + loader.isModLoaded("sodium") + " iris=" + loader.isModLoaded("iris")
                + " jei=" + loader.isModLoaded("jei"));
    }

    private static void waitForScene(ClientGameTestContext client, TestSingleplayerContext world, boolean waterfront) {
        if (waterfront) {
            // The 16-chunk view streams terrain beyond the copied district throughout the test.
            client.waitFor(mc -> mc.level != null && mc.level.getChunkSource().getLoadedChunksCount() >= 600, 4800);
            world.getConnection().waitForChunksRender(false, 4800);
        } else {
            world.getConnection().waitForChunksRender();
        }
    }

    private static TestSingleplayerContext openWorld(ClientGameTestContext client, String citySave) {
        if (citySave != null) return HarbourWalkthroughWorlds.furnishedSave(client, Path.of(citySave)).open();
        return client.worldBuilder().adjustSettings(settings -> {
            for (var preset : settings.getNormalPresetList()) {
                if (preset.preset().is(WorldPresets.FLAT)) settings.setWorldType(preset);
            }
            settings.setGenerateStructures(false);
        }).create();
    }

    private static void reload(ClientGameTestContext client) {
        var future = client.computeOnClient(mc -> mc.reloadResourcePacks());
        client.waitFor(mc -> future.isDone(), 4800);
        future.join();
        client.waitFor(mc -> mc.gui.overlay() == null && mc.gui.screen() == null, 1200);
    }

    private static Path makePack(Path folder) throws IOException {
        Files.createDirectories(folder);
        Path zip = Files.createTempFile(folder, "jugcraft-reload-", ".zip");
        try (var out = new ZipOutputStream(Files.newOutputStream(zip))) {
            write(out, "pack.mcmeta", """
                    {"pack":{"description":"Jugcraft reload test","min_format":[97,1],"max_format":[97,1]}}
                    """);
            write(out, "assets/jugcraft/lang/en_us.json", "{\"" + MARKER + "\":\"" + VALUE + "\"}");
        }
        return zip;
    }

    private static void write(ZipOutputStream out, String name, String text) throws IOException {
        out.putNextEntry(new ZipEntry(name));
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }
}
