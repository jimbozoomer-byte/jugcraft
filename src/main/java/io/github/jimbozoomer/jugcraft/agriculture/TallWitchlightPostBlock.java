package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/** The boulevard Witchlight has one watch, wisp and light source in the pendant. */
public final class TallWitchlightPostBlock extends StreetLampBlock.Boulevard implements EntityBlock {
    public static final String ID = "witchlight_boulevard_post";
    public static final int GLASS = 5;

    public TallWitchlightPostBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(Witchlights.LIT, false).setValue(Witchlights.COLOUR, Witchlights.Colour.PURPLE));
    }

    @Override protected BooleanProperty lightProperty() { return Witchlights.LIT; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(Witchlights.COLOUR);
    }

    public static int light(BlockState state) {
        var lamp = (TallWitchlightPostBlock) state.getBlock();
        return lamp.part(state) == GLASS ? Witchlights.light(state) : 0;
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return part(state) == GLASS ? new WitchlightBlockEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || part(state) != GLASS || type != JugcraftAgriculture.WITCHLIGHT_ENTITY) return null;
        return (world, pos, lamp, be) -> ((WitchlightBlockEntity) be).serverTick((ServerLevel) world, pos, lamp);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return Witchlights.dye(level, pos, state, player, stack);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    boolean loaded(Level level, BlockPos foot, Direction facing) {
        for (int i = 0; i < cells().length; i++) {
            if (!level.hasChunkAt(partPos(foot, facing, i))) return false;
        }
        return true;
    }

    @Override public boolean mayChangeWhole(Level level, BlockPos foot, Direction facing, Player player) {
        return loaded(level, foot, facing) && super.mayChangeWhole(level, foot, facing, player);
    }

    void setLamp(Level level, BlockPos pos, BlockState changed) {
        var foot = masterPos(pos, changed);
        var facing = changed.getValue(FACING);
        for (int i = 0; i < cells().length; i++) {
            var at = partPos(foot, facing, i);
            if (level.hasChunkAt(at) && isPart(level, at, i, facing)) {
                level.setBlock(at, changed.setValue(partProperty(), i), Block.UPDATE_ALL);
            }
        }
    }

    boolean hasSignal(ServerLevel level, BlockPos pos, BlockState state) {
        var foot = masterPos(pos, state);
        var facing = state.getValue(FACING);
        for (int i = 0; i < cells().length; i++) {
            var at = partPos(foot, facing, i);
            if (level.hasChunkAt(at) && level.hasNeighborSignal(at)) return true;
        }
        return false;
    }

    /** Convert a complete original two-block post only when the player can occupy its whole new footprint. */
    InteractionResult upgrade(Level level, BlockPos clicked, BlockState legacy, Player player) {
        var foot = legacy.getValue(WitchlightLampPostBlock.HALF) == DoubleBlockHalf.UPPER ? clicked.below() : clicked;
        var lower = level.getBlockState(foot);
        var upper = level.getBlockState(foot.above());
        if (!lower.is(legacy.getBlock()) || !upper.is(legacy.getBlock())
                || lower.getValue(WitchlightLampPostBlock.HALF) != DoubleBlockHalf.LOWER
                || upper.getValue(WitchlightLampPostBlock.HALF) != DoubleBlockHalf.UPPER) return InteractionResult.FAIL;
        // The old arm reached forward. The boulevard hook reaches left, so turn the new frame a quarter turn.
        var facing = lower.getValue(FACING).getClockWise();
        var base = defaultBlockState().setValue(FACING, facing)
                .setValue(Witchlights.COLOUR, upper.getValue(Witchlights.COLOUR)).setValue(Witchlights.LIT, upper.getValue(Witchlights.LIT));
        if (!base.canSurvive(level, foot)) return InteractionResult.FAIL;
        for (int i = 0; i < cells().length; i++) {
            var at = partPos(foot, facing, i);
            if (!level.hasChunkAt(at) || level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at)
                    || !level.mayInteract(player, at) || !player.mayUseItemAt(at, Direction.UP, ItemStack.EMPTY)
                    || (i > 1 && !level.getBlockState(at).isAir())
                    || !level.isUnobstructed(base.setValue(partProperty(), i), at, CollisionContext.empty())) return InteractionResult.FAIL;
        }
        if (!mayChangeWhole(level, foot, facing, player)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            level.setBlock(foot, base, Block.UPDATE_ALL);
            setPlacedBy(level, foot, base, player, ItemStack.EMPTY);
        }
        return InteractionResult.SUCCESS;
    }
}
