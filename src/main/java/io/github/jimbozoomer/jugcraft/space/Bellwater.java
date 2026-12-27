package io.github.jimbozoomer.jugcraft.space;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import static io.github.jimbozoomer.jugcraft.space.Spaceflight.*;

/** Bellmarket canal gardeners raise colonies in submerged willow baskets. */
final class Bellwater extends Block implements SimpleWaterloggedBlock {
    static final IntegerProperty COLONY = IntegerProperty.create("colony", 0, 3);
    private static final BooleanProperty WET = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape BASKET = Shapes.or(box(1, 10, 1, 15, 15.5, 15),
            box(2, 0, 2, 3.5, 10, 3.5), box(12.5, 0, 2, 14, 10, 3.5),
            box(2, 0, 12.5, 3.5, 10, 14), box(12.5, 0, 12.5, 14, 10, 14));
    static final Item MUSSEL = item("bellwater_mussel", Item::new);
    static final Item NACRE = item("bellwater_nacre", Item::new);
    static final Block TRAY = block("canal_mussel_basket", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
        .strength(.8f).noOcclusion().randomTicks(), Bellwater::new);
    static final Block TILE = block("bellwater_nacre_tile", BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE), Block::new);
    static final Block CHOWDER = MoonDairy.serving("bellmarket_chowder", 9, .75f, Items.BOWL);

    private Bellwater(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(WET, false).setValue(COLONY, 0));
    }

    static void register() { MarketSkiff.register(); }

    static BlockState stocked(int colony) {
        return TRAY.defaultBlockState().setValue(WET, true).setValue(COLONY, colony);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(WET, COLONY);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BASKET;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WET, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(WET) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction dir, BlockPos neighbor, BlockState other, RandomSource random) {
        if (state.getValue(WET)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, dir, neighbor, other, random);
    }

    @Override protected boolean isRandomlyTicking(BlockState state) {
        int colony = state.getValue(COLONY);
        return state.getValue(WET) && colony > 0 && colony < 3;
    }

    private static boolean hasOpenWater(LevelReader level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.relative(side);
            if (level.hasChunkAt(adjacent) && level.getBlockState(adjacent).is(Blocks.WATER)) return true;
        }
        return false;
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isRandomlyTicking(state) && hasOpenWater(level, pos))
            level.setBlockAndUpdate(pos, state.cycle(COLONY));
    }

    @Override protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(MUSSEL)) return super.useItemOn(held, state, level, pos, player, hand, hit);
        if (player instanceof ServerPlayer owner && level instanceof ServerLevel server) {
            if (!state.getValue(WET)) hint(owner, "dry");
            else if (state.getValue(COLONY) == 0 && canTend(server, pos, owner)
                    && server.setBlockAndUpdate(pos, state.setValue(COLONY, 1))) {
                held.consume(1, owner);
                hint(owner, "seeded");
            } else if (state.getValue(COLONY) > 0) hint(owner, "already");
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer owner && level instanceof ServerLevel server) {
            int colony = state.getValue(COLONY);
            if (colony == 0) hint(owner, "empty");
            else if (colony == 3 && canTend(server, pos, owner)) {
                if (server.setBlockAndUpdate(pos, state.setValue(COLONY, 1))) {
                    Milkglass.give(owner, new ItemStack(MUSSEL, 2));
                    Milkglass.give(owner, new ItemStack(NACRE));
                    level.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.BLOCKS, .45f, 1.3f);
                    hint(owner, "harvest");
                }
            } else if (!state.getValue(WET)) hint(owner, "dry");
            else if (!hasOpenWater(level, pos)) hint(owner, "water");
            else hint(owner, "growing");
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean canTend(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        return !owner.isSpectator() && Authority.mayChange(level, owner, pos);
    }

    private static void hint(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable("bellwater.jugcraft." + key));
    }
}
