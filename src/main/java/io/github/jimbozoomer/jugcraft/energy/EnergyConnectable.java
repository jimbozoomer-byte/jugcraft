package io.github.jimbozoomer.jugcraft.energy;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Cable connection on the neighbouring block's own face. */
public interface EnergyConnectable {
	default boolean connectsEnergy(BlockState state, Direction face) { return true; }
}
