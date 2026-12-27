package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismChainGameTests {
    private static final BlockPos PIPE = new BlockPos(5, 4, 5);

    private static WorkshopEntity processor(GameTestHelper h, BlockPos pos, Station type) {
        h.setBlock(pos, type.block);
        var unit = h.getBlockEntity(pos, WorkshopEntity.class);
        unit.setItem(unit.workshop.speedSlot(), new ItemStack(Juganism.speedUpgrade, 8));
        unit.setItem(unit.workshop.energySlot(), new ItemStack(Juganism.energyUpgrade, 8));
        return unit;
    }

    private static QioEntity bus(GameTestHelper h, ServerPlayer owner, Kind kind, Direction side, ItemStack sample) {
        var pos = PIPE.relative(side, 2);
        h.setBlock(pos, Juganism.QIO.get(kind).defaultBlockState().setValue(FACING, side));
        var device = h.getBlockEntity(pos, QioEntity.class);
        owner.snapTo(Vec3.atBottomCenterOf(device.getBlockPos().south()));
        h.assertTrue(device.assign(owner), "Connect " + kind);
        device.copyFilter(sample);
        return device;
    }

    private static long stored(EnergyCubeEntity cube, WorkshopEntity chamber, WorkshopEntity furnace) {
        return cube.energy().getAmount() + chamber.energy().getAmount() + furnace.energy().getAmount();
    }

    /** Three full stacks cross a shared frequency twice. Only normal machine and network ticks move them. */
    @GameTest(structure = "jugcraft-test:arms_arena", maxTicks = 6700)
    public void osmiumFromDriveThroughPowerLossAndBackPressure(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var store = QioStorage.get(h.getLevel());
        var channel = JuganismQioGameTests.mounted(h, owner).channel();
        var ore = item("raw_osmium");
        var ingot = item("osmium_ingot");
        var dust = item("osmium_dust");
        h.assertTrue(store.open(channel).insert(ItemVariant.of(ore), 192) == 192, "Store three stacks");

        var chamber = processor(h, PIPE.above(), Station.CHAMBER);
        var furnace = processor(h, PIPE.below(), Station.SMELTER);
        bus(h, owner, Kind.EXPORT, Direction.UP, ore).toggle();
        var output = bus(h, owner, Kind.IMPORT, Direction.DOWN, ingot);
        h.setBlock(PIPE, Juganism.TRANSPORTERS.getFirst());
        var pos = h.absolutePos(PIPE);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south()));
        var tool = item("configurator");
        owner.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, .4), Direction.SOUTH, pos, false);
        h.assertTrue(tool.useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND, hit)).consumesAction(), "Pull from chamber");

        var cable = Juganism.CABLES.getLast();
        h.setBlock(PIPE.west().above(), cable);
        h.setBlock(PIPE.west().below(), cable);
        h.setBlock(PIPE.west(2), Juganism.CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.EAST));
        var cube = h.getBlockEntity(PIPE.west(2), EnergyCubeEntity.class);
        // The cable linking the cube to both branches is missing. The first batch will stop partway.
        chamber.energy().setAmount(4_500);
        cube.energy().setAmount(3_195_500);
        h.runAfterDelay(100, () -> {
            h.assertTrue(chamber.progress() == 90 && chamber.energy().getAmount() == 0
                    && chamber.status() == WorkshopEntity.Status.NO_POWER, "Nine paid ticks retain 90 of 200 progress at full speed");
            h.setBlock(PIPE.west(), cable);
        });
        h.runAfterDelay(1_900, () -> {
            var gc = chamber.getItem(1);
            var input = furnace.getItem(0);
            var ready = furnace.getItem(1);
            h.assertTrue(gc.is(dust.getItem()) && gc.getCount() == 64 && input.is(dust.getItem()) && input.getCount() == 64
                            && ready.is(ingot.getItem()) && ready.getCount() == 64,
                    "A paused importer backs up both machines. Found " + gc + ", " + input + ", " + ready);
            h.assertTrue(chamber.getItem(0).getCount() + store.open(channel).used() == 48, "48 raw left unprocessed");
            h.assertTrue(stored(cube, chamber, furnace) == 2_080_000, "48 enrichment jobs and 64 smelts");
        });
        h.runAfterDelay(2_100, () -> {
            h.assertTrue(stored(cube, chamber, furnace) == 2_080_000, "200 blocked ticks spend no JE");
            output.toggle();
        });
        h.runAfterDelay(6_100, () -> {
            // The finished chamber holds its own buffer. A neighboring smelter cannot spend that JE.
            long held = chamber.energy().getAmount();
            var count = store.open(channel).amount(ItemVariant.of(ingot));
            h.assertTrue(held == 200_000 && stored(cube, chamber, furnace) == held && count == 236
                    && furnace.status() == WorkshopEntity.Status.NO_POWER && furnace.getItem(0).getCount() == 20
                    && furnace.getItem(0).is(dust.getItem()), "Balance after the cube empties. Chamber " + held
                    + " JE, smelter " + furnace.energy().getAmount() + " JE, input " + furnace.getItem(0)
                    + ", finished " + count);
            cube.energy().setAmount(200_000);
        });
        h.runAfterDelay(6_600, () -> {
            var stock = store.open(channel);
            h.assertTrue(stock.amount(ItemVariant.of(ingot)) == 256 && stock.used() == 256,
                    "Exactly 256 ingots should return to the same drive, got " + stock.used());
            h.assertTrue(chamber.getItem(0).isEmpty() && chamber.getItem(1).isEmpty()
                    && furnace.getItem(0).isEmpty() && furnace.getItem(1).isEmpty(), "No cargo left in transit");
            h.assertTrue(stored(cube, chamber, furnace) == 200_000, "64 enrichment jobs and 256 smelts use exactly 3,200,000 JE");
            h.succeed();
        });
    }
}
