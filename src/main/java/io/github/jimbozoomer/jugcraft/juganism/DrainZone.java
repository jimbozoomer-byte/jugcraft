package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.Fluid;

/** Only look up pumps in the chunk where a new source would form. Never hold a level or entity alive. */
public final class DrainZone {
    private static final Map<ServerLevel, Map<Long, Set<BlockPos>>> ACTIVE = new WeakHashMap<>();

    static void change(ServerLevel world, BlockPos center, int radius, boolean add) {
        if (!add && !ACTIVE.containsKey(world)) return;
        var index = ACTIVE.computeIfAbsent(world, ignored -> new HashMap<>());
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                long key = ChunkPos.pack(x, z);
                if (add) index.computeIfAbsent(key, ignored -> new HashSet<>()).add(center.immutable());
                else {
                    var origins = index.get(key);
                    if (origins != null && origins.remove(center) && origins.isEmpty()) index.remove(key);
                }
            }
        }
        if (index.isEmpty()) ACTIVE.remove(world);
    }

    public static boolean draining(ServerLevel world, BlockPos target, Fluid type) {
        if (ACTIVE.isEmpty()) return false;
        var index = ACTIVE.get(world);
        if (index == null) return false;
        var pumps = index.get(ChunkPos.pack(target));
        if (pumps == null || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        for (var center : pumps) {
            if (world.hasChunkAt(center) && world.getBlockEntity(center) instanceof IndustrialPumpEntity unit
                    && !unit.isRemoved() && unit.includes(target, type) && unit.owner != null
                    && ClaimTransfers.allowed(world, center, target)
                    && LandRegistry.mayBuildFor(unit.owner, world, center) && LandRegistry.mayBuildFor(unit.owner, world, target)
                    && !TownProtection.shieldsBlock(world, target)) return true;
        }
        return false;
    }
}
