package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.PumpStock.MB;

public final class IndustrialPumpEntity extends FluidWorkshopEntity {
    public static final int CAPACITY = 16_000_000;
    static final int POWER_TICK = 32_000, FIELDS = 53, RETRY = 600;
    static final int[][] ROUTES = {{0, 1}, {1, 0}, {0, 2}, {2, 0}, {1, 2}, {2, 1}};
    public enum Status {
        READY, STOPPED, DISABLED, PAUSED, OWNER, DRY, SHARED, LIMIT, LOST, EXHAUSTED, NO_POWER,
        FULL, CHANGE, PROTECTED, SCANNING, MISSED, SLOW, RUNNING, NO_TIN
    }
    final IndustrialPumpBlock machine;
    final PumpStock stock;
    final ArrayList<PumpSettings.Rule> rules = new ArrayList<>();
    final PumpSources survey = new PumpSources();
    private final PumpIntake intake = new PumpIntake();
    private final BlockPos[] sockets;
    private final Direction[] sides;
    @Nullable UUID owner;
    final QuantumFlow.Connection connection = new QuantumFlow.Connection();
    void join(ServerLevel world) {
        connection.join(machine.digital && powerLink >= 0 && owner != null
                ? QuantumStore.get(world).link(new QuantumStore.Key(owner, powerLink)) : null, QuantumFlow.PUMP);
    }
    int radius = 10, low, high, route, frequency = -1, powerLink = -1;
    boolean running, exporting, inverse;
    private boolean configured, processing, registered, anchored;
    private long nextSound, retry;
    private int renewed, flow, draw;
    private Fluid last = Fluids.EMPTY;
    Status status = Status.STOPPED;

    IndustrialPumpEntity(BlockPos pos, BlockState state) {
        super(Juganism.industrialPumpType, pos, state, CAPACITY, POWER_TICK, SLOTS);
        machine = (IndustrialPumpBlock)state.getBlock();
        stock = new PumpStock(machine.digital, this::setChanged);
        running = exporting = !machine.digital;
        var face = state.getValue(HORIZONTAL_FACING);
        sides = new Direction[]{face.getClockWise(), face.getCounterClockWise(), face.getOpposite()};
        var back = pos.relative(sides[2]);
        var base = machine.digital ? pos : back;
        sockets = new BlockPos[]{base.relative(sides[0]), base.relative(sides[1]), back.above()};
    }

    void placed(ServerLevel world) {
        if (!configured) { low = world.getMinY(); high = worldPosition.getY(); }
        bounds(world);
        setChanged();
    }
    private void bounds(ServerLevel world) {
        low = Math.clamp(low, world.getMinY(), world.getMaxY());
        high = Math.clamp(high, low, world.getMaxY());
    }
    @Override public boolean stillValid(Player player) {
        return (owner == null || owner.equals(player.getUUID())) && super.stillValid(player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return machine.accepts(slot, stack); }

    void wake() {
        if (!processing && level instanceof ServerLevel world && !isRemoved()) world.scheduleTick(worldPosition, machine, 1);
    }
    @Override public void setChanged() {
        super.setChanged();
        if (!processing) { retry = 0; wake(); }
    }
    void configure() {
        survey.reset();
        intake.clear();
        if (level instanceof ServerLevel world) {
            if (!running) zone(world, false);
            FluidNetworks.invalidate(world);
        }
        setChanged();
    }

    private void zone(ServerLevel world, boolean active) {
        if (!machine.digital || registered == active) return;
        registered = active;
        DrainZone.change(world, worldPosition, radius, active);
    }
    @Override public void setRemoved() {
        if (level instanceof ServerLevel world) {
            zone(world, false);
            if (anchored) WorkshopTickets.release(world, worldPosition);
        }
        super.setRemoved();
    }
    boolean includes(BlockPos pos, Fluid fluid) {
        return machine.digital && registered && running && pos.getY() >= low && pos.getY() <= high
                && Math.abs(pos.getX() - worldPosition.getX()) <= radius
                && Math.abs(pos.getZ() - worldPosition.getZ()) <= radius && accepts(fluid);
    }
    boolean accepts(Fluid fluid) {
        if (rules.isEmpty()) return true;
        for (var rule : rules) if (rule.matches(fluid)) return !inverse;
        return inverse;
    }

    private int outputPort() { return machine.digital ? 2 : ROUTES[route][1]; }
    @Nullable SingleFluidStorage outlet(int port) {
        if (port != outputPort() || isRemoved() || !(level instanceof ServerLevel world)
                || !JugcraftConfig.isFeatureEnabled("machines")
                || !ClaimTransfers.allowed(world, worldPosition, sockets[port])) return null;
        return stock.selected();
    }
    private boolean eject(ServerLevel world) {
        var source = outlet(outputPort());
        if (!exporting || source == null || owner == null || !LandRegistry.mayBuildFor(owner, world, worldPosition)
                || TownProtection.shieldsBlock(world, worldPosition)) return false;
        if (machine.digital && frequency >= 0) {
            var link = QuantumStore.get(world).link(new QuantumStore.Key(owner, frequency));
            return StorageUtil.move(source, link.liquid, variant -> true, 32_000 * MB, null) > 0;
        }
        int port = outputPort();
        var pos = sockets[port];
        var to = pos.relative(sides[port]);
        return world.hasChunkAt(to) && ClaimTransfers.allowed(world, worldPosition, to)
                && FluidNetworks.pushToNeighbors(world, pos, source, 32_000 * MB, List.of(sides[port])) > 0;
    }
    private void recharge() {
        var stack = getItem(POWER);
        if (!(stack.getItem() instanceof EnergyItems.Reservoir)) return;
        long amount = Math.min(Chargeable.energy(stack), energy.getCapacity() - energy.getAmount());
        if (amount > 0 && Chargeable.drain(stack, amount)) {
            energy.setAmount(energy.getAmount() + amount);
            setChanged();
        }
    }

    void run(ServerLevel world) {
        if (isRemoved() || processing) return;
        processing = true;
        boolean sent;
        try {
            flow = draw = 0;
            boolean enabled = JugcraftConfig.isFeatureEnabled("machines");
            if (enabled) recharge();
            sent = enabled && eject(world);
            boolean allowed = enabled && running && owner != null && LandRegistry.mayBuildFor(owner, world, worldPosition)
                    && !TownProtection.shieldsBlock(world, worldPosition);
            boolean paused = false;
            for (var pos : sockets) {
                if (!world.hasChunkAt(pos) || !ClaimTransfers.allowed(world, worldPosition, pos)) allowed = false;
                else if (world.hasNeighborSignal(pos)) paused = true;
            }
            if (allowed && !paused && machine.digital && powerLink >= 0 && energy.getAmount() < energy.getCapacity()) {
                var source = QuantumStore.get(world).link(new QuantumStore.Key(owner, powerLink));
                if (!source.sending) source.flow.delivered(QuantumFlow.PUMP,
                        io.github.jimbozoomer.jugcraft.energy.EnergyNetworks.move(source.power, energy, energy.getCapacity()));
            }
            zone(world, allowed && !paused);
            if (!enabled) status = Status.DISABLED;
            else if (!running) status = Status.STOPPED;
            else if (!allowed) status = Status.PROTECTED;
            else if (paused) status = Status.PAUSED;
            else if (retry <= world.getGameTime()) {
                var rates = WorkshopUpgrades.rates(getItem(SPEED), getItem(ECONOMY));
                status = machine.digital ? drain(world, rates) : pump(world, rates);
                if (status == Status.EXHAUSTED || status == Status.MISSED) {
                    retry = world.getGameTime() + RETRY;
                    survey.reset();
                }
            }
            boolean working = flow > 0;
            if (working) {
                energy.setAmount(energy.getAmount() - draw);
                setChanged();
                if (world.getGameTime() >= nextSound) {
                    nextSound = world.getGameTime() + 30;
                    float volume = .22F * (1 - Math.min(4, getItem(MUFFLER).getCount()) * .25F);
                    if (volume > 0) world.playSound(null, worldPosition, SoundEvents.BUCKET_FILL,
                            SoundSource.BLOCKS, volume, .65F);
                }
            }
            var state = world.getBlockState(worldPosition.above());
            if (state.is(machine) && state.getValue(LIT) != working)
                world.setBlock(worldPosition.above(), state.setValue(LIT, working), Block.UPDATE_CLIENTS);
            anchor(world, working || status == Status.SCANNING || status == Status.SLOW);
        } finally {
            processing = false;
        }
        if (flow > 0 || sent || status == Status.SCANNING || status == Status.SLOW) wake();
        else if (running || exporting && stock.selected() != null) world.scheduleTick(worldPosition, machine, 10);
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

    private Status pump(ServerLevel world, WorkshopUpgrades.Rates rates) {
        int in = ROUTES[route][0], out = outputPort();
        var found = intake.inspect(world, worldPosition, sockets[in], sides[in], sockets[out], sides[out]);
        if (found != Status.READY) return found;
        Fluid type = intake.fluid;
        boolean water = type == Fluids.WATER;
        boolean heavy = water && getItem(FILTER).is(Juganism.filterUpgrade);
        if (heavy && !JugcraftConfig.isFeatureEnabled("tin")) return Status.NO_TIN;
        last = heavy ? PetroFluids.HEAVY_WATER.source() : type;
        if (!stock.fits(last)) return Status.CHANGE;
        boolean stabilized = getItem(STABILIZER).is(Juganism.sourceStabilizer);
        boolean renews = stabilized || water && world.getGameRules().get(GameRules.WATER_SOURCE_CONVERSION);
        int multiplier = !stabilized ? 1 : water ? heavy ? 2 : 1 : type == Fluids.LAVA ? 4 : 5;
        int full = (int)Math.round((heavy ? 12_000 : water ? 16_000 : 12_000) / rates.duration());
        int cost = rates.usage(POWER_TICK) * multiplier;
        int volume = heavy ? full / 100 : full;
        if (renews) {
            int ceiling = heavy ? intake.rate / 100 : intake.rate;
            int amount = (int)Math.min(Math.min(volume, ceiling), stock.room() / MB);
            if (amount <= 0) return Status.FULL;
            int bill = (int)Math.ceilDiv((long)cost * amount, volume);
            if (stabilized && !water) bill = Math.max(bill, 50 * amount);
            if (energy.getAmount() < bill) return Status.NO_POWER;
            stock.add(last, amount * MB);
            flow = amount;
            draw = bill;
            return ceiling < volume ? Status.SLOW : Status.RUNNING;
        }
        int unit = heavy ? 10 : 1000;
        if (stock.room() < unit * MB) return Status.FULL;
        if (Authority.answering(world, owner) == null) return Status.OWNER;
        int limit = intake.flow(full);
        intake.budget = 256;
        for (int i = 1; i <= limit && stock.room() >= unit * MB; i++) {
            int bill = (int)Math.ceilDiv((long)cost * i * 1000, full);
            if (bill > energy.getAmount()) return flow == 0 ? Status.NO_POWER : Status.RUNNING;
            var candidate = intake.next(world, worldPosition);
            if (candidate == null) {
                if (intake.budget < 6) return flow > 0 ? Status.RUNNING : Status.SCANNING;
                return Status.EXHAUSTED;
            }
            if (!PumpSources.take(world, worldPosition, owner, candidate, type, intake.immersed(candidate))) {
                intake.clear();
                return Status.PROTECTED;
            }
            stock.add(last, unit * MB);
            flow += unit;
            draw = bill;
        }
        return intake.rate < full ? Status.SLOW : Status.RUNNING;
    }

    private Status drain(ServerLevel world, WorkshopUpgrades.Rates rates) {
        if (stock.room() < 1000 * MB) return Status.FULL;
        if (Authority.answering(world, owner) == null) return Status.OWNER;
        int throughput = (int)Math.round(12_000 / rates.duration());
        int limit = Math.min(16, throughput / 1000);
        int weighted = 0;
        survey.budget = PumpSources.BUDGET;
        while (flow / 1000 < limit && stock.room() >= 1000 * MB) {
            var candidate = survey.next(world, this);
            if (candidate == null) {
                if (flow > 0) return Status.RUNNING;
                if (survey.budget == 0) return Status.SCANNING;
                if (survey.blocked) { survey.reset(); return Status.FULL; }
                if (survey.protectedSource) { survey.reset(); return Status.PROTECTED; }
                return survey.missing ? Status.MISSED : Status.EXHAUSTED;
            }
            if (!world.hasChunkAt(candidate)) { survey.missing = true; survey.consume(); continue; }
            var type = PumpSources.source(world.getBlockState(candidate), false);
            if (type == Fluids.EMPTY || !accepts(type)) { survey.consume(); continue; }
            if (!stock.fits(type)) { survey.blocked = true; survey.consume(); continue; }
            int units = type == Fluids.LAVA ? 12 : 1;
            int bill = (int)Math.ceilDiv((long)rates.usage(POWER_TICK) * (weighted + units) * 1000, throughput);
            if (energy.getAmount() < bill) return flow > 0 ? Status.RUNNING : Status.NO_POWER;
            survey.consume();
            if (!PumpSources.take(world, worldPosition, owner, candidate, type, false)) {
                survey.protectedSource = true;
                survey.budget = Math.max(0, survey.budget - 32);
                continue;
            }
            weighted += units;
            last = type;
            stock.add(type, 1000 * MB);
            flow += 1000;
            draw = bill;
        }
        return Status.RUNNING;
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new IndustrialPumpMenu(machine, id, player, this, data);
    }
    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return FIELDS; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            if (index == 52) return powerLink;
            if (index >= 28 && index < 52) {
                var tank = stock.tank((index - 28) / 3);
                if (tank == null) return 0;
                return switch ((index - 28) % 3) {
                    case 0 -> BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
                    case 1 -> (int)(tank.amount / MB) & 65535;
                    default -> (int)(tank.amount / MB) >>> 16;
                };
            }
            if (index >= 20 && index < 28) {
                int slot = (index - 20) / 2;
                if (slot >= rules.size()) return 0;
                var rule = rules.get(slot);
                return index % 2 == 0 ? BuiltInRegistries.FLUID.getId(rule.sample()) : rule.index();
            }
            return switch (index) {
                case 0, 1 -> (int)(energy.getAmount() >>> (index * 16)) & 65535;
                case 2, 3 -> (draw >>> ((index - 2) * 16)) & 65535;
                case 4, 5 -> (flow >>> ((index - 4) * 16)) & 65535;
                case 6 -> status.ordinal();
                case 7 -> radius;
                case 8 -> low;
                case 9 -> high;
                case 10 -> running ? 1 : 0;
                case 11 -> exporting ? 1 : 0;
                case 12 -> inverse ? 1 : 0;
                case 13 -> route;
                case 14 -> frequency;
                case 15 -> anchored ? 1 : 0;
                case 16 -> survey.progress(radius, low, high);
                case 17 -> BuiltInRegistries.FLUID.getId(last);
                case 18 -> (int)Math.max(0, retry - level.getGameTime());
                case 19 -> (int)Math.min(32767, intake.rate);
                default -> 0;
            };
        }
    };

    private PumpSettings settings(boolean placed) {
        return new PumpSettings(radius, low, high, inverse, List.copyOf(rules), exporting, route, placed ? frequency : -1,
                placed ? powerLink : -1);
    }
    private void restore(PumpSettings settings) {
        configured = true;
        radius = settings.radius();
        low = settings.low();
        high = Math.max(low, settings.high());
        inverse = settings.inverse();
        rules.clear();
        rules.addAll(settings.rules());
        exporting = settings.exporting();
        route = settings.route();
        frequency = settings.frequency();
        powerLink = settings.powerLink();
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {}
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("settings", PumpSettings.CODEC, settings(true));
        out.store("stock", PumpStock.CODEC, stock.save());
        out.putBoolean("running", running);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read("settings", PumpSettings.CODEC).ifPresent(this::restore);
        stock.restore(input.read("stock", PumpStock.CODEC).orElse(List.of()));
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        running = owner != null && input.getBooleanOr("running", !machine.digital);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(Juganism.pumpSettings, settings(false));
        if (stock.selected() != null) builder.set(Juganism.pumpStock, stock.save());
        if (energy.getAmount() > 0) builder.set(JugcraftTools.ENERGY, energy.getAmount());
    }
    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var setup = components.get(Juganism.pumpSettings);
        if (setup != null) restore(setup);
        stock.restore(components.getOrDefault(Juganism.pumpStock, List.of()));
        restoreEnergy(components.getOrDefault(JugcraftTools.ENERGY, 0L));
    }
}
