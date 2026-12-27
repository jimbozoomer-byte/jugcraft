package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public class WorkshopBlock extends BaseEntityBlock implements EnergyConnectable {
    public final Juganism.Station station;

    public final int tier, lanes, slots;
    final int[] inputs, outputs, primaryOutputs, byproducts, all;
    public ExtendedMenuType<WorkshopMenu, BlockPos> menu;

    WorkshopBlock(Properties properties, Juganism.Station station, int tier) {
        super(properties);
        this.station = station;
        this.tier = tier;
        lanes = 1 + tier * 2;
        boolean dual = station.twoOutputs();
        int stride = dual ? 3 : 2;
        int processSlots = station.slots() + (lanes - 1) * stride;
        slots = processSlots + (station.generator() ? 0 : station.usesChemicalUpgrades() ? 3 : 2);
        inputs = new int[lanes];
        outputs = new int[dual ? 2 * lanes : lanes];
        all = new int[processSlots];
        for (int i = 0; i < processSlots; i++) all[i] = i;
        for (int i = 0; i < lanes; i++) {
            // The first two slots and optional feed keep their indices on every upgrade.
            inputs[i] = i == 0 ? 0 : station.slots() + (i - 1) * stride;
            outputs[i] = inputs[i] + 1;
            if (dual) outputs[lanes + i] = inputs[i] + 2;
        }
        primaryOutputs = dual ? java.util.Arrays.copyOf(outputs, lanes) : outputs;
        byproducts = dual ? java.util.Arrays.copyOfRange(outputs, lanes, outputs.length) : new int[0];
        registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
    }

    public int speedSlot() { return slots - (station.usesChemicalUpgrades() ? 3 : 2); }
    public int energySlot() { return speedSlot() + 1; }
    public int chemicalSlot() { return speedSlot() + 2; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WorkshopEntity(pos, state);
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, Juganism.entityType, (world, pos, block, workshop) -> workshop.tick(server, block));
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof EnergyItems.Tablet)
            return EnergyCubeBlock.transfer(level, pos, player, hit.getDirection(), stack);
        if (stack.getItem() instanceof TierInstaller installer)
            return installer.install(stack, player, level, pos, hit.getDirection());
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof WorkshopEntity workshop) {
            player.openMenu(workshop);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) invalidate(level);
    }

    private void invalidate(Level level) {
        EnergyNetworks.invalidate(level);
        if (station.fluidFuel() || station.hasGasPort())
            io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        invalidate(level);
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
