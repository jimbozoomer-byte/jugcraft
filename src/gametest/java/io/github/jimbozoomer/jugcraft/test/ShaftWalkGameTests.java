package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.kinetic.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import static io.github.jimbozoomer.jugcraft.kinetic.JugcraftKinetics.*;

public final class ShaftWalkGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    static BlockPos line(ServerLevel l,BlockPos p) {
        var a=p.east(2);
        var b=a.south(3).above();
        l.setBlockAndUpdate(p,HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING,Direction.EAST));
        l.setBlockAndUpdate(p.east(),BRASS_GEARBOX.defaultBlockState());
        l.setBlockAndUpdate(a.east(),Blocks.AIR.defaultBlockState());
        var pulley=BELT_PULLEY.defaultBlockState().setValue(ShaftBlock.AXIS,Direction.Axis.X);
        l.setBlockAndUpdate(a,pulley);
        l.setBlockAndUpdate(b,pulley);
        BeltPulleyBlockEntity.connect(l,a,b);
        l.setBlockAndUpdate(b.east(),FLYWHEEL.defaultBlockState().setValue(FlywheelBlock.FACING,Direction.EAST));
        return b.east();
    }

    @GameTest(structure=ROOM)
    public void inclinedBeltReachesWheelWithoutTurningIt(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(4,3,4));var l=h.getLevel();var v=TestPlayers.survivor(h);
        var end=line(l,p);
        var wheel=(FlywheelBlockEntity)l.getBlockEntity(end);
        var r=ShaftWalk.read(v,p,Direction.EAST,1);
        var load=r.ends().getFirst();
        h.assertTrue(!r.partial() && load.state()==State.SPACE && load.last(p).equals(end)
                && load.steps().get(2).equals(new Vec3i(0,1,3)),"One belt hop to real receiving face "+r);
        h.assertTrue(wheel.stored()==0 && !l.getBlockState(p.east(2)).getValue(ShaftBlock.TURNING),"Reading must not turn a belt");
        h.assertTrue(KineticNetworks.push(l,p,Direction.EAST,42)==42 && wheel.stored()==42,"Actual shaft delivery");
        wheel.setStored(FlywheelBlockEntity.CAPACITY);
        h.assertTrue(ShaftWalk.read(v,p,Direction.EAST,1).ends().getFirst().state()==State.STOP,"Full wheel");
        wheel.setStored(0);
        l.setBlockAndUpdate(end,l.getBlockState(end).setValue(FlywheelBlock.FACING,Direction.WEST));
        h.assertTrue(ShaftWalk.read(v,p,Direction.EAST,1).ends().getFirst().name().equals("Flywheel reversed")
                && KineticNetworks.push(l,p,Direction.EAST,42)==0,"Output cannot receive rotation");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void wrongAxisThenCorner(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(4,3,4));var l=h.getLevel();var v=TestPlayers.survivor(h);
        l.setBlockAndUpdate(p,STEAM_ENGINE.defaultBlockState().setValue(SteamEngineBlock.FACING,Direction.WEST));
        l.setBlockAndUpdate(p.east(),IRON_SHAFT.defaultBlockState().setValue(ShaftBlock.AXIS,Direction.Axis.Z));
        h.assertTrue(ShaftWalk.read(v,p,Direction.WEST,1).ends().getFirst().steps().isEmpty(),"Engine pushes behind");
        h.assertTrue(ShaftWalk.read(v,p,Direction.EAST,1).ends().getFirst().name().equals("Shaft across the drive"),"Wrong axis");
        l.setBlockAndUpdate(p.east(),BRASS_GEARBOX.defaultBlockState());
        l.setBlockAndUpdate(p.east().south(),DYNAMO.defaultBlockState());
        var load=ShaftWalk.read(v,p,Direction.EAST,1).ends().getFirst();
        h.assertTrue(load.state()==State.SPACE && load.last(p).equals(p.east().south()),"Gearbox can turn the corner");
        h.succeed();
    }
}
