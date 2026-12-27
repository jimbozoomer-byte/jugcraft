package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Per-server directory. No saved remote inventory and no forced tickets. */
final class RadioactiveLinks {
    record Channel(@Nullable UUID owner, int number) {}
    private final Map<Channel, Route> routes = new HashMap<>();

    Route join(Channel key, RadioactiveEntity endpoint) {
        var route = routes.computeIfAbsent(key, Route::new);
        var peers = endpoint.receiving ? route.receivers : route.senders;
        if (!peers.contains(endpoint)) peers.add(endpoint);
        return route;
    }

    final class Route {
        private final Channel key;
        private final ArrayList<RadioactiveEntity> senders = new ArrayList<>(), receivers = new ArrayList<>();
        private int cursor;

        private Route(Channel key) { this.key = key; }

        void leave(RadioactiveEntity endpoint) {
            senders.remove(endpoint);
            receivers.remove(endpoint);
            if (receivers.isEmpty() && senders.isEmpty()) routes.remove(key);
        }

        int peers(boolean receiving) { return (receiving ? senders : receivers).size(); }

        /** Visit at most 64 receivers in a pulse. Advance even when all are blocked or a supply is scarce. */
        long send(RadioactiveEntity from, long tick) {
            int size = receivers.size();
            if (size == 0) return 0;
            int visits = Math.min(64, size);
            long moved = 0;
            for (int i = 0; i < visits && !from.empty(); i++) {
                int index = Math.floorMod(cursor++, size);
                var to = receivers.get(index);
                if (to.route != this || !to.receiving) continue;
                long remaining = from.transferable();
                if (remaining <= 0) break;
                long share = Math.ceilDiv(remaining, (visits - i) * RadioactiveEntity.MB) * RadioactiveEntity.MB;
                moved += from.sendTo(to, tick, share);
            }
            return moved;
        }
    }
}
