package io.github.jimbozoomer.jugcraft.client.map;

import java.util.*;
import static io.github.jimbozoomer.jugcraft.client.map.ResidentMap.*;

/** Runs with the optional map review or as a plain Java main without Minecraft. */
public final class ResidentMapChecks {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void mask() {
        var map = new ResidentMap();
        var parent = new Tile(-1,0,2);
        map.add(parent,true);
        map.add(new Tile(-4,0,0),true);
        map.add(new Tile(-2,1,1),true);  // active quadrant is drawn by Diorama
        map.add(new Tile(-1,1,1),false); // its blank neighbour is authoritative too
        var pixels = new int[MASK*MASK];
        Arrays.fill(pixels,0x55);
        for (var p : map.missing(1)) {
            p.paint(pixels,-512,0,2,(x,y) -> {
                check(x >= 0 && y >= 0 && x < 64 && y < 64,"bounded source");
                if (p.source().lod() == 0) return x == y ? 1 : 0;
                return x / 63f;
            });
        }
        check(pixels[0] == 0xff0000ff && pixels[1] == 0xff000000,"fine diagonal and unknown adjacent cell");
        check(pixels[64] == (0xff000000 | Math.round(255*16/63f)),"first clipped parent texel");
        check(pixels[255] == 0xff0000ff,"rightmost parent texel " + Integer.toHexString(pixels[255]));
        check(pixels[128*256] == 0x55 && pixels[pixels.length-1] == 0x55,"do not touch active or blank targets");
    }

    private static void randomLayouts() {
        var random = new Random(8);
        for (int pass=0; pass<32; pass++) {
            var map = new ResidentMap();
            var resident = new HashMap<Tile,Boolean>();
            for (int n=0; n<140; n++) {
                int lod = random.nextInt(MAX_LOD+1);
                var tile = new Tile(random.nextInt(-64,64)>>lod,random.nextInt(-64,64)>>lod,lod);
                boolean ready = random.nextInt(5) != 0;
                resident.put(tile,ready);
                map.add(tile,ready);
            }
            for (int target=0; target<=MAX_LOD; target++) {
                var painted = new HashMap<Tile,Tile>();
                for (var p : map.missing(target)) {
                    var area = p.area();
                    check(p.u(area.left()) >= 0 && p.v(area.top()) >= 0
                            && p.u(area.left()+area.size()) <= 1 && p.v(area.top()+area.size()) <= 1,"UV bounds");
                    int side = 1 << area.lod();
                    for (int i=0; i<side; i++) for (int j=0; j<side; j++) {
                        var at = new Tile(area.u()*side+i,area.v()*side+j,0);
                        check(painted.put(at,p.source()) == null,"non-overlapping pieces");
                    }
                }
                for (int u=-64; u<64; u++) for (int v=-64; v<64; v++) {
                    var at = new Tile(u,v,0);
                    Tile expected = null;
                    if (!resident.containsKey(at.ancestor(target))) {
                        for (int depth=MAX_LOD; depth>=0; depth--) {
                            var key = at.ancestor(depth);
                            if (!resident.containsKey(key)) continue;
                            expected = resident.get(key) ? key : null;
                            if (depth < target) break;
                        }
                    }
                    check(Objects.equals(expected,painted.get(at)),"source selection across negative and positive seams");
                }
            }
        }
    }

    public static void main(String[] ignored) {
        mask();
        randomLayouts();
    }
}
