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

/** A cutaway of the district in local coordinates. Only immutable block states
 * survive construction. The small palettes are shared between seeds. */
abstract sealed class LunarPlan permits BellmarketPlan, MilkglassPlan, ClosedGatePlan {
    static final int BASE=-3;
    private static final int WIDTH=2*RADIUS+1;
    private static final class Plans {
        static final LunarPlan[] ALL=Arrays.stream(Kind.values()).map(k->create(k,false)).toArray(LunarPlan[]::new);
    }
    private static final class NorthGate {
        static final LunarPlan PLAN=create(Kind.GATE,true);
    }
    static LunarPlan forKind(Kind kind){return Plans.ALL[kind.ordinal()];}
    static LunarPlan forKind(Kind kind,boolean choir){
        return choir && kind==Kind.GATE ? NorthGate.PLAN : forKind(kind);
    }
    private final BlockState[][] stone=new BlockState[WIDTH*WIDTH][];
    final Kind kind;
    final Block trim,crest;
    static final Block DARK=LunarMaterials.CUT, EDGE=LunarMaterials.BRICK;
    final LunarTimber timber;
    final Block WOOD, POST;
    static final Block AIR=Blocks.AIR;

    BlockState[] column(int x,int z) {
        if(Math.abs(x)>RADIUS || Math.abs(z)>RADIUS) return null;
        return stone[(x+RADIUS)*WIDTH+z+RADIUS];
    }
    final void put(int x,int h,int z,BlockState s){
        var col=column(x,z);
        if(col!=null && h>=BASE && h-BASE<col.length-1) col[h-BASE]=s;
    }
    final void put(int x,int h,int z,Block b){put(x,h,z,b.defaultBlockState());}
    final void line(int x,int lo,int hi,int z,Block b){for(int y=lo;y<=hi;y++)put(x,y,z,b);}
    final void floor(int x1,int x2,int y,int z1,int z2,Block b){
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++)put(x,y,z,b);
    }
    final void step(int x,int y,int z,Direction face){
        put(x,y,z,LunarMaterials.CHALK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,face));
    }
    final void lamp(int x,int h,int z){
        put(x,h,z,LunarMaterials.LAMP.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
    }
    final void hanging(int x,int h,int top,int z) {
        if(h>top) return;
        line(x,h+1,top,z,LunarMaterials.CHAIN);
        lamp(x,h,z);
    }
    LunarPlan(Kind k) {
        kind=k;
        timber=LunarTimber.local(k);
        WOOD=timber.planks;
        POST=timber.stripped;
        crest=crest(k);
        trim=k==Kind.GATE ? EDGE : CHALK;
    }

    // Finish the complete plan before publishing it. The district builders share
    // travel and quest coordinates, but lay their own streets and structures.
    private static LunarPlan create(Kind k,boolean choir) {
        LunarPlan plan=switch(k){
            case BELL -> new BellmarketPlan();
            case MILK -> new MilkglassPlan();
            case GATE -> new ClosedGatePlan();
        };
        plan.excavate();
        plan.build();
        for(int side:SIDES)plan.orchard(side*16,-17);
        plan.landing();
        if(k!=Kind.GATE)for(var post:Lunaryan.posts(k))
            plan.put(post.x(),post.h()-1,post.z(),MoonTown.COUNTER);
        plan.shapeCavern();
        if(choir && k==Kind.GATE)InvertedPlan.connect(plan);
        plan.joinEdges();
        return plan;
    }

    abstract void build();
    abstract Block ground(int x,int z);

    final BlockState at(int x,int h,int z) {
        var col=column(x,z);
        return col==null || h<BASE || h-BASE>=col.length ? AIR.defaultBlockState() : col[h-BASE];
    }

    // The generator writes with UPDATE_KNOWN_SHAPE. Connect the entire plan once,
    // including neighbours on the far side of a chunk boundary, before publishing it.
    private void joinEdges() {
        for(int x=-RADIUS;x<=RADIUS;x++)for(int z=-RADIUS;z<=RADIUS;z++){
            var col=column(x,z);
            if(col==null)continue;
            for(int i=0;i<col.length;i++){
                var s=col[i];
                if(s.getBlock() instanceof AgingRack){
                    for(Direction dir:Direction.Plane.HORIZONTAL)
                        s=AgingRack.join(s,dir,at(x+dir.getStepX(),BASE+i,z+dir.getStepZ()));
                    col[i]=s;
                    continue;
                }
                if(!s.is(LunarMaterials.GRILLE) && !s.is(LunarMaterials.WALL) && !(s.getBlock() instanceof FenceBlock))continue;
                for(Direction dir:Direction.Plane.HORIZONTAL){
                    var n=at(x+dir.getStepX(),BASE+i,z+dir.getStepZ());
                    boolean solid=n.isFaceSturdy(net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
                            net.minecraft.core.BlockPos.ZERO,dir.getOpposite());
                    boolean connects=solid || n.is(s.getBlock());
                    if(s.getBlock() instanceof FenceBlock fence)
                        connects=fence.connectsTo(n,solid,dir.getOpposite());
                    if(s.is(LunarMaterials.WALL))
                        s=s.setValue(WallBlock.PROPERTY_BY_DIRECTION.get(dir),connects ? WallSide.LOW : WallSide.NONE);
                    else s=s.setValue(CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(dir),connects);
                }
                col[i]=s;
            }
        }
    }
    static final int[] SIDES={-1,1};

    // Facets make the excavation read as stone strata. Keep the original outer
    // envelope so the district cannot meet the archive or the surface above it.
    final int roof(int x,int z){
        return 14+(int)(13*Math.max(0,1-(x*x+z*z)/1010.0));
    }

    private void excavate(){
        for(int x=-RADIUS;x<=RADIUS;x++)for(int z=-RADIUS;z<=RADIUS;z++){
            int r2=x*x+z*z;
            if(r2>RADIUS*RADIUS)continue;
            int top=roof(x,z);
            var col=new BlockState[top-BASE+1];
            stone[(x+RADIUS)*WIDTH+z+RADIUS]=col;
            Arrays.fill(col,AIR.defaultBlockState());
            int vein=Math.floorMod(x*3+z*5+x*z,67);
            col[col.length-1]=Spaceflight.ROCK.defaultBlockState();
            line(x,BASE,-1,z,ASHLAR);
            put(x,0,z,ground(x,z));
            if(r2<=29*29)continue;
            int ledge=2+Math.floorMod(Math.floorDiv(x,5)-Math.floorDiv(z,7),4);
            line(x,1,top-1,z,Spaceflight.ROCK);
            line(x,1,ledge,z,kind==Kind.MILK ? LunarMaterials.REGOLITH : DARK);
            put(x,ledge+1,z,kind==Kind.BELL ? SLATE : EDGE);
            if(Math.floorMod(x+2*z,7)==0)put(x,ledge,z,LIGHT);
            if(vein<7)line(x,ledge+3,ledge+4,z,kind==Kind.GATE ? LunarMaterials.PATINA : ASHLAR);
        }
    }

    // Break up the circular cut with basalt shelves and seams. The same local
    // coordinates drive adjacent chunks. Always leave space over the tallest
    // roof, foliage or chain already drawn in this column.
    private void shapeCavern(){
        for(int x=-RADIUS;x<=RADIUS;x++)for(int z=-RADIUS;z<=RADIUS;z++){
            var col=column(x,z);
            if(col==null || x*x+z*z>29*29)continue;
            int top=roof(x,z),high=top-1;
            while(high>0 && at(x,high,z).isAir())high--;
            int salt=Math.floorMod(x*37+z*61+x*z*13,101);
            double ridge=switch(kind){
                case BELL -> Math.sin((x+4*Math.sin(z*.23))*.48)+Math.cos(z*.17);
                case MILK -> Math.cos(Math.hypot(x-4,z+5)*.52)+Math.sin((x-z)*.26);
                case GATE -> Math.cos((x+Math.floorDiv(z,6))*.58)*1.4+Math.sin(z*.31);
            };
            int depth=Math.max(0,(int)(2+ridge*2.2)+(salt<14 ? 1 : 0));
            int lip=Math.min(top,Math.max(high+4,top-depth));
            line(x,lip,top-1,z,Spaceflight.ROCK);
            if(ridge>.8 && salt<14)put(x,lip,z,Spaceflight.SELENITE);
            if(x*x+z*z<25*25 || high>0 || at(x,0,z).isAir())continue;
            int height=Math.max(0,(int)((Math.hypot(x,z)-25)*1.6+ridge*2)+(salt%3)-1);
            if(height<1)continue;
            line(x,1,height,z,Spaceflight.ROCK);
            if(kind==Kind.GATE){
                if(salt<5)put(x,height,z,Spaceflight.SELENITE);
                else if(salt<30)put(x,height,z,LunarMaterials.BRICK_SLAB);
            } else {
                put(x,height,z,kind==Kind.BELL ? LunarGrove.MOSS : LunarGrove.TURF);
                if(salt<35)put(x,height+1,z,timber.flower);
            }
        }
    }

    final void stair(int x,int y,int z,Block block,Direction highSide){
        put(x,y,z,block.defaultBlockState().setValue(StairBlock.FACING,highSide));
    }

    final void beam(int x,int y,int z,Direction.Axis axis){
        put(x,y,z,POST.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis));
    }

    final void rose(int x,int y,int z){
        for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++)
            put(x+dx,y+dy,z,window(kind).defaultBlockState().setValue(PANEL,(2-dy)*5+dx+2));
    }

    final void flight(int left,int right,int startZ){
        for(int x=left;x<=right;x++)for(int i=0;i<3;i++){
            line(x,1,i,startZ-i,ASHLAR);
            stair(x,i+1,startZ-i,kind==Kind.GATE ? LunarMaterials.BRICK_STAIRS :
                    kind==Kind.MILK ? timber.stairs : LunarMaterials.CHALK_STAIRS,Direction.NORTH);
        }
    }

    final void counter(int s,int z){
        int x=s*15;
        Direction out=s==1 ? Direction.WEST : Direction.EAST;
        floor(x,x,1,z-2,z+2,WOOD);
        if(s<0)put(x,2,z-1,facing(z<0 ? MAP : AIR_RACK,out));
        else put(x,2,z-1,kind==Kind.BELL && z<0 ? CHIME : MoonDairy.AGED);
        put(x,2,z+1,s>0 && (kind==Kind.MILK || z>0) ? MoonDairy.FRESH :
                z<0 ? LunarMaterials.potted(timber.flower) : LunarMaterials.LAMP);
        for(int dz=-2;dz<=2;dz++)put(s*14,4,z+dz,facing(awning(kind),out));
    }

    final void curds(int s){
        for(int tier=0;tier<3;tier++){
            int z=15+tier*2;
            for(int u=12;u<=18;u++)for(int dz=0;dz<2;dz++){
                int x=s*u;
                line(x,1,tier+1,z+dz,kind==Kind.MILK ? LunarMaterials.REGOLITH : SLATE);
                if(u==12 || u==18){
                    put(x,tier+1,z+dz,WOOD);
                    if(dz==0)put(x,tier+2,z+dz,LunarMaterials.LAMP);
                } else {
                    put(x,tier+1,z+dz,Spaceflight.ROCK);
                    put(x,tier+2,z+dz,MoonDairy.CAP.defaultBlockState().setValue(MoonDairy.AGE,(u+dz+tier)%4));
                }
            }
            step(s*11,tier+1,z,Direction.SOUTH);
            put(s*11,tier+1,z+1,trim);
        }
    }

    private void landing(){
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            int r=Math.abs(x)+Math.abs(z);
            if(r<=2)put(x,0,z+4,r==2 ? BAND : LIGHT);
        }
        put(0,0,4,crest);
        put(0,1,4,lift(kind));
        for(int s:new int[]{-1,1}){
            put(3*s,1,4,trim);put(3*s,2,4,crest);put(3*s,3,4,LunarMaterials.LAMP);
        }
    }

    final void orchard(int x,int z){
        // Low, irregular banks root each tree in its local soil.
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            int r=dx*dx+dz*dz,n=Math.floorMod(11*dx+17*dz+dx*dz+x,23);
            if(r>13+n%5 || !at(x+dx,1,z+dz).isAir())continue;
            Block soil=kind==Kind.MILK ? LunarGrove.TURF : LunarGrove.MOSS;
            int y=r<=4 ? 1 : 0;
            put(x+dx,y,z+dz,soil);
            if(n<=4 && r>2)put(x+dx,y+1,z+dz,timber.flower);
        }
        put(x,1,z,LunarGrove.MOSS);
        LunarGrove.crown(timber,31*x+z,true).forEach((pos,state)->
                put(x+pos.getX(),2+pos.getY(),z+pos.getZ(),state));
        // A matching cutting and flower on the edge of the nursery are easy to take home.
        int side=Integer.signum(x);
        for(int i=0;i<2;i++){
            int u=x-side*(2+i);
            put(u,1,z+2,LunarGrove.MOSS);
            put(u,2,z+2,i==0 ? timber.sapling : timber.flower);
        }
    }

}
