package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Buffers are owned by the machine. Its sides never expose pullable inventory. */
public final class DistributorBlock extends FacingWorkshopBlock implements ItemConnectable {
    DistributorBlock(Properties properties) { super(properties); }

    static final class Packed extends BlockItem {
        Packed(Block block, Properties properties) { super(block, properties.useBlockDescriptionPrefix().stacksTo(1)); }
        @Override public boolean canFitInsideContainerItems() { return false; }
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DistributorEntity(pos, state);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof DistributorEntity unit) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY))
                return InteractionResult.FAIL;
            player.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && !old.is(this)) {
            ItemNetworks.invalidate(level);
            server.scheduleTick(pos, this, 1);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        ItemNetworks.invalidate(level);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                              @Nullable Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof DistributorEntity unit)
            unit.signal(level.hasNeighborSignal(pos));
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof DistributorEntity unit) unit.tick(level);
    }
}
