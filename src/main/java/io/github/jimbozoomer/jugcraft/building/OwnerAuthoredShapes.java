package io.github.jimbozoomer.jugcraft.building;

import com.google.gson.*;
import java.util.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

/** Cached mesh-derived boxes, including authored offsets outside one block. */
final class OwnerAuthoredShapes {
    private final Map<BlockState, VoxelShape> states = new HashMap<>();
    OwnerAuthoredShapes(Block block, JsonObject variants) {
        AuthoredBoxShapes compiled = AuthoredBoxShapes.forBlock();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            VoxelShape shape = Shapes.empty(); int matches = 0;
            for (var entry : variants.entrySet()) {
                boolean match = true;
                for (String pair : entry.getKey().split(",")) {
                    if (pair.isEmpty()) continue;
                    String[] bits = pair.split("=", 2);
                    var property = block.getStateDefinition().getProperty(bits[0]);
                    if (property == null || property.getValue(bits[1]).isEmpty()
                            || !state.getValue(property).equals(property.getValue(bits[1]).orElseThrow())) { match = false; break; }
                }
                if (!match) continue;
                VoxelShape part = compiled.get(entry.getValue().getAsJsonArray());
                shape = matches++ == 0 ? part : Shapes.joinUnoptimized(shape, part, BooleanOp.OR);
            }
            if (matches == 0) throw new IllegalStateException("No supplied architectural shape for " + state);
            states.put(state, matches == 1 ? shape : shape.optimize());
        }
    }
    VoxelShape get(BlockState state) { return states.getOrDefault(state, Shapes.block()); }
}
