package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.energy.*;
import io.github.jimbozoomer.jugcraft.machine.*;
import io.github.jimbozoomer.jugcraft.machine.PipeWalk.*;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

public final class PowerWalkGameTests {
    private static final String ROOM="jugcraft-test:tatterlace_arena";
    private static final BlockPos P=new BlockPos(4,3,4);
    private static CableBlock wire(String metal) {
        return (CableBlock)BuiltInRegistries.BLOCK.getValue(Jugcraft.id(metal+"_cable"));
    }
    static MachineBlockEntity battery(ServerLevel l,BlockPos p) {
        l.setBlockAndUpdate(p,JugcraftMachines.MACHINES.get(MachineKind.BATTERY_BOX).defaultBlockState()
                .setValue(MachineBlock.FACING,Direction.EAST));
        return (MachineBlockEntity)l.getBlockEntity(p);
    }
    static void line(ServerLevel l,BlockPos p) {
        battery(l,p);
        battery(l,p.east(3));
        l.setBlockAndUpdate(p.east(),wire("silver").defaultBlockState());
        l.setBlockAndUpdate(p.east(2),wire("silver").defaultBlockState());
        l.setBlockAndUpdate(p.east().north(),wire("copper").defaultBlockState());
    }
    private static BatteryEnergyStorage cell(ServerLevel l,BlockPos p) {
        return (BatteryEnergyStorage)((MachineBlockEntity)l.getBlockEntity(p)).energyFor(null);
    }

    @GameTest(structure=ROOM)
    public void slowSpurAndChargeRoomMatchDelivery(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);var v=TestPlayers.survivor(h);
        line(l,p);
        var src=cell(l,p);var dst=cell(l,p.east(3));
        src.setAmount(60000);src.tickPolicy();
        var r=PowerWalk.read(v,p,Direction.EAST,9);
        var spur=r.ends().getLast();
        h.assertTrue(r.kind()==Kind.POWER && r.ends().stream().anyMatch(e->e.state()==State.SPACE && e.last(p).equals(p.east(3))),
                "Room at the receiver "+r);
        long expected=wire("copper").transferRate(l.getBlockState(p.east().north()));
        h.assertTrue(spur.last(p).equals(p.east().north()) && spur.detail().startsWith(expected+" JE/t"),"Point to slower side branch");
        h.assertTrue(src.getAmount()==60000 && dst.getAmount()==0,"Reading does not charge anything");
        long sent=EnergyNetworks.pushToNeighbors(l,p,src,8000,List.of(Direction.EAST));
        h.assertTrue(sent==expected && dst.getAmount()==expected,"Spur actually limits a push, got "+sent);
        dst.setAmount(dst.getCapacity());
        h.assertTrue(PowerWalk.read(v,p,Direction.EAST,9).ends().getFirst().state()==State.STOP,"Full receiver");
        h.assertTrue(PowerWalk.read(v,p,Direction.WEST,9).ends().getFirst().steps().isEmpty(),"Battery input cannot send");
        h.succeed();
    }

    @GameTest(structure=ROOM)
    public void keepTheBatteryRestartBand(GameTestHelper h) {
        var l=h.getLevel();var p=h.absolutePos(P);var v=TestPlayers.survivor(h);
        var m=battery(l,p);battery(l,p.east());
        m.clickBatteryButton(21);
        var src=cell(l,p);
        src.setAmount(40000);src.tickPolicy();src.setAmount(52000);src.tickPolicy();
        var r=PowerWalk.read(v,p,Direction.EAST,9);
        h.assertTrue(r.ends().getFirst().name().equals("Reserve holding") && !src.aboveReserve(),"Explain the held reserve without releasing it");
        src.setAmount(60000);src.tickPolicy();
        var next=PowerWalk.read(v,p,Direction.EAST,9);
        h.assertTrue(next.ends().size()==1 && next.ends().getFirst().state()==State.SPACE,"Restart clears warning on direct connection");
        h.succeed();
    }
}
