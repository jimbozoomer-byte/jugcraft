package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.IndustrialTransport;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.TransportAttachments;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.TankEntity;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.logistics.RouteChunks;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PipeRouteGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    @GameTest(structure = ROOM)
    public void restrictiveAllowanceIsSharedAcrossColoredVariants(GameTestHelper h) {
        var pipe = IndustrialTransport.BLOCKS.get("jimta_pipe_gold_item");
        if (pipe == null) { h.succeed(); return; }
        var at = new BlockPos(5, 3, 5);
        h.setBlock(at, pipe);
        h.setBlock(at.north(), Juganism.restrictiveTransporter);
        h.setBlock(at.north(2), Blocks.BARREL);
        h.setBlock(at.south(), Juganism.TRANSPORTERS.getLast());
        h.setBlock(at.south(2), Blocks.BARREL);
        var fitting = h.getBlockEntity(at, TransportAttachments.Node.class);
        fitting.attachments().lenses[Direction.WEST.ordinal()] = 13; // blue lens
        fitting.changed();
        var overflow = h.getBlockEntity(at.north(2), BarrelBlockEntity.class);
        var normal = h.getBlockEntity(at.south(2), BarrelBlockEntity.class);
        for (int i = 1; i < normal.getContainerSize(); i++) normal.setItem(i, new ItemStack(Items.STONE, 64));
        normal.setItem(0, new ItemStack(Items.IRON_INGOT, 60));
        var cargo = new SimpleContainer(new ItemStack(Items.APPLE, 3), new ItemStack(Items.CARROT, 2),
                new ItemStack(Items.IRON_INGOT, 4));
        var source = ContainerStorage.of(cargo, null);
        var from = h.absolutePos(at.west());
        h.assertTrue(ItemNetworks.push(h.getLevel(), from, Direction.EAST, source, 64, Set.of(from)) == 5
                && normal.countItem(Items.IRON_INGOT) == 64 && overflow.countItem(Items.APPLE) == 1
                && overflow.countItem(Items.CARROT) == 0 && cargo.countItem(Items.APPLE) == 2
                && cargo.countItem(Items.CARROT) == 2 && cargo.countItem(Items.IRON_INGOT) == 0,
                "One leftover across all variants, then the normal branch can still receive iron");
        h.assertTrue(ItemNetworks.push(h.getLevel(), from, Direction.EAST, source, 64, Set.of(from)) == 1
                && overflow.countItem(Items.APPLE) == 2 && cargo.countItem(Items.APPLE) == 1,
                "A new push gets a fresh allowance");
        h.succeed();
    }

    private static BlockPos border(GameTestHelper h) {
        var world = h.getLevel();
        var origin = h.absolutePos(new BlockPos(6, 3, 6));
        var edge = new BlockPos(origin.getX() | 15, world.getMaxY() - 12, (origin.getZ() & ~15) + 8);
        for (int i = 0; i < 64 && world.hasChunkAt(edge.east()); i++) edge = edge.east(16);
        h.assertTrue(world.hasChunkAt(edge) && !world.hasChunkAt(edge.east()), "Find an unloaded neighbor");
        return edge;
    }

    @GameTest(structure = ROOM)
    public void transporterAndPipeArmsNeverLoadTerrain(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var edge = border(h);
        var hit = new BlockHitResult(Vec3.atCenterOf(edge), Direction.UP, edge, false);
        for (var pipe : List.of(Juganism.TRANSPORTERS.getFirst(), Juganism.PIPES.getFirst(), Juganism.TUBES.getFirst())) {
            var placement = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(pipe), hit);
            h.assertTrue(pipe.getStateForPlacement(placement) != null && !h.getLevel().hasChunkAt(edge.east()),
                    "Checking arms must not request the missing chunk for " + pipe);
        }
        var run = FluidNetworks.trace(h.getLevel(), edge.east());
        h.assertTrue(run.pipes().isEmpty() && run.rate() == 0 && !h.getLevel().hasChunkAt(edge.east()),
                "An unloaded pump trace has no route and does not load its start");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void cachedRoutesResumeWhenNeighborLoads(GameTestHelper h) {
        var world = h.getLevel();
        var edge = border(h);
        var items = edge.north(2);
        var fluids = edge.south(2);
        var local = world.getChunkAt(edge);
        var oldItems = local.getBlockState(items);
        var oldFluids = local.getBlockState(fluids);
        h.assertTrue(oldItems.isAir() && oldFluids.isAir(), "Clear test cells high above the world");
        // Simulate a saved line loading in two stages. Avoid placement callbacks, scheduled
        // connection updates and other ways a test could accidentally invalidate the caches.
        int flags = Block.UPDATE_SKIP_ON_PLACE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
        try {
            local.setBlockState(items, Juganism.TRANSPORTERS.getLast().defaultBlockState(), flags);
            local.setBlockState(fluids, Juganism.PIPES.getLast().defaultBlockState(), flags);
            var cargo = new SimpleContainer(new ItemStack(Items.APPLE, 9));
            var source = ContainerStorage.of(cargo, null);
            var water = SingleFluidStorage.withFixedCapacity(FluidConstants.BUCKET, () -> {});
            water.variant = FluidVariant.of(Fluids.WATER);
            water.amount = FluidConstants.BUCKET;
            var frontier = new RouteChunks();
            h.assertTrue(frontier.loaded(world, items) && !frontier.loaded(world, items.east())
                    && frontier.matches(world), "A stable missing neighbor permits cache reuse");
            var before = FluidNetworks.trace(world, fluids);
            h.assertTrue(before.pipes().equals(Set.of(fluids)) && before == FluidNetworks.trace(world, fluids),
                    "Reuse the partial run while the border is unchanged");
            h.assertTrue(ItemNetworks.push(world, items.west(), Direction.EAST, source, 64, Set.of(items.west())) == 0
                    && FluidNetworks.pushToNeighbors(world, fluids.west(), water, water.amount, List.of(Direction.EAST)) == 0
                    && cargo.countItem(Items.APPLE) == 9 && water.amount == FluidConstants.BUCKET
                    && !world.hasChunkAt(edge.east()), "Both lines wait without taking stock or loading terrain");

            // Only the test loads the receiving chunk. No edits or notifications on the local side.
            var remote = world.getChunkAt(edge.east());
            var oldBarrel = remote.getBlockState(items.east());
            var oldLine = remote.getBlockState(fluids.east());
            var oldTank = remote.getBlockState(fluids.east(2));
            h.assertTrue(oldBarrel.isAir() && oldLine.isAir() && oldTank.isAir(), "Clear receiving cells");
            try {
                h.assertTrue(!frontier.matches(world), "The missing neighbor is available now");
                remote.setBlockState(items.east(), Blocks.BARREL.defaultBlockState(), flags);
                remote.setBlockState(fluids.east(), Juganism.PIPES.getFirst().defaultBlockState(), flags);
                remote.setBlockState(fluids.east(2), Juganism.FLUID_TANKS.getFirst().defaultBlockState(), flags);
                var barrel = (BarrelBlockEntity)world.getBlockEntity(items.east());
                var tank = (TankEntity)world.getBlockEntity(fluids.east(2));
                h.assertTrue(ItemNetworks.push(world, items.west(), Direction.EAST, source, 64, Set.of(items.west())) == 9
                        && cargo.isEmpty() && barrel.countItem(Items.APPLE) == 9,
                        "Find an adjacent inventory without requiring another pipe in its chunk");
                var after = FluidNetworks.trace(world, fluids);
                long rate = 250 * FluidNetworks.DROPLETS_PER_MB;
                h.assertTrue(after.pipes().equals(Set.of(fluids, fluids.east())) && after.rate() == rate,
                        "Rediscover the slower continuation and its rate");
                h.assertTrue(FluidNetworks.pushToNeighbors(world, fluids.west(), water, water.amount, List.of(Direction.EAST)) == rate
                        && water.amount == FluidConstants.BUCKET - rate && tank.storage.amount == rate,
                        "Only the accepted amount crosses the restored line");
            } finally {
                remote.setBlockState(items.east(), oldBarrel, flags);
                remote.setBlockState(fluids.east(), oldLine, flags);
                remote.setBlockState(fluids.east(2), oldTank, flags);
            }
        } finally {
            local.setBlockState(items, oldItems, flags);
            local.setBlockState(fluids, oldFluids, flags);
            ItemNetworks.invalidate(world);
            FluidNetworks.invalidate(world);
        }
        h.succeed();
    }
}
