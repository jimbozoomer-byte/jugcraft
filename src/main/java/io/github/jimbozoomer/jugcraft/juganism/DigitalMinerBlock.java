package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One controller, one inventory and a three-by-three, two-block-high collision shell. */
public final class DigitalMinerBlock extends FacingWorkshopBlock implements StructureGhost.Source,
        WorldlyContainerHolder, EnergyConnectable {
    static final MachineShell SHELL = MachineShell.read("digital_miner");
    static final IntegerProperty PART = SHELL.index();
    private static final MachineShell ADVANCED = MachineShell.read("quantum_digital_miner");
    final boolean quantum;

    DigitalMinerBlock(Properties properties, boolean quantum) {
        super(properties);
        this.quantum = quantum;
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return (quantum ? ADVANCED : SHELL).collision(state.getValue(PART), state.getValue(HORIZONTAL_FACING), false);
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new DigitalMinerEntity(pos, state) : null;
    }

    static @Nullable DigitalMinerEntity master(BlockState state, LevelAccessor level, BlockPos pos) {
        var facing = state.getValue(HORIZONTAL_FACING);
        var center = SHELL.shape().masterPos(pos, facing, state.getValue(PART));
        if (!level.hasChunkAt(center) || !(level.getBlockEntity(center) instanceof DigitalMinerEntity controller)
                || controller.isRemoved() || !controller.getBlockState().is(state.getBlock()) || controller.getBlockState().getValue(HORIZONTAL_FACING) != facing) return null;
        return controller;
    }

    @Override public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        var miner = master(state, level, pos);
        if (!quantum || miner == null) return miner;
        var offset = SHELL.shape().offsets().get(state.getValue(PART));
        if (offset.getY() != 1 || offset.getX() != 0 || offset.getZ() < 0) return null;
        return new MinerPorts(miner, offset.getZ() == 0);
    }

    static boolean powerPort(BlockState state, Direction side) {
        var offset = SHELL.shape().offsets().get(state.getValue(PART));
        if (offset.getY() != 0 || offset.getZ() != 0) return false;
        Direction front = state.getValue(HORIZONTAL_FACING);
        return side == switch (offset.getX()) {
            case 0 -> Direction.DOWN;
            case 1 -> front.getClockWise();
            default -> front.getCounterClockWise();
        };
    }

    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        return preview(ctx, super.getStateForPlacement(ctx));
    }

    static StructureGhost preview(BlockPlaceContext ctx, BlockState state) {
        var level = ctx.getLevel();
        var center = ctx.getClickedPos();
        var facing = state.getValue(HORIZONTAL_FACING);
        var cells = new ArrayList<StructureGhost.Cell>();
        var blocked = new ArrayList<BlockPos>();
        for (int i = 0; i < SHELL.shape().size(); i++) {
            var pos = SHELL.shape().partPos(center, facing, i);
            var part = state.setValue(PART, i);
            cells.add(new StructureGhost.Cell(pos, part));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)
                    || !(i == 0 ? ctx.canPlace() : level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(ctx, pos, Direction.UP)))
                    || !level.isUnobstructed(part, pos, CollisionContext.empty())
                    || ctx.getPlayer() instanceof ServerPlayer player && (!ClaimTransfers.allowed(level, center, pos)
                        || !Juganism.canModify(player, level, pos, Direction.UP, ctx.getItemInHand()))) blocked.add(pos);
        }
        return new StructureGhost(cells, blocked);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var owner = context.getItemInHand().get(Juganism.personalOwner);
        if (owner != null && (context.getPlayer() == null || !owner.equals(context.getPlayer().getUUID()))) return null;
        var preview = ghost(context);
        if (preview.fits()) return preview.cells().getFirst().state();
        if (context.getPlayer() instanceof ServerPlayer server)
            server.sendOverlayMessage(Component.literal("Clear a 3 x 3 area, two blocks high, inside one claim."));
        return null;
    }

    @Override public void setPlacedBy(Level level, BlockPos center, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, center, state, user, stack);
        if (!(level instanceof ServerLevel world)) return;
        var facing = state.getValue(HORIZONTAL_FACING);
        if (user instanceof ServerPlayer player && world.getBlockEntity(center) instanceof DigitalMinerEntity miner)
            PackedMiner.unpack(player, world, miner, stack);
        for (int i = 1; i < SHELL.shape().size(); i++) {
            var pos = SHELL.shape().partPos(center, facing, i);
            world.setBlock(pos, state.setValue(PART, i), Block.UPDATE_ALL);
        }
        EnergyNetworks.invalidate(level);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (level.getBlockState(pos).is(this)) return;
        Direction facing = state.getValue(HORIZONTAL_FACING);
        var center = SHELL.shape().masterPos(pos, facing, state.getValue(PART));
        if (state.getValue(PART) != 0) {
            // The broken cell drops the item. Removing the center also releases the contents once.
            if (master(state, level, pos) != null) level.removeBlock(center, false);
            return;
        }
        WorkshopTickets.release(level, center);
        for (int i = 1; i < SHELL.shape().size(); i++) {
            var other = SHELL.shape().partPos(center, facing, i);
            var at = level.getBlockState(other);
            if (at.is(this) && at.getValue(PART) == i && at.getValue(HORIZONTAL_FACING) == facing)
                level.removeBlock(other, false);
        }
        EnergyNetworks.invalidate(level);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            var miner = master(state, level, pos);
            if (miner == null || !miner.permitted(server)) return InteractionResult.FAIL;
            if (server.isShiftKeyDown() && server.getMainHandItem().isEmpty()
                    && server.getOffhandItem().isEmpty()) return PackedMiner.pack(server, miner);
            server.openMenu(miner);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof DigitalMinerEntity miner) miner.step(level);
    }
}
