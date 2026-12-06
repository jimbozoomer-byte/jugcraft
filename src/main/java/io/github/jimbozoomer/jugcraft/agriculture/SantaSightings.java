package io.github.jimbozoomer.jugcraft.agriculture;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A shared December sighting with an independent, persistent record for each witness. */
public final class SantaSightings {
    private static AttachmentType<Long> seen;
    private static final int[] BEARINGS = {0, 18, -18, 32, -32};

    private SantaSightings() {}

    static void register() {
        SantaFlight.register();
        seen = AttachmentRegistry.<Long>builder().persistent(Codec.LONG).copyOnDeath()
                .buildAndRegister(Jugcraft.id("santa_seen"));
        ServerTickEvents.END_SERVER_TICK.register(SantaSightings::tick);
    }

    public static long seen(ServerPlayer player) {
        return player.getAttachedOrElse(seen, HorsemanSightings.NEVER);
    }

    public static boolean due(long last, LocalDate today, UUID player) {
        long christmas = LocalDate.of(today.getYear(), 12, 25).toEpochDay();
        return HorsemanSightings.due(last, today.toEpochDay(), christmas, player);
    }

    private static LocalDate today() {
        return JugcraftSeasons.settings().effectiveDate(JugcraftSeasons.date());
    }

    public static boolean night(long time) {
        long hour = Math.floorMod(time, 24000L);
        return hour >= 13000 && hour < 23000;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.overworld();
        if (level.players().isEmpty() || !night(level.getOverworldClockTime())
                || !JugcraftSeasons.isActive(SeasonCalendar.Event.DECEMBER)
                || !JugcraftConfig.isFeatureEnabled(JugcraftAgriculture.FEATURE)
                || "off".equalsIgnoreCase(JugcraftConfig.textOption("december.santa_flights"))) return;
        LocalDate date = today();
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (due(seen(player), date, player.getUUID()) && HorsemanSightings.ready(level, player)
                    && level.getRandom().nextFloat() < .02F) {
                send(level, player);
            }
        }
    }

    /** Pick a clear arc in the direction the player is looking. Try again later in a tight canyon. */
    public static boolean send(ServerLevel level, ServerPlayer player) {
        Vec3 street = player.position();
        if (!level.getEntitiesOfClass(SantaFlight.class, new AABB(street, street).inflate(128),
                f -> f.isAlive() && f.elapsed() < SantaFlight.DURATION).isEmpty()) return false;
        for (int turn : BEARINGS) {
            float yaw = player.getYRot() + turn;
            int lift = clearance(level, street, yaw);
            if (lift > 22) continue;
            Vec3 origin = street.add(0, lift, 0);
            if (visible(level, player, origin.add(SantaFlight.offset(yaw, 46)))
                    && visible(level, player, origin.add(SantaFlight.offset(yaw, SantaFlight.PASS)))) {
                return level.addFreshEntity(new SantaFlight(level, origin, yaw));
            }
        }
        return false;
    }

    // Sample the roofs on both sides of the path. Never request a distant chunk for scenery.
    private static int clearance(ServerLevel level, Vec3 origin, float yaw) {
        int lift = 0;
        for (int tick = 0; tick <= SantaFlight.DURATION; tick += 6) {
            BlockPos p = BlockPos.containing(origin.add(SantaFlight.offset(yaw, tick)));
            for (int x = p.getX()-2; x <= p.getX()+2; x += 2) {
                for (int z = p.getZ()-2; z <= p.getZ()+2; z += 2) {
                    if (!level.hasChunk(x >> 4, z >> 4)) continue;
                    lift = Math.max(lift, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 4 - p.getY());
                    if (lift > 22) return lift;
                }
            }
        }
        return lift;
    }

    private static boolean visible(ServerLevel level, ServerPlayer player, Vec3 target) {
        Vec3 eye = player.getEyePosition();
        AABB span = new AABB(eye, target);
        if (!level.hasChunksAt(BlockPos.containing(span.minX,span.minY,span.minZ),
                BlockPos.containing(span.maxX,span.maxY,span.maxZ))) return false;
        return level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    static void witnessed(ServerLevel level, Vec3 sleigh) {
        long day = today().toEpochDay();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isSleeping()
                    && player.distanceToSqr(sleigh) <= 64*64 && visible(level, player, sleigh)) {
                player.setAttached(seen, day);
            }
        }
    }
}
