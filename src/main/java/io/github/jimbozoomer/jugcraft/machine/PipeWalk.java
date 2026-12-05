package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.*;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.machine.form.*;
import java.util.*;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;

/** One explicit maintenance reading. Never transact, even speculatively. Third-party storages
 * can have side effects during lookup. Follow known pipe edges and read native buffers only. */
public final class PipeWalk {
    public static final int FIRST=96, ITEMS=FIRST+6, POWER=ITEMS+6, SHAFT=POWER+6;
    public enum Kind { FLUID, ITEM, POWER, SHAFT }
    static final int PIPES=48, RESULTS=12;
    public enum State { SPACE, STOP, CHECK }
    // Most steps cross a single face. A belt crosses directly between two pulleys,
    // possibly on a diagonal. Never invent intervening pipe blocks along its span.
    public record End(State state,String name,String detail,List<Vec3i> steps) {
        static End straight(State state,String name,String detail,List<Direction> path) {
            return new End(state,name,detail,path.stream().map(Direction::getUnitVec3i).toList());
        }
        public BlockPos last(BlockPos start) {
            for(var d:steps) start=start.offset(d);
            return start;
        }
    }
    public record Report(int menu,BlockPos start,Direction face,long time,Kind kind,boolean partial,List<End> ends)
            implements CustomPacketPayload {
        public static final Type<Report> ID=new Type<>(Jugcraft.id("pipe_walk"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Report> CODEC=StreamCodec.of((b,r)->{
            b.writeVarInt(r.menu);b.writeBlockPos(r.start);b.writeEnum(r.face);b.writeLong(r.time);
            b.writeEnum(r.kind);b.writeBoolean(r.partial);b.writeVarInt(r.ends.size());
            for(var e:r.ends) {
                b.writeEnum(e.state);b.writeUtf(e.name,160);b.writeUtf(e.detail,260);
                b.writeVarInt(e.steps.size());
                for(var d:e.steps)b.writeByte(d.getX()).writeByte(d.getY()).writeByte(d.getZ());
            }
        },b->{
            int menu=b.readVarInt();
            var pos=b.readBlockPos();
            var side=b.readEnum(Direction.class);
            long time=b.readLong();
            Kind kind=b.readEnum(Kind.class);
            boolean partial=b.readBoolean();
            var ends=new ArrayList<End>();
            for(int i=count(b,1,RESULTS);i>0;i--) {
                var state=b.readEnum(State.class);
                var name=b.readUtf(160);var detail=b.readUtf(260);
                var steps=new ArrayList<Vec3i>();
                for(int n=count(b,0,PIPES+1);n>0;n--) {
                    var step=new Vec3i(b.readByte(),b.readByte(),b.readByte());
                    double length=step.distSqr(Vec3i.ZERO);
                    if(length<1 || length>(kind==Kind.SHAFT?256:1))throw new IllegalArgumentException("Invalid route step");
                    steps.add(step);
                }
                ends.add(new End(state,name,detail,List.copyOf(steps)));
            }
            return new Report(menu,pos,side,time,kind,partial,List.copyOf(ends));
        });
        private static int count(RegistryFriendlyByteBuf b,int min,int max) {
            int n=b.readVarInt();
            if(n<min || n>max)throw new IllegalArgumentException("Bad maintenance report length");
            return n;
        }
        @Override public Type<Report> type(){return ID;}
    }

    private final ServerPlayer viewer;
    private final ServerLevel level;
    private final BlockPos start;
    private final Object source;
    private final LinkedHashSet<FluidVariant> contents=new LinkedHashSet<>();
    private final Map<BlockPos,Direction> back=new HashMap<>();
    private final Queue<BlockPos> queue=new ArrayDeque<>();
    private final List<End> ends=new ArrayList<>();
    private boolean partial;
    private int inspectedBanks;

    private PipeWalk(ServerPlayer viewer,BlockPos start) {
        this.viewer=viewer;this.level=viewer.level();this.start=start;
        this.source=LineSurvey.controller(level,start);
    }

    public static Report read(ServerPlayer p,BlockPos start,Direction side,int menu) {
        if(!LineSurvey.allowed(p,start))throw new IllegalArgumentException("Unavailable source");
        var w=new PipeWalk(p,start);
        w.inspect(side);
        return new Report(menu,start,side,p.level().getGameTime(),Kind.FLUID,w.partial,List.copyOf(w.ends));
    }
    private void inspect(Direction side) {
        String issue=sourceIssue(side);
        if(issue!=null) {
            add(start,null,State.CHECK,"Check this outlet",issue);
            return;
        }
        visit(start,side);
        while(!queue.isEmpty() && ends.size()<RESULTS) {
            var pos=queue.remove();
            for(var d:Direction.values())visit(pos,d);
        }
        if(!queue.isEmpty())partial=true;
        if(ends.isEmpty())add(start,null,State.CHECK,partial?"Incomplete route":"No known receiver",
                "Check pipe direction, open ends and the final connection. Only loaded, accessible equipment can be checked.");
    }
    private void remember(FluidTank tank) {
        if(tank.amount>0 && !tank.variant.isBlank())contents.add(tank.variant);
    }
    private String sourceIssue(Direction side) {
        var s=level.getBlockState(start);
        if(source instanceof ElectricPumpBlockEntity p) {
            if(side==Direction.DOWN || !p.control().sends(side))return "This automatic outlet is closed. Open it on the pump or choose another face.";
            if(p.bufferedDrops()>0)contents.add(p.bufferedFluid());
        } else if(s.getBlock() instanceof FormMachineBlock b && source instanceof FormMachineBlockEntity m) {
            var port=b.portAt(s,side);
            if(port==null || port.kind()!=FormPort.Kind.FLUID_OUT)return "Choose a marked fluid outlet on this installation.";
            remember(m.tanks().output(port.target()));
        } else if(source instanceof MachineBlockEntity m && m.tanks()!=null) {
            var tanks=m.tanks();
            boolean offered=false;
            for(int i=0;i<tanks.spec().outputTanks().size();i++) {
                int layer=m.kind().outputLayer(i);
                if(layer>=0 && start.getY()-m.getBlockPos().getY()!=layer)continue;
                offered=true;
                remember(tanks.output(i));
            }
            if(!offered)return "No automatic fluid output on this layer. Check the port map.";
        } else if(s.getBlock() instanceof FluidPipeBlock pipe) {
            if(!pipe.carries(s))return "This pipe is closed.";
        } else return "Trace a pump, processing outlet or fluid pipe. Choose a face pointing toward the receiving tank.";
        if(contents.isEmpty())contents.add(FluidVariant.blank());
        return null;
    }

    // Never return the name, status or location of an inaccessible neighbor.
    private void visit(BlockPos from,Direction d) {
        var to=from.relative(d);
        if(to.equals(start) || back.containsKey(to))return;
        if(!LineSurvey.allowed(viewer,to) || !ClaimTransfers.allowed(level,from,to)) {partial=true;return;}
        var s=level.getBlockState(to);
        var own=level.getBlockState(from);
        var pipe=own.getBlock() instanceof FluidPipeBlock f?f:null;
        if(pipe!=null && !pipe.routesTo(own,d,s)) {
            if(from.equals(start))add(from,null,State.STOP,"Wrong direction","Choose the downstream face of this pipe.");
            return;
        }
        if(!TransportAttachments.openEdge(level,from,d)) {
            if(from.equals(start) || s.getBlock() instanceof FluidPipeBlock || LineSurvey.controller(level,to)!=null)
                add(from,d,State.STOP,"Covered joint","Check the attachments on both sides of this joint.");
            return;
        }
        if(s.getBlock() instanceof FluidPipeBlock next) {
            if(pipe!=null && (!pipe.joins(own,s) || !next.joins(s,own))) {
                add(from,d,State.STOP,"Separate lines","These two pipe types do not join.");
            } else if(!next.carries(s))add(from,d,State.STOP,"Closed pipe","Open this valve to continue.");
            else if(back.size()>=PIPES)partial=true;
            else {back.put(to,d);queue.add(to);}
            return;
        }
        Object peer=LineSurvey.controller(level,to);
        if(peer!=null && peer==source)return;
        if(!(peer instanceof FluidTankBlockEntity || peer instanceof MachineBlockEntity || peer instanceof FormMachineBlockEntity)) {
            if(from.equals(start))add(from,d,State.CHECK,s.isAir()?"Open face":"Unverified connection",
                    "Connect a pipe, joined tank or processor. Other storage types need a manual check.");
            return;
        }
        if(!ClaimTransfers.allowed(level,start,to)){partial=true;return;}
        // FluidNetworks applies a filter at the delivery edge only.
        var filter=pipe instanceof FluidFilterBlock?FluidFilterBlock.filter(level,from):null;
        for(var v:contents) {
            if(ends.size()>=RESULTS){partial=true;return;}
            if(filter!=null && (filter.isBlank() || !v.isBlank() && !filter.equals(v))) {
                add(from,null,State.STOP,"Outlet filter",filter.isBlank()?"Set a fluid on this filter.":"This filter excludes "+name(v)+".");
                continue;
            }
            var product=v.isBlank() && filter!=null?filter:v;
            if(peer instanceof FluidTankBlockEntity)bank(from,d,to,product);
            else machine(from,d,s,peer,product);
        }
    }
    private void add(BlockPos from,Direction exit,State state,String name,String detail) {
        if(ends.size()>=RESULTS){partial=true;return;}
        var path=new ArrayDeque<Direction>();
        if(exit!=null)path.add(exit);
        while(!from.equals(start)) {
            Direction d=back.get(from);
            path.addFirst(d);
            from=from.relative(d.getOpposite());
        }
        ends.add(End.straight(state,shorten(name,160),shorten(detail,260),List.copyOf(path)));
    }
    private static String shorten(String s,int n){return s.length()<=n?s:s.substring(0,n-1)+"…";}
    private static String name(FluidVariant v) {
        return v.isBlank()?"Empty line":BuiltInRegistries.FLUID.getKey(v.getFluid()).getPath().replace('_',' ');
    }
    private void bank(BlockPos from,Direction d,BlockPos at,FluidVariant v) {
        if(++inspectedBanks>RESULTS){partial=true;return;}
        var bank=TankGroup.inspect(level,at,pos->LineSurvey.allowed(viewer,pos));
        var group=bank.cells();
        long room=0;
        for(var t:group)if(t.storage.amount==0 || v.isBlank() || t.storage.variant.equals(v))
            room+=t.storage.getCapacity()-t.storage.amount;
        String title="Tank bank  /  "+name(v);
        if(!bank.complete()) {
            partial=true;
            add(from,d,State.CHECK,title,"Only part of this bank is visible. Check the rest locally.");
            return;
        }
        var first=group.stream().filter(t->t.storage.amount>0).findFirst();
        if(first.isPresent() && !v.isBlank() && !first.get().storage.variant.equals(v))
            add(from,d,State.STOP,title,"Already holds "+name(first.get().storage.variant)+". Drain or separate the tanks.");
        else if(room<=0)add(from,d,State.STOP,title,"Full. Draw from this bank or join another tank.");
        else if(v.isBlank())add(from,d,State.CHECK,title,"Space available. Repeat with product in the source to check the fluid.");
        else add(from,d,State.SPACE,title,(room<FluidNetworks.DROPLETS_PER_MB?"Less than 1 mB free":room/FluidNetworks.DROPLETS_PER_MB+" mB free")+" across "+group.size()+(group.size()==1?" tank.":" tanks."));
    }
    private void machine(BlockPos from,Direction d,BlockState state,Object peer,FluidVariant v) {
        var side=d.getOpposite();
        var inputs=new ArrayList<FluidTank>();
        if(state.getBlock() instanceof FormMachineBlock b && peer instanceof FormMachineBlockEntity m) {
            var port=b.portAt(state,side);
            if(port!=null && port.kind()==FormPort.Kind.FLUID_IN)inputs.add(m.tanks().input(port.target()));
        } else if(peer instanceof MachineBlockEntity m && m.tanks()!=null) {
            var t=m.tanks();
            for(int i=0;i<t.spec().inputTanks().size();i++)if(MachineSockets.offered(m.kind(),i,side))inputs.add(t.input(i));
            if(inputs.isEmpty() && t.spec().inputTanks().isEmpty() && !from.equals(start))return;
        } else {
            if(from.equals(start))add(from,d,State.CHECK,"Other machine","Check the receiver manually.");
            return;
        }
        String title="Processor  /  "+name(v);
        if(inputs.isEmpty()){add(from,d,State.STOP,title,"No fluid inlet here. Check the receiver port map.");return;}
        if(v.isBlank()){add(from,d,State.CHECK,title,"Connected inlet. Repeat with product in the source.");return;}
        boolean compatible=false,occupied=false;
        for(var t:inputs) {
            if(!t.permits(v))continue;
            compatible=true;
            if(t.amount>0 && !t.variant.equals(v)){occupied=true;continue;}
            if(t.amount<t.getCapacity()){add(from,d,State.SPACE,title,"This inlet accepts the product and has room.");return;}
        }
        add(from,d,State.STOP,title,!compatible?"The inlet does not accept this product. Check its face and recipe.":
                occupied?"A different fluid occupies a compatible inlet.":"Compatible inlets are full.");
    }
}
