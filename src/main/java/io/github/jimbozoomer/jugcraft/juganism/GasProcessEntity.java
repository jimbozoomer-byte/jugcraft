package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.registries.BuiltInRegistries;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A chemical mixer or a reversible gas/liquid pair. Never discard leftover droplets on a mode change. */
public final class GasProcessEntity extends FluidWorkshopEntity implements OverclockWork {
    public static final int TANK_MB = 10_000;
    static final int FIELDS = 14;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    public enum Status { EMPTY, LEFT, RIGHT, DRAIN, NO_POWER, RUNNING, DISABLED, SHADED }
    private final GasProcessBlock machine;
    private final java.util.List<GasRecipes.Job> jobs;
    private final Tank left = new Tank(0), right = new Tank(1), product = new Tank(2);
    private final Tank[] tanks = {left, right, product};
    private boolean condense;
    private int cycles;
    private Status status = Status.EMPTY;

    GasProcessEntity(BlockPos pos, BlockState state) {
        super(Juganism.gasProcessType, pos, state, ((GasProcessBlock)state.getBlock()).capacity,
                ((GasProcessBlock)state.getBlock()).inputRate());
        machine = (GasProcessBlock)state.getBlock();
        jobs = GasRecipes.forMachine(machine.kind);
    }

    public @Nullable SingleFluidStorage port(@Nullable Direction face) {
        int port = machine.port(getBlockState(), face);
        return port < 0 ? null : tanks[port];
    }

    void reverse() {
        if (machine.rotary) {
            condense = !condense;
            cycles = 0;
            status = Status.EMPTY;
            setChanged();
        }
    }

    private final class Tank extends SingleFluidStorage {
        final int port;
        Tank(int port) { this.port = port; }
        @Override protected long getCapacity(FluidVariant variant) { return machine.tankSize(port) * MB; }
        @Override public boolean supportsInsertion() { return machine.single ? port == 0 : machine.rotary ? port == (condense ? 0 : 1) : port != 2; }
        @Override protected boolean canInsert(FluidVariant fluid) {
            if (!supportsInsertion() || !JugcraftConfig.isFeatureEnabled("machines")) return false;
            for (var job : jobs) {
                if (job.active(condense)
                        && job.matches(port == 0 ? fluid : left.variant, port == 1 ? fluid : right.variant)) return true;
            }
            return false;
        }
        @Override protected void onFinalCommit() { setChanged(); }
        void drain(long used) {
            amount -= used;
            if (amount == 0) variant = FluidVariant.blank();
        }
        void load(ValueInput tag) {
            readValue(tag);
            amount = variant.isBlank() ? 0 : Math.clamp(amount, 0L, getCapacity(variant));
            if (amount == 0) variant = FluidVariant.blank();
        }
    }

    @Override public int accelerate(ServerLevel level, int limit) {
        if (status != Status.RUNNING || machine.solar) return 0;
        // One resource-limited operation, even at x1024. Fractional final batches cost a full tick.
        if (limit < 1 || process(level, limit) != Status.RUNNING) return 0;
        return Math.ceilDiv(cycles, machine.batches(getItem(0)));
    }

    void tick(ServerLevel level, BlockState state) {
        cycles = 0;
        status = JugcraftConfig.isFeatureEnabled("machines") ? process(level, 1) : Status.DISABLED;
        boolean lit = status == Status.RUNNING;
        if (state.getValue(LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            if (machine instanceof LargeMachine large) large.light(level, worldPosition, state, lit);
        }
    }

    private Status process(ServerLevel level, int ticks) {
        boolean useLeft = !machine.rotary || condense;
        boolean useRight = !machine.single && (!machine.rotary || !condense);
        if (left.amount == 0 && (machine.single || right.amount == 0)) return Status.EMPTY;
        if (useLeft && left.amount < MB) return Status.LEFT;
        if (useRight && right.amount < MB) return Status.RIGHT;
        if (energy.getAmount() < machine.cost) return Status.NO_POWER;
        Tank out = machine.single ? right : !machine.rotary ? product : condense ? right : left;
        if (out.amount >= out.getCapacity()) return Status.DRAIN;
        int panels = 1;
        if (machine.single) {
            if (!level.getBlockState(worldPosition.above()).is(machine)) return Status.DISABLED;
            if (machine.solar) {
                if (!level.dimensionType().hasSkyLight() || !level.isBrightOutside()) return Status.SHADED;
                panels = machine.large ? LargeMachine.sunlight(level, worldPosition)
                        : SolarGeneratorEntity.exposed(level, worldPosition.above()) ? 1 : 0;
                if (panels == 0) return Status.SHADED;
            }
        }
        for (var job : jobs) {
            if (!job.active(condense) || !job.matches(left.variant, right.variant)) continue;
            var dose = job.product();
            if (out.amount > 0 && !dose.fluid().equals(out.variant)) return Status.DRAIN;
            long count = (out.getCapacity() - out.amount) / dose.amount();
            if (!machine.solar) count = Math.min(count, energy.getAmount() / machine.cost);
            if (count == 0) return Status.DRAIN;
            if (useLeft) count = Math.min(count, left.amount / job.left().amount());
            if (count == 0) return Status.LEFT;
            if (useRight) count = Math.min(count, right.amount / job.right().amount());
            if (count == 0) return Status.RIGHT;
            // Bound the batch by every resource and both upgrades before touching any tank.
            cycles = (int)Math.min(count, (long)ticks * panels * machine.batches(getItem(0)));
            if (useLeft) left.drain(job.left().amount() * cycles);
            if (useRight) right.drain(job.right().amount() * cycles);
            out.variant = dose.fluid();
            out.amount += cycles * dose.amount();
            energy.setAmount(energy.getAmount() - (long)cycles * machine.cost);
            setChanged();
            return Status.RUNNING;
        }
        return Status.DISABLED;
    }

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return FIELDS; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int)energy.getAmount() & 65535;
                case 1 -> (int)(energy.getAmount() >>> 16);
                case 2, 3, 4 -> (int)(tanks[index-2].amount / MB);
                case 5, 6, 7 -> BuiltInRegistries.FLUID.getId(tanks[index-5].variant.getFluid());
                case 8 -> condense ? 1 : 0;
                case 9 -> Math.min(cycles, machine.solar ? cycles : machine.batches(getItem(0)));
                case 10 -> status.ordinal();
                case 11, 12, 13 -> (int)(tanks[index-11].amount / MB) >>> 16;
                default -> 0;
            };
        }
    };

    @Override net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage gauge(int index) {
        return index >= 0 && index < (machine.rotary || machine.single ? 2 : 3) ? tanks[index] : null;
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new GasProcessMenu(machine, id, player, this, data);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        condense = machine.rotary && input.getBooleanOr("condense", false);
        if (!machine.rotary && !machine.single) product.load(input.childOrEmpty("product"));
        left.load(input.childOrEmpty("left"));
        right.load(input.childOrEmpty("right"));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (machine.rotary) output.putBoolean("condense", condense);
        else if (!machine.single) product.writeValue(output.child("product"));
        left.writeValue(output.child("left"));
        right.writeValue(output.child("right"));
    }
}
