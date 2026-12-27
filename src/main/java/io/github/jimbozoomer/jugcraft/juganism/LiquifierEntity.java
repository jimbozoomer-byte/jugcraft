package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Ordinary food contributes nutrition only. Remainders and the full batch must fit before a cycle can run. */
public final class LiquifierEntity extends FluidWorkshopEntity implements OverclockWork {
    public static final int POWER = 200, CAPACITY = 40_000, TICKS = 100, TANK_MB = 10_000;
    static int fields(LiquifierBlock machine) { return 8 + 2 * machine.lanes; }
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int[] NONE = {};
    private static final int FULL = 1_000_000;
    public enum Status { FOOD, RETURN_FULL, TANK_FULL, POWER, PAUSED, DISABLED, RUNNING }
    private Status status = Status.FOOD;
    private static final class Lane {
        final int input;
        int paid;
        @Nullable Item working;
        Status status = Status.FOOD;
        Lane(int input) { this.input = input; }
    }

    private final LiquifierBlock machine;
    private final Lane[] lanes;
    private int retry, running;
    private boolean autoSort = true;
    private long reserved;
    private final SingleFluidStorage tank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant resource) { return machine.tankSize() * MB; }
        @Override public boolean supportsInsertion() { return false; }
        @Override protected boolean canInsert(FluidVariant resource) { return false; }
        @Override protected void onFinalCommit() { setChanged(); }
    };

    LiquifierEntity(BlockPos pos, BlockState state) {
        this(pos, state, (LiquifierBlock)state.getBlock());
    }

    private LiquifierEntity(BlockPos pos, BlockState state, LiquifierBlock block) {
        super(Juganism.liquifierType, pos, state, block.capacity(), POWER * block.lanes, block.slots());
        machine = block;
        lanes = new Lane[block.lanes];
        for (int i = 0; i < lanes.length; i++) lanes[i] = new Lane(block.input(i));
    }

    void toggleSort() {
        autoSort = !autoSort;
        setChanged();
    }
    Direction outlet() { return getBlockState().getValue(HORIZONTAL_FACING).getOpposite(); }
    public SingleFluidStorage output() { return tank; }
    @Override @Nullable SingleFluidStorage gauge(int index) { return index == 0 ? tank : null; }

    public static int yieldMb(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return 0;
        var food = stack.get(DataComponents.FOOD);
        if (food == null || food.nutrition() <= 0 || food.nutrition() > TANK_MB / Canteen.SERVING_MB) return 0;
        return food.nutrition() * Canteen.SERVING_MB;
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return side == Direction.UP ? machine.inputs : side == Direction.DOWN ? machine.returns : NONE;
    }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (i == 3 || i >= 6 && i < machine.slots() && i % 2 == 0);
    }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction side) {
        return side == Direction.UP && (i == 2 || i >= 5 && i < machine.slots() && i % 2 == 1) && yieldMb(stack) > 0;
    }

    @Override public int accelerate(ServerLevel level, int limit) {
        if (status != Status.RUNNING || level.hasNeighborSignal(worldPosition)) return 0;
        int done = 0;
        if (machine.tier == 0) {
            while (done < limit && process(lanes[0], limit - done) == Status.RUNNING) done += advanced;
        } else {
            while (done < limit && cycle() == Status.RUNNING) {
                done++;
                if (done < limit) done += coast(limit - done);
            }
        }
        return done;
    }

    // Between returns the reserved paste, bowl space and per-lane draw cannot change.
    private int coast(int limit) {
        if (running == 0) return 0;
        var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
        int step = Math.ceilDiv(FULL, rates.ticks(TICKS));
        int draw = running * rates.usage(POWER);
        int ticks = (int)Math.min(limit, energy.getAmount() / draw);
        for (var lane : lanes) {
            if (lane.status != Status.RUNNING) continue;
            if (lane.paid == 0) return 0;
            ticks = Math.min(ticks, (FULL - 1 - lane.paid) / step);
        }
        if (ticks <= 0) return 0;
        for (var lane : lanes) if (lane.status == Status.RUNNING) lane.paid += ticks * step;
        energy.setAmount(energy.getAmount() - (long)draw * ticks);
        setChanged();
        return ticks;
    }

    void tick(ServerLevel level, BlockState state) {
        if (retry > 0) { retry--; return; }
        boolean filling = false;
        running = 0;
        if (!JugcraftConfig.isFeatureEnabled("machines")) status = Status.DISABLED;
        else if (level.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
        else {
            if (tank.amount > 0) {
                long moved = Canteen.fill(getItem(4), tank.amount);
                if (moved > 0) {
                    tank.amount -= moved;
                    if (tank.amount == 0) tank.variant = FluidVariant.blank();
                    setChanged();
                    filling = true;
                }
                if (tank.amount > 0 && !filling && level.hasChunkAt(worldPosition.relative(outlet())))
                    FluidNetworks.pushToNeighbors(level, worldPosition, tank, 256 * MB * lanes.length, List.of(outlet()));
            }
            if (autoSort && machine.tier > 0 && (level.getGameTime() + worldPosition.asLong()) % 10L == 0) spread();
            status = cycle();
        }
        boolean lit = status == Status.RUNNING;
        if (!lit && !filling) retry = 4;
        if (state.getValue(LIT) != lit) level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private void spread() {
        for (var dest : lanes) {
            if (!getItem(dest.input).isEmpty() || !getItem(dest.input + 1).isEmpty()) continue;
            var largest = ItemStack.EMPTY;
            for (var lane : lanes) {
                var stack = getItem(lane.input);
                if (stack.getCount() > Math.max(1, largest.getCount()) && yieldMb(stack) > 0) largest = stack;
            }
            if (!largest.isEmpty()) setItem(dest.input, largest.split(largest.getCount() / 2));
        }
    }

    private Status cycle() {
        reserved = 0;
        running = 0;
        Status result = Status.FOOD;
        for (var lane : lanes) {
            lane.status = process(lane, 1);
            if (lane.status == Status.RUNNING) {
                running++;
                if (lane.paid != 0 && lanes.length > 1) reserved += yieldMb(getItem(lane.input)) * MB;
            }
            if (result == Status.FOOD || lane.status == Status.RUNNING) result = lane.status;
        }
        return result;
    }

    // Each call checks its inputs and output capacity afresh at the next job boundary.
    private int advanced;

    private Status process(Lane lane, int ticks) {
        var input = getItem(lane.input);
        long volume = yieldMb(input) * MB;
        if (lane.paid != 0 && (volume == 0 || input.getItem() != lane.working)) {
            lane.working = null;
            lane.paid = 0;
            setChanged();
        }
        if (volume == 0) return Status.FOOD;
        if (volume + tank.amount + reserved > machine.tankSize() * MB) return Status.TANK_FULL;
        var remainder = input.get(DataComponents.USE_REMAINDER);
        var returned = getItem(lane.input + 1);
        ItemStack extra = ItemStack.EMPTY;
        if (remainder != null && !returned.isEmpty()) {
            extra = remainder.convertInto().create();
            if (!ItemStack.isSameItemSameComponents(extra, returned)
                    || extra.getCount() + returned.getCount() > returned.getMaxStackSize()) return Status.RETURN_FULL;
        }
        var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
        int cost = rates.usage(POWER);
        if (energy.getAmount() < cost) return Status.POWER;
        int stepSize = Math.ceilDiv(FULL, rates.ticks(TICKS));
        advanced = (int)Math.min(Math.min(ticks, Math.ceilDiv(FULL - lane.paid, stepSize)), energy.getAmount() / cost);
        energy.setAmount(energy.getAmount() - (long)advanced * cost);
        lane.working = input.getItem();
        lane.paid += advanced * stepSize;
        if (lane.paid >= FULL) {
            if (remainder != null) {
                if (returned.isEmpty()) setItem(lane.input + 1, remainder.convertInto().create());
                else returned.grow(extra.getCount());
            }
            input.shrink(1);
            tank.variant = FluidVariant.of(PetroFluids.NUTRITIONAL_PASTE.source());
            tank.amount += volume;
            lane.working = null;
            lane.paid = 0;
        }
        setChanged();
        return Status.RUNNING;
    }

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return fields(machine); }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int)energy.getAmount() & 65535;
                case 1 -> (int)(energy.getAmount() >>> 16);
                case 2 -> (int)(tank.amount / MB) & 65535;
                case 3 -> lanes[0].paid / (FULL / 1000);
                case 4 -> status.ordinal();
                case 5 -> (int)(tank.amount / MB) >>> 16;
                case 6 -> autoSort ? 1 : 0;
                case 7 -> running;
                default -> {
                    var lane = lanes[(index - 8) / 2];
                    yield index % 2 == 0 ? lane.paid / (FULL / 1000) : lane.status.ordinal();
                }
            };
        }
    };

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new LiquifierMenu(machine, id, player, this, data);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        autoSort = input.getBooleanOr("auto_sort", true);
        for (int i = 0; i < lanes.length; i++) {
            var lane = lanes[i];
            String suffix = i == 0 ? "" : "_" + i;
            lane.working = input.read("working" + suffix, BuiltInRegistries.ITEM.byNameCodec()).orElse(null);
            lane.paid = lane.working == null ? 0 : Math.clamp(input.getIntOr("paid" + suffix, 0), 0, FULL - 1);
        }
        tank.amount = Math.clamp(input.getLongOr("paste", 0L), 0L, machine.tankSize() * MB);
        tank.variant = tank.amount > 0 ? FluidVariant.of(PetroFluids.NUTRITIONAL_PASTE.source()) : FluidVariant.blank();
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!autoSort) output.putBoolean("auto_sort", false);
        for (int i = 0; i < lanes.length; i++) {
            var lane = lanes[i];
            if (lane.working == null || lane.paid == 0) continue;
            String suffix = i == 0 ? "" : "_" + i;
            output.store("working" + suffix, BuiltInRegistries.ITEM.byNameCodec(), lane.working);
            output.putInt("paid" + suffix, lane.paid);
        }
        output.putLong("paste", tank.amount);
    }
}
