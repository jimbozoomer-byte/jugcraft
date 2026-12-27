package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** The placement overlay and server both check each occupied cell. */
final class TowerParts {
    private TowerParts() {}

    static StructureGhost preview(BlockPlaceContext ctx, BlockState initial, IntegerProperty part, int height) {
        var cells = new ArrayList<StructureGhost.Cell>();
        var blocked = new ArrayList<BlockPos>();
        var level = ctx.getLevel();
        var foot = ctx.getClickedPos();
        var state = initial.setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
        for (int i = 0; i < height; i++) {
            var pos = foot.above(i);
            var piece = state.setValue(part, i);
            cells.add(new StructureGhost.Cell(pos, piece));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.hasChunkAt(pos) || !level.isUnobstructed(piece, pos, CollisionContext.empty())
                    || !(i == 0 ? ctx.canPlace() : level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(ctx, pos, Direction.UP)))
                    || ctx.getPlayer() instanceof ServerPlayer user && (!ClaimTransfers.allowed(level, foot, pos)
                        || !Juganism.canModify(user, level, pos, Direction.UP, ctx.getItemInHand()))) blocked.add(pos);
        }
        return new StructureGhost(cells, blocked);
    }

}
