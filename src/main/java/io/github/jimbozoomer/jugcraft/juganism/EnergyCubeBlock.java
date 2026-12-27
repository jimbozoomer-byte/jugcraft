package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class EnergyCubeBlock extends BaseEntityBlock implements EnergyConnectable {
    public final int tier;
    public final long capacity;
    public final long rate;

    EnergyCubeBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        capacity = 4_000_000L << (2 * (tier - 1));
        rate = capacity / 1000;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyCubeEntity(pos, state);
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, Juganism.cubeType, (world, pos, block, cube) -> cube.tick(server, block));
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction face) {
        return level.getBlockEntity(pos) instanceof EnergyCubeEntity cube ? cube.signal() : 0;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof EnergyCubeEntity cube) {
            if (!player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                EnergyCubeMenu.open(server, this, cube);
                return InteractionResult.SUCCESS;
            }
            Direction output = state.getValue(FACING);
            if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
                if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
                output = hit.getDirection();
                level.setBlock(pos, state.setValue(FACING, output), Block.UPDATE_ALL);
            }
            server.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%,d / %,d JE   Output %s   %,d JE/t",
                    cube.energy().getAmount(), capacity, output.getName(), rate)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof TierInstaller installer)
            return installer.install(stack, player, level, pos, hit.getDirection());
        if (stack.getItem() instanceof Chargeable && !(stack.getItem() instanceof EnergyItems.Cube))
            return transfer(level, pos, player, hit.getDirection(), stack);
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    static InteractionResult transfer(Level level, BlockPos pos, Player player, Direction side, ItemStack stack) {
        var entity = level.getBlockEntity(pos);
        if (!(entity instanceof EnergyCubeEntity) && !(entity instanceof WorkshopEntity)
                && !(entity instanceof FluidWorkshopEntity) && !(entity instanceof LargeGeneratorEntity)
                && !(entity instanceof SolarHeatEntity))
            return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!Juganism.canModify(player, level, pos, side, stack)) return InteractionResult.FAIL;
        if (entity instanceof EnergyCubeEntity cube) {
            EnergyItems.move(server, stack, cube.energy(), !player.isShiftKeyDown());
            cube.changed();
        } else if (entity instanceof SolarHeatEntity plant) {
            if (!plant.canOpen(player) || !plant.stillValid(player)) return InteractionResult.FAIL;
            EnergyItems.move(server, stack, plant.energy, true);
            plant.setChanged();
        } else if (entity instanceof LargeGeneratorEntity plant) {
            if (!plant.canOpen(player) || !plant.stillValid(player)) return InteractionResult.FAIL;
            EnergyItems.move(server, stack, plant.energy, true);
            plant.setChanged();
        } else if (entity instanceof FluidWorkshopEntity cell) {
            if (!cell.canOpen(player) || !cell.stillValid(player)) return InteractionResult.FAIL;
            EnergyItems.move(server, stack, cell.energy(), false);
            cell.setChanged();
        } else if (entity instanceof WorkshopEntity shop) {
            if (!shop.canOpen(player) || !shop.stillValid(player)) return InteractionResult.FAIL;
            EnergyItems.move(server, stack, shop.energy(), shop.workshop.station.generator());
            shop.setChanged();
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) EnergyNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(level);
        level.updateNeighbourForOutputSignal(pos, this);
    }
}
