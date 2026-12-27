package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Approach coordinates are per ship. Arrival never carves terrain or replaces a station. */
public enum Port {
    HOME(Level.OVERWORLD, "Overworld"), ORBIT(Spaceflight.ORBIT, "Orbit"), MOON(Spaceflight.MOON, "Moon"),
    MARS(Spaceflight.MARS, "Mars"), BELT(Spaceflight.BELT, "Asteroid Belt"),
    VENUS(Spaceflight.VENUS, "Venus");

    public final ResourceKey<Level> key;
    public final String title;
    Port(ResourceKey<Level> key, String title) { this.key = key; this.title = title; }

    // Four and five are the existing hull-foundation and cancel actions.
    public int chartButton() { return switch (this) { case BELT -> 6; case VENUS -> 7; default -> ordinal(); }; }

    BlockPos firstBerth(long seed, BlockPos departure) {
        return switch (this) {
            case BELT -> DriftHarbor.berth(seed, departure);
            case VENUS -> OrchidFlotilla.berth(seed, departure);
            default -> new BlockPos(departure.getX(), 96, departure.getZ());
        };
    }

    static Port fromButton(int button) {
        for (var port:values()) if (port.chartButton()==button) return port;
        return null;
    }

    public static Port at(Level world) {
        for (Port port : values()) if (world.dimension().equals(port.key)) return port;
        return null;
    }

    /** Check the whole launch corridor for a return flight too. Ordinary dropped
     * items are harmless, but a traveler or a second ship needs a different berth. */
    static boolean clear(ServerLevel level, AABB corridor) {
        return corridor.maxY < level.getMaxY() && level.getWorldBorder().isWithinBounds(corridor)
                && level.noCollision(corridor) && !level.containsAnyLiquid(corridor)
                && level.getEntities((net.minecraft.world.entity.Entity)null,corridor,e->e.isAlive() && !e.isSpectator()
                        && (e instanceof Lander || e instanceof net.minecraft.world.entity.LivingEntity)).isEmpty();
    }

    /** Prefer the original berth. If blocked, try nearby clear columns, then fail closed. */
    public Vec3 approach(ServerLevel level, BlockPos anchor) {
        for (int[] offset : new int[][]{{0,0},{7,0},{-7,0},{0,7},{0,-7},{7,7},{-7,7},{7,-7},{-7,-7}}) {
            int x = anchor.getX()+offset[0], z = anchor.getZ()+offset[1];
            if (!level.getWorldBorder().isWithinBounds(new AABB(x-2, 0, z-2, x+3, 1, z+3))) continue;
            // Collision queries can skip unloaded chunks. Resolve the whole footprint before choosing a berth.
            for (int cx=(x-2)>>4; cx<=(x+2)>>4; cx++)
                for (int cz=(z-2)>>4; cz<=(z+2)>>4; cz++) level.getChunk(cx,cz);
            int base = anchor.getY();
            if (this != ORBIT) {
                base = level.getMinY();
                for (int dx=-2; dx<=2; dx++) for (int dz=-2; dz<=2; dz++)
                    base = Math.max(base,level.getHeight(Heightmap.Types.MOTION_BLOCKING,x+dx,z+dz));
                if (base <= level.getMinY()) continue;
                // A liquid at the highest point can sit directly under a landing
                // foot, just outside the body box. Also require at least one
                // load-bearing surface so a tall plant cannot mimic a platform.
                boolean wet=false, supported=false;
                for (int dx=-2;dx<=2;dx++) for (int dz=-2;dz<=2;dz++) {
                    var below=new BlockPos(x+dx,base-1,z+dz);
                    var state=level.getBlockState(below);
                    if (!state.getFluidState().isEmpty()) wet=true;
                    if (!state.getCollisionShape(level,below).isEmpty()) supported=true;
                }
                if (wet || !supported) continue;
            }
            int height = this == ORBIT ? base : base+20;
            if (base < level.getMinY()+3 || height+6 > level.getMaxY()) continue;
            Vec3 pos = new Vec3(x+.5,height+.02,z+.5);
            Vec3 feet=new Vec3(x+.5,base+.02,z+.5);
            AABB path=Spaceflight.LANDER.getDimensions().makeBoundingBox(feet).expandTowards(0,30,0);
            if (clear(level,path)) return pos;
        }
        return null;
    }
}
