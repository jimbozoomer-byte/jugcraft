package io.github.jimbozoomer.jugcraft.world;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.menagerie.RottenStorage;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Difficulty for automatic encounters on the Overworld surface. */
public final class SurfaceHostiles {
    public static final int PLAYER_RADIUS = 128;
    public static final int SPAWN_RADIUS = 192;
    public static final int OUTSKIRTS_RADIUS = 384;
    private static final int CROWD_RADIUS = 64;
    private static final EntityTypeTest<Entity, Mob> MOBS = EntityTypeTest.forClass(Mob.class);

    private enum Zone {
        TOWN(48, 2, TagKey.create(Registries.ENTITY_TYPE, Jugcraft.id("surface_hostiles/starting"))),
        OUTSKIRTS(32, 4, TagKey.create(Registries.ENTITY_TYPE, Jugcraft.id("surface_hostiles/equipped"))),
        WILDERNESS(0, 6, null);

        final int minimumDistance;
        final int nearbyLimit;
        final TagKey<EntityType<?>> roster;

        Zone(int minimumDistance, int nearbyLimit, TagKey<EntityType<?>> roster) {
            this.minimumDistance = minimumDistance;
            this.nearbyLimit = nearbyLimit;
            this.roster = roster;
        }
    }

    private SurfaceHostiles() {}

    public static boolean hostile(Mob mob) {
        return mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER
                || mob instanceof RottenStorage.HunterWolf wolf && !wolf.isTame() && wolf.getTarget() instanceof Player;
    }

    /** Call only for automatic hostile spawn candidates, after ordinary placement checks. */
    public static boolean allows(ServerLevel level, BlockPos pos, EntityType<?> type) {
        if (!level.dimension().equals(Level.OVERWORLD) || !onSurface(level, pos)) return true;
        double distance = distanceToSpawnSquared(level, pos);
        Zone local = distance <= SPAWN_RADIUS * SPAWN_RADIUS ? Zone.TOWN
                : distance <= OUTSKIRTS_RADIUS * OUTSKIRTS_RADIUS ? Zone.OUTSKIRTS : Zone.WILDERNESS;
        if (local.roster != null && !type.builtInRegistryHolder().is(local.roster)) return false;
        if (local.minimumDistance > 0) {
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)
                        < local.minimumDistance * local.minimumDistance) return false;
            }
        }

        // Count other eligible surface hostiles, including mobs from different packs.
        // Limit the query to the number that can actually veto the spawn.
        var neighbors = new ArrayList<Mob>(local.nearbyLimit);
        var area = new AABB(pos).inflate(CROWD_RADIUS, 20, CROWD_RADIUS);
        level.getEntities(MOBS, area, mob -> mob.isAlive() && hostile(mob) && onSurface(level, mob.blockPosition()),
                neighbors, local.nearbyLimit);
        return neighbors.size() < local.nearbyLimit;
    }

    public static boolean onSurface(ServerLevel level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
    }

    public static double distanceToSpawnSquared(ServerLevel level, BlockPos pos) {
        BlockPos spawn = level.getRespawnData().pos();
        double dx = pos.getX() - (double) spawn.getX();
        double dz = pos.getZ() - (double) spawn.getZ();
        return dx * dx + dz * dz;
    }
}
