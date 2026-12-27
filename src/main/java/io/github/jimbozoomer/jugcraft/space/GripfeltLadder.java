package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** Woven climbing straps can hang beneath an anchor or lie against a wall.
 * Lowering one more length still goes through normal BlockItem placement. */
final class GripfeltLadder extends LadderBlock {
    GripfeltLadder(Properties props){super(props);}

    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos at){
        BlockState above=level.getBlockState(at.above());
        return (above.is(this) && above.getValue(FACING)==state.getValue(FACING))
                || above.isFaceSturdy(level,at.above(),Direction.DOWN)
                || super.canSurvive(state,level,at);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx){
        var world=ctx.getLevel();
        var pos=ctx.getClickedPos();
        var above=world.getBlockState(pos.above());
        var dir=ctx.getClickedFace();
        // Continuing a run never turns the bottom length away from the climber.
        if(above.is(this))dir=above.getValue(FACING);
        else if(dir.getAxis()==Direction.Axis.Y)dir=ctx.getHorizontalDirection().getOpposite();
        var state=defaultBlockState().setValue(FACING,dir)
                .setValue(WATERLOGGED,world.getFluidState(pos).is(Fluids.WATER));
        return canSurvive(state,world,pos) ? state : null;
    }

    @Override protected BlockState updateShape(BlockState state,LevelReader world,ScheduledTickAccess ticks,
            BlockPos at,Direction dir,BlockPos next,BlockState neighbor,RandomSource random){
        // The vanilla ladder watches the wall. Our anchor can also be above.
        if(dir==Direction.UP && !canSurvive(state,world,at))return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,world,ticks,at,dir,next,neighbor,random);
    }

    static final class Roll extends BlockItem {
        Roll(Block block,Properties props){super(block,props);}
        @Override public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext ctx){
            if(ctx.replacingClickedOnBlock() || ctx.isSecondaryUseActive())return ctx;
            var w=ctx.getLevel();
            var anchor=ctx.getClickedPos().relative(ctx.getClickedFace().getOpposite());
            var start=w.getBlockState(anchor);
            if(!start.is(getBlock()))return ctx;
            var player=ctx.getPlayer();
            if(player==null || !Authority.mayChange(w,player,anchor))return null;
            for(int i=1;i<=24;i++){
                var at=anchor.below(i);
                if(w.isOutsideBuildHeight(at) || !w.hasChunkAt(at) || !w.getWorldBorder().isWithinBounds(at))return null;
                var current=w.getBlockState(at);
                if(current.is(getBlock()) && current.getValue(FACING)==start.getValue(FACING))continue;
                if(!current.isAir() || !Authority.mayChange(w,player,at)
                        || !player.mayUseItemAt(at,Direction.DOWN,ctx.getItemInHand()))return null;
                var lowered=BlockPlaceContext.at(ctx,at,Direction.DOWN);
                return lowered.getClickedPos().equals(at) && lowered.canPlace() ? lowered : null;
            }
            return null;
        }
    }
}
