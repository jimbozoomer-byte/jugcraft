package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import static io.github.jimbozoomer.jugcraft.space.FieldPlates.*;
import static io.github.jimbozoomer.jugcraft.space.LunarMaterials.*;
import static net.minecraft.world.level.block.Blocks.AIR;

/** Independent, single-chunk field stops. No surface retrofit, link
 * across a chunk edge, remote terrain lookup or activation sequence. */
public final class SurveyField implements Feature {
    static final MapCodec<SurveyField> CODEC=MapCodec.unit(new SurveyField());
    @Override public MapCodec<SurveyField> codec(){return CODEC;}
    record Mark(BlockPos center,int kind){}
    private static final int SPAN=12;
    private static boolean near(BlockPos p,BlockPos q,int r){
        return Math.abs(p.getX()-q.getX())<=r && Math.abs(p.getZ()-q.getZ())<=r;
    }
    static Mark mark(long seed,LunarDistricts towns,int i,int j){
        var rng=RandomSource.create(seed ^ i*341873128712L ^ j*132897987541L ^ 0x715C0FEEL);
        int start=rng.nextInt(SPAN*SPAN);
        // 37 visits each slot once before repeating. Avoid both district
        // skirts and the listening courts, including across sector edges.
        for(int n=0;n<SPAN*SPAN;n++){
            int index=(start+37*n)%(SPAN*SPAN);
            int x=i*SPAN+index%SPAN,z=j*SPAN+index/SPAN;
            var p=new BlockPos(x*16+8,0,z*16+8);
            if(towns.enabled() && near(p,towns.nearby(seed,p).center(),48))continue;
            if(near(p,ChoirField.local(seed,p),20) || WildGrove.candidate(seed,x,z,towns)!=null)continue;
            return new Mark(p,Math.floorMod(i+2*j,3));
        }
        return null;
    }
    static List<Mark> nearest(ServerLevel w,BlockPos here,int index){
        int cx=Math.floorDiv(here.getX(),16*SPAN),cz=Math.floorDiv(here.getZ(),16*SPAN);
        var marks=new ArrayList<Mark>();
        var towns=LunarDistricts.of(w);
        for(int i=cx-3;i<=cx+3;i++)for(int j=cz-3;j<=cz+3;j++){
            var m=mark(w.getSeed(),towns,i,j);
            if(m!=null)marks.add(m);
        }
        marks.sort(Comparator.comparingDouble(m->m.center.distSqr(here)));
        var out=new ArrayList<Mark>();
        for(int k=0;k<3;k++){
            int kind=k;
            marks.stream().filter(m->m.kind==kind).skip(index).findFirst().ifPresent(out::add);
        }
        return out;
    }
    @Override public boolean place(WorldGenLevel w,ChunkGenerator generator,RandomSource random,BlockPos origin){
        if(!w.getLevel().dimension().equals(Spaceflight.MOON))return false;
        var m=mark(w.getSeed(),LunarDistricts.of(w.getLevel()),Math.floorDiv(origin.getX(),16*SPAN),
                Math.floorDiv(origin.getZ(),16*SPAN));
        if(m==null || !ChunkPos.containing(m.center).equals(ChunkPos.containing(origin)))return false;
        // Meet the ground at the walk-in end. On a slope this keeps
        // the doorway accessible even when the back needs a foundation.
        int approachX=m.kind==2?-3:0;
        var p=m.center.atY(w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,m.center.getX()+approachX,m.center.getZ()+7)-1);
        return placeAt(w,p,m.kind,Heightmap.Types.WORLD_SURFACE_WG);
    }
    static boolean placeAt(LevelAccessor w,BlockPos p,int kind,Heightmap.Types surface){
        if(p.getY()<w.getMinY()+11 || p.getY()>w.getMaxY()-16)return false;
        var plan=new Plan();
        switch(kind){
            case 0 -> plan.observatory();
            case 1 -> plan.camp();
            case 2 -> plan.nursery();
            default -> throw new IllegalArgumentException();
        }
        // Fit foundations to each column. Inspect the whole volume before
        // writing even one block. A blocked approach leaves the site alone.
        Map<BlockPos,BlockState> edits=new LinkedHashMap<>();
        for(var foot:plan.footprint){
            var q=p.offset(foot);
            int h=w.getHeight(surface,q.getX(),q.getZ())-q.getY()-1;
            if(Math.abs(h)>4 || !ChoirField.natural(w.getBlockState(q.above(h))))return false;
            for(int y=Math.min(-8,h);y<=Math.max(10,h);y++){
                var at=q.above(y);
                if(!w.isEmptyBlock(at) && !ChoirField.natural(w.getBlockState(at)))return false;
                if(y>=Math.min(h,0))edits.put(at,(y>0?AIR:y==0?Spaceflight.DUST:Spaceflight.ROCK).defaultBlockState());
            }
        }
        // Blend a narrow apron into native slopes. A rim column can
        // rise or fall one block per step. Stay in this chunk and leave
        // ores, neighboring features and any other occupied rim alone.
        Map<BlockPos,Integer> rim=new HashMap<>();
        for(var foot:plan.footprint)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            var offset=foot.offset(x,0,z);
            if(plan.footprint.contains(offset) || !ChunkPos.containing(p).equals(ChunkPos.containing(p.offset(offset))))continue;
            rim.merge(offset,Math.max(Math.abs(x),Math.abs(z)),Math::min);
        }
        for(var e:rim.entrySet()){
            var q=p.offset(e.getKey());
            int h=w.getHeight(surface,q.getX(),q.getZ())-q.getY()-1;
            int target=Math.clamp(h,-e.getValue(),e.getValue());
            if(h==target || Math.abs(h)>5)continue;
            boolean clean=true;
            for(int y=Math.min(h,target);y<=Math.max(h,target);y++){
                var b=w.getBlockState(q.above(y));
                if(y<=h ? !b.is(Spaceflight.DUST) && !b.is(Spaceflight.ROCK) : !b.isAir()){clean=false;break;}
            }
            if(!clean)continue;
            for(int y=Math.min(h,target);y<=Math.max(h,target);y++)
                edits.put(q.above(y),(y>target?AIR:y==target?Spaceflight.DUST:Spaceflight.ROCK).defaultBlockState());
        }
        plan.blocks.forEach((offset,state)->edits.put(p.offset(offset),state));
        edits.forEach((q,state)->{
            if(w.getBlockState(q)!=state)w.setBlock(q,state,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
        });
        return true;
    }

    private static final class Plan {
        final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        final Set<BlockPos> footprint=new LinkedHashSet<>();
        void put(int x,int y,int z,BlockState s){
            if(Math.abs(x)>7 || Math.abs(z)>7 || y< -8 || y>10)throw new IllegalArgumentException("Survey footprint");
            footprint.add(new BlockPos(x,0,z));
            blocks.put(new BlockPos(x,y,z),s);
        }
        void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
        void fill(int x,int y,int z,int u,int v,int t,Block b){
            for(int i=x;i<=u;i++)for(int j=y;j<=v;j++)for(int k=z;k<=t;k++)put(i,j,k,b);
        }
        void stair(int x,int y,int z,Block b,Direction dir){
            put(x,y,z,b.defaultBlockState().setValue(StairBlock.FACING,dir));
        }
        void camera(int x,int y,int z,int k){
            put(x,y,z,CAMERAS[k].defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
        }
        void observatory(){
            // The dome opens along the meridian. Two curved shoulders of
            // oxidized metal fall away from the slit above the instrument.
            for(int x=-5;x<=5;x++)for(int z=-6;z<=4;z++){
                int r=x*x+(z+1)*(z+1);
                if(r>26)continue;
                put(x,0,z,r>=17?BRICK:CUT);
                if(r<=9)put(x,1,z,GuildDecor.CHALK);
                if(r>=17){
                    put(x,1,z,GuildDecor.CHALK);
                    if(z<=1 || Math.abs(x)>1){
                        put(x,2,z,BRASS);
                        put(x,3,z,(x+z)%3==0?TEAL:GuildDecor.CHALK);
                    }
                }
                if(Math.abs(x)<=1)continue;
                int h=r>=17?4:r>=10?5:r>=6?6:7;
                put(x,h,z,Math.abs(x)==2?BRASS:PATINA);
                if(r<17)put(x,h-1,z,PATINA);
            }
            for(int x=-1;x<=1;x++){
                fill(x,1,2,x,3,5,AIR);
                stair(x,1,2,CHALK_STAIRS,Direction.NORTH);
                put(x,0,5,CUT);
                put(x,0,6,BRICK);
                put(x,0,7,Spaceflight.DUST);
            }
            for(int x:new int[]{-3,3}){
                put(x,2,2,BLUE_LAMP);
                put(x,4,2,BRASS);
                put(x,1,4,BRICK);
                put(x,2,4,LAMP);
            }
            put(0,1,-1,MOSAIC);
            camera(0,2,-1,0);
            // An exterior gallery and a low darkroom share one wall.
            fill(4,0,-3,7,0,2,LunarTimber.WILLOW.planks);
            fill(7,1,-3,7,3,0,BRICK);
            fill(5,1,-3,6,3,-3,BRICK);
            fill(5,4,-3,7,4,1,TILE_SLAB);
            put(7,2,-1,AMBER);
            put(6,1,-2,LunarTimber.WILLOW.shelf);
            put(6,2,-2,LAMP);
            put(6,1,-1,LunarTimber.WILLOW.mapTable);
            put(5,2,-2,PRINTS[0].defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
            // A contact sheet faces the visitor across the instrument.
            put(0,3,-5,PRINTS[0].defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
            put(7,1,1,LunarTimber.WILLOW.log);
            put(7,2,1,LunarTimber.WILLOW.log);
            put(7,3,1,LunarTimber.WILLOW.log);
        }
        void camp(){
            // A slide through grey dust has torn a white survey cabin
            // lengthwise. Walk into the split from either end. The orange
            // pressure band continues on a piece thrown clear to the east.
            for(int z=-6;z<=6;z++)for(int x=-4;x<=4;x++){
                if(Math.abs(x+z/4)>3)continue;
                put(x,0,z,Math.abs(x+z/4)==3?Spaceflight.ROCK:CUT);
            }
            for(int z=-5;z<=2;z++){
                boolean band=z==-3 || z==1;
                Block skin=band?OCHRE:GuildDecor.CHALK;
                fill(-3,0,z,0,0,z,BRICK);
                put(-4,1,z,skin);
                put(-4,2,z,band?OCHRE:TEAL);
                put(-4,3,z,skin);
                put(-3,4,z,skin);
                put(-2,4,z,skin);
                if(z<=-2 || z==2)put(-1,4,z,skin);
                stair(-4,0,z,CHALK_STAIRS,Direction.EAST);
                if(z<=-3){
                    put(0,3,z,skin);
                    put(1,2,z,band?OCHRE:AMBER);
                    put(1,1,z,skin);
                }
            }
            fill(-3,1,-5,0,3,-5,BRASS);
            fill(-2,2,-5,-1,2,-5,TEAL);
            fill(-3,1,-4,-3,1,-2,LunarTimber.SPIRE.slab);
            put(-3,1,1,LunarTimber.SPIRE.shelf);
            put(-3,2,1,LAMP);
            put(-3,1,0,LunarTimber.SPIRE.workbench);
            put(-2,2,-4,PRINTS[1].defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
            for(int x=-1;x<=1;x++)put(x,0,7,Spaceflight.DUST);
            put(-1,1,-4,BLUE_LAMP);
            camera(-1,1,-1,1);
            for(int z=0;z<4;z++){
                put(4,1,z,z==1?OCHRE:GuildDecor.CHALK);
                put(5,1,z,CHALK_SLAB);
                if(z<3)put(4,2,z,z==1?OCHRE:TEAL);
            }
            put(2,1,5,BRICK_SLAB);
            put(-4,1,5,CHALK_SLAB);
            put(5,1,-3,BRASS);
            put(3,1,-5,BLUE_LAMP);
            // Signal mast and a ragged line of drifts on the impact side.
            fill(-6,1,-3,-6,5,-3,CHAIN);
            put(-6,6,-3,LunarChoir.LIGHT);
            put(-6,0,-3,BRASS);
            for(int z=-5;z<=0;z++)put(-5,1,z,z%3==0?Spaceflight.ROCK:Spaceflight.DUST);
        }
        void nursery(){
            // Walk down an exposed fault into an old glass lava tube.
            // Native leaves support wild roosts. Open skylights light a
            // crooked seam of green glass left on the floor of the tube.
            for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
                int r=x*x+z*z;
                if(r>29)continue;
                int roof=r<10?-1:r<21?-2:-3;
                int seam=(int)Math.round(1.4*Math.sin(z*.83));
                boolean glass=Math.abs(x-seam)<=1;
                put(x,-7,z,glass?TEAL:r>17?LunarGrove.MOSS:Spaceflight.ROCK);
                put(x,-8,z,glass && z%3==0?LunarChoir.LIGHT:BRICK);
                fill(x,-6,z,x,roof,z,AIR);
                if(r<9 && Math.abs(x-seam)<=1){
                    put(x,0,z,AIR);
                    if(z%2==0)put(x,0,z,CLEAR);
                }else put(x,roof+1,z,Math.floorMod(x*3+z,7)==0?AMBER:Spaceflight.ROCK);
                if(r>19 && (x*3-z)%5==0)put(x,-6,z,TEAL);
            }
            for(int i=0;i<7;i++){
                int z=6-i;
                for(int x=-4;x<=-3;x++){
                    fill(x,-i,z,x,2,z,AIR);
                    stair(x,-i,z,TILE_STAIRS,Direction.SOUTH);
                    put(x,-i-1,z,CUT);
                }
                if(i%2==0)put(-5,1-i,z,LunarChoir.LIGHT);
            }
            fill(-4,-6,-1,-3,-3,-1,AIR);
            for(int[] q:new int[][]{{-2,-4},{3,-2},{2,3},{4,0}}){
                int x=q[0],z=q[1];
                put(x,-6,z,LunarTimber.WILLOW.log);
                put(x,-5,z,LunarTimber.WILLOW.leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
                put(x,-4,z,ROOST.defaultBlockState().setValue(SILK,2));
            }
            camera(0,-6,-3,2);
            put(-3,0,7,Spaceflight.DUST);
            put(-4,1,7,CUT);
            put(-4,2,7,BLUE_LAMP);
            put(-2,1,6,TEAL);
            put(-2,2,6,TEAL);
            put(-2,3,6,LunarChoir.LIGHT);
        }
    }
}
