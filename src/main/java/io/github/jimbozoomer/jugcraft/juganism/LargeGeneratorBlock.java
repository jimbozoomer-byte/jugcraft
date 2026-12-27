package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** MM power plants. A single floor controller owns the fuel, item slots and energy ledger. */
public class LargeGeneratorBlock extends FluidWorkshopBlock implements LargeMachine, WorldlyContainerHolder {
    public enum Kind {
        HEAT("large_heat_generator", 240_000, 200_000),
        GAS("juganism_large_gas_burning_generator", 180_000, 11_550_720),
        WIND("large_wind_generator", 0, 3_750_000);

        final String id;
        public final int volume, rate;

        Kind(String id, int volume, int rate) {
            this.id = id;
            this.volume = volume;
            this.rate = rate;
        }
    }

    final Kind kind;
    LargeGeneratorBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    @Override public IntegerProperty part() { return TALL; }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(part()) == 0 ? new LargeGeneratorEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel world) || state.getValue(part()) != 0) return null;
        return createTickerHelper(type, kind == Kind.WIND ? Juganism.windTowerType : Juganism.largeGeneratorType, (w, pos, block, generator) -> generator.tick(world, block));
    }

    @Override public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        if (!(level instanceof Level world)) return null;
        return LargeMachine.resolve(world, pos, state, level.getBlockEntity(pos)) instanceof LargeGeneratorEntity unit
                ? unit : null;
    }

    // The original gas outlet sits at the centre of the roof. Heat exports through the rear centre panel.
    Direction outlet(BlockState state) {
        return kind == Kind.GAS ? Direction.UP : state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    BlockPos socket(BlockPos base, BlockState state) {
        return base.above().relative(outlet(state));
    }

    @Override public boolean connectsEnergy(BlockState state, Direction face) {
        return powerPort(state, BlockPos.ZERO, base(state, BlockPos.ZERO), face);
    }

    boolean powerPort(BlockState state, BlockPos pos, BlockPos base, @Nullable Direction side) {
        return (side == null || side == outlet(state)) && socket(base, state).equals(pos);
    }

    long export(ServerLevel world, LargeGeneratorEntity unit, BlockState state, int budget) {
        BlockPos base = unit.getBlockPos();
        BlockPos port = socket(base, state);
        if (!world.hasChunkAt(port) || !ClaimTransfers.allowed(world, base, port)
                || !world.getBlockState(port).is(this)) return 0;
        return EnergyNetworks.pushToNeighbors(world, port, unit.energy, budget, List.of(outlet(state)));
    }

    boolean fuelPort(BlockState state, BlockPos pos, BlockPos base, @Nullable Direction side) {
        if (base.equals(pos)) return false;
        var back = state.getValue(HORIZONTAL_FACING).getOpposite();
        int y = pos.getY() - base.getY();
        if (kind == Kind.HEAT) return (y == 0 || y == 2) && (side == null || side == back)
                && base.above(y).relative(back).equals(pos);
        if (y > 1) return false;
        BlockPos centre = base.above(y);
        if (side == null) return pos.equals(centre.relative(back)) || pos.equals(centre.relative(back.getClockWise()))
                || pos.equals(centre.relative(back.getCounterClockWise()));
        return side.getAxis().isHorizontal() && side != back.getOpposite() && pos.equals(centre.relative(side));
    }

    static ItemStack assembled(CraftingInput input, ItemStack result) {
        long charge = 0;
        for (var stack : input.items()) {
            if (stack.isEmpty()) continue;
            // Reject packed tanks, named helpers and any future payload we cannot return.
            if (!stack.getComponentsPatch().forget(type -> type == JugcraftTools.ENERGY).isEmpty()) return ItemStack.EMPTY;
            long amount = stack.getOrDefault(JugcraftTools.ENERGY, 0L);
            if (amount < 0 || amount > LargeGeneratorEntity.BUFFER - charge) return ItemStack.EMPTY;
            charge += amount;
        }
        if (charge != 0) result.set(JugcraftTools.ENERGY, charge);
        return result;
    }
}
