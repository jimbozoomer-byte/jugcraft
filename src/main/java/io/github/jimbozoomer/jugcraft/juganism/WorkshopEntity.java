package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.machine.MachineKind;
import io.github.jimbozoomer.jugcraft.machine.MachineRecipeTypes;
import java.util.List;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;

/** One-block CORE workstations. The server owns the input, paid ticks and output commit. */
public final class WorkshopEntity extends BaseContainerBlockEntity implements OverclockWork, WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    public static final int INPUT = 0, OUTPUT = 1, FEED = 2, THIRD = 3;
    public static final int GENERATION = 200;
    public static final int SMELTING_TICKS = 200;
    private static final List<Direction> SIDES = List.of(Direction.values());
    private static final int[] SIDE = {FEED}, PRESS_FEEDS = {FEED, THIRD}, PRESS_THIRD = {THIRD}, NONE = {};
    final WorkshopPorts ports;
    private static final Infusion[] MATERIALS = Infusion.values();
    public static final int DATA_COUNT = 12 + MATERIALS.length;
    public enum Status {
        IDLE, NEED_ITEM, NEED_CHARGE, NO_POWER, OUTPUT_FULL, RUNNING, WRONG_ITEM, WRONG_FEED, FULL, DISABLED, PAUSED, NEED_PULSE
    }
    // Shared item feeds reserve stacks per lane. Stamper dies stay in the socket.
    private record Job(String id, int count, ItemStack result, int time, Infusion infusion, int cost,
                       ItemStack secondary, float chance, int thirdCost) {
        long step(WorkshopUpgrades.Rates rates) {
            return Math.ceilDiv((long)time * SCALE, rates.ticks(time));
        }

        Job(String id, int count, ItemStack result, int time, Infusion infusion, int cost) {
            this(id, count, result, time, infusion, cost, ItemStack.EMPTY, 0, 0);
        }
    }
    // Preserve paid work as base ticks, including fractions, when players change the speed mid-job.
    private static final int SCALE = 1_000_000;
    private static final class Lane {
        int progress, fraction;
        // Chemical cost times completed work, in millionths of a base tick. -1 represents an older save.
        long pricedWork;
        int generationSeen = -1;
        String working = "";
        Status status = Status.IDLE;
        @Nullable Job cachedJob;
        ItemStack checkedInput = ItemStack.EMPTY;
        ItemStack checkedExtra = ItemStack.EMPTY;
        ItemStack checkedThird = ItemStack.EMPTY;

        // On the finishing tick the machine still animates but the paid job is gone.
        // NO_POWER can also describe a valid batch that has yet to buy its first tick.
        boolean pending() {
            return cachedJob != null && (status == Status.NO_POWER || status == Status.RUNNING && !working.isEmpty());
        }

        long left(Job job) {
            return (long)(job.time - progress) * SCALE - fraction;
        }
    }
    private final Station station;
    public final WorkshopBlock workshop;
    private final Lane[] lanes;
    private final int[] reserved = new int[MATERIALS.length];
    private int reservedItems, reservedThird;
    private boolean autoSort = true;
    private final SimpleEnergyStorage energy;
    private boolean restoringEnergy;
    final @Nullable GeneratorFuel tank;
    final @Nullable Storage<FluidVariant> inlet;
    private NonNullList<ItemStack> items;
    private final int[] stored = new int[MATERIALS.length];
    private Status status = Status.IDLE;
    private int burn, fuelLength, passive, generation;
    private int generationSeen = -1;
    private static final int LANE_DATA = 6;
    public static int fields(int lanes) { return lanes == 1 ? DATA_COUNT : DATA_COUNT + 1 + lanes * LANE_DATA; }

    public WorkshopEntity(BlockPos pos, BlockState state) {
        super(Juganism.entityType, pos, state);
        workshop = (WorkshopBlock) state.getBlock();
        station = workshop.station;
        ports = new WorkshopPorts(this);
        lanes = new Lane[workshop.lanes];
        java.util.Arrays.setAll(lanes, i -> new Lane());
        inlet = station == Station.INFUSER || station == Station.INJECTOR || station == Station.COMPRESSOR
                ? WorkshopGasInlet.manifold(this, stored, lanes.length * 1_000)
                : station.gasFeed() == Infusion.NONE ? null
                : new WorkshopGasInlet(this, stored, normalReserve(), station.gasFeed());
        tank = station.fluidFuel() ? new GeneratorFuel(this, station) : null;
        items = NonNullList.withSize(workshop.slots, ItemStack.EMPTY);
        energy = station.generator() ? new SimpleEnergyStorage(station.capacity(), 0, generationOutput(), this::setChanged)
                : new SimpleEnergyStorage(10L * station.capacity() * lanes.length, 100L * station.usage() * lanes.length, 0,
                        this::setChanged, this::bufferCeiling);
    }

    private WorkshopUpgrades.Rates rates() {
        return WorkshopUpgrades.rates(getItem(workshop.speedSlot()), getItem(workshop.energySlot()));
    }

    private int chemicalPrice(int base) {
        return WorkshopUpgrades.required(base, getItem(workshop.speedSlot()), getItem(workshop.chemicalSlot()));
    }

    private int normalReserve() {
        if (station == Station.REPLICATOR) return 10_000;
        return lanes.length * (station == Station.PLANTER ? 210 : 1_000);
    }

    // Keep enough room to finish a large accelerated batch. After removing upgrades retain the
    // balance already deposited but stop accepting more until the new buffer has space.
    int reagentCapacity(int normal) {
        if (!station.usesChemicalUpgrades()) return normal;
        int capacity = Math.max(normal, chemicalPrice(station == Station.PLANTER ? 200 : 1_000));
        if (capacity < 10_000) {
            for (var lane : lanes) if (lane.cachedJob != null && !lane.working.isEmpty())
                capacity = Math.max(capacity, required(lane, lane.cachedJob));
        }
        return capacity;
    }

    private int required(Lane lane, Job job) {
        if (!station.usesChemicalUpgrades() || job.cost == 0) return job.cost;
        long total = (long)job.time * SCALE;
        long done = Math.min(total, (long)lane.progress * SCALE + lane.fraction);
        // A late upgrade only affects the remaining work. Swapping it into a nearly complete
        // factory cannot reprice the previous 199 ticks. Older saves used the base cost.
        long paid = lane.pricedWork < 0 ? done * job.cost : lane.pricedWork;
        long price = paid + (total - done) * chemicalPrice(job.cost);
        return Math.clamp((price + total / 2) / total, 1, 10 * job.cost);
    }

    private long bufferCeiling() {
        // After removing upgrades retain surplus JE, refusing deposits until the surplus has been spent.
        if (restoringEnergy) return Long.MAX_VALUE;
        return Math.max(energy.getAmount(), rates().capacity(station.capacity() * lanes.length));
    }

    public SimpleEnergyStorage energy() { return energy; }
    public int progress() { return progress(0); }
    public int progress(int lane) { return lanes[lane].progress; }
    public int inputSlot(int lane) { return workshop.inputs[lane]; }
    public int outputSlot(int lane) { return workshop.outputs[lane]; }
    public boolean autoSort() { return autoSort; }
    void toggleSort() {
        autoSort = !autoSort;
        setChanged();
    }
    public int stored(Infusion material) { return stored[material.ordinal()]; }
    public Status status() { return status; }

    void tick(ServerLevel level, BlockState state) {
        Status next;
        if (!JugcraftConfig.isFeatureEnabled("machines")) next = Status.DISABLED;
        else if (ports.paused(level)) next = Status.PAUSED;
        else {
            if (ports.ejecting()) ports.eject(level);
            if (tank != null) next = runFuel(level, false);
            else if (station == Station.HEAT) next = generate(level, false);
            else next = runLanes(level, false);
        }
        if (next == Status.PAUSED || next == Status.DISABLED) generation = 0;
        if (next != status || state.getValue(BlockStateProperties.LIT) != (next == Status.RUNNING)) {
            status = next;
            if (state.getValue(BlockStateProperties.LIT) != (next == Status.RUNNING)) {
                level.setBlock(worldPosition, state.setValue(BlockStateProperties.LIT, next == Status.RUNNING), 2);
            }
        }
    }

    private int generationOutput() {
        return station == Station.GAS ? station.capacity() : 800;
    }

    private Status runFuel(ServerLevel level, boolean extra) {
        if (!extra && energy.getAmount() > 0) EnergyNetworks.pushToNeighbors(level, worldPosition, energy, generationOutput(), ports.generationSides());
        generation = 0;
        int room = (int) (energy.getCapacity() - energy.getAmount());
        if (room == 0) return Status.FULL;
        var fuel = getItem(INPUT);
        boolean blocked = tank.unload(fuel);
        boolean solid = station == Station.BIO && (fuel.is(Juganism.bioFuel) || fuel.is(Juganism.bioFuelBlock));
        if (burn == 0 && solid && room >= GeneratorFuel.BIO_RATE) {
            int units = fuel.is(Juganism.bioFuelBlock) ? GeneratorFuel.BLOCK_UNITS : 1;
            fuel.shrink(1);
            fuelLength = burn = units * GeneratorFuel.BIO_TICKS;
        }
        if (burn > 0) {
            if (room < GeneratorFuel.BIO_RATE) return Status.FULL;
            generation = GeneratorFuel.BIO_RATE;
            burn--;
        } else {
            generation = tank.generate(room);
        }
        if (generation > 0) {
            energy.setAmount(energy.getAmount() + generation);
            setChanged();
            return Status.RUNNING;
        }
        if (blocked) return Status.OUTPUT_FULL;
        if (solid) return Status.FULL;
        return fuel.isEmpty() ? Status.IDLE : Status.WRONG_ITEM;
    }

    /** One fuel unit lasts one tick. Reuse the server's furnace fuels and return containers separately. */
    private Status generate(ServerLevel level, boolean extra) {
        if (!extra && energy.getAmount() > 0) EnergyNetworks.pushToNeighbors(level, worldPosition, energy, generationOutput(), ports.generationSides());
        // Stagger the six inexpensive heat checks. Never request a chunk outside this workshop.
        if (!extra && (generationSeen < 0 || ((level.getGameTime() + worldPosition.asLong()) % 20L) == 0)) {
            generationSeen = Juganism.recipeGeneration;
            passive = level.dimension().equals(Level.NETHER) ? 100 : 0;
            for (Direction face : SIDES) {
                BlockPos neighbor = worldPosition.relative(face);
                if (level.hasChunkAt(neighbor) && level.getFluidState(neighbor).is(FluidTags.LAVA)) passive += 30;
            }
        }
        generation = 0;
        int room = (int) (energy.getCapacity() - energy.getAmount());
        if (room == 0) return Status.FULL;
        generation = extra ? 0 : Math.min(room, passive);
        boolean blocked = false;
        if (room - generation >= GENERATION) {
            ItemStack fuel = getItem(INPUT);
            if (burn == 0 && !fuel.isEmpty() && acceptsFuel(fuel)) {
                int ticks = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime,
                        getLootContext(level), 0) / 20;
                var remainder = fuel.getItem().getCraftingRemainder();
                ItemStack left = remainder == null ? ItemStack.EMPTY : remainder.create();
                if (ticks > 0 && fits(OUTPUT, left)) {
                    fuel.shrink(1);
                    give(OUTPUT, left);
                    fuelLength = burn = Math.min(ticks, 32_767);
                } else blocked = ticks > 0;
            }
            if (burn > 0) {
                burn--;
                generation += GENERATION;
            }
        }
        if (generation > 0) {
            energy.setAmount(energy.getAmount() + generation);
            setChanged();
            return Status.RUNNING;
        }
        if (blocked) return Status.OUTPUT_FULL;
        if (room < GENERATION) return Status.FULL;
        return getItem(INPUT).isEmpty() ? Status.IDLE : Status.WRONG_ITEM;
    }

    public static boolean acceptsFuel(ItemStack stack) { return stack.has(DataComponents.COOKING_FUEL); }

    private Status runLanes(ServerLevel level, boolean extra) {
        // A parked factory only needs one pass over its input slots. On the first
        // empty tick after a job or reload, still clear any paid work and UI state.
        boolean pulse = ports.pulsed();
        int active = ports.pulseLanes();
        if (pulse) {
            if (!extra && ports.rising(level)) {
                if (autoSort && lanes.length > 1) spread(level);
                // One operation per occupied lane. Further edges cannot queue extra jobs on a busy lane.
                for (int i = 0; i < lanes.length; i++)
                    if (!getItem(inputSlot(i)).isEmpty()) active |= 1 << i;
                ports.arm(active);
            }
            if (active == 0) return Status.NEED_PULSE;
        } else if (status == Status.IDLE && idleLanes()) return Status.IDLE;
        if (station.sharedItems()) reservedItems = reservedThird = 0;
        else if (station.usesFeed() || station == Station.PLANTER) java.util.Arrays.fill(reserved, 0);
        if (!pulse && !extra && autoSort && lanes.length > 1 && ((level.getGameTime() + worldPosition.asLong()) % 10L) == 0)
            spread(level);
        var rates = rates();
        int usage = rates.usage(station.usage());
        Status overall = Status.IDLE;
        for (int i = 0; i < lanes.length; i++) {
            Lane lane = lanes[i];
            if (pulse && (active & (1 << i)) == 0) {
                lane.status = Status.NEED_PULSE;
                continue;
            }
            lane.status = process(level, lane, inputSlot(i), outputSlot(i), rates, usage);
            // An output jam or missing power/feed holds the same order. Empty or invalid inputs cancel it.
            if (pulse && (lane.status == Status.IDLE || lane.status == Status.WRONG_ITEM
                    || lane.status == Status.RUNNING && lane.working.isEmpty())) active &= ~(1 << i);
            if (overall == Status.IDLE || lane.status == Status.RUNNING) overall = lane.status;
        }
        if (pulse) ports.arm(active);
        // The lanes share a block entity. Mark a paid tick once even when nine lanes advance.
        if (overall == Status.RUNNING) setChanged();
        return overall;
    }

    /** Only production advances. Never replay world ticks, lava heat, distribution or cable transfers. */
    @Override public int accelerate(ServerLevel level, int limit) {
        if (isRemoved() || status != Status.RUNNING || ports.paused(level)) return 0;
        int done = 0;
        while (done < limit) {
            if (tank != null || station == Station.HEAT) {
                int visible = generation;
                Status ran = tank == null ? generate(level, true) : runFuel(level, true);
                generation = visible;
                if (ran != Status.RUNNING) break;
                done++;
                // Burn already committed solid fuel as one batch. Keep variable-rate tank fuels on their own curve.
                if (burn > 0 && done < limit) {
                    int rate = tank == null ? GENERATION : GeneratorFuel.BIO_RATE;
                    int ticks = (int)Math.min(Math.min(burn, limit - done),
                            (energy.getCapacity() - energy.getAmount()) / rate);
                    burn -= ticks;
                    done += ticks;
                    energy.setAmount(energy.getAmount() + (long)ticks * rate);
                }
            } else {
                // An unfunded probe must not convert the next infusion feed into stored credit.
                if (energy.getAmount() < rates().usage(station.usage())) break;
                if (runLanes(level, true) != Status.RUNNING) break;
                done++;
                if (done < limit) done += coast(limit - done);
            }
        }
        return done;
    }

    /** Skip identical paid ticks only up to the next completion. Always run the actual recipe
     *  code at a boundary so shared chemical reservations, RNG and output limits stay intact. */
    private int coast(int limit) {
        var rates = rates();
        int draw = 0;
        long advance = limit;
        for (Lane lane : lanes) {
            if (lane.status != Status.RUNNING) {
                if (lane.status != Status.IDLE && lane.status != Status.NEED_PULSE) return 0;
                continue;
            }
            Job job = lane.cachedJob;
            if (job == null || lane.working.isEmpty()) return 0;
            long step = job.step(rates);
            long left = lane.left(job);
            advance = Math.min(advance, (left - 1) / step);
            draw += rates.usage(station.usage());
        }
        if (draw <= 0) return 0;
        advance = Math.min(advance, energy.getAmount() / draw);
        if (advance <= 0) return 0;
        for (Lane lane : lanes) if (lane.status == Status.RUNNING) {
            Job job = lane.cachedJob;
            long work = advance * job.step(rates);
            if (station.usesChemicalUpgrades()) lane.pricedWork += work * chemicalPrice(job.cost);
            work += lane.fraction;
            lane.progress += (int)(work / SCALE);
            lane.fraction = (int)(work % SCALE);
        }
        energy.setAmount(energy.getAmount() - advance * draw);
        return (int)advance;
    }

    private boolean idleLanes() {
        for (int i = 0; i < lanes.length; i++) {
            if (!getItem(inputSlot(i)).isEmpty() || !lanes[i].working.isEmpty() || lanes[i].progress != 0)
                return false;
        }
        return true;
    }

    /** Spread only whole operations to empty, usable lanes. Do not steal a paid batch or combine unlike items. */
    private void spread(ServerLevel level) {
        for (int dest = 0; dest < lanes.length; dest++) {
            if (!getItem(inputSlot(dest)).isEmpty()) continue;
            int best = -1, runs = 1, perRun = 0;
            for (int source = 0; source < lanes.length; source++) {
                ItemStack stack = getItem(inputSlot(source));
                if (stack.getCount() < 2) continue;
                Job job = jobFor(level, lanes[source], stack);
                if (job != null && stack.getCount() / job.count > runs && outputsFit(outputSlot(dest), job)) {
                    best = source;
                    perRun = job.count;
                    runs = stack.getCount() / job.count;
                }
            }
            if (best >= 0) {
                items.set(inputSlot(dest), getItem(inputSlot(best)).split((runs / 2) * perRun));
                setChanged();
            }
        }
    }

    private boolean outputsFit(int slot, Job job) {
        // Paired output slots are adjacent, including on upgraded factories.
        return fits(slot, job.result) && (job.secondary.isEmpty() || fits(slot + 1, job.secondary));
    }

    private static final Map<RecipeManager, Map<Station, Map<Item, List<Job>>>> INFUSIONS = new WeakHashMap<>();

    static void invalidateInfusions() { INFUSIONS.clear(); }

    private static Map<Item, List<Job>> infusions(RecipeManager recipes, Station station) {
        var type = station == Station.INFUSER ? WorkshopRecipe.INFUSING : WorkshopRecipe.COMPRESSING;
        Map<Item, List<Job>> index = new IdentityHashMap<>();
        for (var holder : recipes.getRecipes()) {
            if (!(holder.value() instanceof WorkshopRecipe recipe) || recipe.getType() != type) continue;
            var row = new Job(holder.id().identifier().toString(), recipe.count, recipe.output().create(),
                    recipe.ticks, recipe.material, recipe.units);
            recipe.input().items().forEach(item -> index.computeIfAbsent(item.value(), key -> new ArrayList<>()).add(row));
        }
        // Preserve copper's starter recipe when the feed slot and chemical buffers are empty.
        index.values().forEach(rows -> rows.sort(java.util.Comparator.comparingInt((Job job) -> job.infusion.ordinal())
                .thenComparing(Job::id)));
        return index;
    }

    private @Nullable Job infusionJob(ServerLevel level, ItemStack input, String working) {
        var recipes = level.getServer().getRecipeManager();
        var options = INFUSIONS.computeIfAbsent(recipes, ignored -> new java.util.EnumMap<>(Station.class))
                .computeIfAbsent(station, kind -> infusions(recipes, kind)).get(input.getItem());
        if (options == null) return null;
        if (options.size() == 1) return options.getFirst();
        // Dirt and copper accept two different infusions. Finish a paid operation with its
        // original charge even when the last solid feed has already entered the buffer.
        if (!working.isEmpty()) for (var row : options) if (working.equals(row.id)) return row;
        var feed = Infusion.of(getItem(FEED));
        for (var row : options) if (row.infusion == feed) return row;
        for (var row : options) if (stored(row.infusion) - reserved[row.infusion.ordinal()] >= row.cost) return row;
        for (var row : options) if (stored(row.infusion) > 0) return row;
        return options.getFirst();
    }

    private @Nullable Job jobFor(ServerLevel level, Lane lane, ItemStack input) {
        if (station == Station.INFUSER || station == Station.COMPRESSOR) {
            // A feed change can select a different recipe with the same input. Resolve it each
            // time and publish the chosen duration, material and cost to both menu layouts.
            lane.cachedJob = infusionJob(level, input, lane.working);
            return lane.cachedJob;
        }
        // Changes in count alone do not invalidate the recipe cache.
        var extra = station.sharedItems() ? getItem(FEED) : ItemStack.EMPTY;
        var third = thirdInput();
        if (lane.generationSeen != Juganism.recipeGeneration
                || !ItemStack.isSameItemSameComponents(input, lane.checkedInput)
                || !ItemStack.isSameItemSameComponents(extra, lane.checkedExtra)
                || !ItemStack.isSameItemSameComponents(third, lane.checkedThird)) {
            lane.checkedInput = input.copyWithCount(1);
            lane.checkedExtra = extra.copyWithCount(1);
            lane.checkedThird = third.copyWithCount(1);
            lane.generationSeen = Juganism.recipeGeneration;
            lane.cachedJob = find(level, input);
        }
        return lane.cachedJob;
    }

    private Status process(ServerLevel level, Lane lane, int inputSlot, int outputSlot, WorkshopUpgrades.Rates rates, int usage) {
        ItemStack input = getItem(inputSlot);
        if (input.isEmpty()) {
            lane.cachedJob = null;
            lane.checkedInput = ItemStack.EMPTY;
            lane.checkedExtra = lane.checkedThird = ItemStack.EMPTY;
            resetWork(lane);
            return Status.IDLE;
        }
        Job job = jobFor(level, lane, input);
        if (job == null) {
            if (station.sharedItems() && CombiningRecipe.index(level, station).main(input)) {
                // A temporarily missing partner pauses a paid batch. A different valid pair
                // gets its own ID and must start from zero when it is selected.
                return getItem(FEED).isEmpty() || station == Station.PRESSER && thirdInput().isEmpty()
                        ? Status.NEED_CHARGE : Status.WRONG_FEED;
            }
            resetWork(lane);
            return Status.WRONG_ITEM;
        }
        if (!lane.working.equals(job.id)) resetWork(lane);
        if (input.getCount() < job.count) return Status.NEED_ITEM;
        if (!outputsFit(outputSlot, job)) return Status.OUTPUT_FULL;
        int required = required(lane, job);
        int material = job.infusion.ordinal();
        if (station.sharedItems()) {
            if (getItem(FEED).getCount() - reservedItems < required
                    || thirdInput().getCount() - reservedThird < job.thirdCost) return Status.NEED_CHARGE;
        } else if (stored[material] - reserved[material] < required) {
            // Never turn solid feed into more credit than this buffer can save and synchronize.
            // Earlier lanes finish first when one accelerated batch needs the entire reserve.
            if (station.usesChemicalUpgrades() && reserved[material] + required > 10_000)
                return Status.NEED_CHARGE;
            if (station == Station.PLANTER || station == Station.COMPRESSOR && job.infusion != Infusion.OSMIUM)
                return Status.NEED_CHARGE;
            ItemStack feed = getItem(FEED);
            if (feed.isEmpty()) return Status.NEED_CHARGE;
            int value = job.infusion.value(feed);
            if (value == 0) return Status.WRONG_FEED;
            // Finish funding this operation before visiting the next lane. Otherwise
            // lane two can borrow the first lane's partial payment for a single tick.
            int missing = required - (stored[material] - reserved[material]);
            int count = Math.min(feed.getCount(), Math.ceilDiv(missing, value));
            stored[material] += count * value;
            feed.shrink(count);
            setChanged();
            if (stored[material] - reserved[material] < required) return Status.NEED_CHARGE;
        }
        if (energy.getAmount() < usage) return Status.NO_POWER;
        energy.setAmount(energy.getAmount() - usage);
        lane.working = job.id;
        long step = job.step(rates);
        if (station.usesChemicalUpgrades()) {
            if (lane.pricedWork < 0) lane.pricedWork = ((long)lane.progress * SCALE + lane.fraction) * job.cost;
            lane.pricedWork += step * chemicalPrice(job.cost);
        }
        long work = lane.fraction + step;
        lane.progress += (int) (work / SCALE);
        lane.fraction = (int) (work % SCALE);
        if (lane.progress >= job.time) {
            if (station != Station.REPLICATOR) input.shrink(job.count);
            if (station.sharedItems()) {
                if (station != Station.STAMPER) getItem(FEED).shrink(required);
                if (job.thirdCost != 0) thirdInput().shrink(job.thirdCost);
            } else stored[material] -= required;
            if (station != Station.RECYCLER || level.getRandom().nextFloat() < job.chance)
                give(outputSlot, job.result.copy());
            // Roll only after both slots fit and the operation has irrevocably paid.
            if (!job.secondary.isEmpty() && (job.chance >= 1 || level.getRandom().nextFloat() < job.chance))
                give(outputSlot + 1, job.secondary.copy());
            lane.progress = lane.fraction = 0;
            lane.pricedWork = 0;
            lane.working = "";
        } else {
            // Later lanes cannot start with the same feed units. Commit only on output.
            if (station.sharedItems()) {
                if (station != Station.STAMPER) reservedItems += required;
                reservedThird += job.thirdCost;
            } else reserved[material] += required;
        }
        return Status.RUNNING;
    }

    private void resetWork(Lane lane) {
        if (lane.progress == 0 && lane.working.isEmpty()) return;
        lane.progress = lane.fraction = 0;
        lane.pricedWork = 0;
        lane.working = "";
        setChanged();
    }

    private ItemStack thirdInput() { return station == Station.PRESSER ? getItem(THIRD) : ItemStack.EMPTY; }

    private @Nullable Job find(ServerLevel level, ItemStack input) {
        if (station == Station.REPLICATOR) {
            int cost = Replication.price(input);
            if (cost == 0) return null;
            var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.getItem());
            return new Job("replicate/" + key, 1, new ItemStack(input.getItem()), Replication.TICKS, Infusion.UU, cost);
        }
        if (station.sharedItems()) {
            var row = CombiningRecipe.index(level, station).match(input, getItem(FEED), thirdInput());
            if (row == null) return null;
            var recipe = row.recipe();
            return new Job(row.id(), recipe.count(), recipe.result().create(), recipe.ticks(),
                    Infusion.NONE, recipe.extra().count(), ItemStack.EMPTY, 0, recipe.third().isPresent() ? recipe.third().get().count() : 0);
        }
        if (station == Station.INFUSER || station == Station.COMPRESSOR) return infusionJob(level, input, "");
        var recipes = level.getServer().getRecipeManager();
        var probe = new SingleRecipeInput(input.copyWithCount(input.getMaxStackSize()));
        if (station == Station.SMELTER) {
            return recipes.getRecipeFor(RecipeType.SMELTING, probe, level)
                    .map(h -> new Job(h.id().identifier().toString(), 1,
                            h.value().assemble(new SingleRecipeInput(input.copyWithCount(1))), SMELTING_TICKS, Infusion.NONE, 0))
                    .orElse(null);
        }
        if (station == Station.CRUSHER) {
            // Some legacy jobs make different dust from the same input. Keep both outputs deterministic.
            var compact = recipes.getRecipeFor(WorkshopRecipe.CRUSHING, probe, level);
            if (compact.isPresent()) return workshopJob(compact.get());
            return recipes.getRecipeFor(MachineRecipeTypes.single(MachineKind.CRUSHER), probe, level)
                    .filter(h -> h.value().byproducts().isEmpty() && h.value().minimumHeat() == 0)
                    .map(h -> new Job(h.id().identifier().toString(), h.value().inputCount(), h.value().output().create(),
                            200, Infusion.NONE, 0)).orElse(null);
        }
        var type = switch (station) {
            case LATHE -> WorkshopRecipe.LATHING;
            case ROLLING_MILL -> WorkshopRecipe.ROLLING;
            case PLANTER -> WorkshopRecipe.PLANTING;
            case RECYCLER -> WorkshopRecipe.RECYCLING;
            case SAWMILL -> WorkshopRecipe.SAWING;
            case PURIFIER -> WorkshopRecipe.PURIFYING;
            case INJECTOR -> WorkshopRecipe.INJECTING;
            default -> WorkshopRecipe.ENRICHING;
        };
        return recipes.getRecipeFor(type, probe, level).map(WorkshopEntity::workshopJob).orElse(null);
    }

    private static Job workshopJob(net.minecraft.world.item.crafting.RecipeHolder<WorkshopRecipe> holder) {
        var job = holder.value();
        var by = job.secondary.orElse(null);
        boolean enabled = by != null && by.enabled() && by.chance() > 0;
        return new Job(holder.id().identifier().toString(), job.count, job.output().create(),
                job.ticks, job.material, job.units, enabled ? by.result().create() : ItemStack.EMPTY,
                enabled ? by.chance() : job.chance, 0);
    }

    boolean fits(int slot, ItemStack result) {
        if (result.isEmpty()) return true;
        ItemStack held = getItem(slot);
        return (held.isEmpty() || ItemStack.isSameItemSameComponents(held, result))
                && held.getCount() + result.getCount() <= getMaxStackSize(result);
    }

    void give(int slot, ItemStack result) {
        if (result.isEmpty()) return;
        if (getItem(slot).isEmpty()) items.set(slot, result);
        else getItem(slot).grow(result.getCount());
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (tank != null) return slot == INPUT && GeneratorFuel.accepts(station, stack);
        if (station == Station.HEAT) return slot == INPUT && acceptsFuel(stack);
        if (station.sharedItems() && level instanceof ServerLevel server) {
            var index = CombiningRecipe.index(server, station);
            if (slot == FEED || station == Station.PRESSER && slot == THIRD) {
                var extra = slot == FEED ? stack : getItem(FEED);
                var third = slot == THIRD ? stack : thirdInput();
                boolean empty = true;
                for (int input : workshop.inputs) {
                    var main = getItem(input);
                    if (main.isEmpty()) continue;
                    if (index.accepts(main, extra, third)) return true;
                    empty = false;
                }
                return empty && index.accepts(ItemStack.EMPTY, extra, third);
            }
            for (int input : workshop.inputs)
                if (slot == input) return index.accepts(stack, getItem(FEED), thirdInput());
            return false;
        }
        if (station.usesFeed() && slot == FEED) return station.acceptsFeed(stack);
        if (!(level instanceof ServerLevel server)) return false;
        for (int i = 0; i < lanes.length; i++) {
            if (inputSlot(i) != slot) continue;
            Lane lane = lanes[i];
            if (lane.generationSeen == Juganism.recipeGeneration && ItemStack.isSameItemSameComponents(stack, lane.checkedInput))
                return lane.cachedJob != null;
            return find(server, stack) != null;
        }
        return false;
    }

    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return side == null ? workshop.all : slotsFor(ports.role(side));
    }

    int[] slotsFor(WorkshopPorts.Role role) {
        return switch (role) {
            case INPUT -> workshop.inputs;
            case OUTPUT -> workshop.outputs;
            case PRIMARY -> workshop.primaryOutputs;
            case BYPRODUCT -> workshop.byproducts;
            case FEED -> station == Station.PRESSER ? PRESS_FEEDS : SIDE;
            case SECOND -> SIDE;
            case THIRD -> PRESS_THIRD;
            case CLOSED -> NONE;
        };
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        for (int allowed : getSlotsForFace(side)) if (allowed == slot) return canPlaceItem(slot, stack);
        return false;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        var role = side == null ? WorkshopPorts.Role.OUTPUT : ports.role(side);
        if (!role.output()) return false;
        for (int output : slotsFor(role)) if (output == slot) return true;
        return false;
    }

    @Override protected Component getDefaultName() { return workshop.getName(); }
    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }

    // Only queried while a menu is open. Use the same fractional step as process() and coast().
    // Processor menus reuse the three generator-only fields for one total and the lane count.
    private int workField(int index) {
        if (status == Status.PAUSED || status == Status.DISABLED || status == Status.NEED_PULSE || status == Status.IDLE)
            return 0;
        if (index == 7) {
            int jobs = 0;
            for (Lane lane : lanes) if (lane.pending()) jobs++;
            return jobs;
        }
        if (index == 6 && lanes.length == 1) return 0;
        var rates = rates();
        int ticks = 0;
        for (Lane lane : lanes) {
            Job job = lane.cachedJob;
            if (job != null && lane.pending())
                ticks += (int)Math.max(0, Math.ceilDiv(lane.left(job), job.step(rates)));
        }
        return index == 5 ? ticks & 0xffff : ticks >>> 16;
    }

    // Container data fields are signed shorts on the wire. Split JE so a full generator displays 160,000.
    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return fields(lanes.length); }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            if (!station.generator() && index >= 5 && index <= 7) return workField(index);
            if (index == DATA_COUNT - 1) return reagentCapacity(normalReserve());
            if (index == DATA_COUNT) return autoSort ? 1 : 0;
            if (index > DATA_COUNT) {
                int key = index - DATA_COUNT - 1;
                Lane lane = lanes[key / LANE_DATA];
                return switch (key % LANE_DATA) {
                    case 0 -> lane.progress;
                    case 1 -> lane.cachedJob == null ? 0 : lane.cachedJob.time;
                    case 2 -> (status == Status.PAUSED || status == Status.NEED_PULSE || status == Status.DISABLED ? status : lane.status).ordinal();
                    case 3 -> lane.cachedJob == null ? 0 : lane.cachedJob.infusion.ordinal();
                    case 4 -> lane.cachedJob == null ? 0 : required(lane, lane.cachedJob);
                    default -> lane.cachedJob == null ? 1 : lane.cachedJob.count;
                };
            }
            Job cachedJob = lanes[0].cachedJob;
            return switch (index) {
                case 0 -> (int) energy.getAmount() & 0xffff;
                case 1 -> (int) (energy.getAmount() >>> 16);
                case 2 -> tank == null ? progress() : tank.millibuckets();
                case 3 -> tank == null ? (cachedJob == null ? 0 : cachedJob.time) : tank.current().ordinal();
                case 4 -> status.ordinal();
                case 5 -> burn;
                case 6 -> fuelLength;
                case 7 -> generation & 0xffff;
                case 8 -> cachedJob == null ? 0 : cachedJob.infusion.ordinal();
                case 9 -> station.generator() ? generation >>> 16 : cachedJob == null ? 0 : required(lanes[0], cachedJob);
                case 10 -> cachedJob == null ? 1 : cachedJob.count;
                default -> stored[index - 11];
            };
        }
    };

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new WorkshopMenu(workshop, id, player, this, data);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ports.load(input.getIntOr("workshop_ports", 0));
        ports.loadControls(input.getIntOr("workshop_controls", 0));
        ports.restorePulse(input.getIntOr("workshop_pulse_lanes", 0));
        items = NonNullList.withSize(workshop.slots, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        if (!station.generator()) {
            // A tier installer inserts new processing lanes ahead of the module slots.
            // Older saves have no module slots and load without moving any ingredients.
            int previous = input.getIntOr("upgrade_start", -1);
            if (previous >= station.slots() && previous + 1 < workshop.speedSlot()) {
                // Move from the end in case the old and new slot ranges overlap.
                if (station.usesChemicalUpgrades() && items.get(previous + 2).is(Juganism.chemicalUpgrade))
                    items.set(workshop.chemicalSlot(), items.set(previous + 2, ItemStack.EMPTY));
                items.set(workshop.energySlot(), items.set(previous + 1, ItemStack.EMPTY));
                items.set(workshop.speedSlot(), items.set(previous, ItemStack.EMPTY));
            }
        }
        restoringEnergy = true;
        energy.setAmount(input.getLongOr("energy", 0));
        restoringEnergy = false;
        if (tank != null) tank.load(input);
        fuelLength = Math.clamp(input.getIntOr("fuel_length", 0), 0, 32_767);
        burn = Math.clamp(input.getIntOr("burn", 0), 0, fuelLength);
        autoSort = input.getBooleanOr("auto_sort", true);
        for (int i = 0; i < lanes.length; i++) {
            String suffix = i == 0 ? "" : "_" + i;
            Lane lane = lanes[i] = new Lane();
            lane.working = input.getStringOr("job" + suffix, "");
            lane.progress = Math.clamp(input.getIntOr("progress" + suffix, 0), 0, 32_766);
            lane.fraction = Math.clamp(input.getIntOr("fraction" + suffix, 0), 0, SCALE - 1);
            if (station.usesChemicalUpgrades() && !lane.working.isEmpty())
                lane.pricedWork = Math.clamp(input.getLongOr("priced_work" + suffix, -1), -1L, 10_000L * SCALE * 32_766L);
        }
        for (Infusion material : MATERIALS) {
            if (station.acceptsMaterial(material)) {
                // A final block can overpay the last lane by almost a block's worth.
                int remainder = material.fuels.stream().mapToInt(Infusion.Feed::units).max().orElse(1) - 1;
                stored[material.ordinal()] = Math.clamp(input.getIntOr("stored_" + material.id, 0), 0,
                        (station.usesChemicalUpgrades() ? 10_000 : normalReserve()) + remainder);
            }
        }
        generationSeen = -1;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (ports.save() != 0) output.putInt("workshop_ports", ports.save());
        if (ports.controls() != 0) output.putInt("workshop_controls", ports.controls());
        if (ports.pulseLanes() != 0) output.putInt("workshop_pulse_lanes", ports.pulseLanes());
        ContainerHelper.saveAllItems(output, items);
        if (!station.generator()) output.putInt("upgrade_start", workshop.speedSlot());
        output.putLong("energy", energy.getAmount());
        if (tank != null) tank.save(output);
        if (station.generator()) {
            output.putInt("burn", burn);
            output.putInt("fuel_length", fuelLength);
        }
        if (!autoSort) output.putBoolean("auto_sort", false);
        for (int i = 0; i < lanes.length; i++) {
            Lane lane = lanes[i];
            if (lane.working.isEmpty()) continue;
            String suffix = i == 0 ? "" : "_" + i;
            output.putString("job" + suffix, lane.working);
            output.putInt("progress" + suffix, lane.progress);
            if (lane.fraction > 0) output.putInt("fraction" + suffix, lane.fraction);
            if (lane.pricedWork > 0) output.putLong("priced_work" + suffix, lane.pricedWork);
        }
        for (Infusion material : MATERIALS) {
            if (stored(material) > 0) output.putInt("stored_" + material.id, stored(material));
        }
    }
}
