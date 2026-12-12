package io.github.jimbozoomer.jugcraft.space;

import java.util.Arrays;
import static io.github.jimbozoomer.jugcraft.space.GuildDecor.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.MoonTown.*;

/** The Closed Gate is a customs road cut through two uneven basalt ridges.
 * A shuttered checkpoint, holding cells and broken freight yard lead to
 * twin stairwells under the north redoubt. */
final class ClosedGatePlan extends LunarPlan {
    ClosedGatePlan(){super(Kind.GATE);}

    @Override Block ground(int x,int z){
        int bend=z<-7 ? -2 : z>10 ? 2 : 0;
        int lane=Math.abs(x-bend);
        if(lane==3 && z%4!=0)return LunarMaterials.REGOLITH;
        if(lane<3 || Math.abs(z+7)<=1)return ASHLAR;
        return Math.floorMod(x*11+z*19,23)<4 ? EDGE : DARK;
    }

    @Override void build(){
        ridges();
        redoubt();
        inspection(-1);
        inspection(1);
        cells();
        cliffWalk();
        yard();
        cooksStall();
        for(int i=0;i<3;i++){
            int[] p=SEALS[i];
            put(p[0],p[1]-1,p[2],LIGHT);
            put(p[0],p[1],p[2],INSPECTION[i]);
        }
        put(0,5,-24,VAULT);
        undercroft();
        waymarks();
    }

    private void waymarks(){
        // Pale, worn chalk picks out the exposed tread. Keep the inner
        // half basalt so the bend is visible from above as well as below.
        for(int i=0;i<6;i++){
            step(-11,i+1,3+i,Direction.SOUTH);
            step(-14,7+i,8-i,Direction.NORTH);
        }
        for(int x=-15;x<=-11;x++)put(x,6,9,x==-13 ? LIGHT : CHALK);
        for(int i=1;i<6;i+=2)put(-10,i+1,i+3,LIGHT);
        for(int side:SIDES){
            for(int i=0;i<3;i++)step(2*side,1+i,-14-i,Direction.NORTH);
            line(3*side,4,10,-17,POST);
            put(3*side,6,-17,LIGHT);
            line(3*side,4,8,-16,timber.log);
            put(3*side,6,-16,crest);
            stair(2*side,8,-16,timber.stairs,side<0 ? Direction.WEST : Direction.EAST);
            hanging(2*side,7,7,-17);
            // Warm lights follow the climb. Blue glass marks the way
            // back to the lift. Keep the western descent ladder clear.
            put(2*side,0,4,LunarMaterials.BLUE_LAMP);
            put(2*side,0,3,CHALK);
            put(2*side,0,5,CHALK);
        }
        for(int x=-3;x<=3;x++){
            beam(x,9,-16,Direction.Axis.X);
            beam(x,9,-17,Direction.Axis.X);
            put(x,10,-16,timber.slab);
            if(Math.abs(x)<=2)put(x,8,-17,x==0 ? crest : WOOD);
        }
        put(0,0,2,LunarMaterials.BLUE_LAMP);
        put(0,0,6,LunarMaterials.BLUE_LAMP);
    }

    private void ridges(){
        for(int s:SIDES)for(int z=-25;z<=25;z++){
            int edge=20+Math.floorMod(Math.floorDiv(z+3*s,4)*s,4);
            if(z>=2 && z<=14 && s<0)edge-=8;
            if(z>=15 && s>0)edge-=9;
            if(z>=-12 && z<=-2)edge=24;
            for(int u=edge;u<=29;u++){
                int x=s*u;
                if(x*x+z*z>29*29)continue;
                int h=Math.min(roof(x,z)-1,2+(u-edge)*3+Math.floorMod(z/3+u,4));
                line(x,1,h,z,Spaceflight.ROCK);
                int seam=2+Math.floorMod(Math.floorDiv(z,4),4);
                if(seam<=h)put(x,seam,z,(u+z)%7==0 ? LIGHT : LunarMaterials.REGOLITH);
                if((u+z)%4==0)put(x,h,z,LunarGrove.MOSS);
            }
        }
        // Glowing slits on alternating sides trace the turn in the road.
        for(int i=0;i<6;i++){
            int x=i%2==0 ? -6 : 6,z=-12+i*5;
            line(x,1,4,z,EDGE);
            put(x,3,z,LunarMaterials.RED);
            put(x,4,z,LIGHT);
            put(x,5,z,LunarMaterials.BRICK_SLAB);
        }
    }

    private void redoubt(){
        for(int y=1;y<=3;y++)floor(-10,10,y,-26,-17,y==3 ? DARK : EDGE);
        flight(-2,2,-14);
        // The keep steps back in broad courses. A single illuminated seal
        // sits deep in its face, behind the ledger and the two stair mouths.
        for(int x=-10;x<=10;x++){
            int u=Math.abs(x);
            for(int z=-26;z<=-17;z++){
                if(z<=-25){
                    int h=16-u/2;
                    line(x,4,h,z,EDGE);
                    put(x,h,z,LunarMaterials.REGOLITH);
                    if(u%3==0)put(x,h+1,z,LunarMaterials.BRICK_SLAB);
                    if(z==-25 && u==4)line(x,6,13,z,LunarMaterials.RED);
                }
                if((u==10 || u==5) && z>-25) {
                    line(x,4,9,z,EDGE);
                    if(z%3==0)put(x,7,z,LIGHT);
                }
            }
            if(u>=4) {
                line(x,4,9,-17,EDGE);
                if(u==7)line(x,6,8,-17,LunarMaterials.RED);
                if(u%2==0)put(x,10,-17,EDGE);
                for(int z=-24;z<=-18;z++)put(x,9,z,DARK);
            }
            if(u<=3)put(x,4,-24,BAND);
            if(u<=1)stair(x,4,-23,LunarMaterials.BRICK_STAIRS,Direction.NORTH);
        }
        rose(0,10,-25);
        for(int s:SIDES){
            line(s*3,4,9,-17,POST);
            put(s*3,6,-17,crest);
            hanging(s*7,7,8,-21);
            line(s*4,1,4,-15,EDGE);
            put(s*4,5,-15,LIGHT);
        }
        // A single tall watch platform overlooks the west stair. The east
        // parapet is low, with empty sockets where the upper storey fell.
        for(int x=-10;x<=-4;x++)for(int z=-23;z<=-17;z++){
            if(x==-10 || x==-4 || z==-23 || z==-17){
                line(x,10,15,z,EDGE);
                if((x+z)%3==0)line(x,12,13,z,LunarMaterials.RED);
                if((x+z)%2==0)put(x,17,z,EDGE);
            }
            put(x,16,z,DARK);
        }
        for(int x:new int[]{-9,-5}){
            line(x,10,14,-16,LunarMaterials.CRIMSON);
            put(x,15,-16,POST);
            put(x,12,-16,crest);
            lamp(x,9,-16);
        }
        for(int z:new int[]{-22,-18})line(7,10,10+(z==-22 ? 2 : 0),z,POST);
        for(int side:SIDES){
            // Stepped abutments carry the parapet down to the road.
            for(int u=5;u<=10;u++)for(int z=-16;z<=-13;z++){
                int h=(-12-z)+(u==5 ? 1 : 0);
                line(side*u,1,h,z,EDGE);
                stair(side*u,h+1,z,LunarMaterials.BRICK_STAIRS,Direction.NORTH);
                if(u==5 && z==-13)put(side*u,h+1,z,LIGHT);
            }
        }
        for(int x:new int[]{-9,8}){
            line(x,1,3,-10,DARK);
            put(x,4,-10,LunarMaterials.BLUE_LAMP);
        }
    }

    private void inspection(int s){
        // Keep the desk in sight from the approach. The eastern shutter
        // hangs crooked, the western booth still has its roof and docket.
        for(int u=14;u<=22;u++)for(int z=-11;z<=-3;z++){
            int x=s*u;
            put(x,0,z,SLATE);
            if(u==22 || z==-11 || z==-3){
                line(x,1,4,z,EDGE);
                if(u%3==0 || z==-7)line(x,2,3,z,LunarMaterials.GRILLE);
            }
            if(s<0 || u>19 || z<-8)put(x,5,z,LunarMaterials.BRICK_SLAB);
            if(u==15 && (z<-8 || z>-6)){
                line(x,1,1,z,POST);
                line(x,2,3,z,LunarMaterials.GRILLE);
            }
            if(u==15)put(x,4,z,POST);
        }
        for(int z:new int[]{-9,-5}){
            line(s*14,1,4,z,EDGE);
            put(s*14,3,z,LIGHT);
            put(s*14,5,z,LunarMaterials.CRIMSON);
        }
        for(int dz=-2;dz<=2;dz++)put(s*14,4,-7+dz,facing(awning(kind),s>0 ? Direction.WEST : Direction.EAST));
        put(s*20,1,-8,timber.mapTable);
        put(s*20,2,-8,LunarMaterials.BLUE_LAMP);
        put(s*20,1,-6,timber.shelf);
        put(s*20,2,-6,LunarMaterials.potted(timber.flower));
        if(s>0){
            line(18,1,2,-4,EDGE);
            put(19,1,-5,LunarMaterials.BRICK_STAIRS);
            put(17,1,-4,LunarMaterials.BRICK_SLAB);
        }
    }

    private void cliffWalk(){
        // Switch back against the western cliff to reach an abandoned lookout.
        // Each flight has a full landing, clear headroom and a parapet on the drop.
        for(int z=0;z<=2;z++)for(int x=-12;x<=-9;x++)
            if(x!=-11 || z!=2)line(x,1,4,z,AIR);
        for(int i=0;i<6;i++)for(int x=-12;x<=-11;x++){
            int z=3+i;
            line(x,1,i,z,EDGE);
            stair(x,i+1,z,LunarMaterials.BRICK_STAIRS,Direction.SOUTH);
            line(x,i+2,i+5,z,AIR);
        }
        for(int x=-15;x<=-11;x++)for(int z=9;z<=10;z++){
            line(x,1,6,z,EDGE);
            line(x,7,10,z,AIR);
            if(z==10)put(x,7,z,LunarMaterials.WALL);
        }
        for(int i=0;i<6;i++)for(int x=-15;x<=-14;x++){
            int z=8-i;
            line(x,1,6+i,z,EDGE);
            stair(x,7+i,z,LunarMaterials.BRICK_STAIRS,Direction.NORTH);
            line(x,8+i,11+i,z,AIR);
        }
        for(int z=3;z<=8;z++){
            line(-13,1,10-(z-3),z,Spaceflight.ROCK);
            put(-13,11-(z-3),z,LunarMaterials.WALL);
        }
        for(int x=-18;x<=-11;x++)for(int z=-2;z<=2;z++){
            put(x,12,z,WOOD);
            line(x,13,17,z,AIR);
            if(z==-2 || x==-11 || x==-18)put(x,13,z,timber.fence);
            if((x==-18 || x==-11) && (z==-2 || z==2)){
                line(x,1,16,z,POST);
                put(x,10,z,crest);
                put(x,11,z,LIGHT);
            }
            if(x<=-14 || z==-2 || z==2)put(x,17,z,LunarMaterials.BRICK_SLAB);
        }
        put(-17,13,0,timber.mapTable);
        put(-17,14,0,facing(MAP,Direction.EAST));
        hanging(-15,15,16,0);
        // A broken barrier on the main road points up the first flight.
        for(int z=3;z<=7;z++){
            line(-10,1,z-2,z,EDGE);
            put(-10,z-1,z,LunarMaterials.WALL);
        }
        put(-10,1,2,EDGE);
        put(-10,2,2,LunarMaterials.BLUE_LAMP);
    }

    private void cells(){
        for(int x=11;x<=19;x++)for(int z=2;z<=13;z++){
            if(x==19 || z==2 || z==13 || (z==7 && x>=13))line(x,1,5,z,EDGE);
            if(x==13 && z!=5 && z!=10)line(x,1,4,z,LunarMaterials.GRILLE);
            if(x>=13)put(x,5,z,DARK);
            if(x==12 && z%5==2){
                line(x,1,6,z,POST);
                put(x,4,z,LIGHT);
            }
            if(x>=13 && (x+z)%4==0)put(x,6,z,LunarMaterials.BRICK_SLAB);
        }
        for(int z:new int[]{4,9}){
            floor(16,18,1,z,z,timber.slab);
            hanging(15,3,4,z+1);
        }
        // Split roadblocks force a bend while leaving a two-wide return.
        for(int x=-9;x<=-2;x++)line(x,1,x%3==0 ? 3 : 1,9,EDGE);
        for(int x=3;x<=10;x++)line(x,1,x%3==0 ? 3 : 1,13,POST);
    }

    private void yard(){
        for(int x=-9;x<=9;x++){
            int u=Math.abs(x);
            int height=14-u/2;
            line(x,1,height,25,EDGE);
            if(u<=3)line(x,1,10-u,24,POST);
            if(u==3)line(x,1,9,23,LunarMaterials.GRILLE);
            if(u==5){
                line(x,1,height+1,23,DARK);
                line(x,1,height+1,24,DARK);
                line(x,3,9,22,LunarMaterials.CRIMSON);
                put(x,10,22,LIGHT);
            }
            if(u<=5)put(x,10,23,BAND);
            if(u<=2){
                line(x,7,9,23,LunarMaterials.GRILLE);
                if(u%2==0)put(x,6,23,LunarMaterials.GRILLE);
            }
            if(u%3==0)put(x,height,25,LIGHT);
        }
        for(int s:SIDES){
            for(int z=15;z<=22;z++)put(s*2,0,z,LunarMaterials.PATINA);
            for(int z:new int[]{15,20}){
                int postX=s<0 && z==15?-3:7*s;
                line(postX,1,2,z,POST);
                put(postX,3,z,LunarMaterials.BLUE_LAMP);
            }
        }
        for(int z=14;z<=18;z++)for(int x=-15;x<=-11;x++){
            int h=1+Math.floorMod(x+z,3);
            line(x,1,h,z,WOOD);
            if(x%2==0)put(x,h,z,timber.shelf);
        }
    }

    private void cooksStall(){
        // A low, open-front lean-to against the freight stacks. The striped
        // canvas steps down behind the cook, leaving a view of the yard.
        for(int x=-10;x<=-6;x++)for(int z=14;z<=19;z++){
            put(x,0,z,timber.planks);
            if(z<=18 && x<=-8)put(x,4,z,timber.slab.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
            if(z<=18 && x==-7)put(x,4,z,GuildDecor.awning(kind).defaultBlockState().setValue(StationFittings.FACE,Direction.EAST));
        }
        for(int z:new int[]{14,18}){
            line(-10,1,3,z,timber.fence);
            line(-7,1,3,z,timber.fence);
        }
        line(-10,1,2,16,timber.shelf);
        put(-8,1,16,FreightCanteen.STOVE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.EAST));
        put(-8,1,15,LunarMaterials.BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
        put(-8,2,15,FreightCanteen.BRAID);
        line(-10,1,2,15,POST);
        put(-10,3,15,LunarMaterials.BLUE_LAMP);
        for(int z=15;z<=17;z++)stair(-5,1,z,timber.stairs,Direction.EAST);
        put(-5,1,18,LunarMaterials.potted(timber.flower));
    }

    private void undercroft(){
        // Five blocks of headroom under the existing guild hall. Parallel
        // stairs let visitors reach the trial without crossing anyone's pad.
        for(int x=-10;x<=10;x++)for(int z=-26;z<=-17;z++){
            boolean wall=Math.abs(x)==10 || z==-26 || z==-17;
            put(x,-3,z,Math.abs(x)==7 ? BAND : DARK);
            line(x,-2,2,z,wall ? EDGE : AIR);
            if(wall){
                boolean rib=z==-26 || z==-17 ? Math.abs(x)%5==2 : z%3==0;
                put(x,-2,z,BAND);
                if(rib){
                    line(x,-1,1,z,POST);put(x,0,z,LIGHT);put(x,2,z,INLAY);
                }
            }
        }
        // Piers, red glass and a backlit lunar disc frame the Keeper.
        for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++){
            int r=x*x+y*y;
            put(x,y,-26,r<=2 ? LIGHT : r<=5 ? LunarMaterials.RED : BAND);
        }
        for(int s:new int[]{-1,1}){
            line(3*s,-2,2,-24,POST);
            for(int h:new int[]{-2,2})put(3*s,h,-24,BAND);
            put(3*s,0,-24,crest);
            for(int u=8;u<=9;u++)for(int step=0;step<6;step++){
                int x=s*u,z=-19-step,y=3-step;
                line(x,y+1,6,z,AIR);
                step(x,y,z,Direction.SOUTH);
            }
            // Open the top approach from the central aisle. The landing
            // at the north end has a level route out around the last tread.
            for(int u=4;u<=9;u++)line(s*u,4,6,-19,AIR);
            for(int u=8;u<=9;u++)line(s*u,4,5,-25,AIR);
            for(int z=-24;z<=-20;z++){
                put(s*7,3,z,EDGE);
                put(s*7,4,z,z==-20 ? LIGHT : LunarMaterials.WALL);
                if(z==-23)hanging(s*7,0,2,z);
            }
        }
        put(0,-3,-24,COUNTER);
        for(int i=0;i<3;i++){
            int x=(i-1)*5;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
                put(x+dx,-3,-20+dz,dx==0 && dz==0 ? GateKeeper.TILES[i] :
                    switch(i){case 0->LunarMaterials.SEA;case 1->LunarMaterials.HONEY;default->LunarMaterials.VIOLET;});
            put(x,0,-17,GateKeeper.TILES[i]);
            put(x,2,-20,LIGHT);
        }
    }
}
