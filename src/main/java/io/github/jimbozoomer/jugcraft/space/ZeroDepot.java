package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.ZeroWorks.*;

/** A film unit cut into a wind-scoured ridge. Follow the camera sightline
 * through the scenery to the prop store, then descend to the older harbor. */
final class ZeroDepot extends SurveyPlan {
    private static final class Holder {static final ZeroDepot PLAN=new ZeroDepot();}
    static ZeroDepot plan(){return Holder.PLAN;}
    private static final Block AIR=Blocks.AIR;

    @Override double weight(int x,int z){
        double d=Math.max(Math.max(0,Math.abs(x)-39)/5.,Math.max(0,Math.abs(z)-20)/6.);
        return d>=1 ? 0 : 1-d*d*(3-2*d);
    }
    private ZeroDepot(){
        ridge();
        stage();
        stores();
        entrance();
        harbor();
        railway();
        for(int k=0;k<3;k++){
            var at=reel(BlockPos.ZERO,k);
            put(at.getX(),at.getY()-1,at.getZ(),RIB);
            put(at.getX(),at.getY(),at.getZ(),REELS[k]);
        }
    }

    // Two lobes of layered scarp hide very different rooms. Erode the
    // saddle and run a dry wash from the studio doors down the south face.
    private void ridge(){
        for(int x=-39;x<=39;x++)for(int z=-20;z<=20;z++){
            double wind=1.2*Math.sin(.37*x+.21*z)+.6*Math.cos(.8*z);
            double west=17-.62*Math.abs(x+20)-.69*Math.abs(z+3)+wind;
            double east=15-.55*Math.abs(x-24)-.6*Math.abs(z-3)-wind;
            int h=(int)Math.max(0,Math.max(west,east));
            if(x>=-36 && x<=-4 && z>=-14 && z<=9)
                h=Math.max(h,11+(int)Math.floor(wind*.6));
            if(Math.hypot(x-25,z-5)<=14.5)h=Math.max(h,7+(int)Math.floor(wind*.5));
            if(z>=10 && Math.abs(x+18)<=4+(z-10)/2)h=0;
            int edge=Math.min(39-Math.abs(x),20-Math.abs(z));
            h=Math.min(h,Math.max(0,edge*3));
            // Seal the floor and roof around the gallery even over a ravine.
            if(x>=-36 && x<=39 && z>=-15 && z<=19)put(x,-19,z,SCARP);
            for(int y=0;y<=h;y++){
                int bed=y+Math.floorDiv(x+z,15);
                put(x,y,z,y==h ? OCHRE : bed%7==2 ? CHALK : bed%7==3 ? SHALE : SCARP);
            }
        }
    }

    private void room(int x,int z,int u,int v,int height){
        fill(x,0,z,u,height,v,SHELL);
        fill(x+1,1,z+1,u-1,height-1,v-1,AIR);
        fill(x+1,0,z+1,u-1,0,v-1,DECK);
        // Dark kick plates, a painted waist stripe and articulated roof
        // trusses keep the long enamel walls from reading as one flat grid.
        for(int side:new int[]{x,u}){
            fill(side,1,z,side,1,v,RIB);
            fill(side,3,z,side,3,v,WAINSCOT);
            for(int j=z+2;j<v;j+=5)fill(side,1,j,side,height-1,j,RIB);
        }
        for(int end:new int[]{z,v}){
            fill(x+1,1,end,u-1,1,end,RIB);
            fill(x+1,3,end,u-1,3,end,WAINSCOT);
        }
        for(int j=z+2;j<v;j+=5)fill(x,height,j,u,height,j,RIB);
    }

    private void entrance(){
        // Recessed black portal, a white zero over the lintel and a battered
        // asymmetric enamel fin. The ochre crust initially hides the doors.
        fill(-23,0,9,-13,7,10,RIB);
        fill(-21,0,9,-15,5,10,SHELL);
        fill(-20,1,8,-16,4,11,AIR);
        fill(-20,0,8,-16,0,12,DECK);
        for(var q:curtain(BlockPos.ZERO))put(q.getX(),q.getY(),q.getZ(),DUST.defaultBlockState().setValue(BURIED,true));
        fill(-19,5,10,-17,5,10,STRIP);
        fill(-20,6,10,-16,10,10,RIB);
        for(int i=-1;i<=1;i++)for(int y=7;y<=9;y++)
            if(i!=0 || y!=8)put(-18+i,y,10,STRIP);
        fill(-24,1,10,-24,11,10,SHELL);
        fill(-24,8,10,-24,9,10,EDGE);
        put(-24,12,10,STRIP);
        for(int side:new int[]{-1,1}){
            int x=-18+side*4;
            for(int z=11;z<=15;z++){
                int h=16-z;
                fill(x,1,z,x,h,z,SCARP);
                put(x,h,z,z%2==0 ? EDGE : SHELL);
            }
            put(x,2,15,STRIP);
            put(-18+2*side,0,13,EDGE);
        }
        var mast=ZeroSites.mast(BlockPos.ZERO);
        put(mast.getX(),0,mast.getZ(),EDGE);
        put(mast.getX(),1,mast.getZ(),MAST);
        for(int z=16;z<20;z++)put(-18,0,z,z%2==0 ? DECK : EDGE);
    }

    private void stage(){
        room(-27,-4,-10,9,9);
        // The cyclorama stops short on the right. Slip behind it to see
        // its supports, the spare Earth and the second recording.
        fill(-26,1,-3,-15,7,-3,SKY);
        fill(-26,1,-2,-15,1,-2,CHALK);
        for(int z=-1;z<=3;z++)for(int x=-25;x<=-15;x++)
            put(x,0,z,(x+z)%5==0 ? ASHLAR : CHALK);
        put(-23,6,-2,ORB);
        fill(-23,7,-2,-23,8,-2,RIB);
        // Four open trestles support a foil-wrapped stage. Leave a visible
        // gap between the shoes and the painted terrain on the backdrop.
        for(int x:new int[]{-21,-19})for(int z:new int[]{-1,1})put(x,1,z,STRUT);
        fill(-21,2,-1,-19,2,1,FOIL);
        put(-20,3,0,CAB);
        put(-20,4,0,DISH);
        // A real ladder up to the hatch. The two outriggers leave the
        // camera a clear view of the triangular ports.
        put(-20,1,1,RIB);
        for(int y=1;y<=2;y++)put(-20,y,2,LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING,Direction.SOUTH));
        put(-19,3,0,CASE);
        put(-21,3,0,CASE);
        put(-20,1,5,CAMERA);
        put(-20,0,6,EDGE);
        put(-23,1,3,CASE);
        put(-12,1,2,BOX);
        put(-12,2,2,CASE);
        for(int x:new int[]{-25,-14}){
            put(x,1,3,CASE);
            put(x,2,3,SPOT);
            fill(x,8,-3,x,8,8,RIB);
        }
        for(int z:new int[]{-1,4,7}){
            fill(-26,8,z,-11,8,z,RIB);
            for(int x:new int[]{-24,-16})fill(x,8,z,x+1,8,z,STRIP);
        }
        put(-24,2,8,WallDisplay.facing(PRINTS[0],Direction.NORTH));
    }

    private void stores(){
        room(-35,-12,-27,8,5);
        room(-27,-13,-10,-4,6);
        fill(-27,1,4,-27,3,6,AIR);
        fill(-27,1,-10,-27,3,-9,AIR);
        fill(-13,1,-4,-11,4,-4,AIR);
        for(int z:new int[]{-10,-4,2}){
            // Two-tier bunks with quilted blue covers, reading lights and
            // a little locker at the foot of each pair.
            for(int y:new int[]{1,3}){
                put(-34,y,z,PILLOW);
                fill(-33,y,z,-32,y,z,BERTH);
                put(-35,y,z,PAD);
                put(-35,y+1,z,STRIP);
            }
            fill(-31,1,z,-31,4,z,RIB);
            put(-31,1,z+1,BOX);
            put(-31,2,z+1,CASE);
            put(-28,1,z,HALF);
            put(-28,1,z+1,HALF);
            put(-29,5,z,STRIP);
        }
        fill(-33,1,7,-30,1,7,DECK);
        put(-31,2,7,ORB);
        for(int x:new int[]{-25,-22,-19}){
            fill(x,1,-12,x+1,2,-11,BOX);
            put(x,3,-12,BOX);
            put(x+1,3,-11,DISC);
            put(x,6,-9,STRIP);
            put(x,1,-5,BOX);
            put(x,2,-5,DISC);
            fill(x,1,-4,x,5,-4,RIB);
        }
        put(-14,6,-8,STRIP);
        put(-12,1,-11,BOX);
        put(-12,2,-11,ORB);
        put(-13,1,-11,CASE);
        put(-18,1,-10,CASE);
        for(int z:new int[]{-11,-6}){
            fill(-11,1,z,-11,4,z,RIB);
            put(-11,3,z,STRIP);
        }
        put(-16,2,-12,WallDisplay.facing(PRINTS[1],Direction.SOUTH));
    }

    private void harbor(){
        // The port predates the studio. Its dark stone curves inward over a
        // single bright craft. Read the concentric inscriptions from above,
        // then follow either stair under the hull to the last reel.
        for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++){
            int r=(int)Math.round(Math.hypot(x,z));
            if(r>14)continue;
            int u=x+25,v=z+5;
            int ceiling=4-Math.max(0,r-7);
            put(u,-17,v,r==11 || r==6 ? RING : r==12 && (x+z)%3==0 ? GLOW : HULL);
            fill(u,-16,v,u,ceiling-1,v,AIR);
            put(u,ceiling,v,r==7 || r==1 ? GLOW : HULL);
            if(r==14){
                fill(u,-16,v,u,ceiling,v,HULL);
                put(u,-12,v,(x+z)%4==0 ? GLOW : RING);
                if(x==0 || z==0 || Math.abs(x)==Math.abs(z))fill(u,-15,v,u,ceiling,v,GLOW);
            }
            if(r==13 && (x==0 || Math.abs(x)==9) && z!=0){
                fill(u,-16,v,u,-6,v,RING);
                fill(u,-13,v,u,-9,v,GLASS);
            }
            if((Math.abs(x)==Math.abs(z) || x==0 || z==0) && r<11)put(u,-17,v,r%3==0 ? GLOW : RING);
        }
        saucer();
        for(int x:new int[]{18,32})for(int z:new int[]{-2,12}){
            fill(x,-16,z,x,-12,z,HULL);
            put(x,-13,z,GLOW);
            put(x,-11,z,RING);
        }
        put(25,-15,18,WallDisplay.facing(PRINTS[2],Direction.NORTH));
    }

    private void saucer(){
        // Offset the lens toward the far wall. From the tram the whole rim
        // silhouettes against the vault, with daylight blue beneath the hull.
        for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
            int r=(int)Math.round(Math.hypot(x,z));
            if(r>6)continue;
            int u=25+x,v=8+z;
            if(r==6){
                put(u,-10,v,Math.floorMod(x+z,3)==0 ? GLASS : HULL);
                put(u,-9,v,RING);
            }else{
                int bottom=r>=4 ? -11 : r==3 ? -12 : -13;
                int top=r>=4 ? -9 : r==3 ? -8 : r==2 ? -6 : -5;
                fill(u,bottom,v,u,top,v,RING);
                if(r==5)put(u,-10,v,GLOW);
                if(r==2){
                    put(u,-7,v,x==0 || z==0 ? RING : GLASS);
                    put(u,-8,v,HULL);
                }
                if(r<2)put(u,bottom,v,GLASS);
                if(r==2)put(u,bottom,v,GLOW);
                if(r==3 && (x==0 || z==0))put(u,-8,v,GLOW);
            }
        }
    }

    private void railway(){
        // A two-way pedestrian ledge remains open beside the car, including
        // at each stop. The deep section has alternating ribs and light wells.
        fill(-18,-10,-11,36,-4,-5,RIB);
        fill(-17,-9,-10,35,-5,-6,AIR);
        for(int x=-17;x<=35;x++){
            put(x,-10,-7,EDGE);
            put(x,-10,-6,DECK);
            if(x>=-16 && x<=22)put(x,-10,-8,LINE);
            if(Math.floorMod(x,5)==0){
                fill(x,-9,-10,x,-5,-10,SHELL);
                put(x,-7,-10,STRIP);
                fill(x,-5,-9,x,-5,-6,SHELL);
                put(x,-5,-8,STRIP);
            }
        }
        for(int x:new int[]{StudioTram.WEST,StudioTram.EAST}){
            fill(x-3,-10,-5,x+3,-10,-3,DECK);
            fill(x-3,-9,-5,x+3,-5,-3,AIR);
            put(x,-10,-5,EDGE);
            put(x,-9,-5,CALL);
            put(x,-4,-5,STRIP);
        }
        // The older crew painted a running stripe from one bell to the
        // other. Break up the grating with access covers and enamel bands.
        for(int x=-17;x<=22;x++){
            if(x%5!=0){
                fill(x,-9,-11,x,-5,-11,SHELL);
                put(x,-7,-11,WAINSCOT);
            }
            if(x>=-10 && x<13 && x%5!=0){
                fill(x,-9,-5,x,-5,-5,SHELL);
                put(x,-7,-5,WAINSCOT);
            }
            if(x%4!=0)put(x,-10,-7,DECK);
        }
        fill(-18,-9,-10,-18,-5,-6,SHELL);
        fill(-18,-7,-10,-18,-7,-6,WAINSCOT);
        put(-18,-7,-8,STRIP);
        put(-17,-9,-4,BOX);
        put(-17,-8,-4,CASE);
        // The side door at the set leads down a lit stair to the tram.
        fill(-10,0,4,-6,0,6,DECK);
        fill(-10,1,4,-6,4,6,AIR);
        put(-8,5,5,STRIP);
        for(int i=1;i<=10;i++){
            int z=5-i,y=1-i;
            fill(-9,y+1,z,-7,y+4,z,AIR);
            for(int x=-9;x<=-7;x++)stair(x,y,z,Direction.SOUTH);
            if(i<=9){
                for(int side:new int[]{-10,-6}){
                    fill(side,y+1,z,side,y+4,z,SHELL);
                    put(side,y+2,z,WAINSCOT);
                }
                fill(-9,y+5,z,-7,y+5,z,RIB);
            }
            if(i%3==0)put(-8,y+5,z,STRIP);
        }
        // Clear the east platform after cutting the tunnel. The balcony
        // looks south over the rim without exposing the room to the sky.
        fill(13,-10,-6,37,-10,-4,RING);
        fill(13,-9,-6,37,-3,-4,AIR);
        put(20,-9,-5,CALL);
        for(int x=17;x<=33;x++){
            put(x,-10,-4,x%4==1 ? GLOW : HULL);
            if(x%4==1)put(x,-9,-4,HALF);
        }
        for(int x:new int[]{15,35}){
            for(int i=1;i<=7;i++){
                int z=-4+i,y=-9-i;
                fill(x-1,y+1,z,x+1,-5,z,AIR);
                for(int u=x-1;u<=x+1;u++)stair(u,y,z,Direction.NORTH);
            }
        }
    }
}
