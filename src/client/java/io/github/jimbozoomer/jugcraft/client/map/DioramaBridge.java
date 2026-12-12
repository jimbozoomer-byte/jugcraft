package io.github.jimbozoomer.jugcraft.client.map;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.*;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.ref.WeakReference;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import static io.github.jimbozoomer.jugcraft.client.map.ResidentMap.*;

/** Loaded only with the pinned optional client. Diorama owns every tile, disk read and GPU lifetime. */
public final class DioramaBridge {
    public interface Residents {
        Map<?, ?> jugcraft$residents();
    }

    // Resolve the optional public API once. Use primitive handles on the mask's inner loop.
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();

    private static Class<?> type(String name) {
        try {
            return Class.forName("dev.diorama." + name, false, DioramaBridge.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static MethodHandle method(Class<?> owner, String name, Class<?>... args) {
        try {
            return LOOKUP.unreflect(owner.getMethod(name, args));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static MethodHandle constructor(Class<?> owner, Class<?>... args) {
        try {
            return LOOKUP.unreflectConstructor(owner.getConstructor(args));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static final Class<?> KEY = type("bake.TileKey"), LEVEL = type("render.MapLevel"),
            TILE = type("render.MapTile"), VIEW = type("render.MapViewport$View"), SESSION = type("MapSession");
    private static final MethodHandle KEY_OF = constructor(KEY,int.class,int.class,int.class,int.class),
            LAYER = method(KEY,"layer"), U = method(KEY,"tileU"), V = method(KEY,"tileV"), DEPTH = method(KEY,"lod"),
            VERSION = method(LEVEL,"coverageVersion"), WANT = method(LEVEL,"want",KEY,double.class),
            OVERVIEWS = method(LEVEL,"hasOverviews"), IMAGE = method(TILE,"view"), GRID = method(TILE,"hasCoverage"),
            SAMPLE = method(TILE,"coverage",int.class,int.class)
                    .asType(MethodType.methodType(float.class,Object.class,int.class,int.class)),
            LOD = method(type("render.MapViewport"),"lodFor",LEVEL,VIEW), PLANE = method(VIEW,"layer"),
            LEFT = method(VIEW,"minU"), TOP = method(VIEW,"minV"), ZOOM = method(VIEW,"zoom"),
            WIDTH = method(VIEW,"width"), HEIGHT = method(VIEW,"height"),
            X = method(VIEW,"screenX",double.class), Y = method(VIEW,"screenY",double.class),
            MAP = method(SESSION,"map"), AUTO = method(SESSION,"autoLayer",LocalPlayer.class),
            PROJECT = method(type("Projection"),"v",double.class,double.class),
            ALLOWED = method(type("ServerRules"),"minimapAllowed");

    private static final int SURFACE = Integer.MIN_VALUE;

    /** Give Diorama's existing async queue a small head start at login. Visible requests win. */
    public static boolean warm(Object session, LocalPlayer player) {
        try {
            if (!(boolean)ALLOWED.invoke()) return false;
            Object level = MAP.invoke(session);
            if (level == null) return false;
            int layer = (int)AUTO.invoke(session,player);
            double u = player.getX(), v = (double)PROJECT.invoke(player.getY(),player.getZ());
            int max = layer == SURFACE && (boolean)OVERVIEWS.invoke(level) ? 1 : 0;
            for (int lod = 0; lod <= max; lod++) {
                int size = 128 << lod;
                for (int x = (int)Math.floor((u-128)/size); x <= (int)Math.floor((u+128)/size); x++)
                    for (int y = (int)Math.floor((v-96)/size); y <= (int)Math.floor((v+96)/size); y++) {
                        double distance = Math.hypot((x+.5)*size-u, (y+.5)*size-v);
                        WANT.invoke(level,KEY_OF.invoke(layer,x,y,lod),200_000d + distance);
                    }
            }
            return true;
        } catch (Throwable e) {
            throw new IllegalStateException("Diorama login requests",e);
        }
    }

    private WeakReference<Object> owner = new WeakReference<>(null);
    private long generation;
    private int depth;
    private List<Patch> patches = List.of();
    // Only value keys survive frames. Reacquire each texture from the live level.
    private final Map<Tile,Object> keys = new HashMap<>();

    private void prepare(Object level, Object view) throws Throwable {
        if ((int)PLANE.invoke(view) != SURFACE || !(boolean)OVERVIEWS.invoke(level)) {
            owner.clear();
            keys.clear();
            patches = List.of();
            return;
        }
        int lod = (int)LOD.invoke(level,view);
        long version = (long)VERSION.invoke(level);
        if (owner.get() == level && version == generation && depth == lod) return;
        owner = new WeakReference<>(level);
        generation = version;
        depth = lod;
        keys.clear();
        var tree = new ResidentMap();
        for (var entry : ((Residents)level).jugcraft$residents().entrySet()) {
            Object k = entry.getKey(), tile = entry.getValue();
            if ((int)LAYER.invoke(k) != SURFACE) continue;
            var key = new Tile((int)U.invoke(k),(int)V.invoke(k),(int)DEPTH.invoke(k));
            boolean ready = IMAGE.invoke(tile) != null && (boolean)GRID.invoke(tile);
            tree.add(key,ready);
            if (ready) keys.put(key,k);
        }
        patches = tree.missing(lod);
    }

    public void draw(GuiGraphicsExtractor graphics, Object level, Object view) {
        try {
            prepare(level,view);
            if (patches.isEmpty()) return;
            double left = (double)LEFT.invoke(view), top = (double)TOP.invoke(view), zoom = (double)ZOOM.invoke(view);
            double right = left + (int)WIDTH.invoke(view)/zoom, bottom = top + (int)HEIGHT.invoke(view)/zoom;
            var sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE,AddressMode.CLAMP_TO_EDGE,
                    FilterMode.LINEAR,zoom >= 4 ? FilterMode.NEAREST : FilterMode.LINEAR,true);
            var residents = ((Residents)level).jugcraft$residents();
            for (var patch : patches) {
                Tile area = patch.area();
                double u = area.left(), v = area.top(), endU = u+area.size(), endV = v+area.size();
                if (endU <= left || endV <= top || u >= right || v >= bottom) continue;
                Object tile = residents.get(keys.get(patch.source()));
                if (tile == null) continue;
                var texture = (GpuTextureView)IMAGE.invoke(tile);
                if (texture == null) continue;
                // Preserve subpixel edges while using the public, scissor-aware GUI blit.
                var pose = graphics.pose();
                pose.pushMatrix();
                try {
                    pose.translate((float)X.invoke(view,u),(float)Y.invoke(view,v));
                    pose.scale((float)(area.size()*zoom));
                    graphics.blit(texture,sampler,0,0,1,1,patch.u(u),patch.u(endU),patch.v(v),patch.v(endV));
                } finally {
                    pose.popMatrix();
                }
            }
        } catch (Throwable e) {
            throw new IllegalStateException("Diorama terrain fallback",e);
        }
    }

    private static float sample(Object tile, int x, int y) {
        try {
            return (float)SAMPLE.invokeExact(tile,x,y);
        } catch (Throwable e) {
            throw new IllegalStateException("Diorama discovery sample",e);
        }
    }

    public void paint(int[] pixels, double left, double top, double step) {
        if (patches.isEmpty() || !(owner.get() instanceof Residents level)) return;
        var residents = level.jugcraft$residents();
        for (var patch : patches) {
            Object tile = residents.get(keys.get(patch.source()));
            if (tile != null) patch.paint(pixels,left,top,step,(x,y) -> sample(tile,x,y));
        }
    }
}
