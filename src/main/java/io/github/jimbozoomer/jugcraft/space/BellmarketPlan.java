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

/** Bellmarket follows a forked stream. The high bell tower marks the refuge
 * bank. Low docks on the opposite bank leave a clear view of the stage. */
final class BellmarketPlan extends LunarPlan {
    BellmarketPlan(){super(Kind.BELL);}

    @Override Block ground(int x,int z){
        if(Math.abs(x)<=2 || Math.abs(z)<=1)return Math.floorMod(x+z,7)==0 ? INLAY : ASHLAR;
        if(Math.abs(x)<6)return SLATE;
        return Math.abs(x)<15 ? CHALK : DARK;
    }

    @Override void build(){
        water();
        hall();
        house(-1,-7,9,true);
        house(1,7,7,false);
        dock(1,-7);
        dock(-1,7);
        for(int s:SIDES){
            if(s<0)curds(s);
            for(int z:new int[]{-7,7})counter(s,z);
        }
        shellfishBeds();
        boatShed();
        landingStage();
        stage();
        bells();
        refuge();
        gallery();
    }

    private void shellfishBeds(){
        // One keeper can reach every basket from the central jetty. The opening
        // beside the bridge feeds both beds from the canal at the same water level.
        for(int x=9;x<=20;x++)for(int z=13;z<=19;z++){
            pool(x,z);
            put(x,-2,z,z==14 || z==19 ? LunarMaterials.MOSAIC : SLATE);
        }
        for(int x=9;x<=21;x++){
            for(int z:new int[]{12,20})put(x,0,z,timber.slab);
            put(x,0,15,WOOD);
        }
        for(int z=12;z<=20;z++)if(z<16 || z>18)put(21,0,z,WOOD);
        // An uninterrupted three-block slip for loaded skiffs. The crew can
        // sell to the keeper across the open end without lifting the cargo.
        for(int x=7;x<=21;x++)for(int z=16;z<=18;z++)pool(x,z);
        for(int x:new int[]{12,15,18}){
            for(int z:new int[]{14,19}){
                put(x,-2,z,LIGHT);
                put(x,-1,z,Bellwater.stocked(x==12 ? 3 : z==14 ? 1 : 2));
            }
        }
        for(int z:new int[]{12,20}){
            put(9,0,z,POST);
            put(9,1,z,LunarMaterials.LAMP);
            for(int x:new int[]{19,22}){
                put(x,0,z,Bellwater.TILE);
                line(x,1,x==19 ? 3 : 5,z,timber.fence);
            }
        }
        // The scalloped awning faces the water. Behind it, alternating cloth
        // and a skylight illuminate the sorting surface from above.
        for(int z=12;z<=20;z++){
            put(18,3,z,facing(awning(Kind.BELL),Direction.WEST));
            put(19,4,z,z==12 || z==20 ? POST : timber.slab);
            put(20,4,z,z%3==0 ? LunarMaterials.TEAL : LunarMaterials.PEARL);
            stair(21,4,z,LunarMaterials.TILE_STAIRS,Direction.EAST);
            put(22,5,z,LunarMaterials.TILE_SLAB);
        }
        var tabletop=timber.slab.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP);
        for(int z=13;z<=17;z++){
            put(22,0,z,z>=16 ? timber.slab : WOOD);
            if(z==13)put(22,1,z,Bellwater.TILE);
            else if(z>=15)put(22,1,z,AIR);
            else put(22,1,z,tabletop);
        }
        for(int z=13;z<=17;z++){
            put(23,0,z,WOOD);
            put(23,1,z,AIR);
            put(23,2,z,AIR);
        }
        put(22,2,14,Bellwater.CHOWDER);
        put(23,1,17,Bellwater.TRAY);
        put(22,2,13,LunarMaterials.potted(timber.flower));
        hanging(20,2,3,12);
        hanging(20,2,3,20);
    }

    private int channel(int s,int z){
        int bend=Math.max(0,4-Math.abs(z+(s<0 ? 4 : -5))/2);
        return s*(7+bend);
    }

    private void pool(int x,int z){
        put(x,-2,z,Math.floorMod(x+3*z,8)==0 ? LIGHT : LunarMaterials.MOSAIC);
        put(x,-1,z,Blocks.WATER);
        put(x,0,z,AIR);
    }

    private void water(){
        // All channels are one block below street level, including under
        // the footbridges. A stepped bank lets a fallen visitor walk out.
        for(int x=-10;x<=10;x++){
            for(int z=16;z<=18;z++)pool(x,z);
            pool(x,26);
            if(Math.abs(x)==10)for(int z=19;z<=25;z++)pool(x,z);
        }
        for(int s:SIDES){
            for(int z=-13;z<=17;z++){
                int mid=channel(s,z);
                for(int dx=-1;dx<=1;dx++)pool(mid+dx,z);
                if(z<16){
                    put(mid-2,0,z,SLATE);
                    put(mid+2,0,z,SLATE);
                }
                if(z%4==0 && z<16)step(mid+s,-1,z,s>0 ? Direction.EAST : Direction.WEST);
            }
            for(int z:new int[]{-8,0,8}){
                int mid=channel(s,z);
                for(int dx=-3;dx<=3;dx++){
                    floor(mid+dx,mid+dx,0,z-1,z+1,WOOD);
                    for(int dz:SIDES){
                        int edge=z+2*dz;
                        if(Math.abs(dx)==3){
                            line(mid+dx,-1,1,edge,POST);
                            put(mid+dx,2,edge,LunarMaterials.LAMP);
                        } else if(Math.abs(dx)<=2){
                            put(mid+dx,0,edge,WOOD);
                            put(mid+dx,1,edge,timber.fence);
                        }
                    }
                }
            }
            int x=s*4;
            floor(x-1,x+1,0,15,19,WOOD);
            for(int z:new int[]{15,19}){
                put(x,0,z,BAND);
                put(x+s,1,z,LunarMaterials.LAMP);
            }
            for(int z:new int[]{-17,-15}){
                put(s*12,1,z,SLATE);
                put(s*12,2,z,LunarMaterials.potted(timber.flower));
            }
        }
    }

    private void landingStage(){
        // A little flat-bottomed willow punt moored behind the porter's shop.
        // Its recessed hull and thwarts sit in a slip between two narrow docks.
        for(int x=-25;x<=-15;x++)for(int z=-1;z<=2;z++)pool(x,z);
        for(int z:new int[]{-2,3}){
            floor(-25,-15,0,z,z,WOOD);
            for(int x:new int[]{-25,-15}){
                line(x,1,4,z,POST);
                put(x,5,z,LunarMaterials.TILE_SLAB);
            }
        }
        for(int x=-25;x<=-15;x++){
            for(int z=-2;z<=3;z++)put(x,5,z,LunarMaterials.TILE_SLAB);
            if(x%5==0)hanging(x,3,4,0);
        }
        for(int x=-23;x<=-17;x++){
            put(x,-1,0,WOOD);
            stair(x,0,-1,timber.stairs,Direction.NORTH);
            stair(x,0,1,timber.stairs,Direction.SOUTH);
            if(x%2==0)put(x,0,0,timber.slab);
        }
        for(int x:new int[]{-24,-16}){
            put(x,-1,0,POST);
            put(x,0,0,WOOD);
        }
        put(-24,1,0,LunarMaterials.LAMP);
        // Short willow cuttings, benches and lamps mark the two quays. Leave
        // the direct walking routes between bridgeheads and counters clear.
        for(int s:SIDES)for(int z:new int[]{-4,5}){
            int x=s*4;
            for(int dz=-1;dz<=1;dz++){
                put(x,1,z+dz,LunarGrove.MOSS);
                put(x,2,z+dz,dz==0 ? timber.sapling : timber.flower);
                stair(x-s,1,z+dz,timber.stairs,s<0 ? Direction.WEST : Direction.EAST);
            }
            put(x,1,z+2,POST);
            put(x,2,z+2,LunarMaterials.LAMP);
        }
    }

    private void hall(){
        for(int y=1;y<=3;y++)floor(-10,10,y,-26,-17,y==3 ? ASHLAR : SLATE);
        flight(-3,3,-14);
        floor(-2,2,4,-25,-24,BAND);
        for(int x=-1;x<=1;x++)step(x,4,-23,Direction.NORTH);
        put(0,5,-24,crest);
        put(0,6,-24,LIGHT);
        for(int x=-5;x<=5;x++){
            int u=Math.abs(x),eave=14-Math.max(0,u-1);
            line(x,4,eave,-26,IVORY);
            line(x,Math.max(4,9-u),eave,-18,CHALK);
            for(int z=-27;z<=-17;z++){
                put(x,eave,z,z==-17 ? BAND : WOOD);
                if(u<=1)put(x,eave+1,z,LunarMaterials.PATINA);
                else stair(x,eave+1,z,LunarMaterials.TILE_STAIRS,x>0 ? Direction.WEST : Direction.EAST);
            }
            if(u>=2){
                int high=6+(5-u)*2;
                line(x,4,high,-25,u%2==0 ? LunarMaterials.BRASS : POST);
                put(x,high,-25,LIGHT);
            }
            if(u==4)for(int z:new int[]{-18,-22,-26})line(x,4,eave-1,z,POST);
        }
        for(int x=-3;x<=3;x++)for(int y=8;y<=14;y++)
            put(x,y,-18,Math.abs(x)+Math.abs(y-11)==6 ? CHALK : BAND);
        rose(0,11,-18);
        for(int side:SIDES){
            hanging(side*2,8,12,-22);
            for(int u=4;u<=10;u++){
                int x=side*u;
                put(x,2,-17,u%3==0 ? INLAY : CHALK);
                put(x,1,-16,LunarGrove.MOSS);
                put(x,2,-16,u%3==0 ? LunarMaterials.LAMP : timber.flower);
            }
        }
        // A low tiled listening gallery and open arcade on the east.
        for(int z=-26;z<=-18;z++){
            line(10,4,8,z,z%3==0 ? POST : LunarMaterials.TEAL);
            for(int x=5;x<=11;x++){
                int y=10-(x-5)/3;
                put(x,y,z,WOOD);
                put(x,y+1,z,LunarMaterials.TILE_SLAB);
            }
            if(z%3==0)lamp(8,8,z);
        }
        for(int x=5;x<=10;x++)line(x,4,8,-26,x%2==0 ? CHALK : timber.shelf);
        for(int x:new int[]{5,9}){
            line(x,4,8,-18,POST);
            put(x,5,-17,crest);
        }
        // The tower rises out of the sealed refuge. Its open belfry can be
        // seen all the way down the western canal.
        floor(-10,-5,8,-26,-18,LunarMaterials.TILE);
        for(int y=9;y<=12;y++)for(int x=-10;x<=-6;x++)for(int z=-23;z<=-19;z++)
            if(x==-10 || x==-6 || z==-23 || z==-19)
                put(x,y,z,(x==-8 || z==-21) && y!=9 ? LunarMaterials.TEAL : IVORY);
        floor(-11,-5,13,-24,-18,BAND);
        for(int x:new int[]{-10,-6})for(int z:new int[]{-23,-19})line(x,9,16,z,POST);
        floor(-11,-5,17,-24,-18,LunarMaterials.TILE);
        floor(-10,-6,18,-23,-19,LunarMaterials.PATINA);
        floor(-9,-7,19,-22,-20,LunarMaterials.TILE);
        put(-8,20,-21,LIGHT);
        put(-8,21,-21,LunarMaterials.FINIAL);
        put(-8,16,-21,LunarMaterials.BRASS);
        floor(-9,-7,15,-22,-20,LunarMaterials.BRASS);
        put(-8,14,-21,LIGHT);
    }

    private void house(int s,int z,int eave,boolean charts){
        // Jettied upper floor with a walkable balcony and a supported ladder.
        Direction out=s>0 ? Direction.WEST : Direction.EAST;
        for(int u=14;u<=24;u++)for(int dz=-4;dz<=4;dz++){
            int x=s*u,v=Math.abs(dz),p=z+dz;
            boolean end=u==16 || u==23;
            if(u>=16 && u<=23 && v<=3){
                put(x,0,p,WOOD);
                if(v==3 && end)line(x,1,eave,p,POST);
                else if(u==23 || v==3 && u!=18){
                    line(x,1,4,p,charts ? timber.shelf : WOOD);
                    if(u==23 && v<2)put(x,3,p,LIGHT);
                }
            }
            if(v<=3 && u<=23)put(x,5,p,WOOD);
            if(u==14 && v<=3)put(x,6,p,v==0 ? crest : timber.fence);
            if(v==3 && u==14)line(x,1,5,p,POST);
            if(v==3 && u==15)put(x,6,p,timber.fence);
            if(u==15 && v<=2)put(x,4,p,WOOD);
            int run=charts ? v : Math.abs(u-19);
            int y=eave+5-run;
            if(u>=16 && u<=23 && v<=3 && (end || v==3)){
                line(x,6,y-1,p,end && v==3 ? POST : CHALK);
                if((end && v==2) || (v==3 && u%3==0))line(x,7,8,p,LunarMaterials.TEAL);
                if(u==16 && v==0)line(x,6,7,p,AIR);
            }
            if(u>=15){
                put(x,y,p,u==15 || v==4 ? POST : WOOD);
                if(run==0)put(x,y+1,p,LunarMaterials.PATINA);
                else stair(x,y+1,p,LunarMaterials.TILE_STAIRS,charts ?
                        (dz>0 ? Direction.NORTH : Direction.SOUTH) : (u>19 ? out : out.getOpposite()));
            }
        }
        for(int h=1;h<=6;h++)put(s*22,h,z+2,timber.ladder.defaultBlockState().setValue(LadderBlock.FACING,out));
        int chimney=charts ? eave+3 : eave+2;
        line(s*22,chimney-1,chimney+3,z-2,SLATE);
        put(s*22,chimney+4,z-2,LunarMaterials.TILE_SLAB);
        hanging(s*19,3,4,z);
        hanging(s*19,8,eave+4,z);
        put(s*19,1,z-2,charts ? timber.mapTable : timber.workbench);
        put(s*19,2,z-2,charts ? facing(MAP,out) : MoonDairy.AGED.defaultBlockState());
        for(int dz:SIDES){
            // A projecting lintel, framed shutters and a roof vent break up
            // the plaster. Keep the balcony door and ladder well clear.
            put(s*15,7,z+dz,POST);
            put(s*15,8,z+dz,POST);
            put(s*15,6,z+dz*2,LunarGrove.MOSS);
            put(s*15,7,z+dz*2,timber.flower);
            put(s*18,6,z+2*dz,timber.shelf);
            put(s*18,7,z+2*dz,LunarMaterials.LAMP);
            put(s*14,7,z+3*dz,LunarMaterials.LAMP);
        }
    }

    private void dock(int s,int z){
        // Shallow stalls with a striped sail, stock along the rock and open sides.
        for(int u=15;u<=22;u++)for(int dz=-3;dz<=3;dz++){
            int x=s*u,p=z+dz;
            put(x,0,p,WOOD);
            int h=5+Math.min(2,(u-15)/2);
            if(Math.abs(dz)==3 && (u==15 || u==21))line(x,1,h,p,POST);
            put(x,h,p,Math.abs(dz)==3 ? POST : dz%2==0 ? LunarMaterials.SEA : LunarMaterials.PEARL);
            if(u==17 || u==19)put(x,h-1,p,dz%2==0 ? LunarMaterials.SEA : LunarMaterials.PEARL);
            if(u==15)put(x,4,p,WOOD);
            if(u==21 && Math.abs(dz)<=2){
                put(x,1,p,timber.shelf);
                put(x,2,p,dz==0 ? crest : LunarMaterials.LAMP);
            }
        }
        put(s*19,1,z-2,timber.workbench);
        hanging(s*18,3,5,z);
    }

    // The eastern shed, slip and both landings fit within the same
    // decoration chunk (local x 8..23, z -8..7). Old banks stay paired.
    static final BlockPos SHED = new BlockPos(19,1,-1), QUAY = new BlockPos(13,1,5);
    private void boatShed(){
        var sealed=WillowPost.TIMBER;
        for(int x=9;x<=20;x++)pool(x,-3);
        for(int x=16;x<=22;x++){
            put(x,0,-1,sealed);
            if(x<=20){
                pool(x,-2);
                put(x,0,-4,sealed);
            }
            // A low, asymmetrical lean-to under the striped market sail.
            boolean end=x==16 || x==22;
            var sail=x==17 || x==21 ? LunarMaterials.PEARL : x==19 ? LunarMaterials.OCHRE : LunarMaterials.HONEY;
            beam(x,5,-4,Direction.Axis.X);
            put(x,5,-3,end ? POST : sail);
            put(x,4,-2,end ? POST : x==19 ? LunarMaterials.AMBER : sail);
            put(x,4,-1,end ? POST : sail);
            if(end)stair(x,4,0,timber.stairs,Direction.NORTH);
            else put(x,3,-1,WillowPost.PENNANT);
        }
        for(int x:new int[]{16,22})line(x,1,3,-1,POST);
        for(int z=-4;z<=-2;z++){
            put(21,0,z,sealed);
            line(22,1,3,z,WOOD);
        }
        put(21,2,-3,WallDisplay.facing(WillowPost.SIGN,Direction.WEST));
        put(21,1,-3,timber.workbench);
        put(21,1,-2,LunarMaterials.LAMP);
        put(16,2,0,WallDisplay.facing(WillowPost.SIGN,Direction.SOUTH));
        put(15,2,-1,WallDisplay.facing(WillowPost.SIGN,Direction.WEST));
        put(22,2,0,WallDisplay.facing(WillowPost.SIGN,Direction.SOUTH));
        put(16,3,-1,LunarMaterials.BRASS);
        put(22,3,-1,LunarMaterials.BRASS);
        lamp(17,3,-2);
        lamp(21,3,-2);
        for(int z=3;z<=6;z++)put(13,0,z,sealed);
        for(var p:new BlockPos[]{SHED,QUAY})put(p.getX(),p.getY(),p.getZ(),WillowPost.POST);
    }

    private void stage(){
        floor(-9,9,0,20,25,WOOD);
        for(int x=-9;x<=9;x++){
            line(x,1,5,24,x%3==0 ? POST : LunarMaterials.TEAL);
            put(x,5,24,x%3==0 ? LIGHT : WOOD);
            for(int z=21;z<=25;z++)put(x,5,z,z==21 ? BAND : LunarMaterials.TILE);
            if(Math.abs(x)==9)line(x,1,5,21,POST);
            if(x%3==0)lamp(x,4,21);
        }
        for(int s:SIDES){
            for(int u=2;u<=8;u++)put(s*u,1,23,WOOD);
            for(int u=5;u<=7;u++)put(s*u,2,23,NOTES[u-5]);
        }
    }

    private void refuge(){
        for(int x=-10;x<=-5;x++)for(int z=-26;z<=-18;z++){
            boolean wall=x==-10 || x==-5 || z==-26 || z==-18;
            for(int h=4;h<=6;h++){
                boolean window=h>=5 && x!=-10 && z!=-26 && (z==-18 || x==-5) && (x+z)%3!=0;
                put(x,h,z,wall ? window ? LunarMaterials.CLEAR : h==4 ? CHALK : IVORY : AIR);
            }
            put(x,7,z,x==-8 && z%2==0 ? LIGHT : BAND);
        }
        for(int z=-24;z<=-21;z++)step(-9,4,z,Direction.WEST);
        put(-8,4,-25,CHALK);put(-8,5,-25,AIR_RACK);
        put(-7,4,-25,CHALK);put(-7,5,-25,MAP);
        put(-9,4,-19,LIGHT);
        // Furniture stays inside the pressure shell. A chart, plants and
        // colored inlay soften the stone without making a hidden air leak.
        for(int z=-24;z<=-21;z++){
            put(-10,4,z,BAND);put(-10,6,z,BAND);
            put(-10,5,z,z%2==0 ? crest : INLAY);
            put(-8,4,z,LunarMaterials.RUNNER);
        }
        put(-9,5,-19,LunarMaterials.potted(timber.sapling));
        put(-9,4,-25,timber.shelf);put(-9,5,-25,timber.shelf);
        put(-9,4,-20,CHALK);put(-9,5,-20,LunarMaterials.LAMP);
        for(int x=-4;x<=-2;x++)for(int z=-25;z<=-18;z++)line(x,4,6,z,AIR);

        // Both leaves face the short chamber. The chamber roof and side walls
        // must be full blocks even where they meet an existing decorative arch.
        for(int x=-5;x<=-3;x++){
            for(int z:new int[]{-20,-18}){
                put(x,4,z,CHALK);put(x,5,z,LunarMaterials.CLEAR);put(x,6,z,BAND);
            }
            put(x,6,-19,LIGHT);
        }
        hatch(-5,Direction.EAST);
        hatch(-3,Direction.WEST);
        put(-3,6,-19,Bellmarket.NOTICE);
        put(-5,4,-21,Station.SUPPORT.defaultBlockState().setValue(LifeSupport.FACE,Direction.WEST));
        put(-5,5,-21,StationFittings.GAUGE.defaultBlockState().setValue(StationFittings.FACE,Direction.EAST));

        // Use the same full machine and orientation as hand placement. The
        // master touches the vent. All twelve parts fit in one generating chunk.
        var generator=(LargeMachineBlock)JugcraftMachines.MACHINES.get(MachineKind.COAL_GENERATOR);
        var state=generator.formed(generator.defaultBlockState().setValue(MachineBlock.FACING,Direction.SOUTH));
        var footprint=generator.footprint(state);
        for(int i=0;i<footprint.size();i++){
            var at=footprint.partPos(new BlockPos(-5,4,-22),Direction.SOUTH,i);
            put(at.getX(),at.getY(),at.getZ(),state.setValue(LargeMachineBlock.PART,i));
        }
    }
    private void gallery(){
        // Three full working doors in the east listening gallery. Walk the
        // short loop behind them even when the other two are closed.
        for(int z=-24;z<=-18;z++){
            for(int x=4;x<=8;x++)if(z!=-18)line(x,4,6,z,AIR);
            put(6,6,z,z%2==0 ? BAND : LIGHT);
            if(z%2==0){line(6,4,5,z,IVORY);continue;}
            int i=(z+23)/2;
            var door=Bellmarket.DOORS[i].defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST);
            put(6,4,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));
            put(6,5,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
            put(6,7,z,NOTES[i]);
        }
    }

    private void hatch(int x,Direction direction){
        var state=Station.HATCH.defaultBlockState().setValue(PressureDoor.FACING,direction);
        put(x,4,-19,state.setValue(PressureDoor.HALF,DoubleBlockHalf.LOWER));
        put(x,5,-19,state.setValue(PressureDoor.HALF,DoubleBlockHalf.UPPER));
    }

    private void bells(){
        // Keep the central bay and both approaches walkable.
        put(0,1,23,crest);
        put(0,2,23,Bellmarket.BELL);
        // Three differently pitched bell frames over the south stage. The
        // notes on the stage below are the same playable shapes as the court.
        for(int x:new int[]{-6,0,6}){
            int h=x==0 ? 12 : 10;
            for(int dx:new int[]{-2,2}){
                line(x+dx,6,h,22,POST);put(x+dx,h-1,22,BAND);
            }
            for(int dx=-2;dx<=2;dx++)put(x+dx,h,22,WOOD);
            put(x,h+1,22,crest);put(x,h-1,22,LunarMaterials.CHAIN);
            put(x,h-2,22,LunarMaterials.BRASS);
            for(int dx=-1;dx<=1;dx++)
                put(x+dx,h-3,22,dx==0 ? LIGHT : LunarMaterials.BRASS);
            put(x,h-4,22,LunarMaterials.LAMP.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        }
        for(int s:new int[]{-1,1})for(int z:new int[]{-12,12}){
            int x=s*5;
            put(x,1,z,CHALK);put(x,2,z,CHIME);
        }
    }

}
