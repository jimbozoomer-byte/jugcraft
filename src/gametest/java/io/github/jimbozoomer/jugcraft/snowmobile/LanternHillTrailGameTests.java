package io.github.jimbozoomer.jugcraft.snowmobile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import io.github.jimbozoomer.jugcraft.town.WesternDistrictPlan;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.zip.GZIPInputStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Drive the exact authored retrofit with normal rider input and native entity collision. */
public final class LanternHillTrailGameTests {
    @GameTest
    public void bothTerraceRoutesCanBeRiddenFromStartToBell(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        // Match the play site's horizontal coordinates. Vanilla puts GameTests
        // millions of blocks away at a random position on each invocation.
        var anchor = new BlockPos(1296, 240, 400);
        var forced = new ArrayList<ChunkPos>();
        var before = new LinkedHashMap<BlockPos, BlockState>();
        try {
            for (int x = (anchor.getX()-160)>>4; x <= (anchor.getX()-118)>>4; x++) {
                for (int z = (anchor.getZ()+64)>>4; z <= (anchor.getZ()+150)>>4; z++) {
                    var chunk = new ChunkPos(x,z);
                    if (!level.getChunkSource().getForceLoadedChunks().contains(chunk.pack())) {
                        level.setChunkForced(x,z,true);
                        forced.add(chunk);
                    }
                    level.getChunk(x,z);
                }
            }
            JsonObject plan;
            try (var stream = new GZIPInputStream(Objects.requireNonNull(getClass().getResourceAsStream(
                    "/data/jugcraft/town/western_lanternhill.json.gz")))) {
                plan = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            var palette = new HashMap<String, BlockState>();
            for (String group : List.of("changes", "guards")) {
                int stateColumn = group.equals("changes") ? 4 : 3;
                for (var element : plan.getAsJsonArray(group)) {
                    var row = element.getAsJsonArray();
                    var at = anchor.offset(row.get(0).getAsInt(), row.get(1).getAsInt(), row.get(2).getAsInt());
                    var previous = level.getBlockState(at);
                    helper.assertTrue(previous.isAir() && level.getBlockEntity(at) == null,
                            "Reserved test space is already occupied at " + at);
                    before.put(at, previous);
                    var state = palette.computeIfAbsent(row.get(stateColumn).getAsString(), WesternDistrictPlan::parse);
                    TownBuilder.set(level, at, state);
                }
            }
            JsonObject lines;
            try (var stream = Objects.requireNonNull(getClass().getResourceAsStream(
                    "/data/jugcraft/town/lantern_hill_route.json"))) {
                lines = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonObject("rideLines");
            }
            for (var type : List.of(HillSleds.RUNNER, HillSleds.TOBOGGAN, HillSleds.KICKSLED)) {
                for (var branch : List.of("hairpin", "tunnel")) {
                    var attempts = new ArrayList<String>();
                    for (var line : RidingLine.values()) {
                        var failure = drive(helper, anchor, branch, lines, type, line);
                        if (failure == null) { attempts.clear(); break; }
                        attempts.add(line + ": " + failure);
                    }
                    helper.assertTrue(attempts.isEmpty(), branch + " could not be ridden on " + type + ": " + attempts);
                }
            }
        } finally {
            try {
                for (var entry : before.reversed().entrySet()) TownBuilder.set(level, entry.getKey(), entry.getValue());
            } finally {
                for (var chunk : forced) level.setChunkForced(chunk.x(), chunk.z(), false);
            }
        }
        helper.succeed();
    }

    private enum RidingLine { DIRECT, EARLY_BRAKE, WIDE }

    private static String drive(GameTestHelper helper, BlockPos anchor, String branch, JsonObject lines,
                                EntityType<HillSled> type, RidingLine line) {
        var points = new ArrayList<Vec3>();
        boolean returnToTow = type == HillSleds.RUNNER && branch.equals("hairpin");
        boolean anticipateCorner = line != RidingLine.DIRECT;
        var sections = returnToTow ? List.of("lead", branch, "runout", "return") : List.of("lead", branch, "runout");
        for (String section : sections) {
            for (var value : lines.getAsJsonArray(section)) {
                var coords = value.getAsJsonArray();
                var point = new Vec3(coords.get(0).getAsDouble(), coords.get(1).getAsDouble(), coords.get(2).getAsDouble());
                if (points.isEmpty() || !point.equals(points.getLast())) points.add(point);
            }
        }
        var level = helper.getLevel();
        var origin = Vec3.atLowerCornerOf(anchor);
        var driver = helper.makeMockServerPlayerInLevel();
        driver.setGameMode(GameType.SURVIVAL);
        var sled = Objects.requireNonNull(type.create(level, EntitySpawnReason.COMMAND));
        var start = origin.add(points.getFirst()).add(0, .03, 0);
        driver.snapTo(start.x, start.y + .1, start.z, 0, 0);
        sled.snapTo(start.x, start.y, start.z, 0, 0);
        helper.assertTrue(level.addFreshEntity(sled) && driver.startRiding(sled), "Mounted at start");
        var course = LanternHillCourse.INSTANCE;
        LanternHillCourse.Run run = null;
        boolean finished = false;
        var boarding = lines.getAsJsonArray("tow").get(0).getAsJsonArray();
        var towFoot = new Vec3(boarding.get(0).getAsDouble(), boarding.get(1).getAsDouble(), boarding.get(2).getAsDouble());
        int next = 1;
        var last = points.getFirst();
        try {
            for (int tick = 0; tick < 950; tick++) {
                var relative = sled.position().subtract(origin);
                while (next < points.size() - 1) {
                    var past = relative.subtract(points.get(next));
                    double distance = past.horizontalDistance();
                    var incoming = points.get(next).subtract(points.get(next - 1)).multiply(1, 0, 1);
                    if (distance < (anticipateCorner ? 2.0 : 1.6)
                            || anticipateCorner && distance < 4.5 && past.dot(incoming) > 0) next++;
                    else break;
                }
                var aim = points.get(next).subtract(relative);
                if (anticipateCorner && next < points.size() - 1 && aim.horizontalDistance() < 3.8) {
                    var exit = points.get(next + 1).subtract(points.get(next)).multiply(1, 0, 1).normalize();
                    aim = aim.add(exit.scale(1.6));
                }
                float desiredYaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
                float error = Mth.wrapDegrees(desiredYaw - sled.getYRot());
                boolean brake = Math.abs(error) > (line == RidingLine.EARLY_BRAKE ? 26 : 43)
                        && sled.getDeltaMovement().horizontalDistance() > (line == RidingLine.EARLY_BRAKE ? .14 : .20);
                boolean forward = !brake && (type != HillSleds.KICKSLED || tick % 20 < 12);
                driver.setLastClientInput(new Input(forward, brake, error < -3, error > 3, false, false, false));
                sled.tick();
                var now = sled.position().subtract(origin);
                if (course.start.crossed(last, now)) run = course.new Run(tick);
                if (!finished && run != null && run.advance(last, now)) {
                    if (run.line != LanternHillCourse.Line.valueOf(branch.toUpperCase(Locale.ROOT))) return "Crossed the other fork";
                    System.out.printf("Native Lantern Hill ride: %s %s crossed the bell in %d ticks.%n",
                            sled.kind(), branch, tick);
                    if (!returnToTow) return null;
                    finished = true;
                }
                if (finished && now.distanceTo(towFoot) < 3.05) {
                    var firstGrip = BlockPos.containing(origin.add(towFoot)).above();
                    level.getBlockState(firstGrip).useWithoutItem(level, driver, new BlockHitResult(
                            Vec3.atCenterOf(firstGrip), Direction.SOUTH, firstGrip, false));
                    driver.setLastClientInput(Input.EMPTY);
                    for (int pull = 0; pull < 490; pull++) sled.tick();
                    var summit = lines.getAsJsonArray("tow").asList().getLast().getAsJsonArray();
                    var summitFoot = new Vec3(summit.get(0).getAsDouble(), summit.get(1).getAsDouble(), summit.get(2).getAsDouble());
                    if (sled.position().subtract(origin).distanceTo(summitFoot) >= 1.0) return "Tow stopped before the summit";
                    System.out.println("Lantern Hill runner boarded directly from the finish and rode the cable to the summit.");
                    return null;
                }
                last = now;
                if (now.y < -51) break;
            }
            String progress = run == null ? "before start" : run.commonIndex + "/" + run.line + "/"
                    + run.branchIndex + "/" + run.mergeIndex;
            return sled.kind() + " at " + last + ", waypoint " + next + "/" + points.size() + ", checkpoints " + progress;
        } finally {
            // A dismounted mock player otherwise remains standing in the finish
            // lane and physically blocks the following chassis.
            driver.stopRiding();
            driver.setGameMode(GameType.SPECTATOR);
            driver.snapTo(origin.x + 44, origin.y + 8, origin.z - 12, 0, 0);
            sled.discard();
        }
    }
}
