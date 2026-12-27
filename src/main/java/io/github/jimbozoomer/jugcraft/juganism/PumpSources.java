package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.GasFluid;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** Expanding horizontal rings, interleaved above and below the pump. No list of all the blocks in a lake. */
final class PumpSources {
    static final int BUDGET = 512;
    private int distance, layer, step, scanned;
    boolean protectedSource, blocked, missing;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private @Nullable BlockPos target;

    void reset() {
        distance = layer = step = scanned = 0;
        protectedSource = blocked = missing = false;
        target = null;
    }
    void consume() { target = null; }

    int progress(int radius, int low, int high) {
        int side = 2 * radius + 1;
        return (int)Math.min(1000, scanned * 1000L / (side * side * (high - low + 1L)));
    }

    // Sweep by horizontal Chebyshev distance plus vertical distance. Every coordinate occurs exactly once.
    boolean advance(BlockPos base, int radius, int low, int high, BlockPos.MutableBlockPos out) {
        int origin = Math.clamp(base.getY(), low, high);
        int depth = Math.max(high - origin, origin - low);
        while (distance <= radius + depth) {
            int dy = (layer + 1) / 2;
            if (dy > Math.min(distance, depth)) {
                distance++;
                layer = Math.max(0, 2 * (distance - radius) - 1);
                continue;
            }
            int y = origin + (layer % 2 == 0 ? dy : -dy);
            int r = distance - dy;
            if (y < low || y > high || step == Math.max(1, r * 8)) {
                layer++;
                step = 0;
                continue;
            }
            int x = 0, z = 0;
            if (r != 0) {
                int edge = step / (2 * r), offset = step % (2 * r) - r;
                x = switch (edge) { case 0 -> offset; case 1 -> r; case 2 -> -offset; default -> -r; };
                z = switch (edge) { case 0 -> -r; case 1 -> offset; case 2 -> r; default -> -offset; };
            }
            out.set(base.getX() + x, y, base.getZ() + z);
            step++;
            scanned++;
            return true;
        }
        return false;
    }

    int budget;
    @Nullable BlockPos next(ServerLevel world, IndustrialPumpEntity pump) {
        if (target != null) return target;
        while (budget > 0 && advance(pump.getBlockPos(), pump.radius, pump.low, pump.high, cursor)) {
            budget--;
            if (!world.hasChunkAt(cursor)) { missing = true; continue; }
            var fluid = source(world.getBlockState(cursor), false);
            if (fluid != Fluids.EMPTY && pump.accepts(fluid)) {
                target = cursor.immutable();
                return target;
            }
        }
        return null;
    }

    // Only free, bucketable liquid sources are safe to take. Never break a waterlogged player's build.
    static Fluid source(BlockState state, boolean pipe) {
        if (!(state.getBlock() instanceof LiquidBlock || pipe && state.getBlock() instanceof MechanicalPipe))
            return Fluids.EMPTY;
        var fluid = state.getFluidState();
        if (!fluid.isSource() || fluid.getType() instanceof GasFluid || fluid.getType().getBucket() == Items.AIR)
            return Fluids.EMPTY;
        return fluid.getType();
    }

    static boolean take(ServerLevel world, BlockPos pump, @Nullable UUID owner, BlockPos pos, Fluid fluid, boolean pipe) {
        if (!world.hasChunkAt(pos) || !ClaimTransfers.allowed(world, pump, pos)) return false;
        var actor = Authority.answering(world, owner);
        if (actor == null || !Juganism.canModify(actor, world, pump, Direction.UP, ItemStack.EMPTY)
                || !Juganism.canModify(actor, world, pos, Direction.UP, ItemStack.EMPTY)
                || !Authority.mayChange(world, actor, pos)) return false;
        var state = world.getBlockState(pos);
        if (fluid == Fluids.EMPTY || source(state, pipe) != fluid) return false;
        var after = state.getBlock() instanceof MechanicalPipe ? state.setValue(MechanicalPipe.SOURCE, 0)
                : Blocks.AIR.defaultBlockState();
        return world.setBlockAndUpdate(pos, after);
    }
}
