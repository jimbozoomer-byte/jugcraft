package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/** One budget and one deduplication table for the server, across all dimensions. */
final class OverclockBudget {
    private static final WeakHashMap<MinecraftServer, OverclockBudget> BUDGETS = new WeakHashMap<>();
    record Target(ResourceKey<Level> world, BlockPos pos) {}
    private final Set<Target> served = new HashSet<>();
    private final Set<Target> plants = new HashSet<>();
    private int tick = -1;
    int left, scans, probes, speed, zoneSpeed, targets;
    boolean enabled;

    static OverclockBudget get(MinecraftServer server) {
        var pool = BUDGETS.computeIfAbsent(server, k -> new OverclockBudget());
        int now = server.getTickCount();
        if (pool.tick != now) {
            pool.tick = now;
            pool.left = option("overclock_budget", 20_000, 20_000);
            pool.enabled = pool.left > 0;
            pool.scans = 8192;
            pool.probes = 2048;
            pool.speed = floor(option("overclock_speed", 1024, 1024));
            pool.zoneSpeed = Math.min(pool.speed, floor(option("zone_speed", 16, 1024)));
            pool.targets = Math.max(1, option("zone_targets", 256, 1024));
            pool.served.clear();
            pool.plants.clear();
        }
        return pool;
    }

    private static int option(String name, int base, int ceiling) {
        try { return Math.clamp(Integer.parseInt(JugcraftConfig.textOption("juganism." + name)), 0, ceiling); }
        catch (NumberFormatException ignored) { return base; }
    }

    static int floor(int n) {
        return n >= 1024 ? 1024 : n >= 256 ? 256 : n >= 64 ? 64 : n >= 32 ? 32 : n >= 16 ? 16 : 0;
    }

    boolean firstRoll(Target key) { return plants.add(key); }
    boolean served(Target key) { return served.contains(key); }
    void charge(Target key, int ticks) {
        if (ticks <= 0 || ticks > left || !served.add(key)) throw new IllegalStateException("Invalid overclock debit");
        left -= ticks;
    }
}
