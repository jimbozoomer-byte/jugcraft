package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.town.TownBuilder;
import java.util.Arrays;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.LunarMaterials.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.ROCK;

/**
 * North of the checkpoint, the old roofs point down into a basalt bowl.
 * A stair and a service ladder lead out of the sump. The high western loft
 * is accessible without starting a fight. All coordinates are relative to
 * the heart at street height. Only this chunk's natural rock is changed.
 */
final class InvertedPlan {
    static final int NORTH=58, BASE=-5, EDGE=25, ENTRY=NORTH-20;
    private static final int WIDTH=2*EDGE+1;
    private static final int[] SIGNS={-1,1};
    private static final LunarTimber WOOD=LunarTimber.SPIRE;
    private static final Block AIR=Blocks.AIR;
    private static final class Hall {
        static final InvertedPlan PLAN=new InvertedPlan();
    }
    private final BlockState[][] columns=new BlockState[WIDTH*(EDGE+ENTRY+1)][];

    static boolean place(LunarDistricts districts,WorldGenLevel w,ChunkPos chunk,BlockPos origin){
        var parent=districts.nearby(w.getSeed(),origin.south(NORTH));
        if(parent.kind()!=Kind.GATE)return false;
        var c=parent.center().north(NORTH);
        int x0=chunk.x()<<4,z0=chunk.z()<<4;
        if(x0>c.getX()+EDGE || x0+15<c.getX()-EDGE || z0>c.getZ()+ENTRY || z0+15<c.getZ()-EDGE)return false;
        var model=Hall.PLAN;
        boolean[] touched={false},free={true};
        var p=new BlockPos.MutableBlockPos();
        TownBuilder.eachColumn(chunk,c,(wx,wz,x,z)->{
            if(!free[0])return;
            var col=model.column(x,z);
            if(col==null || inGate(x,z))return;
            touched[0]=true;
            for(int i=0;i<col.length;i++){
                if(!ChoirField.natural(w,p.set(wx,STREET+BASE+i,wz))){
                    free[0]=false;
                    return;
                }
            }
        });
        if(!touched[0] || !free[0])return false;
        TownBuilder.eachColumn(chunk,c,(wx,wz,x,z)->{
            var col=model.column(x,z);
            if(col==null || inGate(x,z))return;
            for(int i=0;i<col.length;i++){
                w.setBlock(new BlockPos(wx,STREET+BASE+i,wz),col[i],Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        return true;
    }
    private static boolean inGate(int x,int z){return x*x+(z-NORTH)*(z-NORTH)<=RADIUS*RADIUS;}
    // The arch replaces part of the orchard. Compose it before joining the
    // district's edges so placement, walkable paths and fittings all agree.
    static void connect(LunarPlan gate){
        for(int z=-RADIUS;z<=ENTRY-NORTH;z++)for(int x=11;x<=15;x++){
            if(gate.column(x,z)==null)continue;
            var col=Hall.PLAN.column(x,z+NORTH);
            for(int y=0;y<=5;y++)gate.put(x,y,z,col[y-BASE]);
        }
    }
    private int index(int x,int z){return (z+EDGE)*WIDTH+x+EDGE;}
    private BlockState[] column(int x,int z){
        return Math.abs(x)>EDGE || z< -EDGE || z>ENTRY ? null : columns[index(x,z)];
    }
    private void put(int x,int y,int z,BlockState s){
        var col=column(x,z);
        if(col!=null && y>=BASE && y-BASE<col.length-1)col[y-BASE]=s;
    }
    private void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
    private void line(int x,int low,int high,int z,Block b){for(int y=low;y<=high;y++)put(x,y,z,b);}
    private void deck(int x1,int x2,int h,int z1,int z2,Block b){
        for(int z=z1;z<=z2;z++)for(int x=x1;x<=x2;x++)put(x,h,z,b);
    }
    private void stair(int x,int y,int z,Direction high,boolean inverted){
        put(x,y,z,TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,high)
                .setValue(StairBlock.HALF,inverted ? Half.TOP : Half.BOTTOM));
    }
    private void lantern(int x,int y,int z,int top) {
        line(x,y+1,top,z,CHAIN);
        put(x,y,z,LAMP.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
    }

    private InvertedPlan(){
        hollow();
        gallery();
        skyline();
        belfry();
        arena();
        bridge();
    }

    // Leave a solid crown even under the lower ridges of the surface.
    private void hollow(){
        for(int z=-EDGE;z<=ENTRY;z++)for(int x=-EDGE;x<=EDGE;x++){
            int r=x*x+z*z;
            boolean tunnel=z>=17 && x>=11 && x<=15;
            if(r>EDGE*EDGE && !tunnel)continue;
            int salt=Math.floorMod(x*61+z*97+x*z*3,43);
            int wall=Math.max(0,r-410)/29;
            int top=r>625 ? 7 : 25-wall-salt%3;
            var col=columns[index(x,z)]=new BlockState[top-BASE+1];
            Arrays.fill(col,AIR.defaultBlockState());
            line(x,BASE,BASE+1,z,ROCK);
            put(x,top,z,ROCK);
            if(r>625){line(x,BASE,-1,z,ROCK);continue;}
            if(r>=567){
                line(x,BASE,top-1,z,ROCK);
                for(int i=0;i<3;i++)put(x,i*6+salt%3,z,i==1 ? CUT : BRICK);
                if(salt<6)line(x,6,9,z,Spaceflight.SELENITE);
            }else{
                int ledge=BASE+1+Math.max(0,r-340)/45;
                line(x,BASE+1,ledge,z,salt<12 ? CUT : ROCK);
                if(salt%7==0)put(x,ledge,z,salt<11 ? LIGHT : Spaceflight.SELENITE);
                int ribs=Math.abs(x)<2 || Math.abs(z)<2 || Math.abs(Math.abs(x)-Math.abs(z))==0 ? 2 : 0;
                line(x,top-2-ribs,top-1,z,ASHLAR);
                if(ribs>0)put(x,top-2-ribs,z,salt%5==0 ? LIGHT : BRASS);
            }
        }
    }

    private void bridge(){
        // The arch begins just east of the old redoubt, behind the rift spire tree.
        for(int z=17;z<=ENTRY;z++){
            boolean arch=z==ENTRY || z==18 || z%5==2;
            for(int x=11;x<=15;x++){
                boolean wall=x==11 || x==15;
                put(x,-1,z,BRICK);
                put(x,0,z,x==13 ? (arch ? INLAY : IVORY) : BRICK);
                line(x,1,5,z,wall ? (arch ? WOOD.stripped : CUT) : AIR);
                put(x,5,z,arch ? BRASS : BRICK);
                if(arch && wall)put(x,3,z,LIGHT);
                if(arch && Math.abs(x-13)==1)stair(x,4,z,x==12 ? Direction.WEST : Direction.EAST,true);
            }
        }
        for(int z=13;z<=18;z++)for(int x=11;x<=15;x++){
            put(x,0,z,WOOD.planks);
            line(x,1,5,z,AIR);
        }
        for(int x=-17;x<=15;x++){
            for(int z=13;z<=16;z++){
                put(x,-1,z,WOOD.stripped);
                put(x,0,z,z==14 || z==15 ? IVORY : PATINA);
            }
            if(x%4==0 && Math.abs(x)>3){
                line(x,BASE,0,16,BRICK);
                put(x,1,16,BLUE_LAMP);
            }
        }
        for(int z=9;z<=14;z++)for(int x=-2;x<=2;x++){
            put(x,-1,z,CUT);
            put(x,0,z,Math.abs(x)==2 ? BRASS : x==0 ? INLAY : IVORY);
        }
        // Ascent from the pit, immediately beside the main span.
        for(int i=BASE+2;i<=0;i++)for(int x=-7;x<=-5;x++){
            line(x,BASE,i-1,12+i,BRICK);
            stair(x,i,12+i,Direction.SOUTH,false);
        }
        for(int x=10;x<=14;x++)put(x,0,0,BRASS);
        line(15,BASE,0,0,BRICK);
        for(int y=BASE+2;y<=1;y++)put(14,y,0,WOOD.ladder.defaultBlockState().setValue(LadderBlock.FACING,Direction.WEST));
        put(15,1,0,BRICK);
        put(15,2,0,LAMP);
    }

    private void arena(){
        for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++){
            int r=x*x+z*z;
            if(r>100)continue;
            boolean rim=r>81;
            line(x,-3,-2,z,BRICK);
            put(x,-1,z,r>=68 ? LIGHT : CUT);
            Block tile=r>25 ? PAVERS : ASHLAR;
            if(r>16 && r<=25)tile=BRASS;
            if(x==0)tile=IVORY;
            if(rim)tile=LIGHT;
            put(x,0,z,tile);
            if(r<=4)line(x,BASE,-3,z,BRICK);
        }
        put(0,0,0,InvertedChoir.HEART);
        put(0,0,8,InvertedChoir.ROSTRUM);
    }

    private void gallery(){
        // The old upper street surrounds the pit. Inverted window bays light
        // one another through the gallery instead of repeating a ring of posts.
        for(int x=-22;x<=22;x++)for(int z=-22;z<=22;z++){
            int r=x*x+z*z;
            if(r<225 || r>405)continue;
            put(x,-1,z,BRICK);
            put(x,0,z,r<250 || r>370 ? PATINA : (x*z%13==0 ? MOSAIC : WOOD.planks));
            if(r<260 && Math.floorMod(x*3+z,13)==0)put(x,1,z,BLUE_LAMP);
        }
        for(int x=-16;x<=16;x++)for(int z=-18;z<=-15;z++){
            if(x*x+z*z>520)continue;
            put(x,-1,z,ASHLAR);
            put(x,0,z,z==-15 ? IVORY : CUT);
        }
        // A long fan of mineral pipes over the northern bandstand.
        for(int i=-9;i<=9;i++){
            int z=-19+i*i/24;
            int h=7+(9-Math.abs(i))/2+Math.floorMod(i,3);
            line(i,-5,0,z,BRICK);
            line(i,1,h,z,(i&1)==0 ? BRASS : PATINA);
            put(i,1,z,LIGHT);
            put(i,h-1,z,BLACK);
            put(i,h,z,BRASS);
            if((i&1)==0){
                put(i,4,z+1,TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
                put(i,3,z+1,LIGHT);
            }
        }
    }
    private void skyline(){
        // Suspended houses. Each building hangs from two transverse joists.
        // Lower eaves, shutters and the ridge all face into the pit.
        house(-11,-11,6,3,TILE,TEAL);
        house(11,-12,4,3,CUT,AMBER);
        house(16,-4,8,2,TILE,RED);
        house(15,7,5,3,REGOLITH,AMBER);
        house(-14,8,8,3,TILE,TEAL);
        house(-6,14,10,2,REGOLITH,RED);
        house(5,14,9,2,CUT,AMBER);
        for(int x:new int[]{-10,10})for(int z:new int[]{-7,5}){
            int low=z<0 ? 8 : 11;
            line(x,low,23,z,CHAIN);
            put(x,low+1,z,BRASS);
            put(x,low,z,LIGHT);
            put(x,low-1,z,BRASS);
            put(x,low-2,z,CHAIN);
        }
    }
    private void house(int cx,int cz,int ridge,int half,Block cap,Block glass){
        int eave=ridge+half+1, base=eave+5;
        for(int dx=-half;dx<=half;dx++)for(int dz=-2;dz<=2;dz++){
            int x=cx+dx,z=cz+dz;
            boolean side=Math.abs(dx)==half, end=Math.abs(dz)==2;
            put(x,base,z,WOOD.planks);
            if(!side && !end)continue;
            if(Math.abs(dx)==half && end){
                line(x,eave,base,z,WOOD.stripped);
                line(x,base+1,25,z,CHAIN);
                put(x,base+1,z,BRASS);
                continue;
            }
            line(x,ridge+Math.abs(dx)+1,base-1,z,IVORY);
            if(dx%2==0 && end || dz==0 && side){
                put(x,eave+1,z,glass);
                put(x,eave+2,z,LIGHT);
                put(x,eave+3,z,glass);
            }
            put(x,base-1,z,WOOD.planks);
        }
        for(int dz=-3;dz<=3;dz++)for(int dx=-half-1;dx<=half+1;dx++){
            int x=cx+dx,z=cz+dz,h=ridge+Math.abs(dx);
            if(dx==0)put(x,h,z,BRASS);
            else stair(x,h,z,dx<0 ? Direction.WEST : Direction.EAST,true);
            put(x,h+1,z,cap);
        }
        // A single penthouse chimney hanging lower than the gable.
        line(cx+1,ridge-1,ridge+2,cz-1,BRICK);
        put(cx+1,ridge-1,cz-1,REGOLITH);
        for(int s:SIGNS){
            int z=cz+s*3;
            for(int x=cx-half;x<=cx+half;x++)put(x,base,z,WOOD.stripped);
            for(int x:new int[]{cx-half,cx+half})line(x,base+1,24,z,WOOD.log);
        }
    }

    private void belfry(){
        // Cross the west gallery at street height. The former bell hoist
        // now serves as a ladder up to the roof's underside.
        for(int y:new int[]{0,5,10,15}){
            deck(-20,-14,y,-5,3,WOOD.planks);
            for(int x=-20;x<=-14;x++){
                put(x,y,-5,BRASS);
                put(x,y,3,BRASS);
            }
        }
        for(int x:new int[]{-20,-14})for(int z:new int[]{-5,3}){
            line(x,-4,22,z,WOOD.stripped);
            for(int y:new int[]{3,8,13})put(x,y,z,LIGHT);
        }
        for(int y=1;y<=11;y++){
            put(-19,y,-1,BRICK);
            put(-18,y,-1,WOOD.ladder.defaultBlockState().setValue(LadderBlock.FACING,Direction.EAST));
        }
        // Leave the landing above each rung clear. A second open pier looks
        // down on the fighting floor and can be seen from the entrance.
        for(int y:new int[]{5,10})for(int x=-17;x<=-12;x++){
            for(int z=-2;z<=0;z++){
                put(x,y,z,TILE);
                if(z!=-1 && x>=-13)put(x,y+1,z,PATINA);
            }
        }
        for(int z:new int[]{-4,2})lantern(-16,12,z,14);
        put(-15,10,-1,BRASS);
        put(-15,11,-1,InvertedChoir.FOUNDRY);
        for(int z:new int[]{-4,2}){
            line(-19,11,14,z,TEAL);
            put(-19,12,z,LIGHT);
        }
    }
}
