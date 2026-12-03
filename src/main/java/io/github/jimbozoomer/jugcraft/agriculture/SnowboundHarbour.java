package io.github.jimbozoomer.jugcraft.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/** Five year-round crafts for the winter harbour and the houses overlooking it. */
public final class SnowboundHarbour {
    private SnowboundHarbour() {}

    public static void register() {
        NutcrackerGolems.register();
        ChristmasFurnishings.register("cranberry_bead_chain", Blocks.SPRUCE_PLANKS,
                p -> new LeafGarlandBlock(p.noCollision(), 3.2, 0, 16));
        ChristmasFurnishings.register("harbour_window_star", Blocks.GLASS,
                p -> new WallDecorationBlock(p.noCollision().lightLevel(s -> 8), 2.4, .6, 15.4));
        ChristmasFurnishings.register("hearth_candle_pyramid", Blocks.SPRUCE_PLANKS, CandlePyramid::new);
        ChristmasFurnishings.register("gatehouse_nutcracker", Blocks.SPRUCE_PLANKS, Nutcracker::new);
        ChristmasFurnishings.register("snow_capped_bollard", Blocks.SPRUCE_PLANKS, BollardSleeve::new);
    }

    private static final class BollardSleeve extends FacingDecorationBlock {
        BollardSleeve(Properties p) { super(p, new double[]{3.5, 0, 3.5, 12.5, 6.5, 12.5}); }

        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return Block.canSupportCenter(level, pos.below(), Direction.UP);
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction direction, BlockPos other, BlockState neighbor, RandomSource random) {
            return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
        }
    }

    private static final class CandlePyramid extends CandleCenterpieceBlock {
        CandlePyramid(Properties p) {
            super(p.lightLevel(CandleCenterpieceBlock::light), new double[]{1.6, 0, 1.6, 14.4, 15.8, 14.4});
        }

        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return Block.canSupportCenter(level, pos.below(), Direction.UP);
        }

        @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                BlockPos pos, Direction direction, BlockPos other, BlockState neighbor, RandomSource random) {
            return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
        }
    }

    private static final class Nutcracker extends TallDecorationBlock {
        Nutcracker(Properties p) {
            super(p, Block.box(2, 0, 2, 14, 16, 14), Block.box(2, 0, 2, 14, 15.8, 14));
            registerDefaultState(defaultBlockState().setValue(OPEN, false));
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server && !state.getValue(OPEN)) {
                var base = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
                setBoth(level, pos, state.setValue(OPEN, true));
                level.playSound(null, base, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, .6F, 1.25F);
                server.scheduleTick(base, this, 12);
            }
            return InteractionResult.SUCCESS;
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(OPEN)) {
                setBoth(level, pos, state.setValue(OPEN, false));
                level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_OFF, SoundSource.BLOCKS, .55F, .85F);
            }
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(OPEN);
        }
    }
}
