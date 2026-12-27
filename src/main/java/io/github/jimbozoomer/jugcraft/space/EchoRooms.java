package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;
import static io.github.jimbozoomer.jugcraft.space.TempleCraft.*;
import static net.minecraft.world.level.block.Blocks.AIR;

/** Three public entrances. Keep a solid wall between these streets and
 * the older tidal archive so both activities can be visited independently. */
final class EchoRooms {
    static final BlockPos[] ENTRY={
        new BlockPos(-15,1,-12),new BlockPos(3,1,-16),new BlockPos(-5,7,-22)};
    static final BlockPos[] WALL={
        new BlockPos(-15,-1,-31),new BlockPos(15,-1,-31),new BlockPos(0,-6,-13)};
    static final BlockPos SALT=new BlockPos(-15,-2,-28);
    static final BlockPos STALL=new BlockPos(-6,3,1);
    static final BlockPos HORN=new BlockPos(0,-7,-11);
    static final java.util.List<BlockPos> BALES=java.util.List.of(
        new BlockPos(13,-2,-27),new BlockPos(17,-2,-23),new BlockPos(14,-2,-20));

    static void build(CanalPlan p,int k){
        switch(k){
            case 0 -> bath(p);
            case 1 -> barrow(p);
            case 2 -> theatre(p);
            default -> throw new IllegalArgumentException();
        }
        var wall=WALL[k];
        for(int i=0;i<9;i++){
            var q=wall.offset(i%3-1,i/3,0);
            p.put(q.getX(),q.getY(),q.getZ(),mask(3+k,i));
        }
    }
    private static void bath(CanalPlan p){
        p.fill(-20,-4,-32,-9,2,-20,ASHLAR);
        p.fill(-19,-3,-30,-10,1,-21,AIR);
        p.fill(-19,-2,-31,-10,-2,-31,BRINE);
        // The quiet blue bed lets the pink salt stand out. Light the four corners.
        for(int z=-30;z<=-21;z++)for(int x:new int[]{-20,-10}){
            p.put(x,-2,z,BRINE);
            if(z%4==0)p.put(x,0,z,LAMP);
        }
        for(int x=-17;x<=-13;x++)for(int z=-29;z<=-23;z++){
            boolean edge=x==-17 || x==-13 || z==-29 || z==-23;
            boolean corner=(x==-17 || x==-13) && (z==-29 || z==-23);
            p.put(x,-4,z,corner?LAMP:edge?PLINTH:INDIGO);
        }
        for(int x:new int[]{-18,-12})for(int z:new int[]{-30,-22})p.pillar(x,-3,z,5);
        // Walk in from the west market at street level, past the first
        // salt flat. Carry the tide line down the steps into the bath.
        for(int z=-20;z<=-12;z++){
            int h=Math.max(-4,Math.min(0,z+15));
            p.fill(-17,h-1,z,-13,4,z,BRINE);
            p.fill(-16,h+1,z,-14,3,z,AIR);
            if(z<=-16 && z>=-19){
                for(int x=-16;x<=-14;x++)p.stair(x,h+1,z,Direction.SOUTH);
            }
            for(int x:new int[]{-17,-13})if(z%3==0)p.put(x,h+2,z,LAMP);
            if(z==-12 || z==-20)for(int x=-16;x<=-14;x++)p.put(x,4,z,SUN);
        }
        // Terraced banks break up the cut into the hillside.
        for(int side:new int[]{-1,1})for(int i=0;i<3;i++){
            int x=-15+side*(3+i),h=3-i;
            p.fill(x,0,-13,x,h,-11,ASHLAR);
            p.put(x,h,-11,HALF);
            p.put(x,h-1,-11,i==1?LAMP:BRINE);
            p.put(x,h,-12,BRINE);
        }
        for(int x=-16;x<=-14;x++)for(int z=-11;z<=-8;z++)p.put(x,0,z,PAVER);
        for(int x:new int[]{-17,-13}){
            p.put(x,1,-11,BRINE);
            p.put(x,2,-11,RiverWork.PAN.defaultBlockState().setValue(RiverWork.CRUST,1));
        }
        for(int[] q:new int[][]{{-15,-28},{-18,-24},{-12,-26},{-15,-22}}){
            p.put(q[0],-3,q[1],BRINE);
            p.put(q[0],-2,q[1],RiverWork.PAN.defaultBlockState().setValue(RiverWork.CRUST,2));
        }
    }
    private static void barrow(CanalPlan p){
        // Beneath the bright tower a long, dark boat chamber holds a row
        // of empty berths. Enter between the second and third berths.
        p.fill(9,-4,-32,20,2,-17,PLINTH);
        p.fill(10,-3,-30,19,1,-18,AIR);
        for(int z=-30;z<=-18;z+=4){
            for(int x:new int[]{10,19}){
                p.pillar(x,-3,z,5);
                p.put(x,0,z,LAMP);
            }
            p.fill(11,1,z,18,1,z,HEM);
            for(int x:new int[]{11,18}){
                p.fill(x,-3,z,x,-3,z+1,GlassCut.KILN);
                p.put(x,-2,z,SUN);
            }
        }
        for(int z=-30;z<=-18;z++)for(int x:new int[]{12,17})p.put(x,-4,z,z%4==0?LAMP:SUN);
        for(int x:new int[]{12,18})p.fill(x,-1,-31,x,1,-31,LOTUS);
        // A side slipway descends from the street between the towers.
        p.fill(2,1,-17,2,3,-15,AIR);
        p.fill(2,0,-17,2,0,-15,SUN);
        for(int x=3;x<=11;x++){
            int h=-Math.clamp(x-4,0,4);
            p.fill(x,h-1,-18,x,3,-14,PLINTH);
            p.fill(x,h+1,-17,x,2,-15,AIR);
            if(x>4 && x<=8)for(int z=-17;z<=-15;z++)p.stair(x,h+1,z,Direction.WEST);
            if(x%2==1)for(int z:new int[]{-18,-14})p.put(x,h+2,z,LAMP);
        }
        p.fill(9,-3,-18,11,0,-17,AIR);
        p.fill(9,-4,-18,11,-4,-17,SUN);
        // The tattered pennant still hangs from a stump of the mast.
        // One cargo remains aboard and the others washed into the berths.
        p.put(13,-3,-29,RiverWork.BOW);
        for(int z=-28;z<=-25;z++)p.put(13,-3,z,RiverWork.DECK);
        p.put(13,-3,-24,RiverMarket.facing(RiverWork.BOW,Direction.SOUTH));
        p.put(13,-2,-26,RiverWork.FLAG);
        p.put(17,-3,-23,HEM);
        p.put(14,-3,-20,GlassCut.KILN);
        for(var q:BALES)p.put(q.getX(),q.getY(),q.getZ(),RiverWork.BALE);
        // A low repair stall at the west edge of the open square. Each
        // length of fringe is independent and stays mended for later crews.
        for(int x=-9;x<=-3;x++){
            for(int z=1;z<=3;z++)p.put(x,4,z,z==1?HEM:INDIGO);
            if(x==-9 || x==-3)for(int z:new int[]{1,3})p.pillar(x,1,z,4);
            else p.put(x,3,1,RiverWork.AWNING.defaultBlockState().setValue(RiverWork.MENDED,x==-8 || x==-4));
        }
        for(int x=-8;x<=-4;x++)p.put(x,1,3,ASHLAR);
        p.put(-6,2,3,LAMP);
        p.put(-8,2,3,RiverWork.BALE);
    }
    private static void theatre(CanalPlan p){
        p.fill(-7,-9,-14,7,-2,-4,RedArchive.INK);
        for(int x=-6;x<=6;x++)for(int z=-13;z<=-5;z++){
            if(Math.abs(x)+Math.abs(z+9)>9)continue;
            p.fill(x,-8,z,x,-3,z,AIR);
            if(Math.abs(x)>4)p.put(x,-8,z,ASHLAR);
            p.put(x,-9,z,Math.abs(x)==4?LOTUS:PAVER);
            if(Math.abs(x)==3 && z%3==0)p.put(x,-2,z,LAMP);
        }
        p.fill(-2,-8,-13,2,-3,-13,PLINTH);
        for(int x:new int[]{-3,3}){
            p.pillar(x,-8,-13,6);
            p.put(x,-5,-13,LAMP);
        }
        // From the west aisle, walk down beside the stage. The last
        // treads open directly into the audience behind the front benches.
        for(int i=0;i<14;i++){
            int z=-21+i,h=6-i;
            p.fill(-5,h-1,z,-4,h+4,z,PLINTH);
            p.fill(-5,h+1,z,-4,h+4,z,AIR);
            for(int x=-5;x<=-4;x++)p.stair(x,h,z,Direction.NORTH);
            if(i%3==0)p.put(-6,h+2,z,LAMP);
        }
        p.fill(-5,-8,-7,-3,-5,-7,AIR);
        p.fill(-5,-9,-7,-3,-9,-7,PAVER);
        p.fill(-5,7,-23,-4,10,-21,AIR);
        p.fill(-5,6,-23,-4,6,-22,LOTUS);
        for(int x:new int[]{-6,-3})p.put(x,7,-22,LAMP);
        p.fill(-2,-8,-12,2,-8,-11,SUN);
        p.put(0,-7,-11,RiverWork.HORN);
        for(int z:new int[]{-9,-7})for(int x:new int[]{-2,-1,1,2})
            p.stair(x,-8,z,Direction.SOUTH);
        for(int x:new int[]{-2,2})p.put(x,-5,-13,LAMP);
    }
}
