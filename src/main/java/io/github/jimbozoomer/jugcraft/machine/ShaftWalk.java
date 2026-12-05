package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;

/** Inspect the same directions as KineticNetworks without turning parts or touching its cache.
 * A wheel ends a push. Trace its marked output separately to see the next stage. */
public final class ShaftWalk {
    private record Branch(BlockPos pos, Direction out, List<Vec3i> path, boolean optional) {}
    private final ServerPlayer viewer;
    private final ServerLevel level;
    private final BlockPos start;
    private final Queue<Branch> queue=new ArrayDeque<>();
    private final Set<BlockPos> seen=new HashSet<>();
    private final Set<Object> loads=Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<End> ends=new ArrayList<>();
    private boolean partial;

    private ShaftWalk(ServerPlayer p,BlockPos start) {
        this.viewer=p;level=p.level();this.start=start;
        seen.add(start);
        loads.add(LineSurvey.controller(level,start));
    }
    public static Report read(ServerPlayer p,BlockPos start,Direction side,int menu) {
        if(!LineSurvey.allowed(p,start))throw new IllegalArgumentException("Unavailable source");
        var w=new ShaftWalk(p,start);
        if(!LineSurvey.shaftSide(w.level.getBlockState(start),LineSurvey.controller(w.level,start),side,true))
            w.say(List.of(),State.STOP,"Choose a shaft outlet","Check the drive face or the axis of the shaft.");
        else {
            w.queue.add(new Branch(start,side,List.of(),false));
            while(!w.queue.isEmpty() && w.ends.size()<PipeWalk.RESULTS)w.visit(w.queue.remove());
            w.partial|=!w.queue.isEmpty();
            if(w.ends.isEmpty())w.say(List.of(),State.CHECK,"No reachable load","Check the branch ends, loaded chunks and access.");
        }
        return new Report(menu,start,side,p.level().getGameTime(),Kind.SHAFT,w.partial,List.copyOf(w.ends));
    }
    private boolean open(BlockPos from,BlockPos p) {
        if(LineSurvey.allowed(viewer,p) && ClaimTransfers.allowed(level,from,p) && ClaimTransfers.allowed(level,start,p))return true;
        partial=true;
        return false;
    }
    private boolean take(BlockPos p) {
        if(seen.size()>PipeWalk.PIPES){partial=true;return false;}
        return seen.add(p);
    }
    private static List<Vec3i> step(List<Vec3i> path,Vec3i d) {
        var next=new ArrayList<>(path);next.add(d);return List.copyOf(next);
    }
    private void say(List<Vec3i> path,State state,String name,String detail) {
        if(ends.size()>=PipeWalk.RESULTS){partial=true;return;}
        ends.add(new End(state,name,detail,path));
    }
    private void visit(Branch b) {
        var p=b.pos.relative(b.out);
        if(seen.contains(p)||!open(b.pos,p))return;
        var s=level.getBlockState(p);
        var node=LineSurvey.controller(level,p);
        var path=step(b.path,b.out.getUnitVec3i());
        if(s.getBlock() instanceof GearboxBlock) {
            if(take(p))for(var d:Direction.values())if(d!=b.out.getOpposite())queue.add(new Branch(p,d,path,true));
        } else if(s.getBlock() instanceof ShaftBlock) {
            if(s.getValue(ShaftBlock.AXIS)!=b.out.getAxis()) {
                say(path,State.STOP,"Shaft across the drive","Align the axle or fit a gearbox to turn the corner.");
                return;
            }
            if(!take(p))return;
            if(node instanceof BeltPulleyBlockEntity pulley && pulley.link()!=null) {
                belt(p,pulley.link(),path);
                queue.add(new Branch(p,b.out,path,true));
            } else queue.add(new Branch(p,b.out,path,false));
        } else if(node instanceof KineticConsumer) {
            if(!loads.add(node))return;
            var face=b.out.getOpposite();
            if(node instanceof io.github.jimbozoomer.jugcraft.workshop.BatchPressEntity press) {
                if(face!=press.socket())say(path,State.STOP,"Wrong press side","Aim at the brass socket on the "+press.socket().getName()+" side of the controller.");
                else say(path,State.CHECK,"Batch Metal Press","The clutch accepts up to 16 KE per working tick. Check the die, feed and output.");
            } else if(node instanceof FlywheelBlockEntity wheel) {
                if(face==s.getValue(FlywheelBlock.FACING))
                    say(path,State.STOP,"Flywheel reversed","The marked side sends rotation. Connect this shaft to any other side.");
                else room(path,"Flywheel",FlywheelBlockEntity.CAPACITY-wheel.stored()," KE","Follow its marked output separately.");
            } else if(node instanceof DynamoBlockEntity dynamo) {
                var store=dynamo.energy();
                room(path,"Dynamo",store.getCapacity()-store.getAmount()," JE","Connect a charge receiver. Check conversion under load.");
            } else if(node instanceof MachineBlockEntity machine) {
                var store=machine.energyFor(null);
                if(store==null || !LineSurvey.shaftSide(s,node,face,false))say(path,State.STOP,"No shaft intake","This machine cannot take rotation.");
                else room(path,"Machine buffer",store.getCapacity()-store.getAmount()," JE","Check the machine and actual delivery while working.");
            } else say(path,State.CHECK,"Possible load","Check its "+face.getName()+" input, setup and demand locally. No test work was sent.");
        } else if(!b.optional) {
            // Point at the final installed part when the next cell is air.
            say(s.isAir()?b.path:path,State.STOP,"End of shaft","Check the "+b.out.getName()+" joint. No rotation receiver found.");
        }
    }
    private void room(List<Vec3i> path,String title,long space,String unit,String hint) {
        say(path,space>0?State.SPACE:State.STOP,title,space>0?space+unit+" free. "+hint:"Buffer full. "+hint);
    }
    private void belt(BlockPos p,BlockPos other,List<Vec3i> path) {
        if(seen.contains(other))return;
        if(p.distSqr(other)>BeltPulleyBlockEntity.MAX_LENGTH*BeltPulleyBlockEntity.MAX_LENGTH || !open(p,other)
                || !(level.getBlockEntity(other) instanceof BeltPulleyBlockEntity peer) || !p.equals(peer.link())) {
            partial=true;
            say(path,State.CHECK,"Check belt","Cannot verify the far pulley. Check access, loaded chunks and both fittings.");
            return;
        }
        if(!take(other))return;
        var span=step(path,other.subtract(p));
        var axis=level.getBlockState(other).getValue(ShaftBlock.AXIS);
        for(var d:Direction.values())if(d.getAxis()==axis)queue.add(new Branch(other,d,span,true));
    }
}
