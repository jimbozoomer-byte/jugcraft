package io.github.jimbozoomer.jugcraft.juganism;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/** Per-link counters. Allocate transactional meters only while a player is watching.
 * Simulations and even committed children of a rolled-back transaction leave no trace. */
final class QuantumFlow {
    static final int PORT = 0, PAD = 5, PUMP = 6, MINER = 7, FAMILIES = 8;
    static final int POWER = 0, ITEMS = 1, LIQUID = 2, GAS = 3;
    final int[] online = new int[FAMILIES];
    private Window window;
    private int viewers;

    static final class Meter extends SnapshotParticipant<Long> {
        private long count;

        void add(long amount, TransactionContext transaction) {
            if (amount <= 0) return;
            updateSnapshots(transaction);
            count += amount;
        }
        @Override protected Long createSnapshot() { return count; }
        @Override protected void readSnapshot(Long snapshot) { count = snapshot; }
    }

    static final class Window {
        private final Meter[] meters = new Meter[8];
        final long[] families = new long[FAMILIES];

        Window() {
            for (int i = 0; i < meters.length; i++) meters[i] = new Meter();
        }
        long input(int line) { return line < 4 ? meters[2 * line].count : 0; }
        long output(int line) { return line < 4 ? meters[2 * line + 1].count : 0; }
        long family(int index) {
            if (index != PORT) return families[index];
            long total = output(POWER);
            for (int i = 1; i < families.length; i++) total -= families[i];
            return Math.max(0, total);
        }
    }

    Window watch() {
        if (viewers++ == 0) window = new Window();
        return window;
    }
    void close() {
        if (--viewers == 0) window = null;
    }
    long record(int line, boolean input, long amount, TransactionContext tx) {
        if (window != null) window.meters[line * 2 + (input ? 0 : 1)].add(amount, tx);
        return amount;
    }
    void delivered(int family, long amount) {
        if (window == null || amount <= 0) return;
        if (family == PAD) window.meters[1].count += amount; // direct inventory debit, no transfer transaction
        window.families[family] += amount;
    }

    /** A loaded machine holds the subscription. The frequency retains no world or block references. */
    static final class Connection {
        private QuantumFlow flow;
        private int family;
        void join(QuantumStore.Link link, int index) {
            leave();
            if (link == null) return;
            flow = link.flow;
            family = index;
            flow.online[family]++;
        }
        void leave() {
            if (flow == null) return;
            flow.online[family]--;
            flow = null;
        }
    }
}
