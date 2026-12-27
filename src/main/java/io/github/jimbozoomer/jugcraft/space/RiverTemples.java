package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.TempleCraft.*;
import static net.minecraft.world.level.block.Blocks.AIR;

/** Coordinates from the market plaza. Each town kept the buried tidal record
 * and built a different approach over it. No terrain lookups during planning. */
final class RiverTemples {
    private final CanalPlan p;
    RiverTemples(CanalPlan plan){p=plan;}
    private void at(int x,int y,int z,Block b){p.put(x,y,z,b);}
    private void fill(int x,int y,int z,int u,int v,int w,Block b){p.fill(x,y,z,u,v,w,b);}
    private void north(int x,int y,int z,int width){
        fill(x-width,0,z,x+width,y-1,z,ASHLAR);
        for(int i=x-width;i<=x+width;i++)p.stair(i,y,z,Direction.NORTH);
    }
    private void trim(int x,int y,int z,Block b){
        at(x,y,z,b);
        at(x,y+1,z,HALF);
    }
    // Bury the north stair in a different structure at each port. Only
    // the shutter and the walkable volume directly behind it are shared.
    private void back(int k){
        for(int i=0;i<14;i++){
            int z=-35-i;
            int width=switch(k){
                case 0 -> 13-i/2;
                case 1 -> 18-i;
                default -> 18-(i*i)/14;
            };
            for(int x=-width;x<=width;x++){
                int u=Math.abs(x);
                int h=Math.max(1,13-i);
                if(k==0){
                    // Broken aqueduct. Two flumes curve down either side of
                    // the roof. Pale salt traces the edges of each drop.
                    int lip=width-3;
                    h+=u==lip || u==lip+2?2:u>lip+2?-1:0;
                    if(i<4 && u<7)h+=3;
                    fill(x,0,z,x,h,z,ASHLAR);
                    if(u==lip+1)at(x,h,z,i%3==0?BRINE:GlassCut.RIB);
                    else if(u==lip || u==lip+2)at(x,h,z,i%4==0?LOTUS:HALF);
                    else if(u<lip && i%3==0)at(x,h,z,PAVER);
                    if(u==width && i%4==0)fill(x,1,z,x,h,z,FLUTE);
                }else if(k==1){
                    // A ribbed fan of smaller tombs flanks a narrow ridge.
                    int ridge=Math.max(0,8-i/2-Math.abs(u-11));
                    h=Math.max(h-u/2,ridge);
                    h=Math.max(0,h);
                    fill(x,0,z,x,h,z,BRICK);
                    if(u==0 || u==11 || u==width)at(x,h,z,i%3==0?SUN:GlassCut.KILN);
                    else if((u+i)%5==0)at(x,h,z,LOTUS);
                }else{
                    // Concentric seats fall back toward the open sky.
                    int r=(int)Math.sqrt(u*u+i*i);
                    h=Math.max(h-u/2,Math.max(1,11-2*(r/3)));
                    fill(x,0,z,x,h,z,r%3==0?GlassCut.KILN:BRICK);
                    if(r%3==0)at(x,h,z,PLINTH);
                    if(r%3==0 && (u+2*i)%7==0)at(x,h,z,LAMP);
                }
            }
        }
    }

    void build(int k){
        back(k);
        fill(-8,0,-35,8,6,-26,SCARP);
        fill(-8,6,-35,8,6,-26,k==1 ? ASHLAR : PAVER);
        for(int x=-7;x<=7;x++)for(int z=-34;z<=-26;z++){
            if(Math.abs(x)==5 || z==-29)at(x,6,z,k==2 ? SUN : WAVE);
        }
        switch(k){
            case 0 -> cistern();
            case 1 -> sails();
            case 2 -> observatory();
            default -> throw new IllegalArgumentException("Unknown port "+k);
        }
        for(int side:new int[]{-1,1}){
            at(5*side,7,-33,LAMP);
            at(5*side,8,-33,HALF);
        }
    }

    // Water Stair. The old flood line continues around a dry stepwell.
    // From above the setbacks form a U opening toward the canal.
    private void cistern(){
        for(int i=0;i<6;i++)north(0,i+1,-6-i,3);
        for(int i=0;i<6;i++)for(int side:new int[]{-1,1})trim(side*4,i+1,-6-i,i%3==2 ? LAMP : WAVE);
        fill(-18,0,-36,18,6,-12,SCARP);
        fill(-9,6,-26,9,6,-12,ASHLAR);
        for(int z=-25;z<=-12;z++)for(int x=-8;x<=8;x++)
            if((Math.abs(x)+2*z)%7==0)at(x,6,z,CHALK);
        for(int side:new int[]{-1,1}){
            for(int i=0;i<6;i++){
                int x=side*(9+i),end=-12-i;
                int h=8+i+Math.max(0,i-2);
                for(int z=-35;z<=end;z++){
                    int top=h+Math.min(4,Math.max(0,(-z-22)/3));
                    fill(x,7,z,x,top,z,i%2==0 ? ASHLAR : CHALK);
                    at(x,8,z,BRINE);
                    at(x,top,z,i%2==0 ? GlassCut.RIB : ASHLAR);
                    if(i%2==0 && z%5==0)trim(x,top+1,z,SUN);
                    if(i==0 && z%4==0)at(x,7,z,LAMP);
                }
            }
            // Outer buttresses fall away from the rim in broad steps.
            for(int i=0;i<6;i++){
                int x=side*(15+i);
                for(int z=-38;z<=-12;z++){
                    int h=Math.max(1,14-2*i-Math.max(0,z+26)/2-Math.max(0,-z-33));
                    fill(x,0,z,x,h,z,BRICK);
                    at(x,h,z,i%2==0 ? PAVER : BRINE);
                }
            }
            for(int z=-32;z<=-12;z++){
                p.stair(8*side,7,z,side==1 ? Direction.EAST : Direction.WEST);
                if(z%4==0)at(8*side,6,z,GlassCut.RIB);
            }
        }
        // Two displaced lintels frame the basin. Their feet stay outside
        // the light path. The rear gate carries the old high-water mark.
        for(int i=0;i<2;i++){
            int x=i==0 ? 1 : -1,z=i==0 ? -12 : -25,h=i==0 ? 13 : 16;
            for(int side:new int[]{-1,1}){
                int pier=x+4*side;
                p.pillar(pier,7,z,h-7);
                fill(pier,9,z-1,pier,h-1,z-1,ASHLAR);
                at(pier,8,z,BRINE);
                at(pier-side,h-1,z,LOTUS);
                at(pier-side,h-1,z-1,LOTUS);
            }
            fill(x-5,h,z-1,x+5,h,z,BRINE);
            fill(x-4,h+1,z-1,x+4,h+1,z,HALF);
            at(x,h,z,LAMP);
        }
        // Offset western spillway with a narrow roof slot over the seal.
        for(int i=0;i<5;i++){
            int x=-10+i,z=-36+i,h=15+2*i;
            fill(x,13,z,5-i,h,-30,ASHLAR);
            fill(x,h,z,5-i,h,-30,i%2==0 ? GlassCut.RIB : LOTUS);
            for(int u=x+1;u<5-i;u+=3)at(u,h-1,-30,FLUTE);
        }
        fill(-3,13,-34,-1,24,-32,AIR);
        for(int x:new int[]{-9,4})for(int z:new int[]{-34,-30})p.pillar(x,7,z,6);
        for(int x=-9;x<=4;x++)at(x,12,-30,x%3==0 ? LAMP : LOTUS);
        for(int z=-22;z<=-13;z++)at(-7,6,z,RILL);
        for(int x=-7;x<=6;x++)at(x,6,-22,RILL);
        for(int z=-22;z<=-16;z++)at(6,6,z,RILL);
        for(int x=-1;x<=6;x++)at(x,6,-16,RILL);
        at(-7,7,-13,SOURCE);
        for(int[] q:new int[][]{{-7,-22},{6,-22},{6,-16}})at(q[0],7,q[1],MIRROR);
        p.put(-1,7,-16,CUP.defaultBlockState().setValue(LIT,true));
        // An elevated way back along the east rim. The landing overlooks
        // the last mirror. Only the western gate stands between it and the eye.
        for(int i=0;i<6;i++){
            int z=-31+i;
            fill(6,7,z,7,15,z,AIR);
            fill(6,6,z,7,6+i,z,ASHLAR);
            for(int x=6;x<=7;x++)p.stair(x,7+i,z,Direction.SOUTH);
        }
        for(int z=-25;z<=-13;z++){
            fill(9,7,z,10,18,z,AIR);
            fill(9,7,z,10,12,z,ASHLAR);
            at(9,8,z,BRINE);
            if(z%3==0)at(9,11,z,LAMP);
            at(9,13,z,HALF);
            at(10,12,z,WAVE);
        }
        fill(6,12,-25,9,12,-24,ASHLAR);
        fill(6,13,-25,9,18,-24,AIR);
        for(int x=6;x<=9;x++)at(x,12,-24,x%2==0?LAMP:LOTUS);
        for(int i=0;i<12;i++){
            int z=-12+i,h=12-i;
            fill(10,1,z,11,h-1,z,ASHLAR);
            for(int x=10;x<=11;x++)p.stair(x,h,z,Direction.NORTH);
            if(i%3==0)at(10,h-1,z,BRINE);
        }
        // The sun line drops from the cup to the street along the stair.
        for(int i=0;i<6;i++)at(-1,i,-6-i,i%2==0?RILL:LAMP);
        for(int z=-15;z<=-12;z++)at(-1,6,z,RILL);
        for(int side:new int[]{-1,1})for(int i=0;i<3;i++){
            int x=side*(6+i);
            fill(x,0,-11,x,3+i,-11,ASHLAR);
            at(x,3+i,-11,BRINE);
            at(x,4+i,-11,HALF);
        }

    }

    // Twin Sails. The street passes under a high crossing between two
    // unequal funerary towers. The west stair continues to the upper court.
    private void sails(){
        fill(-17,0,-34,17,0,-8,PAVER);
        for(int z=-22;z<=-8;z++)for(int x:new int[]{-3,3})at(x,0,z,z%4==0 ? LAMP : SUN);
        for(int i=0;i<6;i++)north(0,1+i,-22-i,2);
        for(int side:new int[]{-1,1}){
            int center=side*11;
            // Stepped, battered bases with recessed vertical indigo bands.
            for(int y=1;y<=14;y++){
                int w=9-y/5,front=-10-y/3;
                Block b=y%5==0 ? LOTUS : y%5==4 ? GlassCut.KILN : BRICK;
                fill(center-w,y,-34,center+w,y,front,b);
                for(int i:new int[]{-1,1}){
                    at(center+i*(w-1),y,front,FLUTE);
                    at(center+i*(w-2),y,front,y%5==0 ? SUN : INDIGO);
                }
            }
            fill(center-6,14,-33,center+6,14,-15,ASHLAR);
            for(int z=-32;z<=-16;z++)for(int x:new int[]{-5,5})at(center+x,14,z,INDIGO);
            int roof=side<0 ? 28 : 24;
            // Open tombs, with a shaded nave orientated across the bridge.
            for(int x:new int[]{-5,-3,3,5})for(int z:new int[]{-31,-24}){
                p.pillar(center+x,15,z,roof-15);
                at(center+x,roof-2,z,LAMP);
            }
            fill(center-5,15,-32,center+5,roof,-31,BRICK);
            for(int x=-5;x<=5;x++)for(int z:new int[]{-32,-24}){
                at(center+x,roof-1,z,LOTUS);
                at(center+x,roof,z,SUN);
            }
            fill(center-5,roof,-31,center+5,roof,-24,INDIGO);
            for(int i=0;i<4;i++){
                int w=5-i;
                fill(center-w,roof+1+i,-32+i,center+w,roof+1+i,-24-i,i%2==0 ? GlassCut.KILN : SUN);
            }
            fill(center-1,roof+5,-29,center+1,roof+5,-27,LAMP);
            trim(center,roof+6,-28,SUN);
            if(side<0){
                // The west chapel has a broad gold mask and a long empty bier.
                fill(center-2,15,-30,center+2,22,-30,INDIGO);
                face(center,18,-29,0);
                fill(center-1,15,-28,center+1,15,-25,PAVER);
                fill(center,16,-28,center,16,-26,SUN);
                at(center,16,-25,BIER);
            }else{
                fill(center-3,15,-26,center+3,22,-26,ASHLAR);
                face(center,19,-25,1);
                for(int i=-1;i<=1;i++){
                    at(center+i*2,15,-24,PLINTH);
                    at(center+i*2,16,-24,CARVINGS[i+1]);
                }
            }
        }
        // Cut a real ascent through the west terraces. Provide a rail on
        // the seaward edge and a wide landing at each end of the span.
        for(int i=0;i<14;i++){
            int z=-7-i;
            fill(-12,1,z,-10,14,z,AIR);
            north(-11,i+1,z,1);
            for(int x:new int[]{-13,-9}){
                fill(x,1,z,x,i+1,z,BRICK);
                if(i<12)trim(x,i+2,z,i%4==0 ? LAMP : ASHLAR);
            }
        }
        fill(-10,14,-22,10,14,-18,ASHLAR);
        for(int x=-8;x<=8;x++){
            at(x,14,-20,x%3==0 ? LAMP : LOTUS);
            for(int z:new int[]{-22,-18})trim(x,15,z,INDIGO);
        }
        for(int x=-5;x<=5;x++){
            int rise=Math.max(0,Math.abs(x)-2);
            fill(x,12-rise,-21,x,13,-19,FLUTE);
            at(x,12-rise,-19,LOTUS);
        }
        // Tensioned shelter. A shallow central trough and a raised hem.
        for(int x:new int[]{-9,9})for(int z:new int[]{-22,-18}){
            p.pillar(x,15,z,10);
            at(x,24,z,HEM);
            at(x,25,z,HALF);
        }
        for(int x=-8;x<=8;x++)for(int z=-2;z<=2;z++)
            p.put(x,19+BridgeSail.course(Math.abs(x)),z-20,BridgeSail.fabric(x,z));
        at(0,15,-20,HOUR);
        // Shade the long passage with deep set funerary niches. The
        // western tower carries an open sun window above the empty bier.
        for(int side:new int[]{-1,1}){
            int center=11*side,roof=side<0?28:24;
            for(int z=-31;z<=-13;z+=6){
                for(int y=1;y<=13;y++){
                    int x=side*(2+y/5);
                    at(x,y,z,y==1?ASHLAR:y==4 || y==9?SUN:FLUTE);
                    at(x+side,y,z+1,y==3 || y==8?LAMP:PLINTH);
                    if(z<=-19 && y%5!=0)at(x,y,z+1,AIR);
                }
            }
            for(int x:new int[]{-4,4}){
                p.pillar(center+x,15,-33,roof-15);
                at(center+x,roof,-33,SUN);
                for(int y=16;y<roof;y++)at(center+x/2,y,-32,y%4==0?SUN:PLINTH);
            }
            for(int j=-1;j<=1;j++){
                int peak=roof-2-Math.abs(j);
                fill(center+j,roof-5,-32,center+j,peak,-30,AIR);
                at(center+j,roof-6,-32,LAMP);
                at(center+j,peak+1,-32,SUN);
            }
            for(int z=-31;z<=-14;z+=4){
                int x=side*20;
                fill(x,1,z,x,4,z,FLUTE);
                at(x,5,z,SUN);
                if(z%3==0)at(x,6,z,LAMP);
            }
        }
        // A real second route down inside the short tower. Beyond the
        // carved lintel, descend past lamps into a low transverse crypt.
        fill(10,15,-26,12,18,-25,AIR);
        at(11,18,-25,LAMP);
        for(int x:new int[]{10,12}){
            fill(x,15,-26,x,18,-25,FLUTE);
            at(x,18,-25,SUN);
        }
        for(int i=0;i<8;i++){
            int z=-27-i,h=14-i;
            fill(10,h,z,12,h+4,z,AIR);
            for(int x=10;x<=12;x++)p.stair(x,h,z,Direction.SOUTH);
            if(i%2==0)at(13,h+1,z,LAMP);
        }
        fill(9,6,-35,13,6,-34,PLINTH);
        fill(9,7,-35,13,10,-34,AIR);
        fill(8,7,-34,9,10,-31,AIR);
        fill(4,7,-33,9,10,-31,AIR);
        fill(4,6,-33,9,6,-31,PLINTH);
        fill(8,6,-34,9,6,-34,PLINTH);
        for(int x:new int[]{6,8}){
            at(x,6,-32,SUN);
            at(x,9,-30,LAMP);
            at(x,9,-34,LAMP);
        }
        // Close the far end of the crypt against the fan on the north face.
        fill(9,6,-36,13,11,-36,BRICK);
        fill(9,11,-35,13,11,-35,GlassCut.KILN);
        for(int x=10;x<=12;x++)at(x,8,-36,x==11?SUN:LOTUS);
    }
    private void face(int x,int y,int z,int frame){
        for(int j=0;j<3;j++)for(int i=0;i<3;i++)
            p.put(x+i-1,y+j,z,mask(frame,j*3+i));
    }

    // Wind Harp. A low, open theatre is cut through on its eastern side
    // toward the harp. Visitors walk behind the star reader to the archive.
    private void observatory(){
        for(int x=-20;x<=20;x++)for(int z=-39;z<=-8;z++){
            int dx=Math.abs(x),dz=Math.abs(z+19);
            int radius=Math.max(Math.max(dx,dz),(dx+dz+2)*2/3);
            if(radius>21)continue;
            int h=radius<7 ? 6 : radius<14 ? 7+(radius-7)/2 : Math.max(0,10-(radius-13)*2);
            if(dx<=7 && z<=-23)h=6;
            if(z>=-14 && dx<=3)continue;
            if(dx>=6 && Math.abs(z+19)<=1)h=6;
            fill(x,0,z,x,h,z,BRICK);
            at(x,h,z,radius<7 ? PAVER : radius%2==0 ? GlassCut.KILN : ASHLAR);
            if(radius>=7 && radius<=13 && radius%2==1 && (x+z)%4==0)at(x,h,z,LOTUS);
        }
        for(int i=0;i<6;i++)north(0,i+1,-7-i,3);
        fill(-3,0,-15,3,6,-13,SCARP);
        fill(-3,6,-15,3,6,-13,PAVER);
        for(int i=0;i<6;i++)for(int z=-20;z<=-18;z++)for(int sign:new int[]{-1,1}){
            int x=sign*(20-i);
            fill(x,1,z,x,13,z,AIR);
            fill(x,0,z,x,i,z,ASHLAR);
            p.stair(x,i+1,z,sign==1 ? Direction.WEST : Direction.EAST);
        }
        // Frame the lateral sightline to the harp with three split arches.
        // The colored stones sit directly over the path at different heights.
        for(int i=0;i<3;i++){
            int x=8+4*i,h=13-i;
            for(int z:new int[]{-21,-17}){
                fill(x,6,z,x,h-1,z,FLUTE);
                at(x,h-1,z,LOTUS);
            }
            fill(x,h,-21,x,h,-17,PLINTH);
            at(x,h,-19,LAMP);
            at(x,h+1,-19,HALF);
            p.put(x,7,-17,guide(i));
        }
        // Taper the street entrance. Fluted ends give a rhythm to the
        // upper seats, with each course cut back from the one below it.
        for(int side:new int[]{-1,1}){
            for(int i=0;i<6;i++){
                int x=side*(4+i);
                int z=-8-i/2,h=5+i/2;
                fill(x,1,-13,x,12,z,AIR);
                fill(x,1,-13,x,h,z,GlassCut.KILN);
                fill(x,1,z,x,h,z,FLUTE);
                at(x,h,z,LOTUS);
                at(x,h+1,z,HALF);
                if(i%2==0)at(x,h-1,z,LAMP);
            }
            for(int i=0;i<4;i++){
                int x=side*(9+i*3),z=-24-i,h=(side<0?18:13)-i*2;
                at(x,h+1,z,HALF);
                if(h>=11)fill(x+1,h-4,z+1,x+1,h-1,z+1,PLINTH);
            }
        }
        // The split fan of wind vanes is visible above the terraces.
        for(int side:new int[]{-1,1})for(int i=0;i<4;i++){
            int x=side*(9+i*3),z=-24-i,h=(side<0 ? 18 : 13)-i*2;
            fill(x,1,z,x+1,h,z+1,SCARP);
            fill(x,6,z+1,x,h-1,z+1,FLUTE);
            at(x,h,z+1,SUN);
            at(x+1,h,z,LAMP);
            if(i<2){
                fill(x,h-5,z,x,h-2,z+1,AIR);
                at(x,h-6,z+1,LOTUS);
            }
        }
        fill(-3,7,-26,3,15,-25,RedArchive.INK);
        for(int x:new int[]{-3,3})p.pillar(x,7,-24,9);
        fill(-2,14,-24,2,14,-24,LOTUS);
        fill(-1,15,-25,1,16,-24,ASHLAR);
        at(0,16,-24,SUN);
        face(0,10,-24,2);
        for(int i=-1;i<=1;i++)p.put(2*i,8,-24,guide(i+1));
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)
            p.put(x,6,z-18,floor(x,z));
        for(int side:new int[]{-1,1}){
            p.pillar(side*7,7,-34,6);
            fill(side*7,7,-33,side*7,8,-29,ASHLAR);
            at(side*7,9,-31,LAMP);
        }
    }
}
