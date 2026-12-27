package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class LiquifierBlock extends FluidWorkshopBlock {
    public final int tier, lanes;
    final int[] inputs, returns;
    public net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<LiquifierMenu, BlockPos> menu;

    LiquifierBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        lanes = 2 * tier + 1;
        inputs = java.util.stream.IntStream.range(0, lanes).map(this::input).toArray();
        returns = java.util.stream.IntStream.range(0, lanes).map(i -> input(i) + 1).toArray();
    }

    // Keep the old food, remainder and canteen slots stable through every upgrade.
    public int input(int lane) { return lane == 0 ? 2 : 3 + 2 * lane; }
    public int slots() { return 3 + 2 * lanes; }
    public int tankSize() { return LiquifierEntity.TANK_MB * lanes; }
    public int capacity() { return LiquifierEntity.CAPACITY * lanes; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LiquifierEntity(pos, state); }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, Juganism.liquifierType, (world, pos, block, unit) -> unit.tick(server, block));
    }
}
