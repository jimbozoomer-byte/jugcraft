package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;
import static io.github.jimbozoomer.jugcraft.space.LunarGameTests.*;

public final class LunarFissureGameTests {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void clear(ServerLevel w,BlockPos p){
        var body=new AABB(p.getX()+.2,p.getY(),p.getZ()+.2,p.getX()+.8,p.getY()+1.8,p.getZ()+.8);
        check(w.noBlockCollision(null,body) && !w.containsAnyLiquid(body),"No headroom at "+p);
    }
    private static void ladder(ServerLevel w,BlockPos top,int n){
        for(int i=0;i<n;i++){
            var at=top.below(i);
            var state=w.getBlockState(at);
            check(state.is(BlockTags.CLIMBABLE) && state.canSurvive(w,at),"Missing or unsupported rung "+at+" "+state+" below "+top);
            clear(w,at);
        }
    }

    // There must be a connected walk at archive level between the ladders,
    // including enough headroom around the bookcases. Neither lift is an edge.
    private static void throughBooks(ServerLevel w,BlockPos low,int side){
        var queue=new ArrayDeque<BlockPos>();
        var seen=new HashSet<BlockPos>();
        queue.add(low.offset(4*side,0,5));
        var end=low.offset(-3,0,3);
        while(!queue.isEmpty()){
            var p=queue.remove();
            if(!seen.add(p) || p.distSqr(low)>49 || p.equals(low.south(2)) || p.equals(low.south(4)))continue;
            var body=new AABB(p.getX()+.2,p.getY(),p.getZ()+.2,p.getX()+.8,p.getY()+1.8,p.getZ()+.8);
            if(!w.noBlockCollision(null,body) || w.containsAnyLiquid(body))continue;
            if(p.equals(end))return;
            if(!w.getBlockState(p.below()).isSolidRender())continue;
            queue.add(p.north());queue.add(p.south());queue.add(p.west());queue.add(p.east());
        }
        throw new AssertionError("No dry connection around books at "+low);
    }
    // Build both mirrored approaches above the disposable test arena. A
    // foreign block halfway down the shaft must cancel *all* surface edits.
    @GameTest public void bothSlopesRespectAnObstruction(GameTestHelper h){
        var w=h.getLevel();
        var origin=h.absolutePos(BlockPos.ZERO);
        int flags=Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for(int dx:new int[]{0,16}){
            var c=new BlockPos((origin.getX() & ~15)+8+dx,w.getMaxY()-12,(origin.getZ() & ~15)+8);
            var low=c.below(LunarArchive.DEPTH);
            int side=MoonFissure.side(c);
            var bounds=BlockPos.betweenClosed(low.offset(-7,-1,-7),c.offset(7,5,7));
            for(var q:bounds)check(w.isEmptyBlock(q),"Need empty test space at "+q);
            try{
                for(var q:BlockPos.betweenClosed(c.offset(-7,-10,-7),c.offset(7,-1,7)))
                    w.setBlock(q.immutable(),Spaceflight.ROCK.defaultBlockState(),flags);
                LunarArchive.build(w,c);
                var obstacle=c.offset(6*side,-7,5);
                w.setBlock(obstacle,Blocks.GOLD_BLOCK.defaultBlockState(),flags);
                var before=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
                for(var q:bounds)before.put(q.immutable(),w.getBlockState(q));
                MoonFissure.surface(w,c);
                before.forEach((p,state)->check(w.getBlockState(p).equals(state),"Partial carving at "+p));
                w.setBlock(obstacle,Spaceflight.ROCK.defaultBlockState(),flags);
                MoonFissure.surface(w,c);
                ladder(w,c.offset(6*side,-3,5),8);
                ladder(w,c.offset(4*side,-10,5),11);
                throughBooks(w,low,side);
            }finally{
                for(var q:bounds)if(!w.isEmptyBlock(q))w.setBlock(q.immutable(),Blocks.AIR.defaultBlockState(),flags);
            }
        }
        h.succeed();
    }

    @GameTest public void bothWays(GameTestHelper h){
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var errors=new ArrayList<String>();
        for(var k:Kind.values()){
            var town=find(w,k);
            var c=upper(w,town);
            int s=MoonFissure.side(c);
            var low=c.below(LunarArchive.DEPTH);
            try{
                for(int i=3;i<=5;i++){
                    var step=c.offset(i*s,2-i,5);
                    check(w.getBlockState(step).is(LunarMaterials.BRICK_STAIRS),"Missing split "+step+" "+w.getBlockState(step));
                    clear(w,step.above());
                }
                ladder(w,c.offset(6*s,-3,5),8);
                clear(w,c.offset(5*s,-10,5));
                ladder(w,c.offset(4*s,-10,5),11);
                clear(w,low.offset(3*s,0,5));
            }catch(AssertionError e){errors.add(k+" upper "+e);}
            try{
                ladder(w,low.offset(-3,-1,3),low.getY()-STREET-1);
                clear(w,low.offset(-2,0,4));
                clear(w,town.center().offset(-2,1,3));
                throughBooks(w,low,s);
            }catch(AssertionError e){errors.add(k+" lower "+e);}
            System.out.println("[climb] "+k+" at "+c+" side "+s+" street "+town.center());
        }
        check(errors.isEmpty(),errors.toString());
        h.succeed();
    }
}
