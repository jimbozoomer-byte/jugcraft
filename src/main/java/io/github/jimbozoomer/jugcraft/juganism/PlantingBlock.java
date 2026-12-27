package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.DoubleBlockHalf.*;

/** Two cells, one inventory. Pipe and cable connections are on the lower machine. */
final class PlantingBlock extends WorkshopBlock implements net.minecraft.world.WorldlyContainerHolder {
    private static final VoxelShape TOWER = Block.box(1, 0, 1, 15, 16, 15);

    PlantingBlock(Properties properties, int tier) {
        super(properties, Juganism.Station.PLANTER, tier);
        registerDefaultState(defaultBlockState().setValue(DOUBLE_BLOCK_HALF, LOWER));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DOUBLE_BLOCK_HALF);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TOWER;
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var base = context.getClickedPos();
        var top = base.above();
        var state = super.getStateForPlacement(context);
        if (top.getY() > level.getMaxY() || !level.getBlockState(top).canBeReplaced(context)
                || !level.isUnobstructed(state.setValue(DOUBLE_BLOCK_HALF, UPPER), top, CollisionContext.empty()))
            return null;
        if (context.getPlayer() instanceof ServerPlayer player && (!ClaimTransfers.allowed(player.level(), base, top)
                || !Juganism.canModify(player, level, top, Direction.UP, context.getItemInHand()))) return null;
        return state;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                      @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (!level.isClientSide()) level.setBlockAndUpdate(pos.above(), state.setValue(DOUBLE_BLOCK_HALF, UPPER));
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(DOUBLE_BLOCK_HALF) == LOWER ? super.newBlockEntity(pos, state) : null;
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (level.getBlockState(pos).getBlock() instanceof PlantingBlock) return;
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        DoubleBlockHalf half = state.getValue(DOUBLE_BLOCK_HALF);
        BlockPos other = pos.relative(half.getDirectionToOther());
        var neighbor = level.getBlockState(other);
        if (neighbor.is(this) && neighbor.getValue(DOUBLE_BLOCK_HALF) == half.getOtherHalf()
                && neighbor.getValue(HORIZONTAL_FACING) == state.getValue(HORIZONTAL_FACING))
            level.removeBlock(other, false);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (state.getValue(DOUBLE_BLOCK_HALF) == UPPER) pos = pos.below();
        var base = level.getBlockState(pos);
        if (!base.is(this) || base.getValue(DOUBLE_BLOCK_HALF) != LOWER) return InteractionResult.FAIL;
        return super.useWithoutItem(base, level, pos, player, hit);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(DOUBLE_BLOCK_HALF) == UPPER) pos = pos.below();
        var base = level.getBlockState(pos);
        if (!base.is(this) || base.getValue(DOUBLE_BLOCK_HALF) != LOWER) return InteractionResult.FAIL;
        return super.useItemOn(stack, base, level, pos, player, hand, hit);
    }

    // A hopper placed on the glass roof must be able to reach the seed slots.
    @Override public @Nullable WorldlyContainer getContainer(
            BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        var base = state.getValue(DOUBLE_BLOCK_HALF) == UPPER ? pos.below() : pos;
        if (level instanceof ServerLevel server && !ClaimTransfers.allowed(server, pos, base)) return null;
        return level.getBlockEntity(base) instanceof WorkshopEntity shop && shop.getBlockState().is(this) ? shop : null;
    }
}
