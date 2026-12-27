package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.machine.Footprint;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import io.github.jimbozoomer.jugcraft.space.Spaceflight;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The foundation carries the sockets and controller. Upper cells only need an offset back to it. */
public final class WindTowerBlock extends LargeGeneratorBlock {
    private static final IntegerProperty BASE = IntegerProperty.create("part", 0, 48);
    private static final int CONSOLE = 45, TOP = 36;
    private static final Map<Vec3i, Integer> INDEX = new LinkedHashMap<>();
    private static final Map<Direction, List<Vec3i>> COLUMNS = new java.util.EnumMap<>(Direction.class);
    private static final List<Vec3i> OFFSETS;
    private static final List<List<Direction>> SIDES = new ArrayList<>();

    public enum Wind { CLEAR, ROOF, STILL, BLOCKED, CROWDED, UNLOADED }

    static {
        // Store world offsets once. Mirrored parts share the same state across all four orientations.
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SIDES.add(List.of(facing));
            List<Vec3i> parts = new ArrayList<>();
            for (int y = 1; y <= TOP; y++) for (int z = -3; z <= 5; z++) for (int x = -3; x <= 3; x++) {
                if (!occupied(Math.abs(x), y, z)) continue;
                Vec3i offset = Footprint.rotate(new Vec3i(x, y, z), facing);
                INDEX.computeIfAbsent(offset, ignored -> INDEX.size());
                parts.add(offset);
            }
            COLUMNS.put(facing, List.copyOf(parts));
        }
        OFFSETS = List.copyOf(INDEX.keySet());
    }

    private static boolean occupied(int x, int y, int z) {
        int depth = Math.abs(z);
        if (y == 1) return x <= 3 && depth <= 3 && (x <= 2 && depth <= 2 || x <= 1 || depth <= 1);
        if (y <= 13) return x <= 2 && depth <= 2 || y == 2 && x <= 1 && z == 3;
        if (y <= 30) return x <= 1 && depth <= 1;
        if (y == 31) return x <= 2 && z >= -2 && z <= 4 && (x < 2 || z != 4);
        if (y <= 35) return x <= 2 && z <= 4 && (x < 2 || z > -3 && z < 4)
                || x <= 1 && z == 5 && y <= 34;
        return x <= 1 && depth <= 1 || x == 0 && (z == 3 || z == 4);
    }

    WindTowerBlock(Properties properties) { super(properties, Kind.WIND); }
    @Override public IntegerProperty part() { return BASE; }
    @Override public int cellCount() { return 49; }
    @Override public int height() { return TOP + 1; }

    @Override public BlockPos offset(BlockPos origin, Direction front, int part, int sign) {
        int index = part == 0 ? 24 : part <= 24 ? part - 1 : part;
        return origin.relative(front.getClockWise(), sign * (index % 7 - 3))
                .relative(front, sign * (3 - index / 7));
    }

    @Override public boolean powerPort(BlockState state, BlockPos pos, BlockPos base, @Nullable Direction side) {
        int x = pos.getX() - base.getX(), z = pos.getZ() - base.getZ();
        if (Math.abs(x) == 3 && Math.abs(z) <= 1) return side == null || side.getStepX() * x == 3;
        return Math.abs(z) == 3 && Math.abs(x) <= 1 && (side == null || side.getStepZ() * z == 3);
    }

    @Override long export(ServerLevel world, LargeGeneratorEntity unit, BlockState state, int budget) {
        int sent = 0;
        BlockPos pos = unit.getBlockPos();
        int start = (int)(world.getGameTime() % 12);
        for (int i = 0; i < 12 && sent < budget && unit.energy.getAmount() != 0; i++) {
            int index = (start + i) % 12;
            var side = SIDES.get(index / 3);
            var face = side.getFirst();
            var port = pos.relative(face, 3).relative(face.getClockWise(), index % 3 - 1);
            var target = port.relative(face);
            if (world.hasChunkAt(target) && !world.isEmptyBlock(target) && world.hasChunkAt(port)
                    && world.getBlockState(port).is(this) && ClaimTransfers.allowed(world, pos, port))
                sent += (int)EnergyNetworks.pushToNeighbors(world, port, unit.energy, budget - sent, side);
        }
        return sent;
    }

    @Override public void light(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
        var panel = offset(pos, state.getValue(HORIZONTAL_FACING), CONSOLE, 1);
        if (level.hasChunkAt(panel) && level.getBlockState(panel).is(this))
            level.setBlock(panel, state.setValue(BASE, CONSOLE).setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        var floor = super.ghost(ctx);
        var origin = ctx.getClickedPos();
        var world = ctx.getLevel();
        var face = ctx.getHorizontalDirection().getOpposite();
        var cells = new ArrayList<>(floor.cells());
        var blocked = new ArrayList<>(floor.blocked());
        for (var offset : COLUMNS.get(face)) {
            var at = origin.offset(offset);
            var state = Juganism.windMast.defaultBlockState().setValue(Mast.PART, INDEX.get(offset));
            cells.add(new StructureGhost.Cell(at, state));
            if (world.isOutsideBuildHeight(at) || !world.getWorldBorder().isWithinBounds(at) || !world.hasChunkAt(at)
                    || !world.getBlockState(at).canBeReplaced(BlockPlaceContext.at(ctx, at, Direction.UP))
                    || !world.isUnobstructed(state, at, CollisionContext.empty())
                    || ctx.getPlayer() instanceof ServerPlayer player && (!ClaimTransfers.allowed(world, origin, at)
                    || !Juganism.canModify(player, world, at, Direction.UP, ctx.getItemInHand()))) blocked.add(at);
        }
        clearance(world, origin, face, blocked);
        return new StructureGhost(cells, blocked);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var pos = ctx.getClickedPos();
        boolean crowded = ctx.getLevel() instanceof ServerLevel server && nearby(server, pos);
        if (!crowded) {
            var ghost = ghost(ctx);
            if (ghost.fits()) return ghost.cells().getFirst().state();
        }
        if (ctx.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal(crowded ? "Leave two clear chunks between wind towers."
                    : "Clear a 7 x 7 base and 51 blocks of height. The rotor needs a clear 35-block span."));
        return null;
    }

    @Override public void place(ServerLevel world, BlockPos pos, BlockState state) {
        super.place(world, pos, state);
        for (var offset : COLUMNS.get(state.getValue(HORIZONTAL_FACING))) {
            var piece = Juganism.windMast.defaultBlockState().setValue(Mast.PART, INDEX.get(offset));
            world.setBlock(pos.offset(offset), piece, Block.UPDATE_CLIENTS);
        }
    }

    @Override public void remove(ServerLevel world, BlockPos pos, BlockState state, boolean drop) {
        super.remove(world, pos, state, drop);
        if (state.getValue(BASE) != 0) return;
        for (var offset : COLUMNS.get(state.getValue(HORIZONTAL_FACING))) {
            var at = pos.offset(offset);
            if (world.getBlockState(at) == Juganism.windMast.defaultBlockState().setValue(Mast.PART, INDEX.get(offset)))
                world.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static int output(Level world, BlockPos foot) {
        int low = Math.max(24, world.getMinY());
        int high = Math.min(world.getMaxY(), world.getMinY() + world.dimensionType().logicalHeight() - 1);
        if (high <= low) return 2_250_000;
        int sample = Math.clamp(foot.getY() + TOP, low, high);
        return 2_250_000 + (int)(1_500_000L * (sample - low) / (high - low));
    }

    // The original excludes other towers within two chunks along both axes. Inspect only loaded controllers.
    private static boolean nearby(ServerLevel world, BlockPos pos) {
        var chunks = world.getChunkSource();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var chunk = chunks.getChunkNow((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            if (chunk == null) continue;
            for (var block : chunk.getBlockEntities().values())
                if (block instanceof LargeGeneratorEntity gen && gen.machine instanceof WindTowerBlock
                        && !gen.isRemoved() && !pos.equals(gen.getBlockPos())) return true;
        }
        return false;
    }

    Wind sample(ServerLevel world, BlockPos pos, BlockState state) {
        if (!world.dimensionType().hasSkyLight() || Spaceflight.vacuum(world)) return Wind.STILL;
        var top = pos.above(TOP);
        if (!world.getBlockState(top).is(Juganism.windMast) || !SolarGeneratorEntity.exposed(world, top)) return Wind.ROOF;
        if (nearby(world, pos)) return Wind.CROWDED;
        return clearance(world, pos, state.getValue(HORIZONTAL_FACING), null);
    }

    // Sweep the blade disc, not a 35 x 35 x 35 box. Reuse one mutable position and never load terrain.
    private static Wind clearance(Level level, BlockPos pos, Direction facing, @Nullable List<BlockPos> blocked) {
        var hub = pos.above(33).relative(facing, 3);
        var across = facing.getClockWise();
        var probe = new BlockPos.MutableBlockPos();
        for (int x = -17; x <= 17; x++) {
            probe.setWithOffset(hub, x * across.getStepX(), 0, x * across.getStepZ());
            if (!level.hasChunkAt(probe)) {
                if (blocked == null) return Wind.UNLOADED;
                blocked.add(probe.immutable());
                continue;
            }
            for (int y = -17; y <= 17; y++) {
                if (x * x + y * y > 17 * 17) continue;
                probe.setY(hub.getY() + y);
                if (!level.isOutsideBuildHeight(probe) && level.getWorldBorder().isWithinBounds(probe)) {
                    var obstacle = level.getBlockState(probe);
                    if (obstacle.isAir() || obstacle.is(Juganism.windMast)
                            && Mast.origin(probe, obstacle).equals(pos)) continue;
                }
                if (blocked == null) return Wind.BLOCKED;
                blocked.add(probe.immutable());
            }
        }
        return Wind.CLEAR;
    }

    static final class Mast extends Block {
        static final IntegerProperty PART = IntegerProperty.create("part", 0, OFFSETS.size() - 1);

        Mast(Properties properties) { super(properties); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
        @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
        @Override protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean data) {
            return new ItemStack(Juganism.largeWind);
        }
        static BlockPos origin(BlockPos pos, BlockState state) { return pos.subtract(OFFSETS.get(state.getValue(PART))); }

        private static boolean belongs(Level level, BlockPos base, BlockState part) {
            var state = level.getBlockState(base);
            return state.is(Juganism.largeWind) && state.getValue(BASE) == 0
                    && COLUMNS.get(state.getValue(HORIZONTAL_FACING)).contains(OFFSETS.get(part.getValue(PART)));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                              Player user, BlockHitResult hit) {
            var base = origin(pos, state);
            if (level instanceof ServerLevel && (!level.hasChunkAt(base) || !belongs(level, base, state)
                    || !ClaimTransfers.allowed(level, pos, base)
                    || !Juganism.canModify(user, level, pos, hit.getDirection(), ItemStack.EMPTY))) return InteractionResult.FAIL;
            return Juganism.largeWind.useWithoutItem(level.getBlockState(base), level, base, user, hit);
        }
        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player user) {
            var base = origin(pos, state);
            if (level instanceof ServerLevel world && user.hasInfiniteMaterials() && belongs(world, base, state))
                world.destroyBlock(base, false);
            return super.playerWillDestroy(level, pos, state, user);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            BlockPos base = origin(pos, state);
            if (!level.getBlockState(pos).is(this) && belongs(level, base, state)) level.destroyBlock(base, true);
        }
    }
}
