package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import static io.github.jimbozoomer.jugcraft.space.RedArchive.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.GlassCut.*;

/** Cross section of a fossil shell below the kiln. The approach spirals
 * under the old shore. The three lobes are numbered in the stone itself. */
final class SoundingHall {
    private final SurveyPlan p;
    private static final Block AIR=Blocks.AIR;
    SoundingHall(SurveyPlan plan){
        p=plan;
        carve();
        pools();
        organ();
        approach();
    }
    private void put(int x,int y,int z,Block b){p.put(x+30,y-18,z,b);}
    private void fill(int x,int y,int z,int u,int v,int w,Block b){p.fill(x+30,y-18,z,u+30,v-18,w,b);}

    // Share the carved outline with the encounter. In particular the exit
    // passage curls around the southeast pool, well inside the bounding box.
    static double shore(int x,int z){
        int a=Math.abs(x),b=Math.abs(z);
        return Math.max(9.3-Math.hypot(a,b),4.55-Math.hypot(Math.max(a,b)-9,Math.min(a,b)));
    }
    static int ceiling(int x,int z,double edge){
        double arc=Math.max(0,1-(x*x+z*z)/108.);
        return (int)Math.floor(4+Math.min(3,Math.max(0,edge))+6*Math.sqrt(arc));
    }

    private void carve(){
        // A high circular nave with smaller intersecting domes. A cream
        // band follows the old waterline through all four chambers.
        for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++){
            double r=Math.hypot(x,z);
            double edge=shore(x,z);
            if(edge< -1.55)continue;
            int cap=ceiling(x,z,edge);
            if(edge<0){
                for(int y=-1;y<=14;y++)
                    put(x,y,z,y==1 ? CREST : y==2 ? ((x+z)%5==0 ? SHELL : PEARL) : y==6 ? BRICK : INK);
                continue;
            }
            fill(x,0,z,x,cap,z,AIR);
            fill(x,cap+1,z,x,14,z,INK);
            if(Math.abs(x)==Math.abs(z) || x*z==0)put(x,cap+1,z,PEARL);
            put(x,-1,z,Math.abs(r-6)<.5 ? CREST : r<3 ? (r<1 ? SHELL : PEARL) : PAVER);
            if(x*z==0 && r>=3)put(x,-1,z,r%3==0 ? LAMP : WAVE);
            if(Math.abs(r-3.5)<.55)put(x,-1,z,x*z==0 ? LAMP : KILN);
        }
        // Leaning ribs spring from the four piers. Hung strips of dyed
        // sailcloth end in split tails a few blocks above the players.
        for(int sx:new int[]{-1,1})for(int sz:new int[]{-1,1}){
            for(int i=0;i<=6;i++){
                int x=sx*(7-i),z=sz*(7-i);
                int y=switch(i){case 0->0;case 1->5;case 2->8;case 3->10;case 4->11;default->12;};
                fill(x,y,z,x,Math.min(y+(i==0 ? 6 : 2),13),z,i==1 ? SHELL : PEARL);
                if(i<6){
                    put(x-sx,i==0 ? 5 : Math.min(y+2,13),z,RIB);
                    put(x,i==0 ? 5 : Math.min(y+2,13),z-sz,RIB);
                }
                if(i==1 || i==4)put(x,y,z,LAMP);
            }
            put(sx*7,1,sz*7,CREST);
            put(sx*6,0,sz*6,LAMP);
            for(int k=0;k<=2;k++){
                int x=sx*(4+k),z=sz*5,low=k==1 ? 4 : 3;
                fill(x,low,z,x,8,z,STRIPE);
                put(x,low,z,KILN);
                put(x,6,z,k==1 ? SUN : INDIGO);
                put(x,9,z,RIB);
            }
        }
        for(int y=9;y<=13;y++)put(0,y,0,y==9 ? LAMP : RIB);
        for(var side:Direction.Plane.HORIZONTAL){
            int x=side.getStepX(),z=side.getStepZ();
            put(x,10,z,FAN);
            put(2*x,11,2*z,LAMP);
            put(3*x,11,3*z,FAN);
        }
    }

    private void pools(){
        var h=hall(BlockPos.ZERO);
        for(int i=0;i<3;i++){
            var bank=BANK[i];
            var side=bank.getClockWise();
            for(var q:bed(h,i)){
                p.put(q.getX(),q.getY()-1,q.getZ(),INK);
                p.put(q.getX(),q.getY(),q.getZ(),water(START[i]));
            }
            for(int u:new int[]{-2,2})for(int v:new int[]{-2,2}){
                var q=h.relative(bank,9).offset(u,-1,v);
                p.put(q.getX(),q.getY()-1,q.getZ(),INK);
                p.put(q.getX(),q.getY(),q.getZ(),HALF);
            }
            var v=valve(h,i);
            p.put(v.getX(),v.getY(),v.getZ(),VALVE);
            p.put(v.getX(),v.getY()-1,v.getZ(),GAUGES[i]);
            for(int u=-2;u<=2;u++){
                var q=h.relative(bank,13).relative(side,u);
                for(int y=0;y<=4;y++)p.put(q.getX(),q.getY()+y,q.getZ(),y==4 ? RIB : INK);
                p.put(q.getX(),q.getY()+1,q.getZ(),CREST);
                if(Math.abs(u)==2)p.put(q.getX(),q.getY()+3,q.getZ(),LAMP);
                if(u==0)p.put(q.getX(),q.getY()+2,q.getZ(),GAUGES[i]);
            }
            // A scale the player can count even with particles disabled.
            for(int j=0;j<3;j++){
                var q=h.relative(bank,12).relative(side,3);
                p.put(q.getX(),q.getY()+j,q.getZ(),j<=i ? LAMP : INK);
            }
        }
    }

    private void organ(){
        // A curled golden nautilus above the broadcast horn. Dark blue
        // negative space separates the whorls. The outer lip becomes a wave.
        String[] fossil={"...gggg....","..gssssg...","..s...ssg..",".gs.gg.ss..",".gs.gs.ss..",
                ".gs...ssg..","..gssssg..g","...ggg...sg",".....sssss."};
        for(int x=-5;x<=5;x++)for(int y=0;y<12;y++){
            char ink=y>=2 && y<=10 ? fossil[10-y].charAt(x+5) : '.';
            put(x,y,-12,ink=='g' ? KILN : ink=='s' ? PEARL : INK);
            if(ink!='.')put(x,y,-11,ink=='g' ? ((x+y)%4==0 ? LAMP : KILN) : PEARL);
        }
        // Recess the ceiling above the shell and taper the organ pipes.
        for(int x=-5;x<=5;x++)for(int z=-10;z<=-5;z++){
            fill(x,2,z,x,11,z,AIR);
            put(x,12,z,INK);
        }
        for(int x=-5;x<=5;x++)for(int y=2;y<=11;y++)
            if(y==11 || fossil[10-y].charAt(x+5)=='.')put(x,y,-11,AIR);
        for(int side:new int[]{-1,1})for(int i=0;i<3;i++){
            int x=side*(3+i),z=-9+i;
            fill(x,0,z,x,3+2*i,z,FLUTE);
            put(x,1,z,CREST);
            put(x,3+2*i,z,LAMP);
            put(x,4+2*i,z,PIPE);
        }
        put(0,0,-9,VOICE);
        put(0,-1,-9,LAMP);
        for(int i=0;i<3;i++)put(i-1,0,-10,GAUGES[i]);
    }

    private void approach(){
        // From the east end of the market road descend south. Turn west
        // at the shell and read the three marks before entering the nave.
        for(int i=0;i<19;i++){
            int z=-6+i,y=18-i;
            fill(17,y-1,z,21,y+4,z,INK);
            fill(18,y,z,20,y+3,z,AIR);
            for(int x=18;x<=20;x++)p.stair(30+x,y-18,z,Direction.NORTH);
            for(int x:new int[]{17,21}){
                put(x,y+1,z,i%4==1 ? LAMP : CREST);
                if(i<=5){
                    if(y+2<=18)fill(x,y+2,z,x,18,z,i%4==1 ? SHELL : PEARL);
                    fill(x,19,z,x,22,z,AIR);
                }
            }
            if(i<=4)fill(18,y+4,z,20,22,z,AIR);
        }
        fill(17,-1,13,21,4,16,INK);
        fill(14,0,13,20,3,15,AIR);
        for(int x=3;x<=16;x++){
            fill(x,-1,12,x,4,16,INK);
            fill(x,0,13,x,3,15,AIR);
            put(x,-1,14,x%4==1 ? SUN : WAVE);
            for(int z:new int[]{12,16})put(x,1,z,x%4==0 ? LAMP : CREST);
        }
        fill(1,-1,12,4,4,16,INK);
        fill(1,0,12,3,3,15,AIR);
        fill(3,0,10,3,3,12,AIR);
        fill(3,0,13,5,3,15,AIR);
        put(2,4,14,LAMP);
        put(19,1,16,LAMP);
        put(19,-1,14,SUN);
        for(int i=0;i<3;i++)put(12-i,1,12,GAUGES[i]);
        for(int x:new int[]{17,21}){
            fill(x,18,-6,x,22,-6,PEARL);
            put(x,20,-6,CREST);
            put(x,22,-6,LAMP);
        }
        fill(17,23,-6,21,23,-6,STRIPE);
        for(int i=0;i<3;i++)put(18+i,23,-6,GAUGES[i]);
        fill(18,18,-8,20,18,-7,PEARL);
        put(19,18,-7,SUN);
        // Keep the approach clear of the roof garden's pipes.
        fill(18,19,-8,20,22,-7,AIR);
        for(int x=12;x<=17;x++)put(x,18,-7,x%3==0 ? SHELL : WAVE);
    }
}
