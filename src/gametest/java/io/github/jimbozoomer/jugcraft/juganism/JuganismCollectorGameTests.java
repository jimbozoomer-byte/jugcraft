package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;

public final class JuganismCollectorGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final BlockPos BASE = new BlockPos(4, 3, 4);

    private static FluidVariant atmospheric() { return FluidVariant.of(PetroFluids.UNSTABLE_DIMENSIONAL_GAS.fluid()); }
    private static boolean available() {
        return JugcraftConfig.isFeatureEnabled("uranium") && JugcraftConfig.isFeatureEnabled("lithium");
    }

    @GameTest(structure = ROOM)
    public void needsEmptyUltimateTanks(GameTestHelper h) {
        var a = item("atomic_alloy");
        var tube = item("ultimate_pressurized_tube");
        var tank = item("ultimate_chemical_tank");
        var body = item("steel_casing");
        var metal = item("osmium_block");
        h.assertTrue(craft(h, a, tube, a, tank, body, tank, metal, metal, metal).is(Juganism.ambientCollector.asItem()),
                "Supplied collector grid");
        tank.set(JugcraftFluids.STORED_FLUID, new StoredFluid(atmospheric(), MB));
        h.assertTrue(craft(h, a, tube, a, tank, body, tank, metal, metal, metal).isEmpty(), "Protect full tanks");
        h.succeed();
    }

    private static PumpEntity place(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(BASE);
        level.setBlockAndUpdate(pos, Juganism.ambientCollector.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        var unit = (PumpEntity)level.getBlockEntity(pos);
        unit.energy().setAmount(40_000);
        return unit;
    }

    @GameTest(structure = ROOM)
    public void needsAirAndPaysOnceAfterReload(GameTestHelper h) {
        var level = h.getLevel();
        var unit = place(h);
        var pos = unit.getBlockPos();
        var menu = (PumpMenu)unit.createMenu(3, TestPlayers.survivor(h).getInventory());
        h.assertTrue(menu.collector() && !menu.getSlot(2).isActive() && !menu.getSlot(2).mayPlace(Juganism.filterUpgrade.getDefaultInstance()),
                "Water filter does not fit the collector");
        for (var side : Direction.values())
            h.assertTrue((FluidStorage.SIDED.find(level, pos, side) != null) == (side == Direction.DOWN), "Only underside vents gas");
        h.assertTrue(insert(unit.output(), atmospheric(), 5) == 0, "No filling the outlet");
        for (int t = 0; t < 18; t++) unit.tick(level, unit.getBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.GLASS.defaultBlockState());
        for (int t = 0; t < 50; t++) unit.tick(level, unit.getBlockState());
        h.assertTrue(menu.progress() == 18 && unit.energy().getAmount() == 38_200 && unit.output().getAmount() == 0,
                "Glass blocks intake and pauses work without draining JE");
        var reg = level.registryAccess();
        var saved = unit.saveWithoutMetadata(reg);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        for (int t = 0; t < 6 && menu.amount() == 0; t++) unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.output().getResource().equals(atmospheric()) && unit.output().getAmount() == MB
                && unit.energy().getAmount() == 38_100 && menu.progress() == 0, "Pay for the last tick once");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullOrPoweredCollectorSleeps(GameTestHelper h) {
        var level = h.getLevel();
        var unit = place(h);
        unit.output().variant = atmospheric();
        unit.output().amount = 10_000 * MB;
        for (int i = 0; i < 40; i++) unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.energy().getAmount() == 40_000 && unit.output().getAmount() == 10_000 * MB, "Full tank");
        level.setBlockAndUpdate(unit.getBlockPos().east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(unit.output().extract(atmospheric(), 20 * MB, tx) == 20 * MB, "Drain gas");
            tx.commit();
        }
        for (int i = 0; i < 40; i++) unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.energy().getAmount() == 40_000 && unit.output().getAmount() == 9_980 * MB, "Redstone pause");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void emptyCrystalNeedsBothTanksAndWasteSpace(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(BASE);
        level.setBlockAndUpdate(pos, Juganism.reactionChamber.defaultBlockState());
        var cell = (SlurryEntity)level.getBlockEntity(pos);
        long gas = insert(cell.gauge(0), atmospheric(), 10_000);
        if (!available()) {
            h.assertTrue(gas == 0, "Do not trap gas with the recipe switched off");
            h.succeed();
            return;
        }
        h.assertTrue(gas == 10_000, "Full gas charge");
        var dt = FluidVariant.of(net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(
                io.github.jimbozoomer.jugcraft.Jugcraft.id("liquid_fusion_fuel")));
        h.assertTrue(insert(cell.gauge(2), dt, 10_000) == 10_000, "Full liquid charge");
        cell.setItem(2, item("scrap_box").copyWithCount(64));
        cell.energy().setAmount(2_000);
        var waste = FluidVariant.of(PetroFluids.GASES.get("nuclear_waste").fluid());
        cell.gauge(1).variant = waste;
        cell.gauge(1).amount = 9_001 * MB;
        cell.tick(level, cell.getBlockState());
        h.assertTrue(cell.energy().getAmount() == 2_000, "Backpressure must be free");
        cell.gauge(1).amount = 9_000 * MB;
        cell.tick(level, cell.getBlockState());
        h.assertTrue(cell.accelerate(level, 1_498) == 399 && cell.energy().getAmount() == 0, "Pause when the buffer empties");
        for (int i = 0; i < 2; i++) {
            cell.energy().setAmount(2_000);
            h.assertTrue(cell.accelerate(level, 400) == 400, "Resume after refilling");
        }
        cell.energy().setAmount(1_500);
        h.assertTrue(cell.accelerate(level, 299) == 299 && cell.getItem(3).isEmpty()
                && cell.getItem(2).getCount() == 64, "No partial withdrawal");
        cell.tick(level, cell.getBlockState());
        h.assertTrue(cell.getItem(3).is(item("empty_crystal").getItem()) && cell.getItem(3).getCount() == 1
                && cell.getItem(2).isEmpty() && cell.energy().getAmount() == 0, "64 boxes and 7,500 JE per crystal");
        h.assertTrue(cell.gauge(0).getAmount() == 0 && cell.gauge(2).getAmount() == 0 && cell.gauge(1).getAmount() == 10_000 * MB
                && cell.gauge(1).getResource().equals(waste), "Preserve the 1,000 mB waste");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void synthesisCostsFiveThousandTicks(GameTestHelper h) {
        var level = h.getLevel();
        var job = SlurryRecipes.jobs(SlurryBlock.Step.NUCLEOSYNTHESIZING).stream()
                .filter(j -> j.id().equals("synthesize_uu_matter")).findFirst().orElseThrow();
        h.assertTrue(job.enabled() == available(), "Hide this job without fusion and antimatter");
        if (!available()) { h.succeed(); return; }
        var pos = h.absolutePos(BASE);
        level.setBlockAndUpdate(pos, Juganism.synthesizer.defaultBlockState());
        var cell = (SlurryEntity)level.getBlockEntity(pos);
        cell.setItem(2, item("empty_crystal").copyWithCount(63));
        cell.energy().setAmount(500_000_000);
        h.assertTrue(insert(cell.gauge(0), FluidVariant.of(PetroFluids.GASES.get("antimatter").fluid()), 2) == 2, "Antimatter");
        cell.tick(level, cell.getBlockState());
        h.assertTrue(cell.energy().getAmount() == 500_000_000, "Insufficient crystals");
        cell.setItem(2, item("empty_crystal").copyWithCount(64));
        cell.tick(level, cell.getBlockState());
        h.assertTrue(cell.accelerate(level, 8_000) == 4_999 && cell.energy().getAmount() == 0
                && cell.getItem(2).isEmpty() && cell.getItem(3).is(item("uu_matter").getItem())
                && cell.getItem(3).getCount() == 1 && cell.gauge(0).getAmount() == 0, "Exact UU-Matter conversion");
        h.succeed();
    }
}
