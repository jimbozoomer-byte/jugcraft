package io.github.jimbozoomer.jugcraft.space;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import static io.github.jimbozoomer.jugcraft.space.LunarChoir.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Both descents fit in the generating court chunk, even at a border with
 * old terrain. They never run on load. Leave the entire leg out if anything
 * in its path belongs to a different feature. The lifts keep their own locks. */
final class MoonFissure {
    private static final int FLAGS=Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final Map<BlockPos,BlockState> edits=new LinkedHashMap<>();
    private final BlockPos base;

    private MoonFissure(BlockPos base){this.base=base;}
    private void put(int x,int y,int z,Block block){edits.put(base.offset(x,y,z),block.defaultBlockState());}
    private void rung(int x,int y,int z,LunarTimber wood,Direction face){
        edits.put(base.offset(x,y,z),wood.ladder.defaultBlockState().setValue(LadderBlock.FACING,face));
    }
    private void apply(WorldGenLevel w){
        edits.forEach((q,state)->w.setBlock(q,state,FLAGS));
    }

    static int side(BlockPos court){
        return ((court.getX()>>4 ^ court.getZ()>>4)&1)==0 ? 1 : -1;
    }

    // A split at the southern lip, two short climbs and a dogleg inside the
    // vault roof. The glowing seam changes walls at the transfer shelf.
    static void surface(WorldGenLevel w,BlockPos court){
        int side=side(court);
        var path=new MoonFissure(court);
        for(int i=2;i<=6;i++){
            int x=i*side,step=Math.min(0,2-i);
            for(int y=step;y<=5;y++)path.put(x,y,5,Blocks.AIR);
            if(i==2)path.put(x,-1,5,INLAY);
            else if(i<6)path.edits.put(court.offset(x,step,5),LunarMaterials.BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,side>0 ? Direction.WEST : Direction.EAST));
            for(int z:new int[]{4,6}){
                int ridge=z==4 ? new int[]{-1,0,2,1,0}[i-2] : new int[]{-1,-1,0,2,3}[i-2];
                for(int y=step-1;y<=ridge;y++){
                    // Leave the district crest beside the Cantor.
                    if(i==3 && z==4)continue;
                    boolean seam=y==ridge-1 && i>=4;
                    path.put(x,y,z,seam ? SELENITE : y==ridge ? DUST : ROCK);
                }
            }
        }
        // Fold the exposed sides back into the slope. Leave the crest
        // and the approach to the south obelisk open.
        for(int[] edge:new int[][]{{4,3,0},{5,3,0},{6,3,-1},{7,4,0},
                                  {7,6,1},{6,7,1},{5,7,0},{4,7,-1}}){
            for(int y=-4;y<=edge[2];y++)
                path.put(side*edge[0],y,edge[1],y==edge[2] ? DUST : ROCK);
        }
        for(int y=-4;y<=2;y++)path.put(7*side,y,5,y==-2 ? LIGHT : y==2 ? DUST : ROCK);
        for(int y=-10;y<=-3;y++){
            path.put(6*side,y,6,y==-9 ? LIGHT : ROCK);
            path.rung(6*side,y,5,LunarTimber.WILLOW,Direction.NORTH);
        }
        for(int i=4;i<=6;i++){
            if(i<6)path.put(i*side,-9,5,Blocks.AIR);
            if(i<6)path.put(i*side,-10,5,Blocks.AIR);
            if(i>4)path.put(i*side,-11,5,i==5 ? LIGHT : PAVERS);
        }
        for(int y=-LunarArchive.DEPTH;y<=-10;y++){
            path.put(4*side,y,6,y%5==0 ? LIGHT : ASHLAR);
            path.rung(4*side,y,5,LunarTimber.WILLOW,Direction.NORTH);
        }
        for(var q:path.edits.keySet()){
            int y=q.getY()-court.getY();
            if(y<=9-LunarArchive.DEPTH)continue; // freshly built archive envelope
            if(ChoirField.natural(w,q))continue;
            if(w.isEmptyBlock(q) && y>=-5)continue;
            // Inside the court's exact inset we just laid the approach paving.
            int x=q.getX()-court.getX(),z=q.getZ()-court.getZ();
            if(!ChoirField.inside(x,z) || (y!=-1 && !(y==-2 && w.getBlockState(q).is(ASHLAR))))return;
        }
        path.apply(w);
    }

    // Continue down behind the west landing lamp. The ribs run along the
    // old lamp column, leaving the four lift arrival cells clear. Check the
    // just-built street, the untouched rock between rooms and the vault floor.
    static void street(WorldGenLevel w,LunarDistricts.Site site,BlockPos lower){
        var c=site.center();
        var plan=LunarPlan.forKind(site.kind());
        int last=lower.getY()-c.getY();
        if(last<=plan.roof(-3,3)+1)return;
        var path=new MoonFissure(c);
        // End flush with the archive floor. A post above the floor would
        // trap arrivals between the west bookcase and the corner pillar.
        for(int y=1;y<last;y++){
            if(y>=3)path.put(-3,y,4,y==3 || y%7==0 ? LIGHT : y%7==1 ? IVORY : ASHLAR);
            path.rung(-3,y,3,LunarTimber.local(site.kind()),Direction.NORTH);
        }
        for(var q:path.edits.keySet()){
            int h=q.getY()-c.getY(),z=q.getZ()-c.getZ();
            var state=w.getBlockState(q);
            if(h<=plan.roof(-3,z)){
                if(!state.equals(plan.at(-3,h,z)))return;
                if(h<plan.roof(-3,z)-7 && !state.isAir() && !(z==4 && h==3 && state.is(LunarMaterials.LAMP)))return;
            }else if(h==last-1){
                if(!state.is(PAVERS) && !state.is(INLAY) && !state.is(IVORY))return;
            }else if(!ChoirField.natural(w,q))return;
        }
        path.apply(w);
    }
}
