package io.github.jimbozoomer.jugcraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

/** A low landing cushion sewn from the air-retaining fleece. */
final class FleeceCushion extends Block {
    private static final VoxelShape SEAT = box(1, 0, 1, 15, 7, 15);
    FleeceCushion(Properties props) { super(props); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SEAT;
    }
    @Override public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
        super.fallOn(level, state, pos, entity, distance * .20);
    }
}
