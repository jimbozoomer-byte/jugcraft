package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.agriculture.TallDecorationBlock;
import io.github.jimbozoomer.jugcraft.energy.EnergyConnectable;
import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemConnectable;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class ConstructorBlock extends TallDecorationBlock implements EnergyConnectable, ItemConnectable, EntityBlock {
    ConstructorBlock(Properties properties) {
        super(properties, Shapes.block(), Block.box(0, 0, 0, 16, 15, 16));
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    static BlockPos base(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getPlayer() instanceof ServerPlayer player && !Juganism.canModify(player, context.getLevel(),
                context.getClickedPos().above(), Direction.UP, context.getItemInHand())) return null;
        return super.getStateForPlacement(context);
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new ConstructorEntity(pos, state) : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                      @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof ConstructorEntity unit)
            unit.assign(player);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(base(state, pos)) instanceof ConstructorEntity unit) {
            if (!unit.assign(server)) return InteractionResult.FAIL;
            player.openMenu(unit);
        }
        return InteractionResult.SUCCESS;
    }

    static InteractionResult turn(ServerPlayer actor, BlockPos base) {
        var world = actor.level();
        if (!(world.getBlockEntity(base) instanceof ConstructorEntity unit) || !unit.permits(actor)
                || !world.getBlockState(base.above()).is(Juganism.constructor)) return InteractionResult.FAIL;
        var from = unit.getBlockState();
        var next = from.getValue(FACING).getClockWise();
        unit.pause();
        world.setBlock(base, from.setValue(FACING, next).setValue(LIT, false), Block.UPDATE_CLIENTS);
        world.setBlock(base.above(), world.getBlockState(base.above()).setValue(FACING, next), Block.UPDATE_CLIENTS);
        unit.replan(unit.plan.config);
        ItemNetworks.invalidate(world);
        return InteractionResult.SUCCESS;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (previous.is(this) || state.getValue(HALF) == DoubleBlockHalf.UPPER) return;
        EnergyNetworks.invalidate(level);
        ItemNetworks.invalidate(level);
        if (level instanceof ServerLevel world) world.scheduleTick(pos, this, 1);
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
        EnergyNetworks.invalidate(world);
        ItemNetworks.invalidate(world);
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof ConstructorEntity unit ? unit.signal() : 0;
    }

    @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (world.getBlockEntity(pos) instanceof ConstructorEntity unit) unit.tick(world);
    }
}
