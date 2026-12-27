package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.fluid.FluidConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** MM antenna. The mast and head open the base and never store a second copy of its contents. */
public class WirelessBlock extends BaseEntityBlock implements StructureGhost.Source, EnergyConnectable {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    private static final VoxelShape MAST = Block.box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape HEAD = Block.box(1, 0, 1, 15, 13, 15);

    WirelessBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(PART, 0));
    }

    static final class Transmitter extends WirelessBlock implements FluidConnectable, ItemConnectable {
        Transmitter(Properties properties) { super(properties); }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
            if (state.getValue(PART) == 0 && level.getBlockEntity(pos) instanceof TransmissionEntity unit) {
                if (player instanceof ServerPlayer && !unit.stillValid(player)) return InteractionResult.FAIL;
                if (net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil.interactWithFluidStorage(unit.tanks, player, hand))
                    return InteractionResult.SUCCESS;
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(PART) == 0 ? new TransmissionEntity(pos, state) : null;
        }
    }

    private void invalidate(Level level) {
        if (this instanceof Transmitter) QuantumBlock.invalidate(level);
        else EnergyNetworks.invalidate(level);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, PART);
    }
    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        return TowerParts.preview(ctx, defaultBlockState(), PART, 3);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var ghost = ghost(ctx);
        if (ghost.fits()) return ghost.cells().getFirst().state();
        if (ctx.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Clear three blocks of height inside one claim."));
        return null;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case 1 -> MAST;
            case 2 -> HEAD;
            default -> net.minecraft.world.phys.shapes.Shapes.block();
        };
    }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new WirelessEntity(pos, state) : null;
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this) && state.getValue(PART) == 0) invalidate(level);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (level instanceof ServerLevel server) {
            for (int i = 1; i < 3; i++) server.setBlockAndUpdate(pos.above(i), state.setValue(PART, i));
            if (user instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof AntennaEntity unit)
                unit.assign(player);
        }
    }
    private boolean matches(Level level, BlockPos pos, BlockState state, int part) {
        var piece = level.getBlockState(pos);
        return piece.is(this) && piece.getValue(PART) == part
                && state.getValue(HORIZONTAL_FACING) == piece.getValue(HORIZONTAL_FACING);
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && player.hasInfiniteMaterials() && state.getValue(PART) != 0) {
            var base = pos.below(state.getValue(PART));
            if (matches(server, base, state, 0)) server.removeBlock(base, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (level.getBlockState(pos).is(this)) return;
        var base = pos.below(state.getValue(PART));
        if (!pos.equals(base)) {
            if (matches(level, base, state, 0)) level.destroyBlock(base, true);
            return;
        }
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        invalidate(level);
        for (int i = 1; i < 3; i++) if (matches(level, base.above(i), state, i)) level.removeBlock(base.above(i), false);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        var base = pos.below(state.getValue(PART));
        if (matches(level, base, state, 0) && level.getBlockEntity(base) instanceof AntennaEntity node) {
            if (node.assign(server)) server.openMenu(node);
            else server.sendOverlayMessage(Component.literal("Only the owner can configure this station."));
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof AntennaEntity node) node.pulse(level);
    }

    static final class Portable extends BlockItem implements EnergyItems.Reservoir {
        Portable(WirelessBlock block, Properties props) {
            super(block, props.useBlockDescriptionPrefix().stacksTo(1));
        }
        @Override public long baseCapacity() {
            return getBlock() instanceof Transmitter ? TransmissionEntity.CAPACITY : WirelessEntity.CAPACITY;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            stored(stack, tooltip);
            if (getBlock() instanceof Transmitter) {
                TransmissionEntity.tooltip(stack, tooltip);
                return;
            }
            tooltip.accept(Component.literal("Three blocks tall. Run a cable to the base."));
            tooltip.accept(Component.literal("Choose what to charge. Works across dimensions while loaded."));
        }
    }
}
