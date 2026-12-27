package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Bounded flood fill. Traverse existing sources for free. Never load a chunk or overwrite a build. */
public final class PlenisherEntity extends FluidWorkshopEntity {
    public static final int POWER = 100, CAPACITY = 40_000, TICKS = 20, TANK_MB = 10_000;
    static final int FIELDS = 7;
    private static final int MAX_NODES = 4000, SCAN_PER_TICK = 12, FULL = 1_000_000;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB, BUCKET = MB * 1000;
    private static final Direction[] SPREAD = { Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };
    public enum Status { EMPTY, PAUSED, DISABLED, POWER, PROTECTED, SEARCHING, RUNNING, DONE, LIMIT, EVAPORATES, UNLOADED }
    private Status status = Status.EMPTY;
    private @Nullable UUID owner;
    boolean ownedBy(UUID viewer) { return owner == null || owner.equals(viewer); }
    private final LongOpenHashSet visited = new LongOpenHashSet();
    private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private @Nullable BlockPos target;
    private int paid, filled, retry;
    private boolean lava, finished, limited;
    private final SingleFluidStorage tank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant resource) { return TANK_MB * MB; }
        @Override protected boolean canInsert(FluidVariant resource) { return accepted(resource); }
        @Override protected void onFinalCommit() { retry = 0; setChanged(); }
    };

    PlenisherEntity(BlockPos pos, BlockState state) { super(Juganism.plenisherType, pos, state, CAPACITY, POWER); }
    private static boolean accepted(FluidVariant resource) {
        return resource.equals(FluidVariant.of(Fluids.WATER)) || resource.equals(FluidVariant.of(Fluids.LAVA));
    }
    boolean allows(@Nullable Direction side) {
        return side == Direction.UP || side == getBlockState().getValue(HORIZONTAL_FACING).getOpposite();
    }
    public SingleFluidStorage tank() { return tank; }
    @Override @Nullable SingleFluidStorage gauge(int index) { return index == 0 ? tank : null; }
    void setOwner(UUID id) { owner = id; retry = 0; setChanged(); }
    void restart() {
        paid = retry = filled = 0;
        target = null;
        finished = limited = false;
        visited.clear();
        queue.clear();
        setChanged();
    }

    void tick(ServerLevel level, BlockState state) {
        if (retry > 0) { retry--; return; }
        if (!JugcraftConfig.isFeatureEnabled("machines") || !JugcraftConfig.isFeatureEnabled("tin")) status = Status.DISABLED;
        else if (level.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
        else if (tank.amount < BUCKET) status = Status.EMPTY;
        else status = fill(level, tank.variant.getFluid());
        boolean lit = status == Status.RUNNING;
        if (!lit && status != Status.SEARCHING) retry = 9;
        if (state.getValue(LIT) != lit)
            level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private void add(BlockPos pos) {
        if (visited.size() < MAX_NODES && visited.add(pos.asLong())) queue.enqueue(pos.asLong());
    }
    private void extend(BlockPos pos) {
        for (var dir : SPREAD) add(pos.relative(dir));
    }
    private static boolean matches(BlockState state, Fluid fluid) {
        return state.is(fluid == Fluids.WATER ? Blocks.WATER : Blocks.LAVA);
    }
    private static boolean open(BlockState state, Fluid fluid) {
        return state.isAir() || matches(state, fluid) && !state.getFluidState().isSource();
    }
    private boolean allowed(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.hasChunkAt(pos) && ClaimTransfers.allowed(level, worldPosition, pos);
    }

    private Status fill(ServerLevel level, Fluid fluid) {
        if (lava != (fluid == Fluids.LAVA)) {
            restart();
            lava = fluid == Fluids.LAVA;
        }
        if (finished) return limited ? Status.LIMIT : Status.DONE;
        if (!visited.isEmpty() && level.isInWorldBounds(worldPosition.below())
                && !matches(level.getBlockState(worldPosition.below()), fluid)
                && !worldPosition.below().equals(target)) restart();
        if (visited.isEmpty()) add(worldPosition.below());
        if (target == null) {
            for (int n = 0; n < SCAN_PER_TICK && !queue.isEmpty(); n++) {
                var pos = BlockPos.of(queue.dequeueLong());
                if (!allowed(level, pos)) continue;
                var state = level.getBlockState(pos);
                if (open(state, fluid)) {
                    target = pos;
                    break;
                }
                if (matches(state, fluid)) extend(pos);
            }
            if (target == null) {
                if (!queue.isEmpty()) return Status.SEARCHING;
                finished = true;
                limited = visited.size() >= MAX_NODES;
                setChanged();
                return limited ? Status.LIMIT : Status.DONE;
            }
        }
        var pos = target;
        if (!level.hasChunkAt(pos)) return Status.UNLOADED;
        if (!allowed(level, pos) || !open(level.getBlockState(pos), fluid)) {
            if (allowed(level, pos) && matches(level.getBlockState(pos), fluid)) extend(pos);
            target = null;
            paid = 0;
            setChanged();
            return Status.SEARCHING;
        }
        if (!lava && level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos))
            return Status.EVAPORATES;
        var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
        long cost = rates.usage(POWER);
        if (energy.getAmount() < cost) return Status.POWER;
        int next = paid + Math.ceilDiv(FULL, rates.ticks(TICKS));
        boolean complete = next >= FULL;
        if ((paid == 0 || complete) && (!LandRegistry.mayBuildFor(owner, level, pos)
                || !Authority.mayChange(level, Authority.answering(level, owner), pos)))
            return Status.PROTECTED;
        if (complete) {
            if (!level.setBlockAndUpdate(pos, fluid.defaultFluidState().createLegacyBlock())) return Status.PROTECTED;
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
            tank.amount -= BUCKET;
            if (tank.amount == 0) tank.variant = FluidVariant.blank();
            filled++;
            target = null;
            extend(pos);
        }
        paid = complete ? 0 : next;
        energy.setAmount(energy.getAmount() - cost);
        setChanged();
        return Status.RUNNING;
    }

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return FIELDS; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int)energy.getAmount() & 65535;
                case 1 -> (int)(energy.getAmount() >>> 16);
                case 2 -> (int)(tank.amount / MB);
                case 3 -> tank.amount == 0 ? 0 : tank.variant.getFluid() == Fluids.LAVA ? 2 : 1;
                case 4 -> paid / (FULL / 1000);
                case 5 -> status.ordinal();
                case 6 -> filled;
                default -> 0;
            };
        }
    };

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new PlenisherMenu(id, player, this, data);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        tank.readValue(input.childOrEmpty("tank"));
        tank.amount = accepted(tank.variant) ? Math.clamp(tank.amount, 0L, TANK_MB * MB) : 0;
        if (tank.amount == 0) tank.variant = FluidVariant.blank();
        lava = input.getBooleanOr("lava", false);
        // Rebuild the search from the real outlet after a reload. Never trust a saved remote position.
        visited.clear();
        queue.clear();
        target = null;
        retry = 0;
        paid = Math.clamp(input.getIntOr("paid", 0), 0, FULL - 1);
        filled = Math.clamp(input.getIntOr("filled", 0), 0, MAX_NODES);
        finished = input.getBooleanOr("finished", false);
        limited = input.getBooleanOr("limit", false);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        output.putInt("paid", paid);
        output.putInt("filled", filled);
        output.putBoolean("lava", lava);
        output.putBoolean("finished", finished);
        output.putBoolean("limit", limited);
        tank.writeValue(output.child("tank"));
    }
}
