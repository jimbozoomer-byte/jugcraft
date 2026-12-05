package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
import io.github.jimbozoomer.jugcraft.fluid.*;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;

/** The probe only reads. Opening the pump itself enables local controls on that exact machine.
 * Vanilla opening and closing own the subscription. No client-directed surveys. */
public final class LineMeter extends AbstractContainerMenu {
    private final boolean direct;
    private Sample previous;
    public static MenuType<LineMeter> TYPE;
    private final ServerPlayer viewer;
    private final ServerLevel world;
    private final BlockHitResult target;
    private final Block original;
    private final Object controller;
    private long next;
    private LineDispatch counter;
    private final Deque<Sample> history=new ArrayDeque<>();

    public record Gauge(String label,String unit,long value,long capacity) {}
    public record Face(String here,String neighbor,String there,String tip) {}
    public record Sample(int menu,long tick,BlockPos pos,Direction face,Component state,Component remedy,
                         List<Gauge> gauges,List<Face> faces,LineDispatch.Reading sent,LineStation station) {}

    /** Ordered within one menu. Send a full first reading, then just the fields that changed.
     * Even a tick-only update advances both graphs. The six connection descriptions are usually static. */
    public record Update(int menu,long tick,BlockPos pos,Direction face,Component state,Component remedy,
                         List<Gauge> gauges,List<Face> faces,LineDispatch.Reading sent,LineStation station)
                         implements CustomPacketPayload {
        public static final Type<Update> ID=new Type<>(Jugcraft.id("line_update"));
        @Override public Type<Update> type() { return ID; }

        public static Update between(Sample old,Sample s) {
            if(old==null || old.menu!=s.menu || !old.pos.equals(s.pos) || old.face!=s.face)
                return new Update(s.menu,s.tick,s.pos,s.face,s.state,s.remedy,s.gauges,s.faces,s.sent,s.station);
            boolean same=old.state.equals(s.state) && old.remedy.equals(s.remedy);
            return new Update(s.menu,s.tick,null,null,same?null:s.state,same?null:s.remedy,
                    old.gauges.equals(s.gauges)?null:s.gauges,old.faces.equals(s.faces)?null:s.faces,
                    Objects.equals(old.sent,s.sent)?null:s.sent,LineStation.delta(old.station,s.station));
        }
        public Sample apply(Sample old) {
            if(pos!=null) {
                if(state==null || gauges==null || faces==null || station==null || station instanceof LineStation.Changed) return null;
                return new Sample(menu,tick,pos,face,state,remedy,gauges,faces,sent,station);
            }
            if(old==null || old.menu!=menu || tick<old.tick) return null;
            return new Sample(menu,tick,old.pos,old.face,state==null?old.state:state,remedy==null?old.remedy:remedy,
                    gauges==null?old.gauges:gauges,faces==null?old.faces:faces,sent==null?old.sent:sent,
                    LineStation.merge(old.station,station));
        }
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,s)->{
            b.writeVarInt(s.menu);
            b.writeVarLong(s.tick);
            b.writeByte((s.pos==null?0:1)|(s.state==null?0:2)|(s.gauges==null?0:4)
                    |(s.faces==null?0:8)|(s.sent==null?0:16)|(s.station==null?0:32));
            if(s.pos!=null) {
                b.writeBlockPos(s.pos);
                Direction.STREAM_CODEC.encode(b,s.face);
            }
            if(s.state!=null) {
                ComponentSerialization.STREAM_CODEC.encode(b,s.state);
                ComponentSerialization.STREAM_CODEC.encode(b,s.remedy);
            }
            if(s.gauges!=null) {
                b.writeByte(s.gauges.size());
                for (Gauge g:s.gauges) {
                    b.writeUtf(g.label,100); b.writeUtf(g.unit,16);
                    b.writeVarLong(g.value); b.writeVarLong(g.capacity);
                }
            }
            if(s.faces!=null) for (Face f:s.faces) {
                b.writeUtf(f.here,160); b.writeUtf(f.neighbor,128);
                b.writeUtf(f.there,160); b.writeUtf(f.tip,240);
            }
            if(s.sent!=null) {
                b.writeVarLong(s.sent.since());
                for(var f:s.sent.faces()) {
                    b.writeVarLong(f.charge());b.writeVarLong(f.droplets());b.writeVarLong(f.rotation());
                }
            }
            if(s.station!=null) LineStation.write(b,s.station);
        },b->{
            int menu=b.readVarInt();
            long tick=b.readVarLong();
            int mask=b.readUnsignedByte();
            var pos=(mask&1)==0?null:b.readBlockPos();
            var face=pos==null?null:Direction.STREAM_CODEC.decode(b);
            var state=(mask&2)==0?null:ComponentSerialization.STREAM_CODEC.decode(b);
            var remedy=state==null?null:ComponentSerialization.STREAM_CODEC.decode(b);
            List<Gauge> gauges=null;
            if((mask&4)!=0) {
                int count=b.readUnsignedByte();
                if(count>32) throw new IllegalArgumentException("Meter channel count");
                gauges=new ArrayList<>();
                while(count-->0) gauges.add(new Gauge(b.readUtf(100),b.readUtf(16),b.readVarLong(),b.readVarLong()));
                gauges=List.copyOf(gauges);
            }
            List<Face> faces=null;
            if((mask&8)!=0) {
                faces=new ArrayList<>();
                for(int i=0;i<6;i++) faces.add(new Face(b.readUtf(160),b.readUtf(128),b.readUtf(160),b.readUtf(240)));
                faces=List.copyOf(faces);
            }
            LineDispatch.Reading sent=null;
            if((mask&16)!=0) {
                long since=b.readVarLong();
                List<LineDispatch.Sent> totals=new ArrayList<>(6);
                for(int i=0;i<6;i++)totals.add(new LineDispatch.Sent(b.readVarLong(),b.readVarLong(),b.readVarLong()));
                sent=new LineDispatch.Reading(since,List.copyOf(totals));
            }
            return new Update(menu,tick,pos,face,state,remedy,gauges,faces,sent,(mask&32)==0?null:LineStation.read(b));
        });
    }

    static void register() {
        TYPE=Registry.register(BuiltInRegistries.MENU,Jugcraft.id("line_meter"),
                new MenuType<>((id,inventory)->new LineMeter(id,null,null,false),FeatureFlags.DEFAULT_FLAGS));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents.UNLOAD.register((server,level)->LineDispatch.unload(level));
        PayloadTypeRegistry.clientboundPlay().register(Update.ID,Update.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PipeWalk.Report.ID,PipeWalk.Report.CODEC);
        UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if (hand!=InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().is(FactoryDiagnostics.DEBUGGER)
                    || !level.hasChunkAt(hit.getBlockPos()) || !LineSurvey.supported(level,hit.getBlockPos())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) {
                if (!open(p,hit,false)) return InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS;
        });
    }

    public static boolean useStation(ServerPlayer p,BlockHitResult hit) {
        if(!p.level().hasChunkAt(hit.getBlockPos())) return false;
        var be=p.level().getBlockEntity(hit.getBlockPos());
        if(!(be instanceof ElectricPumpBlockEntity || be instanceof FluidTankBlockEntity)) return false;
        if(!p.isShiftKeyDown() && p.getMainHandItem().isEmpty()) return open(p,hit,true);
        if(!canReach(p,hit) || !RateGate.allow(p,"line_meter",4)) return false;
        var reading=LineSurvey.read(p,hit.getBlockPos(),hit.getDirection(),0);
        if(be instanceof ElectricPumpBlockEntity pump)
            p.sendOverlayMessage(Component.translatable("message.jugcraft.pump",
                    pump.energy().getAmount(),pump.energy().getCapacity(),pump.bufferedMb()));
        else {
            var total=reading.gauges.getLast();
            p.sendOverlayMessage(Component.literal(total.label+"   "+total.value+" / "+total.capacity+" mB"));
        }
        return true;
    }
    private static boolean open(ServerPlayer p,BlockHitResult hit,boolean direct) {
        if(!visible(p,hit,direct) || !RateGate.allow(p,"line_meter",4) || !ServerPlayNetworking.canSend(p,Update.ID))
            return false;
        return p.openMenu(new SimpleMenuProvider((id,inv,user)->new LineMeter(id,p,hit,direct),
                p.level().getBlockState(hit.getBlockPos()).getBlock().getName())).isPresent();
    }

    LineMeter(int id,ServerPlayer viewer,BlockHitResult target,boolean direct) {
        super(TYPE,id);
        this.direct=direct;
        this.viewer=viewer;
        this.target=target;
        world=viewer==null?null:viewer.level();
        original=world==null?null:world.getBlockState(target.getBlockPos()).getBlock();
        controller=world==null?null:LineSurvey.controller(world,target.getBlockPos());
    }
    public static boolean visible(ServerPlayer p,BlockHitResult hit) { return visible(p,hit,false); }
    private static boolean visible(ServerPlayer p,BlockHitResult hit,boolean direct) {
        return (direct ? p.getMainHandItem().isEmpty() : p.getMainHandItem().is(FactoryDiagnostics.DEBUGGER)) && canReach(p,hit);
    }
    private static boolean canReach(ServerPlayer p,BlockHitResult hit) {
        var l=p.level();
        var pos=hit.getBlockPos();
        if (!p.isAlive() || p.isSpectator() || Authority.isStandIn(p)
                || !p.isWithinBlockInteractionRange(pos,0) || !(Vec3.atCenterOf(pos).distanceToSqr(p.getEyePosition())<49)
                || !new AABB(pos).inflate(.002).contains(hit.getLocation()) || !LineSurvey.allowed(p,pos)) return false;
        var from=p.blockPosition();
        for (int x=Math.min(from.getX(),pos.getX())>>4;x<=Math.max(from.getX(),pos.getX())>>4;x++)
            for (int z=Math.min(from.getZ(),pos.getZ())>>4;z<=Math.max(from.getZ(),pos.getZ())>>4;z++)
                if (!l.hasChunkAt(new BlockPos(x<<4,pos.getY(),z<<4))) return false;
        var end=hit.getLocation().lerp(Vec3.atCenterOf(pos),.001);
        var ray=l.clip(new ClipContext(p.getEyePosition(),end,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        return ray.getType()==HitResult.Type.BLOCK && ray.getBlockPos().equals(pos);
    }
    @Override public boolean stillValid(Player p) {
        return viewer==null || p==viewer && p.level()==world && visible(viewer,target,direct)
                && world.getBlockState(target.getBlockPos()).is(original) && controller==LineSurvey.controller(world,target.getBlockPos());
    }
    @Override public boolean clickMenuButton(Player p,int id) {
        if(id>=PipeWalk.FIRST && id<PipeWalk.SHAFT+6) {
            if(viewer==null || p!=viewer || viewer.containerMenu!=this || !stillValid(viewer)
                    || !RateGate.allow(viewer,"pipe_walk",8))return false;
            Direction side=Direction.values()[(id-PipeWalk.FIRST)%6];
            ServerPlayNetworking.send(viewer,id>=PipeWalk.SHAFT
                    ? ShaftWalk.read(viewer,target.getBlockPos(),side,containerId)
                    : id>=PipeWalk.POWER
                    ? PowerWalk.read(viewer,target.getBlockPos(),side,containerId)
                    : id>=PipeWalk.ITEMS
                    ? ItemWalk.read(viewer,target.getBlockPos(),side,containerId)
                    : PipeWalk.read(viewer,target.getBlockPos(),side,containerId));
            return true;
        }
        if(!direct || viewer==null || p!=viewer || viewer.containerMenu!=this || !stillValid(viewer)
                || !viewer.mayBuild() || !(controller instanceof ElectricPumpBlockEntity pump)
                || !RateGate.allow(viewer,"pump_controls",2)) return false;
        if(id==PumpControl.BIND && pump.factoryPump() && pump.owner==null) {
            pump.owner=p.getUUID();
            pump.setChanged();
        } else {
            var changed=pump.control().change(id);
            if(changed.equals(pump.control())) return false;
            pump.configure(changed);
        }
        next=0;
        return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int slot) { return ItemStack.EMPTY; }
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if(viewer==null || viewer.containerMenu!=this) return;
        var update=poll();
        if(update!=null) ServerPlayNetworking.send(viewer,update);
    }
    Update poll() {
        if(viewer==null || world.getGameTime()<next || !stillValid(viewer)) return null;
        next=world.getGameTime()+10;
        if(counter==null) counter=LineDispatch.open(world,target.getBlockPos());
        var sample=LineSurvey.read(viewer,target.getBlockPos(),target.getDirection(),containerId,counter,direct);
        var update=Update.between(previous,sample);
        previous=sample;
        return update;
    }
    @Override public void removed(Player player) {
        if(counter!=null){counter.close();counter=null;}
        super.removed(player);
    }
    public void accept(Update update) {
        if (update.menu!=containerId || viewer!=null) return;
        Sample sample=update.apply(latest());
        if(sample==null) return;
        if (history.size()==61) history.removeFirst();
        history.addLast(sample);
    }
    public Sample latest() { return history.peekLast(); }
    public Iterable<Sample> history() { return history; }
}
