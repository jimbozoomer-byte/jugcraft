package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidTankBlock;
import io.github.jimbozoomer.jugcraft.fluid.TankGaugeBlock;
import io.github.jimbozoomer.jugcraft.train.Railway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/** Passive windows and shift signals. Only instruments which measure a neighbour schedule ticks. */
final class MillFittings {
    private MillFittings() {}

    static final class Sash extends FacingDecorationBlock {
        private static final BooleanProperty CW=BooleanProperty.create("clockwise"), CCW=BooleanProperty.create("counterclockwise"),
                UP=BlockStateProperties.UP, DOWN=BlockStateProperties.DOWN;
        Sash(Properties p,double[][] boxes) {
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(CW,false).setValue(CCW,false).setValue(UP,false).setValue(DOWN,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CW,CCW,UP,DOWN);
        }
        private BlockState edge(BlockState s,Direction d,BlockState next) {
            var f=s.getValue(FACING);
            var side=d==Direction.UP?UP:d==Direction.DOWN?DOWN:d==f.getClockWise()?CW:d==f.getCounterClockWise()?CCW:null;
            if (side==null) return s;
            return s.setValue(side,next.is(this) && next.getValue(FACING).getAxis()==f.getAxis());
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s=defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
            for (var d:Direction.values()) s=edge(s,d,c.getLevel().getBlockState(c.getClickedPos().relative(d)));
            return s;
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
                Direction d,BlockPos other,BlockState neighbor,RandomSource random) {
            return edge(s,d,neighbor);
        }
        @Override protected BlockState mirror(BlockState s,Mirror m) {
            return m==Mirror.NONE?s:super.mirror(s,m).setValue(CW,s.getValue(CCW)).setValue(CCW,s.getValue(CW));
        }
    }

    static final class Signal extends FacingDecorationBlock {
        private static final BooleanProperty LIT=BlockStateProperties.LIT;
        private final boolean bell;
        Signal(Properties p,double[][] boxes,boolean bell) {
            super(bell?p:p.lightLevel(s->s.getValue(LIT)?15:0),boxes);
            this.bell=bell;
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite())
                    .setValue(LIT,c.getLevel().hasNeighborSignal(c.getClickedPos()));
        }
        private void ring(Level l,BlockPos pos) {
            l.playSound(null,pos,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,.85f,1.45f);
        }
        @Override protected void neighborChanged(BlockState s,Level l,BlockPos pos,Block changed,Orientation orientation,boolean moving) {
            if (l.isClientSide()) return;
            boolean on=l.hasNeighborSignal(pos);
            if (on==s.getValue(LIT)) return;
            l.setBlockAndUpdate(pos,s.setValue(LIT,on));
            if (bell && on) ring(l,pos);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (!bell) return InteractionResult.PASS;
            if (!l.isClientSide()) ring(l,pos);
            return InteractionResult.SUCCESS;
        }
    }

    static final class Clock extends FacingDecorationBlock {
        Clock(Properties p,double[][] boxes) { super(p,boxes); }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (l instanceof ServerLevel server) player.sendOverlayMessage(Component.literal("Factory time  "+Railway.clock(Sky.time(server.getServer().overworld()))));
            return InteractionResult.SUCCESS;
        }
    }

    /** Zero encodes a disconnected dial. One through sixteen encode comparator levels zero through fifteen.
     * Reading the cached value on comparator updates prevents a feedback loop through adjacent devices. */
    static final class Meter extends FacingDecorationBlock {
        private static final IntegerProperty READING=IntegerProperty.create("reading",0,16);
        private final String kind;
        private record Sample(int signal,Component label) {
            static Sample missing(String text) { return new Sample(-1,Component.literal(text)); }
        }
        Meter(Properties p,double[][] boxes,String kind) {
            super(p,boxes);
            this.kind=kind;
            registerDefaultState(defaultBlockState().setValue(READING,0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(READING);
        }
        static int reading(BlockState s){return s.getValue(READING)-1;}
        private static int strength(long stored,long capacity) {
            if (stored<=0) return 0;
            if (stored>=capacity) return 15;
            return Math.min(14,1+(int)(14.0*stored/capacity));
        }
        private Sample read(ServerLevel l,BlockPos pos,BlockState s,boolean detail) {
            var face=s.getValue(FACING);
            var source=pos.relative(face.getOpposite());
            if (!l.hasChunkAt(source)) return Sample.missing("The block behind this meter is outside the loaded area.");
            if (kind.equals("energy")) {
                var e=EnergyStorage.SIDED.find(l,source,face);
                if (e==null || e.getCapacity()<=0) return Sample.missing("Place against a readable JE port on the back of this meter.");
                long amount=e.getAmount(),capacity=e.getCapacity();
                return new Sample(strength(amount,capacity),detail?Component.literal(amount+" / "+capacity+" JE stored"):null);
            }
            if (kind.equals("tank")) {
                var tank=TankGaugeBlock.read(TankGaugeBlock.watched(l,pos,s));
                if (tank.capacity()<=0) return Sample.missing("Face the meter away from the tank's fluid port.");
                return new Sample(strength(tank.amount(),tank.capacity()),detail?
                        FluidTankBlock.describe(tank.fluid(),tank.amount(),tank.capacity()):null);
            }
            // Respect vanilla container fullness, including partial stacks and paired chests.
            var block=l.getBlockState(source);
            if (!(l.getBlockEntity(source) instanceof Container) || !block.hasAnalogOutputSignal())
                return Sample.missing("Place the back against a container that supports a comparator.");
            int signal=Math.clamp(block.getAnalogOutputSignal(l,source,face),0,15);
            return new Sample(signal,detail?Component.literal("Stock signal  "+signal+" / 15"):null);
        }
        @Override protected void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moved) {
            if (!old.is(this) && !l.isClientSide()) l.scheduleTick(pos,this,1);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            int n=read(l,pos,s,false).signal+1;
            if (n!=s.getValue(READING)) l.setBlockAndUpdate(pos,s.setValue(READING,n));
            l.scheduleTick(pos,this,20);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction d) {
            return Math.max(0,s.getValue(READING)-1);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (l instanceof ServerLevel server) player.sendOverlayMessage(read(server,pos,s,true).label);
            return InteractionResult.SUCCESS;
        }
    }
}
