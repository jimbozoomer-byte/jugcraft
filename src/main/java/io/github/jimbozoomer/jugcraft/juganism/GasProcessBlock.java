package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Direction;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Gas and pigment processes use fixed, labelled ports relative to the front of the machine. */
public class GasProcessBlock extends FluidWorkshopBlock {
    public enum Kind { INFUSING, ROTARY, MIXING, CENTRIFUGING, ACTIVATING }
    public final Kind kind;
    public final boolean rotary, single, solar, large;
    public final int cost, capacity, tier, lanes;
    public ExtendedMenuType<GasProcessMenu, BlockPos> menu;

    GasProcessBlock(Properties properties, Kind kind) { this(properties, kind, 0); }

    GasProcessBlock(Properties properties, Kind kind, int tier) {
        super(properties);
        this.tier = tier;
        lanes = 2 * tier + 1;
        this.kind = kind;
        rotary = kind == Kind.ROTARY;
        solar = kind == Kind.ACTIVATING;
        single = solar || kind == Kind.CENTRIFUGING;
        large = this instanceof LargeMachine;
        cost = solar ? 0 : rotary ? 50 : large ? 100 : 200;
        capacity = large ? LargeMachine.CAPACITY : (rotary ? 20_000 : 80_000) * lanes;
    }

    public int tankSize(int port) { return GasProcessEntity.TANK_MB * lanes; }
    public int batches(ItemStack speed) {
        return large && !solar ? LargeMachine.batches(speed) : lanes * SeparatorEntity.speed(speed);
    }
    int inputRate() { return cost * (large ? 32 : lanes); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasProcessEntity(pos, state);
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, Juganism.gasProcessType, (world, pos, block, cell) -> cell.tick(server, block));
    }

    // Left and right as seen by the player facing the machine. Rotary has no third port.
    int port(BlockState state, @Nullable Direction face) {
        Direction front = state.getValue(HORIZONTAL_FACING);
        if (face == front.getClockWise()) return 0;
        if (face == front.getCounterClockWise()) return 1;
        if (single) return face == Direction.DOWN ? 0 : face == front ? 1 : -1;
        return rotary ? -1 : 2;
    }
}
