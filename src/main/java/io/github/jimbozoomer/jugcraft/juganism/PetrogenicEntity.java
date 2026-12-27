package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicRecipes.STEP;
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
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicBlock.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Each line pays proportional costs as it works. Carry each fractional mB and JE
 * into the next tick, including across a save, a speed change or a supply interruption. */
public final class PetrogenicEntity extends BaseContainerBlockEntity implements WorldlyContainer, ExtendedMenuProvider<BlockPos> {
    static final Codec<List<Integer>> SETTINGS = Codec.INT.listOf(0, 48);
    static final int OFF = 0, RUNNING = 1, WATER_SHORT = 2, LAVA_SHORT = 3, LOW_POWER = 4, FULL = 5, STOP = 6;
    static final int FIELDS = 12;
    private static final int[] NONE = {}, ONE = {FIRST};
    private static final int[] OUTPUTS = IntStream.range(FIRST, FIRST + 36).toArray();
    private static final class Line {
        int target = -1, progress, status, speed;
        final int[] credit = new int[3];
        void select(int id) {
            if (id == target) return;
            target = id;
            progress = speed = 0;
            status = OFF;
            java.util.Arrays.fill(credit, 0);
        }
        void stop(int reason) { status = reason; speed = 0; }

        // A credit of one full job duration would equal a whole mB or JE.
        int debit(int resource, int work, int cost, int total) {
            long numerator = (long)work * cost - credit[resource];
            int amount = (int)Math.ceilDiv(numerator, total);
            credit[resource] = (int)(amount * (long)total - numerator);
            return amount;
        }
    }

    public final PetrogenicBlock machine;
    public final SimpleEnergyStorage energy;
    private final Line[] lines;
    private final int[] fluids = new int[2];
    private final WorkshopGasInlet[] inputs;
    private final Storage<FluidVariant> combined;
    final WorldlyContainer[] outlets;
    private NonNullList<ItemStack> items;
    private boolean processing, restoring, anchored, powered, inverted;
    private int draw, first, nextOutput, renewed;
    private long nextSound;
    @Nullable UUID owner;

    PetrogenicEntity(BlockPos pos, BlockState state) {
        super(Juganism.petrogenicType, pos, state);
        machine = (PetrogenicBlock)state.getBlock();
        items = NonNullList.withSize(FIRST + machine.outputs, ItemStack.EMPTY);
        lines = new Line[machine.lines];
        java.util.Arrays.setAll(lines, i -> new Line());
        inputs = new WorkshopGasInlet[] {
            new WorkshopGasInlet(this, fluids, FluidVariant.of(Fluids.WATER), WATER),
            new WorkshopGasInlet(this, fluids, FluidVariant.of(Fluids.LAVA), LAVA)};
        combined = new CombinedStorage<>(List.of(inputs));
        energy = new SimpleEnergyStorage(machine.capacity * 10L, machine.capacity, 0, this::setChanged,
                () -> restoring ? machine.capacity * 10L : rates().capacity(machine.capacity));
        var facing = state.getValue(HORIZONTAL_FACING);
        outlets = machine.plant ? new WorldlyContainer[] {
            new Outlet(facing.getClockWise()), new Outlet(facing.getCounterClockWise())} : new WorldlyContainer[0];
    }
    private WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getItem(SPEED), getItem(ECONOMY)); }
    Storage<FluidVariant> inlet(int port) { return port == 2 ? combined : inputs[port]; }
    public int tank(int index) { return fluids[index]; }
    public int target(int index) { return lines[index].target; }
    public int progress(int index) { return lines[index].progress; }
    public int status(int index) { return lines[index].status; }
    public int count() {
        int count = 0;
        for (int i = FIRST; i < items.size(); i++) count += getItem(i).getCount();
        return count;
    }
    public void select(int line, int product) {
        if (line < -1 || line >= lines.length || product < -1 || product >= PetrogenicRecipes.ALL.size()) return;
        if (line == -1) for (Line row : lines) row.select(product);
        else lines[line].select(product);
        setChanged();
    }
    void toggle() { inverted = !inverted; setChanged(); }
    void wake() {
        if (!processing && level instanceof ServerLevel server && !isRemoved()) server.scheduleTick(worldPosition, machine, 1);
    }
    @Override public void setChanged() { super.setChanged(); wake(); }
    private void charge(long amount) {
        restoring = true;
        try { energy.setAmount(amount); } finally { restoring = false; }
    }

    private boolean refill() {
        boolean changed = false;
        for (int index = 0; index < 2; index++) {
            if (fluids[index] <= machine.tank - 1000 && getItem(HYDRO + index).isEmpty()
                    && machine.accepts(index, getItem(index))) {
                fluids[index] += 1000;
                items.set(index, new ItemStack(Items.BUCKET));
                changed = true;
            }
        }
        var battery = getItem(POWER);
        long amount = Math.min(Chargeable.energy(battery), energy.getCapacity() - energy.getAmount());
        if (amount > 0 && battery.getItem() instanceof EnergyItems.Reservoir && Chargeable.drain(battery, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            changed = true;
        }
        return changed;
    }

    private int synthesize(int index, int cost, int available) {
        var modules = getItem(HYDRO + index);
        if (!machine.accepts(HYDRO + index, modules)) return 0;
        int amount = Math.min(Math.min(modules.getCount(), 4) * 1000, Math.min(machine.tank - fluids[index], available / cost));
        fluids[index] += amount;
        return amount * cost;
    }

    private int slotFor(PetrogenicRecipes.Rock rock) {
        int empty = -1;
        for (int slot = FIRST; slot < items.size(); slot++) {
            var stack = getItem(slot);
            if (stack.isEmpty()) {
                if (empty == -1) empty = slot;
            } else if (stack.is(rock.item()) && stack.getComponentsPatch().isEmpty() && stack.getCount() < stack.getMaxStackSize())
                return slot;
        }
        return empty;
    }

    private void process(Line line, WorkshopUpgrades.Rates rates, int available) {
        if (line.target == -1) { line.stop(OFF); return; }
        var rock = PetrogenicRecipes.ALL.get(line.target);
        int slot = slotFor(rock);
        if (slot < 0) { line.stop(FULL); return; }
        int duration = rock.total();
        var stack = getItem(slot);
        int free = 64 - stack.getCount();
        int speed = (int)Math.round((machine.plant ? 2 : 1) * STEP / rates.duration());
        int work = Math.min(speed, duration * free - line.progress);
        int water = rock.liquid(WATER, machine.plant, rates);
        int lava = rock.liquid(LAVA, machine.plant, rates);
        int power = rock.energy(machine.plant, rates);
        int reason = RUNNING;
        for (int i = 0; i < 3; i++) {
            int reserve = i == POWER ? available : fluids[i];
            int cost = i == POWER ? power : i == WATER ? water : lava;
            long bound = (reserve * (long)duration + line.credit[i]) / cost;
            if (bound < work) {
                work = (int)bound;
                reason = WATER_SHORT + i;
            }
        }
        line.status = reason;
        line.speed = work;
        if (work == 0) return;
        fluids[WATER] -= line.debit(WATER, work, water, duration);
        fluids[LAVA] -= line.debit(LAVA, work, lava, duration);
        draw += line.debit(POWER, work, power, duration);
        line.progress += work;
        int completed = line.progress / duration;
        if (completed == 0) return;
        line.progress %= duration;
        if (stack.isEmpty()) items.set(slot, new ItemStack(rock.item(), completed));
        else stack.grow(completed);
        finished = true;
    }

    private boolean finished;
    void run(ServerLevel world) {
        if (!JugcraftConfig.isFeatureEnabled("machines") || processing || isRemoved()) return;
        boolean changed = false, waiting = false;
        processing = true;
        try {
            var facing = getBlockState().getValue(HORIZONTAL_FACING);
            powered = world.hasNeighborSignal(worldPosition);
            boolean enabled = powered == inverted;
            changed = refill();
            int available = (int)energy.getAmount();
            draw = 0;
            boolean working = false;
            finished = false;
            var rates = rates();
            for (int i = 0; i < lines.length; i++) {
                var line = lines[(first + i) % lines.length];
                if (enabled) process(line, rates, available - draw);
                else line.stop(line.target == -1 ? OFF : STOP);
                working |= line.speed > 0;
            }
            first = (first + 1) % lines.length;
            changed |= working;
            if (enabled && machine.plant) {
                draw += synthesize(WATER, 5, available - draw);
                draw += synthesize(LAVA, 1000, available - draw);
            }
            if (draw > 0) { charge(available - draw); changed = true; }
            long now = world.getGameTime();
            if (finished && now >= nextSound) {
                nextSound = now + 16;
                float volume = .30F * (1 - Math.min(4, getItem(MUFFLER).getCount()) * .25F);
                if (volume > 0) world.playSound(null, worldPosition, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, volume, .7F);
            }
            show(world, facing, working);
            anchor(world, working);
            if (count() > 0 && (!working || now % 5 == 0 || !machine.plant && finished)) {
                int before = count();
                waiting = eject(world, facing);
                changed |= count() < before;
            }
            if (changed) super.setChanged();
        } finally {
            processing = false;
        }
        if (changed) wake();
        else if (waiting) world.scheduleTick(worldPosition, machine, 10);
    }

    private void show(ServerLevel world, Direction facing, boolean working) {
        var pos = machine.plant ? worldPosition.above() : worldPosition;
        var state = world.getBlockState(pos);
        if (state.is(machine) && state.getValue(LIT) != working)
            world.setBlock(pos, state.setValue(LIT, working), Block.UPDATE_CLIENTS);
        if (!machine.plant) return;
        var back = worldPosition.relative(facing.getOpposite());
        for (int index = 0; index < 2; index++) {
            var tower = back.relative(index == WATER ? facing.getClockWise() : facing.getCounterClockWise());
            if (!world.hasChunkAt(tower)) continue;
            indicator(world, tower.above(), Math.ceilDiv(fluids[index] * 4, machine.tank));
            indicator(world, tower.above(2), Math.min(getItem(HYDRO + index).getCount(), 4));
        }
    }
    private void indicator(ServerLevel world, BlockPos pos, int value) {
        var state = world.getBlockState(pos);
        if (state.is(machine) && state.getValue(Plant.LEVEL) != value && master(state, world, pos) == this)
            world.setBlock(pos, state.setValue(Plant.LEVEL, value), Block.UPDATE_CLIENTS);
    }

    private void anchor(ServerLevel world, boolean working) {
        if (!working || !getItem(ANCHOR).is(Juganism.anchorUpgrade)) {
            if (anchored) WorkshopTickets.release(world, worldPosition);
            anchored = false;
            renewed = 0;
            return;
        }
        int now = world.getServer().getTickCount();
        if (renewed != 0 && now - renewed < 20) return;
        renewed = now;
        var chunks = new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1})
            chunks.add(net.minecraft.world.level.ChunkPos.containing(worldPosition.offset(x, 0, z)));
        var result = WorkshopTickets.renew(world, worldPosition, owner, chunks);
        if (anchored && result != WorkshopTickets.Result.ACTIVE) WorkshopTickets.release(world, worldPosition);
        anchored = result == WorkshopTickets.Result.ACTIVE;
    }

    private boolean eject(ServerLevel world, Direction facing) {
        boolean connected = false;
        int start = nextOutput;
        for (int i = 0; i < (machine.plant ? 2 : 1); i++) {
            int port = (start + i) % 2;
            Direction side = !machine.plant ? facing : port == 0 ? facing.getClockWise() : facing.getCounterClockWise();
            var at = machine.plant ? worldPosition.relative(facing).relative(side) : worldPosition;
            var to = at.relative(side);
            if (!world.hasChunkAt(at) || !world.hasChunkAt(to) || world.getBlockState(to).isAir()
                    || !ClaimTransfers.allowed(world, worldPosition, at)) continue;
            if (!(world.getBlockState(to).getBlock() instanceof io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock)
                    && ItemStorage.SIDED.find(world, to, side.getOpposite()) == null) continue;
            var source = ItemStorage.SIDED.find(world, at, side);
            if (source == null) continue;
            connected = true;
            if (ItemNetworks.push(world, at, side, source, 128, Set.of(worldPosition)) > 0) {
                nextOutput = 1 - port;
                if (count() == 0) break;
            }
        }
        return connected;
    }

    /** The two corner sockets see only their own outward face. */
    private final class Outlet implements WorldlyContainer {
        private final Direction outward;
        Outlet(Direction outward) { this.outward = outward; }
        @Override public int getContainerSize() { return items.size(); }
        @Override public boolean isEmpty() { return PetrogenicEntity.this.isEmpty(); }
        @Override public ItemStack getItem(int index) { return PetrogenicEntity.this.getItem(index); }
        @Override public ItemStack removeItem(int index, int count) { return PetrogenicEntity.this.removeItem(index, count); }
        @Override public ItemStack removeItemNoUpdate(int index) { return PetrogenicEntity.this.removeItemNoUpdate(index); }
        @Override public void setItem(int index, ItemStack stack) { PetrogenicEntity.this.setItem(index, stack); }
        @Override public void clearContent() { PetrogenicEntity.this.clearContent(); }
        @Override public void setChanged() { PetrogenicEntity.this.setChanged(); }
        @Override public boolean stillValid(Player player) { return PetrogenicEntity.this.stillValid(player); }
        @Override public int[] getSlotsForFace(@Nullable Direction side) { return side == outward ? OUTPUTS : NONE; }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == outward && slot >= FIRST && slot < items.size();
        }
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }
    @Override protected Component getDefaultName() { return machine.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return machine.accepts(slot, stack); }
    @Override public int[] getSlotsForFace(@Nullable Direction side) {
        return !machine.plant && side == getBlockState().getValue(HORIZONTAL_FACING) ? ONE : NONE;
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == FIRST && getSlotsForFace(side) == ONE;
    }
    @Override public boolean stillValid(Player player) {
        return super.stillValid(player) && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new PetrogenicMenu(machine, id, player, this, data);
    }

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0, 1 -> (int)(energy.getAmount() >> (16 * index)) & 65535;
                case 2, 3 -> draw >> (16 * (index - 2)) & 65535;
                case 4, 5, 6, 7 -> fluids[(index - 4) / 2] >> (16 * (index % 2)) & 65535;
                case 8 -> count();
                case 9 -> powered ? 1 : 0;
                case 10 -> inverted ? 1 : 0;
                case 11 -> anchored ? 1 : 0;
                default -> {
                    var line = lines[(index - FIELDS) / 4];
                    if (line.target < 0) yield 0;
                    int total = PetrogenicRecipes.ALL.get(line.target).total();
                    yield switch ((index - FIELDS) % 4) {
                        case 0 -> line.target + 1;
                        case 1 -> line.progress * 1000 / total;
                        case 2 -> line.status;
                        default -> (int)Math.round(line.speed * 2000.0 / total);
                    };
                }
            };
        }
        @Override public int getCount() { return FIELDS + 4 * lines.length; }
        @Override public void set(int index, int value) {}
    };

    private List<Integer> settings() {
        var result = new ArrayList<Integer>();
        result.add(fluids[WATER]);
        result.add(fluids[LAVA]);
        result.add(inverted ? 1 : 0);
        for (Line line : lines) {
            result.add(line.target);
            result.add(line.progress);
            for (int credit : line.credit) result.add(credit);
        }
        return result;
    }
    static boolean hasContents(ItemStack stack) {
        List<Integer> values = stack.getOrDefault(Juganism.petrogenicSettings, List.of());
        return !values.isEmpty() && (values.size() != 8 || values.get(0) != 0 || values.get(1) != 0 || values.get(4) != 0);
    }
    private void restore(List<Integer> values) {
        if (values.size() != 3 + 5 * lines.length) return;
        fluids[WATER] = Math.clamp(values.get(0), 0, machine.tank);
        fluids[LAVA] = Math.clamp(values.get(1), 0, machine.tank);
        inverted = values.get(2) == 1;
        int offset = 3;
        for (Line line : lines) {
            int target = values.get(offset++);
            line.select(target >= 0 && target < PetrogenicRecipes.ALL.size() ? target : -1);
            int max = line.target < 0 ? 0 : PetrogenicRecipes.ALL.get(line.target).total() - 1;
            line.progress = Math.clamp(values.get(offset++), 0, max);
            for (int i = 0; i < 3; i++) line.credit[i] = Math.clamp(values.get(offset++), 0, max);
        }
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {}
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putLong("je", energy.getAmount());
        out.store("synthesis", SETTINGS, settings());
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        charge(in.getLongOr("je", 0L));
        in.read("synthesis", SETTINGS).ifPresent(this::restore);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.petrogenicSettings, settings());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        charge(components.getOrDefault(JugcraftTools.ENERGY, 0L));
        restore(components.getOrDefault(Juganism.petrogenicSettings, List.of()));
        wake();
    }
}
