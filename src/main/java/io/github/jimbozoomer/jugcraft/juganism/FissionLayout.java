package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;

/** Validation result shared by all ports of a loaded structure. */
record FissionLayout(WorkshopShell box, BlockPos owner, ReactorLogic.Group logic, int assemblies, int columns) {
    static String assemble(ServerLevel level, BlockPos pos, long version, long until) {
        var box = WorkshopShell.find(level, pos, b -> b == fissionCasing || b == fissionPort
                || b == structuralGlass || b == fissionLogic);
        if (box == null) return "Check the frame, flat ports and loaded chunks.";
        if (box.height() < 4) return "Raise the frame to at least four blocks.";
        var ports = new ArrayList<FissionPlant>();
        var logic = new ReactorLogic.Group();
        BlockPos owner = null;
        int assemblies = 0, columns = 0;
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = box.min().getX(); x <= box.max().getX(); x++) {
            for (int z = box.min().getZ(); z <= box.max().getZ(); z++) {
                int stack = 0;
                boolean capped = false;
                for (int y = box.min().getY(); y <= box.max().getY(); y++) {
                    cursor.set(x, y, z);
                    if (!ClaimTransfers.allowed(level, pos, cursor)) return "Keep the whole structure under one land owner.";
                    var state = level.getBlockState(cursor);
                    int edges = box.edges(cursor);
                    if (edges >= 2) {
                        if (!state.is(fissionCasing)) return "Use Reactor Casing along all edges.";
                    } else if (edges == 1) {
                        if (state.is(fissionCasing) || state.is(structuralGlass)) continue;
                        if (state.is(fissionLogic)) {
                            logic.add(cursor, box.outside(cursor), state);
                            continue;
                        }
                        if (!state.is(fissionPort) || !(level.getBlockEntity(cursor) instanceof FissionPlant port)
                                || port.isRemoved()) return "Close each wall with casing, glass or ports.";
                        if (port.hasContents()) {
                            if (owner != null) return "Only one port can bring stored contents into the frame.";
                            owner = cursor.immutable();
                        }
                        ports.add(port);
                    } else if (state.is(fissionAssembly)) {
                        if (capped || y != box.min().getY() + stack + 1) return "Start each assembly column on the floor.";
                        stack++;
                        assemblies++;
                    } else if (state.is(fissionControl)) {
                        if (capped || stack == 0) return "Place one Control Rod Assembly above each fuel column.";
                        columns++;
                        capped = true;
                    } else if (!state.isAir() || stack > 0 && !capped) {
                        return "Cap each fuel column and leave the other interior blocks empty.";
                    }
                }
                if (stack > 0 && !capped) return "Place a Control Rod Assembly on top of each fuel column.";
            }
        }
        if (columns == 0) return "Add a fuel column with a Control Rod Assembly on top.";
        if (ports.isEmpty()) return "Place a port in a flat wall.";
        if (owner == null) owner = ports.getFirst().getBlockPos();
        var layout = new FissionLayout(box, owner, logic, assemblies, columns);
        for (var port : ports) port.bind(layout, version, until);
        return "";
    }
}
