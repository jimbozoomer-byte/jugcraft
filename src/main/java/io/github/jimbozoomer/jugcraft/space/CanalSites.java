package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Per-save placement for the cities of the former seabed. The survey and generation
 * use the same candidate search. Even the closest possible pair has separate skirts. */
public record CanalSites(int schema,boolean enabled,int spacing) implements Feature {
    static final MapCodec<CanalSites> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.intRange(1,1).fieldOf("schema").forGetter(CanalSites::schema),
        Codec.BOOL.fieldOf("enabled").forGetter(CanalSites::enabled),
        Codec.intRange(12,64).fieldOf("spacing").forGetter(CanalSites::spacing)
    ).apply(i,CanalSites::new));
    @Override public MapCodec<CanalSites> codec(){return CODEC;}

    static final int STREET=80;
    static CanalSites of(ServerLevel w){
        var feature=w.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(Jugcraft.id("canal_sites"));
        return feature instanceof CanalSites grid ? grid : new CanalSites(1,false,24);
    }
    BlockPos center(long seed,int i,int j){
        int step=16*spacing;
        var rng=RandomSource.create(seed ^ (i*341873128712L+j*132897987541L) ^ 0x43616e616cL);
        int drift=Math.max(0,(step-208)/2);
        // The first expedition can find a port on foot. Keep the arrival column clear.
        if(i==0 && j==0)return new BlockPos(104+rng.nextInt(15),STREET,36+rng.nextInt(24));
        return new BlockPos(i*step+110+rng.nextInt(2*drift+1)-drift,STREET,
                j*step+48+rng.nextInt(2*drift+1)-drift);
    }
    BlockPos nearest(long seed,BlockPos at){
        int step=16*spacing;
        int x=Math.floorDiv(at.getX()-110+step/2,step),z=Math.floorDiv(at.getZ()-48+step/2,step);
        BlockPos best=null;
        double distance=Double.POSITIVE_INFINITY;
        for(int i=x-2;i<=x+2;i++)for(int j=z-2;j<=z+2;j++){
            var p=center(seed,i,j);
            double d=p.distSqr(at);
            if(d<distance){best=p;distance=d;}
        }
        return best;
    }
    /** Nearest modern plaza of each kind. Read the generation plan only.
     * Even a long search through an upgraded save must never load terrain. */
    BlockPos[] jobs(ServerLevel w,BlockPos at){
        var best=new BlockPos[3];
        if(!enabled)return best;
        int step=16*spacing;
        int x=Math.floorDiv(at.getX()-110+step/2,step),z=Math.floorDiv(at.getZ()-48+step/2,step);
        double[] distance={Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY};
        var here=at.atY(STREET);
        for(int ring=0;ring<=16;ring++){
            for(int i=-ring;i<=ring;i++)for(int j=-ring;j<=ring;j++){
                if(Math.max(Math.abs(i),Math.abs(j))!=ring)continue;
                var c=center(w.getSeed(),x+i,z+j);
                int k=variant(w.getSeed(),c);
                double d=c.distSqr(here);
                if(d>=distance[k] || !w.getWorldBorder().isWithinBounds(c) || !PortHistory.plan(w,c).regional())continue;
                best[k]=c;
                distance[k]=d;
            }
            // Each town stays inside its grid cell. The next unsearched
            // cell is at least this far away, even along the closest edge.
            double limit=(double)ring*step*ring*step;
            if(distance[0]<=limit && distance[1]<=limit && distance[2]<=limit)break;
        }
        return best;
    }

    static int variant(long seed,BlockPos center){
        return RandomSource.create(seed^center.asLong()).nextInt(3);
    }
    static boolean natural(BlockState state){
        return state.isAir() || state.is(OCHRE) || state.is(SCARP) || state.is(SHALE) || state.is(CHALK);
    }
    @Override public boolean place(WorldGenLevel w,ChunkGenerator generator,RandomSource random,BlockPos origin){
        if(!enabled || !w.getLevel().dimension().equals(Spaceflight.MARS))return false;
        var chunk=ChunkPos.containing(origin);
        var middle=origin.offset(8,0,8);
        var zero=ZeroSites.nearest(this,middle);
        boolean depot=ZeroSites.overlaps(zero,middle) && !PortHistory.predatesSite(w.getLevel(),zero)
                && build(w,chunk,zero,ZeroDepot.plan());
        var cut=GlassCut.nearest(this,middle);
        boolean crossing=GlassCut.overlaps(cut,middle) && !PortHistory.predatesSite(w.getLevel(),cut)
                && build(w,chunk,cut,CutPlan.get());
        var at=nearest(w.getSeed(),middle);
        if(Math.abs(middle.getX()-at.getX())>88 || Math.abs(middle.getZ()-at.getZ())>76)return depot || crossing;
        return build(w,chunk,at,PortHistory.plan(w.getLevel(),at)) || depot || crossing;
    }

    private static boolean build(WorldGenLevel w,ChunkPos chunk,BlockPos at,SurveyPlan plan){
        var pos=new BlockPos.MutableBlockPos();
        boolean[] changed={false};
        TownBuilder.eachColumn(chunk,at,(wx,wz,x,z)->{
            double weight=plan.weight(x,z);
            if(weight<=0)return;
            int top=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,wx,wz)-1;
            if(top<6 || top>=w.getMaxY()-1)return;
            int grade=top+(int)Math.round((at.getY()-top)*weight);
            var column=plan.column(x,z);
            int low=Math.min(top,grade+(column==null ? 0 : Math.min(0,column.firstKey())));
            int high=Math.max(top,grade+(column==null ? 0 : column.lastKey()));
            // Never cut a player column, a fluid or another mod's structure into the terrace.
            for(int y=low;y<=high;y++)if(!natural(w.getBlockState(pos.set(wx,y,wz))))return;
            for(int y=low;y<=high;y++){
                BlockState state=column==null ? null : column.get(y-grade);
                if(state==null)state=(y>grade ? Blocks.AIR : y==grade ? OCHRE : SCARP).defaultBlockState();
                pos.set(wx,y,wz);
                if(!w.getBlockState(pos).equals(state))
                    changed[0]|=w.setBlock(pos,state,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return changed[0];
    }
}
