package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Shared placement, preview and single-controller teardown for Engineering's 3 x 3 x 3 machines. */
final class EngineeringShell {
    private EngineeringShell() {}

    static StructureGhost preview(MachineShell shell, BlockState state, BlockPlaceContext ctx) {
        var level = ctx.getLevel();
        var center = ctx.getClickedPos();
        var facing = state.getValue(HORIZONTAL_FACING);
        var cells = new ArrayList<StructureGhost.Cell>();
        var blocked = new ArrayList<BlockPos>();
        for (int i = 0; i < shell.shape().size(); i++) {
            var at = shell.shape().partPos(center, facing, i);
            var part = state.setValue(shell.index(), i);
            cells.add(new StructureGhost.Cell(at, part));
            if (!level.isUnobstructed(part, at, CollisionContext.empty())) blocked.add(at);
        }
        // Reserve a full build volume on placement, but only occupy cells where the model has geometry.
        for (var at : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 2, 1))) {
            if (level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at) || !level.hasChunkAt(at)
                    || !(at.equals(center) ? ctx.canPlace() : level.getBlockState(at).canBeReplaced(BlockPlaceContext.at(ctx, at, Direction.UP)))
                    || ctx.getPlayer() instanceof ServerPlayer player && (!ClaimTransfers.allowed(level, center, at)
                        || !Juganism.canModify(player, level, at, Direction.UP, ctx.getItemInHand()))) blocked.add(at.immutable());
        }
        return new StructureGhost(cells, blocked);
    }

    static @Nullable BlockState placement(StructureGhost ghost, BlockPlaceContext context) {
        if (ghost.fits()) return ghost.cells().getFirst().state();
        if (context.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Clear a 3 x 3 x 3 space inside one claim."));
        return null;
    }

    static void place(MachineShell shell, ServerLevel world, BlockPos center, BlockState state) {
        var facing = state.getValue(HORIZONTAL_FACING);
        for (int i = 1; i < shell.shape().size(); i++)
            world.setBlock(shell.shape().partPos(center, facing, i), state.setValue(shell.index(), i), Block.UPDATE_ALL);
        invalidate(world);
    }

    static void remove(MachineShell shell, ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (level.getBlockState(pos).is(block)) return;
        Direction facing = state.getValue(HORIZONTAL_FACING);
        int part = state.getValue(shell.index());
        var center = shell.shape().masterPos(pos, facing, part);
        if (part != 0) {
            // Only the controller's loot table copies the stored cargo, settings and JE.
            var master = level.getBlockState(center);
            if (master.is(block) && master.getValue(shell.index()) == 0 && master.getValue(HORIZONTAL_FACING) == facing)
                level.destroyBlock(center, true);
            return;
        }
        WorkshopTickets.release(level, center);
        for (int i = 1; i < shell.shape().size(); i++) {
            var other = shell.shape().partPos(center, facing, i);
            var at = level.getBlockState(other);
            if (at.is(block) && at.getValue(shell.index()) == i && at.getValue(HORIZONTAL_FACING) == facing)
                level.removeBlock(other, false);
        }
        invalidate(level);
    }

    static void invalidate(ServerLevel level) {
        EnergyNetworks.invalidate(level);
        FluidNetworks.invalidate(level);
        ItemNetworks.invalidate(level);
    }
}
