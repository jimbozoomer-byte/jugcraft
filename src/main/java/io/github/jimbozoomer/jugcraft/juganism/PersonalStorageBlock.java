package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** A private six-row inventory, carried on the dropped block like a shulker box. */
public class PersonalStorageBlock extends BaseEntityBlock {
    private static final VoxelShape CHEST = box(1, 0, 1, 15, 15, 15);

    PersonalStorageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(facing(), Direction.NORTH).setValue(OPEN, false));
    }

    EnumProperty<Direction> facing() { return HORIZONTAL_FACING; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(facing(), OPEN);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(facing(), context.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(facing(), rotation.rotate(state.getValue(facing())));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(facing())));
    }
    @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                           BlockPos pos, CollisionContext context) {
        return CHEST;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PersonalStorageEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof PersonalStorageEntity cell)
            cell.assign(player);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof PersonalStorageEntity cell)
                || !Juganism.canModify(player, level, pos, hit.getDirection(), player.getMainHandItem()))
            return InteractionResult.FAIL;
        if (!cell.canOpen(server)) return locked(server);
        if (facing() == HORIZONTAL_FACING && level.getBlockState(pos.above()).isRedstoneConductor(level, pos.above())) {
            server.sendOverlayMessage(Component.literal("Clear the block above the lid."));
            return InteractionResult.FAIL;
        }
        cell.assign(server);
        server.openMenu(cell);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult locked(ServerPlayer player) {
        player.sendOverlayMessage(Component.literal("This personal storage is locked."));
        return InteractionResult.FAIL;
    }

    static final class Barrel extends PersonalStorageBlock {
        Barrel(Properties properties) { super(properties); }
        @Override EnumProperty<Direction> facing() { return FACING; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                               BlockPos pos, CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.block();
        }
    }

    static final class Portable extends BlockItem {
        Portable(PersonalStorageBlock block, Item.Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
        }
        @Override public boolean canFitInsideContainerItems() { return false; }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
            if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.FAIL;
            var stack = player.getItemInHand(hand);
            var owner = stack.get(Juganism.personalOwner);
            if (owner != null && !player.getUUID().equals(owner)) return locked(server);
            if (owner == null) stack.set(Juganism.personalOwner, player.getUUID());
            int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
            server.openMenu(new SimpleMenuProvider((id, inventory, user) ->
                    PersonalStorageMenu.held(id, inventory, stack, slot), stack.getHoverName()));
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> text, TooltipFlag flag) {
            var contents = stack.get(DataComponents.CONTAINER);
            long used = contents == null ? 0 : contents.nonEmptyItemCopyStream().count();
            text.accept(Component.literal(used + " / 54 slots used. Open in hand or place to use."));
            text.accept(Component.literal("Only the owner can open it in hand. Use a Security Desk to share placed storage."));
        }
    }
}
