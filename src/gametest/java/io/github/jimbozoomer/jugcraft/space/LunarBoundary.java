package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.check;

/** This part must also link against the original orchard jar. Alternate
 * decorated and bare strips, and split one example of each district. */
final class LunarBoundary {
    static final int X = -144, Z = 96, WIDTH = 24, DEPTH = 16;

    static LunarDistricts.Site district(ServerLevel w,int k) {
        var grid = LunarDistricts.of(w);
        return grid.site(w.getSeed(),40 + (k == 2 ? 3 : k),32);
    }

    // The prepared half ends at the east edge of the centre chunk.
    // Hash block IDs so fences and stairs may reconnect across that edge.
    // A null world reads the plans in the running jar. This is also how
    // to reproduce the historic fingerprints with the old jar on prepare.
    static String west(LunarPlan plan,ServerLevel world,net.minecraft.core.BlockPos center){
        try{
            var digest=java.security.MessageDigest.getInstance("SHA-256");
            for(int x=-31;x<=7;x++)for(int z=-31;z<=31;z++){
                var column=plan.column(x,z);
                if(column==null)continue;
                for(int i=0;i<column.length;i++){
                    var state=world==null ? column[i] : world.getBlockState(center.offset(x,LunarPlan.BASE+i,z));
                    var key=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    digest.update((x+","+z+","+i+"="+key+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        }catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }

    static void prepare(ServerLevel w) {
        for (int k = 0; k < 3; k++) {
            var c = district(w,k).center();
            var plan=LunarPlan.forKind(district(w,k).kind());
            check(Math.floorMod(c.getX(),16)==8,"Centre chunk split");
            System.out.println("[seam] original lunar west "+k+" "+west(plan,null,c));
            int x = c.getX() >> 4, z = c.getZ() >> 4;
            for (int dx = -2; dx <= 0; dx++) for (int dz = -2; dz <= 2; dz++)
                w.getChunk(x+dx,z+dz,ChunkStatus.FEATURES,true);
            check(!w.getChunk(x+1,z,ChunkStatus.TERRAIN,true).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),
                    "Split the lunar district");
        }
        for (int x = X; x < X+WIDTH; x+=2) for (int z = Z; z < Z+DEPTH; z++)
            w.getChunk(x,z,ChunkStatus.FEATURES,true);
        for (int x = X+1; x < X+WIDTH; x+=2) for (int z = Z; z < Z+DEPTH; z++)
            check(!w.getChunk(x,z,ChunkStatus.TERRAIN,true).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),
                    "Undecorated lunar strip");
        var mark = district(w,0).center().atY(165);
        // A player marker outside the split districts keeps their edges unfinished.
        w.setBlockAndUpdate(mark.west(160),Blocks.DIAMOND_BLOCK.defaultBlockState());
        System.out.println("[seam] prepared three split lunar districts and alternating old strips");
    }
}
