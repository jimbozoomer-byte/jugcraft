package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

/** Short simulation tickets for operating machinery. Never create a persistent /forceload entry. */
final class WorkshopTickets {
    private WorkshopTickets() {}
    static final int OWNER_LIMIT = 4, SERVER_LIMIT = 32;
    private static final int TIMEOUT = 45;
    private static final TicketType TICKET = new TicketType(TIMEOUT,
            TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    // Load one survey chunk at FULL only. It must not tick adjacent terrain or entities.
    private static final TicketType SURVEY = new TicketType(TIMEOUT, TicketType.FLAG_LOADING);
    private static final Map<MinecraftServer, Integer> LAST_SURVEY = new WeakHashMap<>();
    private record Lease(UUID owner, Set<ChunkPos> targets, @Nullable ChunkPos survey, int start) {
        int count() { return targets.size() + (survey == null ? 0 : 1); }
    }
    private static final Map<MinecraftServer, Map<GlobalPos, Lease>> ACTIVE = new WeakHashMap<>();

    static void register() {
        Registry.register(BuiltInRegistries.TICKET_TYPE, Jugcraft.id("workshop_anchor"), TICKET);
        Registry.register(BuiltInRegistries.TICKET_TYPE, Jugcraft.id("workshop_survey"), SURVEY);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.remove(server);
            LAST_SURVEY.remove(server);
        });
    }

    enum Result { ACTIVE, OWNER, UNAVAILABLE, LIMIT }

    static Result renew(ServerLevel level, BlockPos pos, @Nullable UUID owner, Set<ChunkPos> targets) {
        return renew(level, pos, owner, targets, null);
    }

    private static int surveyLimit() {
        try { return Math.clamp(Integer.parseInt(JugcraftConfig.textOption("juganism.survey_tickets")), 0, 4); }
        catch (NumberFormatException ignored) { return 2; }
    }

    static Result renew(ServerLevel level, BlockPos pos, @Nullable UUID owner, Set<ChunkPos> targets,
                        @Nullable BlockPos cursor) {
        var player = Authority.present(level, owner);
        if (player == null || !Juganism.canModify(player, level, pos, Direction.UP, ItemStack.EMPTY))
            return Result.OWNER;
        if (targets.isEmpty() || targets.size() > OWNER_LIMIT) return Result.LIMIT;
        var center = ChunkPos.containing(pos);
        for (var chunk : targets) {
            int dx = chunk.x() - center.x(), dz = chunk.z() - center.z();
            if (Math.abs(dx) > 2 || Math.abs(dz) > 2) return Result.UNAVAILABLE;
            if (chunk.equals(center)) continue;
            var target = chunk.getMiddleBlockPosition(pos.getY());
            if (!level.hasChunkAt(target) || !ClaimTransfers.allowed(level, pos, target)
                    || !Juganism.canModify(player, level, target, Direction.UP, ItemStack.EMPTY)) return Result.UNAVAILABLE;
            if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                var via = pos.offset(16 * Integer.signum(dx), 0, 16 * Integer.signum(dz));
                if (!level.hasChunkAt(via) || !ClaimTransfers.allowed(level, pos, via)) return Result.UNAVAILABLE;
            }
        }
        ChunkPos survey = null;
        if (cursor != null) {
            // These checks consult saved boundaries only. Block and claim permissions are
            // checked again on loaded terrain before loot generation and before payment.
            if (player.isSpectator() || targets.size() != 1 || !targets.contains(center)
                    || Math.abs((long)cursor.getX() - pos.getX()) > MinerPlan.RADIUS
                    || Math.abs((long)cursor.getZ() - pos.getZ()) > MinerPlan.RADIUS
                    || !level.getWorldBorder().isWithinBounds(cursor) || level.isOutsideBuildHeight(cursor)
                    || LandRegistry.crossesBoundary(level, pos, cursor)
                    || !LandRegistry.mayBuildFor(owner, level, cursor) || TownProtection.shieldsBlock(level, cursor)
                    || io.github.jimbozoomer.jugcraft.jimtafacts.network.SpatialReservation.reserved(level, cursor))
                return Result.UNAVAILABLE;
            survey = ChunkPos.containing(cursor);
            if (center.equals(survey)) return Result.UNAVAILABLE;
        }
        var server = level.getServer();
        var map = ACTIVE.computeIfAbsent(server, ignored -> new HashMap<>());
        int now = server.getTickCount(), total = targets.size() + (survey == null ? 0 : 1), personal = total;
        map.values().removeIf(lease -> now - lease.start >= TIMEOUT);
        var key = GlobalPos.of(level.dimension(), pos.immutable());
        int remote = 0;
        for (var entry : map.entrySet()) {
            if (key.equals(entry.getKey())) continue;
            var lease = entry.getValue();
            total += lease.count();
            if (lease.owner.equals(owner)) {
                personal += lease.count();
                if (survey != null && lease.survey != null) return Result.LIMIT;
            }
            if (lease.survey != null) remote++;
        }
        if (total > SERVER_LIMIT || personal > OWNER_LIMIT) return Result.LIMIT;
        var old = map.get(key);
        if (survey != null) {
            if (remote >= surveyLimit()) return Result.LIMIT;
            if (old == null || !survey.equals(old.survey)) {
                var previous = LAST_SURVEY.get(server);
                if (previous != null && now - previous < 10) return Result.LIMIT;
                LAST_SURVEY.put(server, now);
            }
        }
        map.put(key, new Lease(player.getUUID(), Set.copyOf(targets), survey, now));
        if (old != null && (!old.targets.equals(targets) || !java.util.Objects.equals(old.survey, survey)))
            removeUnused(level, map, old);
        if (survey != null) level.getChunkSource().addTicketWithRadius(SURVEY, survey, 0);
        for (var chunk : targets) level.getChunkSource().addTicketWithRadius(TICKET, chunk, 2);
        return Result.ACTIVE;
    }

    static void release(ServerLevel level, BlockPos pos) {
        var map = ACTIVE.get(level.getServer());
        if (map == null) return;
        var old = map.remove(GlobalPos.of(level.dimension(), pos));
        if (old != null) removeUnused(level, map, old);
    }

    private static void removeUnused(ServerLevel level, Map<GlobalPos, Lease> map, Lease old) {
        if (old.survey != null && map.entrySet().stream().noneMatch(e -> e.getKey().dimension().equals(level.dimension())
                && old.survey.equals(e.getValue().survey)))
            level.getChunkSource().removeTicketWithRadius(SURVEY, old.survey, 0);
        for (var chunk : old.targets) {
            boolean shared = map.entrySet().stream().anyMatch(e -> e.getKey().dimension().equals(level.dimension())
                    && e.getValue().targets.contains(chunk));
            if (!shared) level.getChunkSource().removeTicketWithRadius(TICKET, chunk, 2);
        }
    }
}
