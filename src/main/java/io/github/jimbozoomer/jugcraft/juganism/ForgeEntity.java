package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.EngineeringForge.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** One paid plan per line. Reserve against the same live balances before spending any JE.
 * The input and all supplies change together at completion. Stopped machines sleep until woken. */
public final class ForgeEntity extends BaseContainerBlockEntity implements OverclockWork, WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    static final Codec<List<Integer>> SETTINGS = Codec.INT.listOf(0, 32);
    private static final int SCALE = 12_000_000;
    private static final int WARMUP = 4_800;
    private static final Direction[] SIDES = Direction.values();
    private static final int OFF = 0, INPUT = 1, EXTRA = 2, OUTPUT = 3, BATTERY = 4, BOTH = 5;
    private static final String[] MODE = {"Off", "Input", "Supplies", "Output", "Battery", "Input and output"};
    private final int[][] slots;
    private final int[] sides = new int[6];
    private final int[] balances = new int[4], available = new int[4];
    private final int[] progress, increments;
    private final ForgeRecipes.Job[] active;
    private final ForgeRecipes recipes;
    private NonNullList<ItemStack> items;
    public final EngineeringForge forge;
    public final SimpleEnergyStorage energy;
    final Storage<FluidVariant> inlet;
    private boolean restoring, distribute, processing;
    private int desired, working, draw, status;
    private long lastBeam = -1, nextSound;
    private int streak, strength;
    static final int IDLE = 0, RUNNING = 1, BLOCKED = 2, NO_POWER = 3, AT_TARGET = 4, MISSING = 5;

    ForgeEntity(BlockPos pos, BlockState state) {
        super(Juganism.forgeType, pos, state);
        forge = (EngineeringForge)state.getBlock();
        recipes = ForgeRecipes.of(forge.circuit);
        items = NonNullList.withSize(forge.size(), ItemStack.EMPTY);
        desired = forge.tiers;
        progress = new int[forge.lines];
        increments = new int[forge.lines];
        active = new ForgeRecipes.Job[forge.lines];
        var front = state.getValue(HORIZONTAL_FACING);
        sides[front.getOpposite().ordinal()] = BATTERY;
        sides[front.getCounterClockWise().ordinal()] = OUTPUT;
        sides[front.getClockWise().ordinal()] = forge.circuit ? EXTRA : INPUT;
        sides[Direction.UP.ordinal()] = forge.circuit ? INPUT : EXTRA;
        if (forge.circuit) sides[Direction.DOWN.ordinal()] = OUTPUT;
        slots = new int[][] { {}, IntStream.range(0, forge.lines).map(EngineeringForge::input).toArray(),
                IntStream.range(0, forge.cells).toArray(), IntStream.range(0, forge.lines).map(EngineeringForge::output).toArray(),
                {POWER}, IntStream.range(FIRST, forge.size()).toArray() };
        // A charged cube in a factory recipe may contain more JE than the new buffer.
        // Retain that surplus until spent. New JE enters only below the normal ceiling.
        energy = new SimpleEnergyStorage(Integer.MAX_VALUE, 10_000L * forge.lines, 0, this::setChanged,
                () -> restoring ? Integer.MAX_VALUE : rates().capacity(forge.capacity));
        var ports = new ArrayList<WorkshopGasInlet>();
        for (int i = 0; i < (forge.circuit ? 1 : 3); i++)
            ports.add(new WorkshopGasInlet(this, balances, forge.reservoir(i), FEEDS[i], i));
        inlet = new CombinedStorage<>(ports);
    }

    private WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getItem(SPEED), getItem(ECONOMY)); }
    private void charge(long amount) {
        restoring = true;
        try { energy.setAmount(amount); } finally { restoring = false; }
    }
    void configure(int target) {
        if (target > 0 && target <= forge.tiers) desired = target;
        else if (target == 0 && forge.lines > 1) distribute = !distribute;
        else return;
        setChanged();
    }
    String configure(Direction side) {
        int index = side.ordinal();
        sides[index] = (sides[index] + 1) % MODE.length;
        ItemNetworks.invalidate(level);
        setChanged();
        return MODE[sides[index]];
    }
    public int desired() { return desired; }
    public int balance(int cell) { return balances[cell]; }
    public int progress(int line) { return progress[line]; }
    public boolean distributes() { return distribute; }
    void wake() {
        if (!processing && level instanceof ServerLevel server && !isRemoved())
            server.scheduleTick(worldPosition, forge, 1);
    }
    @Override public void setChanged() { super.setChanged(); wake(); }

    void illuminate(long tick, int power) {
        if (tick != lastBeam) {
            streak = lastBeam == tick - 1 ? Math.min(WARMUP, streak + 1) : 1;
            lastBeam = tick;
            strength = power;
        } else strength = Math.max(strength, power);
    }
    int bonus(long now) { return now - lastBeam > 1 ? 0 : streak * strength * 50 / WARMUP; }

    /** Move only whole charges into their own reservoirs. A named item stays in the player's inventory. */
    private boolean refill() {
        boolean changed = false;
        for (int i = 0; i < forge.cells; i++) {
            ItemStack stack = getItem(i);
            int amount = forge.units(i, stack);
            if (amount <= 0) continue;
            int n = Math.min(stack.getCount(), (forge.reservoir(i) - balances[i]) / amount);
            if (n > 0) {
                balances[i] += amount * n;
                stack.shrink(n);
                changed = true;
            }
        }
        ItemStack battery = getItem(POWER);
        long amount = Math.min(Chargeable.energy(battery), energy.getCapacity() - energy.getAmount());
        if (amount > 0 && battery.getItem() instanceof EnergyItems.Reservoir && Chargeable.drain(battery, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            changed = true;
        }
        return changed;
    }

    /** Never redistribute a paid line. Split a large idle stack across free lines before starting work. */
    private boolean spread() {
        boolean moved = false;
        for (int i = 0; i < forge.lines; i++) {
            if (!getItem(input(i)).isEmpty() || active[i] != null) continue;
            ItemStack biggest = ItemStack.EMPTY;
            for (int other = 0; other < forge.lines; other++) {
                ItemStack stack = getItem(input(other));
                if (stack.getCount() > Math.max(1, biggest.getCount()) && recipes.find(stack, desired) != null)
                    biggest = stack;
            }
            if (biggest.isEmpty()) break;
            items.set(input(i), biggest.split(biggest.getCount() / 2));
            moved = true;
        }
        return moved;
    }

    void run(ServerLevel world) {
        advance(world, false);
    }

    /** Laser warmup uses real world time. An extra production pass never ejects, schedules or refills power. */
    @Override public int accelerate(ServerLevel world, int limit) {
        if (processing || working == 0) return 0;
        int done = 0;
        while (done < limit && advance(world, true)) {
            done++;
            if (done == limit) break;
            int repeat = (int)Math.min(limit - done, energy.getAmount() / draw);
            int continuing = 0;
            for (int i = 0; i < active.length; i++) {
                if (active[i] == null && getItem(input(i)).isEmpty()) continue;
                continuing++;
                if (active[i] == null || increments[i] == 0) { repeat = 0; break; }
                repeat = Math.min(repeat, (SCALE - progress[i] - 1) / increments[i]);
            }
            if (repeat <= 0 || continuing != working) continue;
            for (int i = 0; i < active.length; i++) progress[i] += repeat * increments[i];
            processing = true;
            try { charge(energy.getAmount() - (long)repeat * draw); }
            finally { processing = false; }
            done += repeat;
        }
        return done;
    }

    private boolean advance(ServerLevel world, boolean extra) {
        if (isRemoved() || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        processing = true;
        boolean changed;
        boolean outputWaiting;
        try {
            changed = !extra && refill();
            if (!extra && distribute) changed |= spread();
            if (extra) Arrays.fill(increments, 0);
            var upgrades = rates();
            var now = world.getGameTime();
            long stored = energy.getAmount();
            int usage = upgrades.usage(100), boost = bonus(now);
            System.arraycopy(balances, 0, available, 0, 4);
            status = IDLE;
            draw = working = 0;
            for (int line = 0; line < forge.lines; line++) {
                ItemStack stack = getItem(input(line));
                ForgeRecipes.Job job = active[line];
                if (job != null && recipes.find(stack, job.target()) != job) {
                    active[line] = job = null;
                    progress[line] = 0;
                    changed = true;
                }
                if (stack.isEmpty()) continue;
                if (job == null) job = recipes.find(stack, desired);
                if (job == null) {
                    if (status == IDLE) status = AT_TARGET;
                    continue;
                }
                ItemStack out = getItem(output(line));
                if (!out.isEmpty() && (!out.is(job.result()) || !out.getComponentsPatch().isEmpty()
                        || out.getCount() + job.count() > out.getMaxStackSize())) {
                    status = BLOCKED;
                    continue;
                }
                int missing = 0;
                for (int c = 0; c < forge.cells; c++) {
                    if (available[c] < job.cost()[c]) { missing = MISSING + c; break; }
                }
                if (missing != 0) { status = missing; continue; }
                if (stored - draw < usage) { status = NO_POWER; continue; }
                for (int c = 0; c < forge.cells; c++) available[c] -= job.cost()[c];
                active[line] = job;
                working++;
                draw += usage;
                int ticks = upgrades.ticks(job.ticks());
                int step = (int)Math.ceilDiv((long)SCALE * (100 + boost), ticks * 100L);
                progress[line] += step;
                if (extra && progress[line] < SCALE) increments[line] = step;
                if (progress[line] < SCALE) continue;
                for (int c = 0; c < forge.cells; c++) balances[c] -= job.cost()[c];
                stack.shrink(1);
                if (out.isEmpty()) items.set(output(line), new ItemStack(job.result(), job.count()));
                else out.grow(job.count());
                active[line] = null;
                progress[line] = 0;
                if (now >= nextSound) {
                    nextSound = now + 10;
                    float volume = .36F * (1 - Math.min(4, getItem(MUFFLER).getCount()) * .25F);
                    if (volume > 0) world.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE,
                            SoundSource.BLOCKS, volume, forge.circuit ? 1.35F : .95F);
                }
            }
            if (working > 0) {
                status = RUNNING;
                charge(stored - draw);
                changed = true;
            }
            if (extra) {
                if (changed) super.setChanged();
                return working > 0;
            }
            var state = getBlockState();
            if (state.getValue(LIT) != (working > 0))
                world.setBlock(worldPosition, state.setValue(LIT, working > 0), Block.UPDATE_CLIENTS);
            outputWaiting = hasOutput();
            if (outputWaiting && (working == 0 || now % 10 == 0)) outputWaiting = eject(world);
            if (changed) super.setChanged();
        } finally {
            processing = false;
        }
        if (working > 0 || changed) wake();
        else if (outputWaiting) world.scheduleTick(worldPosition, forge, 20);
        return working > 0;
    }
    private boolean hasOutput() {
        for (int index : slots[OUTPUT]) if (!getItem(index).isEmpty()) return true;
        return false;
    }
    private boolean eject(ServerLevel world) {
        boolean connected = false;
        for (Direction side : SIDES) {
            int mode = sides[side.ordinal()];
            if (mode != OUTPUT && mode != BOTH) continue;
            var neighbor = worldPosition.relative(side);
            if (!world.hasChunkAt(neighbor) || world.getBlockState(neighbor).isAir()) continue;
            var storage = ItemStorage.SIDED.find(world, worldPosition, side);
            if (storage == null) continue;
            connected = true;
            if (ItemNetworks.push(world, worldPosition, side, storage, 64, Set.of(worldPosition)) > 0) {
                super.setChanged();
                if (!hasOutput()) { if (status == BLOCKED) world.scheduleTick(worldPosition, forge, 1); return false; }
            }
        }
        return connected;
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return forge.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return forge.accepts(slot, stack); }
    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return slots[side == null ? OFF : sides[side.ordinal()]];
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side != null) for (int index : getSlotsForFace(side)) if (index == slot) return forge.accepts(slot, stack);
        return false;
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        int mode = sides[side.ordinal()];
        if (mode == BATTERY) return slot == POWER && Chargeable.energy(stack) == 0;
        return (mode == OUTPUT || mode == BOTH) && slot >= FIRST && slot < forge.size() && (slot & 1) == 1;
    }
    @Override public boolean stillValid(Player player) {
        return super.stillValid(player) && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new ForgeMenu(forge, id, player, this, data);
    }

    static final int FIELDS = 13;
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> desired;
                case 1 -> distribute ? 1 : 0;
                case 2 -> status;
                case 3 -> working;
                case 4 -> (int)(energy.getAmount() & 65535);
                case 5 -> (int)(energy.getAmount() >> 16);
                case 6 -> draw & 65535;
                case 7 -> draw >> 16;
                case 8 -> level == null ? 0 : bonus(level.getGameTime());
                case 9, 10, 11, 12 -> balances[index - 9];
                default -> {
                    int line = (index - FIELDS) / 2;
                    yield ((index - FIELDS) & 1) == 0 ? progress[line] / (SCALE / 1000)
                            : active[line] == null ? 0 : active[line].target();
                }
            };
        }
        @Override public int getCount() { return FIELDS + 2 * forge.lines; }
        @Override public void set(int index, int value) {}
    };

    // The same slot numbers and settings prefix are kept at every tier. A larger frame adds empty pairs.
    private List<Integer> settings() {
        var values = new ArrayList<Integer>(12 + forge.lines * 2);
        values.add(desired);
        values.add(distribute ? 1 : 0);
        for (int amount : balances) values.add(amount);
        for (int mode : sides) values.add(mode);
        for (int i = 0; i < forge.lines; i++) {
            values.add(active[i] == null ? -1 : active[i].id());
            values.add(progress[i]);
        }
        return List.copyOf(values);
    }
    private void restore(List<Integer> values) {
        if (values.size() < 12) return;
        desired = Math.clamp(values.get(0), 1, forge.tiers);
        distribute = values.get(1) != 0 && forge.lines > 1;
        for (int i = 0; i < forge.cells; i++) balances[i] = Math.clamp(values.get(2 + i), 0, forge.reservoir(i));
        for (int i = 0; i < sides.length; i++) sides[i] = Math.clamp(values.get(6 + i), OFF, BOTH);
        Arrays.fill(active, null);
        Arrays.fill(progress, 0);
        for (int i = 0; i < forge.lines && 13 + i * 2 < values.size(); i++) {
            var job = ForgeRecipes.saved(values.get(12 + i * 2));
            if (job != null && job.target() <= forge.tiers && recipes.find(getItem(input(i)), job.target()) == job) {
                active[i] = job;
                progress[i] = Math.clamp(values.get(13 + i * 2), 0, SCALE - 1);
            }
        }
    }

    // The loot table copies inventory, settings and charge as components. Do not also spill them.
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {}
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putLong("je", energy.getAmount());
        out.store("forge", SETTINGS, settings());
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        charge(in.getLongOr("je", 0L));
        in.read("forge", SETTINGS).ifPresent(this::restore);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.forgeSettings, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        charge(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        restore(components.getOrDefault(Juganism.forgeSettings, List.of()));
        wake();
    }
}
