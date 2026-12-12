package io.github.jimbozoomer.jugcraft.space;

import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.space.Mars.*;

/** Check continuous public paths on generated streets. Measure the lip on
 * each side of a stair separately so a backwards flight fails the walk. */
final class MarketWalk {
    private static double edge(ServerLevel w,BlockPos floor,Direction exit){
        var state=w.getBlockState(floor);
        if(state.is(STEP))return floor.getY()+(state.getValue(StairBlock.FACING)==exit.getOpposite() ? .5 : 1);
        var shape=state.getCollisionShape(w,floor);
        return shape.isEmpty() ? Double.NEGATIVE_INFINITY : floor.getY()+shape.max(Direction.Axis.Y);
    }

    private static boolean open(ServerLevel w,BlockPos at){
        return w.getBlockState(at).getCollisionShape(w,at).isEmpty();
    }

    static void walk(GameTestHelper h,ServerLevel w,BlockPos c,BlockPos... goals){
        var seen=new HashSet<BlockPos>();
        var queue=new ArrayDeque<BlockPos>();
        queue.add(c);
        seen.add(c);
        while(!queue.isEmpty()){
            var p=queue.removeFirst();
            for(var d:Direction.Plane.HORIZONTAL){
                double lip=edge(w,p,d);
                for(int rise=-1;rise<=1;rise++){
                    var q=p.relative(d).above(rise);
                    if(seen.contains(q) || q.getX()<c.getX()-51 || q.getX()>c.getX()+57
                            || q.getZ()<c.getZ()-38 || q.getZ()>c.getZ()+36)continue;
                    if(Math.abs(lip-edge(w,q,d.getOpposite()))>.6 || !open(w,q.above()) || !open(w,q.above(2)))continue;
                    seen.add(q);
                    queue.addLast(q);
                }
            }
        }
        for(var goal:goals)h.assertTrue(seen.contains(goal),"No walking route from "+c+" to "+goal.subtract(c));
    }

    static void visit(GameTestHelper h,ServerPlayer p,BlockPos c,int k){
        var w=p.level();
        var loom=c.offset(switch(k){
            case 0 -> new BlockPos(-24,2,19);
            case 1 -> new BlockPos(-33,1,2);
            default -> new BlockPos(-26,1,31);
        });
        var frame=w.getBlockState(loom);
        var face=frame.getValue(BlockStateProperties.HORIZONTAL_FACING);
        var customer=loom.relative(face,2).atY(c.getY());
        h.assertTrue(frame.is(CanalLoom.LOOMS[k]) && w.getBlockState(loom.above()).is(CanalLoom.CLOTH[k])
                && w.getBlockState(loom.above()).canSurvive(w,loom.above()),"Local loom and supported sample");
        var landmark=switch(k){
            case 0 -> c.offset(-39,-6,18);
            case 1 -> c.offset(-36,0,20);
            default -> c.offset(-27,1,14);
        };
        walk(h,w,c,customer,landmark,c.offset(-17,0,-1),c.offset(12,0,13),c.offset(0,4,14),c.offset(0,4,25));
        if(k==0)for(var d:Direction.Plane.HORIZONTAL)for(int i=3;i<=8;i++){
            var step=c.offset(-39,i-8,16).relative(d,i);
            var state=w.getBlockState(step);
            h.assertTrue(state.is(STEP) && state.getValue(StairBlock.FACING)==d && open(w,step.above())
                    && open(w,step.above(2)),"Unbroken well stair "+d+" "+i);
        }
        p.teleportTo(customer.getX()+.5,customer.getY()+1,customer.getZ()+.5);
        var hand=InteractionHand.MAIN_HAND;
        var hit=new BlockHitResult(Vec3.atCenterOf(loom),face,loom,false);
        int expected=p.getInventory().countItem(CanalLoom.CLOTH[k].asItem());
        for(var input:new net.minecraft.world.level.block.Block[]{INDIGO,STRIPE,ASHLAR}){
            p.setItemInHand(hand,new ItemStack(input,2));
            p.gameMode.useItemOn(p,w,p.getItemInHand(hand),hand,hit);
            if(input!=ASHLAR)expected++;
            h.assertTrue(p.getItemInHand(hand).getCount()==(input==ASHLAR ? 2 : 1)
                    && p.getInventory().countItem(CanalLoom.CLOTH[k].asItem())==expected,"One cloth for one local weave");
        }
        p.setItemInHand(hand,ItemStack.EMPTY);
        var at=c.above(25);
        for(var d:Direction.Plane.HORIZONTAL){
            var support=at.relative(d.getOpposite());
            w.setBlockAndUpdate(support,ASHLAR.defaultBlockState());
            var cloth=WallDisplay.facing(CanalLoom.CLOTH[k],d);
            w.setBlockAndUpdate(at,cloth);
            var shape=cloth.getShape(w,at).bounds();
            var axis=d.getAxis();
            h.assertTrue(open(w,at) && cloth.canSurvive(w,at) && shape.max(axis)-shape.min(axis)==.125
                    && (d.getAxisDirection()==Direction.AxisDirection.POSITIVE ? shape.min(axis)==0 : shape.max(axis)==1),
                    "Thin wall selection on "+d);
            w.setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
            h.assertTrue(w.isEmptyBlock(at),"Hanging comes down with backing on "+d);
        }
    }
}
