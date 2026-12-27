package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Cached API handles must stop working after removal, retuning or loss of permission. */
class QuantumPort {
    private final QuantumEntity endpoint;
    private final QuantumEntity.Line line;
    private final @Nullable Direction face;
    private final QuantumStore.Link buffer;

    QuantumPort(QuantumEntity endpoint, QuantumEntity.Line line, @Nullable Direction face, QuantumStore.Link buffer) {
        this.endpoint = endpoint;
        this.line = line;
        this.face = face;
        this.buffer = buffer;
    }

    public boolean supportsInsertion() {
        return !buffer.sending && endpoint.receiving(line) && endpoint.available(buffer, face);
    }

    public boolean supportsExtraction() {
        return !buffer.sending && face != null && face == endpoint.outlet(line) && endpoint.available(buffer, face);
    }

    boolean accessible() { return supportsInsertion() || supportsExtraction(); }

    static final class Power extends QuantumPort implements EnergyStorage {
        private final EnergyStorage power;

        Power(QuantumEntity device, @Nullable Direction side, QuantumStore.Link shared) {
            super(device, QuantumEntity.Line.ENERGY, side, shared);
            power = shared.power;
        }

        @Override public Object transferIdentity() { return power; }
        @Override public long getCapacity() { return accessible() ? power.getCapacity() : 0; }
        @Override public long getAmount() { return accessible() ? power.getAmount() : 0; }
        @Override public long insert(long amount, TransactionContext tx) {
            return supportsInsertion() ? power.insert(amount, tx) : 0;
        }
        @Override public long extract(long amount, TransactionContext tx) {
            return supportsExtraction() ? power.extract(amount, tx) : 0;
        }
    }

    static final class Slot<T> extends QuantumPort implements SingleSlotStorage<T> {
        private final SingleSlotStorage<T> storage;
        private final T blank;

        Slot(QuantumEntity device, QuantumEntity.Line line, @Nullable Direction side, QuantumStore.Link shared,
             SingleSlotStorage<T> storage, T blank) {
            super(device, line, side, shared);
            this.storage = storage;
            this.blank = blank;
        }

        @Override public boolean isResourceBlank() { return !accessible() || storage.isResourceBlank(); }
        @Override public T getResource() { return accessible() ? storage.getResource() : blank; }
        @Override public long getAmount() { return accessible() ? storage.getAmount() : 0; }
        @Override public long getCapacity() { return accessible() ? storage.getCapacity() : 0; }
        @Override public long insert(T resource, long amount, TransactionContext tx) {
            return supportsInsertion() ? storage.insert(resource, amount, tx) : 0;
        }
        @Override public long extract(T resource, long amount, TransactionContext tx) {
            return supportsExtraction() ? storage.extract(resource, amount, tx) : 0;
        }
    }
}
