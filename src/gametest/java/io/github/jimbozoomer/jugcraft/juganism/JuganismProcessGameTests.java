package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;

public final class JuganismProcessGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static SlurryBlock factory(SlurryBlock single, int tier) {
        var block = single;
        for (int i = 1; i <= tier; i++) block = Juganism.processUpgrade(block, i);
        return block;
    }

    static FluidVariant gas(String key) { return FluidVariant.of(PetroFluids.GASES.get(key).fluid()); }

    static SlurryEntity place(GameTestHelper h, SlurryBlock block) {
        var pos = h.absolutePos(new BlockPos(6, 3, 6));
        h.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
        var unit = (SlurryEntity)h.getLevel().getBlockEntity(pos);
        unit.energy().setAmount(block.baseCapacity());
        return unit;
    }

    static void run(GameTestHelper h, SlurryEntity unit, int ticks) {
        unit.tick(h.getLevel(), unit.getBlockState());
        h.assertTrue(unit.accelerate(h.getLevel(), ticks - 1) == ticks - 1, "Missing work in " + unit.getBlockState());
    }

    static long amount(SlurryEntity unit, int port) {
        return unit.gauge(port).getAmount() / FluidNetworks.DROPLETS_PER_MB;
    }

    @GameTest(structure = ROOM)
    public void upgradesFollowEveryChemicalLine(GameTestHelper h) {
        for (var root : new SlurryBlock[]{Juganism.dissolution, Juganism.washer, Juganism.crystallizer,
                Juganism.oxidizer, Juganism.reactionChamber, Juganism.pigmentExtractor, Juganism.paintingMachine}) {
            h.assertTrue(Juganism.processUpgrade(root, 2) == null, "Skipped Basic tier");
            for (int tier = 1; tier <= 4; tier++) {
                var block = factory(root, tier);
                h.assertTrue(block.step == root.step && block.lanes == 2 * tier + 1
                        && block.menu != null && block.tankSize(1) == 10_000 * block.lanes, "Wrong factory " + block);
            }
        }
        h.assertTrue(Juganism.processUpgrade(Juganism.synthesizer, 1) == null, "Unexpected upgrade");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void reservesOneDosePerActiveLane(GameTestHelper h) {
        var machine = factory(Juganism.crystallizer, 4);
        var unit = place(h, machine);
        h.assertTrue(insert(unit.gauge(0), gas("clean_iron_slurry"), 200) == 200, "First dose");
        run(h, unit, 200);
        var crystal = item("iron_crystal").getItem();
        h.assertTrue(unit.energy().getAmount() == machine.baseCapacity() - 80_000
                && unit.getItem(machine.output(0)).is(crystal) && unit.getItem(machine.output(1)).isEmpty()
                && amount(unit, 0) == 0, "One dose must fund only one lane");
        insert(unit.gauge(0), gas("clean_iron_slurry"), 1800);
        run(h, unit, 200);
        for (int i = 0; i < 9; i++) {
            var stack = unit.getItem(machine.output(i));
            h.assertTrue(stack.is(crystal) && stack.getCount() == (i == 0 ? 2 : 1), "Lane " + i);
        }
        h.assertTrue(unit.energy().getAmount() == machine.baseCapacity() - 800_000 && amount(unit, 0) == 0, "JE bill");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void oneWaterBudgetForAllWashers(GameTestHelper h) {
        var machine = factory(Juganism.washer, 4);
        var unit = place(h, machine);
        insert(unit.gauge(0), gas("dirty_iron_slurry"), 90_000);
        insert(unit.gauge(2), FluidVariant.of(Fluids.WATER), 52);
        run(h, unit, 2);
        h.assertTrue(amount(unit, 0) == 89_990 && amount(unit, 1) == 10 && amount(unit, 2) == 2
                && unit.gauge(1).getResource().equals(gas("clean_iron_slurry"))
                && unit.energy().getAmount() == machine.baseCapacity() - 2000, "Ten affordable washes");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void factoryCatchUpMatchesSingleSteps(GameTestHelper h) {
        var world = h.getLevel();
        for (var base : new SlurryBlock[]{Juganism.washer, Juganism.crystallizer, Juganism.dissolution}) {
            var machine = factory(base, 4);
            var first = h.absolutePos(new BlockPos(5, 3, 5));
            var second = first.east(2);
            world.setBlockAndUpdate(first, machine.defaultBlockState());
            world.setBlockAndUpdate(second, machine.defaultBlockState());
            var fast = (SlurryEntity)world.getBlockEntity(first);
            var reference = (SlurryEntity)world.getBlockEntity(second);
            for (var unit : new SlurryEntity[]{fast, reference}) {
                unit.toggleSort();
                unit.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
                unit.energy().setAmount(5_120_071);
                if (base == Juganism.washer) {
                    unit.setItem(0, new ItemStack(Juganism.speedUpgrade, 2));
                    insert(unit.gauge(0), gas("dirty_iron_slurry"), 90_000);
                    insert(unit.gauge(2), FluidVariant.of(Fluids.WATER), 84_272);
                } else if (base == Juganism.crystallizer) {
                    insert(unit.gauge(0), gas("clean_iron_slurry"), 5_710);
                } else {
                    insert(unit.gauge(0), gas("sulfuric_acid_vapor"), 23_000);
                    unit.setItem(machine.input(0), new ItemStack(Items.IRON_ORE, 6));
                    unit.setItem(machine.input(1), new ItemStack(Items.GOLD_ORE, 2));
                    unit.setItem(machine.input(2), new ItemStack(Items.DEEPSLATE_IRON_ORE, 3));
                }
                unit.tick(world, unit.getBlockState());
            }
            for (int ticks : new int[]{1, 17, 179, 203, 1023}) {
                int charged = 0;
                while (charged < ticks && reference.accelerate(world, 1) == 1) charged++;
                h.assertTrue(fast.accelerate(world, ticks) == charged, "Tick cost " + base + " at " + ticks);
                h.assertTrue(reference.saveWithoutMetadata(world.registryAccess()).equals(fast.saveWithoutMetadata(world.registryAccess())),
                        "Saved items, fluids, energy and partial progress " + base + " at " + ticks);
            }
            world.removeBlock(first, false);
            world.removeBlock(second, false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void foodCatchUpMatchesSingleSteps(GameTestHelper h) {
        var world = h.getLevel();
        var machine = Juganism.LIQUIFIERS.get(4);
        var first = h.absolutePos(new BlockPos(5, 3, 5));
        var second = first.east(2);
        world.setBlockAndUpdate(first, machine.defaultBlockState());
        world.setBlockAndUpdate(second, machine.defaultBlockState());
        var fast = (LiquifierEntity)world.getBlockEntity(first);
        var reference = (LiquifierEntity)world.getBlockEntity(second);
        for (var unit : new LiquifierEntity[]{fast, reference}) {
            unit.toggleSort();
            unit.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
            unit.setItem(0, new ItemStack(Juganism.speedUpgrade, 3));
            unit.energy().setAmount(110_003);
            for (int i = 0; i < 7; i++) unit.setItem(machine.input(i), new ItemStack(Items.BREAD, 4 + i));
            unit.setItem(machine.input(7), new ItemStack(Items.HONEY_BOTTLE, 4));
            unit.setItem(machine.input(8), new ItemStack(Items.MUSHROOM_STEW));
            unit.tick(world, unit.getBlockState());
        }
        for (int ticks : new int[]{1, 37, 63, 400, 1023}) {
            int charged = 0;
            while (charged < ticks && reference.accelerate(world, 1) == 1) charged++;
            h.assertTrue(fast.accelerate(world, ticks) == charged, "Food tick cost at " + ticks);
            h.assertTrue(reference.saveWithoutMetadata(world.registryAccess()).equals(fast.saveWithoutMetadata(world.registryAccess())),
                    "Saved food, returns, energy and paste at " + ticks);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void mixedProductsNeverOverwriteEachOther(GameTestHelper h) {
        var machine = factory(Juganism.dissolution, 1);
        var unit = place(h, machine);
        insert(unit.gauge(0), gas("sulfuric_acid_vapor"), 800);
        unit.setItem(machine.input(0), new ItemStack(Items.IRON_ORE));
        unit.setItem(machine.input(1), new ItemStack(Items.GOLD_ORE));
        unit.setItem(machine.input(2), new ItemStack(Items.DEEPSLATE_IRON_ORE));
        run(h, unit, 200);
        h.assertTrue(amount(unit, 0) == 400 && amount(unit, 1) == 2000
                && unit.gauge(1).getResource().equals(gas("dirty_iron_slurry"))
                && unit.energy().getAmount() == machine.baseCapacity() - 160_000
                && unit.getItem(machine.input(1)).is(Items.GOLD_ORE), "Incompatible slurry consumed resources");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void upgradeInPlaceKeepsLaneHistory(GameTestHelper h) {
        var level = h.getLevel();
        var unit = place(h, Juganism.oxidizer);
        var pos = unit.getBlockPos();
        var owner = TestPlayers.survivor(h);
        owner.snapTo(Vec3.atBottomCenterOf(pos.east(2)));
        unit.setItem(2, new ItemStack(Items.CHARCOAL));
        run(h, unit, 100);
        for (int tier = 1; tier <= 4; tier++) {
            var kit = new ItemStack(Juganism.INSTALLERS.get(tier - 1));
            h.assertTrue(((TierInstaller)kit.getItem()).install(kit, owner, level, pos, Direction.UP)
                    == InteractionResult.SUCCESS && kit.isEmpty(), "In-place upgrade " + tier);
            unit = (SlurryEntity)level.getBlockEntity(pos);
            h.assertTrue(unit.getBlockState().is(factory(Juganism.oxidizer, tier))
                    && unit.getItem(2).is(Items.CHARCOAL) && unit.energy().getAmount() == 60_000, "Restored stock");
        }
        run(h, unit, 100);
        h.assertTrue(unit.getItem(2).isEmpty() && amount(unit, 1) == 20
                && unit.energy().getAmount() == 40_000, "Resumed at halfway");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pressurisedReactionsReserveTheLiquidToo(GameTestHelper h) {
        var machine = factory(Juganism.reactionChamber, 1);
        var unit = place(h, machine);
        insert(unit.gauge(0), gas("oxygen"), 30);
        insert(unit.gauge(2), FluidVariant.of(PetroFluids.LIQUID_ETHENE.source()), 100);
        for (int i = 0; i < 3; i++) unit.setItem(machine.input(i), item("substrate"));
        for (int i = 0; i < 60; i++) {
            unit.energy().setAmount(machine.baseCapacity());
            unit.tick(h.getLevel(), unit.getBlockState());
            h.assertTrue(unit.energy().getAmount() == machine.baseCapacity() - 2010, "Reaction cost " + i);
        }
        h.assertTrue(amount(unit, 0) == 10 && amount(unit, 2) == 0
                && unit.getItem(machine.output(0)).is(item("hdpe_pellets").getItem())
                && unit.getItem(machine.output(1)).is(item("hdpe_pellets").getItem())
                && unit.getItem(machine.input(2)).is(item("substrate").getItem()), "Only two liquid doses");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pigmentRetainsNamesAndHopperFaces(GameTestHelper h) {
        var machine = factory(Juganism.paintingMachine, 4);
        var unit = place(h, machine);
        var label = Component.literal("Ranch banner");
        insert(unit.gauge(0), gas("pigment_black"), 256 * 9);
        var upper = unit.getSlotsForFace(Direction.UP);
        var lower = unit.getSlotsForFace(Direction.DOWN);
        h.assertTrue(upper.length == 9 && lower.length == 9, "All ports");
        for (int i = 0; i < 9; i++) {
            var wool = new ItemStack(Items.WOOL.white());
            wool.set(DataComponents.CUSTOM_NAME, label);
            h.assertTrue(unit.canPlaceItemThroughFace(upper[i], wool, Direction.UP)
                    && !unit.canPlaceItemThroughFace(lower[i], wool, Direction.UP), "Input routing");
            unit.setItem(upper[i], wool);
        }
        run(h, unit, 200);
        for (var slot : lower) {
            var product = unit.getItem(slot);
            h.assertTrue(unit.canTakeItemThroughFace(slot, product, Direction.DOWN)
                    && product.is(Items.WOOL.black()) && label.equals(product.get(DataComponents.CUSTOM_NAME)), "Painted item");
        }
        h.assertTrue(amount(unit, 0) == 0, "Exact pigment cost");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void extractorsOnlySpendForMatchingDye(GameTestHelper h) {
        var machine = factory(Juganism.pigmentExtractor, 1);
        var unit = place(h, machine);
        unit.setItem(2, new ItemStack(Items.WOOL.white()));
        unit.setItem(3, new ItemStack(Items.WOOL.red()));
        unit.setItem(4, new ItemStack(Items.WOOL.white()));
        run(h, unit, 100);
        h.assertTrue(amount(unit, 1) == 384 && unit.gauge(1).getResource().equals(gas("pigment_white"))
                && unit.getItem(3).is(Items.WOOL.red())
                && unit.energy().getAmount() == machine.baseCapacity() - 40_000, "Concurrent extraction");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void centrifugeColumnUpgradesKeepBothTanks(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(6, 3, 6));
        player.snapTo(Vec3.atBottomCenterOf(base.east(2)));
        var level = h.getLevel();
        var unit = JuganismColumnGameTests.place(player, base, Juganism.centrifuge);
        boolean enabled = io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium");
        unit.energy().setAmount(40_000);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        if (enabled) {
            JuganismColumnGameTests.feed(unit, "nuclear_waste", 1000);
            unit.tick(level, unit.getBlockState());
        }
        for (int tier = 1; tier <= 4; tier++) {
            var kit = new ItemStack(Juganism.INSTALLERS.get(tier - 1));
            h.assertTrue(((TierInstaller)kit.getItem()).install(kit, player, level, base.above(), Direction.NORTH)
                    == InteractionResult.SUCCESS && kit.isEmpty(), "Top installer " + tier);
            unit = (GasProcessEntity)level.getBlockEntity(base);
            var machine = Juganism.CENTRIFUGES.get(tier);
            h.assertTrue(unit.getBlockState().is(machine) && level.getBlockState(base.above()).is(machine)
                    && level.getBlockEntity(base.above()) == null, "One owner for both halves");
            h.assertTrue(unit.gauge(0).getAmount() == (enabled ? 990 * mb : 0)
                    && unit.gauge(1).getAmount() == (enabled ? mb : 0), "Tanks survived");
        }
        if (enabled) {
            unit.tick(level, unit.getBlockState());
            h.assertTrue(unit.gauge(0).getAmount() == 900 * mb && unit.gauge(1).getAmount() == 10 * mb
                    && unit.energy().getAmount() == 38_000, "9 real batches at 200 JE apiece");
            h.assertTrue(unit.accelerate(level, 400) == 10 && unit.gauge(0).getAmount() == 0
                    && unit.gauge(1).getAmount() == 100 * mb && unit.energy().getAmount() == 20_000,
                    "Overclock stops at the last dose");
        } else h.assertTrue(JuganismColumnGameTests.feed(unit, "nuclear_waste", 200) == 0, "Disabled isotope");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void liquifierRetainsCanteenAndReturnsPerLane(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(6, 3, 6));
        player.snapTo(Vec3.atBottomCenterOf(pos.east(2)));
        level.setBlockAndUpdate(pos, Juganism.liquifier.defaultBlockState());
        var unit = (LiquifierEntity)level.getBlockEntity(pos);
        unit.setItem(2, new ItemStack(Items.MUSHROOM_STEW));
        unit.setItem(4, new ItemStack(Juganism.canteen));
        unit.energy().setAmount(40_000);
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.accelerate(level, 49) == 49, "Half a bowl");
        for (var installer : Juganism.INSTALLERS) {
            var kit = new ItemStack(installer);
            h.assertTrue(((TierInstaller)installer).install(kit, player, level, pos, Direction.UP)
                    == InteractionResult.SUCCESS, "Install food line");
        }
        unit = (LiquifierEntity)level.getBlockEntity(pos);
        h.assertTrue(unit.getItem(4).is(Juganism.canteen) && unit.energy().getAmount() == 30_000
                && unit.getItem(2).is(Items.MUSHROOM_STEW), "Food and dock");
        unit.setItem(4, ItemStack.EMPTY);
        var upper = unit.getSlotsForFace(Direction.UP);
        var lower = unit.getSlotsForFace(Direction.DOWN);
        h.assertTrue(upper.length == 9 && lower.length == 9, "Nine food ports");
        for (int i = 1; i < 9; i++) unit.setItem(upper[i], new ItemStack(Items.MUSHROOM_STEW));
        unit.setItem(lower[3], new ItemStack(Items.BOWL, 64));
        unit.energy().setAmount(200_000);
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.accelerate(level, 99) == 99, "Paid batches");
        h.assertTrue(unit.energy().getAmount() == 50_000 && unit.output().getAmount()
                == 8 * LiquifierEntity.yieldMb(new ItemStack(Items.MUSHROOM_STEW)) * FluidNetworks.DROPLETS_PER_MB,
                "Seven whole bowls and the half-finished one");
        for (int i = 0; i < 9; i++) h.assertTrue(unit.getItem(lower[i]).is(Items.BOWL)
                && unit.getItem(lower[i]).getCount() == (i == 3 ? 64 : 1)
                && unit.getItem(upper[i]).isEmpty() == (i != 3), "Bowl return " + i);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void onlyOneLoafFitsInRemainingPasteSpace(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(6, 3, 6));
        var machine = Juganism.LIQUIFIERS.get(4);
        level.setBlockAndUpdate(pos, machine.defaultBlockState());
        var unit = (LiquifierEntity)level.getBlockEntity(pos);
        var saved = unit.saveWithoutMetadata(level.registryAccess());
        saved.putLong("paste", 89_750 * FluidNetworks.DROPLETS_PER_MB);
        unit.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
        for (int i = 0; i < 9; i++) unit.setItem(machine.input(i), new ItemStack(Items.BREAD));
        unit.energy().setAmount(300_000);
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.accelerate(level, 1000) == 99 && unit.energy().getAmount() == 280_000
                && unit.getItem(machine.input(0)).isEmpty() && unit.getItem(machine.input(1)).is(Items.BREAD)
                && unit.output().getAmount() == 90_000 * FluidNetworks.DROPLETS_PER_MB, "Last dose of paste");
        h.succeed();
    }

    /** Run production directly, without time acceleration or a wall-clock pass threshold. */
    @GameTest(structure = ROOM)
    public void mixedWorkshopCompletesWithoutSharingStock(GameTestHelper h) {
        var level = h.getLevel();
        var wash = factory(Juganism.washer, 4);
        var crystal = factory(Juganism.crystallizer, 4);
        var food = Juganism.LIQUIFIERS.get(4);
        var units = new FluidWorkshopEntity[36];
        for (int i = 0; i < units.length; i++) {
            var pos = h.absolutePos(new BlockPos(2 + i % 6 * 2, 3, 2 + i / 6 * 2));
            var block = switch (i % 3) {
                case 0 -> wash;
                case 1 -> crystal;
                default -> food;
            };
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            units[i] = (FluidWorkshopEntity)level.getBlockEntity(pos);
            var unit = units[i];
            unit.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
            unit.energy().setAmount(2_000_000);
            h.assertTrue(unit.energy().getAmount() == 2_000_000, "Stored energy " + i);
            switch (i % 3) {
                case 0 -> {
                    insert(unit.gauge(0), gas("dirty_iron_slurry"), 9_000);
                    insert(unit.gauge(2), FluidVariant.of(Fluids.WATER), 45_000);
                }
                case 1 -> insert(unit.gauge(0), gas("clean_iron_slurry"), 9_000);
                default -> {
                    for (int k = 0; k < 9; k++) unit.setItem(food.input(k), new ItemStack(Items.BREAD, 10));
                }
            }
        }
        long[] sample = new long[800];
        for (int t = 0; t < 1_000; t++) {
            long start = System.nanoTime();
            for (var unit : units) {
                if (unit instanceof LiquifierEntity mix) mix.tick(level, mix.getBlockState());
                else ((SlurryEntity)unit).tick(level, unit.getBlockState());
            }
            if (t >= 200) sample[t - 200] = System.nanoTime() - start;
        }
        for (int i = 0; i < units.length; i++) {
            var unit = units[i];
            long balance = unit.energy().getAmount();
            if (unit instanceof LiquifierEntity mix) {
                h.assertTrue(balance == 1_820_000 && mix.output().getAmount() == 22_500 * FluidNetworks.DROPLETS_PER_MB,
                        "Bread and energy balance " + i);
                for (int k = 0; k < 9; k++) h.assertTrue(mix.getItem(food.input(k)).isEmpty(), "Bread left");
            } else if (unit instanceof SlurryEntity line) {
                h.assertTrue(amount(line, 0) == 0, "Slurry left " + i);
                if (i % 3 == 0) {
                    h.assertTrue(balance == 200_000 && amount(line, 1) == 9_000 && amount(line, 2) == 0,
                            "Washer and energy balance " + i);
                } else {
                    h.assertTrue(balance == 1_640_000, "Crystallizer energy " + i);
                    for (int k = 0; k < 9; k++)
                        h.assertTrue(line.getItem(crystal.output(k)).getCount() == 5, "Crystals from lane " + k);
                }
            }
        }
        java.util.Arrays.sort(sample);
        System.out.println("Mixed workshop, 36 Ultimate machines, 324 lanes, 800 samples. Median "
                + sample[400] + " ns, p95 " + sample[759] + " ns");
        h.succeed();
    }
}
