package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.agriculture.LongDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.menagerie.Ecology;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SnowFortKit {
    private SnowFortKit() {}

    public static void register() {
        LanternHillFittings.fitting("snow_brick_mould", Blocks.SPRUCE_PLANKS, Mould::new, CreativeModeTabs.FUNCTIONAL_BLOCKS);
        snow("snow_fort_wall", new double[][]{{0,0,5,16,15,11}, {0,15,4,16,16,12}});
        LanternHillFittings.fitting("snow_fort_corner", Blocks.SNOW_BLOCK, Corner::new, CreativeModeTabs.BUILDING_BLOCKS);
        snow("snow_fort_tunnel", new double[][]{
                {0,0,0,2,16,16}, {14,0,0,16,16,16},
                {2,11,0,4,16,16}, {12,11,0,14,16,16}, {4,13,0,12,16,16}});
        snow("snow_fort_battlement", new double[][]{
                {0,0,4,16,4,12}, {0,4,5,4,9,11}, {12,4,5,16,9,11}});
        LanternHillFittings.fitting("snow_fort_crawl_hatch", Blocks.SPRUCE_TRAPDOOR,
                p -> new TrapDoorBlock(BlockSetType.SPRUCE, p), CreativeModeTabs.BUILDING_BLOCKS);
    }

    private static void snow(String id, double[][] boxes) {
        LanternHillFittings.fitting(id, Blocks.SNOW_BLOCK, p -> new Piece(p, boxes), CreativeModeTabs.BUILDING_BLOCKS);
    }

    private static class Piece extends FacingDecorationBlock {
        private final Map<Direction, VoxelShape> outlines = new EnumMap<>(Direction.class);

        Piece(Properties properties, double[][] boxes) {
            super(properties, boxes[0]);
            for (var direction : Direction.Plane.HORIZONTAL) {
                outlines.put(direction, LongDecorationBlock.shape(boxes, direction));
            }
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return outlines.get(state.getValue(FACING));
        }
    }

    private static final class Corner extends Piece {
        Corner(Properties properties) {
            // Both ends have the same profile. The north-facing arc meets the west and north walls.
            super(properties, new double[][]{{0,0,5,3,16,11}, {3,0,4,4,16,11}, {4,0,3,5,16,11},
                    {5,0,0,7,16,9}, {7,0,0,9,16,7}, {9,0,0,11,16,5}});
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            if (mirror == Mirror.NONE) return state;
            // Each corner joins FACING and its counterclockwise neighbour. A reflection reverses those arms.
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)).getClockWise());
        }
    }

    private static final class Mould extends Piece {
        private static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);

        Mould(Properties properties) {
            super(properties, new double[][]{
                    {2,0,3,14,1,13}, {2,1,3,3,5,13}, {13,1,3,14,5,13},
                    {3,1,3,13,5,4}, {3,1,12,13,5,13}, {7.5,1,4,8.5,5,12},
                    {0,2,6,2,4,10}, {14,2,6,16,4,10}});
            registerDefaultState(defaultBlockState().setValue(FILL, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FILL);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
            boolean block = stack.is(Blocks.SNOW_BLOCK.asItem());
            if (!block && !stack.is(Items.SNOWBALL)) return InteractionResult.PASS;
            if (!Authority.mayChange(level, player, pos)) return InteractionResult.FAIL;
            int filled = state.getValue(FILL);
            if (filled == 4 || (block && filled > 0)) {
                if (level instanceof ServerLevel) {
                    player.sendOverlayMessage(Component.translatable(filled == 4
                            ? "message.jugcraft.snow_mould.ready" : "message.jugcraft.snow_mould.partial"));
                }
                return InteractionResult.SUCCESS;
            }
            int next = block ? 4 : filled + 1;
            if (level instanceof ServerLevel && level.setBlockAndUpdate(pos, state.setValue(FILL, next))) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SNOW_PLACE, SoundSource.BLOCKS, .7F, .8F + .07F * next);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                if (next == 4) player.sendOverlayMessage(Component.translatable("message.jugcraft.snow_mould.ready"));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!Authority.mayChange(level, player, pos)) return InteractionResult.FAIL;
            if (level instanceof ServerLevel) {
                int filled = state.getValue(FILL);
                if (filled == 0) {
                    player.sendOverlayMessage(Component.translatable("message.jugcraft.snow_mould.empty"));
                } else if (level.setBlockAndUpdate(pos, state.setValue(FILL, 0))) {
                    ItemStack output = filled == 4 ? new ItemStack(Ecology.block("snow_bricks")) : new ItemStack(Items.SNOWBALL, filled);
                    if (!player.getInventory().add(output)) popResource(level, pos.above(), output);
                    level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, .65F, .85F);
                    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
}

