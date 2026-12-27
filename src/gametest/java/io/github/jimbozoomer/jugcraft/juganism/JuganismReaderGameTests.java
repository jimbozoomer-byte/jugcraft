package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class JuganismReaderGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos CENTER = new BlockPos(6, 3, 6);

    private static String read(ServerLevel world, BlockPos at) {
        return NetworkReader.read(world, at, world.getBlockState(at), Direction.NORTH);
    }

    @GameTest(structure = ROOM)
    public void mixedCableLoopCountsOneBufferAcrossMultipleCubeFaces(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        world.setBlockAndUpdate(at, CABLES.getLast().defaultBlockState());
        world.setBlockAndUpdate(at.north(), universalCable.defaultBlockState());
        world.setBlockAndUpdate(at.north().west(), CABLES.getLast().defaultBlockState());
        world.setBlockAndUpdate(at.south(), CABLES.getLast().defaultBlockState());
        world.setBlockAndUpdate(at.south().west(), CABLES.getLast().defaultBlockState());
        world.setBlockAndUpdate(at.west(), CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.EAST));
        world.setBlockAndUpdate(at.east(), Station.SMELTER.tier(0).defaultBlockState()
                .setValue(HORIZONTAL_FACING, Direction.WEST));
        var cube = (EnergyCubeEntity)world.getBlockEntity(at.west());
        var smelter = (WorkshopEntity)world.getBlockEntity(at.east());
        cube.energy().setAmount(9_000);
        smelter.energy().setAmount(17);
        String result = read(world, at);
        String expected = String.format(Locale.ROOT, "9,017 / %,d JE",
                cube.energy().getCapacity() + smelter.energy().getCapacity());
        h.assertTrue(result.contains("5 loaded sections") && result.contains("8,000 to 8,192,000 JE/t")
                && result.contains("Slowest section at " + at.north().toShortString()), result);
        h.assertTrue(result.contains("Sources 1   Receivers 2") && result.contains(expected), result);

        smelter.ports.power(WorkshopPorts.Face.FRONT);
        String closed = read(world, at);
        h.assertTrue(closed.contains("Sources 1   Receivers 1") && closed.contains("9,000 / 4,000,000 JE")
                && closed.contains("west face at " + at.east().toShortString()) && closed.contains("Configurator"), closed);
        h.assertTrue(cube.energy().getAmount() == 9_000 && smelter.energy().getAmount() == 17,
                "No transfer through a probe, including an output wrapped back to two inputs");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void cubeChargeShortcutAndInspectionHaveSeparateCosts(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(at.south(2)));
        var reader = item("network_reader");
        player.setItemInHand(MAIN_HAND, reader);
        world.setBlockAndUpdate(at, CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.EAST));
        world.setBlockAndUpdate(at.east(), universalCable.defaultBlockState());
        world.setBlockAndUpdate(at.west(), universalCable.defaultBlockState());
        var cube = (EnergyCubeEntity)world.getBlockEntity(at);
        cube.energy().setAmount(64_000);
        var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false);
        h.assertTrue(FieldTools.inspect(player, world, MAIN_HAND, hit) == InteractionResult.PASS,
                "Ordinary click passes through to charging");
        EnergyCubeBlock.transfer(world, at, player, Direction.NORTH, reader);
        h.assertTrue(Chargeable.energy(reader) == 60_000 && cube.energy().getAmount() == 4_000, "Only charging transfers JE");
        player.setShiftKeyDown(true);
        h.assertTrue(FieldTools.inspect(player, world, MAIN_HAND, hit) == InteractionResult.SUCCESS
                && Chargeable.energy(reader) == 59_600 && cube.energy().getAmount() == 4_000,
                "Sneak inspection costs exactly 400 JE from the reader");
        h.assertTrue(read(world, at).contains("north face   Input") && read(world, at).contains("Output faces east"),
                "Show the cube output even when inspecting an input face");
        h.assertTrue(read(world, at.west()).contains("Sources 0   Receivers 1")
                && read(world, at.east()).contains("Sources 1   Receivers 0"), "Read the face touching the cable");

        var machine = at.north();
        world.setBlockAndUpdate(machine, Station.CRUSHER.tier(0).defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
        var crusher = (WorkshopEntity)world.getBlockEntity(machine);
        crusher.ports.power(WorkshopPorts.Face.TOP);
        var top = new BlockHitResult(Vec3.atCenterOf(machine), Direction.UP, machine, false);
        h.assertTrue(FieldTools.inspect(player, world, MAIN_HAND, top) == InteractionResult.SUCCESS
                && Chargeable.energy(reader) == 59_600, "Closed power face offers a hint at no charge");
        crusher.ports.power(WorkshopPorts.Face.TOP);
        FieldTools.inspect(player, world, MAIN_HAND, top);
        h.assertTrue(Chargeable.energy(reader) == 59_200 && crusher.energy().getAmount() == 0, "Reread the reopened port");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void linesRespectMediaGatesAndReaderLimit(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        world.setBlockAndUpdate(at, PIPES.getFirst().defaultBlockState());
        world.setBlockAndUpdate(at.east(), PIPES.getLast().defaultBlockState());
        world.setBlockAndUpdate(at.west(), TUBES.getFirst().defaultBlockState());
        h.assertTrue(read(world, at).contains("2 loaded sections   250 to 32,000 mB")
                && read(world, at.west()).contains("1 loaded section   750 mB"), "No bridge between gas and liquid");
        var gate = at.south(2);
        world.setBlockAndUpdate(gate, diversionTransporter.defaultBlockState());
        world.setBlockAndUpdate(gate.east(), TRANSPORTERS.getLast().defaultBlockState());
        h.assertTrue(read(world, gate).contains("1 to 64 items"), "Open diversion");
        ((DiversionEntity)world.getBlockEntity(gate)).cycle(Direction.EAST);
        h.assertTrue(read(world, gate.east()).contains("1 loaded section   64 items"), "Closed diversion stops traversal");

        var start = h.absolutePos(new BlockPos(2, 1, 2));
        for (var pos : BlockPos.betweenClosed(start, start.offset(7, 3, 7)))
            world.setBlock(pos.immutable(), universalCable.defaultBlockState(), Block.UPDATE_CLIENTS);
        world.setBlockAndUpdate(start.west(), universalCable.defaultBlockState());
        String result = read(world, start);
        h.assertTrue(result.contains("256+ loaded sections") && result.contains("Scan limit")
                && !result.contains("Connect a generator"), "Partial survey must not diagnose a missing source");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void readsNeitherCablesNorBuffersAcrossClaimEdges(GameTestHelper h) {
        var world = h.getLevel();
        var center = h.absolutePos(CENTER);
        var at = center.offset(15 - (center.getX() & 15), 40, 0);
        var owner = TestPlayers.mock(h);
        var land = LandRegistry.get(world.getServer());
        var book = Ledger.get(world.getServer()).book();
        var key = LandRegistry.keyOf(at.east());
        var before = world.getBlockState(at);
        var neighbor = world.getBlockState(at.east());
        h.assertTrue(before.isAir() && neighbor.isAir(), "Empty border fixture");
        try {
            land.assign(book, key, book.account(owner.getUUID(), "ReaderOwner"), 0);
            world.setBlockAndUpdate(at, universalCable.defaultBlockState());
            world.setBlockAndUpdate(at.east(), CABLES.getLast().defaultBlockState());
            h.assertTrue(read(world, at).contains("1 loaded section   8,000 JE/t"), "Stop at claim edge");
            world.setBlockAndUpdate(at.east(), CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.WEST));
            var cube = (EnergyCubeEntity)world.getBlockEntity(at.east());
            cube.energy().setAmount(1234);
            h.assertTrue(read(world, at).contains("Sources 0   Receivers 0   0 / 0 JE"), "Private buffer is not visible");
        } finally {
            world.setBlockAndUpdate(at, before);
            world.setBlockAndUpdate(at.east(), neighbor);
            land.abandon(owner, book, key, true, 0);
        }
        h.succeed();
    }
}
