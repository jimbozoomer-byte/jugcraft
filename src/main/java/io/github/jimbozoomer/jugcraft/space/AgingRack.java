package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import static io.github.jimbozoomer.jugcraft.space.StationFittings.FACE;

/** Adjacent bays share a frame. The wheel, cellar conditions and hopper ports stay local. */
final class AgingRack extends Creamery.StationBlock {
    static final BooleanProperty LEFT = BooleanProperty.create("join_left");
    static final BooleanProperty RIGHT = BooleanProperty.create("join_right");

    AgingRack(Properties properties) {
        super(properties, Creamery.Kind.RACK);
        registerDefaultState(defaultBlockState().setValue(LEFT,false).setValue(RIGHT,false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEFT,RIGHT);
    }

    static BlockState join(BlockState state, Direction side, BlockState neighbor) {
        Direction front = state.getValue(FACE);
        if (side.getAxis() == front.getAxis() || !side.getAxis().isHorizontal()) return state;
        // Left as seen from the aisle, looking toward the wheel.
        var joint = side == front.getClockWise() ? LEFT : RIGHT;
        return state.setValue(joint, neighbor.is(state.getBlock()) && neighbor.getValue(FACE) == front);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var state = super.getStateForPlacement(ctx);
        for (Direction side : Direction.Plane.HORIZONTAL)
            state = join(state,side,ctx.getLevel().getBlockState(ctx.getClickedPos().relative(side)));
        return state;
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction side, BlockPos nextPos, BlockState next, RandomSource random) {
        return join(state,side,next);
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return super.mirror(state,mirror).setValue(LEFT,state.getValue(RIGHT)).setValue(RIGHT,state.getValue(LEFT));
    }
}
