package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A jump only fills air. No terrain is removed, no chunks are fetched, and the
 * original inventory stays on its controller until the new shell is complete. */
final class MinerRelocation {
    private static final int HISTORY = 256;
    static final com.mojang.serialization.Codec<List<Long>> VISITS =
            com.mojang.serialization.Codec.LONG.listOf(0, HISTORY);

    static int jump(ServerPlayer player, DigitalMinerEntity old, ItemStack remote, boolean manual) {
        if ((player.getMainHandItem() != remote && player.getOffhandItem() != remote)
                || !(old.getLevel() instanceof ServerLevel world) || old.quantum == null || old.enabled || !old.survey.done()
                || MinerCompanion.resolve(player, remote) != old || !PackedMiner.safe(player, old)) return 11;
        if (Chargeable.energy(remote) < MinerCompanion.FARE) return 12;
        BlockPos from = old.getBlockPos();
        int width = 2 * old.survey.radius + 1;
        // The closest zones can overlap the existing shell for radius zero or one.
        width *= Math.ceilDiv(4, width);
        var candidates = new ArrayList<BlockPos>();
        if (manual) {
            if (world != player.level()) return 13;
            candidates.add(player.blockPosition().relative(player.getDirection(), 4));
        } else {
            if (old.visits.size() == HISTORY) return 14;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                BlockPos target = from.offset(x * width, 0, z * width);
                if (!old.visits.contains(target.asLong())) candidates.add(target);
            }
        }
        while (!candidates.isEmpty()) {
            var to = candidates.remove(world.getRandom().nextInt(candidates.size()));
            if (!clear(world, player, from, to)) continue;
            return relocate(world, player, remote, old, to) ? 0 : 13;
        }
        return 13;
    }

    private static boolean clear(ServerLevel world, ServerPlayer player, BlockPos from, BlockPos to) {
        if (Math.abs(to.getX() - from.getX()) < 4 && Math.abs(to.getZ() - from.getZ()) < 4) return false;
        for (int y = -1; y <= 1; y++) {
            int r = y == -1 ? 2 : 1;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                var at = to.offset(x, y, z);
                if (world.isOutsideBuildHeight(at) || !world.getWorldBorder().isWithinBounds(at)
                        || !world.hasChunkAt(at) || !ClaimTransfers.allowed(world, to, at)) return false;
                var state = world.getBlockState(at);
                if (!state.isAir() && (y != -1 || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                        || !state.isCollisionShapeFullBlock(world, at))) return false;
                if (!Juganism.canModify(player, world, at, Direction.UP, ItemStack.EMPTY)
                        || !Authority.mayChange(world, player, at)) return false;
            }
        }
        return world.getEntities((net.minecraft.world.entity.Entity)null, new AABB(to.getX() - 2, to.getY() - 1, to.getZ() - 2, to.getX() + 3, to.getY() + 2, to.getZ() + 3),
                e -> !e.isSpectator() && e.isAlive()).isEmpty();
    }

    private static boolean relocate(ServerLevel world, ServerPlayer player, ItemStack remote,
                                    DigitalMinerEntity old, BlockPos to) {
        var placed = new ArrayList<BlockPos>();
        var state = old.getBlockState().setValue(LIT, false);
        var shape = DigitalMinerBlock.SHELL.shape();
        var from = old.getBlockPos();
        boolean done = false;
        try {
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                var at = to.offset(x, -1, z);
                if (world.getBlockState(at).isAir()) {
                    if (!world.setBlock(at, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS)) return false;
                    placed.add(at);
                }
            }
            for (int i = 0; i < shape.size(); i++) {
                var at = shape.partPos(to, state.getValue(HORIZONTAL_FACING), i);
                if (!world.getBlockState(at).isAir() ||
                        !world.setBlock(at, state.setValue(DigitalMinerBlock.PART, i), Block.UPDATE_CLIENTS)) return false;
                placed.add(at);
            }
            if (!(world.getBlockEntity(to) instanceof DigitalMinerEntity next)) return false;
            next.assign(player);
            if (!next.install(world, MinerPlan.from(old))) return false;
            if (old.hasCustomName()) {
                var named = new ItemStack(state.getBlock());
                named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, old.getName());
                next.applyComponentsFromItemStack(named);
            }
            var visits = new ArrayList<>(old.visits);
            if (visits.size() < HISTORY && !visits.contains(from.asLong())) visits.add(from.asLong());
            next.visits = List.copyOf(visits);
            var items = old.getItems();
            old.setItems(NonNullList.withSize(old.getContainerSize(), ItemStack.EMPTY));
            if (!world.removeBlock(from, false)) {
                old.setItems(items);
                return false;
            }
            done = true;
            next.setItems(items);
            next.energy().setAmount(old.energy().getAmount());
            Chargeable.drain(remote, MinerCompanion.FARE);
            MinerCompanion.bind(player, remote, next);
            next.operate(player, DigitalMinerMenu.START, ItemStack.EMPTY);
            next.setChanged();
            return true;
        } finally {
            if (!done) for (var pos : placed.reversed()) world.removeBlock(pos, false);
        }
    }
}
