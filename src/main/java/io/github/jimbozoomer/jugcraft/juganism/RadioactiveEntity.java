package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Gas remains in a physical tank. A shared frequency is only a directory of live peers. */
public final class RadioactiveEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    static final long MB = FluidNetworks.DROPLETS_PER_MB, CAPACITY = 64_000 * MB, RATE = 10 * MB;
    static final int CHANNELS = 64, ALL = 63;
    private static final Direction[] SIDES = Direction.values();
    private UUID owner;
    RadioactiveLinks.Route route;
    int frequency = -1, mask = ALL, upgrades;
    boolean receiving, shared;
    private long lastTick = Long.MIN_VALUE, received, lastFlow;
    private long flowedAt = Long.MIN_VALUE;
    private int price = 100, capacity = 1_000_000;
    private boolean busy;

    final SimpleEnergyStorage energy = new SimpleEnergyStorage(10_000_000, 10_000_000, 0, this::changed, () -> capacity) {
        @Override public boolean supportsInsertion() { return allowed(); }
        @Override public long insert(long max, TransactionContext tx) {
            return allowed() ? super.insert(max, tx) : 0;
        }
    };
    private final SingleFluidStorage tank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant resource) { return CAPACITY; }
        @Override protected boolean canInsert(FluidVariant key) { return accepts(key); }
        @Override protected void onFinalCommit() { changed(); }
    };

    RadioactiveEntity(BlockPos pos, BlockState state) { super(Juganism.radioactiveType, pos, state); }

    static boolean accepts(FluidVariant key) {
        if (key.isBlank()) return false;
        var type = key.getFluid();
        var gases = PetroFluids.GASES;
        return type == gases.get("nuclear_waste").fluid() || type == gases.get("spent_nuclear_waste").fluid()
                || type == gases.get("plutonium").fluid() || type == gases.get("polonium").fluid();
    }
    boolean empty() { return tank.amount == 0; }
    long stock() { return tank.amount; }
    long millibuckets() { return Math.ceilDiv(tank.amount, MB); }
    FluidVariant type() { return tank.variant; }
    int price() { return price; }
    int peers() { return route == null ? 0 : route.peers(receiving); }
    long recent(ServerLevel world) { return world.getGameTime() - 5 < flowedAt ? lastFlow : 0; }

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (owner == null) {
            owner = player.getUUID();
            setChanged();
        }
        return owner.equals(player.getUUID());
    }
    boolean allows(Player player) {
        return player.getUUID().equals(owner) && player.level() == level && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }
    boolean allowed() {
        return owner != null && !isRemoved() && level instanceof ServerLevel world && world.hasChunkAt(worldPosition)
                && world.getBlockEntity(worldPosition) == this && JugcraftConfig.isFeatureEnabled("machines")
                && JugcraftConfig.isFeatureEnabled("uranium") && LandRegistry.mayBuildFor(owner, world, worldPosition)
                && !TownProtection.shieldsBlock(world, worldPosition);
    }
    boolean live() { return allowed() && !level.hasNeighborSignal(worldPosition); }
    private boolean open(Direction side) { return (mask & (1 << side.ordinal())) != 0; }
    private boolean accessible(Direction side) {
        if (!open(side) || !live()) return false;
        var other = worldPosition.relative(side);
        return level.hasChunkAt(other) && ClaimTransfers.allowed(level, worldPosition, other);
    }

    @Nullable SingleSlotStorage<FluidVariant> port(@Nullable Direction side) {
        return side == null || !open(side) ? null : new Port(side);
    }
    private final class Port implements SingleSlotStorage<FluidVariant> {
        private final Direction side;
        private Port(Direction side) { this.side = side; }
        @Override public boolean supportsInsertion() { return !receiving && accessible(side); }
        @Override public boolean supportsExtraction() { return receiving && accessible(side); }
        @Override public boolean isResourceBlank() { return empty() || !accessible(side); }
        @Override public long getCapacity() { return accessible(side) ? CAPACITY : 0; }
        @Override public long getAmount() { return accessible(side) ? stock() : 0; }
        @Override public FluidVariant getResource() { return accessible(side) ? tank.variant : FluidVariant.blank(); }
        @Override public long insert(FluidVariant key, long amount, TransactionContext tx) {
            return supportsInsertion() ? tank.insert(key, amount, tx) : 0;
        }
        @Override public long extract(FluidVariant key, long amount, TransactionContext tx) {
            return supportsExtraction() ? tank.extract(key, amount, tx) : 0;
        }
    }

    void join(ServerLevel world) {
        leave();
        if (owner != null && frequency >= 0 && !isRemoved()) {
            var key = new RadioactiveLinks.Channel(shared ? null : owner, frequency);
            route = QuantumStore.get(world).radioactive.join(key, this);
        }
    }
    void leave() {
        if (route != null) route.leave(this);
        route = null;
    }
    @Override public void setRemoved() {
        leave();
        super.setRemoved();
    }
    void configure(int number, boolean output, boolean openNetwork, int faces) {
        if (!(level instanceof ServerLevel world) || number < -1 || number >= CHANNELS || faces < 0 || faces > ALL) return;
        leave();
        frequency = number;
        receiving = output;
        shared = openNetwork;
        mask = faces;
        flowedAt = Long.MIN_VALUE;
        join(world);
        FluidNetworks.invalidate(world);
        changed();
    }

    private void applyLevel(int count) {
        upgrades = Math.clamp(count, 0, 8);
        var rates = WorkshopUpgrades.rates(ItemStack.EMPTY, new ItemStack(Juganism.energyUpgrade, upgrades));
        price = rates.usage(100);
        capacity = rates.capacity(1_000_000);
    }
    boolean upgrade(ServerPlayer player, boolean remove) {
        if (!allows(player) || (remove ? upgrades == 0 : upgrades == 8)) return false;
        int before = upgrades;
        applyLevel(upgrades + (remove ? -1 : 1));
        if (energy.getAmount() > capacity) {
            applyLevel(before);
            player.sendOverlayMessage(Component.literal("Use some stored JE before removing this upgrade."));
            return false;
        }
        if (remove) player.getInventory().placeItemBackInInventory(new ItemStack(Juganism.energyUpgrade), Prediction.SERVER_ONLY);
        player.sendOverlayMessage(Component.literal("Energy upgrades " + upgrades + " / 8    " + price + " JE/mB"));
        changed();
        return true;
    }

    long transferable() { return Math.min(stock(), (energy.getAmount() / price) * MB); }

    /** The receiver budget is shared across all senders and dimensions, even if it emptied earlier this tick. */
    long sendTo(RadioactiveEntity to, long tick, long offer) {
        if (receiving || route == null || to.route != route || !to.receiving || !to.live()
                || to.energy.getAmount() < to.price || to.stock() == CAPACITY || !to.empty() && !type().equals(to.type())) return 0;
        if (to.lastTick != tick) {
            to.lastTick = tick;
            to.received = 0;
        }
        long room = Math.min(CAPACITY - to.stock(), RATE - to.received);
        long amount = Math.min(Math.min(offer, transferable()), Math.min(room, to.energy.getAmount() / to.price * MB));
        if (amount <= 0) return 0;
        FluidVariant gas = type();
        try (var tx = Transaction.openOuter()) {
            if (tank.extract(gas, amount, tx) != amount || to.tank.insert(gas, amount, tx) != amount) return 0;
            tx.commit();
        }
        long units = Math.ceilDiv(amount, MB);
        energy.setAmount(energy.getAmount() - price * units);
        to.energy.setAmount(to.energy.getAmount() - to.price * units);
        to.received += amount;
        to.flowedAt = to.level.getGameTime();
        to.lastFlow = to.received;
        return amount;
    }

    private void changed() {
        setChanged();
        if (!busy && level instanceof ServerLevel world && !isRemoved() && !empty())
            world.scheduleTick(worldPosition, Juganism.radioactivePort, 1);
    }
    void pulse(ServerLevel world) {
        if (busy || empty() || isRemoved()) return;
        busy = true;
        long moved = 0;
        try {
            if (live()) {
                if (receiving) {
                    for (Direction side : SIDES) {
                        if (empty()) break;
                        if (!open(side) || !world.hasChunkAt(worldPosition.relative(side))) continue;
                        moved += FluidNetworks.pushToNeighbors(world, worldPosition, tank, stock(), List.of(side));
                    }
                } else if (route != null && energy.getAmount() >= price) {
                    moved = route.send(this, world.getServer().getTickCount());
                    if (moved > 0) {
                        flowedAt = world.getGameTime();
                        lastFlow = moved;
                    }
                }
            }
        } finally {
            busy = false;
        }
        if (!empty() && (receiving || route != null && energy.getAmount() >= price))
            world.scheduleTick(worldPosition, Juganism.radioactivePort, moved > 0 ? 1 : 10);
    }

    @Override public Component getDisplayName() { return Juganism.radioactivePort.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return allows(player) ? new RadioactiveMenu(id, inventory, this) : null;
    }
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel world && upgrades > 0) {
            Block.popResource(world, pos, new ItemStack(Juganism.energyUpgrade, upgrades));
            upgrades = 0;
        }
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) output.store("owner", UUIDUtil.CODEC, owner);
        tank.writeValue(output);
        output.putLong("je", energy.getAmount());
        output.putInt("upgrades", upgrades);
        output.putInt("frequency", frequency);
        output.putBoolean("output", receiving);
        output.putBoolean("shared", shared);
        output.putInt("faces", mask);
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        leave();
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        tank.readValue(input);
        if (tank.amount <= 0 || !accepts(tank.variant)) {
            tank.amount = 0;
            tank.variant = FluidVariant.blank();
        }
        tank.amount = Math.min(tank.amount, CAPACITY);
        applyLevel(input.getIntOr("upgrades", 0));
        energy.setAmount(input.getLongOr("je", 0));
        frequency = Math.clamp(input.getIntOr("frequency", -1), -1, CHANNELS - 1);
        receiving = input.getBooleanOr("output", false);
        shared = input.getBooleanOr("shared", false);
        mask = input.getIntOr("faces", ALL) & ALL;
        if (level instanceof ServerLevel world) join(world);
    }
}
