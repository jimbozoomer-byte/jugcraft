package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import static io.github.jimbozoomer.jugcraft.space.MarsBoundaryReview.*;

/** Prepare with the Singing Cut jar. Only one half of each old roof exists.
 * A fourth site has noise terrain but no features. Repeat on a closed copy. */
final class PyramidUpgrade {
    private static BlockPos edge(ServerLevel w,int k){
        var grid=CanalSites.of(w);
        for(int i=9;i<4000;i++){
            var c=grid.center(w.getSeed(),i,40+k*7);
            if((c.getX()&15)==0 && CanalSites.variant(w.getSeed(),c)==k)return c;
        }
        throw new AssertionError("Need a central seam "+k);
    }
    private static BlockPos untouched(ServerLevel w){
        return CanalSites.of(w).center(w.getSeed(),-55,45);
    }
    static void prepare(ServerLevel w){
        for(int k=0;k<3;k++){
            System.out.println("[roof] old "+k+" "+fingerprint(CanalPlan.get(k)));
            var c=edge(w,k).north(28);
            var west=w.getChunk((c.getX()>>4)-1,c.getZ()>>4,ChunkStatus.FEATURES,true);
            check(west.getBlockState(c.offset(-1,26,0)).is(Mars.LOTUS),"Old roof");
            var east=w.getChunk(c.getX()>>4,c.getZ()>>4,ChunkStatus.TERRAIN,true);
            check(!east.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES),"Need an unfinished roof");
        }
        var q=untouched(w);
        w.getChunk(q.getX()>>4,q.getZ()>>4,ChunkStatus.TERRAIN,true);
        var home=home(w);
        w.setBlockAndUpdate(home.above(),Blocks.EMERALD_BLOCK.defaultBlockState());
        w.setBlockAndUpdate(TideArchive.seal(home),TideArchive.SEAL.defaultBlockState().setValue(TideArchive.ANSWERED,true));
        for(int i=0;i<3;i++)w.setBlockAndUpdate(TideArchive.door(home,i),Blocks.AIR.defaultBlockState());
        var cut=GlassCut.nearest(CanalSites.of(w),BlockPos.ZERO);
        w.setBlockAndUpdate(cut.above(36),Blocks.DIAMOND_BLOCK.defaultBlockState());
        System.out.println("[roof] prepared three seams, noise, completed shrine and crossing");
    }

    private static final String[] BEFORE={"92c24215911aa32448b57b97da0e9e61643578f2e8fc5c4054d3b6ab1fb1b963","4f2b737fc8126022df45b466a272787dbb1e9e7c76681793ef19276bc5804078","b20d1fd603b955e262d37be42ff881ce668dd99126f2d0d82f9cb8477be3e242"};
    static void inspect(ServerLevel w,boolean resume){
        var home=home(w);
        check(w.getBlockState(home.above()).is(Blocks.EMERALD_BLOCK),"Keep the player's marker");
        check(w.getBlockState(TideArchive.seal(home)).getValue(TideArchive.ANSWERED),"Keep the solved seal");
        for(int i=0;i<3;i++)check(w.isEmptyBlock(TideArchive.door(home,i)),"Keep the opened stair");
        var cut=GlassCut.nearest(CanalSites.of(w),BlockPos.ZERO);
        check(!PortHistory.predatesSite(w,cut) && w.getBlockState(cut.above(36)).is(Blocks.DIAMOND_BLOCK),
                "Keep the existing crossing chartable and preserve its marker");
        for(int k=0;k<3;k++){
            var c=edge(w,k);
            var plan=PortHistory.plan(w,c);
            check(plan==CanalPlan.market(k) && BEFORE[k].equals(fingerprint(plan)),"Preserve stepped town "+k);
            var next=CanalSites.of(w).jobs(w,c)[k];
            check(next!=null && !next.equals(c) && PortHistory.plan(w,next).regional(),"Survey skips the previous roof");
            verify(w,c,plan);
        }
        var c=untouched(w);
        var plan=PortHistory.plan(w,c);
        check(plan==CanalPlan.get(CanalSites.variant(w.getSeed(),c)),"Only raw terrain before upgrade");
        verify(w,c,plan);
        System.out.println("[roof] three old roofs, new relief, open stair and both edits survived. Resume "+resume);
    }
    private static void verify(ServerLevel w,BlockPos c,CanalPlan plan){
        int count=0;
        for(int x=-20;x<=20;x++)for(int z=-49;z<=-9;z++){
            var col=plan.column(x,z);
            if(col==null)continue;
            for(var e:col.entrySet()){
                var p=c.offset(x,e.getKey(),z);
                var state=w.getBlockState(p);
                if(!state.is(e.getValue().getBlock()))throw new AssertionError("Seam "+p+" expected "+e.getValue()+" got "+state);
                count++;
            }
        }
        System.out.println("[roof] "+count+" cells at "+c);
    }
}
