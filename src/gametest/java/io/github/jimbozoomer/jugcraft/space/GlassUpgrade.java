package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.check;

/** Use MarsBoundaryReview with -Dcanal.glass=true in all three launches.
 * Prepare with the Station Zero release. Keep its populated ledger AND
 * protect its explored ground when a third class of settlement arrives. */
final class GlassUpgrade {
    // No reference to new production classes in the preparation path.
    private static BlockPos site(ServerLevel w,int n){
        int s=CanalSites.of(w).spacing()*16;
        return new BlockPos(110+s+s/2+n*2*s,78,38+s+s/2);
    }

    static void prepare(ServerLevel w){
        var town=MarsBoundaryReview.home(w);
        check(w.getBlockState(town.offset(0,4,14)).is(Mars.PAVER),"Raised bridge in previous release");
        w.setBlockAndUpdate(town.above(),Blocks.EMERALD_BLOCK.defaultBlockState());
        var studio=ZeroSites.nearest(CanalSites.of(w),BlockPos.ZERO);
        for(var at:ZeroWorks.curtain(studio))check(w.getBlockState(at).is(ZeroWorks.DUST),"Old sealed stage");
        // Build on one outer lip only. A second site has raw noise terrain
        // but no decorations. A third is completely unexplored.
        var edge=site(w,0).offset(50,1,0);
        w.setBlockAndUpdate(edge,Blocks.DIAMOND_BLOCK.defaultBlockState());
        var future=site(w,1);
        w.getChunk(future.getX()>>4,future.getZ()>>4,ChunkStatus.TERRAIN,true);
        System.out.println("[glass] old town, studio and rim marker prepared at "+edge);
    }

    static void inspect(ServerLevel w,boolean resume){
        var grid=CanalSites.of(w);
        var town=MarsBoundaryReview.home(w);
        check(PortHistory.plan(w,town)==CanalPlan.market(CanalSites.variant(w.getSeed(),town))
                && w.getBlockState(town.offset(0,4,14)).is(Mars.PAVER)
                && w.getBlockState(town.above()).is(Blocks.EMERALD_BLOCK),"Retain the raised town and player edit");
        var studio=ZeroSites.nearest(grid,BlockPos.ZERO);
        check(studio.equals(ZeroSites.find(w,studio,null)),"Keep the existing studio on its chart");
        for(var at:ZeroWorks.curtain(studio)){
            var old=w.getBlockState(at);
            check(old.is(ZeroWorks.DUST) && !old.getValue(ZeroWorks.BURIED),"Previously saved crust stays protected");
        }
        var skipped=site(w,0);
        check(PortHistory.predatesSite(w,skipped),"Skip even a clipped edge");
        check(w.getBlockState(skipped.offset(50,1,0)).is(Blocks.DIAMOND_BLOCK),"Keep the rim build");
        var route=MarsDestination.CUT.find(w,skipped,null);
        check(route!=null && !skipped.equals(route),"Chart detour");
        for(int x=-46;x<=46;x++){
            check(!w.getBlockState(skipped.offset(x,0,-6)).is(Mars.PAVER),"No partial highway");
        }
        for(int n=1;n<=2;n++){
            var dest=site(w,n);
            check(dest.equals(MarsDestination.CUT.find(w,dest,null)),"Keep new market on charts after restart");
            int cells=0;
            for(int x=-53;x<=53;x++)for(int z=-19;z<=19;z++){
                var column=CutPlan.get().column(x,z);
                if(column==null)continue;
                for(var e:column.entrySet()){
                    var at=dest.offset(x,e.getKey(),z);
                    check(w.getBlockState(at).is(e.getValue().getBlock()),"Complete new market at "+at);
                    cells++;
                }
            }
            System.out.println("[glass] checked "+cells+" cells at "+dest+" resume="+resume);
        }
        System.out.println("[glass] preserved bridges, studio, both player edits and chart detour "+route);
    }
}
