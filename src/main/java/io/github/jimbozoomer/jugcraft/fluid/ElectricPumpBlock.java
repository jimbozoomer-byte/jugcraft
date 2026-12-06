package io.github.jimbozoomer.jugcraft.fluid;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** The electric pump block: cables power it, pipes carry its output. Right-click opens the local controls. */
public class ElectricPumpBlock extends BaseEntityBlock implements EnergyConnectable, FluidConnectable {
	private final ElectricPumpBlockEntity.Tier tier;

	public ElectricPumpBlock(Properties properties, ElectricPumpBlockEntity.Tier tier) {
		super(properties);
		this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(LIT,false));
	}

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(LIT);
    }

	public ElectricPumpBlockEntity.Tier tier() {
		return tier;
	}
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,net.minecraft.world.item.ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(placer!=null&&level.getBlockEntity(pos) instanceof ElectricPumpBlockEntity pump){pump.owner=placer.getUUID();pump.setChanged();}
    }

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ElectricPumpBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel)) {
			return null;
		}
		return createTickerHelper(type, JugcraftFluids.PUMP_ENTITY,
				(tickLevel, pos, tickState, pump) -> pump.serverTick((ServerLevel) tickLevel, pos));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if(player instanceof net.minecraft.server.level.ServerPlayer server
                && !io.github.jimbozoomer.jugcraft.machine.LineMeter.useStation(server,hit)) return InteractionResult.FAIL;
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if(state.is(oldState.getBlock())) return;
		EnergyNetworks.invalidate(level);
		FluidNetworks.invalidate(level);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		EnergyNetworks.invalidate(level);
		FluidNetworks.invalidate(level);
	}
}
