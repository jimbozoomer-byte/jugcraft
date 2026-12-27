package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.registries.BuiltInRegistries;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import io.github.jimbozoomer.jugcraft.juganism.SlurryRecipes.Job;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Staged ore processing. Reserve no resources outside the tanks and inventory. Pay as work progresses. */
public final class SlurryEntity extends FluidWorkshopEntity implements OverclockWork {
    public static final int TANK_MB = 10_000;
    static final int FIELDS = 13;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int FULL = 1_000_000;
    public enum Status { EMPTY, FEED, MORE, WATER, DRAIN, NO_POWER, RUNNING, DISABLED, INVALID }
    private final SlurryBlock machine;
    private final Step step;
    private final Tank feed = new Tank(0), out = new Tank(1), water = new Tank(2);
    private final Tank[] tanks = {feed, out, water};
    private static final class Lane {
        final int input, output;
        @Nullable Job cached;
        int paid, batches, committed;
        String working = "";
        Status status = Status.EMPTY;

        Lane(int input, int output) {
            this.input = input;
            this.output = output;
        }
    }

    private final Lane[] lanes;
    private boolean autoSort = true;
    private int batches, draw;
    private long reservedFeed, reservedWater, reservedOut;
    private @Nullable FluidVariant productType;
    private Status status = Status.EMPTY;

    SlurryEntity(BlockPos pos, BlockState state) {
        this(pos, state, (SlurryBlock)state.getBlock());
    }

    private SlurryEntity(BlockPos pos, BlockState state, SlurryBlock block) {
        super(Juganism.slurryType, pos, state, block.reservoir(),
                block.bulkSynthesis() ? block.step.cost * 64
                        : (block.step == Step.REACTING ? 1005 : block.step.cost) * block.lanes, block.slots());
        machine = block;
        step = block.step;
        lanes = new Lane[block.lanes];
        for (int i = 0; i < lanes.length; i++) lanes[i] = new Lane(machine.input(i), machine.output(i));
    }

    // A fast reaction chamber may require more than its base buffer for one tick of the HDPE job.
    @Override protected long bufferSize(WorkshopUpgrades.Rates rates) {
        long maximum = super.bufferSize(rates);
        if (lanes == null) return maximum;
        for (var lane : lanes) if (lane.cached != null)
            maximum = Math.max(maximum, lanes.length * rates.usage(lane.cached.cost()));
        return maximum;
    }

    public @Nullable SingleFluidStorage port(@Nullable Direction face) {
        int port = machine.port(getBlockState(), face);
        return port < 0 ? null : tanks[port];
    }

    @Override public int[] getSlotsForFace(@Nullable Direction face) {
        if (face == Direction.DOWN) return machine.outputs;
        if (face == Direction.UP) return machine.inputs;
        return super.getSlotsForFace(face);
    }

    @Override public boolean canPlaceItem(int index, ItemStack stack) {
        if (index == 0) return stack.is(Juganism.speedUpgrade);
        if (index == 1) return stack.is(Juganism.energyUpgrade);
        return step.takesItems() && index >= 2 && index < machine.slots() && (!step.hasResultSlot() || index % 2 == 0)
                && SlurryRecipes.accepts(step, stack);
    }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction face) {
        return face == Direction.DOWN && i >= 2 && i < machine.slots()
                && (step == Step.CRYSTALLIZING || step.hasResultSlot() && i % 2 != 0);
    }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, @Nullable Direction face) {
        return i >= 2 && face == Direction.UP && canPlaceItem(i, stack);
    }

    void toggleSort() {
        autoSort = !autoSort;
        setChanged();
    }

    int addSulfur(ItemStack dust, boolean one) {
        if (step != Step.DISSOLVING) return 0;
        long dose = Infusion.acidValue(dust) * MB;
        if (dose == 0) return 0;
        int count = (int)Math.min(one ? 1 : dust.getCount(), (machine.tankSize(0) * MB - feed.amount) / dose);
        if (count <= 0) return 0;
        var acid = FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid());
        try (var tx = Transaction.openOuter()) {
            if (feed.insert(acid, count * dose, tx) != count * dose) return 0;
            tx.commit();
        }
        return count;
    }

    private final class Tank extends SingleFluidStorage {
        final int port;
        Tank(int port) { this.port = port; }
        @Override protected long getCapacity(FluidVariant variant) { return machine.tankSize(port) * MB; }
        @Override public boolean supportsInsertion() { return port != 1; }
        @Override protected boolean canInsert(FluidVariant fluid) {
            if (!supportsInsertion() || !JugcraftConfig.isFeatureEnabled("machines")) return false;
            for (var job : SlurryRecipes.jobs(step)) {
                var input = port == 0 ? job.inlet() : job.water();
                if (input != null && input.fluid().equals(fluid) && job.enabled()) return true;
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
        if (status != Status.RUNNING) return 0;
        if (limit <= 0) return 0;
        if (step == Step.WASHING) {
            // Identical lanes share all three tanks. There is no partial job or inventory to split.
            int operations = Math.clamp((long)limit * lanes.length, 1, Integer.MAX_VALUE);
            return process(lanes[0], operations) == Status.RUNNING ? Math.ceilDiv(advanced, lanes.length) : 0;
        }
        int done = 0;
        if (lanes.length == 1) {
            while (done < limit && process(lanes[0], limit - done) == Status.RUNNING) done += advanced;
        } else {
            while (done < limit && cycle() == Status.RUNNING) {
                done++;
                if (done < limit) done += coast(limit - done);
            }
        }
        return done;
    }

    // A normal cycle already checked every shared dose and output. Advance only through
    // unchanged ticks. At the first possible completion, let cycle() settle all lanes in order.
    private int coast(int limit) {
        if (draw <= 0) return 0;
        var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
        int ticks = (int)Math.min(limit, energy.getAmount() / draw);
        for (var lane : lanes) {
            if (lane.status != Status.RUNNING) continue;
            if (lane.paid == 0 || lane.cached == null) return 0;
            int stepSize = Math.ceilDiv(FULL, rates.ticks(lane.cached.ticks()));
            ticks = Math.min(ticks, (FULL - 1 - lane.paid) / stepSize);
        }
        if (ticks <= 0) return 0;
        for (var lane : lanes) if (lane.status == Status.RUNNING)
            lane.paid += ticks * Math.ceilDiv(FULL, rates.ticks(lane.cached.ticks()));
        energy.setAmount(energy.getAmount() - (long)draw * ticks);
        setChanged();
        return ticks;
    }

    void tick(ServerLevel level, BlockState state) {
        if (JugcraftConfig.isFeatureEnabled("machines")) {
            if (autoSort && lanes.length > 1 && step.takesItems()
                    && (level.getGameTime() + worldPosition.asLong()) % 10L == 0) spread();
            status = cycle();
        } else status = Status.DISABLED;
        boolean lit = status == Status.RUNNING;
        if (state.getValue(LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            if (machine instanceof LargeMachine large) large.light(level, worldPosition, state, lit);
        }
    }

    private boolean matches(Job job, ItemStack input) {
        return SlurryRecipes.safeInput(step, input) && (job.inlet() == null || job.inlet().fluid().equals(feed.variant))
                && (!step.replicating() || job.water().fluid().equals(water.variant))
                && job.accepts().test(input);
    }

    private @Nullable Job recipe(Lane lane, ItemStack stack) {
        if (lane.cached != null && matches(lane.cached, stack)) return lane.cached;
        lane.cached = null;
        for (var job : SlurryRecipes.candidates(step, stack)) if (matches(job, stack)) {
            lane.cached = job;
            break;
        }
        return lane.cached;
    }

    private void spread() {
        for (var dest : lanes) {
            if (!getItem(dest.input).isEmpty() || step.hasResultSlot() && !getItem(dest.output).isEmpty()) continue;
            int largest = 1, perRun = 0;
            ItemStack source = ItemStack.EMPTY;
            for (var lane : lanes) {
                var stack = getItem(lane.input);
                if (stack.getCount() < 2) continue;
                var job = recipe(lane, stack);
                if (job == null || !job.enabled() || job.count() <= 0 || stack.getCount() / job.count() <= largest) continue;
                source = stack;
                largest = stack.getCount() / job.count();
                perRun = job.count();
            }
            if (!source.isEmpty()) setItem(dest.input, source.split(largest / 2 * perRun));
        }
    }

    private Status cycle() {
        long before = energy.getAmount();
        batches = 0;
        reservedFeed = reservedWater = reservedOut = 0;
        productType = null;
        Status result = Status.EMPTY;
        for (var lane : lanes) {
            lane.batches = 0;
            lane.status = process(lane, 1);
            batches += lane.batches;
            if (result == Status.EMPTY || lane.status == Status.RUNNING) result = lane.status;
            // Incomplete lanes share the tanks. Reserve each dose once per tick before another lane can spend JE.
            if (lanes.length > 1 && lane.status == Status.RUNNING && lane.paid > 0) {
                var job = lane.cached;
                if (job.inlet() != null) reservedFeed += job.inlet().amount();
                if (job.water() != null) reservedWater += job.water().amount();
                if (job.outlet() != null) {
                    reservedOut += job.outlet().amount();
                    productType = job.outlet().fluid();
                }
            }
        }
        draw = (int)(before - energy.getAmount());
        return result;
    }

    private void clearWork(Lane lane) {
        if (lane.paid == 0) return;
        lane.working = "";
        lane.paid = 0;
        lane.committed = 0;
        setChanged();
    }

    // Each call checks its inputs and output capacity afresh at the next job boundary.
    private int advanced;

    private Status process(Lane lane, int ticks) {
        ItemStack stack = step.takesItems() ? getItem(lane.input) : ItemStack.EMPTY;
        if (step.takesItems() && stack.isEmpty()) {
            clearWork(lane);
            return Status.EMPTY;
        }
        if (step.replicating() && water.amount == 0) return Status.WATER;
        if (step.hasGasInput() && feed.amount == 0) return Status.FEED;
        Job job = recipe(lane, stack);
        if (job == null) {
            clearWork(lane);
            return Status.INVALID;
        }
        if (!lane.working.equals(job.id())) clearWork(lane);
        if (!job.enabled()) return Status.DISABLED;
        if (stack.getCount() < job.count()) return Status.MORE;
        long count = job.inlet() == null ? 1 : (feed.amount - reservedFeed) / job.inlet().amount();
        if (count == 0) return Status.FEED;
        if (job.water() != null) {
            if (!water.variant.equals(job.water().fluid())) return Status.WATER;
            count = Math.min(count, (water.amount - reservedWater) / job.water().amount());
            if (count == 0) return Status.WATER;
        }
        var product = job.outlet();
        if (product != null) {
            if (out.amount > 0 && !out.variant.equals(product.fluid())
                    || productType != null && !productType.equals(product.fluid())) return Status.DRAIN;
            count = Math.min(count, (machine.tankSize(1) * MB - out.amount - reservedOut) / product.amount());
            if (count == 0) return Status.DRAIN;
        }
        int outputSlot = lane.output;
        // Preserve names and banner patterns. Dye Base is consumed, not recolored.
        boolean repaint = step == Step.PAINTING && !job.id().startsWith("paint_dye_");
        if (job.result() != null) {
            var existing = getItem(outputSlot);
            if (!existing.isEmpty() && (existing.getCount() + job.resultCount() > existing.getMaxStackSize()
                    || !existing.is(job.result()) || !(repaint ? existing.getComponentsPatch().equals(stack.getComponentsPatch())
                    : ItemStack.isSameItemSameComponents(existing, job.result().getDefaultInstance()))))
                return Status.DRAIN;
        }

        if (step == Step.WASHING) {
            count = Math.min(count, energy.getAmount() / step.cost);
            if (count == 0) return Status.NO_POWER;
            int rate = SeparatorEntity.speed(getItem(0));
            lane.batches = (int)Math.min(count, (long)ticks * rate);
            advanced = Math.ceilDiv(lane.batches, rate);
            energy.setAmount(energy.getAmount() - (long)lane.batches * step.cost);
            water.drain(job.water().amount() * lane.batches);
        } else {
            var rates = WorkshopUpgrades.rates(getItem(0), getItem(1));
            int cost = rates.usage(job.cost());
            if (energy.getAmount() < cost) return Status.NO_POWER;
            int runs = 1;
            if (machine.bulkSynthesis()) {
                // Price and lock the batch on the first paid tick. Late inputs cannot inherit paid work.
                int inputs = stack.getCount() / job.count();
                int space = (job.result().getDefaultMaxStackSize() - getItem(outputSlot).getCount()) / job.resultCount();
                if (lane.paid == 0) {
                    long available = Math.min(count, energy.getAmount() / cost);
                    lane.committed = (int)Math.min(64L, Math.min(available, Math.min(inputs, space)));
                }
                runs = lane.committed;
                if (inputs < runs) return Status.MORE;
                if (count < runs) return Status.FEED;
                if (space < runs) return Status.DRAIN;
                cost = Math.multiplyExact(cost, runs);
                if (energy.getAmount() < cost) return Status.NO_POWER;
            }
            int stepSize = Math.ceilDiv(FULL, rates.ticks(job.ticks()));
            advanced = (int)Math.min(Math.min(ticks, Math.ceilDiv(FULL - lane.paid, stepSize)), energy.getAmount() / cost);
            energy.setAmount(energy.getAmount() - (long)advanced * cost);
            lane.working = job.id();
            lane.paid += advanced * stepSize;
            setChanged();
            if (lane.paid < FULL) return Status.RUNNING;
            lane.paid = 0;
            lane.working = "";
            lane.batches = runs;
            lane.committed = 0;
            if (repaint && getItem(outputSlot).isEmpty()) {
                setItem(outputSlot, stack.transmuteCopy(job.result(), job.resultCount()));
            } else if (job.result() != null) {
                if (getItem(outputSlot).isEmpty()) setItem(outputSlot, new ItemStack(job.result(), job.resultCount() * runs));
                else getItem(outputSlot).grow(job.resultCount() * runs);
            }
            if (step.takesItems()) stack.shrink(job.count() * runs);
            if (job.water() != null && !step.replicating()) water.drain(job.water().amount());
        }
        if (job.inlet() != null) feed.drain(job.inlet().amount() * lane.batches);
        if (product != null) {
            out.variant = product.fluid();
            out.amount += product.amount() * lane.batches;
        }
        setChanged();
        return Status.RUNNING;
    }

    static int fields(SlurryBlock machine) {
        if (machine.bulkSynthesis()) return FIELDS + 2;
        return machine.tier == 0 ? FIELDS : FIELDS + 7 + machine.lanes * 2;
    }

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return fields(machine); }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            if (index >= FIELDS && machine.bulkSynthesis())
                return index == FIELDS ? (int)(energy.getAmount() >>> 32) : Math.max(lanes[0].committed, batches);
            if (index >= FIELDS) {
                int key = index - FIELDS;
                if (key < 3) return (int)(tanks[key].amount / MB) >>> 16;
                if (key == 3) return autoSort ? 1 : 0;
                if (key == 4) {
                    int active = 0;
                    for (var lane : lanes) if (lane.status == Status.RUNNING) active++;
                    return active;
                }
                if (key == 5) return draw & 65535;
                if (key == 6) return draw >>> 16;
                int lane = (key - 7) / 2;
                return (key - 7) % 2 == 0 ? lanes[lane].paid / (FULL / 1000) : lanes[lane].status.ordinal();
            }
            var cached = lanes[0].cached;
            return switch (index) {
                case 0 -> (int)energy.getAmount() & 65535;
                case 1 -> (int)(energy.getAmount() >>> 16);
                case 2, 3, 4 -> (int)(tanks[index-2].amount / MB);
                case 5, 6, 7 -> BuiltInRegistries.FLUID.getId(tanks[index-5].variant.getFluid());
                case 8 -> lanes[0].paid / (FULL / 1000);
                case 9 -> batches;
                case 10 -> status.ordinal();
                // Only the reaction chamber varies per recipe. Other costs can exceed a signed menu field.
                case 11 -> step == Step.REACTING && cached != null ? cached.cost() : 0;
                case 12 -> cached == null ? 200 : cached.ticks();
                default -> 0;
            };
        }
    };

    @Override net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage gauge(int index) {
        if (index == 0 && step.hasGasInput()) return feed;
        if (index == 1 && step.hasGasOutput()) return out;
        if (index == 2 && (step == Step.WASHING || step == Step.REACTING || step.replicating())) return water;
        return null;
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new SlurryMenu(machine, id, player, this, data);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        feed.load(input.childOrEmpty("feed"));
        out.load(input.childOrEmpty("out"));
        water.load(input.childOrEmpty("water"));
        autoSort = input.getBooleanOr("auto_sort", true);
        for (int i = 0; i < lanes.length; i++) {
            var lane = lanes[i];
            String suffix = i == 0 ? "" : "_" + i;
            lane.cached = null;
            lane.working = input.getStringOr("working" + suffix, "");
            lane.paid = Math.clamp(input.getIntOr("paid" + suffix, 0), 0, FULL - 1);
            if (machine.bulkSynthesis())
                lane.committed = lane.paid == 0 ? 0 : Math.clamp(input.getIntOr("batch", 1), 1, 64);
        }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        feed.writeValue(output.child("feed"));
        out.writeValue(output.child("out"));
        water.writeValue(output.child("water"));
        if (!autoSort) output.putBoolean("auto_sort", false);
        for (int i = 0; i < lanes.length; i++) {
            var lane = lanes[i];
            if (lane.paid == 0) continue;
            String suffix = i == 0 ? "" : "_" + i;
            output.putString("working" + suffix, lane.working);
            output.putInt("paid" + suffix, lane.paid);
            if (machine.bulkSynthesis()) output.putInt("batch", lane.committed);
        }
    }
}
