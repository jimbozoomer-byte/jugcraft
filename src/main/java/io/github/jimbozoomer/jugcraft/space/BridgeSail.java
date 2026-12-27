package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** The fabric is cut in nine lengths from the valley to each post. Keep the
 * join heights in step with the woven pattern in tools/pyramid_art.py. */
final class BridgeSail extends Block {
    static final IntegerProperty SPAN=IntegerProperty.create("span",0,8);
    static final IntegerProperty STRIP=IntegerProperty.create("strip",0,4);
    static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    static final Block CLOTH=Spaceflight.block("suspended_sail",
            BlockBehaviour.Properties.ofFullCopy(Mars.INDIGO).noOcclusion().noCollision(),BridgeSail::new);
    static double height(int edge){
        return .25+Math.min(4,edge)*Math.tan(Math.PI/8)+Math.max(0,edge-4);
    }
    static int course(int span){return (int)Math.floor((height(Math.max(0,span-1))+height(span))/2);}
    static BlockState fabric(int x,int z){
        return CLOTH.defaultBlockState().setValue(SPAN,Math.abs(x)).setValue(STRIP,2+(x<0?-z:z))
                .setValue(FACING,x<0?Direction.SOUTH:Direction.NORTH);
    }
    BridgeSail(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(STRIP,2));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,SPAN,STRIP);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return defaultBlockState().setValue(FACING,ctx.getHorizontalDirection());
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter w,BlockPos q,CollisionContext ctx){
        int i=state.getValue(SPAN);
        double lo=height(Math.max(0,i-1))-course(i),hi=height(i)-course(i);
        var facing=state.getValue(FACING);
        var result=Shapes.empty();
        for(int j=0;j<4;j++){
            double y=lo+(hi-lo)*j/4,top=y+(hi-lo)/4+.09;
            int a=(facing==Direction.SOUTH || facing==Direction.WEST?3-j:j)*4;
            result=Shapes.or(result,facing.getAxis()==Direction.Axis.Z
                    ?box(a,y*16,0,a+4,top*16,16):box(0,y*16,a,16,top*16,a+4));
        }
        return result;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos q,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer p && !p.isSpectator() && Authority.mayChange(p.level(),p,q)){
            var next=state.cycle(p.isShiftKeyDown()?STRIP:SPAN);
            w.setBlockAndUpdate(q,next);
            Mars.tell(p,"sail_cut",next.getValue(SPAN)+1,next.getValue(STRIP)+1);
        }
        return InteractionResult.SUCCESS;
    }
    static void register(){}
}
