package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A local MM transmitter. Links never load chunks and carry no authority to access a target. */
public final class TransmissionEntity extends AntennaEntity implements HeatSink {
    static final int CAPACITY = 400_000_000;
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int MAX_LINKS = 16, PROBES = 4;
    private static final int[] CARGO = {1};
    static final Line[] LINES = Line.values();
    private static final int[] MAXIMUM = {10_000_000, 64, 10_000, 40_000, 16_777_216};
    private static final int[] EMPTY = {};
    static final Codec<List<Integer>> RATES = Codec.INT.listOf(0, LINES.length);
    private static final double HEAT_CAPACITY = 10;

    public static int max(Line line) { return MAXIMUM[line.ordinal()]; }
    public enum State { OFF, NO_LINK, EMPTY, PAUSED, PROTECTED, WAITING, SENDING }
    enum Change { LINKED, REMOVED, FULL, SELF, DENIED, NO_PORT }

    record Target(Line line, BlockPos pos, Direction face, Block block) {
        static final Codec<Target> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, LINES.length - 1).xmap(n -> LINES[n], Line::ordinal).fieldOf("line").forGetter(Target::line),
                BlockPos.CODEC.fieldOf("pos").forGetter(Target::pos),
                Direction.CODEC.fieldOf("face").forGetter(Target::face),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Target::block)
        ).apply(i, Target::new));
    }

    static final class Route {
        final List<Target> links = new ArrayList<>();
        int cursor, rate;
        double sent;
        State state = State.OFF;
    }

    private final EnumMap<Line, Route> routes = new EnumMap<>(Line.class);
    private final SingleFluidStorage liquid = tank(false), gas = tank(true);
    final Storage<FluidVariant> tanks = new CombinedStorage<>(List.of(liquid, gas));
    private double heat;

    TransmissionEntity(BlockPos pos, BlockState state) {
        super(Juganism.transmissionType, pos, state, CAPACITY, CAPACITY);
        for (Line line : LINES) routes.put(line, new Route());
    }

    final EnergyStorage input = new EnergyStorage() {
        @Override public boolean supportsInsertion() { return true; }
        @Override public boolean supportsExtraction() { return false; }
        @Override public long insert(long amount, TransactionContext tx) { return energy.insert(amount, tx); }
        @Override public long extract(long amount, TransactionContext tx) { return 0; }
        @Override public long getAmount() { return energy.getAmount(); }
        @Override public long getCapacity() { return energy.getCapacity(); }
        @Override public Object transferIdentity() { return energy; }
    };

    private SingleFluidStorage tank(boolean chemical) {
        return new SingleFluidStorage() {
            @Override protected long getCapacity(FluidVariant key) { return 10_000 * MB; }
            @Override protected boolean canInsert(FluidVariant key) { return accepts(key, chemical); }
            @Override protected void onFinalCommit() { wake(); }
        };
    }
    private static boolean accepts(FluidVariant key, boolean chemical) {
        return !key.isBlank() && (key.getFluid() instanceof GasFluid) == chemical
                && (!chemical || !RadioactiveEntity.accepts(key));
    }

    @Override public boolean needsHeat() {
        return heat < max(Line.HEAT) && level instanceof ServerLevel world && permitted(world)
                && !world.hasNeighborSignal(worldPosition);
    }
    @Override public double temperature() { return 300 + heat / HEAT_CAPACITY; }
    @Override public double addHeat(double offered) {
        if (!Double.isFinite(offered) || offered <= 0 || !needsHeat()) return 0;
        double accepted = Math.min(offered, max(Line.HEAT) - heat);
        heat += accepted;
        wake();
        return accepted;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 ? stack.getItem() instanceof Chargeable && stack.getCount() == 1
                : slot == 1 && QioStorage.accepts(ItemVariant.of(stack));
    }
    @Override public int[] getSlotsForFace(@Nullable Direction face) { return isRemoved() ? EMPTY : CARGO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
        return slot == 1 && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) { return slot == 1; }
    @Override protected @Nullable AbstractContainerMenu createMenu(int sync, Inventory inventory) {
        return stillValid(inventory.player) ? new TransmissionMenu(sync, inventory, this) : null;
    }

    Route route(Line line) { return routes.get(line); }
    int fluidId(Line line) {
        var tank = line == Line.LIQUID ? liquid : gas;
        return tank.isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
    }
    double amount(Line line) {
        return switch (line) {
            case ENERGY -> energy.getAmount();
            case ITEMS -> getItem(1).getCount();
            case LIQUID -> (double)liquid.amount / MB;
            case CHEMICAL -> (double)gas.amount / MB;
            case HEAT -> heat;
        };
    }

    boolean setRate(Line line, int value) {
        if (value < 0 || value > max(line)) return false;
        route(line).rate = value;
        wake();
        return true;
    }

    private boolean allowed(ServerLevel world, BlockPos to) {
        return owner != null && world.hasChunkAt(to) && ClaimTransfers.allowed(world, worldPosition, to)
                && LandRegistry.mayBuildFor(owner, world, to) && !TownProtection.shieldsBlock(world, to);
    }

    private static @Nullable HeatSink heatSink(ServerLevel world, BlockPos pos) {
        var entity = world.getBlockEntity(pos);
        return entity instanceof EvaporationValveEntity valve ? valve.controller()
                : entity instanceof SteamPlant steam ? steam.boiler()
                : entity instanceof QuantumEntity port ? port.heatInput() : null;
    }

    private static boolean acceptsLink(ServerLevel world, Target target) {
        var pos = target.pos();
        var side = target.face();
        return switch (target.line()) {
            case ENERGY -> {
                var input = EnergyStorage.SIDED.find(world, pos, side);
                yield input != null && input.supportsInsertion();
            }
            case ITEMS -> {
                var input = ItemStorage.SIDED.find(world, pos, side);
                yield input != null && input.supportsInsertion();
            }
            case LIQUID, CHEMICAL -> {
                var input = FluidStorage.SIDED.find(world, pos, side);
                yield input != null && input.supportsInsertion();
            }
            case HEAT -> world.getBlockState(pos).is(Juganism.evaporationValve)
                    || world.getBlockState(pos).is(Juganism.boilerValve) || heatSink(world, pos) != null;
        };
    }

    Change toggle(ServerPlayer player, Line line, BlockPos pos, Direction face) {
        var world = player.level();
        if (world != level || !player.getUUID().equals(owner) || !permitted(world) || !allowed(world, pos)
                || !Juganism.canModify(player, world, pos, face, player.getMainHandItem())) return Change.DENIED;
        if (pos.equals(worldPosition) || world.getBlockState(pos).is(Juganism.transmissionStation)) return Change.SELF;
        var links = route(line).links;
        var target = new Target(line, pos.immutable(), face, world.getBlockState(pos).getBlock());
        if (links.remove(target)) {
            wake();
            return Change.REMOVED;
        }
        if (links.size() >= MAX_LINKS) return Change.FULL;
        if (!acceptsLink(world, target)) return Change.NO_PORT;
        links.add(target);
        wake();
        return Change.LINKED;
    }

    boolean remove(Target target) {
        if (!route(target.line()).links.remove(target)) return false;
        wake();
        return true;
    }

    private double send(ServerLevel world, Target target, double limit) {
        var pos = target.pos();
        var face = target.face();
        if (!allowed(world, pos) || !world.getBlockState(pos).is(target.block())) return 0;
        return switch (target.line()) {
            case ENERGY -> {
                var sink = EnergyStorage.SIDED.find(world, pos, face);
                yield sink == null ? 0 : EnergyNetworks.move(energy, sink, (long)limit);
            }
            case ITEMS -> {
                var sink = ItemStorage.SIDED.find(world, pos, face);
                var source = ItemStorage.SIDED.find(world, worldPosition, Direction.DOWN);
                yield sink == null || source == null ? 0 : StorageUtil.move(source, sink, item -> true, (long)limit, null);
            }
            case LIQUID, CHEMICAL -> {
                var sink = FluidStorage.SIDED.find(world, pos, face);
                var source = target.line() == Line.LIQUID ? liquid : gas;
                yield sink == null ? 0 : (double)StorageUtil.move(source, sink, key -> true,
                        Math.round(limit * MB), null) / MB;
            }
            case HEAT -> {
                var sink = heatSink(world, pos);
                if (sink == null || !sink.needsHeat()) yield 0;
                double offer = Math.min(Math.min(limit, heat), (temperature() - sink.temperature()) * HEAT_CAPACITY / 10);
                if (offer <= 0) yield 0;
                double moved = sink.addHeat(offer);
                heat -= moved;
                if (moved > 0) setChanged();
                yield moved;
            }
        };
    }

    @Override void transfer(ServerLevel world) {
        boolean safe = permitted(world);
        boolean paused = world.hasNeighborSignal(worldPosition);
        if (safe && !paused) feed(max(Line.ENERGY));
        boolean active = false, retry = readyToSupply();
        for (var line : LINES) {
            var route = route(line);
            route.sent = 0;
            if (route.rate == 0) route.state = State.OFF;
            else if (route.links.isEmpty()) route.state = State.NO_LINK;
            else if (amount(line) <= 0) route.state = State.EMPTY;
            else {
                retry = true;
                if (!safe) route.state = State.PROTECTED;
                else if (paused) route.state = State.PAUSED;
                else {
                    // Rotate the first destination and cap the amount of work a blocked line can cause.
                    int size = route.links.size();
                    for (int i = 0; i < Math.min(PROBES, size) && route.sent < route.rate && amount(line) > 0; i++) {
                        if (route.cursor >= size) route.cursor = 0;
                        route.sent += send(world, route.links.get(route.cursor++), route.rate - route.sent);
                    }
                    route.state = route.sent > 0 ? State.SENDING : State.WAITING;
                    active |= route.sent > 0;
                }
            }
        }
        if (active || retry) {
            int delay = !safe || paused ? 20 : active || readyToSupply() ? 1 : 10;
            world.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
        }
    }

    private List<Integer> settings() {
        return Arrays.stream(LINES).map(line -> route(line).rate).toList();
    }

    private void restore(List<Integer> rates, @Nullable StoredFluid wet, @Nullable StoredFluid dry, double thermal) {
        for (var line : LINES) {
            int i = line.ordinal();
            route(line).rate = i < rates.size() ? Math.clamp(rates.get(i).intValue(), 0, max(line)) : 0;
        }
        liquid.variant = gas.variant = FluidVariant.blank();
        liquid.amount = gas.amount = 0;
        if (wet != null && wet.amount() > 0 && accepts(wet.variant(), false)) wet.restore(liquid);
        if (dry != null && dry.amount() > 0 && accepts(dry.variant(), true)) dry.restore(gas);
        heat = Double.isFinite(thermal) ? Math.clamp(thermal, 0, max(Line.HEAT)) : 0;
    }

    @Override protected void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        for (var line : LINES) routes.put(line, new Route());
        for (var target : data.read("links", Target.CODEC.listOf()).orElse(List.of())) {
            var list = route(target.line()).links;
            if (list.size() < MAX_LINKS && !list.contains(target) && !target.pos().equals(worldPosition)
                    && target.block() != Juganism.transmissionStation) list.add(target);
        }
        restore(data.read("rates", RATES).orElse(List.of()), data.read("liquid", StoredFluid.CODEC).orElse(null),
                data.read("chemical", StoredFluid.CODEC).orElse(null), data.getDoubleOr("heat", 0));
    }

    @Override protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        data.store("rates", RATES, settings());
        data.store("links", Target.CODEC.listOf(), routes.values().stream().flatMap(r -> r.links.stream()).toList());
        if (!liquid.isResourceBlank()) data.store("liquid", StoredFluid.CODEC, StoredFluid.of(liquid));
        if (!gas.isResourceBlank()) data.store("chemical", StoredFluid.CODEC, StoredFluid.of(gas));
        data.putDouble("heat", heat);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (!liquid.isResourceBlank()) builder.set(JugcraftFluids.STORED_FLUID, StoredFluid.of(liquid));
        if (!gas.isResourceBlank()) builder.set(Juganism.transmissionGas, StoredFluid.of(gas));
        if (heat > 0) builder.set(Juganism.transmissionHeat, heat);
        builder.set(Juganism.transmissionRates, settings());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter data) {
        super.applyImplicitComponents(data);
        restore(data.getOrDefault(Juganism.transmissionRates, List.of()), data.get(JugcraftFluids.STORED_FLUID),
                data.get(Juganism.transmissionGas), data.getOrDefault(Juganism.transmissionHeat, 0.0));
    }

    static void tooltip(ItemStack stack, Consumer<Component> tooltip) {
        tooltip.accept(Component.literal("Use a Connector to link an input. Set a rate for each resource."));
        var liquid = stack.get(JugcraftFluids.STORED_FLUID);
        var gas = stack.get(Juganism.transmissionGas);
        if (liquid != null) tooltip.accept(liquid.describe());
        if (gas != null) tooltip.accept(gas.describe());
        var heat = stack.get(Juganism.transmissionHeat);
        if (heat != null) tooltip.accept(Component.literal(Math.round(heat) + " heat units"));
    }
}
