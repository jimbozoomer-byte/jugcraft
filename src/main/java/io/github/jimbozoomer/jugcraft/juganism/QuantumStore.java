package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleItemStorage;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** A frequency is saved once, even when its last physical entangloporter is dismantled. */
final class QuantumStore extends SavedData {
    static final long MB = FluidNetworks.DROPLETS_PER_MB;
    static final double HEAT_CAPACITY = 100;
    static final double MAX_HEAT = 10_000_000;
    record Key(UUID owner, int frequency) {}
    private record Saved(UUID owner, int frequency, long energy, ItemStack item,
                         Optional<StoredFluid> liquid, Optional<StoredFluid> gas, double heat) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Saved::owner),
                Codec.intRange(0, 15).fieldOf("frequency").forGetter(Saved::frequency),
                Codec.LONG.fieldOf("je").forGetter(Saved::energy),
                ItemStack.OPTIONAL_CODEC.fieldOf("item").forGetter(Saved::item),
                StoredFluid.CODEC.optionalFieldOf("liquid").forGetter(Saved::liquid),
                StoredFluid.CODEC.optionalFieldOf("gas").forGetter(Saved::gas),
                Codec.DOUBLE.fieldOf("heat").forGetter(Saved::heat)
        ).apply(i, Saved::new));
    }

    static final Codec<QuantumStore> CODEC = Saved.CODEC.listOf().xmap(QuantumStore::new,
            store -> store.channels.values().stream().filter(link -> !link.empty()).map(Link::save).toList());
    private static final SavedDataType<QuantumStore> TYPE = new SavedDataType<>(Jugcraft.id("quantum_channels"),
            QuantumStore::new, CODEC, null);
    private final Map<Key, Link> channels = new HashMap<>();
    final RadioactiveLinks radioactive = new RadioactiveLinks();

    private QuantumStore() {}
    private QuantumStore(List<Saved> saved) {
        for (var snapshot : saved) link(new Key(snapshot.owner(), snapshot.frequency())).load(snapshot);
    }

    static QuantumStore get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    Link peek(Key key) { return channels.get(key); }
    int active(UUID owner) {
        int mask = 0;
        for (int i = 0; i < 16; i++) {
            Link link = peek(new Key(owner, i));
            if (link == null) continue;
            if (!link.empty()) mask |= 1 << i;
            else for (int count : link.flow.online) if (count > 0) { mask |= 1 << i; break; }
        }
        return mask;
    }
    Link link(Key key) { return channels.computeIfAbsent(key, Link::new); }

    final class Link {
        final Key key;
        final QuantumFlow flow = new QuantumFlow();
        final Set<QuantumEntity> outputs = new LinkedHashSet<>();

        private void changed() {
            setDirty();
            if (!sending) for (var port : outputs) port.wake();
        }

        void pay(long amount) {
            if (amount <= 0 || amount > power.getAmount()) throw new IllegalArgumentException("Quantum debit");
            power.setAmount(power.getAmount() - amount);
            flow.delivered(QuantumFlow.PAD, amount);
            setDirty();
        }

        final SimpleEnergyStorage power;
        final SingleItemStorage items = new SingleItemStorage() {
            @Override public long insert(ItemVariant resource, long amount, TransactionContext tx) {
                return flow.record(QuantumFlow.ITEMS, true, super.insert(resource, amount, tx), tx);
            }
            @Override public long extract(ItemVariant resource, long amount, TransactionContext tx) {
                return flow.record(QuantumFlow.ITEMS, false, super.extract(resource, amount, tx), tx);
            }
            @Override protected long getCapacity(ItemVariant key) {
                return key.isBlank() ? 64 : key.toStack().getMaxStackSize();
            }
            @Override protected boolean canInsert(ItemVariant key) { return QioStorage.accepts(key); }
            @Override protected void onFinalCommit() { changed(); }
        };
        final SingleFluidStorage liquid, gas;
        private double heat;
        boolean sending;

        private Link(Key key) {
            this.key = key;
            // The supplied buffer defaults follow the Ultimate cube and both Ultimate tank sizes.
            long maximum = Juganism.CUBES.getLast().capacity;
            power = new SimpleEnergyStorage(maximum, maximum, maximum, this::changed) {
                @Override public long insert(long amount, TransactionContext tx) {
                    return flow.record(QuantumFlow.POWER, true, super.insert(amount, tx), tx);
                }
                @Override public long extract(long amount, TransactionContext tx) {
                    return flow.record(QuantumFlow.POWER, false, super.extract(amount, tx), tx);
                }
            };
            liquid = tank(false, Juganism.FLUID_TANKS.getLast().capacity);
            gas = tank(true, Juganism.CHEMICAL_TANKS.getLast().capacity);
        }

        private SingleFluidStorage tank(boolean chemical, long capacity) {
            return new SingleFluidStorage() {
                @Override public long insert(FluidVariant resource, long amount, TransactionContext tx) {
                    return flow.record(chemical ? QuantumFlow.GAS : QuantumFlow.LIQUID, true, super.insert(resource, amount, tx), tx);
                }
                @Override public long extract(FluidVariant resource, long amount, TransactionContext tx) {
                    return flow.record(chemical ? QuantumFlow.GAS : QuantumFlow.LIQUID, false, super.extract(resource, amount, tx), tx);
                }
                @Override protected long getCapacity(FluidVariant key) { return capacity; }
                @Override protected boolean canInsert(FluidVariant key) {
                    // Legacy stock may still be withdrawn, but new radioactive inputs need the isolated network.
                    return !key.isBlank() && (key.getFluid() instanceof GasFluid) == chemical
                            && (!chemical || !RadioactiveEntity.accepts(key));
                }
                @Override protected void onFinalCommit() { changed(); }
            };
        }

        double temperature() { return 300 + heat / HEAT_CAPACITY; }
        double heat() { return heat; }

        double changeHeat(double amount) {
            if (!Double.isFinite(amount)) return 0;
            double before = heat;
            heat = Math.clamp(heat + amount, 0, MAX_HEAT);
            if (before != heat) changed();
            return heat - before;
        }

        boolean empty() {
            return power.getAmount() == 0 && items.amount == 0 && liquid.amount == 0 && gas.amount == 0 && heat == 0;
        }

        private Saved save() {
            var stack = items.amount > 0 ? items.variant.toStack((int)items.amount) : ItemStack.EMPTY;
            return new Saved(key.owner(), key.frequency(), power.getAmount(), stack,
                    Optional.ofNullable(StoredFluid.of(liquid)), Optional.ofNullable(StoredFluid.of(gas)), heat);
        }

        private void load(Saved saved) {
            power.setAmount(saved.energy());
            if (!saved.item().isEmpty()) {
                items.variant = ItemVariant.of(saved.item());
                items.amount = saved.item().getCount();
            }
            saved.liquid().ifPresent(v -> v.restore(liquid));
            saved.gas().ifPresent(v -> v.restore(gas));
            heat = Double.isFinite(saved.heat()) ? Math.clamp(saved.heat(), 0, MAX_HEAT) : 0;
        }
    }
}
