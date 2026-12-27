package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The controller itself never stores credentials. Each viewer sees only their own channels. */
public final class NetworkController extends Block {
    NetworkController(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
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
        return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                                        BlockHitResult hit) {
        return open(player, pos, null);
    }

    static InteractionResult open(Player player, @Nullable BlockPos pos, @Nullable InteractionHand hand) {
        if (player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines")) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) server.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override public Component getDisplayName() {
                return pos == null ? Juganism.networkTablet.getDefaultInstance().getHoverName() : Juganism.networkController.getName();
            }
            @Override public BlockPos getScreenOpeningData(ServerPlayer p) { return pos == null ? BlockPos.ZERO : pos; }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
                return new NetworkMenu(id, inventory, pos, hand);
            }
        });
        return InteractionResult.SUCCESS;
    }

    static final class Tablet extends Item {
        Tablet(Properties properties) { super(properties.stacksTo(1)); }
        @Override public InteractionResult use(Level world, Player player, InteractionHand hand) {
            return open(player, null, hand);
        }
    }
}
