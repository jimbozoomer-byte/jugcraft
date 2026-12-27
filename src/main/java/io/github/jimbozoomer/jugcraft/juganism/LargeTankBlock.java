package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** MM Mid and Max vessels. Only the foot has a reservoir, a scheduled output and loot. */
class LargeTankBlock extends TankBlock implements StructureGhost.Source {
    private static final IntegerProperty MID = IntegerProperty.create("part", 0, 1);
    private static final IntegerProperty MAX = IntegerProperty.create("part", 0, 2);
    private static final VoxelShape SMALL = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape LARGE = Block.box(1, 0, 1, 15, 16, 15);

    LargeTankBlock(Properties props, int tier, Size size) {
        super(props, tier, size);
        registerDefaultState(defaultBlockState().setValue(part(), 0).setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    IntegerProperty part() { return MID; }

    static final class Max extends LargeTankBlock {
        Max(Properties props, int tier) { super(props, tier, Size.MAX); }
        @Override IntegerProperty part() { return MAX; }
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HORIZONTAL_FACING, part());
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return size == Size.MID ? SMALL : LARGE;
    }

    @Override BlockPos controller(BlockState state, BlockPos pos) { return pos.below(state.getValue(part())); }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(part()) == 0 ? super.newBlockEntity(pos, state) : null;
    }

    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        return TowerParts.preview(ctx, defaultBlockState(), part(), size.height);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var ghost = ghost(ctx);
        if (ghost.fits()) return ghost.cells().getFirst().state();
        if (ctx.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Clear " + size.height + " blocks of height inside one claim."));
        return null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (level instanceof ServerLevel server)
            for (int i = 1; i < size.height; i++) server.setBlockAndUpdate(pos.above(i), state.setValue(part(), i));
    }

    private boolean samePiece(BlockState original, BlockState other, int i) {
        return other.is(this) && other.getValue(part()) == i && other.getValue(HORIZONTAL_FACING) == original.getValue(HORIZONTAL_FACING);
    }

    boolean canUpgrade(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        var base = level.getBlockState(pos);
        for (int i = 0; i < size.height; i++) {
            var here = pos.above(i);
            if (!samePiece(base, level.getBlockState(here), i) || !ClaimTransfers.allowed(level, pos, here)
                    || !Juganism.canModify(player, level, here, Direction.UP, stack)) return false;
        }
        return true;
    }

    boolean upgradeShell(ServerLevel level, BlockPos pos, LargeTankBlock next, int flags) {
        for (int i = 1; i < size.height; i++) {
            var here = pos.above(i);
            if (!level.setBlock(here, next.withPropertiesOf(level.getBlockState(here)), flags)) {
                for (int j = 1; j < i; j++) level.setBlock(pos.above(j), withPropertiesOf(level.getBlockState(pos.above(j))), flags);
                return false;
            }
        }
        return true;
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel world && player.hasInfiniteMaterials() && state.getValue(part()) > 0) {
            var base = controller(state, pos);
            if (samePiece(state, world.getBlockState(base), 0)) world.removeBlock(base, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        var replaced = level.getBlockState(pos);
        if (replaced.getBlock() instanceof LargeTankBlock other && other.size == size
                && state.getValue(part()).equals(replaced.getValue(part()))) return;
        var base = controller(state, pos);
        if (!base.equals(pos)) {
            if (samePiece(state, level.getBlockState(base), 0)) level.destroyBlock(base, true);
            return;
        }
        for (int i = 1; i < size.height; i++)
            if (samePiece(state, level.getBlockState(pos.above(i)), i)) level.removeBlock(pos.above(i), false);
    }
}
