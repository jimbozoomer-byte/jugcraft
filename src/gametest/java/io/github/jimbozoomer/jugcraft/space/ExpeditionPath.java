package io.github.jimbozoomer.jugcraft.space;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static io.github.jimbozoomer.jugcraft.space.MarsFirstFlightGameTests.check;

/** Accelerated route check in a disposable world. Trace a standing player's
 * collision box over every tile, including rises and drops. This checks
 * reachability and line of sight, not timing, mob avoidance or hunger. */
final class ExpeditionPath {
    private final ServerPlayer p;
    private final Map<BlockPos,Optional<Vec3>> floors=new HashMap<>();
    private int steps;
    ExpeditionPath(ServerPlayer p){this.p=p;}
    int steps(){return steps;}
    private static AABB body(Vec3 at){
        return new AABB(at.x-.3,at.y,at.z-.3,at.x+.3,at.y+1.8,at.z+.3);
    }
    private Optional<Vec3> stand(BlockPos q){
        var w=p.level();
        var shape=w.getBlockState(q).getCollisionShape(w,q);
        if(shape.isEmpty())return Optional.empty();
        double y=shape.max(Direction.Axis.Y);
        if(y>1 || !w.getFluidState(q.above()).isEmpty())return Optional.empty();
        var feet=Vec3.atBottomCenterOf(q).add(0,y,0);
        return w.noBlockCollision(p,body(feet)) && !w.noBlockCollision(p,body(feet).move(0,-.01,0))
                ? Optional.of(feet) : Optional.empty();
    }
    // Both reduced-gravity destinations permit a two-block hop. Account
    // for headroom over the higher landing and avoid repeated high jumps.
    private int rise(){return p.level().dimension().equals(Spaceflight.MARS)
            || p.level().dimension().equals(Spaceflight.MOON) ? 2 : 1;}
    private boolean clear(Vec3 a,Vec3 b){
        double rise=b.y-a.y;
        if(Math.abs(rise)>rise()+.001)return false;
        var high=a.y>b.y ? a : b;
        var low=a.y>b.y ? b : a;
        double headroom=Math.abs(rise)>1 ? .25 : 0;
        return p.level().noCollision(p,body(low).expandTowards(0,high.y-low.y+headroom,0))
                && p.level().noCollision(p,body(high).expandTowards(0,headroom,0).minmax(body(low).move(0,high.y-low.y,0)));
    }
    private BlockHitResult sight(Vec3 feet,BlockPos target){
        Vec3 eye=feet.add(0,1.62,0);
        if(eye.distanceToSqr(Vec3.atCenterOf(target))>19)return null;
        for(double y:new double[]{.5,.15,.85}){
            var hit=p.level().clip(new ClipContext(eye,Vec3.atBottomCenterOf(target).add(0,y,0),
                    ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
            if(hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(target)
                    && eye.distanceToSqr(hit.getLocation())<16)return hit;
        }
        return null;
    }
    BlockHitResult reach(BlockPos target){
        walk(target,v->sight(v,target)!=null);
        var hit=sight(p.position(),target);
        check(hit!=null,"Lost sight of "+target);
        return hit;
    }
    private record Node(Vec3 pos,Node from,int cost,double priority){}
    private static double score(Vec3 v,BlockPos goal){
        return Math.abs(v.x-goal.getX()-.5)+Math.abs(v.z-goal.getZ()-.5)+.6*Math.abs(v.y-goal.getY());
    }
    void walk(BlockPos goal,Predicate<Vec3> reached){
        floors.clear();
        var frontier=new PriorityQueue<Node>(Comparator.comparingDouble(Node::priority));
        var best=new HashMap<Vec3,Integer>();
        Vec3 start=p.position();
        frontier.add(new Node(start,null,0,0));
        best.put(start,0);
        var nearest=start;
        while(!frontier.isEmpty() && best.size()<45000){
            var here=frontier.remove();
            Vec3 v=here.pos();
            if(here.cost()!=best.get(v))continue;
            if(score(v,goal)<score(nearest,goal))nearest=v;
            if(reached.test(v)){
                var path=new ArrayDeque<Vec3>();
                for(Node n=here;n.from()!=null;n=n.from())path.push(n.pos());
                for(var next:path){
                    double lift=Math.max(0,next.y-p.getY());
                    if(lift>0)p.move(MoverType.SELF,new Vec3(0,lift,0));
                    p.move(MoverType.SELF,new Vec3(next.x-p.getX(),0,next.z-p.getZ()));
                    if(next.y<p.getY())p.move(MoverType.SELF,new Vec3(0,next.y-p.getY(),0));
                    check(p.position().distanceToSqr(next)<.0001,"Blocked stride toward "+next+" at "+p.position());
                    steps++;
                }
                p.setDeltaMovement(Vec3.ZERO);
                p.resetFallDistance();
                // Synchronize the client only after traversing the entire path.
                p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),0);
                System.out.println("[walk] "+p.level().dimension()+" "+path.size()+" steps toward "+goal+" total "+steps);
                return;
            }
            var base=BlockPos.containing(v.add(0,-.001,0));
            for(var dir:Direction.Plane.HORIZONTAL)for(int h=-rise();h<=rise();h++){
                var floor=floors.computeIfAbsent(base.relative(dir).above(h),this::stand);
                if(floor.isEmpty())continue;
                var next=floor.get();
                int cost=here.cost()+(Math.abs(next.y-v.y)>1 ? 5 : 1);
                if(cost>=best.getOrDefault(next,Integer.MAX_VALUE) || !clear(v,next))continue;
                best.put(next,cost);
                frontier.add(new Node(next,here,cost,cost+1.15*score(next,goal)));
            }
        }
        throw new AssertionError("No walk from "+start+" to "+goal+" "+p.level().getBlockState(goal)+" nearest "+nearest+" searched "+best.size());
    }
}
