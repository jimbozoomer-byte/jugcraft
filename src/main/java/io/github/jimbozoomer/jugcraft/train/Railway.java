package io.github.jimbozoomer.jugcraft.train;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** World-local railway stations. The timetable follows the same dawn clock in every dimension. */
public final class Railway {
    private Railway() {}
    public static final List<Integer> DWELL=List.of(0,5,10,20,30,60);
    public static final List<Integer> HOURS=List.of(0,1,2,3,4,6,8,12,24);
    public static final IntegerProperty ASPECT=IntegerProperty.create("aspect",0,3);
    private static BlockEntityType<Stop> stops;

    public static String clock(long time) {
        int minutes=(int)((Math.floorMod(time,24000L)+6000)%24000*1440/24000);
        return (minutes<600?"0":"")+minutes/60+":"+(minutes%60<10?"0":"")+minutes%60;
    }

    public record Plan(String name,int dwell,int hours,int quarter) {
        public static final Plan DEFAULT=new Plan("Platform",10,0,24);
        public static final Codec<Plan> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.string(1,32).fieldOf("name").forGetter(Plan::name),
                Codec.intRange(0,60).fieldOf("dwell").forGetter(Plan::dwell),
                Codec.intRange(0,24).fieldOf("hours").forGetter(Plan::hours),
                Codec.intRange(0,95).fieldOf("quarter").forGetter(Plan::quarter)).apply(i,Plan::new));
        public boolean valid() {
            return name.length()<=32 && quarter>=0 && quarter<96 && !name.isBlank() && name.equals(name.strip()) && name.codePoints().noneMatch(c->Character.isISOControl(c) || c==167)
                    && DWELL.contains(dwell) && HOURS.contains(hours) && (dwell>0 || hours==0);
        }
        public long departure(long now,long boarding) {
            long first=now+boarding;
            if (hours==0) return first;
            return first+Math.floorMod(quarter*250L-6000-first,hours*1000L);
        }
    }

    public record Board(BlockPos front,BlockPos bed,Plan plan,boolean edit,int aspect) implements CustomPacketPayload {
        public static final Type<Board> TYPE=new Type<>(Jugcraft.id("railway_board"));
        private static final Codec<Board> CODEC=RecordCodecBuilder.create(i->i.group(
                BlockPos.CODEC.fieldOf("front").forGetter(Board::front),BlockPos.CODEC.fieldOf("bed").forGetter(Board::bed),
                Plan.CODEC.fieldOf("plan").forGetter(Board::plan),Codec.BOOL.fieldOf("edit").forGetter(Board::edit),
                Codec.INT.fieldOf("aspect").forGetter(Board::aspect)).apply(i,Board::new));
        @Override public Type<Board> type() { return TYPE; }
    }
    public record Edit(String dimension,BlockPos front,BlockPos bed,Plan before,Plan plan) implements CustomPacketPayload {
        public static final Type<Edit> TYPE=new Type<>(Jugcraft.id("railway_edit"));
        private static final Codec<Edit> CODEC=RecordCodecBuilder.create(i->i.group(
                Codec.string(1,256).fieldOf("world").forGetter(Edit::dimension),
                BlockPos.CODEC.fieldOf("front").forGetter(Edit::front),BlockPos.CODEC.fieldOf("bed").forGetter(Edit::bed),
                Plan.CODEC.fieldOf("before").forGetter(Edit::before),Plan.CODEC.fieldOf("plan").forGetter(Edit::plan)).apply(i,Edit::new));
        @Override public Type<Edit> type() { return TYPE; }
    }

    public static void register() {
        Block bed=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("railway_station_bed"));
        stops=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("railway_station"),
                FabricBlockEntityTypeBuilder.create(Stop::new,bed).build());
        FreightTransfer.register();
        PayloadTypeRegistry.clientboundPlay().register(Board.TYPE,ByteBufCodecs.fromCodecWithRegistries(Board.CODEC));
        PayloadTypeRegistry.serverboundPlay().register(Edit.TYPE,ByteBufCodecs.fromCodecWithRegistries(Edit.CODEC));
        ServerPlayNetworking.registerGlobalReceiver(Edit.TYPE,(request,ctx)->edit(ctx.player(),request));
    }

    public static final class Stop extends BlockEntity {
        private Plan plan=Plan.DEFAULT;
        private Stop(BlockPos pos,BlockState state) { super(stops,pos,state); }
        public Plan plan() { return plan; }
        public boolean requiresStop(ServerLevel l) { return plan.dwell()>0 || l.hasNeighborSignal(worldPosition); }
        private int aspect(ServerLevel l) {
            if (TrackPoint.ends(l.getBlockState(worldPosition.above()))==null) return 0;
            if (l.hasNeighborSignal(worldPosition)) return 3;
            return l.getEntitiesOfClass(Locomotive.class,new net.minecraft.world.phys.AABB(worldPosition.above()),
                    e->e.track()!=null && e.track().rail().equals(worldPosition.above()) && e.speed()==0).isEmpty()?1:2;
        }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.store("plan",Plan.CODEC,plan);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            plan=in.read("plan",Plan.CODEC).filter(Plan::valid).orElse(Plan.DEFAULT);
        }
    }

    /** Straight across the platform, either level with the rail or raised one block. Never cross a floor. */
    private static Stop linked(ServerLevel l,BlockPos front) {
        if (l.getBlockEntity(front) instanceof Stop stop) return stop;
        if (!(l.getBlockState(front).getBlock() instanceof Indicator)) return null;
        for(int distance=1;distance<=4;distance++) {
            Stop found=null;
            for(var side:Direction.Plane.HORIZONTAL) for(int down=1;down<=2;down++) {
                var pos=front.relative(side,distance).below(down);
                if (l.hasChunkAt(pos) && l.getBlockEntity(pos) instanceof Stop candidate) {
                    if (found!=null) return null;
                    found=candidate;
                }
            }
            if(found!=null) return found;
        }
        return null;
    }
    private static boolean allowed(ServerPlayer p,BlockPos front,Stop stop) {
        return p.isAlive() && !p.isSpectator() && p.isWithinBlockInteractionRange(front,0)
                && Authority.mayChange(p.level(),p,front) && Authority.mayChange(p.level(),p,stop.getBlockPos());
    }
    private static void show(ServerPlayer p,BlockPos front) {
        Stop stop=linked(p.level(),front);
        if(stop==null) {
            p.sendSystemMessage(Component.literal("Line up with one station bed, 1–4 blocks across. Stand the board at rail height or one higher."));
        } else if(ServerPlayNetworking.canSend(p,Board.TYPE)) {
            ServerPlayNetworking.send(p,new Board(front,stop.getBlockPos(),stop.plan,allowed(p,front,stop),stop.aspect(p.level())));
        }
    }
    public static boolean edit(ServerPlayer p,Edit request) {
        ServerLevel l=p.level();
        BlockPos front=request.front;
        if(!RateGate.allow(p,"railway_edit",4) || !request.plan.valid() || !l.dimension().identifier().toString().equals(request.dimension)
                || !p.isWithinBlockInteractionRange(front,0) || !l.hasChunkAt(front)
                || !(p.pick(p.blockInteractionRange(),1,false) instanceof BlockHitResult hit)
                || hit.getType()!=HitResult.Type.BLOCK || !front.equals(hit.getBlockPos())) return false;
        var stop=linked(l,front);
        if(stop==null || !request.bed.equals(stop.getBlockPos()) || !allowed(p,front,stop)) return false;
        if(!stop.plan.equals(request.before)) {
            p.sendSystemMessage(Component.literal("The timetable changed. Reopen it before editing."));
            return false;
        }
        stop.plan=request.plan;
        stop.setChanged();
        p.sendSystemMessage(Component.literal("Saved "+stop.plan.name()+". The next arrival uses this timetable."));
        return true;
    }

    public static final class Bed extends Block implements EntityBlock {
        public Bed(Properties p) { super(p.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)); }
        @Override public Stop newBlockEntity(BlockPos pos,BlockState state) { return new Stop(pos,state); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if (p instanceof ServerPlayer player) show(player,pos);
            return InteractionResult.SUCCESS;
        }
    }
    public static final class Indicator extends FacingDecorationBlock {
        public Indicator(Properties p,double[] box) {
            super(p.lightLevel(s->s.getValue(ASPECT)==0?0:7),box);
            registerDefaultState(defaultBlockState().setValue(ASPECT,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ASPECT);
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if(!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random) {
            var stop=linked(l,pos);
            int aspect=stop==null ? 0 : stop.aspect(l);
            if(state.getValue(ASPECT)!=aspect) l.setBlock(pos,state.setValue(ASPECT,aspect),2);
            l.scheduleTick(pos,this,20);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(p instanceof ServerPlayer player) show(player,pos);
            return InteractionResult.SUCCESS;
        }
    }
}
