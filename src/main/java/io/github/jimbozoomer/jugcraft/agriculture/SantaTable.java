package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Two independent decorations can also share the same tabletop block. */
final class SantaTable {
    private static final String MILK = "santa_milk_glass";
    private static final BooleanProperty WITH_MILK = BooleanProperty.create("with_milk");

    private SantaTable() {}

    static void register() {
        ChristmasFurnishings.register(MILK, Blocks.GLASS, Glass::new);
        ChristmasFurnishings.register("santa_cookie_plate", Blocks.CLAY, props -> new Plate(props.sound(SoundType.DECORATED_POT)));
        CookiePlateBlock.register();
        ChristmasBowlCandy.register();
    }

    private static InteractionResult addToSetting(BlockState setting, ItemStack held, Level level, BlockPos pos, Player player) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide() && level.setBlock(pos, setting, Block.UPDATE_ALL)) {
            held.consume(1, player);
            clink(level, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    private static void clink(Level level, BlockPos pos, Player player) {
        level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.45F, 1.3F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    private static final class Glass extends Block {
        private static final VoxelShape SHAPE = Block.box(5.25, 0, 5.25, 10.75, 7, 10.75);

        Glass(Properties properties) { super(properties); }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof Plate plate) {
                return addToSetting(plate.defaultBlockState().setValue(Plate.FACING, player.getDirection().getOpposite())
                        .setValue(WITH_MILK, true), stack, level, pos, player);
            }
            return CookiePlateBlock.tryPlateOnGlass(stack, level, pos, player);
        }
    }

    private static final class Plate extends FacingDecorationBlock {
        private final Map<Direction, VoxelShape> paired = new EnumMap<>(Direction.class);

        Plate(Properties properties) {
            super(properties, new double[]{2, 0, 2, 14, 3.75, 14});
            registerDefaultState(defaultBlockState().setValue(WITH_MILK, false));
            double[][] south = {{0, 0, 4, 12, 3.75, 16}, {10.5, 0, 0, 16, 7, 5.5}};
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                paired.put(facing, LongDecorationBlock.shape(south, facing.getOpposite()));
            }
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(WITH_MILK);
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(WITH_MILK) ? paired.get(state.getValue(FACING)) : super.getShape(state, level, pos, context);
        }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!state.getValue(WITH_MILK) && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof Glass) {
                return addToSetting(state.setValue(WITH_MILK, true), stack, level, pos, player);
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!state.getValue(WITH_MILK) || !player.mayBuild() || !player.getMainHandItem().isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && level.setBlock(pos, state.setValue(WITH_MILK, false), Block.UPDATE_ALL)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(MILK))));
                clink(level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
