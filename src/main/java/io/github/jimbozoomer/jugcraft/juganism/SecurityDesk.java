package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.machine.MachineShell;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class SecurityDesk extends Block implements StructureGhost.Source {
    static final MachineShell SHELL = MachineShell.read("security_desk");

    SecurityDesk(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(SHELL.index(), 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, SHELL.index());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHELL.collision(state.getValue(SHELL.index()), state.getValue(HORIZONTAL_FACING), false);
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }
    @Override public StructureGhost ghost(BlockPlaceContext ctx) {
        var level = ctx.getLevel();
        var state = defaultBlockState().setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
        var cells = new ArrayList<StructureGhost.Cell>();
        var blocked = new ArrayList<BlockPos>();
        for (int i = 0; i <= 1; i++) {
            var pos = ctx.getClickedPos().above(i);
            var part = state.setValue(SHELL.index(), i);
            cells.add(new StructureGhost.Cell(pos, part));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)
                    || !(i == 0 ? ctx.canPlace() : level.getBlockState(pos).isAir())
                    || !level.isUnobstructed(part, pos, CollisionContext.empty())
                    || ctx.getPlayer() instanceof ServerPlayer player
                    && !Juganism.canModify(player, level, pos, Direction.UP, ctx.getItemInHand())) blocked.add(pos);
        }
        return new StructureGhost(cells, blocked);
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var preview = ghost(ctx);
        if (preview.fits()) return preview.cells().getFirst().state();
        if (ctx.getPlayer() instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Leave the block above clear for the monitor."));
        return null;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        if (level instanceof ServerLevel world && world.getBlockState(pos.above()).isAir())
            world.setBlockAndUpdate(pos.above(), state.setValue(SHELL.index(), 1));
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (level.getBlockState(pos).is(this)) return;
        int part = state.getValue(SHELL.index());
        var other = part == 0 ? pos.above() : pos.below();
        if (level.getBlockState(other).equals(state.setValue(SHELL.index(), 1 - part))) level.removeBlock(other, false);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
    static boolean valid(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        if (player.isSpectator() || !player.isAlive() || !pos.closerToCenterThan(player.position(), 8)) return false;
        var state = level.getBlockState(pos);
        return state.is(Juganism.securityDesk) && state.getValue(SHELL.index()) == 0
                && level.getBlockState(pos.above()).equals(state.setValue(SHELL.index(), 1))
                && Juganism.canModify(player, level, pos, Direction.UP, ItemStack.EMPTY);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        var base = pos.below(state.getValue(SHELL.index()));
        if (player instanceof ServerPlayer server) {
            if (!valid(server, base)) return InteractionResult.FAIL;
            server.openMenu(new SecurityMenu.Session(server, base));
        }
        return InteractionResult.SUCCESS;
    }
}
