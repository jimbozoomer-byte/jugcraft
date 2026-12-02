package io.github.jimbozoomer.jugcraft.snowmobile;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;

public final class GoblinRopeTowGameTests {
    private static final Input NEUTRAL = new Input(false,false,false,false,false,false,false);
    private static final Input JUMP = new Input(false,false,false,false,true,false,false);

    /** Two one-block rises and a right angle exercise the same routing rules as the installed lift. */
    private static final class Lift implements AutoCloseable {
        final GameTestHelper test;
        final ServerLevel world;
        final BlockPos first, middle, bend, summit, wheel, lever, min, max;
        final List<BlockState> initial = new ArrayList<>();
        final List<HillSled> sleds = new ArrayList<>();

        Lift(GameTestHelper test, int elevation) {
            this.test = test;
            world = test.getLevel();
            var floor = test.absolutePos(new BlockPos(2,elevation,2));
            first = floor.above(2);
            middle = first.offset(0,1,6);
            bend = first.offset(0,2,12);
            summit = bend.east(7);
            wheel = first.north(2);
            lever = wheel.west();
            min = floor.offset(-2,0,-4);
            max = floor.offset(10,7,14);
            for (var p : BlockPos.betweenClosed(min,max)) {
                initial.add(world.getBlockState(p));
                int z = p.getZ() - floor.getZ();
                int grade = z < 3 ? 0 : z < 9 ? 1 : 2;
                world.setBlock(p,(p.getY() <= floor.getY()+grade ? Blocks.SNOW_BLOCK : Blocks.AIR).defaultBlockState(),2);
            }
            fit(first,GoblinRopeTow.HANDLE,Direction.SOUTH);
            fit(middle,GoblinRopeTow.HANDLE,Direction.SOUTH);
            fit(bend,GoblinRopeTow.HANDLE,Direction.EAST);
            fit(summit,GoblinRopeTow.SUMMIT_HANDLE,Direction.EAST);
            fit(wheel,GoblinRopeTow.DRIVE_WHEEL,Direction.SOUTH);
            fit(lever,GoblinRopeTow.STOP_LEVER,Direction.NORTH);
        }

        void fit(BlockPos p, Block b, Direction facing) {
            world.setBlock(p,b.defaultBlockState().setValue(FACING,facing),2);
        }

        ServerPlayer driver() {
            var p = test.makeMockServerPlayerInLevel();
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.setLastClientInput(NEUTRAL);
            return p;
        }

        HillSled ride(EntityType<HillSled> type, ServerPlayer p, BlockPos at) {
            var sled = type.create(world,EntitySpawnReason.TRIGGERED);
            var position = Vec3.atBottomCenterOf(at.below());
            sled.snapTo(position.x,position.y,position.z,0,0);
            p.snapTo(position.x+1,position.y,position.z,0,0);
            test.assertTrue(world.addFreshEntity(sled),"Sled exists in the server world");
            test.assertTrue(sled.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO).consumesAction()
                    && p.getVehicle() == sled,"Rider uses the driver's seat");
            sleds.add(sled);
            return sled;
        }

        void use(BlockPos at, ServerPlayer p) {
            world.getBlockState(at).useWithoutItem(world,p,
                    new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
        }

        @Override public void close() {
            for (var sled : sleds) {
                sled.ejectPassengers();
                sled.tick();
                sled.discard();
            }
            int i = 0;
            for (var p : BlockPos.betweenClosed(min,max)) world.setBlock(p,initial.get(i++),2);
        }
    }

    @GameTest public void allThreeSledsRideTheCurveToTheSummit(GameTestHelper h) {
        try (var lift = new Lift(h,39)) {
            for (var kind : List.of(HillSleds.RUNNER,HillSleds.TOBOGGAN,HillSleds.KICKSLED)) {
                var pilot = lift.driver();
                var sled = lift.ride(kind,pilot,lift.first);
                lift.use(lift.first,pilot);
                h.assertTrue(GoblinRopeTow.isAttached(sled),"The seated driver took the brass grip");
                double previousY = sled.getY();
                int ticks = 0;
                while (GoblinRopeTow.isAttached(sled) && ticks++ < 220) {
                    var before = sled.position();
                    sled.tick();
                    h.assertTrue(sled.position().subtract(before).horizontalDistance() <= .181,
                            "The tow advances by cable speed without skipping any track");
                }
                h.assertTrue(!GoblinRopeTow.isAttached(sled) && ticks >= 95 && ticks < 180,
                        "Sled " + sled.kind() + " should reach the summit after a full cable ride; ticks=" + ticks
                                + ", relative position=" + sled.position().subtract(Vec3.atBottomCenterOf(lift.first.below())));
                h.assertTrue(sled.position().distanceTo(Vec3.atBottomCenterOf(lift.summit.below())) < .65
                        && sled.getY() > previousY+1.5 && pilot.getVehicle() == sled,
                        "Driver reaches the upper landing on their original sled");
                sled.ejectPassengers();
                sled.discard();
                pilot.snapTo(lift.first.getX()-3,lift.first.getY(),lift.first.getZ(),0,0);
            }
        }
        h.succeed();
    }

    @GameTest public void driverCanReleaseAndReboardAtTheMiddle(GameTestHelper h) {
        try (var lift = new Lift(h,52)) {
            var pilot = lift.driver();
            var sled = lift.ride(HillSleds.TOBOGGAN,pilot,lift.middle);
            var passenger = lift.driver();
            h.assertTrue(passenger.startRiding(sled),"Passenger can occupy the second toboggan seat");
            lift.use(lift.middle,passenger);
            h.assertTrue(!GoblinRopeTow.isAttached(sled),"Only the driver can grab the tow");
            lift.use(lift.middle,pilot);
            sled.tick();
            h.assertTrue(GoblinRopeTow.isAttached(sled),"The middle grip finds its wheel");
            lift.use(lift.middle,passenger);
            h.assertTrue(GoblinRopeTow.isAttached(sled),"A passenger cannot detach the driver");
            pilot.setLastClientInput(JUMP);
            sled.tick();
            h.assertTrue(!GoblinRopeTow.isAttached(sled) && pilot.getVehicle() == sled
                    && passenger.getVehicle() == sled,"Jump releases the line and both riders stay aboard");
            pilot.setLastClientInput(NEUTRAL);
            lift.use(lift.middle,pilot);
            pilot.stopRiding();
            sled.tick();
            h.assertTrue(!GoblinRopeTow.isAttached(sled),"An abandoned grip cannot be inherited by the passenger");
        }
        h.succeed();
    }

    @GameTest public void emergencyStopReleasesEverySledAndStaysStopped(GameTestHelper h) {
        try (var lift = new Lift(h,63)) {
            var lead = lift.driver();
            var second = lift.driver();
            var upper = lift.ride(HillSleds.RUNNER,lead,lift.middle);
            var lower = lift.ride(HillSleds.KICKSLED,second,lift.first);
            lift.use(lift.middle,lead);
            lift.use(lift.first,second);
            upper.tick();
            lower.tick();
            h.assertTrue(GoblinRopeTow.isAttached(upper) && GoblinRopeTow.isAttached(lower),
                    "Two independent grips can use the same wheel");
            lift.use(lift.lever,lift.driver());
            h.assertTrue(!lift.world.getBlockState(lift.wheel).getValue(POWERED)
                    && !GoblinRopeTow.isAttached(upper) && !GoblinRopeTow.isAttached(lower),
                    "The emergency lever stops its own wheel and releases both grips immediately");
            lift.use(lift.first,second);
            h.assertTrue(!GoblinRopeTow.isAttached(lower),"A stopped drive cannot pick up a waiting rider");
            lift.use(lift.lever,lift.driver());
            lift.use(lift.first,second);
            h.assertTrue(GoblinRopeTow.isAttached(lower),"The driver must deliberately reboard after restart");
        }
        h.succeed();
    }

    @GameTest public void towDetachesBeforeAClosedTrackOrBrokenGrip(GameTestHelper h) {
        try (var lift = new Lift(h,73)) {
            var pilot = lift.driver();
            var sled = lift.ride(HillSleds.RUNNER,pilot,lift.first);
            lift.use(lift.first,pilot);
            sled.tick();
            lift.world.setBlock(lift.middle,Blocks.AIR.defaultBlockState(),2);
            sled.tick();
            h.assertTrue(!GoblinRopeTow.isAttached(sled),"A removed target grip releases the line");
            lift.fit(lift.middle,GoblinRopeTow.HANDLE,Direction.SOUTH);
            lift.use(lift.first,pilot);
            for (int y=-1; y<=2; y++)
                lift.world.setBlock(lift.first.south(3).above(y),Blocks.STONE.defaultBlockState(),2);
            for (int i=0; i<75 && GoblinRopeTow.isAttached(sled); i++) sled.tick();
            h.assertTrue(!GoblinRopeTow.isAttached(sled) && sled.getZ() < lift.first.getZ()+3,
                    "A wall stops the grip without pulling a sled through solid blocks");
        }
        h.succeed();
    }
}
