package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The standing player triggers charging. Empty pads need no block entity ticker or nearby entity search. */
public final class ChargepadBlock extends BaseEntityBlock implements EnergyConnectable {
    private static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 1, 16);
    static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
            PLATE, Block.box(5, 1, 12, 11, 5, 15), Block.box(4, 4, 12, 12, 12, 16)));
    public static final int CAPACITY = 2_048_000, RATE = 1_024_000;

    ChargepadBlock(Properties properties) {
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
        return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Pad(pos, state); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(HORIZONTAL_FACING));
    }
    // A stationary player may send no movement packets, including when grid power comes back.
    // Check only feet at plate height and never scan a room for every loaded pad.
    static boolean isPad(BlockState state) {
        return state.is(Juganism.chargepad) || state.getBlock() instanceof QuantumCharger.Pad;
    }

    static void chargePlayers(ServerLevel level) {
        for (var player : level.players()) {
            BlockPos pos = player.blockPosition();
            if (Math.abs(player.getY() - pos.getY() - .0625) > .001 || player.isSpectator()
                    || !player.isAlive() || !level.hasChunkAt(pos)) continue;
            QuantumCharger.chargeFeet(level, player);
            BlockState state = level.getBlockState(pos);
            if (!state.is(Juganism.chargepad) || !(level.getBlockEntity(pos) instanceof Pad pad)) continue;
            if (pad.charge(level, player) && !state.getValue(LIT)) {
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, Juganism.chargepad, 8);
            }
        }
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Pad pad && level.getGameTime() - pad.lastCharge < 8)
            level.scheduleTick(pos, this, 8);
        else if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Pad pad) {
            server.sendOverlayMessage(Component.literal(String.format(java.util.Locale.ROOT,
                    "Chargepad   %,d / %,d JE   Stand here to charge", pad.energy.getAmount(), CAPACITY)));
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this)) EnergyNetworks.invalidate(level);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        EnergyNetworks.invalidate(level);
    }

    public static final class Pad extends BlockEntity {
        private final SimpleEnergyStorage energy = new SimpleEnergyStorage(CAPACITY, RATE, 0, this::setChanged);
        private long lastCharge = -8;
        private long paid;

        Pad(BlockPos pos, BlockState state) { super(Juganism.chargepadType, pos, state); }
        public SimpleEnergyStorage energy() { return energy; }

        boolean charge(ServerLevel server, ServerPlayer player) {
            long now = server.getGameTime();
            long available = Math.min(energy.getAmount(), now == lastCharge ? RATE - paid : RATE);
            if (available <= 0 || !Juganism.canModify(player, server, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
            var inventory = player.getInventory();
            // Selected hand first, then offhand and armor, then the remaining player slots.
            int selected = inventory.getSelectedSlot();
            long used = Chargeable.charge(inventory.getSelectedItem(), available);
            for (int i = inventory.getContainerSize() - 1; i >= 0 && used < available; i--) {
                if (i != selected) used += Chargeable.charge(inventory.getItem(i), available - used);
            }
            if (used <= 0) return false;
            pay(now, used);
            inventory.setChanged();
            return true;
        }

        long dock(ServerLevel server, ServerPlayer player, long requested) {
            long now = server.getGameTime();
            long used = Math.min(requested, Math.min(energy.getAmount(), now == lastCharge ? RATE - paid : RATE));
            if (used <= 0 || !Juganism.canModify(player, server, worldPosition, Direction.UP, ItemStack.EMPTY)) return 0;
            pay(now, used);
            BlockState state = getBlockState();
            if (!state.getValue(LIT)) {
                server.setBlock(worldPosition, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
                server.scheduleTick(worldPosition, Juganism.chargepad, 8);
            }
            return used;
        }

        private void pay(long now, long used) {
            paid = (now == lastCharge ? paid : 0) + used;
            lastCharge = now;
            energy.setAmount(energy.getAmount() - used);
            setChanged();
        }

        @Override protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putLong("je", energy.getAmount());
        }
        @Override protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            energy.setAmount(input.getLongOr("je", 0));
        }
    }
}
