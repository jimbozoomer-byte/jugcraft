package io.github.jimbozoomer.jugcraft.world;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shared collision checks and bounded return search for optional travel. Never clears landing blocks. */
public final class VisitorLanding {
    private VisitorLanding() {}

    public static boolean move(ServerPlayer p, ServerLevel level, Vec3 feet, float yaw, float pitch) {
        p.closeContainer();
        p.stopRiding();
        if (!p.teleportTo(level,feet.x,feet.y,feet.z,Set.of(),yaw,pitch,true)) return false;
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        return true;
    }

    public static boolean safe(ServerLevel level,ServerPlayer p,Vec3 feet) {
        BlockPos pos = BlockPos.containing(feet);
        if (!level.isInWorldBounds(pos.below()) || !level.isInWorldBounds(pos.above())
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var floor = level.getBlockState(pos.below());
        if (!floor.isFaceSturdy(level,pos.below(),Direction.UP) || floor.is(Blocks.MAGMA_BLOCK)
                || floor.is(Blocks.CACTUS) || !floor.getFluidState().isEmpty()) return false;
        var box = p.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        if (!level.noCollision(p,box)) return false;
        for (BlockPos cell : BlockPos.betweenClosed(box)) {
            var state = level.getBlockState(cell);
            if (!state.getFluidState().isEmpty() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.POWDER_SNOW)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.NETHER_PORTAL)
                    || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY)) return false;
        }
        return true;
    }

    @Nullable public static Vec3 nearby(ServerLevel level,ServerPlayer p,Vec3 feet,boolean surface) {
        if (!surface && safe(level,p,feet)) return feet;
        BlockPos base = BlockPos.containing(feet);
        for (int r=0; r<=(surface ? 8 : 4); r++) {
            for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++) {
                if (Math.max(Math.abs(x),Math.abs(z)) != r) continue;
                BlockPos at = base.offset(x,0,z);
                if (!level.getWorldBorder().isWithinBounds(at)) continue;
                if (surface) at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at);
                for (int y : new int[]{0,1,-1,2,-2,3,-3}) {
                    Vec3 candidate = Vec3.atBottomCenterOf(at.above(y));
                    if (safe(level,p,candidate)) return candidate;
                }
            }
        }
        return null;
    }
}
