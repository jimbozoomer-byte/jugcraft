package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/** The seven-wide, clipped CORE face stencil. The twelve outer edges are each shared by two faces. */
record SpsLayout(BlockPos center, BlockPos master, int coils, int ports) {
    static final int RADIUS = 3;
    private static final Direction[] NORMALS = Direction.values();
    enum Part { OUTSIDE, RIM, PANEL, INSIDE }
    private record Site(BlockPos delta, Part part, @Nullable Direction outside) {}
    private record Connection(SpsPlant cell, Direction face, boolean power) {}
    private static final List<Site> SITES = sites();

    static Part part(int x, int y, int z) {
        int a = Math.abs(x), b = Math.abs(y), c = Math.abs(z);
        int reach = Math.max(a, Math.max(b, c));
        if (reach < RADIUS) return Part.INSIDE;
        if (reach > RADIUS || a + b + c > 7) return Part.OUTSIDE;
        return a + b + c == 7 || a + b == 6 || a + c == 6 || b + c == 6 ? Part.RIM : Part.PANEL;
    }
    private static List<Site> sites() {
        var cells = new ArrayList<Site>();
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            var part = part(x, y, z);
            if (part == Part.OUTSIDE) continue;
            var pos = new BlockPos(x, y, z);
            Direction side = null;
            if (part == Part.PANEL) for (var dir : NORMALS) {
                if (pos.get(dir.getAxis()) == dir.getAxisDirection().getStep() * RADIUS) side = dir;
            }
            cells.add(new Site(pos, part, side));
        }
        return List.copyOf(cells);
    }
    private static boolean face(Block b) { return b == spsCasing || b == spsPort || b == structuralGlass; }

    static String assemble(ServerLevel world, BlockPos port, long version, long until) {
        // Each port can occupy one of 21 window positions on a face. Derive the two in-plane
        // center coordinates from its rows. Never search distant chunks for an arbitrary center.
        String fault = "Check the seven-wide SPS frame and the clipped corners.";
        for (var outward : NORMALS) {
            var start = port.relative(outward.getOpposite(), RADIUS);
            if (!world.hasChunkAt(start)) continue;
            BlockPos center = start;
            boolean flat = true;
            for (var dir : NORMALS) {
                if (dir.getAxis() == outward.getAxis() || dir.getAxisDirection() != Direction.AxisDirection.POSITIVE) continue;
                int right = extent(world, port, dir), left = extent(world, port, dir.getOpposite());
                if (left == 0 || right == 0 || (right + left != 4 && right + left != 6)) { flat = false; break; }
                center = center.relative(dir, (right - left) / 2);
            }
            if (!flat || !world.hasChunksAt(center.offset(-3,-3,-3), center.offset(3,3,3))) continue;
            if (!world.getBlockState(center).isAir()
                    || !face(world.getBlockState(center.relative(outward.getOpposite(), RADIUS)).getBlock())) continue;
            String result = validate(world, port, center, version, until);
            if (result.isEmpty()) return "";
            fault = result;
        }
        return fault;
    }
    private static int extent(ServerLevel level, BlockPos p, Direction dir) {
        for (int i = 1; i <= 5; i++) {
            var next = p.relative(dir, i);
            if (!level.hasChunkAt(next) || !face(level.getBlockState(next).getBlock())) return i - 1;
        }
        return 5;
    }

    private static String validate(ServerLevel level, BlockPos clicked, BlockPos center, long version, long until) {
        var connections = new ArrayList<Connection>();
        int coils = 0, linked = 0;
        BlockPos owner = null;
        boolean found = false;
        var cursor = new BlockPos.MutableBlockPos();
        for (var site : SITES) {
            cursor.setWithOffset(center, site.delta());
            if (!ClaimTransfers.allowed(level, clicked, cursor)) return "Keep the SPS under one land owner.";
            var state = level.getBlockState(cursor);
            switch (site.part()) {
                case RIM -> {
                    if (!state.is(spsCasing)) return "Use SPS Casing on the rim of each face.";
                }
                case PANEL -> {
                    if (state.is(structuralGlass) || state.is(spsCasing)) continue;
                    if (!state.is(spsPort) || !(level.getBlockEntity(cursor) instanceof SpsPlant cell)
                            || cell.isRemoved()) return "Seal each face with glass, SPS Casing or ports.";
                    var side = site.outside();
                    var inside = level.getBlockState(cursor.relative(side.getOpposite()));
                    boolean power = inside.is(superchargedCoil) && inside.getValue(FACING) == side.getOpposite();
                    if (power) linked++;
                    if (cell.hasContents()) {
                        if (owner != null) return "Use only one port carrying saved contents.";
                        owner = cursor.immutable();
                    }
                    if (cursor.equals(clicked)) found = true;
                    connections.add(new Connection(cell, side, power));
                }
                case INSIDE -> {
                    if (state.is(superchargedCoil)) coils++;
                    else if (!state.isAir()) return "Clear the SPS interior except for coils.";
                }
                case OUTSIDE -> throw new AssertionError();
            }
        }
        if (!found) return "Put the port in a glass panel.";
        if (linked == 0 || coils != linked) return "Fit each Supercharged Coil to the inside of a port, pointing inward.";
        if (owner == null) owner = connections.getFirst().cell().getBlockPos();
        var shape = new SpsLayout(center, owner, coils, connections.size());
        for (var link : connections) link.cell().bind(shape, link.face(), link.power(), version, until);
        return "";
    }
}
