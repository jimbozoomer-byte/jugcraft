package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.ClaimTransfers;
import io.github.jimbozoomer.jugcraft.placement.StructureGhost;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** MM's nine-cell floors have one inventory, ticker and loot-bearing block at the bottom centre. */
interface LargeMachine extends StructureGhost.Source {
    IntegerProperty SHORT = IntegerProperty.create("part", 0, 17);
    IntegerProperty TALL = IntegerProperty.create("part", 0, 26);
    int CAPACITY = 4_096_000;
    int SEPARATOR_MB = 24_000_000;
    long SYNTHESIS_JE = 51_200_000_000L;

    final class Synthesizer extends SlurryBlock implements LargeMachine, net.minecraft.world.WorldlyContainerHolder {
        Synthesizer(Properties properties) { super(properties, Step.NUCLEOSYNTHESIZING, 0); }

        @Override public IntegerProperty part() { return TALL; }
        @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(TALL) == 0 ? super.newBlockEntity(pos, state) : null;
        }

        @Override public net.minecraft.world.@Nullable WorldlyContainer getContainer(
                BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
            if (!(level instanceof Level world)) return null;
            return resolve(world, pos, state, level.getBlockEntity(pos)) instanceof SlurryEntity unit ? unit : null;
        }
    }

    final class Gas extends GasProcessBlock implements LargeMachine {
        Gas(Properties properties, Kind kind) { super(properties, kind); }

        @Override public IntegerProperty part() { return TALL; }
        @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(TALL) == 0 ? super.newBlockEntity(pos, state) : null;
        }

        @Override public int tankSize(int port) {
            return switch (kind) {
                case INFUSING -> port == 2 ? 10_000_000 : 5_000_000;
                case MIXING -> port == 2 ? 20_000_000 : 10_000_000;
                default -> 10_000_000;
            };
        }
    }

    final class Separator extends SeparatorBlock implements LargeMachine {
        Separator(Properties properties) { super(properties); }
        @Override public IntegerProperty part() { return SHORT; }
        @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(SHORT) == 0 ? super.newBlockEntity(pos, state) : null;
        }
    }

    static int batches(ItemStack upgrades) {
        int count = upgrades.is(Juganism.speedUpgrade) ? Math.min(upgrades.getCount(), WorkshopUpgrades.LIMIT) : 0;
        return 4 * Math.max(1, count) << count;
    }

    IntegerProperty part();
    default int height() { return part() == SHORT ? 2 : 3; }

    // Part numbers are local to the front. Each storey starts with its centre, followed by the eight neighbours.
    default BlockPos offset(BlockPos origin, Direction front, int part, int sign) {
        int slot = part % 9;
        int index = slot == 0 ? 4 : slot <= 4 ? slot - 1 : slot;
        return origin.above(sign * (part / 9)).relative(front.getClockWise(), sign * (index % 3 - 1))
                .relative(front, sign * (index / 3 - 1));
    }

    default BlockPos base(BlockState state, BlockPos pos) {
        return offset(pos, state.getValue(HORIZONTAL_FACING), state.getValue(part()), -1);
    }

    private boolean matches(BlockState original, BlockState state, int index) {
        return state.is(original.getBlock()) && state.getValue(part()) == index
                && state.getValue(HORIZONTAL_FACING) == original.getValue(HORIZONTAL_FACING);
    }

    static @Nullable BlockEntity resolve(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity entity) {
        if (!(state.getBlock() instanceof LargeMachine machine) || state.getValue(machine.part()) == 0) return entity;
        BlockPos foot = machine.base(state, pos);
        if (!level.hasChunkAt(foot) || !machine.matches(state, level.getBlockState(foot), 0)
                || !ClaimTransfers.allowed(level, foot, pos)) return null;
        return level.getBlockEntity(foot);
    }

    @Override default int placementSpan() { return Math.max(3, height()); }
    default int cellCount() { return 9 * height(); }

    @Override default StructureGhost ghost(BlockPlaceContext ctx) {
        var cells = new ArrayList<StructureGhost.Cell>(cellCount());
        var blocked = new ArrayList<BlockPos>();
        var level = ctx.getLevel();
        var foot = ctx.getClickedPos();
        Direction front = ctx.getHorizontalDirection().getOpposite();
        var state = ((Block)this).defaultBlockState().setValue(HORIZONTAL_FACING, front);
        for (int i = 0; i < cellCount(); i++) {
            var pos = offset(foot, front, i, 1);
            var piece = state.setValue(part(), i);
            cells.add(new StructureGhost.Cell(pos, piece));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.hasChunkAt(pos) || !level.isUnobstructed(piece, pos, CollisionContext.empty())
                    || !(i == 0 ? ctx.canPlace() : level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(ctx, pos, Direction.UP)))
                    || ctx.getPlayer() instanceof ServerPlayer user && (!ClaimTransfers.allowed(level, foot, pos)
                        || !Juganism.canModify(user, level, pos, Direction.UP, ctx.getItemInHand()))) blocked.add(pos);
        }
        return new StructureGhost(cells, blocked);
    }

    default void place(ServerLevel level, BlockPos pos, BlockState state) {
        for (int i = 1; i < cellCount(); i++)
            level.setBlockAndUpdate(offset(pos, state.getValue(HORIZONTAL_FACING), i, 1), state.setValue(part(), i));
    }

    default void remove(ServerLevel level, BlockPos pos, BlockState state, boolean drop) {
        var foot = base(state, pos);
        if (!pos.equals(foot)) {
            if (matches(state, level.getBlockState(foot), 0)) level.destroyBlock(foot, drop);
            return;
        }
        for (int i = 1; i < cellCount(); i++) {
            var cell = offset(foot, state.getValue(HORIZONTAL_FACING), i, 1);
            if (matches(state, level.getBlockState(cell), i)) level.removeBlock(cell, false);
        }
    }

    default void light(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
        BlockPos anchor = pos.above();
        BlockState model = level.getBlockState(anchor);
        if (matches(state, model, 9)) level.setBlock(anchor, model.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }

    static int sunlight(ServerLevel level, BlockPos base) {
        int visible = 0;
        for (var cell : BlockPos.betweenClosed(base.offset(-1, 2, -1), base.offset(1, 2, 1)))
            if (SolarGeneratorEntity.exposed(level, cell)) visible++;
        return visible;
    }
}
