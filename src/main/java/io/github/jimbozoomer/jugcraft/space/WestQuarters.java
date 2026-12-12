package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.space.CanalFarm.*;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.QuayWare.*;

/** The western streets grew around three different trades. Keep the market
 * post at (-17,-1) and access from the plaza and both bridge approaches. */
final class WestQuarters {
    private final CanalPlan p;
    WestQuarters(CanalPlan p){this.p=p;}

    private void wet(int x,int y,int z,boolean gate){
        p.put(x,y-1,z,CHALK);
        p.put(x,y,z,(gate ? GATE : CHANNEL).defaultBlockState().setValue(WET,true));
    }

    // A public salt well. Four flights descend through courses of pale and
    // red stone. A visitor can follow the falling waterline down to the tap.
    void well(){
        int cx=-39,cz=16;
        p.fill(-30,0,13,-28,0,16,ASHLAR);
        p.fill(-30,0,23,-28,0,25,ASHLAR);
        for(int dx=-10;dx<=10;dx++)for(int dz=-10;dz<=10;dz++){
            int x=cx+dx,z=cz+dz,r=Math.max(Math.abs(dx),Math.abs(dz));
            int cross=Math.min(Math.abs(dx),Math.abs(dz));
            if(r>=9){
                p.put(x,0,z,r==10 ? LOTUS : PAVER);
                continue;
            }
            int floor=Math.max(-6,r-9);
            p.fill(x,floor+1,z,x,0,z,Blocks.AIR);
            p.put(x,floor,z,r<=3 ? ASHLAR : r%2==0 ? BRICK : ADOBE);
            if(r>=3 && cross<=1){
                Direction out=dx==r ? Direction.EAST : dx==-r ? Direction.WEST
                        : dz==r ? Direction.SOUTH : Direction.NORTH;
                p.stair(x,floor+1,z,out);
            }else if(r>=4 && cross==2){
                p.put(x,floor+1,z,r%2==0 ? WAVE : ASHLAR);
            }else if(r==cross && r>=4){
                p.put(x,floor+1,z,r%2==0 ? LAMP : SUN);
                p.put(x,floor+2,z,HALF);
            }
            if(r<=1)wet(x,-6,z,dx==0 && dz==0);
        }
        for(int a:new int[]{-1,1})for(int b:new int[]{-1,1}){
            p.beacon(cx+9*a,1,cz+9*b,4);
            p.put(cx+2*a,-5,cz+2*b,a==b ? BLUE : RED);
        }
        workshop(0,-24,2,19,Direction.EAST);
        p.put(-25,1,19,ADOBE);
        // Water carriers shade their jars on the south lip.
        for(int x:new int[]{-45,-34}){
            p.pillar(x,1,26,4);
            p.pillar(x,1,29,4);
            for(int z=26;z<=29;z++){
                p.fill(x-1,5,z,x+2,5,z,z%2==0 ? INDIGO : ASHLAR);
                p.put(x+1,1,z,ADOBE);
                p.put(x+1,2,z,z%2==0 ? BLUE : RED);
            }
        }
    }

    // A weaver displays the finished bolt above the working frame. Leave
    // the facing side open so visitors can stand at the shuttle.
    private void workshop(int k,int x,int y,int z,Direction front){
        int backX=x-front.getStepX(),backZ=z-front.getStepZ();
        p.put(x,y,z,CanalLoom.facing(CanalLoom.LOOMS[k],front));
        p.fill(backX,y,backZ,backX,y+1,backZ,FLUTE);
        p.put(backX,y+2,backZ,LOTUS);
        p.put(x,y+1,z,WallDisplay.facing(CanalLoom.CLOTH[k],front));
    }

    // Demonstration beds leave both flowers intact. Drain once to see
    // the mirror cross, then alternate the sluice to repeat the harvest.
    private void nursery(int x,int z){
        p.put(x,1,z,MirrorBasin.BASIN.defaultBlockState().setValue(MirrorBasin.STAGE,MirrorBasin.CHARGED));
        p.put(x,1,z-1,REED.defaultBlockState().setValue(AGE,3));
        p.put(x,1,z+1,CACTUS.defaultBlockState().setValue(AGE,3));
    }

    private void garden(int x,int z,int length,Block crop){
        // wet() beds each gate on Saltstone, a renewable source on Mars.
        for(int i=0;i<length;i++){
            wet(x+i,0,z,i==0);
            for(int side:new int[]{-1,1}){
                p.put(x+i,0,z+side,CHALK);
                p.put(x+i,1,z+side,crop.defaultBlockState().setValue(AGE,1+Math.floorMod(i+side,3)));
                p.put(x+i,1,z+side*2,HALF);
            }
        }
        for(int end:new int[]{x-1,x+length}){
            p.fill(end,1,z-2,end,1,z+2,HALF);
            p.put(end,1,z,LOTUS);
            p.put(end,2,z,LAMP);
        }
    }

    private void booth(int x,int z,Block cloth,Block a,Block b){
        for(int side:new int[]{-1,1}){
            p.pillar(x+side*2,1,z-1,4);
            p.pillar(x+side*2,1,z+1,4);
            p.put(x+side*2,4,z+1,LAMP);
        }
        for(int dx=-3;dx<=3;dx++){
            int h=5+(Math.abs(dx)<=1 ? 1 : 0);
            p.fill(x+dx,h,z-2,x+dx,h,z+2,Math.abs(dx)==2 ? ASHLAR : cloth);
            if(Math.abs(dx)==1)p.fill(x+dx,5,z-2,x+dx,5,z+2,cloth);
        }
        p.fill(x-1,1,z,x+1,1,z,ADOBE);
        p.put(x-1,2,z,a);
        p.put(x,2,z,b);
        p.put(x+1,2,z,a);
        p.put(x,1,z+1,MAT);
    }

    // An open chart counter keeps the original surveyor's post and east
    // approach. The distinctive high roof is visible from the sluice.
    private void chartPorch(Block cloth){
        for(int x:new int[]{-20,-15})for(int z:new int[]{-4,2})p.pillar(x,1,z,x==-20 ? 7 : 5);
        for(int x=-21;x<=-14;x++){
            int h=6+Math.floorDiv(-14-x,3);
            for(int z=-5;z<=3;z++){
                Block strip=(z==-4 || z==2) ? ASHLAR : cloth;
                p.put(x,h,z,strip);
                if((-14-x)%3==0 && x< -14)p.put(x,h-1,z,strip);
            }
        }
        p.fill(-16,1,-2,-16,1,0,ADOBE);
        p.put(-16,2,-2,BLUE);
        p.put(-16,2,0,MEAL);
        p.put(-18,7,-1,LAMP);
        p.put(-18,6,-1,LAMP);
    }

    // Each bend passes a different stage of sailmaking. A long dye bath
    // occupies the inside of the first elbow. Walk through the cloth yard
    // or follow the outer lane to the two houses facing the drying frames.
    void dyeStreet(){
        p.fill(-46,0,-9,-10,0,34,ADOBE);
        for(int z=-8;z<=34;z++){
            int center=z<6 ? -24 : z<18 ? -24-(z-5) : z<23 ? -36 : -36+(z-22);
            p.fill(center-3,0,z,center+3,0,z,PAVER);
            p.put(center,0,z,z%4==0 ? SUN : LOTUS);
            p.put(center-2,0,z,ASHLAR);
            p.put(center+2,0,z,ASHLAR);
        }
        p.fill(-24,0,-2,-10,0,0,ASHLAR);
        p.fill(-25,0,4,-10,0,6,ASHLAR);
        p.fill(-30,0,13,-9,0,15,ASHLAR);
        p.fill(-32,0,24,-9,0,26,ASHLAR);
        chartPorch(STRIPE);
        p.house(-45,-8,16,10,3);
        p.fill(-38,1,1,-36,3,1,Blocks.AIR);
        p.fill(-38,4,1,-36,4,1,LOTUS);
        p.house(-21,28,12,9,1);
        // The double doors open directly onto the weavers' loggia.
        p.fill(-43,0,2,-25,0,4,ASHLAR);
        p.fill(-38,0,3,-36,0,7,ASHLAR);
        for(int x:new int[]{-44,-39,-34,-30}){
            p.pillar(x,1,4,4);
            p.put(x,4,4,LAMP);
            p.fill(x,1,1,x,4,1,FLUTE);
        }
        for(int x=-45;x<=-29;x++){
            Block shade=(x+45)%5==1 ? ASHLAR : STRIPE;
            p.fill(x,5,1,x,5,5,shade);
            if((x+45)%5==1)p.put(x,4,5,LOTUS);
        }
        workshop(1,-33,1,2,Direction.SOUTH);
        p.fill(-35,1,3,-31,1,3,MAT);
        p.put(-31,1,2,INDIGO);
        p.put(-31,2,2,BLUE);
        p.put(-32,1,2,MEAL);
        p.fill(-30,2,-6,-30,3,-5,Blocks.AIR);
        p.fill(-30,2,-3,-30,3,-2,Blocks.AIR);
        p.fill(-30,4,-7,-30,4,-1,LOTUS);
        p.fill(-30,1,-6,-30,1,-2,ASHLAR);
        garden(-34,8,4,REED);
        nursery(-33,8);
        garden(-32,27,6,CACTUS);
        p.fill(-46,0,10,-39,0,25,PAVER);
        for(int z=10;z<=25;z++){
            p.put(-42,0,z,LOTUS);
            if(z%5==0)p.fill(-42,0,z,-37,0,z,ASHLAR);
        }
        p.fill(-36,0,31,-22,0,32,ASHLAR);
        bath(-19,8,STRIPE);
        bath(-23,18,INDIGO);
        booth(-14,19,STRIPE,FRUIT,MEAL);
        booth(-39,7,INDIGO,BLUE,RED);
        booth(-40,29,STRIPE,MAT,LOAF);
        // Unequal lengths, doubled hems and gaps between bolts leave a
        // sheltered passage along the outside. Leave the diagonal lane clear.
        for(int i=0;i<3;i++){
            int z=13+i*5;
            p.pillar(-45,1,z,10-i);
            p.pillar(-38,1,z,7-i);
            for(int dx=0;dx<=7;dx++){
                int x=-45+dx,h=11-i-dx/2;
                p.put(x,h,z,FLUTE);
                if(dx%2==0 && dx>0)p.put(x,h+1,z,FLUTE);
                if(dx==0 || dx==7 || dx==4)continue;
                int len=dx<4 ? 5+i : 3;
                Block bolt=(dx<4)==(i%2==0) ? STRIPE : INDIGO;
                for(int j=1;j<=len;j++)p.put(x,h-j,z,j==len-1 ? ASHLAR : bolt);
            }
            p.put(-45,12-i,z,LAMP);
        }
    }

    private void bath(int x,int z,Block cloth){
        for(int i=-3;i<=3;i++)for(int j=-1;j<=1;j++)wet(x+i,0,z+j,i==-3 && j==0);
        for(int side:new int[]{-1,1}){
            p.fill(x-4,0,z+side*2,x+4,0,z+side*2,LOTUS);
            p.put(x+4,1,z+side,cloth);
            p.put(x+4,2,z+side,side<0 ? RED : BLUE);
        }
    }

    // The harp town faces an outdoor theatre. The tiers rise to the west,
    // leaving an open fan toward the water. Two radial aisles climb to the
    // back row. A tiled ring carries foot traffic around the performances.
    void songCourt(){
        int cx=-29,cz=14;
        p.fill(-23,0,-6,-9,0,3,ASHLAR);
        p.fill(-21,0,12,-9,0,16,ASHLAR);
        p.fill(-21,0,24,-9,0,26,ASHLAR);
        for(int dx=-17;dx<=17;dx++)for(int dz=-17;dz<=17;dz++){
            int x=cx+dx,z=cz+dz;
            int r=(int)Math.round(Math.hypot(dx,dz));
            if(r>17)continue;
            p.put(x,0,z,r==17 || r==14 ? WAVE : r>14 ? ASHLAR : PAVER);
            if(r==16 && (dx+dz)%5==0)p.put(x,0,z,SUN);
            if(dx>0 && r<14 && (r==6 || r==9 || r==12)){
                p.put(x,0,z,Math.abs(dz)%4==0 ? SUN : WAVE);
            }
            if(dx>=0 || r<6 || r>13)continue;
            int height=1+(r-6)/2;
            p.fill(x,1,z,x,height,z,BRICK);
            boolean aisle=Math.abs(dz)<=1 || Math.abs(Math.abs(dz)+dx)<=1;
            p.put(x,height,z,aisle ? ASHLAR : LOTUS);
            if(r%2==0){
                Direction up=Math.abs(dx)>=Math.abs(dz) ? Direction.WEST :
                        dz<0 ? Direction.NORTH : Direction.SOUTH;
                p.stair(x,height,z,up);
            }else if(!aisle){
                p.put(x,height+1,z,HALF);
            }
        }
        // Low, two-sided platform. Each of the seven standing strings is
        // playable from the front row. Their heights mirror the eastern harp.
        p.fill(cx-3,1,cz-4,cx+3,1,cz+4,ASHLAR);
        for(int i=-2;i<=2;i++){
            p.stair(cx-4,1,cz+i,Direction.EAST);
            p.stair(cx+4,1,cz+i,Direction.WEST);
        }
        for(int i=-3;i<=3;i++){
            int h=5+i;
            p.put(cx,1,cz+i,SUN);
            p.fill(cx,2,cz+i,cx,h,cz+i,WindString.STRING);
            p.put(cx,h+1,cz+i,INDIGO);
            p.put(cx,h+2,cz+i,HALF);
        }
        p.beacon(cx,2,cz-4,3);
        p.beacon(cx,2,cz+4,9);
        for(int i:new int[]{-1,1}){
            p.pillar(cx-12,5,cz+i*5,4);
            p.put(cx-12,9,cz+i*5,LAMP);
            p.beacon(cx+9,1,cz+i*9,5);
            p.put(cx+9,1,cz+i*8,i<0 ? BLUE : RED);
        }
        chartPorch(INDIGO);
        booth(-33,-6,INDIGO,MEAL,LOAF);
        booth(-15,8,STRIPE,RED,BLUE);
        booth(-15,20,INDIGO,FRUIT,LOAF);
        p.house(-37,32,15,9,1);
        // Shade the back rows in two wings. Leave the central stair open
        // to the sky and run a gold band along each scalloped inner edge.
        for(int side:new int[]{-1,1}){
            for(int dz=2;dz<=10;dz++){
                int edge=(int)Math.round(Math.sqrt(169-dz*dz));
                int z=cz+side*dz,h=10+Math.abs(6-dz)/2;
                for(int dx=edge-4;dx<=edge+1;dx++){
                    Block cloth=dx==edge-4 ? LOTUS : dz==5 || dz==8 ? ASHLAR : INDIGO;
                    p.put(cx-dx,h,z,cloth);
                    if(dz%2==0)p.put(cx-dx,h-1,z,cloth);
                }
                if(dz==2 || dz==6 || dz==10){
                    p.pillar(cx-edge-1,1,z,h-1);
                    p.put(cx-edge-1,h-1,z,LAMP);
                }
            }
        }
        p.fill(-36,0,29,-22,0,31,PAVER);
        workshop(2,-26,1,31,Direction.NORTH);
        p.put(-27,1,31,BLUE);
        p.put(-25,1,31,INDIGO);
        p.fill(-27,1,30,-25,1,30,MAT);
        garden(-41,-6,5,REED);
        nursery(-39,-6);
        garden(-21,34,6,CACTUS);
        // The doorway faces the stage across the ring.
        p.fill(-31,0,28,-29,0,32,ASHLAR);
        p.put(-30,0,31,SUN);
    }
}
