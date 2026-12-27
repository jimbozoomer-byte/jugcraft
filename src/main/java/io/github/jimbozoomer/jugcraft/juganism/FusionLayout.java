package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;

/** GENERATORS uses a five by five diamond on each face. Twelve frame blocks are shared by two faces. */
record FusionLayout(BlockPos center, BlockPos top, ReactorLogic.Group logic, List<BlockPos> outputs) {
    enum Part { OUTSIDE, INSIDE, FRAME, PANEL, CONTROL }
    private record Site(BlockPos offset, Part part, Direction normal) {}
    private static final List<Site> SITES = sites();

    static Part part(int x, int y, int z) {
        int ax = Math.abs(x), ay = Math.abs(y), az = Math.abs(z);
        int reach = Math.max(ax, Math.max(ay, az));
        int radius = ax + ay + az;
        if (reach < 2) return Part.INSIDE;
        if (reach > 2 || radius > 4) return Part.OUTSIDE;
        if (radius == 4) return Part.FRAME;
        if (y == 2 && x == 0 && z == 0) return Part.CONTROL;
        return Part.PANEL;
    }

    private static List<Site> sites() {
        var result = new ArrayList<Site>();
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            Part part = part(x, y, z);
            if (part == Part.OUTSIDE) continue;
            var delta = new BlockPos(x, y, z);
            Direction normal = Direction.UP;
            if (part == Part.PANEL) for (var face : Direction.values())
                if (delta.get(face.getAxis()) == face.getAxisDirection().getStep() * 2) normal = face;
            result.add(new Site(delta, part, normal));
        }
        return List.copyOf(result);
    }

    private record Binding(FusionPlant node, Direction side) {}

    static String assemble(ServerLevel world, BlockPos clicked, long version, long expires) {
        String hint = "Place the controller on top, in the middle.";
        for (var candidate : SITES) {
            if (candidate.part != Part.CONTROL && candidate.part != Part.PANEL) continue;
            var center = clicked.subtract(candidate.offset);
            var top = center.above(2);
            if (!world.hasChunkAt(top) || !world.getBlockState(top).is(fusionController)) continue;
            if (!world.hasChunksAt(center.offset(-2,-2,-2), center.offset(2,2,2))) {
                hint = "Load the entire fusion reactor.";
                continue;
            }
            hint = check(world, top, center, version, expires);
            if (hint.isEmpty()) return hint;
        }
        return hint;
    }

    private static String check(ServerLevel world, BlockPos top, BlockPos center, long version, long expires) {
        var taps = new ArrayList<Binding>();
        var logic = new ReactorLogic.Group();
        var outlets = new ArrayList<BlockPos>();
        int focus = 0, ports = 0;
        for (var site : SITES) {
            var at = center.offset(site.offset);
            if (!ClaimTransfers.allowed(world, top, at)) return "Build the reactor under one land owner.";
            var state = world.getBlockState(at);
            if (site.part == Part.INSIDE) {
                if (!state.isAir()) return "Clear the middle three by three by three.";
                continue;
            }
            if (site.part == Part.FRAME) {
                if (!state.is(fusionFrame)) return "Missing frame at " + at.toShortString();
                continue;
            }
            if (site.part == Part.PANEL) {
                if (state.is(fusionFrame) || state.is(reactorGlass)) continue;
                if (state.is(fusionLogic)) {
                    logic.add(at, site.normal, state);
                    continue;
                }
                if (state.is(focusMatrix)) focus++;
                else if (state.is(fusionPort)) ports++;
                else return "Missing panel at " + at.toShortString();
            }
            if (!(world.getBlockEntity(at) instanceof FusionPlant node) || node.isRemoved())
                return "Replace the control or port at " + at.toShortString();
            if (node.output()) outlets.add(at);
            taps.add(new Binding(node, site.normal));
        }
        if (focus == 0) return "Fit a Laser Focus Matrix in a panel.";
        if (ports < 2) return "Fit two or more Fusion Reactor Ports.";
        var layout = new FusionLayout(center, top, logic, List.copyOf(outlets));
        for (var binding : taps) binding.node.bind(layout, binding.side, version, expires);
        return "";
    }
}
