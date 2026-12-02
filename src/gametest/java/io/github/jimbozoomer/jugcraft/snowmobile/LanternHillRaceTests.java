package io.github.jimbozoomer.jugcraft.snowmobile;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

public final class LanternHillRaceTests {
    private static boolean cross(LanternHillCourse.Run run, LanternHillCourse.Gate gate) {
        Vec3 forward = new Vec3(gate.nx(), 0, gate.nz()).scale(.4);
        return run.advance(gate.centre().subtract(forward), gate.centre().add(forward));
    }

    private static List<LanternHillCourse.Gate> gates(LanternHillCourse c, LanternHillCourse.Line line) {
        var visits = new ArrayList<>(c.common);
        visits.addAll(line == LanternHillCourse.Line.HAIRPIN ? c.hairpin : c.tunnel);
        visits.addAll(c.merge);
        return visits;
    }

    public static boolean finished(net.minecraft.server.level.ServerLevel level, String route, String sled, String rider) {
        var record = LanternHillRaces.records(level).times.get(route + "/" + sled);
        return record != null && record.name().equals(rider) && record.ticks() > 0;
    }

    public static void assertFinish(net.minecraft.server.level.ServerLevel level, String line, String sled, String driver) {
        var best = LanternHillRaces.records(level).times.get(line + "/" + sled);
        if (best == null || !best.name().equals(driver) || best.ticks() <= 0)
            throw new AssertionError("Missing server record for " + driver + " on " + line + "/" + sled);
        System.out.println("Lantern Hill recorded " + driver + " " + sled + " " + line + " " + LanternHillRaces.formatTime(best.ticks()));
    }

    @GameTest public void bothSignedLinesLeadToTheBell(GameTestHelper h) {
        var c = LanternHillCourse.INSTANCE;
        for (var line : LanternHillCourse.Line.values()) {
            var run = c.new Run(10);
            for (var gate : gates(c, line)) h.assertTrue(!cross(run, gate), "Intermediate flags cannot finish");
            h.assertTrue(cross(run, c.finish) && run.line == line, "All flags complete " + line);
        }
        h.succeed();
    }

    @GameTest public void skippedFlagsAndCrossingsOnTheTowAreIgnored(GameTestHelper h) {
        var c = LanternHillCourse.INSTANCE;
        for (var line : LanternHillCourse.Line.values()) {
            var entire = gates(c, line);
            for (int skip = 0; skip < entire.size(); skip++) {
                var run = c.new Run(1);
                for (int i = 0; i < entire.size(); i++) if (i != skip) cross(run, entire.get(i));
                h.assertTrue(!cross(run, c.finish), "Missing flag " + skip + " denied on " + line);
            }
        }
        var g = c.start;
        Vec3 n = new Vec3(g.nx(), 0, g.nz());
        Vec3 a = g.centre().subtract(n.scale(.3)), b = g.centre().add(n.scale(.7));
        Vec3 side = new Vec3(g.nz(), 0, -g.nx()).scale(g.halfWidth() + .2);
        h.assertTrue(g.crossed(a,b) && !g.crossed(b,a) && !g.crossed(a.add(side), b.add(side))
                && !g.crossed(a.add(0,-3,0), b.add(0,-3,0)), "Direction, lateral edges and bridges isolate the lane");
        h.succeed();
    }

    @GameTest public void recordsSeparateSledsAndRoutesAndSurviveCodecRoundTrip(GameTestHelper h) {
        var book = new LanternHillRaces.Records();
        var a = LanternHillCourse.Line.HAIRPIN;
        var b = LanternHillCourse.Line.TUNNEL;
        h.assertTrue(book.record(a, "red_runner_sled", "Ash", 461), "First rider sets record");
        h.assertTrue(!book.record(a, "red_runner_sled", "Birch", 480), "Slower run preserves it");
        h.assertTrue(!book.record(a, "red_runner_sled", "Birch", 461), "Tie preserves original rider");
        h.assertTrue(book.record(a, "wooden_toboggan", "Birch", 520)
                && book.record(b, "red_runner_sled", "Cedar", 620), "Independent boards");
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var codec = LanternHillRaces.Records.CODEC;
        var restored = codec.parse(ops, codec.encodeStart(ops,book).getOrThrow()).getOrThrow();
        h.assertTrue(restored.times.equals(book.times) && restored.record(a, "red_runner_sled", "Elm", 445),
                "World record survives save/reload then accepts a faster time");
        h.assertTrue(LanternHillRaces.formatTime(1201).equals("1:00.05"), "Clock uses twentieths");
        h.succeed();
    }
}

