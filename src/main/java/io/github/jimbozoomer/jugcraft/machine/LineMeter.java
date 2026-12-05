package io.github.jimbozoomer.jugcraft.machine;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.*;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.FactoryDiagnostics;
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

/** A read-only instrument. Vanilla opening and closing own the subscription. No client-directed surveys. */
public final class LineMeter extends AbstractContainerMenu {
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
                         List<Gauge> gauges,List<Face> faces,LineDispatch.Reading sent) implements CustomPacketPayload {
        public static final Type<Sample> ID=new Type<>(Jugcraft.id("line_sample"));
        @Override public Type<Sample> type() { return ID; }
        private static final StreamCodec<RegistryFriendlyByteBuf,Sample> CODEC=StreamCodec.of((b,s)->{
            b.writeVarInt(s.menu);
            b.writeVarLong(s.tick);
            b.writeBlockPos(s.pos);
            Direction.STREAM_CODEC.encode(b,s.face);
            ComponentSerialization.STREAM_CODEC.encode(b,s.state);
            ComponentSerialization.STREAM_CODEC.encode(b,s.remedy);
            b.writeByte(s.gauges.size());
            for (Gauge g:s.gauges) {
                b.writeUtf(g.label,100); b.writeUtf(g.unit,16);
                b.writeVarLong(g.value); b.writeVarLong(g.capacity);
            }
            for (Face f:s.faces) {
                b.writeUtf(f.here,160); b.writeUtf(f.neighbor,128);
                b.writeUtf(f.there,160); b.writeUtf(f.tip,240);
            }
            b.writeBoolean(s.sent!=null);
            if(s.sent!=null) {
                b.writeVarLong(s.sent.since());
                for(var f:s.sent.faces()) {
                    b.writeVarLong(f.charge());b.writeVarLong(f.droplets());b.writeVarLong(f.rotation());
                }
            }
        },b->{
            int menu=b.readVarInt();
            long tick=b.readVarLong();
            var pos=b.readBlockPos();
            var face=Direction.STREAM_CODEC.decode(b);
            var state=ComponentSerialization.STREAM_CODEC.decode(b);
            var remedy=ComponentSerialization.STREAM_CODEC.decode(b);
            int count=b.readUnsignedByte();
            if (count>32) throw new IllegalArgumentException("Meter channel count");
            List<Gauge> gauges=new ArrayList<>();
            while (count-->0) gauges.add(new Gauge(b.readUtf(100),b.readUtf(16),b.readVarLong(),b.readVarLong()));
            List<Face> faces=new ArrayList<>();
            for (int i=0;i<6;i++) faces.add(new Face(b.readUtf(160),b.readUtf(128),b.readUtf(160),b.readUtf(240)));
            LineDispatch.Reading sent=null;
            if(b.readBoolean()) {
                long since=b.readVarLong();
                List<LineDispatch.Sent> totals=new ArrayList<>(6);
                for(int i=0;i<6;i++)totals.add(new LineDispatch.Sent(b.readVarLong(),b.readVarLong(),b.readVarLong()));
                sent=new LineDispatch.Reading(since,List.copyOf(totals));
            }
            return new Sample(menu,tick,pos,face,state,remedy,List.copyOf(gauges),List.copyOf(faces),sent);
        });
    }

    static void register() {
        TYPE=Registry.register(BuiltInRegistries.MENU,Jugcraft.id("line_meter"),
                new MenuType<>((id,inventory)->new LineMeter(id,null,null),FeatureFlags.DEFAULT_FLAGS));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents.UNLOAD.register((server,level)->LineDispatch.unload(level));
        PayloadTypeRegistry.clientboundPlay().register(Sample.ID,Sample.CODEC);
        UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if (hand!=InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().is(FactoryDiagnostics.DEBUGGER)
                    || !level.hasChunkAt(hit.getBlockPos()) || !LineSurvey.supported(level,hit.getBlockPos())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) {
                if (!visible(p,hit) || !RateGate.allow(p,"line_meter",4) || !ServerPlayNetworking.canSend(p,Sample.ID))
                    return InteractionResult.FAIL;
                p.openMenu(new SimpleMenuProvider((id,inv,user)->new LineMeter(id,p,hit),
                        level.getBlockState(hit.getBlockPos()).getBlock().getName()));
            }
            return InteractionResult.SUCCESS;
        });
    }

    private LineMeter(int id,ServerPlayer viewer,BlockHitResult target) {
        super(TYPE,id);
        this.viewer=viewer;
        this.target=target;
        world=viewer==null?null:viewer.level();
        original=world==null?null:world.getBlockState(target.getBlockPos()).getBlock();
        controller=world==null?null:LineSurvey.controller(world,target.getBlockPos());
    }
    public static boolean visible(ServerPlayer p,BlockHitResult hit) {
        var l=p.level();
        var pos=hit.getBlockPos();
        if (!p.isAlive() || p.isSpectator() || Authority.isStandIn(p) || !p.getMainHandItem().is(FactoryDiagnostics.DEBUGGER)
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
        return viewer==null || p==viewer && p.level()==world && visible(viewer,target)
                && world.getBlockState(target.getBlockPos()).is(original) && controller==LineSurvey.controller(world,target.getBlockPos());
    }
    @Override public ItemStack quickMoveStack(Player p,int slot) { return ItemStack.EMPTY; }
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer==null || viewer.containerMenu!=this || world.getGameTime()<next) return;
        next=world.getGameTime()+10;
        if (stillValid(viewer)) {
            if(counter==null)counter=LineDispatch.open(world,target.getBlockPos());
            ServerPlayNetworking.send(viewer,LineSurvey.read(viewer,target.getBlockPos(),target.getDirection(),containerId,counter.read()));
        }
    }
    @Override public void removed(Player player) {
        if(counter!=null){counter.close();counter=null;}
        super.removed(player);
    }
    public void accept(Sample sample) {
        if (sample.menu!=containerId || viewer!=null) return;
        if (history.size()==61) history.removeFirst();
        history.addLast(sample);
    }
    public Sample latest() { return history.peekLast(); }
    public Iterable<Sample> history() { return history; }
}
