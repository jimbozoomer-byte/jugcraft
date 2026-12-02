package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialCables;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class IndustrialCableShapeGameTests {
    @GameTest
    public void allIndustrialCableStatesKeepTheirOriginalOutlinesAndCollisions(GameTestHelper helper) {
        for (var entry : IndustrialCables.BLOCKS.entrySet()) {
            int width = IndustrialCables.SPECS.get(entry.getKey()).width();
            double low = (16 - width) / 2.0;
            double high = 16 - low;
            Direction[] sides = Direction.values();
            VoxelShape[] expected = new VoxelShape[1 << sides.length];
            expected[0] = Block.box(low, low, low, high, high, high);
            for (int mask = 1; mask < expected.length; mask++) {
                int bit = Integer.highestOneBit(mask);
                var arm = switch (sides[Integer.numberOfTrailingZeros(bit)]) {
                    case NORTH -> Block.box(low, low, 0, high, high, low);
                    case SOUTH -> Block.box(low, low, high, high, high, 16);
                    case WEST -> Block.box(0, low, low, low, high, high);
                    case EAST -> Block.box(high, low, low, 16, high, high);
                    case DOWN -> Block.box(low, 0, low, high, low, high);
                    case UP -> Block.box(low, high, low, high, 16, high);
                };
                expected[mask] = Shapes.or(expected[mask ^ bit], arm);
            }
            for (var state : entry.getValue().getStateDefinition().getPossibleStates()) {
                int mask = 0;
                for (Direction side : sides) {
                    if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))) mask |= 1 << side.ordinal();
                }
                var outline = state.getShape(helper.getLevel(), BlockPos.ZERO);
                var collision = state.getCollisionShape(helper.getLevel(), BlockPos.ZERO);
                if (Shapes.joinIsNotEmpty(expected[mask], outline, BooleanOp.NOT_SAME)
                        || Shapes.joinIsNotEmpty(expected[mask], collision, BooleanOp.NOT_SAME)) {
                    helper.fail("Cable geometry changed for " + state);
                }
            }
        }
        helper.succeed();
    }
}
