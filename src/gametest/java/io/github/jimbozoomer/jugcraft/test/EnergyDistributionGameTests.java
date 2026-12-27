package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.energy.EnergyNetworks;
import io.github.jimbozoomer.jugcraft.energy.SimpleEnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class EnergyDistributionGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static SimpleEnergyStorage supply() {
        var source = new SimpleEnergyStorage(32_000, 0, 32_000, () -> {});
        source.setAmount(source.getCapacity());
        return source;
    }

    private static SimpleEnergyStorage receiver(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, Juganism.CUBES.getLast().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        return h.getBlockEntity(pos, EnergyCubeEntity.class).energy();
    }

    @GameTest(structure = ROOM)
    public void loopAndIndependentBranchEachGetOneCableBudget(GameTestHelper h) {
        var at = new BlockPos(6, 3, 6);
        var wire = Juganism.CABLES.getFirst();
        for (var pos : List.of(at.east(), at.east().south(), at.south(), at.west().south(), at.west(), at.north()))
            h.setBlock(pos, wire);
        var loop = receiver(h, at.east(2));
        var branch = receiver(h, at.north(2));
        var source = supply();
        long sent = EnergyNetworks.pushToNeighbors(h.getLevel(), h.absolutePos(at), source, 32_000,
                List.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH));
        h.assertTrue(loop.getAmount() == 8_000, "Three entry faces into one loop share the Basic cable limit");
        h.assertTrue(branch.getAmount() == 8_000, "A disconnected cable can use its own limit");
        h.assertTrue(sent == 16_000 && source.getAmount() == 16_000, "Debit exactly the two deliveries");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullAndNearlyFullReceiversYieldTheirShare(GameTestHelper h) {
        var at = new BlockPos(2, 3, 6);
        var cells = new SimpleEnergyStorage[10];
        for (int i = 0; i < cells.length; i++) {
            var cable = at.east(i + 1);
            h.setBlock(cable, Juganism.CABLES.getFirst());
            var cell = cells[i] = receiver(h, cable.south());
            if (i < 7) cell.setAmount(cell.getCapacity());
            if (i == 8) cell.setAmount(cell.getCapacity() - 500);
        }
        var source = supply();
        long sent = EnergyNetworks.pushToNeighbors(h.getLevel(), h.absolutePos(at), source, 32_000, List.of(Direction.EAST));
        h.assertTrue(cells[8].getAmount() == cells[8].getCapacity(), "Finish the last 500 JE");
        h.assertTrue(cells[7].getAmount() == 3_750 && cells[9].getAmount() == 3_750,
                "Share the remainder evenly between receivers with room");
        h.assertTrue(sent == 8_000 && source.getAmount() == 24_000, "Full cells waste no cable throughput");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void onlyCommitAnEqualDebitAndCredit(GameTestHelper h) {
        var sent = new AtomicInteger();
        var received = new AtomicInteger();
        var source = new SimpleEnergyStorage(500, 0, 300, sent::incrementAndGet);
        source.setAmount(500);
        var cell = new SimpleEnergyStorage(320, 300, 0, received::incrementAndGet);
        h.assertTrue(EnergyNetworks.move(source, cell, 500) == 300 && sent.get() == 1 && received.get() == 1,
                "The receiver accepted the full debit after the source limit");
        h.assertTrue(EnergyNetworks.move(source, cell, 500) == 20 && sent.get() == 2 && received.get() == 2
                && cell.getAmount() == 320 && source.getAmount() == 180, "Retry only the space left in the cell");
        h.assertTrue(EnergyNetworks.move(source, cell, 500) == 0 && source.getAmount() == 180
                && sent.get() == 2 && received.get() == 2, "A rejection cannot charge a source or send notifications");

        var unstable = new SimpleEnergyStorage(500, 50, 0, received::incrementAndGet) {
            @Override public long insert(long amount, TransactionContext tx) {
                return super.insert(amount == 50 ? 49 : amount, tx);
            }
        };
        h.assertTrue(EnergyNetworks.move(source, unstable, 180) == 0 && unstable.getAmount() == 0
                && source.getAmount() == 180 && sent.get() == 2 && received.get() == 2,
                "An inconsistent second offer rolls back both sides and both notifications");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void borderLineWaitsThenRecognizesSlowerContinuation(GameTestHelper h) {
        var world = h.getLevel();
        var edge = border(h);
        var local = world.getChunkAt(edge);
        var old = local.getBlockState(edge);
        h.assertTrue(old.isAir(), "Clear local fixture");
        // Load the two halves like saved chunks, without neighboring block updates.
        int flags = Block.UPDATE_SKIP_ON_PLACE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
        try {
            local.setBlockState(edge, Juganism.CABLES.getLast().defaultBlockState(), flags);
            var source = supply();
            for (int i = 0; i < 3; i++) h.assertTrue(
                    EnergyNetworks.pushToNeighbors(world, edge.west(), source, 32_000, List.of(Direction.EAST)) == 0
                    && !world.hasChunkAt(edge.east()) && source.getAmount() == 32_000,
                    "The open line neither spends JE nor loads the receiving chunk");
            var remote = world.getChunkAt(edge.east());
            var oldWire = remote.getBlockState(edge.east());
            var oldCell = remote.getBlockState(edge.east(2));
            h.assertTrue(oldWire.isAir() && oldCell.isAir(), "Clear remote fixture");
            try {
                remote.setBlockState(edge.east(), Juganism.CABLES.getFirst().defaultBlockState(), flags);
                remote.setBlockState(edge.east(2), Juganism.CUBES.getLast().defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.UP), flags);
                var receiver = (EnergyCubeEntity)world.getBlockEntity(edge.east(2));
                long moved = EnergyNetworks.pushToNeighbors(world, edge.west(), source, 32_000, List.of(Direction.EAST));
                h.assertTrue(moved == 8_000 && source.getAmount() == 24_000 && receiver.energy().getAmount() == 8_000,
                        "Resume on the first push with the new Basic limit and one exact debit");
                for (var pos : List.of(edge, edge.east())) {
                    var line = EnergyNetworks.view(world, pos);
                    h.assertTrue(line.cables() == 2 && line.endpoints().size() == 1 && line.rate() == 8_000,
                            "Readers see the same complete line from both sides of the border");
                }
            } finally {
                remote.setBlockState(edge.east(2), oldCell, flags);
                remote.setBlockState(edge.east(), oldWire, flags);
            }
        } finally {
            local.setBlockState(edge, old, flags);
            EnergyNetworks.invalidate(world);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void cableArmsDoNotLoadTheNextChunk(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var edge = border(h);
        var wire = Juganism.CABLES.getFirst();
        var hit = new BlockHitResult(Vec3.atCenterOf(edge), Direction.UP, edge, false);
        var placement = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(wire), hit);
        h.assertTrue(wire.getStateForPlacement(placement) != null && !world.hasChunkAt(edge.east()),
                "Resolving the cable outline never requests the missing neighbor");
        h.succeed();
    }

    private static BlockPos border(GameTestHelper h) {
        var world = h.getLevel();
        var origin = h.absolutePos(new BlockPos(6, 3, 6));
        var edge = origin.offset(15 - (origin.getX() & 15), 40, 8 - (origin.getZ() & 15));
        for (int i = 0; i < 64 && world.hasChunkAt(edge.east()); i++) edge = edge.east(16);
        h.assertTrue(world.hasChunkAt(edge) && !world.hasChunkAt(edge.east()), "Find a loaded boundary");
        return edge;
    }
}
