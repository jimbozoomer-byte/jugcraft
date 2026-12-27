package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.*;

/** A landing quay cut into a hollow asteroid, with an ice mine and a broken haulage pier. */
public final class DriftHarbor implements Feature {
    static final MapCodec<DriftHarbor> CODEC=MapCodec.unit(new DriftHarbor());
    @Override public MapCodec<DriftHarbor> codec(){return CODEC;}
    private static final int STEP=192;

    static BlockPos center(long seed,BlockPos at) {
        int i=Math.floorDiv(at.getX()+STEP/2,STEP),j=Math.floorDiv(at.getZ()+STEP/2,STEP);
        var rng=RandomSource.create(seed^341873128712L*i^132897987541L*j^0x4452494654L);
        return new BlockPos(i*STEP+rng.nextInt(17)-8,86+rng.nextInt(19),j*STEP+rng.nextInt(17)-8);
    }
    static BlockPos berth(long seed,BlockPos at){return center(seed,at).offset(0,1,22);}

    static BlockPos tenderBerth(BlockPos c){return c.offset(18,7,62);}
    static BlockPos buildersPlate(BlockPos c){return c.offset(25,8,65);}

    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin) {
        if(!world.getLevel().dimension().equals(Spaceflight.BELT))return false;
        var middle=origin.offset(8,0,8);
        var center=center(world.getSeed(),middle);
        if(Math.abs(center.getX()-middle.getX())>78 || Math.abs(center.getZ()-middle.getZ())>85)return false;
        var p=new BlockPos.MutableBlockPos();
        boolean[] placed={false};
        TownBuilder.eachColumn(ChunkPos.containing(origin),center,(wx,wz,x,z)->{
            if(Math.abs(x)>67 || z< -60 || z>75 || (z>32 && (x<0 || x>43)))return;
            for(int y=-20;y<=17;y++){
                var state=material(center,x,y,z);
                if(state==null)continue;
                p.set(wx,center.getY()+y,wz);
                if(world.isEmptyBlock(p))placed[0]|=world.setBlock(p,state,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return placed[0];
    }
    private static double sq(double v){return v*v;}
    private static int grain(BlockPos c,int x,int y,int z){
        int v=(x+c.getX())*73856093 ^ (y+c.getY())*19349663 ^ (z+c.getZ())*83492791;
        return v^(v>>>15);
    }
    static BlockState material(BlockPos c,int x,int y,int z) {
        int ax=Math.abs(x);
        if(z< -29)return DriftGlasshouse.material(x,y,z);
        if(z>32)return DriftYard.tender(c,x,y,z);
        var fitting=DriftYard.fitting(x,y,z);
        if(fitting!=null)return fitting;
        // Outside the open doors the quay spreads into a pad wide enough
        // to disembark on either side of the lander.
        if(z>=7 && z<=26 && ax<=6){
            if(y==0)return DECK.defaultBlockState();
            if(y==-1 && (ax==6 || z==26 || z%5==0))return SHINGLES.defaultBlockState();
            if(ax==6 && (z==25 || z==16 || z==9) && y>=1 && y<=2)
                return (y==2 ? BEACON : SHINGLES).defaultBlockState();
        }
        // A horizontal haulway offers an on-foot route to both neighbors.
        if(Math.abs(x)>=10 && Math.abs(x)<=43 && z>=3 && z<=5 && y==0)return DECK.defaultBlockState();
        if(ax>=17 && ax<=39 && ax%6==0 && z==3 && y==-1)return BEACON.defaultBlockState();
        double main=sq(x/24.0)+sq((y+3)/15.0)+sq((z+2)/22.0);
        double ice=sq((x-43)/15.0)+sq((y+3)/11.0)+sq((z-6)/14.0);
        double wreck=sq((x+43)/13.0)+sq((y+5)/10.0)+sq((z-5)/12.0);
        // The west wall follows a cleft in the rock. The broad mouth and two
        // roof slots give workers sight of the dock and the stars beyond it.
        int west=14+(z+12)/6;
        int east=11+(z>0 ? z/3 : 0);
        boolean gallery=x>=-west && x<=east && z>=-13 && z<=13 && y>=1 && y<=10-ax/5;
        boolean mouth=(ax<=6+(z>=14?1:0) && z>=8 || (z>=2 && z<=6 && ax>=10)) && y>=1 && y<=6;
        int tint=grain(c,x>>1,y>>1,z>>1);
        double edge=.98+(tint&15)*.005;
        if(main<edge){
            boolean skylight=(sq((x+4)/2.6)+sq((z+2)/7.0)<edge
                    || sq((x-3)/1.9)+sq((z-1)/3.6)<edge) && y>=7;
            if(skylight)return null;
            if(gallery){
                // The open growing racks hang from an ice-fed beam;
                // one can pass down either side and see their undersides.
                if((x==-8 || x==8) && z>=-10 && z<=0){
                    if(y==4)return (z%4==0 ? BRINE : SEAM).defaultBlockState();
                    if(y==3 && (z+10)%2==0)return GARDEN.defaultBlockState()
                            .setValue(RootSling.LENGTH,Math.floorMod(z/2+(x>0?2:0),4));
                    if(y<4 && (z==-10 || z==0))return SHINGLES.defaultBlockState();
                }

                if(ax==11 && z%6==0 && y==4)return BEACON.defaultBlockState();
                if(ax==5 && (z==0 || z==-8) && y>=6)return (y==6 ? BEACON : DECK).defaultBlockState();
                return null;
            }
            if(mouth)return null;
            if(y==0 && ((x>=-west && x<=east && z>=-13 && z<=13) || z>=2 && z<=6)){
                if(z==4 || ax<=3 || ax==5 && z==-4)return DECK.defaultBlockState();
                if(x<=-7)return (z%4==0 ? HarborFittings.CUTTER : BRECCIA).defaultBlockState();
                if(x>=7)return (x==9 || z%5==0 ? HarborFittings.HAULER : SEAM).defaultBlockState();
                return (ax==5 && z%3==0 ? SHINGLES : DECK).defaultBlockState();
            }
            return ((tint&63)==2 ? SEAM : BRECCIA).defaultBlockState();
        }
        if(ice<edge){
            int dx=x-43,dz=z-6;
            boolean tunnel=y>0 && y<=5 && ((x<44 && Math.abs(z-4)<=2) || sq(dx/9.0)+sq(dz/8.0)<1);
            if(tunnel)return null;
            boolean chimney=sq((dx-2)/3.0)+sq(dz/3.0)<1 && y>=4;
            if(chimney)return null;
            boolean vein=Math.abs(dx+2*y-dz/3-4)<=1
                    || sq((dx-5)/4.0)+sq((y+3)/3.0)+sq((dz+2)/5.0)<edge;
            return (vein ? BRINE : (tint&3)==0 ? SEAM : BRECCIA).defaultBlockState();
        }
        int dx=x+43,dz=z-5;
        if(x==-47 && y==1 && z==3)return LOCKER.defaultBlockState();
        if(Math.abs(dx)<=8 && Math.abs(dz)<=5){
            if(y==0)return DECK.defaultBlockState();
            if(y==1 && dx>=2 && dx<=5 && dz>=1 && dz<=3)
                return (dx==4 ? HarborFittings.WINCH : HarborFittings.CUTTER).defaultBlockState();
        }
        if(wreck<edge && y<=0)return ((tint&7)==1 ? SEAM : BRECCIA).defaultBlockState();
        // Unworked smaller bodies break up the silhouette behind the harbor.
        if(sq((x-19)/6.0)+sq((y-9)/5.0)+sq((z+22)/6.0)<edge ||
                sq((x+27)/5.0)+sq((y+12)/4.0)+sq((z-24)/7.0)<edge)
            return ((tint&7)==2 ? SEAM : BRECCIA).defaultBlockState();
        return null;
    }
}
