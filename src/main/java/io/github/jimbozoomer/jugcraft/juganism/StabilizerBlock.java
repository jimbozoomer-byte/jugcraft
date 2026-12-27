package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Explicitly armed 5x5 workshop area selector. All selected chunks run together or none do. */
public final class StabilizerBlock extends BaseEntityBlock implements EnergyConnectable {
    static final int CENTER = 12, HOME = 1 << CENTER, CELLS = 25;
    public static final int CAPACITY = 40_000, COST = 5_000;
    public enum State { OFF, POWER, REDSTONE, OWNER, UNAVAILABLE, LIMIT, ACTIVE }

    StabilizerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Controller(pos, state); }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) EnergyNetworks.invalidate(level);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        super.setPlacedBy(level, pos, state, user, stack);
        if (user instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof Controller controller)
            controller.assign(player);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (!level.getBlockState(pos).is(this)) {
            WorkshopTickets.release(level, pos);
            EnergyNetworks.invalidate(level);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof Controller controller) {
            if (!controller.allowed(server)) return InteractionResult.FAIL;
            server.openMenu(controller);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Controller controller) controller.step(level);
    }

    static final class Controller extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
        final SimpleEnergyStorage energy = new SimpleEnergyStorage(CAPACITY, CAPACITY, 0, this::setChanged);
        private @Nullable UUID owner;
        int selected = HOME;
        boolean enabled;
        State status = State.OFF;
        private int renewed;
        Controller(BlockPos pos, BlockState state) { super(Juganism.stabilizerType, pos, state); }

        void assign(ServerPlayer player) {
            if (owner == null) {
                owner = player.getUUID();
                setChanged();
            }
        }
        boolean allowed(ServerPlayer player) {
            if (level != player.level() || isRemoved() || !worldPosition.closerToCenterThan(player.position(), 8)
                    || !Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
            assign(player);
            return player.getUUID().equals(owner);
        }
        @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
        @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
        @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
            return new StabilizerMenu(id, inv, worldPosition, this);
        }

        boolean control(ServerPlayer player, int button) {
            if (!allowed(player)) return false;
            if (button == StabilizerMenu.TOGGLE) {
                enabled = !enabled;
                if (enabled) player.level().scheduleTick(worldPosition, getBlockState().getBlock(), 1);
                else show(player.level(), State.OFF);
            } else if (enabled) return false;
            else if (button == StabilizerMenu.RESET) selected = HOME;
            else {
                if (button < 0 || button >= CELLS || button == CENTER) return false;
                int mask = selected ^ (1 << button);
                if (Integer.bitCount(mask) > WorkshopTickets.OWNER_LIMIT) return false;
                selected = mask;
            }
            setChanged();
            return true;
        }

        private Set<ChunkPos> selectedChunks() {
            var here = ChunkPos.containing(worldPosition);
            var result = new HashSet<ChunkPos>();
            for (int i = 0; i < CELLS; i++) {
                if ((selected & (1 << i)) != 0) result.add(new ChunkPos(here.x() + i % 5 - 2, here.z() + i / 5 - 2));
            }
            return result;
        }

        private void show(ServerLevel world, State next) {
            if (status == State.ACTIVE && next != State.ACTIVE) WorkshopTickets.release(world, worldPosition);
            status = next;
            boolean lit = next == State.ACTIVE;
            if (getBlockState().getValue(LIT) != lit)
                world.setBlock(worldPosition, getBlockState().setValue(LIT, lit), Block.UPDATE_CLIENTS);
        }

        void step(ServerLevel world) {
            if (isRemoved()) return;
            if (!enabled || !JugcraftConfig.isFeatureEnabled("machines")) { show(world, State.OFF); return; }
            int cost = COST * Integer.bitCount(selected);
            State next = State.ACTIVE;
            if (world.hasNeighborSignal(worldPosition)) next = State.REDSTONE;
            else if (energy.getAmount() < cost) next = State.POWER;
            else {
                int now = world.getServer().getTickCount();
                if (status != State.ACTIVE || now - renewed >= 20) {
                    next = switch (WorkshopTickets.renew(world, worldPosition, owner, selectedChunks())) {
                        case ACTIVE -> State.ACTIVE;
                        case OWNER -> State.OWNER;
                        case UNAVAILABLE -> State.UNAVAILABLE;
                        case LIMIT -> State.LIMIT;
                    };
                    renewed = now;
                }
                if (next == State.ACTIVE) {
                    energy.setAmount(energy.getAmount() - cost);
                    setChanged();
                }
            }
            show(world, next);
            world.scheduleTick(worldPosition, getBlockState().getBlock(), next == State.ACTIVE ? 1 : 20);
        }

        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
            out.putLong("energy", energy.getAmount());
            out.putInt("selected", selected);
            out.putBoolean("enabled", enabled);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
            energy.setAmount(in.getLongOr("energy", 0));
            int mask = (in.getIntOr("selected", HOME) & ((1 << CELLS) - 1)) | HOME;
            selected = Integer.bitCount(mask) > WorkshopTickets.OWNER_LIMIT ? HOME : mask;
            enabled = owner != null && in.getBooleanOr("enabled", false);
            status = State.OFF;
        }
    }
}
