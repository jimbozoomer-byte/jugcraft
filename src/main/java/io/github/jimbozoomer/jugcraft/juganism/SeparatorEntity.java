package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** CORE separator. Each split pays for both products even if one outlet is venting. */
public final class SeparatorEntity extends FluidWorkshopEntity implements OverclockWork {
    public static final int POWER = 400, CAPACITY = 160_000, FEED_MB = 24_000, GAS_MB = 2_400;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    static final int FIELDS = 17;
    private final boolean large;
    public enum Mode { KEEP, EXCESS, VENT }
    public enum Status { EMPTY, PARTIAL, NO_POWER, LEFT_FULL, RIGHT_FULL, RUNNING, DISABLED }
    private static final Mode[] MODES = Mode.values();
    private final Tank feed = new Tank(0), left = new Tank(1), right = new Tank(2);
    private int cycles, cost = POWER;
    private Status status = Status.EMPTY;

    SeparatorEntity(BlockPos pos, BlockState state) {
        super(Juganism.separatorType, pos, state,
                state.getBlock() instanceof LargeMachine ? LargeMachine.CAPACITY : CAPACITY,
                state.getBlock() instanceof LargeMachine ? POWER * 64 : POWER);
        large = state.getBlock() instanceof LargeMachine;
    }

    static int tankSize(boolean large, int port) {
        return large ? LargeMachine.SEPARATOR_MB : port == 0 ? FEED_MB : GAS_MB;
    }

    private int batches() { return large ? LargeMachine.batches(getItem(0)) : speed(getItem(0)); }

    public static int speed(ItemStack upgrade) {
        return upgrade.is(Juganism.speedUpgrade) ? 1 << Math.min(upgrade.getCount(), WorkshopUpgrades.LIMIT) : 1;
    }

    // Clockwise from a front pointing south is west, the player's left.
    public SingleFluidStorage port(@Nullable Direction side) {
        Direction front = getBlockState().getValue(HORIZONTAL_FACING);
        if (side == front.getClockWise()) return left;
        if (side == front.getCounterClockWise()) return right;
        return feed;
    }

    void changeMode(int outlet) {
        Tank tank = outlet == 0 ? left : right;
        tank.mode = MODES[(tank.mode.ordinal() + 1) % MODES.length];
        setChanged();
    }

    private final class Tank extends SingleFluidStorage {
        final int port;
        Mode mode = Mode.KEEP;
        Tank(int port) { this.port = port; }
        @Override protected long getCapacity(FluidVariant variant) { return tankSize(large, port) * MB; }
        @Override public boolean supportsInsertion() { return port == 0; }
        @Override protected boolean canInsert(FluidVariant fluid) {
            return port == 0 && (fluid.equals(FluidVariant.of(Fluids.WATER))
                    || (JugcraftConfig.isFeatureEnabled("tin") && fluid.equals(FluidVariant.of(PetroFluids.HEAVY_WATER.source())))
                    || (JugcraftConfig.isFeatureEnabled("salt") && fluid.equals(FluidVariant.of(PetroFluids.BRINE.source()))));
        }
        @Override protected void onFinalCommit() { setChanged(); }

        int room(FluidVariant product, long perSplit) {
            if (mode == Mode.VENT) return Integer.MAX_VALUE;
            if (amount > 0 && !variant.equals(product)) return 0;
            return (int)((getCapacity() - amount) / perSplit);
        }
        void add(FluidVariant product, long made) {
            if (mode == Mode.VENT) return;
            amount += made;
            variant = product;
        }
        void drain(long used) {
            amount -= used;
            if (amount == 0) variant = FluidVariant.blank();
        }
        void vent() {
            if (amount == 0 || mode == Mode.KEEP) return;
            long remaining = mode == Mode.VENT ? 0 : getCapacity() * 9 / 10;
            if (amount > remaining) {
                drain(amount - remaining);
                setChanged();
            }
        }
        int kind() {
            if (amount == 0) return 0;
            var fluid = variant.getFluid();
            if (fluid == PetroFluids.HEAVY_WATER.source() || fluid == PetroFluids.DEUTERIUM.fluid()) return 3;
            return fluid == Fluids.WATER || fluid == PetroFluids.HYDROGEN.fluid()
                    || fluid == PetroFluids.OXYGEN.fluid() ? 1 : 2;
        }
        void load(ValueInput tag) {
            readValue(tag);
            amount = variant.isBlank() ? 0 : Math.clamp(amount, 0L, getCapacity(variant));
            if (amount == 0) variant = FluidVariant.blank();
            if (port != 0) mode = MODES[Math.clamp(tag.getIntOr("mode", 0), 0, MODES.length - 1)];
        }
        void save(ValueOutput tag) {
            writeValue(tag);
            if (mode != Mode.KEEP) tag.putInt("mode", mode.ordinal());
        }
    }

    @Override public int accelerate(ServerLevel level, int limit) {
        if (status != Status.RUNNING) return 0;
        // One resource-limited operation, even at x1024. Fractional final batches cost a full tick.
        if (limit < 1 || separate(limit) != Status.RUNNING) return 0;
        return Math.ceilDiv(cycles, batches());
    }

    void tick(ServerLevel level, BlockState state) {
        cycles = 0;
        if (!JugcraftConfig.isFeatureEnabled("machines")) status = Status.DISABLED;
        else {
            left.vent();
            right.vent();
            status = separate(1);
        }
        boolean lit = status == Status.RUNNING;
        if (state.getValue(LIT) != lit)
            level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    private Status separate(int ticks) {
        var fluid = feed.variant.getFluid();
        boolean heavy = fluid == PetroFluids.HEAVY_WATER.source();
        cost = heavy ? 2 * POWER : POWER;
        if (feed.amount == 0) return Status.EMPTY;
        boolean water = fluid == Fluids.WATER || heavy;
        if (heavy && !JugcraftConfig.isFeatureEnabled("tin")) return Status.DISABLED;
        if (!water && (fluid != PetroFluids.BRINE.source() || !JugcraftConfig.isFeatureEnabled("salt")))
            return Status.DISABLED;
        long batch = (water ? 2 : 10) * MB;
        if (feed.amount < batch) return Status.PARTIAL;
        if (energy.getAmount() < cost) return Status.NO_POWER;
        long primary = (water ? 2 : 1) * MB;
        var a = FluidVariant.of((heavy ? PetroFluids.DEUTERIUM : water ? PetroFluids.HYDROGEN : PetroFluids.SODIUM).fluid());
        var b = FluidVariant.of((water ? PetroFluids.OXYGEN : PetroFluids.CHLORINE).fluid());
        int first = left.room(a, primary);
        if (first == 0) return Status.LEFT_FULL;
        int second = right.room(b, MB);
        if (second == 0) return Status.RIGHT_FULL;
        // Pay per split. The Energy Upgrade expands the buffer without ever
        // letting a gas burner recover more JE than the separator spends.
        cycles = (int)Math.min(Math.min(energy.getAmount() / cost, feed.amount / batch),
                Math.min((long)ticks * batches(), Math.min(first, second)));
        energy.setAmount(energy.getAmount() - (long)cycles * cost);
        feed.drain(batch * cycles);
        left.add(a, primary * cycles);
        right.add(b, MB * cycles);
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
                case 2 -> (int)(feed.amount / MB);
                case 3 -> (int)(left.amount / MB);
                case 4 -> (int)(right.amount / MB);
                case 5 -> feed.kind();
                case 6 -> left.kind();
                case 7 -> right.kind();
                case 8 -> left.mode.ordinal();
                case 9 -> right.mode.ordinal();
                case 10 -> Math.min(cycles, batches());
                case 11 -> status.ordinal();
                case 12 -> cost;
                case 13 -> (int)(feed.amount / MB) >>> 16;
                case 14 -> (int)(left.amount / MB) >>> 16;
                case 15 -> (int)(right.amount / MB) >>> 16;
                case 16 -> large ? 1 : 0;
                default -> 0;
            };
        }
    };

    @Override net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage gauge(int index) {
        return switch (index) { case 0 -> feed; case 1 -> left; case 2 -> right; default -> null; };
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new SeparatorMenu(id, player, this, data);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        feed.load(input.childOrEmpty("feed"));
        left.load(input.childOrEmpty("left"));
        right.load(input.childOrEmpty("right"));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        feed.save(output.child("feed"));
        left.save(output.child("left"));
        right.save(output.child("right"));
    }
}
