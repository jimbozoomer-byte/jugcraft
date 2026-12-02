package io.github.jimbozoomer.jugcraft.snowmobile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.WesternDistrict;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

public final class LanternHillRaces {
    private LanternHillRaces() {}
    private static final long MAX_RUN_TICKS = 20 * 180;
    private static final Map<ServerPlayer, Rider> RIDERS = new HashMap<>();

    private static final class Rider {
        final UUID sled;
        final BlockPos origin;
        Vec3 last;
        LanternHillCourse.Run run;

        Rider(HillSled sled, BlockPos origin, Vec3 position) {
            this.sled = sled.getUUID();
            this.origin = origin;
            last = position;
        }
    }

    public static void register() {
        LanternHillFittings.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) tick(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RIDERS.remove(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RIDERS.clear());
    }

    public static boolean isLaunchPad(ServerLevel level, BlockPos ground) {
        if (level.dimension() != Level.OVERWORLD) return false;
        BlockPos origin = WesternDistrict.lanternHillOrigin(level);
        if (origin == null) return false;
        var course = LanternHillCourse.INSTANCE;
        var p = ground.subtract(origin);
        return p.getX() >= course.padMin.getX() && p.getX() <= course.padMax.getX()
                && p.getY() >= course.padMin.getY() && p.getY() <= course.padMax.getY()
                && p.getZ() >= course.padMin.getZ() && p.getZ() <= course.padMax.getZ();
    }

    static void tick(ServerPlayer player) {
        ServerLevel level = player.level();
        if (level.dimension() != Level.OVERWORLD || !player.isAlive() || player.isSpectator()
                || !(player.getVehicle() instanceof HillSled sled) || sled.getFirstPassenger() != player
                || GoblinRopeTow.isAttached(sled)) {
            RIDERS.remove(player);
            return;
        }
        BlockPos origin = WesternDistrict.lanternHillOrigin(level);
        if (origin == null) {
            RIDERS.remove(player);
            return;
        }
        var course = LanternHillCourse.INSTANCE;
        Vec3 at = sled.position().subtract(Vec3.atLowerCornerOf(origin));
        var rider = RIDERS.get(player);
        boolean newMount = rider == null || !rider.sled.equals(sled.getUUID()) || !origin.equals(rider.origin);
        if (newMount) {
            rider = new Rider(sled, origin, at);
            RIDERS.put(player, rider);
        }
        var previous = rider.last;
        rider.last = at;
        if (at.distanceToSqr(previous) > 9) {
            rider.run = null;
            return;
        }
        long now = level.getGameTime();
        if (at.distanceToSqr(course.start.centre()) < 38 && (newMount || previous.distanceToSqr(course.start.centre()) >= 38)) {
            for (var bollard : course.bollards) LanternHillFittings.openGate(level, origin.offset(bollard));
        }
        if (course.start.crossed(previous, at)) {
            rider.run = course.new Run(now);
            player.sendOverlayMessage(Component.translatable("hint.jugcraft.lantern_hill.start"));
            return;
        }
        if (rider.run == null) return;
        long elapsed = now - rider.run.startTick;
        if (elapsed > MAX_RUN_TICKS || elapsed < 0) {
            rider.run = null;
            player.sendOverlayMessage(Component.translatable("hint.jugcraft.lantern_hill.retry"));
            return;
        }
        if (rider.run.advance(previous, at)) {
            var line = rider.run.line;
            rider.run = null;
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(sled.getType()).getPath();
            var better = records(level).record(line, id, player.getGameProfile().name(), (int)elapsed);
            var result = Component.translatable(better ? "hint.jugcraft.lantern_hill.record" : "hint.jugcraft.lantern_hill.finish",
                    lineName(line), formatTime(elapsed));
            for (var occupant : sled.getPassengers()) {
                if (occupant instanceof ServerPlayer passenger) passenger.sendSystemMessage(result);
            }
            BlockPos bellPos = origin.offset(course.bell);
            if (level.hasChunkAt(bellPos) && level.getBlockState(bellPos).getBlock() instanceof BellBlock bell)
                bell.attemptToRing(player, level, bellPos, null);
        } else if (course.finish.crossed(previous, at)) {
            rider.run = null;
            player.sendOverlayMessage(Component.translatable("hint.jugcraft.lantern_hill.missed"));
        } else if (elapsed % 20 == 0) {
            player.sendOverlayMessage(Component.translatable("hint.jugcraft.lantern_hill.clock", formatTime(elapsed)));
        }
    }

    private static Component lineName(LanternHillCourse.Line line) {
        return Component.translatable("route.jugcraft.lantern_hill." + line.name().toLowerCase(Locale.ROOT));
    }

    static String formatTime(long ticks) {
        return String.format(Locale.ROOT, "%d:%02d.%02d", ticks / 1200, (ticks / 20) % 60, (ticks % 20) * 5);
    }

    static void readBoard(ServerPlayer player) {
        var records = records(player.level());
        var holders = new java.util.ArrayList<String>(6);
        var times = new java.util.ArrayList<Integer>(6);
        for (var line : LanternHillCourse.Line.values()) {
            for (var sled : HillSleds.Kind.values()) {
                var best = records.times.get(key(line, sled.id));
                holders.add(best == null ? "" : best.name);
                times.add(best == null ? 0 : best.ticks);
            }
        }
        LanternHillBoard.open(player, holders, times);
    }

    private static String key(LanternHillCourse.Line line, String type) {
        return line.name().toLowerCase(Locale.ROOT) + "/" + type;
    }

    static Records records(ServerLevel level) { return level.getServer().overworld().getDataStorage().computeIfAbsent(Records.TYPE); }

    record Best(String name, int ticks) {
        static final Codec<Best> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("rider").forGetter(Best::name),
                Codec.intRange(1, (int)MAX_RUN_TICKS).fieldOf("ticks").forGetter(Best::ticks)).apply(i, Best::new));
    }

    static final class Records extends SavedData {
        static final Codec<Records> CODEC = Codec.unboundedMap(Codec.STRING, Best.CODEC)
                .xmap(Records::new, records -> records.times);
        static final SavedDataType<Records> TYPE = new SavedDataType<>(Jugcraft.id("lantern_hill_records"), Records::new, CODEC, null);
        final Map<String, Best> times;
        Records() { this(Map.of()); }
        Records(Map<String, Best> saved) { times = new HashMap<>(saved); }

        boolean record(LanternHillCourse.Line line, String type, String name, int ticks) {
            if (ticks <= 0 || ticks > MAX_RUN_TICKS) return false;
            var key = key(line, type);
            var old = times.get(key);
            if (old != null && old.ticks <= ticks) return false;
            times.put(key, new Best(name, ticks));
            setDirty();
            return true;
        }
    }
}

