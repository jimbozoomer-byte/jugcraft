package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity.Status;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.place;

/** One redstone edge schedules at most one operation on each occupied processor lane. */
public final class JuganismPulseGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    private static void select(WorkshopEntity unit) {
        for (int i = 0; i < 3; i++) unit.ports.cycleSignal();
    }

    private static void step(GameTestHelper h, WorkshopEntity unit) {
        unit.tick(h.getLevel(), unit.getBlockState());
    }

    private static void signal(GameTestHelper h, WorkshopEntity unit, boolean on) {
        h.getLevel().setBlockAndUpdate(unit.getBlockPos().east(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
        step(h, unit);
    }

    private static WorkshopEntity smelter(GameTestHelper h, int tier) {
        var unit = place(h, Station.SMELTER, tier);
        unit.energy().setAmount(unit.energy().getCapacity());
        unit.setItem(unit.inputSlot(0), new ItemStack(Items.SAND, 4));
        select(unit);
        return unit;
    }

    private static void reload(GameTestHelper h, WorkshopEntity unit) {
        var registries = h.getLevel().registryAccess();
        var tag = unit.saveWithoutMetadata(registries);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    private static WorkshopMenu view(GameTestHelper h, WorkshopEntity unit) {
        return (WorkshopMenu)unit.createMenu(1, TestPlayers.survivor(h).getInventory());
    }

    @GameTest(structure = ROOM)
    public void everySpeedKeepsExactPulseCost(GameTestHelper h) {
        var unit = smelter(h, 0);
        var menu = view(h, unit);
        for (int speed = 0; speed <= WorkshopUpgrades.LIMIT; speed++) {
            unit.setItem(unit.inputSlot(0), new ItemStack(Items.SAND, 2));
            unit.setItem(unit.workshop.speedSlot(), new ItemStack(Juganism.speedUpgrade, speed));
            unit.setItem(unit.workshop.energySlot(), new ItemStack(Juganism.energyUpgrade, Math.max(0, speed - 1)));
            int ticks = menu.rates().ticks(200);
            int cost = menu.usage();
            if (speed == 1) h.assertTrue(ticks == 149 && cost == 89, "Fractional test rate");
            unit.energy().setAmount(0);
            signal(h, unit, false);
            h.assertTrue(menu.workEstimate().jobs() == 0, "No order before pulse");
            signal(h, unit, true);
            long charge = (long)ticks * cost;
            h.assertTrue(menu.workEstimate().equals(new WorkshopMenu.WorkEstimate(1, charge, charge)),
                    "New order quotes full cost before any payment");
            unit.energy().setAmount(charge);
            for (int left = ticks - 1; left >= 0; left--) {
                step(h, unit);
                var quoted = menu.workEstimate();
                h.assertTrue(quoted.jobs() == (left == 0 ? 0 : 1) && menu.remainingWorkTicks() == left
                        && quoted.missingJE() == 0 && quoted.remainingJE() == unit.energy().getAmount(),
                        "No false shortfall at speed " + speed + " with " + left + " ticks left, got " + quoted);
            }
            h.assertTrue(unit.getItem(unit.outputSlot(0)).getCount() == speed + 1
                    && unit.getItem(unit.inputSlot(0)).getCount() == 1, "Each pulse funds one batch");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void jammedLaneDoesNotHideOtherPowerNeeds(GameTestHelper h) {
        var unit = smelter(h, 1);
        var menu = view(h, unit);
        // A surplus would be sent to the empty third lane by auto-sort on the rising edge.
        unit.setItem(unit.inputSlot(0), new ItemStack(Items.SAND));
        unit.setItem(unit.outputSlot(0), new ItemStack(Items.DIRT));
        unit.setItem(unit.inputSlot(1), new ItemStack(Items.SAND));
        unit.setItem(unit.workshop.speedSlot(), new ItemStack(Juganism.speedUpgrade));
        unit.energy().setAmount(89);
        signal(h, unit, true);
        step(h, unit);
        h.assertTrue(menu.status(0) == Status.OUTPUT_FULL && menu.status(1) == Status.NO_POWER
                && menu.workEstimate().equals(new WorkshopMenu.WorkEstimate(1, 13_172, 13_172)),
                "Skip blocked output and price the fraction already paid by the second lane. Got " + menu.status(0)
                        + ", " + menu.status(1) + ", " + menu.workEstimate() + ", " + unit.energy().getAmount()
                        + " JE and " + menu.usage() + " JE/t at " + unit.progress(1));
        unit.setItem(unit.workshop.speedSlot(), ItemStack.EMPTY);
        long due = menu.workEstimate().remainingJE();
        h.assertTrue(due == 199 * 50, "Speed removal reprices only unfinished work");
        unit.energy().setAmount(due);
        for (int i = 0; i < 199; i++) step(h, unit);
        h.assertTrue(unit.energy().getAmount() == 0 && unit.getItem(unit.outputSlot(1)).is(Items.GLASS)
                && menu.workEstimate().jobs() == 0, "Finishing tick has no phantom batch");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void holdingHighCannotRepeatEvenOnReload(GameTestHelper h) {
        var unit = smelter(h, 0);
        long full = unit.energy().getAmount();
        step(h, unit);
        h.assertTrue(unit.status() == Status.NEED_PULSE && unit.energy().getAmount() == full, "Quiet start");
        signal(h, unit, true);
        h.assertTrue(unit.progress() > 0 && unit.ports.pulseLanes() == 1, "Rising edge");
        for (int i = 0; i < 8; i++) step(h, unit);
        int paid = unit.progress();
        reload(h, unit);
        h.assertTrue(unit.progress() == paid && unit.ports.pulseLanes() == 1, "Unfinished batch restored");
        for (int i = 0; i < 440; i++) step(h, unit);
        long first = full - unit.energy().getAmount();
        h.assertTrue(unit.getItem(1).is(Items.GLASS) && unit.getItem(1).getCount() == 1
                && first > 0 && unit.status() == Status.NEED_PULSE, "Exactly one job until signal falls");
        reload(h, unit);
        step(h, unit);
        h.assertTrue(unit.status() == Status.NEED_PULSE && unit.ports.pulseLanes() == 0, "No free edge on load");
        signal(h, unit, false);
        signal(h, unit, true);
        signal(h, unit, false);
        int extra = unit.accelerate(h.getLevel(), 1023);
        h.assertTrue(extra > 0 && extra < 200 && unit.getItem(1).getCount() == 2 && unit.getItem(0).getCount() == 2
                && unit.energy().getAmount() == full - 2 * first, "One short pulse, one full payment");
        h.assertTrue(unit.accelerate(h.getLevel(), 1023) == 0, "Do not restart on a bonus tick");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void unloadedConductorCannotStartOrRearmAProcessor(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(4, 3, 4));
        var edge = new BlockPos(origin.getX() | 15, level.getMaxY() - 9, (origin.getZ() & ~15) + 8);
        for (int i = 0; i < 64 && level.hasChunkAt(edge.east()); i++) edge = edge.east(16);
        h.assertTrue(level.hasChunkAt(edge) && !level.hasChunkAt(edge.east()), "Find unloaded neighbor");
        var local = level.getChunkAt(edge);
        var at = edge.west();
        var before = local.getBlockState(at);
        var beside = local.getBlockState(edge);
        h.assertTrue(before.isAir() && beside.isAir(), "Two empty cells above the test");
        int flags = Block.UPDATE_SKIP_ON_PLACE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
        try {
            local.setBlockState(at, Station.SMELTER.tier(0).defaultBlockState(), flags);
            var unit = (WorkshopEntity)level.getBlockEntity(at);
            unit.setItem(0, new ItemStack(Items.SAND, 2));
            unit.energy().setAmount(20_000);
            for (int mode = 1; mode <= 2; mode++) {
                unit.ports.cycleSignal();
                step(h, unit);
                h.assertTrue(unit.status() == Status.PAUSED && unit.energy().getAmount() == 20_000,
                        "Unknown power is neither high nor low");
            }
            unit.ports.cycleSignal();
            local.setBlockState(edge, Blocks.STONE.defaultBlockState(), flags);
            step(h, unit);
            h.assertTrue(!level.hasChunkAt(edge.east()) && unit.status() == Status.NEED_PULSE,
                    "No chunk load through the conductor and no order while the input is unknown");

            level.getChunkAt(edge.east()); // Only the test brings the neighboring chunk back.
            local.setBlockState(edge, Blocks.REDSTONE_BLOCK.defaultBlockState(), flags);
            step(h, unit);
            h.assertTrue(unit.ports.pulseLanes() == 0 && unit.energy().getAmount() == 20_000,
                    "A high first sample after configuration cannot create an edge");
            local.setBlockState(edge, beside, flags);
            step(h, unit);
            local.setBlockState(edge, Blocks.REDSTONE_BLOCK.defaultBlockState(), flags);
            step(h, unit);
            unit.accelerate(level, 1023);
            step(h, unit);
            h.assertTrue(unit.getItem(1).is(Items.GLASS) && unit.getItem(1).getCount() == 1
                    && unit.getItem(0).getCount() == 1 && unit.status() == Status.NEED_PULSE,
                    "A real low to high transition runs one operation after the neighbor returns");
        } finally {
            local.setBlockState(edge, beside, flags);
            local.setBlockState(at, before, flags);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void blockedLanesHaveIndependentWork(GameTestHelper h) {
        var unit = smelter(h, 1);
        if (unit.autoSort()) unit.toggleSort();
        unit.setItem(unit.inputSlot(1), new ItemStack(Items.SAND, 2));
        unit.setItem(unit.outputSlot(1), new ItemStack(Items.GLASS, 64));
        signal(h, unit, true);
        unit.setItem(unit.inputSlot(2), new ItemStack(Items.SAND, 2));
        unit.accelerate(h.getLevel(), 1023);
        h.assertTrue(unit.getItem(unit.outputSlot(0)).getCount() == 1 && unit.ports.pulseLanes() == 2,
                "Only the blocked lane keeps its order");
        unit.setItem(unit.outputSlot(1), ItemStack.EMPTY);
        step(h, unit);
        unit.accelerate(h.getLevel(), 1023);
        h.assertTrue(unit.getItem(unit.outputSlot(0)).getCount() == 1
                && unit.getItem(unit.outputSlot(1)).getCount() == 1 && unit.getItem(unit.outputSlot(2)).isEmpty()
                && unit.ports.pulseLanes() == 0, "No repeated jobs, no late arrivals");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void autoSortRunsBeforeThePulseAndBusyPulsesDoNotQueue(GameTestHelper h) {
        var unit = smelter(h, 4);
        unit.setItem(unit.inputSlot(0), new ItemStack(Items.SAND, 32));
        signal(h, unit, true);
        signal(h, unit, false);
        signal(h, unit, true);
        h.assertTrue(unit.ports.pulseLanes() == 511, "All nine input lanes loaded");
        unit.accelerate(h.getLevel(), 1023);
        for (int i = 0; i < 9; i++)
            h.assertTrue(unit.getItem(unit.outputSlot(i)).getCount() == 1, "One glass in lane " + i);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noPowerHoldsTheOrderButEmptyInputCancelsIt(GameTestHelper h) {
        var unit = smelter(h, 0);
        unit.energy().setAmount(0);
        signal(h, unit, true);
        signal(h, unit, false);
        h.assertTrue(unit.status() == Status.NO_POWER, "Wait for JE");
        unit.energy().setAmount(20000);
        step(h, unit);
        h.assertTrue(unit.progress() > 0, "Resumed without another signal");
        unit.setItem(0, ItemStack.EMPTY);
        step(h, unit);
        unit.setItem(0, new ItemStack(Items.SAND));
        step(h, unit);
        h.assertTrue(unit.status() == Status.NEED_PULSE && unit.progress() == 0, "Cancelled on empty");
        unit.setItem(0, ItemStack.EMPTY);
        signal(h, unit, true);
        unit.setItem(0, new ItemStack(Items.SAND));
        step(h, unit);
        h.assertTrue(unit.status() == Status.NEED_PULSE, "Empty pulses do not bank credit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void copyingSettingsDoesNotCopyAJob(GameTestHelper h) {
        var unit = smelter(h, 0);
        signal(h, unit, true);
        unit.ports.toggleEject();
        h.assertTrue(unit.ports.pulseLanes() == 1 && unit.ports.controls() == 7, "Keep job while changing output");
        var world = h.getLevel();
        var pos = unit.getBlockPos().east(2);
        world.setBlockAndUpdate(pos, Station.SMELTER.tier(1).defaultBlockState());
        var other = (WorkshopEntity)world.getBlockEntity(pos);
        other.setItem(0, new ItemStack(Items.SAND));
        var card = JuganismGearGameTests.item("configuration_card");
        ConfigurationCard.configure(card, unit, true);
        ConfigurationCard.configure(card, other, false);
        step(h, other);
        h.assertTrue(other.ports.controls() == 7 && other.status() == Status.NEED_PULSE
                && other.ports.pulseLanes() == 0, "Already high when configured");
        other.ports.cycleSignal();
        h.assertTrue(other.ports.controls() == 4, "Cycle back to always and retain auto-eject");
        unit.ports.reset();
        h.assertTrue(unit.ports.pulseLanes() == 0 && unit.ports.controls() == 0, "Defaults clear order");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void generatorsKeepThreeModes(GameTestHelper h) {
        var unit = place(h, Station.HEAT, 0);
        select(unit);
        h.assertTrue(unit.ports.controls() == 0, "Always, high, low");
        unit.ports.loadControls(7);
        h.assertTrue(unit.ports.controls() == 0, "Cannot force pulse on a generator");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void automaticOutputDrainsBetweenPulses(GameTestHelper h) {
        var unit = smelter(h, 0);
        var world = h.getLevel();
        var down = unit.getBlockPos().below();
        world.setBlockAndUpdate(down, Blocks.BARREL.defaultBlockState());
        unit.ports.toggleEject();
        signal(h, unit, true);
        unit.accelerate(world, 1023);
        h.runAfterDelay(25, () -> {
            var target = (BarrelBlockEntity)world.getBlockEntity(down);
            h.assertTrue(unit.status() == Status.NEED_PULSE && target.getItem(0).is(Items.GLASS)
                    && target.getItem(0).getCount() == 1 && unit.getItem(1).isEmpty(), "Output drained, no second job");
            h.succeed();
        });
    }
}
