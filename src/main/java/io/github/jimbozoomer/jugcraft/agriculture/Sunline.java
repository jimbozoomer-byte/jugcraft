package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lightweight architectural fittings. No ticking or per-position storage. */
final class Sunline {
    private Sunline() {}

    private static boolean mayAdjust(Level l,Player p,BlockPos pos) {
        return !p.isSpectator() && (!(l instanceof ServerLevel s) ||
                Authority.mayChange(s,p,pos) || TownProtection.allowsPublicUse(p,s,pos));
    }

    static final class Door extends DoorBlock {
        Door(Properties p) { super(BlockSetType.COPPER,p); }
    }

    /** Roof glass sits flush with the top of full roof blocks. Edge caps return when a neighbour goes. */
    static final class Roof extends Block {
        private static final VoxelShape PANE=Block.box(0,13,0,16,16,16);
        private static BooleanProperty side(Direction d) { return PipeBlock.PROPERTY_BY_DIRECTION.get(d); }
        Roof(Properties p) {
            super(p);
            BlockState s=defaultBlockState();
            for(var d:Direction.Plane.HORIZONTAL)s=s.setValue(side(d),false);
            registerDefaultState(s);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            for(var d:Direction.Plane.HORIZONTAL)b.add(side(d));
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return PANE;}
        @Override protected boolean propagatesSkylightDown(BlockState s){return true;}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var s=defaultBlockState();
            for(var d:Direction.Plane.HORIZONTAL)
                s=s.setValue(side(d),c.getLevel().getBlockState(c.getClickedPos().relative(d)).is(this));
            return s;
        }
        @Override protected BlockState updateShape(BlockState s,LevelReader l,ScheduledTickAccess ticks,BlockPos pos,
                Direction d,BlockPos other,BlockState next,RandomSource random) {
            return d.getAxis().isHorizontal()?s.setValue(side(d),next.is(this)):s;
        }
        @Override protected BlockState rotate(BlockState s,Rotation r) {
            var out=s;
            for(var d:Direction.Plane.HORIZONTAL)out=out.setValue(side(r.rotate(d)),s.getValue(side(d)));
            return out;
        }
        @Override protected BlockState mirror(BlockState s,Mirror m) {
            var out=s;
            for(var d:Direction.Plane.HORIZONTAL)out=out.setValue(side(m.mirror(d)),s.getValue(side(d)));
            return out;
        }
    }

    /** Sliding transom packs into its header. Redstone edges and a hand latch both work. */
    static final class Vent extends FacingDecorationBlock {
        private static final BooleanProperty OPEN=BlockStateProperties.OPEN, POWERED=BlockStateProperties.POWERED;
        private static final VoxelShape NS=Block.box(0,12,6,16,16,10), EW=Block.box(6,12,0,10,16,16);
        Vent(Properties p,double[][] boxes) {
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(OPEN,false).setValue(POWERED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN,POWERED);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx) {
            if(!s.getValue(OPEN))return super.getShape(s,l,pos,ctx);
            return s.getValue(FACING).getAxis()==Direction.Axis.Z?NS:EW;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            boolean on=c.getLevel().hasNeighborSignal(c.getClickedPos());
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite())
                    .setValue(OPEN,on).setValue(POWERED,on);
        }
        private void slide(Level l,BlockPos pos,BlockState s,boolean open) {
            if(s.getValue(OPEN)!=open)l.playSound(null,pos,open?SoundEvents.IRON_TRAPDOOR_OPEN:SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS,.45f,1.35f);
            l.setBlockAndUpdate(pos,s.setValue(OPEN,open));
        }
        @Override protected void neighborChanged(BlockState s,Level l,BlockPos pos,Block changed,Orientation o,boolean moving) {
            if(l.isClientSide())return;
            boolean on=l.hasNeighborSignal(pos);
            if(on!=s.getValue(POWERED))slide(l,pos,s.setValue(POWERED,on),on);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(!mayAdjust(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide())slide(l,pos,s,!s.getValue(OPEN));
            return InteractionResult.SUCCESS;
        }
    }

    /** The lit bay number is also a readable 1–12 selector for a comparator. */
    static final class Number extends FacingDecorationBlock {
        private static final IntegerProperty BAY=IntegerProperty.create("bay",1,12);
        Number(Properties p,double[][] boxes) {
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(BAY,1));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(BAY);
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos,Direction d){return s.getValue(BAY);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit) {
            if(!mayAdjust(l,p,pos))return InteractionResult.FAIL;
            if(!l.isClientSide()){
                int n=1+Math.floorMod(s.getValue(BAY)-1+(p.isShiftKeyDown()?-1:1),12);
                l.setBlockAndUpdate(pos,s.setValue(BAY,n));
                l.playSound(null,pos,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.4f,1+n*.025f);
                p.sendOverlayMessage(Component.literal("Bay "+n+"   /   Comparator "+n));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
