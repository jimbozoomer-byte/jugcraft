package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** Wall textiles and framed prints share the same thin backing and rotations. */
final class WallDisplay extends Block {
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;
    private final VoxelShape north,south,east,west;
    WallDisplay(Properties props,int bottom,int top){
        super(props);
        north=box(0,bottom,14,16,top,16);
        south=box(0,bottom,0,16,top,2);
        east=box(0,bottom,0,2,top,16);
        west=box(14,bottom,0,16,top,16);
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    static BlockState facing(Block b,Direction face){return b.defaultBlockState().setValue(FACE,face);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        Direction face=ctx.getClickedFace();
        if(!face.getAxis().isHorizontal())face=ctx.getHorizontalDirection().getOpposite();
        return facing(this,face);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos at,CollisionContext ctx){
        return switch(s.getValue(FACE)){case SOUTH -> south;case EAST -> east;case WEST -> west;default -> north;};
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos at){
        Direction face=s.getValue(FACE);
        return w.getBlockState(at.relative(face.getOpposite())).isFaceSturdy(w,at.relative(face.getOpposite()),face);
    }
    @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos at,
            Direction side,BlockPos next,BlockState neighbor,RandomSource random){
        return side==s.getValue(FACE).getOpposite() && !canSurvive(s,w,at) ? Blocks.AIR.defaultBlockState() : s;
    }
}
