package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The buried ports sit between survey cells, one per four towns. A chart
 * consults exactly the same grid and upgrade exclusions as generation. */
final class ZeroSites {
    static final int FLOOR=76;
    static BlockPos mast(BlockPos c){return c.offset(-18,1,15);}
    static BlockPos nearest(CanalSites grid,BlockPos from){
        int s=grid.spacing()*16,x=110+s/2,z=48+s/2;
        return new BlockPos(x+2*s*Math.floorDiv(from.getX()-x+s,2*s),FLOOR,
                z+2*s*Math.floorDiv(from.getZ()-z+s,2*s));
    }
    static boolean overlaps(BlockPos c,BlockPos middle){
        return Math.abs(c.getX()-middle.getX())<=52 && Math.abs(c.getZ()-middle.getZ())<=34;
    }
    static BlockPos find(ServerLevel w,BlockPos from,BlockPos skip){
        return MarsDestination.STUDIO.find(w,from,skip);
    }
}
