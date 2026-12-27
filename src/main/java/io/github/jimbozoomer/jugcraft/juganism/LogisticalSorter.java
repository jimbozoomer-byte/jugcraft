package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The large plate sits on the source. The narrow connector points toward item transport. */
public final class LogisticalSorter extends BaseEntityBlock implements ItemConnectable {
    private static final VoxelShape X = Block.box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape Y = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape Z = Block.box(2, 2, 0, 14, 14, 16);

    LogisticalSorter(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SorterEntity(pos, state); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) { case X -> X; case Y -> Y; case Z -> Z; };
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                         BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof SorterEntity sorter) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            player.openMenu(sorter);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel server) {
            ItemNetworks.invalidate(level);
            server.scheduleTick(pos, this, Math.floorMod(pos.hashCode(), 10) + 1);
        }
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        ItemNetworks.invalidate(level);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean active = !level.hasNeighborSignal(pos) && level.getBlockEntity(pos) instanceof SorterEntity sorter
                && sorter.send(level, state.getValue(FACING));
        if (active != state.getValue(LIT) && level.getBlockState(pos).is(this))
            level.setBlock(pos, state.setValue(LIT, active), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 10);
    }
}
