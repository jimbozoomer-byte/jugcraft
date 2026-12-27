package io.github.jimbozoomer.jugcraft.logistics;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Marker for blocks that item pipes visually connect to (pipes, extractors, sorters). */
public interface ItemConnectable {
    /** Implement this instead of the all-face marker for a directional outlet with no public inventory. */
    interface Sided {
        boolean connectsItemPipe(BlockState state, Direction face);
    }
}
