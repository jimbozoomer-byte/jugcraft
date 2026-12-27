package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** A wall, floor or ceiling signal. Nothing runs while idle. One audible pulse lasts just under 30 ticks. */
public final class IndustrialAlarm extends Block {
    private static final int PERIOD = 30;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.UP, box(5, 0, 5, 11, 5, 11), Direction.DOWN, box(5, 11, 5, 11, 16, 11),
            Direction.NORTH, box(5, 5, 11, 11, 11, 16), Direction.SOUTH, box(5, 5, 0, 11, 11, 5),
            Direction.WEST, box(11, 5, 5, 16, 11, 11), Direction.EAST, box(0, 5, 5, 5, 11, 11));

    IndustrialAlarm(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(LIT, false).setValue(MufflingUpgrade.LEVEL, 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, MufflingUpgrade.LEVEL);
    }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var face = state.getValue(FACING);
        return Block.canSupportCenter(level, pos.relative(face.getOpposite()), face);
    }
    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction changed, BlockPos neighbor, BlockState newState, RandomSource random) {
        if (changed == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos))
            return Blocks.AIR.defaultBlockState();
        return state;
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                            @Nullable Orientation orientation, boolean moving) {
        if (level instanceof ServerLevel server) power(server, pos, state);
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        if (!previous.is(this) && level instanceof ServerLevel server) power(server, pos, state);
    }
    private boolean power(ServerLevel level, BlockPos pos, BlockState state) {
        boolean on = JugcraftConfig.isFeatureEnabled("machines") && JugcraftConfig.isFeatureEnabled("lead")
                && level.hasNeighborSignal(pos);
        if (on != state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, on), Block.UPDATE_CLIENTS);
        if (on && !state.getValue(LIT)) level.scheduleTick(pos, this, 1);
        return on;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        MufflingUpgrade.drop(state, level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Juganism.mufflingUpgrade)) return MufflingUpgrade.change(level, pos, player, stack);
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (state.getValue(MufflingUpgrade.LEVEL) > 0 && player.isShiftKeyDown() && player.getMainHandItem().isEmpty())
            return MufflingUpgrade.change(level, pos, player, ItemStack.EMPTY);
        return super.useWithoutItem(state, level, pos, player, hit);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || !power(level, pos, state)) return;
        float volume = .7F * MufflingUpgrade.volume(state);
        if (volume > 0) level.playSound(null, pos, Juganism.alarmSound, SoundSource.BLOCKS, volume, 1);
        level.scheduleTick(pos, this, PERIOD);
    }
}
