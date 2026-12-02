package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.nuclear.MultiFurnitureBlock;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** One sitter can share the two-place settle with the gingerbread figure. */
final class GingerbreadBench extends MultiFurnitureBlock implements Seat.Sittable {
    private final Map<Direction,VoxelShape[]> silhouettes = new EnumMap<>(Direction.class);

    GingerbreadBench(Properties properties) {
        super(properties, 2, 1, false);
        for (var facing : Direction.Plane.HORIZONTAL) {
            double[] back = {0,6,2,16,14,4};
            double[] seat = {0,4.5,3,16,7.03,13.4};
            double[] figure = {3,6.5,4,13,16,13};
            double[] leftLeg = {1,0,3,3,4.5,13};
            double[] rightLeg = {13,0,3,15,4.5,13};
            silhouettes.put(facing, new VoxelShape[]{
                    LongDecorationBlock.shape(new double[][]{back,seat,leftLeg,figure},facing),
                    LongDecorationBlock.shape(new double[][]{back,seat,rightLeg},facing)});
        }
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var facing = context.getHorizontalDirection();
        var level = context.getLevel();
        for (int part = 0; part < 2; part++) {
            var at = context.getClickedPos().offset(offset(facing, part));
            if (!level.hasChunkAt(at) || level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at)
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
                    || !level.getFluidState(at).isEmpty()
                    || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(at, Direction.UP, context.getItemInHand())) return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return silhouettes.get(state.getValue(FACING))[state.getValue(partProperty())];
    }

    @Override public double seatHeight(BlockState state) { return 7.03 / 16; }

    @Override public BlockPos seatCell(BlockGetter level, BlockPos pos, BlockState state) {
        return pos.subtract(offset(state.getValue(FACING), state.getValue(partProperty())));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && !Seat.sit(server, pos, state, player)) return InteractionResult.PASS;
        return InteractionResult.SUCCESS;
    }
}

