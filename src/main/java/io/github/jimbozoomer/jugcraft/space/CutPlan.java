package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.GlassCut.*;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;

/** The high road still reaches the underground reed beds. The lower line
 * broke into a shell nursery. The east bank fires replacement glass. */
final class CutPlan extends SurveyPlan {
    private static final class Holder {static final CutPlan PLAN=new CutPlan();}
    static CutPlan get(){return Holder.PLAN;}
    private static final Block AIR=Blocks.AIR;

    @Override double weight(int x,int z){
        double d=Math.max(0,Math.hypot(Math.max(0,Math.abs(x)-51),Math.max(0,Math.abs(z)-16))-3)/5;
        return d>=1 ? 0 : 1-d*d*(3-2*d);
    }

    private CutPlan(){
        ravine();
        shoulders();
        garden();
        glassworks();
        paddock();
        lowerLine();
        bridge(-6,0,false);
        shade();
        sidePaths();
        wildBeds();
        new SoundingHall(this);
    }

    private void ravine(){
        for(int z=-19;z<=19;z++){
            double bend=1.7*Math.sin(.27*z)+.7*Math.sin(.63*z);
            double width=14+1.3*Math.sin(.36*z);
            for(int x=-53;x<=53;x++){
                if(weight(x,z)!=1)continue;
                // Solid backing under the galleries, even where a cave crosses.
                put(x,-23,z,SCARP);
                double ledge=Math.abs(x-bend)+.65*Math.sin(x+z*.77)+.45*Math.cos(2*x-z);
                int depth=(int)Math.min(17,Math.max(0,(width-ledge)*2.6));
                // The dry stream winds out of two scalloped headwalls. Break
                // the long flat end faces with a winding talus fan and expose
                // dipping veins of chalk where the wind cut across the beds.
                double run=19-Math.abs(z)+1.45*Math.sin(.47*x+.17*z)+.65*Math.cos(.83*x-.24*z);
                double drift=Math.abs(x-bend-2.4*Math.sin(.38*z));
                depth=Math.min(depth,(int)Math.max(0,2.9*run-Math.max(0,4-drift*.6)));
                if(Math.abs(z)==19)depth=0;
                if(depth>0){
                    fill(x,1-depth,z,x,0,z,AIR);
                    double thread=Math.abs(x-bend+.8*Math.cos(.83*z));
                    double bank=2.4+.9*Math.sin(.51*z)+.45*Math.cos(1.7*x+z);
                    Block floor=depth<12 ? OCHRE : thread<.7 ? SHALE : thread<bank ? CHALK : OCHRE;
                    put(x,-depth,z,floor);
                }
                if(Math.abs(x)<=19)for(int y=-18;y< -depth;y++){
                    int dip=(int)Math.floor(.16*x+.12*z+1.2*Math.sin(.25*x-.15*z)+.4*Math.cos(.6*z));
                    int seam=Math.floorMod(y+dip,9);
                    put(x,y,z,seam==1 ? CHALK : seam==0 ? SHALE : seam<=3 ? OCHRE : SCARP);
                }
                // Wind-cut cap over the west garden. Narrow glazed skylights
                // break the strata and mark the rows for approaching ships.
                if(x<=-25){
                    int cap=(int)Math.max(0,Math.min(Math.min((54+x)*2,(-24-x)*2),
                            Math.min((19-Math.abs(z))*2,9+1.5*Math.sin(.35*x+.6*z)+Math.cos(z*.42))));
                    for(int y=1;y<=cap;y++)put(x,y,z,y==cap ? OCHRE : y%6==2 ? CHALK : SCARP);
                }
            }
        }
    }

    private void shoulders(){
        // Differential erosion leaves projecting fins and detached stacks.
        // Keep the mouths of the cut open, with a narrow pale bed between.
        int[][] fins={{-16,16,8,4,9},{-10,18,4,2,6},{12,17,6,3,12},{15,12,3,3,6},
                {-16,-15,6,4,11},{-10,-17,3,2,6},{15,-16,5,3,7},{9,-17,2,2,9},
                {-36,12,9,6,14},{-46,14,5,4,10},{-27,-16,5,2,10}};
        for(var f:fins)for(int dx=-f[2];dx<=f[2];dx++)for(int dz=-f[3];dz<=f[3];dz++){
            int x=f[0]+dx,z=f[1]+dz;
            if(weight(x,z)!=1)continue;
            double r=Math.hypot((double)dx/f[2],(double)dz/f[3])+.08*Math.sin(2*x+z);
            if(r>=1)continue;
            int h=(int)Math.floor(f[4]*(1-r*r)+Math.sin(z*.8+x*.5));
            for(int y=-18;y<=h;y++){
                int bed=Math.floorMod(y+Math.floorDiv(z,8),9);
                put(x,y,z,y==h ? OCHRE : bed==1 ? CHALK : bed==0 ? SHALE : SCARP);
            }
        }
        // Buttresses follow the rock along either end of the clear span.
        for(int side:new int[]{-1,1})for(int v:new int[]{-9,-3}){
            for(int i=0;i<6;i++){
                int x=side*(14-i);
                int h=-2-i;
                fill(x,-17,v,x,h,v,BRICK);
                put(x,h,v,KILN);
                if(i==0)fill(x,-2,v,x,0,v,RIB);
            }
        }
    }

    private void shade(){
        // Place the palms in opposite pairs so there is room for the
        // crowns to spread. Each one shares a working reed sluice.
        for(int z:new int[]{-13,1})for(int x:new int[]{-47,-41,-35}){
            put(x,-7,z,CHALK);
            put(x,-6,z,WindPalm.part(WindPalm.ROOT));
            put(x,-5,z,WindPalm.part(WindPalm.TRUNK));
            put(x,-4,z,WindPalm.part(WindPalm.FRUIT));
        }
        for(int x:new int[]{-51,-45,-39,-33})for(int z:new int[]{-14,2}){
            put(x,-7,z,LAMP);
            put(x,-6,z,z>0 ? QuayWare.BLUE : QuayWare.RED);
        }
        // Glazed dados, fabric shades and niches for seed and water jars.
        for(int x=-51;x<=-31;x++)for(int z:new int[]{-16,4}){
            put(x,-6,z,BRICK);
            put(x,-5,z,LOTUS);
            put(x,-2,z,x%3==0 ? FAN : KILN);
        }
        for(int z=-14;z<=2;z++){
            put(-52,-5,z,LOTUS);
            if(Math.abs(z+6)<=3){
                put(-52,-4,z,FAN);
                put(-53,-4,z,LAMP);
                put(-52,-3,z,Math.abs(z+6)==3 ? KILN : RIB);
            }
        }
        for(int x:new int[]{-49,-43,-37}){
            put(x,-6,-8,QuayWare.MEAL);
            put(x,-6,-4,QuayWare.FRUIT);
            put(x,-6,-5,QuayWare.MAT);
        }
        // Vessels and woven mats break up the display at the yard.
        put(26,2,-11,QuayWare.RED);
        put(32,2,-11,QuayWare.BLUE);
        put(29,1,-10,QuayWare.MAT);
        put(31,1,-10,QuayWare.MAT);
    }

    private void garden(){
        // Descend into a low, broad hall. Triple barrel vaults frame actual
        // irrigated reeds. The middle aisle stays wide enough for pack stock.
        fill(-52,-8,-16,-30,3,4,ASHLAR);
        fill(-51,-6,-15,-31,1,3,AIR);
        for(int x=-50;x<=-32;x++){
            for(int z=-15;z<=3;z++){
                int offset=Math.floorMod(z+15,7);
                put(x,-7,z,z==-6 ? (x%4==0 ? SUN : WAVE) : PAVER);
                if(offset==0 || offset==5)put(x,1,z,RIB);
                else if(offset==1 || offset==4)put(x,2,z,FAN);
                else{
                    fill(x,2,z,x,11,z,AIR);
                    put(x,3,z,x%5==0 ? FAN : GLASS);
                    put(x,10,z,x%5==0 ? RIB : GLASS);
                }
            }
        }
        for(int x:new int[]{-50,-44,-38,-32})for(int z:new int[]{-15,-9,-3,3}){
            fill(x,-6,z,x,-1,z,FLUTE);
            put(x,-4,z,LAMP);
            put(x,0,z,LOTUS);
            for(int v=-15;v<=3;v++)if(v%6!=0)put(x,1,v,RIB);
        }
        for(int z:new int[]{-12,0}){
            for(int x=-49;x<=-33;x++){
                put(x,-7,z,x==-33 ? GATE : CHANNEL);
                for(int v:new int[]{z-1,z+1}){
                    put(x,-7,v,CHALK);
                    put(x,-6,v,REED.defaultBlockState().setValue(AGE,3));
                }
            }
            put(-33,-8,z,CHALK);
            for(int i=0;i<4;i++){
                int x=-48+i*5,v=z==-12 ? -10 : -2;
                put(x,-6,v,LAMP);
                put(x,-5,v,PIPE.defaultBlockState().setValue(ReedCarillon.NOTE,z==-12 ? i : 7-i));
            }
        }
        fill(-31,-7,-8,-20,6,-4,ASHLAR);
        fill(-31,-6,-8,-20,4,-4,AIR);
        fill(-31,-7,-8,-28,-7,-4,PAVER);
        for(int i=0;i<7;i++){
            int x=-27+i,y=-6+i;
            fill(x,-7,-8,x,y-1,-4,BRICK);
            for(int z=-8;z<=-4;z++)stair(x,y,z,Direction.EAST);
            put(x,5,-6,i%3==0 ? LAMP : RIB);
        }
        fill(-20,0,-8,-16,0,-4,PAVER);
        for(int z:new int[]{-10,-9,-3,-2}){
            fill(-21,1,z,-20,6,z,KILN);
            put(-20,4,z,LAMP);
            put(-20,6,z,RIB);
        }
        fill(-20,6,-8,-20,6,-4,FAN);
        fill(-20,7,-10,-20,7,-2,RIB);
    }

    // Tall octagonal tube with clear sightlines through the middle panes.
    // A second step at each corner closes diagonal gaps for life support.
    private void bridge(int z,int floor,boolean broken){
        for(int x=-19;x<=19;x++){
            if(broken && x>=-4 && x<=6)continue;
            boolean hoop=x%6==0 || Math.abs(x)==19;
            Block skin=hoop ? RIB : GLASS;
            fill(x,floor+1,z-2,x,floor+4,z+2,AIR);
            fill(x,floor,z-2,x,floor,z+2,PAVER);
            put(x,floor,z,hoop ? SUN : x%3==0 ? WAVE : PAVER);
            for(int side:new int[]{-1,1}){
                int edge=z+3*side,inner=z+2*side;
                put(x,floor,edge,RIB);
                fill(x,floor+1,edge,x,floor+4,edge,skin);
                put(x,floor+1,inner,hoop ? LAMP : ASHLAR);
                put(x,floor+4,inner,hoop ? KILN : x%3==0 ? FAN : GLASS);
                put(x,floor+5,inner,skin);
                if(hoop){
                    put(x,floor-1,inner,RIB);
                    put(x,floor+1,edge,KILN);
                    put(x,floor+4,edge,KILN);
                }
            }
            fill(x,floor+5,z-1,x,floor+5,z+1,skin);
            if(hoop){
                put(x,floor+5,z,LAMP);
                fill(x,floor-1,z-1,x,floor-1,z+1,KILN);
            }
        }
    }

    private void glassworks(){
        // The market follows the furnace wall. A low red awning on one side,
        // an open drying yard, a tall tapering kiln and a roof terrace beyond.
        for(int x=19;x<=50;x++)for(int z=-16;z<=14;z++){
            if(Math.hypot(x-34,z+3)<15 || Math.abs(z+6)<3)
                put(x,0,z,z==-6 ? (x%4==0 ? SUN : WAVE) : (x+z)%7==0 ? KILN : ADOBE);
        }
        for(int x:new int[]{24,36})for(int z:new int[]{-16,-9}){
            fill(x,1,z,x,5,z,FLUTE);
            put(x,3,z,LOTUS);
            put(x,6,z,LAMP);
        }
        for(int x=23;x<=37;x++)for(int z=-17;z<=-9;z++){
            int y=z<=-15 ? 7 : z<=-11 ? 6 : 5;
            Block cloth=(x+1)%4<2 ? STRIPE : KILN;
            put(x,y,z,cloth);
            if(z==-9 && x%2==0)put(x,y-1,z,cloth);
        }
        fill(25,1,-11,35,1,-11,RIB);
        for(int x:new int[]{25,27,33,35}){
            put(x,2,-11,x%4==1 ? FAN : GLASS);
            put(x,1,-11,LAMP);
        }
        for(int x=26;x<=34;x++){
            put(x,1,-15,KILN);
            put(x,2,-15,x%2==0 ? FAN : RIB);
        }
        put(30,0,-12,SUN);
        for(int x:new int[]{20,40}){
            fill(x,1,-10,x,4,-10,RIB);
            put(x,5,-10,LAMP);
            put(x,6,-10,FAN);
        }
        for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
            double r=Math.hypot(x,z);
            for(int y=1;y<=14;y++){
                double radius=y<=4 ? 6.2 : Math.max(1.6,6.2-.82*(y-4));
                if(r>radius)continue;
                Block b=y==4 || y==10 || y==14 ? RIB : y==1 ? BRICK : KILN;
                if(r<radius-1.4 && y<9)b=y==1 ? COALS : AIR;
                put(39+x,y,3+z,b);
            }
        }
        fill(32,2,2,35,3,4,AIR);
        fill(33,1,2,36,1,4,COALS);
        fill(32,4,1,33,4,5,RIB);
        for(int z:new int[]{1,5}){
            fill(32,1,z,32,3,z,FLUTE);
            put(32,4,z,SUN);
        }
        // A workbench with samples and a roof garden above two sleeping bays.
        fill(44,0,-17,52,4,-9,ADOBE);
        fill(45,1,-16,51,3,-10,AIR);
        fill(47,1,-9,48,3,-9,AIR);
        fill(43,5,-18,53,5,-8,HALF);
        for(int x:new int[]{45,50}){
            put(x,2,-9,GLASS);
            put(x,3,-9,FAN);
            put(x,4,-9,RIB);
            fill(x,1,-16,x,1,-15,INDIGO);
            put(x,4,-15,LAMP);
            put(x,0,-8,CHANNEL);
            put(x,1,-8,LAMP);
            put(x,2,-8,PIPE);
        }
        for(int i=0;i<6;i++)stair(43,i,-14+i,Direction.SOUTH);
        fill(44,5,-16,44,5,-11,RIB);
        fill(46,5,-16,51,5,-16,CHALK);
        put(51,4,-15,CHALK);
        for(int x=46;x<=51;x++){
            put(x,5,-15,x==51 ? GATE : CHANNEL);
            put(x,6,-16,CACTUS.defaultBlockState().setValue(AGE,3));
        }
        for(int x:new int[]{25,29}){
            fill(x,1,2,x,1,5,RIB);
            put(x,2,2,PIPE);
            put(x,2,4,GLASS);
            put(x,2,5,FAN);
        }
    }

    private void paddock(){
        for(int x=22;x<=35;x++)for(int z=8;z<=18;z++){
            boolean corner=(x==22 || x==35) && (z==8 || z==18);
            if(x==22 || x==35 || z==8 || z==18){
                put(x,1,z,corner ? RIB : KILN);
                put(x,2,z,corner ? LAMP : HALF);
            }else put(x,0,z,z==13 ? KILN : (x*z)%5==0 ? CHALK : OCHRE);
        }
        for(int x:new int[]{27,28}){
            put(x,1,8,YARD_GATE);
            put(x,2,8,AIR);
        }
        for(int x=23;x<=26;x++)put(x,1,17,CHANNEL.defaultBlockState().setValue(WET,true));
        for(int x:new int[]{30,34})for(int z:new int[]{12,17})fill(x,1,z,x,4,z,FLUTE);
        for(int x=29;x<=35;x++)for(int z=12;z<=18;z++)
            put(x,z<15 ? 5 : 4,z,x%3==0 ? STRIPE : INDIGO);
    }

    private void sidePaths(){
        for(int sign:new int[]{-1,1}){
            int x=18*sign;
            // A lit junction inside the last hoop. Carry the path over
            // the ravine lip even when local erosion cuts into the landing.
            fill(x-1,1,-4,x+1,3,2,AIR);
            fill(x-1,0,-4,x+1,0,2,PAVER);
            for(int z=-4;z<3;z++)put(x,0,z,z%3==0 ? SUN : WAVE);
            for(int side:new int[]{-2,2}){
                put(x+side,1,-2,RIB);
                put(x+side,2,-2,LAMP);
                put(x+side,1,2,KILN);
                put(x+side,2,2,LAMP);
            }
        }
    }

    private void wildBeds(){
        // Three nest banks follow the high-water line in the north wall.
        for(int x=-26;x<=-14;x++){
            int z=-6+(int)Math.round(.065*(x+20)*(x+20));
            boolean lip=x%3==0;
            fill(x,-18,z-1,x,-17,z,lip ? CHALK : SCARP);
            fill(x,-16,z-1,x,-13,z,AIR);
            put(x,-16,z,ShellDen.DEN);
            if(lip){
                put(x,-16,z-1,CHALK);
                put(x,-15,z-1,FAN);
                put(x,-15,z-2,LAMP);
            }else if(x%2==0)put(x,-16,z-1,ShellDen.DEN);
        }
    }

    private void lowerLine(){
        for(int sign:new int[]{-1,1}){
            int x=19*sign;
            fill(x-2,-6,3,x+2,4,13,AIR);
            fill(x-2,-5,8,x+2,-5,12,PAVER);
            for(int i=0;i<5;i++){
                int z=3+i;
                for(int u=x-2;u<=x+2;u++)stair(u,-i,z,Direction.NORTH);
            }
        }
        bridge(10,-5,true);
        for(int x:new int[]{-19,19}){
            fill(x-1,-3,7,x+1,0,7,AIR);
            for(int u=x-1;u<=x+1;u++)stair(u,-4,7,Direction.NORTH);
        }
        // The tube has sheared open here. Follow the amber stair down
        // through the tear, under the high span and into the shell beds.
        for(int x=-9;x<=-5;x++)fill(x,-4,7,x,2,13,AIR);
        for(int x=7;x<=9;x++){
            fill(x,-4,7,x,1,7,AIR);
            fill(x,0,8,x,1,12,AIR);
            put(x,-4,13,FAN);
        }
        for(int i=0;i<12;i++){
            int z=9-i,y=-6-i;
            fill(-10,y,z,-6,Math.min(-2,y+5),z,AIR);
            for(int x=-9;x<=-7;x++)stair(x,y,z,Direction.SOUTH);
            for(int x:new int[]{-10,-6}){
                put(x,y,z,i%3==0 ? COALS : KILN);
                put(x,y+1,z,HALF);
            }
        }
        fill(-14,-17,-5,9,-17,-3,PAVER);
        fill(-14,-16,-5,9,-12,-3,AIR);
        for(int x=-28;x<=-12;x++)for(int z=-8;z<=5;z++){
            double r=Math.hypot((x+20)/9.,(z+2)/7.);
            if(r>1)continue;
            int h=3+(int)(5*(1-r))+Math.floorMod(x*5+z*3,3);
            fill(x,-16,z,x,-17+h,z,AIR);
            put(x,-17,z,(x-z)%6==0 ? CHALK : SHALE);
            put(x,-16+h,z,(x*3-z)%7==0 ? LAMP : SCARP);
        }
        fill(-16,-16,-5,-11,-13,-3,AIR);
        for(int x:new int[]{-24,-20,-16}){
            fill(x-1,-16,-2,x+1,-13,2,AIR);
            put(x,-17,0,CHANNEL);
            put(x,-16,0,MirrorBasin.BASIN.defaultBlockState().setValue(MirrorBasin.STAGE,MirrorBasin.REST));
            put(x-1,-17,0,GATE);
            put(x-1,-18,0,CHALK);
            put(x+1,-17,0,LAMP);
            for(int side:new int[]{-1,1}){
                put(x,-17,side,CHANNEL);
                put(x,-17,side*2,CHALK);
                put(x,-16,side*2,(side==1 ? REED : CACTUS).defaultBlockState().setValue(AGE,3));
                put(x+1,-17,side*2,LAMP);
            }
        }
        for(int x:new int[]{-3,0,3}){
            fill(x,-17,8,x,-17,12,RIB);
            for(int i=0;i<4;i++)put(x,-16+i,8+i,i==3 ? FAN : GLASS);
        }
    }
}
