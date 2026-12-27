package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The mock rider has no client to send positions. Feed the server a controlled ascent and run vanilla boat ticks. */
public final class WaterElevatorGameTests {
    @GameTest(structure = "jugcraft-test:arms_arena")
    public void ridersKeepSeatsThroughTallUpdrafts(GameTestHelper h) {
        var up = Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false);
        int fast = climb(h, up, 0.5, 146);
        int slow = climb(h, up, 0.25, 292);
        int water = climb(h, Blocks.WATER.defaultBlockState(), 0, 85);
        int down = climb(h, up.setValue(BubbleColumnBlock.DRAG_DOWN, true), 0, 85);
        Jugcraft.LOGGER.info("Boat ejection ticks at 0.5, 0.25, ordinary water and downward bubbles = {}, {}, {}, {}",
                fast, slow, water, down);
        h.assertTrue(fast == -1 && slow == -1, "Both 72-block ascents keep the rider. Dismount ticks " + fast + " / " + slow);
        h.assertTrue(water == 60 && down == 60, "Normal water and downward columns keep vanilla dismount");
        h.succeed();
    }

    private int climb(GameTestHelper h, BlockState water, double speed, int ticks) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var at = h.absolutePos(new BlockPos(5, 3, 5));
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("oak_boat"));
        var boat = (AbstractBoat)type.create(level, EntitySpawnReason.COMMAND);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        int height = speed > 0 ? 72 : 3;
        try {
            boat.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            player.snapTo(boat.position());
            h.assertTrue(player.startRiding(boat, true, true), "Rider starts seated");
            for (int dy = 0; dy < height; dy++) level.setBlock(at.above(dy), water, flags);
            for (int tick = 1; tick <= ticks; tick++) {
                boat.snapTo(at.getX() + .5, at.getY() + speed * (tick - 1), at.getZ() + .5);
                boat.setDeltaMovement(0, speed, 0);
                boat.tick();
                if (player.getVehicle() != boat) return tick;
            }
            return -1;
        } finally {
            player.stopRiding();
            boat.discard();
            for (int dy = 0; dy < height; dy++) level.setBlock(at.above(dy), Blocks.AIR.defaultBlockState(), flags);
        }
    }
}
