package io.github.jimbozoomer.jugcraft.juganism;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** An intake needs an actual immersed pipe. A dry line beside a river is still dry. */
final class MechanicalPipe extends Transport.Pipe implements LiquidBlockContainer, BucketPickup {
    static final IntegerProperty SOURCE = IntegerProperty.create("immersed", 0, 2);
    MechanicalPipe(Properties props, int tier) {
        super(props, tier, false);
        registerDefaultState(defaultBlockState().setValue(SOURCE, 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SOURCE);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState original = context.getLevel().getBlockState(context.getClickedPos());
        int type = !original.getFluidState().isSource() ? 0 : original.is(Blocks.WATER) ? 1 : original.is(Blocks.LAVA) ? 2 : 0;
        return super.getStateForPlacement(context).setValue(SOURCE, type);
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return switch (state.getValue(SOURCE)) {
            case 1 -> Fluids.WATER.getSource(false);
            case 2 -> Fluids.LAVA.getSource(false);
            default -> super.getFluidState(state);
        };
    }
    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos other, BlockState neighbor, RandomSource random) {
        var fluid = state.getFluidState();
        if (!fluid.isEmpty()) ticks.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, side, other, neighbor, random);
    }
    @Override public boolean canPlaceLiquid(@Nullable LivingEntity user, BlockGetter world, BlockPos pos, BlockState state, Fluid fluid) {
        return state.getValue(SOURCE) == 0 && (fluid == Fluids.WATER || fluid == Fluids.LAVA);
    }
    @Override public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!fluid.isSource() || !canPlaceLiquid(null, level, pos, state, fluid.getType())) return false;
        if (level instanceof ServerLevel world) {
            if (!world.setBlockAndUpdate(pos, state.setValue(SOURCE, fluid.getType() == Fluids.WATER ? 1 : 2))) return false;
            world.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(world));
        }
        return true;
    }
    @Override public ItemStack pickupBlock(@Nullable LivingEntity player, LevelAccessor level, BlockPos pos, BlockState state) {
        int source = state.getValue(SOURCE);
        if (source == 0 || !level.getBlockState(pos).equals(state)
                || !level.setBlock(pos, state.setValue(SOURCE, 0), Block.UPDATE_ALL)) return ItemStack.EMPTY;
        return new ItemStack(source == 1 ? Items.WATER_BUCKET : Items.LAVA_BUCKET);
    }
    @Override public Optional<SoundEvent> getPickupSound() { return Optional.of(SoundEvents.BUCKET_FILL); }
}
