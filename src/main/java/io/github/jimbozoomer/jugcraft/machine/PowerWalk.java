package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.ElectricPumpBlockEntity;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.*;
import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;

/** Inspect one JE branch. EnergyNetworks limits a push by the slowest connected cable,
 * even on a spur. Show the lowest observed rating separately from measured delivery. */
public final class PowerWalk {
    private final ServerPlayer viewer;
    private final ServerLevel level;
    private final BlockPos start;
    private final Object source;
    private final Queue<BlockPos> queue=new ArrayDeque<>();
    private final Map<BlockPos,Direction> back=new HashMap<>();
    private final List<End> ends=new ArrayList<>();
    private final Set<Object> seen=Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean partial;
    private long limit=Long.MAX_VALUE;
    private BlockPos smallest;

    private PowerWalk(ServerPlayer p,BlockPos pos) {
        viewer=p;level=p.level();start=pos;source=LineSurvey.controller(level,pos);
    }

    public static Report read(ServerPlayer p,BlockPos start,Direction side,int menu) {
        if(!LineSurvey.allowed(p,start))throw new IllegalArgumentException("Unavailable source");
        var w=new PowerWalk(p,start);
        w.inspect(side);
        return new Report(menu,start,side,p.level().getGameTime(),Kind.POWER,w.partial,List.copyOf(w.ends));
    }

    private List<Direction> path(BlockPos p) {
        var route=new ArrayDeque<Direction>();
        while(!p.equals(start)) {
            Direction d=back.get(p);
            route.addFirst(d);p=p.relative(d.getOpposite());
        }
        return List.copyOf(route);
    }
    private void say(BlockPos from,Direction last,State state,String title,String hint) {
        if(ends.size()>=PipeWalk.RESULTS-1) {partial=true;return;}
        var steps=new ArrayList<>(path(from));
        if(last!=null)steps.add(last);
        ends.add(End.straight(state,title,hint,List.copyOf(steps)));
    }
    private void rate(BlockPos pos,long amount) {
        if(smallest==null || amount<limit) {limit=amount;smallest=pos;}
    }

    private static boolean known(Object node) {
        return node instanceof MachineBlockEntity || node instanceof FormMachineBlockEntity
                || node instanceof ElectricPumpBlockEntity || node instanceof ElectricMotorBlockEntity
                || node instanceof DynamoBlockEntity || node instanceof WorkshopEngines.Node
                || node instanceof IndustrialHeat.Node;
    }
    private static EnergyStorage face(BlockState state,Object node,Direction d) {
        if(node instanceof MachineBlockEntity m && state.getBlock() instanceof MachineBlock b)
            return b.acceptsPower(state,d)?m.energyFor(d):null;
        if(node instanceof FormMachineBlockEntity m && state.getBlock() instanceof FormMachineBlock b)
            return b.acceptsPower(state,d)?m.energy():null;
        if(node instanceof ElectricPumpBlockEntity p)return p.energy();
        if(node instanceof ElectricMotorBlockEntity m)return m.energy();
        if(node instanceof DynamoBlockEntity m)return m.energy();
        if(node instanceof WorkshopEngines.Node m)return m.powerPort(d);
        if(node instanceof IndustrialHeat.Node m)return m.energy;
        return null;
    }

    private void inspect(Direction d) {
        var s=level.getBlockState(start);
        if(s.getBlock() instanceof CableBlock cable) {
            if(!cable.conducts(s)) {
                say(start,null,State.STOP,"Cable closed","Check its switch and signal before following the branch.");
                return;
            }
            rate(start,cable.transferRate(s));
        } else {
            var out=face(s,source,d);
            if(out==null || !out.supportsExtraction()) {
                say(start,null,State.CHECK,"Choose a JE outlet","Start at a cable or mapped sender. Check the output face and operating mode.");
                return;
            }
            if(source instanceof MachineBlockEntity m && m.kind().isBattery() && m.reservePercent()>0 &&
                    (!m.reserveReady() || out.getAmount()<=BatteryEnergyStorage.cutoff(out.getCapacity(),m.reservePercent()))) {
                say(start,null,State.STOP,"Reserve holding","Recharge to "+BatteryEnergyStorage.restart(out.getCapacity(),m.reservePercent())+" JE or lower the reserve.");
            } else if(out.getAmount()==0) say(start,null,State.CHECK,"Empty at this instant","Check Sent under load. A working generator may empty its buffer every tick.");
        }
        visit(start,d);
        while(!queue.isEmpty()) {
            var p=queue.remove();
            for(var side:Direction.values())visit(p,side);
        }
        if(ends.isEmpty())say(start,null,State.CHECK,"No mapped receiver","Check the cable end, loaded chunks, permissions and receiving face.");
        if(smallest!=null) ends.add(End.straight(State.CHECK,"Lowest cable seen",
                limit+" JE/t per push here. Even a side branch can limit the network. Compare Sent under load.",path(smallest)));
    }

    private void visit(BlockPos from,Direction d) {
        var p=from.relative(d);
        if(p.equals(start)||back.containsKey(p))return;
        if(!LineSurvey.allowed(viewer,p)||!ClaimTransfers.allowed(level,from,p)||!ClaimTransfers.allowed(level,start,p)) {
            partial=true;return;
        }
        var s=level.getBlockState(p);
        Object node=LineSurvey.controller(level,p);
        if(node!=null && node==source)return;
        boolean cable=s.getBlock() instanceof CableBlock;
        if(!TransportAttachments.openEnergyEdge(level,from,d)) {
            if(from.equals(start)||cable||known(node))say(from,d,State.STOP,"Covered joint","Check both attachments at this connection.");
            return;
        }
        if(s.getBlock() instanceof CableBlock wire) {
            if(!wire.conducts(s))say(from,d,State.STOP,"Closed cable","Check the switch and signal at this joint.");
            else if(back.size()>=PipeWalk.PIPES)partial=true;
            else {back.put(p,d);rate(p,wire.transferRate(s));queue.add(p);}
            return;
        }
        if(!known(node)) {
            if(from.equals(start))say(from,d,State.CHECK,s.isAir()?"Open face":"Unverified connection",
                    "Choose a cable or known receiver. Other equipment needs a local check.");
            else if(node!=null)partial=true;
            return;
        }
        var e=face(s,node,d.getOpposite());
        if(e==null || !e.supportsInsertion()) {
            say(from,d,State.CHECK,"No mapped intake","Check facing, operating mode and assembly. A second sender can share the cable.");
            return;
        }
        if(!seen.add(e.transferIdentity()))return;
        long room=e.getCapacity()-e.getAmount();
        String order=e.chargePriority()>0?"First priority":e.chargePriority()<0?"Last priority":"Normal priority";
        String label=s.getBlock().getName().getString();
        if(label.length()>100)label=label.substring(0,99)+"…";
        say(from,d,room>0?State.SPACE:State.STOP,label,room>0?room+" JE free. "+order+". Check the sender for actual delivery."
                :"Charge store full. Run a job or drain the buffer and refresh.");
    }
}
