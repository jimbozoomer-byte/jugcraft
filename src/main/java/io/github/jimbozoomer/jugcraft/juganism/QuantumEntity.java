package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.town.TownProtection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Each endpoint chooses its own direction independently for each of the five shared resources. */
public final class QuantumEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos>, HeatSink {
    public enum Line { ENERGY, ITEMS, LIQUID, CHEMICAL, HEAT }
    static final int RECEIVE = 0, CLOSED = 7, INTERVAL = 5;
    private static final Direction[] SIDES = Direction.values();
    private static final Line[] LINES = Line.values();
    private final HeatConductor.Network heatNetwork = new HeatConductor.Network();
    private final ArrayList<HeatSink> served = new ArrayList<>();
    private final QuantumFlow.Connection connection = new QuantumFlow.Connection();
    private QuantumStore.Key key;
    private QuantumStore.Link link;
    private int settings;

    QuantumEntity(BlockPos pos, BlockState state) {
        super(Juganism.entangloporterType, pos, state);
    }

    int mode(Line line) { return (settings >>> (3 * line.ordinal())) & 7; }
    boolean receiving(Line line) { return mode(line) == RECEIVE; }
    @Nullable Direction outlet(Line line) {
        int mode = mode(line);
        return mode > RECEIVE && mode < CLOSED ? SIDES[mode - 1] : null;
    }
    int frequency() { return key == null ? 0 : key.frequency(); }
    QuantumStore.Link link() { return link; }

    boolean assign(ServerPlayer player) {
        if (!Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY)) return false;
        if (key == null) {
            key = new QuantumStore.Key(player.getUUID(), 0);
            join((ServerLevel)level);
            setChanged();
        }
        return key.owner().equals(player.getUUID());
    }

    boolean allows(Player player) {
        return link != null && key.owner().equals(player.getUUID()) && player.level() == level
                && Container.stillValidBlockEntity(this, player)
                && Juganism.canModify(player, level, worldPosition, Direction.UP, ItemStack.EMPTY);
    }

    boolean available(QuantumStore.Link expected, @Nullable Direction side) {
        if (expected == null || link != expected || isRemoved() || !(level instanceof ServerLevel world)
                || !world.hasChunkAt(worldPosition) || world.getBlockEntity(worldPosition) != this
                || !JugcraftConfig.isFeatureEnabled("machines") || !LandRegistry.mayBuildFor(key.owner(), world, worldPosition)
                || TownProtection.shieldsBlock(world, worldPosition)) return false;
        if (side == null) return true;
        var other = worldPosition.relative(side);
        return ClaimTransfers.allowed(world, worldPosition, other) && LandRegistry.mayBuildFor(key.owner(), world, other)
                && !TownProtection.shieldsBlock(world, other);
    }

    void join(ServerLevel server) {
        if (key == null || isRemoved()) return;
        link = QuantumStore.get(server).link(key);
        connection.join(link, QuantumFlow.PORT);
        for (var line : LINES) {
            if (outlet(line) != null) {
                if (link.outputs.add(this)) {
                    // Loading a block entity precedes registration of the chunk tick container.
                    var host = server.getServer();
                    host.schedule(host.wrapRunnable(() -> {
                        if (link != null && !isRemoved() && server.hasChunkAt(worldPosition)
                                && server.getBlockEntity(worldPosition) == this) wake();
                    }));
                }
                return;
            }
        }
    }

    void leave() {
        connection.leave();
        if (link != null) link.outputs.remove(this);
        link = null;
    }

    void configure(Line line, int mode) {
        if (mode < RECEIVE || mode > CLOSED || mode == mode(line) || !(level instanceof ServerLevel server)) return;
        leave();
        int shift = 3 * line.ordinal();
        settings = (settings & ~(7 << shift)) | (mode << shift);
        join(server);
        setChanged();
        QuantumBlock.invalidate(server);
    }

    void tune(int frequency) {
        if (key == null || frequency == frequency() || frequency < 0 || frequency > 15 || !(level instanceof ServerLevel server)) return;
        leave();
        key = new QuantumStore.Key(key.owner(), frequency);
        join(server);
        setChanged();
        QuantumBlock.invalidate(server);
    }

    private boolean exposed(Line line, @Nullable Direction face) {
        return link != null && (receiving(line) || face != null && outlet(line) == face);
    }

    @Nullable EnergyStorage energy(@Nullable Direction face) {
        return exposed(Line.ENERGY, face) ? new QuantumPort.Power(this, face, link) : null;
    }

    @Nullable Storage<ItemVariant> inventory(@Nullable Direction face) {
        return exposed(Line.ITEMS, face)
                ? new QuantumPort.Slot<>(this, Line.ITEMS, face, link, link.items, ItemVariant.blank()) : null;
    }

    @Nullable Storage<FluidVariant> fluids(@Nullable Direction face) {
        boolean wet = exposed(Line.LIQUID, face), gas = exposed(Line.CHEMICAL, face);
        if (!wet && !gas) return null;
        var parts = new ArrayList<Storage<FluidVariant>>(2);
        if (wet) parts.add(new QuantumPort.Slot<>(this, Line.LIQUID, face, link, link.liquid, FluidVariant.blank()));
        if (gas) parts.add(new QuantumPort.Slot<>(this, Line.CHEMICAL, face, link, link.gas, FluidVariant.blank()));
        return parts.size() == 1 ? parts.getFirst() : new CombinedStorage<>(parts);
    }

    private boolean ready(Line line) {
        if (link == null || outlet(line) == null) return false;
        return switch (line) {
            case ENERGY -> link.power.getAmount() > 0;
            case ITEMS -> link.items.amount > 0;
            case LIQUID -> link.liquid.amount > 0;
            case CHEMICAL -> link.gas.amount > 0;
            case HEAT -> link.heat() > 0.1;
        };
    }

    void wake() {
        if (isRemoved() || !(level instanceof ServerLevel world)) return;
        for (var line : LINES) if (ready(line)) {
            world.scheduleTick(worldPosition, Juganism.entangloporter, INTERVAL);
            return;
        }
    }

    void pulse(ServerLevel world) {
        var shared = link;
        if (shared == null || shared.sending) return;
        shared.sending = true;
        try {
            for (var line : LINES) {
                var side = outlet(line);
                if (side == null || !ready(line) || !available(shared, side)) continue;
                switch (line) {
                    case ENERGY -> EnergyNetworks.pushToNeighbors(world, worldPosition, shared.power,
                            Juganism.CUBES.getLast().rate * INTERVAL, List.of(side));
                    case ITEMS -> ItemNetworks.push(world, worldPosition, side, shared.items, 64, Set.of(worldPosition));
                    case LIQUID -> FluidNetworks.pushToNeighbors(world, worldPosition, shared.liquid,
                            Juganism.FLUID_TANKS.getLast().rate * INTERVAL, List.of(side));
                    case CHEMICAL -> FluidNetworks.pushToNeighbors(world, worldPosition, shared.gas,
                            Juganism.CHEMICAL_TANKS.getLast().rate * INTERVAL, List.of(side));
                    case HEAT -> sendHeat(world, side, shared);
                }
            }
        } finally {
            shared.sending = false;
        }
        wake();
    }

    @Nullable HeatSink heatInput() { return receiving(Line.HEAT) ? this : null; }
    @Override public boolean needsHeat() {
        return receiving(Line.HEAT) && available(link, null) && !link.sending && link.heat() < QuantumStore.MAX_HEAT;
    }
    @Override public double temperature() { return link == null ? 300 : link.temperature(); }
    @Override public double addHeat(double amount) {
        return amount > 0 && needsHeat() ? link.changeHeat(amount) : 0;
    }

    private void sendHeat(ServerLevel world, Direction side, QuantumStore.Link shared) {
        served.clear();
        for (var route : heatNetwork.routes(world, worldPosition, side)) {
            var sink = route.resolve(world);
            if (sink == null || sink instanceof QuantumEntity || served.contains(sink)) continue;
            served.add(sink);
            double difference = shared.temperature() - sink.temperature();
            if (difference <= 0) continue;
            double offer = Math.min(shared.heat(), difference * QuantumStore.HEAT_CAPACITY * INTERVAL / route.resistance());
            double accepted = sink.addHeat(offer * route.efficiency());
            shared.changeHeat(-accepted / route.efficiency());
        }
        served.clear();
    }

    @Override public Component getDisplayName() { return Juganism.entangloporter.getName(); }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return worldPosition; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return allows(player) ? new QuantumMenu(id, inventory, this) : null;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (key != null) {
            output.store("owner", UUIDUtil.CODEC, key.owner());
            output.putInt("frequency", key.frequency());
        }
        output.putInt("ports", settings);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        leave();
        key = input.read("owner", UUIDUtil.CODEC)
                .map(owner -> new QuantumStore.Key(owner, Math.clamp(input.getIntOr("frequency", 0), 0, 15))).orElse(null);
        settings = input.getIntOr("ports", 0) & 0x7fff;
        if (level instanceof ServerLevel server) join(server);
    }
}
