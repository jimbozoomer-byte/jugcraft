package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The controller is the only ticking part of a tower. Valves proxy its two tanks. */
public class EvaporationBlock extends Block {
    EvaporationBlock(Properties properties) { super(properties); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!(level instanceof ServerLevel server) || previous.is(this)) return;
        EvaporationEntity.invalidate(server);
        if (this instanceof Valve) {
            FluidNetworks.invalidate(level);
            HeatConductor.invalidate(level);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        EvaporationEntity.invalidate(level);
        if (this instanceof Valve) {
            FluidNetworks.invalidate(level);
            HeatConductor.invalidate(level);
        }
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            if (!Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)) return InteractionResult.FAIL;
            var entity = level.getBlockEntity(pos);
            if (entity instanceof EvaporationEntity tower) server.openMenu(tower);
            else if (entity instanceof EvaporationValveEntity valve && valve.controller() != null)
                server.sendOverlayMessage(valve.controller().summary());
            else server.sendOverlayMessage(Component.literal("Build a 4 x 4 tower, 3 to 18 high. Check the controller for details."));
        }
        return InteractionResult.SUCCESS;
    }

    public static final class Valve extends EvaporationBlock implements EntityBlock, FluidConnectable {
        Valve(Properties properties) { super(properties); }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new EvaporationValveEntity(pos, state);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
            if (level instanceof ServerLevel && !Juganism.canModify(player, level, pos, hit.getDirection(), stack))
                return InteractionResult.FAIL;
            if (level.getBlockEntity(pos) instanceof EvaporationValveEntity valve
                    && FluidStorageUtil.interactWithFluidStorage(valve.port, player, hand)) return InteractionResult.SUCCESS;
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
    }

    public static final class Controller extends EvaporationBlock implements EntityBlock {
        Controller(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
        }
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
            return rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new EvaporationEntity(pos, state);
        }
        @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            if (!(level instanceof ServerLevel server) || type != Juganism.evaporationType) return null;
            return (world, pos, block, cell) -> ((EvaporationEntity)cell).tick(server, block);
        }
    }

    static final class Portable extends BlockItem {
        Portable(Controller block, Item.Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tip, TooltipFlag flag) {
            for (var id : java.util.List.of(Juganism.evaporationFeed, Juganism.evaporationProduct)) {
                var contents = stack.get(id);
                if (contents != null) tip.accept(contents.describe());
            }
            tip.accept(Component.literal("Face outward on a 4 x 4 tower. Leave the top open."));
        }
    }
}
