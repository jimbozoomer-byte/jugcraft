package io.github.jimbozoomer.jugcraft.juganism;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import java.util.function.Consumer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Right-click to deposit or fetch a stack. Crouch with an empty hand to feed the inventory below. */
public final class BinBlock extends BaseEntityBlock implements ItemConnectable {
    private static final int[] CAPACITIES = {4_096, 8_192, 32_768, 262_144};
    public final int tier, capacity;

    BinBlock(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        capacity = CAPACITIES[tier - 1];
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
        return state.setValue(HORIZONTAL_FACING, mirror.mirror(state.getValue(HORIZONTAL_FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BinEntity(pos, state); }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction face) {
        return level.getBlockEntity(pos) instanceof BinEntity bin ? bin.signal() : 0;
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof TierInstaller installer)
            return installer.install(stack, player, level, pos, hit.getDirection());
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!Juganism.canModify(player, level, pos, hit.getDirection(), stack)
                || !(level.getBlockEntity(pos) instanceof BinEntity bin)) return InteractionResult.FAIL;
        if (bin.store(stack) == 0) {
            server.sendOverlayMessage(Component.literal(bin.count() >= capacity ? "Bin full" :
                    bin.locked() ? "Locked to " + bin.label().getHoverName().getString() :
                    bin.count() == 0 ? "Use a stackable item" : "This bin holds " + bin.sample().getHoverName().getString()));
        } else report(server, bin);
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        if (!player.getMainHandItem().isEmpty() || !Juganism.canModify(player, level, pos, hit.getDirection(), ItemStack.EMPTY)
                || !(level.getBlockEntity(pos) instanceof BinEntity bin)) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) {
            boolean enabled = !state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, enabled), Block.UPDATE_CLIENTS);
            if (enabled) bin.changed();
            server.sendOverlayMessage(Component.literal(enabled ? "Sending items down" : "Automatic output off"));
        } else {
            player.setItemInHand(InteractionHand.MAIN_HAND, bin.take());
            report(server, bin);
        }
        return InteractionResult.SUCCESS;
    }

    private void report(ServerPlayer player, BinEntity bin) {
        player.sendOverlayMessage(Component.literal(String.format(Locale.ROOT, "%,d / %,d  %s", bin.count(), capacity,
                bin.locked() ? "Locked to " + bin.label().getHoverName().getString() :
                bin.count() == 0 ? "Empty" : bin.sample().getHoverName().getString())));
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BinEntity bin) bin.update(level, state);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) {
            ItemNetworks.invalidate(level);
            if (state.getValue(LIT)) level.scheduleTick(pos, this, 4);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        ItemNetworks.invalidate(level);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    static final class Portable extends BlockItem {
        final BinBlock bin;

        Portable(BinBlock block, Item.Properties properties) {
            super(block, properties.useBlockDescriptionPrefix().stacksTo(1));
            bin = block;
        }

        @Override public boolean canFitInsideContainerItems() { return false; }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            var goods = stack.get(Juganism.binContents);
            String text = goods == null ? "Empty" : goods.item().toStack().getHoverName().getString();
            tooltip.accept(Component.literal(String.format(Locale.ROOT, "%s   %,d / %,d", text, goods == null ? 0 : goods.count(), bin.capacity)));
            if (goods != null && goods.locked())
                tooltip.accept(Component.literal("Locked to this item").withStyle(net.minecraft.ChatFormatting.GOLD));
            tooltip.accept(Component.literal("Use a Configurator to lock or unlock the item type."));
            tooltip.accept(Component.literal("Use to store. Empty hand takes one stack."));
            tooltip.accept(Component.literal("Craft alone to unpack, or with matching goods to pack."));
            tooltip.accept(Component.literal("Crouch and use empty-handed to toggle output below."));
        }
    }
}
