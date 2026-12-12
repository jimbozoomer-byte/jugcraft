package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Opt-in measurements for Diorama 0.1.1+26.3 on a disposable private desktop.
 * Only read already resident tiles. Requesting one would change the result.
 * Keep optional map classes out of normal test and dedicated server linkage.
 */
final class DioramaCoverageReview {
    private static final String MARKER = ".jugcraft-map-review";

    static void run(ClientGameTestContext ctx, String phase) {
        // The same review fixture also runs against a pre-fix JAR for comparison.
        if (DioramaCoverageReview.class.getResource("/io/github/jimbozoomer/jugcraft/client/map/ResidentMap.class") != null)
            io.github.jimbozoomer.jugcraft.client.map.ResidentMapChecks.main(new String[0]);
        if ("resume".equals(phase) || "stress".equals(phase)) {
            reopen(ctx, "stress".equals(phase));
            return;
        }
        boolean route = "route".equals(phase);
        if (!route && !"save".equals(phase))
            throw new IllegalArgumentException("Use save, route, resume or stress for JUGCRAFT_MAP_REVIEW");
        Path save;
        try (var world = ctx.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            if (route) {
                // Trace the perimeter only. Leave a large unknown hole at (-1024,-768).
                world.getServer().runCommand("gamemode creative @p");
                for (int side = 0; side < 4; side++) for (int i = 0; i < 4; i++) {
                    int x = switch (side) { case 0 -> -1280+i*128; case 1 -> -768; case 2 -> -768-i*128; default -> -1280; };
                    int z = switch (side) { case 0 -> -1024; case 1 -> -1024+i*128; case 2 -> -512; default -> -512-i*128; };
                    visit(ctx, world, x, z);
                }
                visit(ctx, world, -1280, -768);
            }
            ctx.waitTicks(250);
            sample(ctx, "first", 0);
            closeMap(ctx);
            ctx.waitTicks(15);
            sample(ctx, "reopen", 0);
            sample(ctx, "out", -7);
            sample(ctx, "far", -5);
            sample(ctx, "back", 12);
            sample(ctx, "repeat", -7);
            closeMap(ctx);
            save = world.getWorldSave().getSaveDirectory();
        }
        try {
            Files.writeString(save.resolve(MARKER), Long.toString(ProcessHandle.current().pid()), StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private static void visit(ClientGameTestContext ctx, TestSingleplayerContext world, int x, int z) {
        world.getServer().runCommand("tp @p " + x + " 240 " + z);
        ctx.waitTicks(15);
        world.getServer().runCommand("execute positioned " + x + " 80 " + z
                + " positioned over motion_blocking run tp @p ~ ~2 ~");
        world.getConnection().waitForChunksRender();
        ctx.getInput().pressKey(InputConstants.KEY_M);
        ctx.waitTicks(45);
        closeMap(ctx);
    }

    private static void set(Object o, String name, Object value) throws ReflectiveOperationException {
        var field = o.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(o, value);
    }

    // Set exact projected positions so the same west/east seam, gap and cave
    // are exercised on both builds regardless of mouse sensitivity or GUI scale.
    static void aim(ClientGameTestContext ctx, double u, double v, double zoom, int layer) {
        ctx.runOnClient(mc -> {
            try {
                Object screen = mc.gui.screen();
                set(screen,"following",false);
                set(screen,"centerU",u);
                set(screen,"centerV",v);
                set(screen,"zoom",zoom);
                set(screen,"layer",layer);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    private static void stress(ClientGameTestContext ctx) {
        double v = ctx.computeOnClient(mc -> {
            try { return (double)get(get(mc.gui.screen(),"view"),"centerV"); }
            catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
        boolean patched = ctx.computeOnClient(mc -> {
            try {
                Object map = get(Class.forName("dev.diorama.MapSession").getMethod("get").invoke(null),"map");
                return java.util.Arrays.stream(map.getClass().getInterfaces())
                        .anyMatch(i -> i.getName().endsWith("DioramaBridge$Residents"));
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
        held(ctx,-1280,v,.24,2,"waiting_overview",patched);
        held(ctx,-774,v,2,0,"waiting_detail",patched);
        int blanks = 0, missing = 0;
        double[] zooms = {.24, 2, .07, .38, .14, 1, .24, .08};
        for (int i=0; i<48; i++) {
            aim(ctx, -1280 + (i%5-2)*4, v, zooms[i%zooms.length], Integer.MIN_VALUE);
            ctx.waitTicks(1);
            String value = ctx.computeOnClient(mc -> snapshot(mc.gui.screen()));
            if (value.contains("active=absent")) missing++;
            if (value.contains("mask=0 ") || value.contains("mask=pending")) blanks++;
            System.out.println("[map-seam] " + i + " " + value);
            if (i == 0 || i == 2) ctx.takeScreenshot("seam_" + i);
        }
        System.out.println("[map-seam] 48 reversals, missing=" + missing + " blank=" + blanks);
        aim(ctx,-1024,v,.24,Integer.MIN_VALUE);
        ctx.waitTicks(40);
        checkHidden(ctx,"hole");
        if (patched && blanks != 0) throw new AssertionError("Known seam went blank " + blanks + " times");
        // Choose the opposite side of the saved ring, far outside live chunk range.
        aim(ctx,-774,v,1,-48);
        ctx.waitTicks(10);
        checkHidden(ctx,"unvisited_cave");
        aim(ctx,-1280,v,.24,Integer.MIN_VALUE);
        ctx.waitTicks(15);
        String restored = ctx.computeOnClient(mc -> snapshot(mc.gui.screen()));
        System.out.println("[map-seam] restored " + restored);
        if (!restored.contains("mask=255 ")) throw new AssertionError("Lost the surface after a cave visit");
        if ("true".equals(System.getenv("JUGCRAFT_MAP_DIMENSION"))) {
            closeMap(ctx);
            var server = ctx.computeOnClient(mc -> mc.getSingleplayerServer());
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.teleportTo(server.getLevel(net.minecraft.world.level.Level.NETHER),0,96,0,java.util.Set.of(),0,0,true);
            });
            ctx.waitFor(mc -> mc.level != null && mc.level.dimension().equals(net.minecraft.world.level.Level.NETHER)
                    && mc.player != null && mc.gui.screen() == null,1200);
            ctx.waitTicks(40);
            ctx.getInput().pressKey(InputConstants.KEY_M);
            ctx.waitTicks(10);
            aim(ctx,-1280,v,.24,Integer.MIN_VALUE);
            ctx.waitTicks(20);
            checkHidden(ctx,"other_dimension");
        }
    }

    // Reserve a missing request in this disposable client's queue long enough
    // to capture the transition itself. Never change saved data or the tile pixels.
    private record Held(java.util.Set<Object> requests, Object key) {}

    @SuppressWarnings("unchecked")
    private static void held(ClientGameTestContext ctx, double u, double v, double zoom, int lod,
                             String name, boolean patched) {
        Held held = ctx.computeOnClient(mc -> {
            try {
                Object map = get(Class.forName("dev.diorama.MapSession").getMethod("get").invoke(null),"map");
                int span = 128 << lod;
                var key = Class.forName("dev.diorama.bake.TileKey")
                        .getConstructor(int.class,int.class,int.class,int.class)
                        .newInstance(Integer.MIN_VALUE,(int)Math.floor(u/span),(int)Math.floor(v/span),lod);
                var requests = (java.util.Set<Object>)field(map,"inFlight");
                if (!requests.add(key)) throw new AssertionError("Already loading " + name);
                return new Held(requests,key);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
        try {
            aim(ctx,u,v,zoom,Integer.MIN_VALUE);
            ctx.waitTicks(12);
            String value = ctx.computeOnClient(mc -> snapshot(mc.gui.screen()));
            System.out.println("[map-held] " + name + " " + value);
            ctx.takeScreenshot(name);
            if (!value.contains("active=absent")) throw new AssertionError("Need a missing tile for " + name);
            if (patched && !value.contains("mask=255 ")) throw new AssertionError("Lost known coverage " + name);
        } finally {
            ctx.runOnClient(mc -> held.requests.remove(held.key));
        }
    }

    private static void checkHidden(ClientGameTestContext ctx, String name) {
        String value = ctx.computeOnClient(mc -> snapshot(mc.gui.screen()));
        System.out.println("[map-seam] " + name + " " + value);
        ctx.takeScreenshot(name);
        if (!value.contains("mask=0 ")) throw new AssertionError("Unexpected discovery in " + name + " " + value);
    }

    private static void reopen(ClientGameTestContext ctx, boolean stress) {
        Path saves = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("saves"));
        Path dir;
        try (var paths = Files.list(saves)) {
            var found = paths.filter(p -> !Files.isSymbolicLink(p) && Files.isRegularFile(p.resolve(MARKER))).toList();
            if (found.size() != 1) throw new AssertionError("Use one marked disposable map save");
            dir = found.getFirst();
            if (Long.parseLong(Files.readString(dir.resolve(MARKER))) == ProcessHandle.current().pid())
                throw new AssertionError("Restart the isolated client first");
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
        ctx.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(dir.getFileName().toString(),
                () -> { throw new AssertionError("Map test world failed to reopen"); }));
        ctx.waitFor(mc -> mc.player != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null, 2400);
        sample(ctx, "cold", 0);
        sample(ctx, "saved_far", -12);
        sample(ctx, "saved_return", 12);
        if (stress) stress(ctx);
        closeMap(ctx);
        var server = ctx.computeOnClient(mc -> mc.getSingleplayerServer());
        ctx.runOnClient(mc -> mc.disconnect(new TitleScreen(), false));
        ctx.waitFor(mc -> server.isStopped() && !mc.hasSingleplayerServer() && mc.gui.screen() instanceof TitleScreen, 1200);
        if (stress && "true".equals(System.getenv("JUGCRAFT_MAP_DIMENSION"))) {
            // Keep this process alive across both saves so an accidental static
            // cache would still contain the first world's exploration.
            try (var other = ctx.worldBuilder().create()) {
                other.getConnection().waitForChunksRender();
                ctx.getInput().pressKey(InputConstants.KEY_M);
                ctx.waitTicks(10);
                double v = ctx.computeOnClient(mc -> {
                    try { return (double)Class.forName("dev.diorama.Projection")
                            .getMethod("v",double.class,double.class).invoke(null,-60d,-768d); }
                    catch (ReflectiveOperationException e) { throw new AssertionError(e); }
                });
                aim(ctx,-1280,v,.24,Integer.MIN_VALUE);
                ctx.waitTicks(20);
                checkHidden(ctx,"other_world");
                closeMap(ctx);
            }
        }
    }

    static void closeMap(ClientGameTestContext ctx) {
        ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
        ctx.waitForScreen(null);
    }

    private static void sample(ClientGameTestContext ctx, String name, int scroll) {
        long start = System.nanoTime();
        if (scroll == 0) ctx.getInput().pressKey(InputConstants.KEY_M);
        else ctx.runOnClient(mc -> {
            var screen = mc.gui.screen();
            for (int i = 0; i < Math.abs(scroll); i++)
                screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, 0, Math.signum(scroll));
        });
        String previous = null;
        for (int i = 0; i < 60; i++) {
            ctx.waitTicks(1);
            String value = ctx.computeOnClient(mc -> snapshot(mc.gui.screen()));
            if (value != null && !value.equals(previous)) {
                System.out.println("[map-coverage] " + name + " ms=" + (System.nanoTime() - start) / 1_000_000 + " " + value);
                previous = value;
            }
        }
        if (previous == null) throw new AssertionError("No map view for " + name);
        ctx.takeScreenshot("map_" + name);
    }

    static Object get(Object o, String name) throws ReflectiveOperationException {
        return o.getClass().getMethod(name).invoke(o);
    }

    private static Object field(Object object, String name) throws ReflectiveOperationException {
        var field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
    }

    // Read the actual post-rounding upload buffer. A missing active tile is fine
    // while zooming if the screen still has the matching imagery and discovery.
    private static String mask(Object screen, Object view) throws ReflectiveOperationException {
        Object viewport = field(screen, "viewport");
        Object inputs = field(viewport, "maskInputs");
        if (inputs == null) return "pending";
        double step = (double) field(inputs, "texel");
        int x = (int) Math.floor(((double) get(view,"centerU") - (double) field(inputs,"originU")) / step);
        int y = (int) Math.floor(((double) get(view,"centerV") - (double) field(inputs,"originV")) / step);
        if (x < 0 || y < 0 || x >= 256 || y >= 256) return "pending";
        int[] pixels = (int[]) field(viewport, "maskPixels");
        return Integer.toString(pixels[y * 256 + x] & 255);
    }

    static String snapshot(Object screen) {
        if (screen == null || !screen.getClass().getName().equals("dev.diorama.MapScreen")) return null;
        try {
            Object view = get(screen, "view");
            if (view == null) return null;
            Object session = Class.forName("dev.diorama.MapSession").getMethod("get").invoke(null);
            Object map = get(session, "map");
            int lod = (int) Class.forName("dev.diorama.render.MapViewport")
                    .getMethod("lodFor", map.getClass(), view.getClass()).invoke(null, map, view);
            return "zoom=" + get(view, "zoom") + " layer=" + get(view, "layer") + " lod=" + lod
                    + " active=" + coverage(map, view, lod) + " detail=" + coverage(map, view, 0)
                    + " mask=" + mask(screen,view) + " fogOption=" + get(map, "fogOfWar");
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Check the pinned Diorama API before interpreting the trace", ex);
        }
    }

    private static String coverage(Object map, Object view, int lod) throws ReflectiveOperationException {
        var key = Class.forName("dev.diorama.bake.TileKey").getConstructor(int.class, int.class, int.class, int.class);
        int layer = (int) get(view, "layer");
        double span = (double) get(key.newInstance(layer, 0, 0, lod), "units");
        double u = (double) get(view, "centerU") / span;
        double v = (double) get(view, "centerV") / span;
        int x = (int) Math.floor(u), y = (int) Math.floor(v);
        Object at = key.newInstance(layer, x, y, lod);
        Object tile = map.getClass().getMethod("peek", at.getClass()).invoke(map, at);
        if (tile == null) return "absent";
        if (!(boolean) get(tile, "hasCoverage")) return "blank";
        // The pinned renderer samples a 64 by 64 coverage grid per tile.
        return tile.getClass().getMethod("coverage", int.class, int.class)
                .invoke(tile, (int) ((u - x) * 64), (int) ((v - y) * 64)).toString();
    }
}
