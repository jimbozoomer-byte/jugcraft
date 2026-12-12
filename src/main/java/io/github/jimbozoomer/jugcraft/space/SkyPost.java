package io.github.jimbozoomer.jugcraft.space;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

/** A public ceramic letter box. The arrow chooses an outgoing line.
 * An incoming parcel can arrive from any side, including across a ravine. */
final class SkyPost extends WillowPost {
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape CASE=box(1,0,2,15,12,14);
    private static final VoxelShape SIDE=box(2,0,1,14,12,15);
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,
            BlockPos at,CollisionContext ctx){
        return s.getValue(FACE).getAxis()==Direction.Axis.Z ? CASE : SIDE;
    }
    SkyPost(Properties props){
        super(props);
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);
        b.add(FACE);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return defaultBlockState().setValue(FACE,ctx.getHorizontalDirection());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACE)));}

    static boolean clear(ServerLevel w,BlockPos q){
        return !w.isOutsideBuildHeight(q) && w.getWorldBorder().isWithinBounds(q)
                && w.hasChunkAt(q) && w.isEmptyBlock(q);
    }
    static PostBoat.Route line(ServerLevel w,Locker start){
        var d=start.getBlockState().getValue(FACE);
        var path=new ArrayList<BlockPos>();
        for(int i=0;i<=PostBoat.RANGE;i++){
            var base=start.getBlockPos().relative(d,i);
            if(!clear(w,base.above()))return null;
            path.add(base.above());
            if(i>0 && w.getBlockState(base).is(SKY)){
                return w.getBlockEntity(base) instanceof Locker end ? new PostBoat.Route(end,List.copyOf(path)) : null;
            }
        }
        return null;
    }
}
