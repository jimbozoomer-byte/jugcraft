package io.github.jimbozoomer.jugcraft.raiders;

import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.server.OperatorRegions;
import io.github.jimbozoomer.jugcraft.town.Town;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The two beach landings converge on the western customs gate. Coordinates follow western_city_outdoors.py. */
final class WesternRaidRoute {
    private WesternRaidRoute() {}
    static final int APPROACH = 32;
    private static final int[][] NORTH = {{-202,24},{-202,29},{-205,34},{-210,37},{-217,40},{-226,42},
        {-233,44},{-236,48},{-236,65},{-236,84},{-236,96}};
    private static final int[][] SOUTH = {{-164,197},{-168,194},{-174,192},{-183,189},{-195,184},{-208,176},
        {-223,167},{-232,159},{-236,151},{-236,134},{-236,115},{-236,96}};
    static boolean nearShore(BlockPos origin, BlockPos pos) {
        BlockPos local = pos.subtract(origin);
        return local.getX() >= -250 && local.getX() <= -151 && local.getZ() >= 12 && local.getZ() <= 212
            && local.getY() >= -65 && local.getY() <= -30;
    }
    static CityRaidApproach.Approach approach(BlockPos origin) {
        var gate = new CityRaidRoute.Gate(origin.offset(-213,-47,96), -1,0);
        return new CityRaidApproach.Approach(APPROACH, CityRaidApproach.Kind.GATE, Math.PI,
            origin.offset(-221,-49,96), origin.offset(-236,-49,96),gate);
    }
    static List<BlockPos> route(BlockPos origin, Vec3 from, boolean tall) {
        // Three-block-wide siege machines support a landing from shore. The bollards and
        // diagonal rails are too tight for their hulls. Machines already on the paved quay
        // can march to the open forecourt but must stop before the lower portcullis.
        if (tall && (from.z<origin.getZ()+48 || from.z>=origin.getZ()+152))
            return List.of(BlockPos.containing(from));
        var route = new ArrayList<BlockPos>();
        int[][] shore=from.z < origin.getZ()+96 ? NORTH : SOUTH;
        for (int i=0;i<shore.length;i++) {
            int[] xz=shore[i];
            int y=i==0 ? (shore==NORTH ? -50 : -48) : -49;
            route.add(origin.offset(xz[0],y,xz[1]));
        }
        var gate = approach(origin);
        // The customs clock's open central arch follows Z=96 across the quay.
        route.add(gate.front());
        if (!tall) {
            route.add(gate.entrance().passage());
            route.add(gate.entrance().inside());
        }
        int closest = 0;
        for (int i=1;i<route.size();i++)
            if (Vec3.atBottomCenterOf(route.get(i)).distanceToSqr(from)
                    < Vec3.atBottomCenterOf(route.get(closest)).distanceToSqr(from)) closest=i;
        return List.copyOf(route.subList(closest,route.size()));
    }
    static @Nullable BlockPos gathering(ServerLevel level, BlockPos origin, boolean north) {
        var landing = (north ? NORTH : SOUTH)[0];
        int x = origin.getX()+landing[0], z = origin.getZ()+landing[1];
        int low=Integer.MAX_VALUE, high=Integer.MIN_VALUE;
        var centre = new BlockPos(x, origin.getY()-49, z);
        if (!level.isLoaded(centre)) return null;
        int airshipY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)+20;
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
            int px=x+dx, pz=z+dz;
            if (!level.isLoaded(new BlockPos(px,level.getSeaLevel(),pz))) return null;
            var feet = new BlockPos(px,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,px,pz),pz);
            var floor=level.getBlockState(feet.below());
            if (!(floor.is(Blocks.SAND)||floor.is(Blocks.GRAVEL)||floor.is(Blocks.GRASS_BLOCK)||floor.is(Blocks.DIRT))
                    || Town.isProtected(level,feet.below()) || LandRegistry.isClaimed(level,feet)
                    || OperatorRegions.intersects(level,px,feet.getY()-1,pz,px,feet.getY()+7,pz)
                    || OperatorRegions.intersects(level,px,airshipY,pz,px,airshipY+5,pz)
                    || Math.abs(feet.getY()-(origin.getY()-49))>4) return null;
            // The walker's feet can be two blocks higher than the lowest corner of its footprint.
            for (int h=0;h<8;h++) if (!clear(level,feet.above(h))) return null;
            for (int h=0;h<6;h++) if (!clear(level,new BlockPos(px,airshipY+h,pz))) return null;
            low=Math.min(low,feet.getY()); high=Math.max(high,feet.getY());
        }
        return high-low<=2 ? new BlockPos(x,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z) : null;
    }

    static boolean atLanding(BlockPos origin, BlockPos pos, boolean north) {
        int[] start=(north ? NORTH : SOUTH)[0];
        return pos.getX()==origin.getX()+start[0] && pos.getZ()==origin.getZ()+start[1];
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        return !Town.isProtected(level,pos) && level.getFluidState(pos).isEmpty()
            && level.getBlockState(pos).getCollisionShape(level,pos).isEmpty() && level.getBlockEntity(pos)==null;
    }

    /** Highest sand under the whole machine; avoids embedding a wide walker in the uphill side. */
    static int spawnFloor(ServerLevel level, double x, double z, double width) {
        int top = Integer.MIN_VALUE;
        double half = width*.5;
        for (int px=(int)Math.floor(x-half);px<Math.ceil(x+half);px++)
            for (int pz=(int)Math.floor(z-half);pz<Math.ceil(z+half);pz++)
                top=Math.max(top,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,px,pz));
        return top;
    }
}
