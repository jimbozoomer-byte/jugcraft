package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import static io.github.jimbozoomer.jugcraft.space.LunarDistricts.*;

/** Conservative dry routes through an untouched district. Visitors can operate
 * doors and gates, and take one-block steps. No mining, swimming or parkour. */
public final class LunarRouteGameTests {
    private static BlockState at(LunarPlan plan, BlockPos p) {
        return plan.at(p.getX(),p.getY(),p.getZ());
    }

    private static boolean clear(BlockState state) {
        return state.isAir() || state.getBlock() instanceof DoorBlock || state.getBlock() instanceof PressureDoor
                || state.getBlock() instanceof FenceGateBlock;
    }

    private static boolean stand(LunarPlan plan, BlockPos feet) {
        BlockState floor=at(plan,feet.below());
        return (floor.getBlock() instanceof StairBlock || floor.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE,feet.below()))
                && clear(at(plan,feet)) && clear(at(plan,feet.above()));
    }

    private static Set<BlockPos> reachable(LunarPlan plan) {
        var seen=new HashSet<BlockPos>();
        var queue=new ArrayDeque<BlockPos>();
        var start=new BlockPos(0,1,3);
        if(stand(plan,start))queue.add(start);
        while(!queue.isEmpty()){
            var p=queue.remove();
            if(!seen.add(p))continue;
            for(Direction d:Direction.Plane.HORIZONTAL)for(int dy=-1;dy<=1;dy++){
                var next=p.relative(d).above(dy);
                if(seen.contains(next) || !stand(plan,next))continue;
                if(dy>0 && !clear(at(plan,p.above(2))))continue;
                if(dy<0 && !clear(at(plan,next.above(2))))continue;
                queue.add(next);
            }
        }
        return seen;
    }

    @GameTest
    public void everyDistrictHasWalkableQuestRoutes(GameTestHelper h) {
        for(var plan:List.of(LunarPlan.forKind(Kind.BELL),LunarPlan.forKind(Kind.MILK),
                LunarPlan.forKind(Kind.GATE,false),LunarPlan.forKind(Kind.GATE,true))){
            var kind=plan.kind;
            var seen=reachable(plan);
            var targets=new ArrayList<BlockPos>();
            for(var post:Lunaryan.posts(kind)){
                var feet=new BlockPos(post.x(),post.h(),post.z());
                targets.add(feet);
                if(post.role()==Lunaryan.Role.SHELLKEEPER)targets.add(new BlockPos(22,1,15));
                else if(kind!=Kind.GATE)targets.add(new BlockPos(Integer.signum(post.x())*14,1,post.z()));
            }
            for(int side:LunarPlan.SIDES){
                int x=16*side;
                h.assertTrue(seen.stream().anyMatch(q->q.distSqr(new BlockPos(x,2,-17))<=9),
                        kind+" orchard approach "+x);
                if(kind==Kind.BELL && side==1)targets.add(new BlockPos(12,1,15)); // Shellfish jetty.
                else if(kind!=Kind.GATE)targets.add(new BlockPos(11*side,2,16));
            }
            switch(kind){
                case BELL -> {
                    targets.add(new BlockPos(0,1,22));
                    targets.add(new BlockPos(-7,4,-21));
                    for(int i=0;i<3;i++){
                        targets.add(new BlockPos(5,4,-23+i*2));
                        for(int side:LunarPlan.SIDES)targets.add(new BlockPos((5+i)*side,1,22));
                    }
                }
                case MILK -> {
                    targets.add(new BlockPos(-4,-1,-22));
                    targets.add(new BlockPos(-6,1,15));
                    targets.add(new BlockPos(-4,1,13));
                    targets.add(new BlockPos(1,4,-23));
                    targets.add(new BlockPos(2,4,-21));
                    for(int s:LunarPlan.SIDES){
                        targets.add(new BlockPos(s*6,1,18));
                        for(int u=3;u<=7;u++)targets.add(new BlockPos(s*u,1,22));
                    }
                }
                case GATE -> {
                    if(plan==LunarPlan.forKind(Kind.GATE,true))targets.add(new BlockPos(13,1,-27));
                    targets.add(new BlockPos(0,1,22));
                    targets.add(new BlockPos(-15,13,0));
                    targets.add(new BlockPos(0,5,-23));
                    for(int s:LunarPlan.SIDES){
                        targets.add(new BlockPos(s*16,1,-7));
                        targets.add(new BlockPos(s*8,-1,-24));
                    }
                    for(int x:new int[]{-5,0,5})targets.add(new BlockPos(x,-2,-20));
                }
            }
            targets.removeAll(seen);
            h.assertTrue(targets.isEmpty(),kind+" inaccessible approaches "+targets);
        }
        h.succeed();
    }

    @GameTest
    public void generatedFittingsKeepTheirSupport(GameTestHelper h) {
        var w=h.getLevel().getServer().getLevel(Spaceflight.MOON);
        if(w==null){h.succeed();return;}
        var errors=new ArrayList<String>();
        for(var kind:Kind.values()){
            var site=LunarGameTests.find(w,kind);
            var plan=LunarPlan.forKind(kind,LunarDistricts.of(w).choir());
            if(kind==Kind.GATE){
                var jamb=new BlockPos(15,1,-20);
                h.assertTrue(at(plan,jamb).getBlock()==w.getBlockState(site.center().offset(jamb)).getBlock(),
                        "The arch and orchard use the same plan as the generated Gate");
            }
            Set<BlockPos> solid=new HashSet<>();
            var queue=new ArrayDeque<BlockPos>();
            for(int x=-RADIUS;x<=RADIUS;x++)for(int z=-RADIUS;z<=RADIUS;z++){
                var col=plan.column(x,z);
                if(col==null)continue;
                for(int i=0;i<col.length;i++){
                    var state=col[i];
                    if(state.isAir() || state.is(Blocks.WATER))continue;
                    var p=new BlockPos(x,i+LunarPlan.BASE,z);
                    solid.add(p);
                    if(i==col.length-1)queue.add(p); // Natural rock continues above every ceiling column.
                    var pos=site.center().offset(p);
                    if(!state.canSurvive(w,pos))errors.add(kind+" unsupported "+state.getBlock()+" "+p);
                }
            }
            // A connected overhang is fine. A whole roof, lamp or prop left
            // suspended by a changed roofline is almost always a mistake.
            queue.add(new BlockPos(0,LunarPlan.BASE,0));
            visitConnected(queue,solid);
            while(!solid.isEmpty()){
                var start=solid.iterator().next();
                int before=solid.size();
                queue.add(start);
                visitConnected(queue,solid);
                errors.add(kind+" detached "+(before-solid.size())+" at "+start+" "+at(plan,start).getBlock());
            }
        }
        h.assertTrue(errors.isEmpty(),String.join(", ",errors));
        h.succeed();
    }

    private static void visitConnected(Queue<BlockPos> queue, Set<BlockPos> solid) {
        while (!queue.isEmpty()) {
            var p = queue.remove();
            if (!solid.remove(p)) continue;
            for (Direction dir : Direction.values()) {
                var next = p.relative(dir);
                if (solid.contains(next)) queue.add(next);
            }
        }
    }
}
