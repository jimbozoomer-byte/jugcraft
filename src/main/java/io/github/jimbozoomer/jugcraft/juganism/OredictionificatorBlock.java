package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** Item changes wake a single scheduled conversion. There is no idle block entity ticker. */
public final class OredictionificatorBlock extends FacingWorkshopBlock {
    OredictionificatorBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OredictionificatorEntity(pos, state);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                            @Nullable Orientation orientation, boolean moved) {
        if (level.getBlockEntity(pos) instanceof OredictionificatorEntity unit) unit.wake();
    }
    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof OredictionificatorEntity unit) unit.convert();
    }
}
