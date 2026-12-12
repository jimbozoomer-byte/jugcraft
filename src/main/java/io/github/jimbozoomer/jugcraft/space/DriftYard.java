package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.DriftBelt.*;
import static io.github.jimbozoomer.jugcraft.space.HarborFittings.*;

/** The shipwright's shaded counter, the broken cutter and a stranded ice tender.
 * The pilot can walk the haulage bridges or fly across open space to the tender. */
final class DriftYard {
    private DriftYard(){}

    static BlockState fitting(int x,int y,int z){
        int ax=Math.abs(x);
        // Cantilevered landing deck. Keep a clear five by five above the pilot's mark.
        if(z>=13 && z<=26 && ax<=6){
            if(y==0 && (ax==6 || z==25 || z==15 && ax>=3))return CUTTER.defaultBlockState();
            if(ax==5 && (z==16 || z==24) && y==1)return WINCH.defaultBlockState();
            if(ax==6 && z>=16 && z<=25 && y<0 && y==-(26-z)/3-1)return CUTTER.defaultBlockState();
        }
        if(z>=5 && z<=12 && ax>=5 && ax<=8){
            // Two offset half arches frame the entrance above the open dock.
            if((z==7 || z==11) && y==7-(ax-5))return CUTTER.defaultBlockState();
            if((z==7 || z==11) && ax==7 && y>=1 && y<=5)return CUTTER.defaultBlockState();
            if(z==9 && ax==7 && y==4)return BEACON.defaultBlockState();
        }

        if(z>=-11 && z<=-5 && ax<=4){
            if(z==-6 && y==1 && (x==-1 || x==1))return COUNTER.defaultBlockState();
            if(ax==4 && (z==-11 || z==-5)){
                if(y==1)return WINCH.defaultBlockState();
                if(y>=2 && y<=5)return line(Axis.Y);
                if(y==6)return CUTTER.defaultBlockState();
            }
            if(z==-5 && ax<=4 && y==5)return line(Axis.X);
            if(ax<=3 && y==(ax>=2?4:5) && z>=-10 && z<=-5)return SAIL.defaultBlockState();
            if(y==3 && ax==3 && z==-7)return BEACON.defaultBlockState();
        }
        // The growers sort roots on the basalt terrace. The grazers have
        // an open path from the troughs to the floor under the slings.
        if(x>=-15 && x<=-11 && z>=-9 && z<=2){
            if(y==1 && (x==-15 || z==-9 || z==2))return CUTTER.defaultBlockState();
            if(y==2 && x==-15 && z%3==0)return BEACON.defaultBlockState();
            if(y==1 && x==-12 && (z==-5 || z==-2))return COUNTER.defaultBlockState();
        }
        if((z==-8 || z==-1) && y==6 && x>=-14 && x<=-4)return line(Axis.X);
        if(x==-12 && z==-1 && y==5)return BEACON.defaultBlockState();
        if(ax>17 && ax<39 && z==6){
            if(ax%7==0 && (y==1 || y==2))return (y==1 ? CUTTER : WINCH).defaultBlockState();
            if(y==1 && ax%7!=0)return line(Axis.X);
        }

        int dx=x+43,dz=z-5;
        // Port ribs survive on the far side of a split keel; the near side
        // lies open to a walker who has come across the haulway from the quay.
        if(dx>=-10 && dx<=8 && dz<=-4 && dz>=-11){
            int breadth=dx<-6 ? dx+11 : dx>4 ? 10-dx : 5;
            int edge=-5-breadth;
            if(y==0 && dz>=edge)return (dz==edge ? CUTTER : DECK).defaultBlockState();
            if(dz==edge && y>=1 && y<=(dx<-5?3:2))return (y==2 ? CUTTER : DECK).defaultBlockState();
            if(dz==edge+1 && Math.floorMod(dx,4)==0 && y>=2 && y<=4)return SHINGLES.defaultBlockState();
            if(y==2 && dz==-5 && dx%5==0)return WINCH.defaultBlockState();
            if(y==1 && dz==-5 && dx>0 && dx<5)return HAULER.defaultBlockState();
        }
        if(x==-52 && z==4 && y>=1 && y<=5)return (y==5?BEACON:CUTTER).defaultBlockState();
        if(x>=-52 && x<=-47 && z==4 && y==5)return line(Axis.X);
        if(x==-47 && z==4 && y>=3 && y<5)return line(Axis.Y);
        return null;
    }

    static BlockState tender(BlockPos center,int x,int y,int z){
        int dx=x-18,dz=z-62;
        if(Math.abs(dx)>24 || Math.abs(dz)>15)return null;
        if(x==25 && y==8 && z==65)return HarborFittings.PLATE.defaultBlockState();
        // A level approach from the stern. The broken insulated hold occupies
        // the bow, leaving the berth and its approach clear from above.
        if(dx>=-5 && dx<=7 && Math.abs(dz)<=5){
            if(y==6)return ((Math.abs(dz)==5 || dx==-5) ? HAULER : DECK).defaultBlockState();
            if(y==5 && (Math.abs(dz)==5 || dx%4==0))return HAULER.defaultBlockState();
            if(y==7 && dx==-4 && Math.abs(dz)==5)return BEACON.defaultBlockState();
        }
        if(dx>=6 && dx<=18){
            int width=dx<=13?5:18-dx;
            if(Math.abs(dz)<=width){
                if(y==6)return (Math.abs(dz)==width ? HAULER : DECK).defaultBlockState();
                if(Math.abs(dz)==width && y>=7 && y<=9){
                    if(y==7)return HAULER.defaultBlockState();
                    if(y==8 && dx%4==1)return BRINE.defaultBlockState();
                    return DECK.defaultBlockState();
                }
                // The surviving pilot house tapers towards the bow. Three
                // blue windows sit under the overhang; the stern door is open.
                if(dx>=10 && dx<=15 && Math.abs(dz)<=3){
                    if(y==11 && (dx<=14 || Math.abs(dz)<=2))return DECK.defaultBlockState();
                    if(y==12 && dx>=11 && dx<=14 && Math.abs(dz)<=2)return HAULER.defaultBlockState();
                    if(y>=7 && y<=10 && (Math.abs(dz)==3 || dx==15 || (dx==10 && Math.abs(dz)>=2))){
                        if(y==10 && (dx==15 && Math.abs(dz)<3 || Math.abs(dz)==3 && dx>=11 && dx<=13))
                            return BRINE.defaultBlockState();
                        return (y==8 ? HAULER : DECK).defaultBlockState();
                    }
                    if(y==7 && dx==14 && dz==0)return COUNTER.defaultBlockState();
                }
                if(y==7 && (dx==7 && dz==3 || dx>=12 && dz>=1))return HAULER.defaultBlockState();
                if(y==7 && dx==10 && dz==-3)return WINCH.defaultBlockState();
                if(y==10 && (dx==12 || dx==14))return line(Axis.Z);
            }
        }
        double u=dx/16.0,v=(y+1)/7.0,w=dz/11.0;
        int bands=Math.floorMod(dx+dz/2+2*y,13);
        double ripple=.06*Math.sin((center.getX()+x+2*z)*.65);
        if(u*u+v*v+w*w<.98+ripple && y<6)
            return (bands<2 ? BRINE : bands<5 ? SEAM : BRECCIA).defaultBlockState();
        return null;
    }
}
