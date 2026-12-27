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

/** A working farm arranged around the cheese fair. Footpaths cut through
 * silver pasture to a packing shed, orchard stalls, dairy and covered pens. */
final class MilkglassPlan extends LunarPlan {
    MilkglassPlan(){super(Kind.MILK);}

    @Override Block ground(int x,int z){
        int u=Math.abs(x);
        boolean path=u<=2 || Math.abs(z-7)<=1 || Math.abs(z+7)<=1 ||
                z<0 && Math.abs(u+z/2-2)<=1 || u==11;
        if(path)return CHALK;
        return Math.floorMod(Math.floorDiv(x+z,3)+Math.floorDiv(z,4),5)==0 ?
                LunarGrove.MOSS : LunarGrove.TURF;
    }

    @Override void build(){
        meadow();
        pavilion();
        packingShed();
        dairy();
        for(int s:SIDES){
            stall(s,s*7);
            for(int z:new int[]{-7,7})counter(s,z);
            curds(s);
            pens(s);
        }
        creamery();
        greenhouses();
        cellar();
        milkingPorch();
        for(int s:SIDES){
            // A hollow limb faces a flowering bed. Keep its entrance clear
            // and give the clover the light it needs after the first harvest.
            put(8*s,3,1,OrchardApiary.HOLLOW.defaultBlockState()
                    .setValue(OrchardApiary.FACE,s<0 ? Direction.EAST : Direction.WEST));
            put(7*s,3,1,AIR);
            put(5*s,0,1,LIGHT);
            put(5*s,1,1,Milkglass.BED.defaultBlockState().setValue(MoonDairy.AGE,3));
            put(5*s,2,1,AIR);
        }
        put(-3,5,-24,OrchardApiary.TART);
    }

    // The whole porch fits in the chunk with the west pen gate. The
    // working rail just inside and the ranch hand's route stay unobstructed.
    private void milkingPorch(){
        for(int x=-7;x<=-2;x++)put(x,1,12,AIR);
        floor(-7,-2,0,12,15,WOOD);
        for(int z=12;z<16;z++)put(-6,0,z,Milkglass.TILE);
        for(int x=-8;x<=-1;x++){
            for(int z=12;z<=18;z++){
                int h=5+Math.min(z-12,18-z);
                if(z==15)put(x,h,z,LunarMaterials.TILE_SLAB);
                else stair(x,h,z,LunarMaterials.TILE_STAIRS,z<15 ? Direction.SOUTH : Direction.NORTH);
                if((x==-8 || x==-1) && z!=12 && z!=18)
                    line(x,5,h-1,z,z==15 ? LunarMaterials.AMBER : WOOD);
            }
            for(int z:new int[]{13,17}){
                beam(x,4,z,Direction.Axis.X);
                put(x,5,z,x==-4 ? Milkglass.CALF_TILE : x==-3 || x==-5 ? LunarMaterials.AMBER : WOOD);
            }
        }
        for(int x:new int[]{-8,-1}){
            // Keep the pearwood posts off the pen floor and the central road.
            for(int z:new int[]{13,15}){
                put(x,1,z,Milkglass.TILE);
                line(x,2,3,z,timber.fence);
            }
            for(int z=13;z<=17;z++)beam(x,4,z,Direction.Axis.Z);
        }
        // A single projecting shop sign and a short striped canopy shelter
        // the counter. The open left bay leads straight through to the herd.
        for(int x=-5;x<=-3;x++)put(x,4,12,facing(awning(kind),Direction.NORTH));
        put(-4,5,12,Milkglass.CALF_TILE);
        for(int x=-5;x<=-3;x++){
            put(x,3,13,Milkglass.CLOTH.defaultBlockState().setValue(StationFittings.FACE,Direction.NORTH));
            put(x,1,14,Milkglass.TILE);
        }
        put(-5,2,14,Milkglass.TIN);
        put(-4,2,14,Milkglass.BUNDLE);
        put(-3,2,14,Milkglass.CLOUD);
        hanging(-6,5,7,15);
        put(-2,3,13,LunarMaterials.LAMP.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
    }

    private void cellar(){
        // Enter from the orchard on the right of the judges' dais. A short
        // stair descends into the cool space between the foundations.
        for(int z=-23;z<=-21;z++){
            stair(9,0,z,timber.stairs,Direction.EAST);
            stair(8,-1,z,timber.stairs,Direction.EAST);
            line(10,1,2,z,AIR);
            line(9,1,2,z,AIR);
            line(8,0,2,z,AIR);
        }
        for(int x=-6;x<=7;x++)for(int z=-24;z<=-19;z++){
            put(x,-2,z,Milkglass.TILE);
            line(x,-1,2,z,AIR);
            if(z==-24 || z==-19){
                put(x,-1,z,OrchardApiary.RACK);
                if(z==-24 && x>=1 && x<=3)
                    put(x,0,z,Milkglass.RACK.defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
                else put(x,0,z,(x+z)%3==0 ? MoonDairy.AGED : MoonDairy.FRESH);
                if(x%4==0)line(x,-1,2,z,POST);
            }
            if(z==-22 && x%4==0)lamp(x,2,z);
        }
        for(int z:new int[]{-24,-20}){
            line(10,1,3,z,POST);
            put(11,1,z,LunarMaterials.REGOLITH);
            put(11,2,z,LunarMaterials.LAMP);
        }
        for(int z=-23;z<=-21;z++)beam(10,3,z,Direction.Axis.Z);
        // Open shelves flank the sunken threshold. From the orchard
        // you can see both rows of wheels and the steps between them.
        for(int z:new int[]{-24,-20}){
            for(int x=8;x<=9;x++){
                put(x,0,z,Milkglass.TILE);
                put(x,1,z,x==8 ? MoonDairy.AGED : MoonDairy.FRESH);
                beam(x,2,z,Direction.Axis.X);
                put(x,3,z,x==8 ? MoonDairy.FRESH : MoonDairy.AGED);
            }
            put(10,1,z,Milkglass.TILE);
            put(10,2,z,MoonDairy.AGED);
            put(10,3,z,POST);
            line(11,1,3,z,POST);
            put(11,2,z,LIGHT);
        }
        for(int z=-24;z<=-20;z++){
            int h=4+Math.min(z+24,-20-z);
            for(int x=8;x<=11;x++){
                if(z==-22)put(x,h,z,timber.slab);
                else stair(x,h,z,timber.stairs,z<-22 ? Direction.SOUTH : Direction.NORTH);
            }
            beam(11,3,z,Direction.Axis.Z);
        }
        put(11,5,-22,crest);
        put(11,4,-22,LIGHT);
        put(-5,-1,-22,timber.workbench);
        put(-5,0,-22,Milkglass.RACK);
    }

    private void meadow(){
        // Alternate rows of flowers and fruit. Leave a clear view up the
        // split approach to the judges, and room for the working pens.
        for(int s:SIDES){
            orchard(s*8,1);
            for(int x=4;x<=11;x++)for(int z=-12;z<=12;z++){
                int n=Math.floorMod(x*31+s*z*13+x*z,29);
                if(Math.abs(Math.abs(z)-7)<=1 || Math.abs(x-8)+Math.abs(z-1)<=4)continue;
                if(at(s*x,0,z).is(LunarGrove.TURF) && n<4)
                    put(s*x,1,z,n==0 ? LunarTimber.WILLOW.flower : timber.flower);
            }
            for(int z:new int[]{-7,7}){
                put(s*4,1,z+2,POST);
                put(s*4,2,z+2,LunarMaterials.LAMP);
            }
        }
        // Small fenced flower beds along the outside edges. Keep the pens
        // separate so visitors can tend blossoms without releasing the herd.
        for(int s:SIDES){
            for(int z:new int[]{-11,11})for(int u=12;u<=17;u++){
                int row=z+(z<0 ? -1 : 1);
                if(!at(s*u,1,row).isAir())continue;
                put(s*u,1,row,LunarGrove.TURF);
                put(s*u,2,row,u%3==0 ? LunarTimber.WILLOW.flower : timber.flower);
            }
        }
        // A strand of lanterns follows each of the two market lanes.
        for(int z:new int[]{-7,7}){
            for(int x=-13;x<=13;x++){
                int y=8+Math.abs(x)/4;
                put(x,y,z,LunarMaterials.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS,Direction.Axis.X));
                if(Math.abs(x)%4==0 && x!=0){
                    put(x,y,z,POST);
                    put(x,y-1,z,POST);
                }
                if(x%3==0)hanging(x,y-2,y-1,z);
            }
            for(int s:SIDES){
                line(s*13,1,11,z+2,POST);
                for(int dz=0;dz<=2;dz++)beam(s*13,11,z+dz,Direction.Axis.Z);
                put(s*13,12,z+2,LunarMaterials.FINIAL);
            }
        }
    }

    private void pavilion(){
        // Broad, shallow fairground with two side stairs and judging benches.
        for(int x=-10;x<=10;x++)for(int z=-26;z<=-17;z++){
            int u=Math.abs(x);
            if(u>7 && (z<-24 || z>-19))continue;
            line(x,1,2,z,LunarMaterials.REGOLITH);
            put(x,3,z,(z==-17 || u==9) ? POST : WOOD);
            if(z==-26)line(x,4,9,z,u%3==0 ? POST : CHALK);
        }
        flight(-7,-4,-14);
        flight(4,7,-14);
        for(int x=-3;x<=3;x++){
            int h=3-Math.abs(x)/2;
            line(x,1,h,-16,LunarMaterials.REGOLITH);
            put(x,h,-16,LunarGrove.MOSS);
            put(x,h+1,-16,Math.abs(x)==3 ? LunarMaterials.LAMP : timber.flower);
            put(x,4,-24,Milkglass.TILE);
        }
        put(0,5,-24,crest);
        rose(0,7,-26);
        for(int s:SIDES){
            for(int z=-15;z>=-16;z--){
                put(s*8,1,z,POST);
                put(s*8,2,z,z==-15 ? LunarMaterials.LAMP : LunarMaterials.potted(timber.flower));
            }
            for(int x=4;x<=7;x++)put(s*x,3,-17,x%2==0 ? Milkglass.TILE : WOOD);
        }
        // Octagonal striped canvas. Seam poles support the hem and the
        // crown. The front stays open to the orchard and the tasting cart.
        for(int x=-9;x<=9;x++)for(int z=-26;z<=-17;z++){
            int u=Math.abs(x),v=Math.abs(z+22);
            if(u+v>12)continue;
            int d=Math.max(u,2*v);
            int y=9+Math.max(0,(8-d)/2)+(d<=2 ? 1 : 0);
            Block fabric=(Math.floorDiv(x+1,3)&1)==0 ? LunarMaterials.HONEY : LunarMaterials.PEARL;
            put(x,y,z,fabric);
            if(d<9)put(x,y-1,z,fabric);
            if(d<=2)put(x,y-2,z,fabric);
            if(z==-17 || u==9 || u+v==12){
                put(x,y-1,z,fabric==LunarMaterials.HONEY ? LunarMaterials.OCHRE : fabric);
                if(x%3==0)lamp(x,y-2,z);
            }
        }
        for(int s:SIDES){
            for(int z:new int[]{-24,-19}){
                line(s*8,4,9,z,POST);
                put(s*8,10,z,LunarMaterials.LAMP);
                put(s*7,4,z,OrchardApiary.RACK);
                put(s*7,5,z,MoonDairy.AGED);
            }
            line(s*4,4,9,-17,POST);
            line(s*4,4,11,-23,POST);
            hanging(s*3,8,10,-22);
            for(int z=-22;z<=-20;z++)stair(s*7,4,z,timber.stairs,s<0 ? Direction.WEST : Direction.EAST);
        }
        line(0,14,16,-22,POST);
        floor(1,3,16,-22,-22,LunarMaterials.OCHRE);
        floor(1,2,15,-22,-22,LunarMaterials.PEARL);
        put(0,17,-22,LIGHT);
    }

    private void stall(int s,int z){
        for(int u=15;u<=20;u++)for(int dz=-3;dz<=3;dz++){
            int x=s*u,p=z+dz;
            put(x,0,p,WOOD);
            int y=5+(3-Math.abs(dz))/2;
            if((u==15 || u==20) && Math.abs(dz)==3)line(x,1,y,p,POST);
            put(x,y,p,u%2==0 ? LunarMaterials.HONEY : LunarMaterials.PEARL);
            if(Math.abs(dz)==1)put(x,y-1,p,u%2==0 ? LunarMaterials.HONEY : LunarMaterials.PEARL);
            if(u==15)put(x,4,p,WOOD);
            if(u==20 && Math.abs(dz)<=2){
                put(x,1,p,OrchardApiary.RACK);
                put(x,2,p,dz==0 ? crest : dz%2==0 ? LunarMaterials.LAMP :
                        s==1 ? MoonDairy.FRESH : LunarMaterials.potted(timber.sapling));
            }
        }
        hanging(18*s,3,5,z);
    }

    private void packingShed(){
        // Long west barn with a half loft, pale plaster between heavy
        // timbers, a hay door above the porch and an open loading end.
        for(int x=-24;x<=-15;x++)for(int z=2;z<=12;z++){
            int v=Math.abs(z-7),height=11-v;
            boolean end=x==-23 || x==-16;
            if(x>=-23 && x<=-16 && v<=4){
                put(x,0,z,WOOD);
                if(v==4 || end && (v>2 || x==-23)){
                    line(x,1,height-1,z,LunarMaterials.REGOLITH);
                    if(v==4 && (end || x==-20))line(x,1,height,z,POST);
                    else {
                        line(x,2,3,z,LunarMaterials.AMBER);
                        if(height>=9)put(x,7,z,CHALK);
                    }
                }
                if(x<=-20)put(x,5,z,WOOD);
            }
            if(x==-16 && v<=3)line(x,4,height-1,z,v==3 ? POST : CHALK);
            if(x==-16 && v<=1)line(x,6,8,z,LunarMaterials.AMBER);
            if(x==-15 && v<=3)put(x,4,z,WOOD);
            put(x,height,z,x==-15 || x==-24 ? POST : WOOD);
            if(v==0)put(x,height+1,z,timber.slab);
            else stair(x,height+1,z,timber.stairs,z<7 ? Direction.SOUTH : Direction.NORTH);
        }
        for(int y=1;y<=6;y++)put(-22,y,9,timber.ladder.defaultBlockState().setValue(LadderBlock.FACING,Direction.EAST));
        for(int z=5;z<=8;z++){
            put(-22,1,z,OrchardApiary.RACK);
            put(-22,2,z,z==7 ? LunarMaterials.LAMP : Milkglass.TIN);
        }
        put(-21,6,7,timber.workbench);
        hanging(-21,8,10,7);
        hanging(-18,4,10,7);
    }

    private void dairy(){
        // Round ageing house with a domed honey-glass roof. Shelves wrap
        // around the back and a small porch opens toward the fair.
        for(int dx=-6;dx<=6;dx++)for(int dz=-6;dz<=6;dz++){
            int x=20+dx,z=-7+dz,r=dx*dx+dz*dz;
            if(r>36)continue;
            int h=r<4 ? 10 : r<13 ? 9 : r<23 ? 8 : 7;
            put(x,0,z,Milkglass.TILE);
            if(r>=24 && !(dx<0 && Math.abs(dz)<=2)){
                line(x,1,6,z,CHALK);
                if((dx+dz)%3==0)line(x,3,5,z,LunarMaterials.AMBER);
                put(x,6,z,POST);
            }
            Block dome=(dx==0 || dz==0 || r>=23) ? WOOD : LunarMaterials.AMBER;
            put(x,h,z,dome);
            if(h>7)put(x,h-1,z,dome);
            if(r>=16 && r<24 && dx>=0){
                put(x,1,z,OrchardApiary.RACK);
                put(x,2,z,(dx+dz)%3==0 ? MoonDairy.FRESH : MoonDairy.AGED);
            }
        }
        for(int z=-10;z<=-4;z++)put(15,4,z,WOOD);
        hanging(20,5,9,-7);
        put(20,11,-7,LIGHT);
        put(20,12,-7,LunarMaterials.FINIAL);
    }

    private void pens(int s){
        for(int z=16;z<=20;z++)for(int u=2;u<=10;u++){
            put(s*u,0,z,LunarGrove.TURF);
            if(z==16 && u==6)put(s*u,1,z,timber.gate);
            else if(z==16 || z==20 || u==2 || u==10)put(s*u,1,z,timber.fence);
        }
    }

    private void creamery(){
        floor(-10,10,0,21,24,WOOD);
        for(int x=-10;x<=10;x++){
            line(x,1,6,24,x%5==0 ? POST : x%2==0 ? CHALK : LunarMaterials.AMBER);
            if(x%5==0)put(x,4,24,LIGHT);
            for(int z=21;z<=24;z++)put(x,6,z,z==21 ? WOOD : LunarMaterials.AMBER);
            if(x%3==0)lamp(x,5,22);
        }
        // Pitched lantern roof over the working counters. Show the creamery
        // crest from the pens and keep the full length of the aisle open.
        for(int x=-10;x<=10;x++){
            for(int z=20;z<=25;z++){
                int h=9-Math.abs(z-22);
                if(z==25)continue;
                if(z==22)put(x,h,z,timber.slab);
                else stair(x,h,z,timber.stairs,z<22 ? Direction.SOUTH : Direction.NORTH);
                put(x,h-1,z,Math.abs(x)%5==0 ? POST : LunarMaterials.AMBER);
            }
        }
        for(int s:SIDES){
            line(s*10,1,6,21,POST);
            put(s*5,3,24,crest);
            for(int u:new int[]{2,8})put(s*u,2,23,LunarMaterials.LAMP);
        }
    }

    private void greenhouses(){
        for(int x:new int[]{-8,-5,5,8})put(x,0,18,Milkglass.TILE);
        for(int s:new int[]{-1,1}){
            for(int u=2;u<=8;u++)put(u*s,1,23,Milkglass.TILE);
            put(s*3,2,23,Milkglass.TIN);
            put(s*4,2,23,Milkglass.CULTURE);
            put(s*5,2,23,Milkglass.VAT);
            put(s*6,2,23,Milkglass.PRESS);
            put(s*7,2,23,Milkglass.RACK);
            for(int u:new int[]{3,5,9}){
                put(s*u,0,15,LIGHT);
                put(s*u,1,15,Milkglass.BED.defaultBlockState().setValue(MoonDairy.AGE,(u+1)/3));
            }
            put(s*4,1,15,LunarMaterials.LAMP);
        }
        // Each side shows a different entry. Leave the center free so the
        // judge and the prize can both be reached from the top step.
        for(int s:new int[]{-1,1}){
            for(int x=1;x<=3;x++)put(s*x,4,-24,Milkglass.TILE);
            put(s*2,5,-24,CheeseFair.CASE.defaultBlockState()
                .setValue(StationFittings.FACE,Direction.SOUTH).setValue(CheeseFair.DISPLAY,s<0 ? 2 : 3));
            put(s*3,5,-24,LunarMaterials.LAMP);
            put(s*2,6,-24,s<0 ? Milkglass.PLUSH.defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH)
                : LunarMaterials.potted(timber.flower).defaultBlockState());
        }
        put(1,5,-24,CheeseFair.DESK);
        put(2,4,-22,MarketOrders.CART.defaultBlockState().setValue(StationFittings.FACE,Direction.SOUTH));
        put(-1,5,-24,CheeseFair.BOARD.defaultBlockState().setValue(CheeseFair.SAMPLES,15));
        // Vines hang down from stepped, glazed trellises on both sides of the pens.
        for(int s:new int[]{-1,1}){
            for(int u=12;u<=18;u++){
                int x=s*u;
                for(int z=15;z<=20;z++){
                    int h=8+(z-15)/2;
                    if((u==12 || u==18) && (z==15 || z==20))line(x,2,h,z,POST);
                    put(x,h,z,(u==12 || u==18 || z==15 || z==20) ? WOOD : LunarMaterials.AMBER);
                    if(u%2==1 && z==19)hanging(x,6,h-1,z);
                    if(z==15 && u%2==1)put(x,h-1,z,timber.leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
                }
            }
            for(int z:new int[]{-10,10})for(int u=4;u<=5;u++){
                put(s*u,1,z,LunarGrove.MOSS);
                put(s*u,2,z,u==4 ? LunarTimber.PEAR.flower : LunarTimber.WILLOW.flower);
            }
        }
    }
}
