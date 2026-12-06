package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.snowmobile.GoblinRopeTow;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSled;
import io.github.jimbozoomer.jugcraft.snowmobile.HillSleds;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class LanternHillTowLayoutGameTests {
    private record Original(BlockPos position, BlockState state) {}

    /** The long wooden sled once caught its tail on a hanger as the nose climbed the upper turn. */
    @GameTest public void westernTerracesHaveClearanceForEverySled(GameTestHelper h) {
        var plan = WesternOutdoorWorks.Site.LANTERNHILL.plan();
        var bottom = plan.cells.stream().filter(cell -> cell.after().is(GoblinRopeTow.HANDLE)
                && cell.after().getValue(GoblinRopeTow.NUMBER) == 1).findFirst().orElseThrow().at();
        var top = plan.cells.stream().filter(cell -> cell.after().is(GoblinRopeTow.SUMMIT_HANDLE))
                .findFirst().orElseThrow().at();
        var world = h.getLevel();
        var anchor = h.absolutePos(new BlockPos(2,169,2)).subtract(bottom);
        var origin = Vec3.atBottomCenterOf(anchor.offset(bottom).below());
        var destination = Vec3.atBottomCenterOf(anchor.offset(top).below());
        var originals = new ArrayList<Original>();
        var sleds = new ArrayList<HillSled>();
        try {
            // Copy the actual track, posts, hangers, housing and overhead rope into a separate empty elevation.
            for (var cell : plan.cells) {
                var local = cell.at();
                if (local.getX() < Math.min(bottom.getX(),top.getX())-3 || local.getX() > Math.max(bottom.getX(),top.getX())+3
                        || local.getZ() < Math.min(bottom.getZ(),top.getZ())-3 || local.getZ() > Math.max(bottom.getZ(),top.getZ())+3) continue;
                var at = anchor.offset(local);
                originals.add(new Original(at,world.getBlockState(at)));
                world.setBlock(at,cell.after(),2);
            }
            for (var type : List.of(HillSleds.RUNNER,HillSleds.TOBOGGAN,HillSleds.KICKSLED)) {
                var rider = h.makeMockServerPlayerInLevel();
                var sled = type.create(world,EntitySpawnReason.TRIGGERED);
                sled.snapTo(origin.x,origin.y,origin.z,180,0);
                h.assertTrue(world.addFreshEntity(sled),"The sled spawned at the foot of the western tow");
                sleds.add(sled);
                rider.snapTo(origin.x,origin.y,origin.z,180,0);
                h.assertTrue(rider.startRiding(sled),"The rider boards before taking the grip");
                var first = anchor.offset(bottom);
                var hit = new BlockHitResult(Vec3.atCenterOf(first),Direction.SOUTH,first,false);
                world.getBlockState(first).useWithoutItem(world,rider,hit);
                h.assertTrue(GoblinRopeTow.isAttached(sled),"The installed lower wheel supplies this grip");
                int ticks = 0;
                while (GoblinRopeTow.isAttached(sled) && ticks++ < 900) sled.tick();
                h.assertTrue(!GoblinRopeTow.isAttached(sled) && rider.getVehicle() == sled
                                && sled.position().distanceTo(destination) < .65,
                        "The " + sled.kind() + " must reach the upper landing intact; after " + ticks
                                + " ticks the displacement was " + sled.position().subtract(origin));
                rider.stopRiding();
                sled.discard();
                rider.snapTo(origin.x-4,origin.y,origin.z,0,0);
            }
        } finally {
            for (var sled : sleds) {
                if (sled.isRemoved()) continue;
                sled.ejectPassengers();
                sled.tick();
                sled.discard();
            }
            for (var original : originals.reversed()) world.setBlock(original.position,original.state,2);
        }
        h.succeed();
    }
}
