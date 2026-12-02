package io.github.jimbozoomer.jugcraft.snowmobile;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** The surveyed city's local coordinates are shared with the builder and the timed run. */
final class LanternHillCourse {
    enum Line { HAIRPIN, TUNNEL }

    record Gate(Vec3 centre, double nx, double nz, double halfWidth) {
        static Gate read(JsonArray a) {
            double x = a.get(3).getAsDouble(), z = a.get(4).getAsDouble();
            double length = Math.hypot(x, z);
            if (length == 0 || a.get(5).getAsDouble() <= 0) throw new IllegalArgumentException("Invalid race gate");
            return new Gate(new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()),
                    x / length, z / length, a.get(5).getAsDouble());
        }

        /** Intersect the direction-sensitive line segment at the height of the sled's runners. */
        boolean crossed(Vec3 from, Vec3 to) {
            double a = forwardDistance(from), b = forwardDistance(to);
            if (a >= 0 || b < 0) return false;
            Vec3 point = from.lerp(to, -a / (b - a)).subtract(centre);
            return Math.abs(point.x * nz - point.z * nx) <= halfWidth && Math.abs(point.y) <= 1.65;
        }

        private double forwardDistance(Vec3 p) {
            return (p.x - centre.x) * nx + (p.z - centre.z) * nz;
        }
    }

    static final LanternHillCourse INSTANCE = load();
    final Gate start, finish;
    final List<Gate> common, hairpin, tunnel, merge;
    final List<BlockPos> bollards, shelves;
    final BlockPos bell, padMin, padMax;

    private LanternHillCourse(JsonObject json) {
        start = Gate.read(json.getAsJsonArray("start"));
        finish = Gate.read(json.getAsJsonArray("finish"));
        common = gates(json, "common");
        hairpin = gates(json, "hairpin");
        tunnel = gates(json, "tunnel");
        merge = gates(json, "merge");
        if (hairpin.isEmpty() || tunnel.isEmpty()) throw new IllegalArgumentException("Both routes need entry gates");
        bollards = json.getAsJsonArray("bollards").asList().stream().map(e -> pos(e.getAsJsonArray(), 0)).toList();
        shelves = json.getAsJsonArray("shelves").asList().stream().map(e -> pos(e.getAsJsonArray(), 0)).toList();
        bell = pos(json.getAsJsonArray("bell"), 0);
        padMin = pos(json.getAsJsonArray("launchPad"), 0);
        padMax = pos(json.getAsJsonArray("launchPad"), 3);
    }

    private static List<Gate> gates(JsonObject json, String key) {
        return json.getAsJsonArray(key).asList().stream().map(e -> Gate.read(e.getAsJsonArray())).toList();
    }

    private static BlockPos pos(JsonArray a, int i) {
        return new BlockPos(a.get(i).getAsInt(), a.get(i+1).getAsInt(), a.get(i+2).getAsInt());
    }

    private static LanternHillCourse load() {
        try (var in = Objects.requireNonNull(LanternHillCourse.class.getResourceAsStream("/data/jugcraft/town/lantern_hill_route.json"))) {
            return new LanternHillCourse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read the Lantern Hill course geometry", e);
        }
    }

    final class Run {
        final long startTick;
        Line line;
        int commonIndex, branchIndex, mergeIndex;

        Run(long startTick) { this.startTick = startTick; }

        boolean advance(Vec3 from, Vec3 to) {
            if (commonIndex < common.size()) {
                if (common.get(commonIndex).crossed(from, to)) commonIndex++;
            } else if (line == null) {
                if (hairpin.getFirst().crossed(from, to)) line = Line.HAIRPIN;
                else if (tunnel.getFirst().crossed(from, to)) line = Line.TUNNEL;
                if (line != null) branchIndex = 1;
            } else {
                List<Gate> branch = line == Line.HAIRPIN ? hairpin : tunnel;
                if (branchIndex < branch.size()) {
                    if (branch.get(branchIndex).crossed(from, to)) branchIndex++;
                } else if (mergeIndex < merge.size()) {
                    if (merge.get(mergeIndex).crossed(from, to)) mergeIndex++;
                } else return finish.crossed(from, to);
            }
            return false;
        }
    }
}

