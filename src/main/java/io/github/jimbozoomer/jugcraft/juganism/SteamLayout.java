package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;

/** One validated shell shared by all its valves. Retain positions only, never chunks or entities. */
record SteamLayout(WorkshopShell box, BlockPos owner, List<BlockPos> activeParts, long waterMb, long steamMb,
                   long energy, int limit, int blades, int coils, int vents, int condensers) {
    static final int MAX_BLADES = 28, PER_COIL = 4, FULL_YIELD = 10;
    int effectiveBlades() { return Math.min(MAX_BLADES, Math.min(blades, PER_COIL * coils)); }

    static String assemble(ServerLevel level, BlockPos pos, boolean turbine, long version, long until) {
        Block frame = turbine ? turbineCasing : boilerCasing;
        Block valve = turbine ? turbineValve : boilerValve;
        var box = WorkshopShell.find(level, pos, b -> b == frame || b == valve || b == structuralGlass
                || turbine && b == turbineVent);
        if (box == null) return "Check the frame and put valves on flat faces.";
        int w = box.width(), h = box.height(), d = box.depth();
        if (turbine && (w < 5 || d < 5 || h < 5 || w % 2 == 0 || d % 2 == 0))
            return "Use odd sides at least 5 wide and 5 deep. Minimum height 5.";
        if (!turbine && h < 4) return "Raise the boiler to at least four layers.";
        var ports = new ArrayList<SteamPlant>();
        var parts = new ArrayList<BlockPos>();
        var coils = new HashSet<BlockPos>();
        var middle = box.min().offset(w / 2, 0, d / 2);
        int split = Integer.MIN_VALUE, plates = 0, lowVent = Integer.MAX_VALUE, lowPart = Integer.MAX_VALUE;
        int highest = box.min().getY(), blades = 0, vents = 0, condensers = 0;
        BlockPos owner = null, first = null, complex = null;
        for (var p : BlockPos.betweenClosed(box.min(), box.max())) {
            var state = level.getBlockState(p);
            int edges = box.edges(p), y = p.getY();
            if (edges == 0 && state.isAir()) continue;
            if (!ClaimTransfers.allowed(level, pos, p)) return "Keep the structure within one land owner.";
            if (edges > 0) {
                if (state.is(frame)) continue;
                if (edges > 1) return "Use casing on every edge and corner.";
                if (state.is(structuralGlass)) continue;
                if (!(level.getBlockEntity(p) instanceof SteamPlant port) || port.isRemoved())
                    return "Fill every wall with casing, glass or matching ports.";
                if (turbine && state.is(turbineVent)) {
                    vents++;
                    lowVent = Math.min(lowVent, y);
                } else if (state.is(valve)) {
                    if (first == null) first = p.immutable();
                    if (port.hasContents()) {
                        if (owner != null) return "Remove one filled valve. Two reservoirs cannot merge.";
                        owner = p.immutable();
                    }
                } else return "Use matching valves in the walls.";
                ports.add(port);
            } else if (state.is(pressureDisperser)) {
                if (plates > 0 && y != split) return "Put all Pressure Dispersers on one floor.";
                split = y;
                plates++;
            } else if (!turbine) {
                if (!state.is(superheatingElement)) return "Leave only elements and dispersers inside the boiler.";
                highest = Math.max(highest, y);
                parts.add(p.immutable());
            } else if (state.is(rotationalComplex) || state.is(turbineRotor)) {
                if (p.getX() != middle.getX() || p.getZ() != middle.getZ()) return "Center the rotor column.";
                if (state.is(rotationalComplex)) {
                    if (complex != null) return "Use just one Rotational Complex.";
                    complex = p.immutable();
                } else {
                    blades += state.getValue(SteamBlock.Rotor.BLADES);
                    highest = Math.max(highest, y);
                    parts.add(p.immutable());
                }
            } else if (state.is(electromagneticCoil) || state.is(saturatingCondenser)) {
                lowPart = Math.min(lowPart, y);
                if (state.is(electromagneticCoil)) coils.add(p.immutable());
                else {
                    if (!JugcraftConfig.isFeatureEnabled("tin")) return "Remove disabled Saturating Condensers.";
                    condensers++;
                }
            } else return "Clear the inside of the turbine.";
        }
        if (first == null) return "Add a valve to the face of the structure.";
        if (owner == null) owner = first;
        int needed = (w - 2) * (d - 2) - (turbine ? 1 : 0);
        if (plates != needed) return "Complete a layer of " + needed + " Pressure Dispersers.";
        if (parts.isEmpty() || highest >= split) return turbine
                ? "Fit rotors below the dispersers." : "Install Superheating Elements below the dispersers.";
        int lower = split - box.min().getY();
        if (turbine) {
            if (complex == null || complex.getY() != split) return "Center a Rotational Complex in the disperser floor.";
            if (parts.size() != lower - 1) return "Fill the rotor column from the floor to the complex.";
            if ((Math.min(w, d) - 3) / 2 < (lower + 1) / 4) return "Widen the housing or shorten the shaft.";
            if (blades == 0 || blades > MAX_BLADES) return "Fit one to 28 blades, up to two per rotor.";
            if (lowPart <= split) return "Move coils and condensers above the complex.";
            if (coils.isEmpty() || !connected(coils, complex.above())) return "Connect all coils above the complex.";
            if (vents == 0 || lowVent <= split) return "Place turbine vents above the disperser layer.";
        } else if (!connected(new HashSet<>(parts), parts.getFirst())) {
            return "Connect the Superheating Elements face to face.";
        }
        int bottom = w * d * lower;
        long water = turbine ? 64_000L * condensers : 16_000L * (bottom - parts.size());
        long steam = turbine ? 64_000L * bottom : 160_000L * w * d * (h - lower - 1);
        int limit = turbine ? (int)Math.min(32_000L * vents, 1280L * bottom * plates)
                : Math.toIntExact(320_000L * parts.size());
        var layout = new SteamLayout(box, owner, List.copyOf(parts), water, steam,
                turbine ? 16_000_000L * box.volume() : 0, limit, blades, coils.size(), vents, condensers);
        for (var port : ports) port.bind(layout, version, until);
        return "";
    }

    private static boolean connected(HashSet<BlockPos> cells, BlockPos first) {
        if (!cells.contains(first)) return false;
        var remaining = new HashSet<>(cells);
        var queue = new ArrayDeque<BlockPos>();
        remaining.remove(first);
        queue.add(first);
        while (!queue.isEmpty() && !remaining.isEmpty()) {
            var pos = queue.removeFirst();
            for (Direction face : Direction.values()) {
                var other = pos.relative(face);
                if (remaining.remove(other)) queue.addLast(other);
            }
        }
        return remaining.isEmpty();
    }
}
