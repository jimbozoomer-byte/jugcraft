package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerBlock.PART;

/** Adjacent units occupy a cube. The digital unit shares the Quantum Miner's 18-cell footprint. */
public class OverclockBlock extends FacingWorkshopBlock implements EnergyConnectable {
    public enum Tier {
        BASIC(16), ADVANCED(32), ELITE(64), ULTIMATE(256), SUPRAQUANTUM(1024), QUANTUM_DIGITAL(16);

        public final int speed, capacity;
        Tier(int speed) {
            this.speed = speed;
            capacity = Math.max(2_000_000, (speed - 1) * 6_000);
        }
        String id() { return name().toLowerCase(java.util.Locale.ROOT) + "_time_overclocker"; }
        public OverclockBlock block() { return Juganism.clocks.get(this); }
        public boolean zone() { return this == QUANTUM_DIGITAL; }
        int initial() { return this == SUPRAQUANTUM ? 16 : speed; }
    }
    public final Tier tier;

    OverclockBlock(Properties properties, Tier tier) { super(properties); this.tier = tier; }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValueOrElse(PART, 0) == 0 ? new OverclockEntity(pos, state) : null;
    }

    static @Nullable OverclockEntity master(Level level, BlockPos pos, BlockState state) {
        var facing = state.getValue(HORIZONTAL_FACING);
        var center = state.hasProperty(PART)
                ? Zone.SHELL.shape().masterPos(pos, facing, state.getValue(PART)) : pos;
        if (!level.hasChunkAt(center) || !(level.getBlockEntity(center) instanceof OverclockEntity unit)
                || unit.isRemoved() || !unit.getBlockState().is(state.getBlock())
                || unit.getBlockState().getValue(HORIZONTAL_FACING) != facing) return null;
        return unit;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            var clock = master(level, pos, state);
            if (clock == null || !clock.assign(server) || !ClaimTransfers.allowed(level, pos, clock.getBlockPos()))
                return InteractionResult.FAIL;
            server.openMenu(clock);
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                      @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (!(level instanceof ServerLevel world)) return;
        if (tier.zone()) EngineeringShell.place(Zone.SHELL, world, pos, state);
        if (user instanceof ServerPlayer actor && world.getBlockEntity(pos) instanceof OverclockEntity clock)
            clock.assign(actor);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && level instanceof ServerLevel world && state.getValueOrElse(PART, 0) == 0) {
            EnergyNetworks.invalidate(world);
            world.scheduleTick(pos, this, 1);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(world);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                              @Nullable Orientation orientation, boolean moved) {
        if (level.getBlockEntity(pos) instanceof OverclockEntity clock) clock.wake();
    }

    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof OverclockEntity clock) clock.tick(world);
    }

    static final class Zone extends OverclockBlock implements StructureGhost.Source {
        static final MachineShell SHELL = shape();

        private static MachineShell shape() {
            var model = MachineShell.read("quantum_digital_time_overclocker");
            if (!model.shape().offsets().equals(DigitalMinerBlock.SHELL.shape().offsets()))
                throw new IllegalStateException("Time Overclocker ports no longer match the Quantum Miner footprint");
            // Block states key properties by identity. Use the very same PART as the placement preview and ports.
            return new MachineShell(model.shape(), PART, model.cells(), model.indicators());
        }
        Zone(Properties properties) {
            super(properties, Tier.QUANTUM_DIGITAL);
            registerDefaultState(defaultBlockState().setValue(PART, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PART);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHELL.collision(state.getValue(PART), state.getValue(HORIZONTAL_FACING), false);
        }

        @Override public StructureGhost ghost(BlockPlaceContext ctx) {
            return DigitalMinerBlock.preview(ctx, super.getStateForPlacement(ctx));
        }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            var preview = ghost(context);
            if (preview.fits()) return preview.cells().getFirst().state();
            if (context.getPlayer() instanceof ServerPlayer server)
                server.sendOverlayMessage(Component.literal("Clear a 3 x 3 area, two blocks high, inside one claim."));
            return null;
        }

        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (level instanceof ServerLevel world && player.hasInfiniteMaterials() && state.getValue(PART) != 0) {
                var unit = master(world, pos, state);
                if (unit != null) world.removeBlock(unit.getBlockPos(), false);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }

        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
            EngineeringShell.remove(SHELL, world, pos, state);
        }
    }
}
