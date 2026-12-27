package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;

public final class JuganismReplicatorGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final int BATCH = 20_480_000;

    @GameTest(structure = ROOM)
    public void craftFromMatter(GameTestHelper h) {
        var a = item("atomic_alloy");
        var c = item("ultimate_circuit");
        var u = item("uu_matter");
        var x = item("steel_casing");
        var result = craft(h, a, u, a, c, x, c, a, new ItemStack(Items.CHEST), a);
        h.assertTrue(result.is(Station.REPLICATOR.block.asItem()), "Chest grid for items");
        h.assertTrue(craft(h, a, u, a, c, x, c, a, new ItemStack(Items.BUCKET), a).is(Juganism.fluidReplicator.asItem()),
                "Bucket grid for fluids");
        h.assertTrue(craft(h, a, u, a, c, x, c, a, item("basic_chemical_tank"), a).is(Juganism.chemicalReplicator.asItem()),
                "Chemical tank grid");
        var r = new ItemStack(Items.REDSTONE);
        var b = item("basic_circuit");
        var i = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(craft(h, r, b, r, i, result, i, r, b, r).is(Station.REPLICATOR.tier(1).asItem()), "First factory");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void plainSamplesOnly(GameTestHelper h) {
        var cell = JuganismPlantingGameTests.place(h, Station.REPLICATOR, 0);
        var named = new ItemStack(Items.IRON_INGOT);
        var feed = item("uu_matter");
        h.assertTrue(cell.canPlaceItem(0, named) && cell.canPlaceItem(2, feed), "Stock and sample slots");
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Do not copy"));
        feed.set(DataComponents.CUSTOM_NAME, Component.literal("Do not spend"));
        h.assertTrue(!cell.canPlaceItem(0, named) && !cell.canPlaceItem(2, feed), "Custom parts do not enter either slot");
        h.assertTrue(Replication.price(new ItemStack(Items.IRON_INGOT)) == 5
                && Replication.price(new ItemStack(Items.OAK_LOG)) == 4
                && Replication.price(new ItemStack(Items.OAK_PLANKS)) == 1
                && Replication.price(new ItemStack(Items.IRON_ORE)) == 1
                && Replication.price(new ItemStack(Items.STONE)) == 1, "Five MM tag prices");
        h.assertTrue(Replication.price(new ItemStack(Items.DIAMOND)) == 0 && Replication.price(item("uu_matter")) == 0
                && Replication.price(new ItemStack(Items.BUNDLE)) == 0, "No unrestricted duplication");
        cell.setItem(0, named);
        cell.setItem(2, item("uu_matter"));
        cell.energy().setAmount(BATCH);
        for (int i = 0; i < 250; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(cell.getItem(1).isEmpty() && cell.getItem(2).getCount() == 1 && cell.energy().getAmount() == BATCH,
                "Recheck the actual sample on the server");
        h.succeed();
    }

    private static void reload(GameTestHelper h, BlockEntity cell) {
        var reg = h.getLevel().registryAccess();
        var tag = cell.saveWithoutMetadata(reg);
        cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, tag));
    }

    @GameTest(structure = ROOM)
    public void keepsSampleAndWaitsForPowerAndOutputSpace(GameTestHelper h) {
        var cell = JuganismPlantingGameTests.place(h, Station.REPLICATOR, 0);
        cell.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        cell.setItem(2, item("uu_matter"));
        cell.energy().setAmount(BATCH - 1);
        for (int i = 0; i < 230; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(cell.getItem(1).isEmpty() && cell.stored(Infusion.UU) == 500 && cell.progress() == 199,
                "Do not consume the sample or charge UU before a complete batch");
        reload(h, cell);
        cell.setItem(1, new ItemStack(Items.IRON_INGOT, 64));
        cell.energy().setAmount(102_400);
        cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(cell.energy().getAmount() == 102_400 && cell.stored(Infusion.UU) == 500, "Full output stalls");
        cell.setItem(1, ItemStack.EMPTY);
        cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(cell.energy().getAmount() == 0 && cell.getItem(1).is(Items.IRON_INGOT)
                && cell.getItem(1).getCount() == 1 && cell.stored(Infusion.UU) == 495
                && cell.getItem(0).getCount() == 7 && cell.getItem(2).isEmpty(), "Pay 5 mB for one copy across reload");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void factoryReservesOncePerLane(GameTestHelper h) {
        var cell = JuganismPlantingGameTests.place(h, Station.REPLICATOR, 4);
        cell.energy().setAmount(921_600_000);
        h.assertTrue(insert(cell.inlet, FluidVariant.of(PetroFluids.OXYGEN.fluid()), 10) == 0, "No substitute gas");
        var uu = FluidVariant.of(PetroFluids.UU_MATTER.fluid());
        h.assertTrue(insert(cell.inlet, uu, 44) == 44, "44 mB funds eight lanes");
        for (int i = 0; i < 9; i++) cell.setItem(cell.inputSlot(i), new ItemStack(Items.GOLD_INGOT));
        for (int i = 0; i < 200; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(cell.getItem(cell.outputSlot(8)).isEmpty() && cell.progress(8) == 0 && cell.stored(Infusion.UU) == 4,
                "No double reservation");
        for (int i = 0; i < 8; i++)
            h.assertTrue(cell.getItem(cell.outputSlot(i)).is(Items.GOLD_INGOT)
                    && cell.getItem(cell.inputSlot(i)).getCount() == 1, "Keep each lane's sample");
        h.assertTrue(cell.energy().getAmount() == 921_600_000 - 8L * BATCH, "Pay only for funded lanes");
        h.assertTrue(insert(cell.inlet, uu, 10_000) == 9_996, "Shared 10 bucket reservoir");
        reload(h, cell);
        h.assertTrue(cell.stored(Infusion.UU) == 10_000, "Full gas reserve survives reload");
        h.succeed();
    }

    private static SlurryEntity place(GameTestHelper h, SlurryBlock machine) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(4, 3, 4));
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
        var cell = (SlurryEntity)level.getBlockEntity(pos);
        cell.energy().setAmount(BATCH * 2L);
        return cell;
    }

    @GameTest(structure = ROOM)
    public void waterAndLavaSwitchSamples(GameTestHelper h) {
        var cell = place(h, Juganism.fluidReplicator);
        var pipe = (Transport.Pipe)Juganism.PIPES.getFirst();
        var tube = (Transport.Pipe)Juganism.TUBES.getFirst();
        var state = cell.getBlockState();
        h.assertTrue(pipe.acceptsPort(Direction.SOUTH, state) && pipe.acceptsPort(Direction.WEST, state)
                && !tube.acceptsPort(Direction.SOUTH, state) && tube.acceptsPort(Direction.EAST, state)
                && !pipe.acceptsPort(Direction.EAST, state), "Tube left, liquid sample back and liquid output right");
        var sample = cell.port(Direction.NORTH);
        var water = FluidVariant.of(Fluids.WATER);
        var lava = FluidVariant.of(Fluids.LAVA);
        h.assertTrue(insert(sample, water, 5_000) == 1_000 && insert(cell.gauge(1), water, 1) == 0,
                "Keep just one bucket in the back and protect front output");
        h.assertTrue(insert(cell.port(Direction.WEST), FluidVariant.of(PetroFluids.UU_MATTER.fluid()), 2) == 2, "Two charges");
        var menu = (SlurryMenu)cell.createMenu(1, TestPlayers.survivor(h).getInventory());
        for (int i = 0; i < 100; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(menu.progress() == 500, "Paid for half a bucket job");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(sample.extract(water, 1_000 * MB, tx) == 1_000 * MB, "Reclaim the sample");
            tx.commit();
        }
        h.assertTrue(insert(sample, lava, 1_000) == 1_000, "New sample");
        for (int i = 0; i < 100; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(menu.progress() == 500 && menu.amount(1) == 0, "Do not carry water progress to lava");
        reload(h, cell);
        for (int i = 0; i < 100; i++) cell.tick(h.getLevel(), cell.getBlockState());
        h.assertTrue(menu.amount(2) == 1_000 && menu.amount(1) == 500 && menu.amount(0) == 1
                && cell.gauge(1).variant.equals(lava), "One half bucket with the original lava intact");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void chemicalSamplesUseTheirOwnPrices(GameTestHelper h) {
        var cell = place(h, Juganism.chemicalReplicator);
        var uu = FluidVariant.of(PetroFluids.UU_MATTER.fluid());
        boolean enabled = JugcraftConfig.isFeatureEnabled("uranium");
        h.assertTrue(insert(cell.gauge(0), uu, 250) == (enabled ? 250 : 0), "Respect uranium switch");
        if (enabled) {
            var fuel = FluidVariant.of(PetroFluids.GASES.get("fissile_fuel").fluid());
            var anti = FluidVariant.of(PetroFluids.GASES.get("antimatter").fluid());
            h.assertTrue(insert(cell.gauge(2), anti, 200) == 1, "Only one mB sample");
            for (int i = 0; i < 200; i++) cell.tick(h.getLevel(), cell.getBlockState());
            h.assertTrue(cell.gauge(1).variant.equals(anti) && cell.gauge(1).amount == MB
                    && cell.gauge(2).amount == MB && cell.gauge(0).amount == MB, "249 mB charge");
            try (var tx = Transaction.openOuter()) {
                cell.gauge(2).extract(anti, MB, tx);
                tx.commit();
            }
            h.assertTrue(insert(cell.gauge(2), fuel, 1) == 1, "New fuel sample");
            cell.tick(h.getLevel(), cell.getBlockState());
            h.assertTrue(cell.energy().getAmount() == BATCH, "Different gas in outlet blocks next job");
            try (var tx = Transaction.openOuter()) {
                cell.gauge(1).extract(anti, MB, tx);
                tx.commit();
            }
            for (int i = 0; i < 200; i++) cell.tick(h.getLevel(), cell.getBlockState());
            h.assertTrue(cell.gauge(1).variant.equals(fuel) && cell.gauge(1).amount == 100 * MB
                    && cell.gauge(2).amount == MB && cell.gauge(0).amount == 0, "Pay one mB for 100 mB of fuel");
        }
        h.succeed();
    }
}
