package io.github.jimbozoomer.jugcraft.agriculture;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

public final class Tideworks {
    private Tideworks() {}
    private record Piece(String id, String kind, double[] box) {}
    public static final int CAPACITY = 24_000;
    public static final IntegerProperty DIAL = IntegerProperty.create("reading",0,15);
    public static final BooleanProperty CURRENT = BooleanProperty.create("current");
    private static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final List<Direction> SIDES = List.of(Direction.values());
    private static BlockEntityType<Station> stations;

    public record Report(boolean coast, String status, long energy) implements CustomPacketPayload {
        public static final Type<Report> TYPE = new Type<>(Jugcraft.id("tide_report"));
        private static final Codec<Report> CODEC = RecordCodecBuilder.create(i->i.group(
                Codec.BOOL.fieldOf("coast").forGetter(Report::coast),
                Codec.STRING.fieldOf("status").forGetter(Report::status),
                Codec.LONG.fieldOf("energy").forGetter(Report::energy)).apply(i,Report::new));
        @Override public Type<Report> type() { return TYPE; }
    }

    static void register() {
        try (var in=new InputStreamReader(Objects.requireNonNull(Tideworks.class
                .getResourceAsStream("/data/jugcraft/tideworks.json")), StandardCharsets.UTF_8)) {
            for (Piece piece:new Gson().fromJson(in,Piece[].class)) {
                Block base=switch(piece.kind) {
                    case "station","dial","bell","iron","beacon" -> Blocks.IRON_BLOCK;
                    case "cloth","flag" -> Blocks.WOOL.white();
                    default -> Blocks.SPRUCE_PLANKS;
                };
                ChristmasFurnishings.register(piece.id,base,p->switch(piece.kind) {
                    case "station" -> new Engine(p.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)
                            .lightLevel(s->s.getValue(LIT)?6:0),piece.box);
                    case "dial" -> new Gauge(p,piece.box);
                    case "bell" -> new HighBell(p.lightLevel(s->s.getValue(LIT)?9:0),piece.box);
                    case "beacon" -> new FacingDecorationBlock(p.lightLevel(s->13),piece.box);
                    case "chair" -> new HomeInteriors.Chair(p,piece.box[4],piece.box);
                    case "flag" -> new FacingDecorationBlock(p.noCollision(),piece.box);
                    case "boards","cloth" -> new Block(p);
                    default -> new FacingDecorationBlock(p,piece.box);
                }, piece.kind.equals("station") || piece.id.equals("tidal_buoy") ? WaterlineItem::new : BlockItem::new);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read harbor catalog",e);
        }
        Block engine=BuiltInRegistries.BLOCK.getValue(Jugcraft.id("tidal_generator"));
        stations=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Jugcraft.id("tidal_generator"),
                FabricBlockEntityTypeBuilder.create(Station::new,engine).build());
        EnergyStorage.SIDED.registerForBlockEntity((station,side)->station.power,stations);
        PayloadTypeRegistry.clientboundPlay().register(Report.TYPE,ByteBufCodecs.fromCodecWithRegistries(Report.CODEC));
    }

    /** As easy to float as a lily pad, while retaining ordinary placement on a pier or against a support. */
    private static final class WaterlineItem extends BlockItem {
        WaterlineItem(Block block, Properties properties) { super(block,properties); }
        private InteractionResult floatOn(Level level,Player player,InteractionHand hand) {
            var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.SOURCE_ONLY);
            BlockPos pos=hit.getBlockPos();
            if (hit.getType()!=HitResult.Type.BLOCK || hit.getDirection()!=Direction.UP || !source(level,pos))
                return InteractionResult.PASS;
            BlockPos above=pos.above();
            if (!level.getBlockState(above).canBeReplaced() || !level.mayInteract(player,above)
                    || player instanceof ServerPlayer p && !Authority.mayChange(p.level(),p,above))
                return InteractionResult.FAIL;
            return super.useOn(new UseOnContext(player,hand,hit.withPosition(above)));
        }
        @Override public InteractionResult use(Level l,Player p,InteractionHand hand) { return floatOn(l,p,hand); }
        @Override public InteractionResult useOn(UseOnContext c) {
            if (c.getPlayer()!=null) {
                var result=floatOn(c.getLevel(),c.getPlayer(),c.getHand());
                if (result!=InteractionResult.PASS) return result;
            }
            return super.useOn(c);
        }
    }

    public static boolean coast(Level l,BlockPos pos) {
        var biome=l.getBiome(pos);
        return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
    }

    /** Ten samples once a second. Never create a ticket for a neighboring chunk. */
    public static String check(Level l,BlockPos pos) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) return "Machine generation is disabled";
        if (l.dimension()!=Level.OVERWORLD) return "Build in the Overworld";
        if (l.hasNeighborSignal(pos)) return "Paused by redstone";
        BlockPos center=pos.below();
        for (var at:BlockPos.betweenClosed(center.offset(-1,0,-1),center.offset(1,0,1))) {
            if (!l.hasChunkAt(at)) return "Waiting for the harbor to load";
            if (!source(l,at)) return "Fill a 3 x 3 layer of still water below";
        }
        return source(l,center.below()) ? "" : "Deepen the middle by one water block";
    }
    private static boolean source(Level l,BlockPos at) {
        var fluid=l.getFluidState(at);
        return fluid.is(FluidTags.WATER) && fluid.isSource() && l.getBlockState(at).getCollisionShape(l,at).isEmpty();
    }

    private static void open(ServerPlayer p,BlockPos pos,String status,long energy) {
        if (!RateGate.allow(p,"tide_report",4)) return;
        if (p.level().dimension()!=Level.OVERWORLD) {
            p.sendSystemMessage(Component.literal("Tide instruments follow the Overworld moon. Use them in the Overworld."));
            return;
        }
        if (ServerPlayNetworking.canSend(p,Report.TYPE)) ServerPlayNetworking.send(p,new Report(coast(p.level(),pos),status,energy));
    }

    private static final class Engine extends FacingDecorationBlock implements EntityBlock, EnergyConnectable {
        Engine(Properties p,double[] box) { super(p,box); registerDefaultState(defaultBlockState().setValue(LIT,false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override public Station newBlockEntity(BlockPos pos,BlockState state) { return new Station(pos,state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState state,BlockEntityType<T> type) {
            return !l.isClientSide() && type==stations ? (world,pos,s,be)->((Station)be).tick((ServerLevel)world,pos,s) : null;
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction side) {
            return l.getBlockEntity(pos) instanceof Station e ? e.fill() : 0;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if (p instanceof ServerPlayer player && l.getBlockEntity(pos) instanceof Station e) {
                String problem=check(l,pos);
                open(player,pos,problem.isEmpty() ? e.power.getAmount()==CAPACITY ? "Buffer full" : "Intake ready" : problem,e.power.getAmount());
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Station extends BlockEntity {
        private final SimpleEnergyStorage power=new SimpleEnergyStorage(CAPACITY,0,128,this::energyChanged);
        private int rate, lastFill=-1;
        private boolean sampled;
        Station(BlockPos pos,BlockState state) { super(stations,pos,state); }
        // Mark the chunk dirty without asking every nearby comparator to resample on each JE transfer.
        // The tick publishes only changes to the 0–15 fill signal.
        private void energyChanged() {
            if (level!=null) level.blockEntityChanged(worldPosition);
        }
        private int fill() { return (int)((power.getAmount()*15+CAPACITY-1)/CAPACITY); }
        private void tick(ServerLevel l,BlockPos pos,BlockState state) {
            if (!sampled || Math.floorMod(l.getGameTime()+pos.asLong(),20)==0) {
                sampled=true;
                rate=check(l,pos).isEmpty() ? Tides.output(Sky.time(l),coast(l,pos)) : 0;
            }
            if (rate>0 && power.getAmount()<CAPACITY) {
                power.setAmount(power.getAmount()+rate);
                energyChanged();
            }
            if (power.getAmount()>0) EnergyNetworks.pushToNeighbors(l,pos,power,128,SIDES);
            boolean running=rate>0 && power.getAmount()<CAPACITY;
            if (state.getValue(LIT)!=running) l.setBlock(pos,state.setValue(LIT,running),2);
            int now=fill();
            if (lastFill!=now) {
                lastFill=now;
                l.updateNeighbourForOutputSignal(pos,state.getBlock());
            }
        }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putLong("energy",power.getAmount());
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            power.setAmount(in.getLongOr("energy",0));
            sampled=false;
            lastFill=-1;
        }
    }

    /** One scheduled sample per second. Changes publish only when the instrument actually moves. */
    private abstract static class Instrument extends FacingDecorationBlock {
        Instrument(Properties p,double[] box) { super(p,box); }
        abstract void sample(ServerLevel l,BlockPos pos,BlockState state);
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if (!l.isClientSide() && !old.is(this)) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random) {
            sample(l,pos,state);
            l.scheduleTick(pos,this,20);
        }
    }

    private static final class Gauge extends Instrument {
        Gauge(Properties p,double[] box) {
            super(p,box);
            registerDefaultState(defaultBlockState().setValue(DIAL,0).setValue(CURRENT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(DIAL,CURRENT);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction side) { return s.getValue(DIAL); }
        @Override void sample(ServerLevel l,BlockPos pos,BlockState state) {
            int value=l.dimension()==Level.OVERWORLD ? Tides.signal(Sky.time(l),state.getValue(CURRENT)) : 0;
            if (state.getValue(DIAL)!=value) l.setBlockAndUpdate(pos,state.setValue(DIAL,value));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if (p instanceof ServerPlayer player) {
                if (p.isShiftKeyDown()) {
                    if (!Authority.mayChange(player.level(),player,pos)) return InteractionResult.FAIL;
                    boolean current=!state.getValue(CURRENT);
                    int value=l.dimension()==Level.OVERWORLD ? Tides.signal(Sky.time(l),current) : 0;
                    l.setBlockAndUpdate(pos,state.setValue(CURRENT,current).setValue(DIAL,value));
                    player.sendSystemMessage(Component.literal(current ? "Gold dial   /   Current strength" : "Blue dial   /   Tide height"));
                } else open(player,pos,state.getValue(CURRENT) ? "Current strength" : "Tide height",-1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class HighBell extends Instrument {
        HighBell(Properties p,double[] box) { super(p,box); registerDefaultState(defaultBlockState().setValue(LIT,false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override protected boolean isSignalSource(BlockState state) { return true; }
        @Override protected int getSignal(BlockState state,BlockGetter l,BlockPos pos,Direction side) {
            return state.getValue(LIT) ? 15 : 0;
        }
        @Override void sample(ServerLevel l,BlockPos pos,BlockState state) {
            boolean high=l.dimension()==Level.OVERWORLD && Tides.height(Sky.time(l))==15;
            if (high==state.getValue(LIT)) return;
            l.setBlockAndUpdate(pos,state.setValue(LIT,high));
            if (high) l.playSound(null,pos,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,.7f,.74f);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if (p instanceof ServerPlayer player) open(player,pos,"Bell rings at the start of high water",-1);
            return InteractionResult.SUCCESS;
        }
    }
}
