package io.github.jimbozoomer.jugcraft.juganism;

import java.util.Arrays;

/** Port indexes are relative to the housing so both the config and the intake history rotate with it. */
final class Distribution {
    static final int INPUT = 1, OUTPUT = 2, BOTH = 3;
    static final int SIDES = 6, BATCH = 64;
    final int[] mode = {OUTPUT, OUTPUT, OUTPUT, INPUT, 0, 0};
    final int[] weight = {22, 21, 21, 0, 0, 0};
    final int[] color = {-1, -1, -1, -1, -1, -1};
    final int[] cursor = new int[SIDES + 1]; // Last entry is hand-fed stock.
    int edited;
    boolean weighted, waitForAll;

    boolean output(int face) { return (mode[face] & OUTPUT) != 0; }
    int outputs() {
        int count = 0;
        for (int i = 0; i < SIDES; i++) if (output(i)) count++;
        return count;
    }

    void reset() { Arrays.fill(cursor, 0); }

    void balance() {
        int n = outputs(), index = 0;
        for (int f = 0; f < SIDES; f++)
            weight[f] = output(f) ? BATCH / n + (index++ < BATCH % n ? 1 : 0) : 0;
        edited = 0;
        reset();
    }

    void cycle(int face) {
        boolean wasOutput = output(face);
        mode[face] = (mode[face] + 1) % 4;
        if (wasOutput != output(face)) {
            int old = weight[face];
            weight[face] = output(face) ? BATCH / outputs() : 0;
            edited &= ~(1 << face);
            if (outputs() < 2) balance();
            else redistribute(face, old - weight[face]);
        }
        reset();
    }

    boolean adjust(int face, int change) {
        int count = outputs();
        if (count < 2 || !output(face)) return false;
        int next = Math.clamp(weight[face] + change, 1, BATCH + 1 - count);
        int diff = next - weight[face];
        if (diff == 0) return false;
        weight[face] = next;
        redistribute(face, -diff);
        edited |= 1 << face;
        weighted = true;
        reset();
        return true;
    }

    private void redistribute(int face, int diff) {
        // Prefer faces that have not been explicitly edited. Keep one item on every outlet.
        for (int pass = 0; pass < 2 && diff != 0; pass++) {
            for (int n = 0; n < BATCH && diff != 0; n++) {
                int best = -1;
                for (int i = 0; i < SIDES; i++) {
                    if (i == face || !output(i) || pass == 0 && (edited & 1 << i) != 0) continue;
                    if (diff < 0 && weight[i] <= 1) continue;
                    if (best < 0 || (diff > 0 ? weight[i] < weight[best] : weight[i] > weight[best])) best = i;
                }
                if (best < 0) break;
                int delta = Integer.signum(diff);
                weight[best] += delta;
                diff -= delta;
            }
        }
    }

    // One smooth weighted round-robin period. Six faces, at most 64 entries, no per-item network calls.
    int[] wheel(int incoming) {
        int total = 0;
        for (int i = 0; i < SIDES; i++) if (output(i) && i != incoming) total += weighted ? weight[i] : 1;
        int[] result = new int[total], credit = new int[SIDES];
        for (int j = 0; j < total; j++) {
            int best = -1;
            for (int i = 0; i < SIDES; i++) {
                if (i == incoming || !output(i)) continue;
                credit[i] += weighted ? weight[i] : 1;
                if (best < 0 || credit[i] > credit[best]) best = i;
            }
            credit[best] -= total;
            result[j] = best;
        }
        return result;
    }

    /** Each inlet receives its own assignment. An item can never leave via its entry face. */
    record Plan(int[] give, int[] take, int[] next, int sent) {}

    Plan plan(int[] stock, int[] capacity) {
        int[] give = new int[SIDES], take = new int[stock.length], next = cursor.clone();
        int sent = 0;
        for (int from = 0; from < stock.length; from++) {
            if (stock[from] == 0) continue;
            var wheel = wheel(from);
            if (wheel.length == 0) continue;
            int skipped = 0, pos = cursor[from] % wheel.length;
            while (take[from] < stock[from] && skipped < wheel.length) {
                int out = wheel[pos];
                pos = (pos + 1) % wheel.length;
                if (give[out] >= capacity[out]) {
                    skipped++;
                    continue;
                }
                skipped = 0;
                give[out]++;
                take[from]++;
                next[from] = pos;
                sent++;
            }
        }
        return new Plan(give, take, next, sent);
    }
}
