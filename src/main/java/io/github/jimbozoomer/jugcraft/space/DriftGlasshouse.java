package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.*;

/** A sawtooth glass shed on an outlying rock. The landing shelf faces the public quay. */
final class DriftGlasshouse {
    private DriftGlasshouse(){}
    static BlockPos berth(BlockPos center){return center.offset(51,4,-33);}
    static BlockPos brood(BlockPos center){return center.offset(54,4,-45);}
    static BlockState material(int x,int y,int z){
        int u=x-51,v=z+44,h=y-3;
        if(Math.abs(u)>16 || Math.abs(v)>16)return null;
        if(h<0){
            double rock=u*u/238.0+(v-1)*(v-1)/230.0+(h+2)*(h+2)/93.0;
            if(rock<1.0 && (v<8 || h>=-4))return ((u+v-h)%9==0?SEAM:BRECCIA).defaultBlockState();
            return null;
        }
        if(v>=6 && v<=14 && Math.abs(u)<=5){
            if(h==0)return (Math.abs(u)==5?HarborFittings.HAULER:DECK).defaultBlockState();
            if(h==1 && Math.abs(u)==5 && (v==8 || v==13))return BEACON.defaultBlockState();
        }
        // The old brine header stands outside the glazing. Ice shows through the gaps
        // in its two hoops, and its feed pipe crosses the west bank of beds.
        if(u>=-13 && u<=-9 && v>=-9 && v<=-5){
            int a=Math.abs(u+11),b=Math.abs(v+7);
            if(a+b<=3 && h<=6){
                if(h==0 || h==3 || h==6)return HarborFittings.CUTTER.defaultBlockState();
                if(h<3)return (a+b==3?SHINGLES:BRINE).defaultBlockState();
                return (a+b>=2?GlassCut.GLASS:BRINE).defaultBlockState();
            }
            if(u==-11 && v==-7 && h==7)return BEACON.defaultBlockState();
        }
        if(u>=-10 && u<=-5 && v==-6 && h==4)return HarborFittings.line(net.minecraft.core.Direction.Axis.X);
        // A low sorting apron along the outside east wall overlooks the gap.
        if(u>=9 && u<=11 && v>=-3 && v<=5){
            if(h==0)return DECK.defaultBlockState();
            if(u==11 && (v==-3 || v==5) && h==1)return HarborFittings.WINCH.defaultBlockState();
            if(u==11 && v> -3 && v<5 && h==1)return HarborFittings.line(net.minecraft.core.Direction.Axis.Z);
        }
        if(Math.abs(u)>8 || v< -10 || v>5)return null;
        boolean beds=(u==-5 || u==4) && v>=-8 && v<=3 && Math.floorMod(v,3)==1;
        if(h==0)return (beds?SEAM:Math.abs(u)<=1?DECK:BRECCIA).defaultBlockState();
        if(u==7 && v==-2 && h==1)return HarborFittings.COUNTER.defaultBlockState();
        if(beds && h==1)return MineralBeds.BED.defaultBlockState().setValue(MineralBeds.CROP,Math.floorMod((v+8)/3+(u>0?2:0),4));
        int roof=5+Math.min(3,(8-Math.abs(u))/2);
        boolean wall=Math.abs(u)==8 || v==-10 || v==5;
        boolean rib=v==-10 || v==-4 || v==2 || v==5;
        if(wall && h<roof){
            if(v==5 && Math.abs(u)<=2 && h<=4)return null;
            if(u==8 && v>=0 && v<=1 && h<=3)return null;
            if(h==1 || h==roof-1 || Math.abs(u)==8 && rib || v==-10 && u%4==0)return HarborFittings.HAULER.defaultBlockState();
            return GlassCut.GLASS.defaultBlockState();
        }
        if(h==roof){
            if(u>=3 && u<=6 && v>=-9 && v<=-7)return null;
            return (rib || u==0 ? HarborFittings.CUTTER : GlassCut.GLASS).defaultBlockState();
        }
        if(h==roof-1 && u==0 && (v==-7 || v==-1 || v==4))return BEACON.defaultBlockState();
        return null;
    }
}
