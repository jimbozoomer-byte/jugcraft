package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismPlantingGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final BlockPos AT = new BlockPos(4, 3, 4);

    static WorkshopEntity place(GameTestHelper h, Station station, int tier) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var block = station.tier(tier);
        var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        return (WorkshopEntity)level.getBlockEntity(pos);
    }

    private static void run(GameTestHelper h, WorkshopEntity unit, int ticks) {
        for (int i = 0; i < ticks; i++) unit.tick(h.getLevel(), unit.getBlockState());
    }

    static long insert(Storage<FluidVariant> tank, FluidVariant fluid, int amount) {
        try (var tx = Transaction.openOuter()) {
            long moved = tank.insert(fluid, amount * MB, tx);
            tx.commit();
            return moved / MB;
        }
    }

    static long supply(WorkshopEntity unit, int amount) {
        return insert(unit.inlet, FluidVariant.of(PetroFluids.NUTRIENT_SOLUTION_GAS.fluid()), amount);
    }

    @GameTest(structure = ROOM)
    public void nativeMachinesAndCropBook(GameTestHelper h) {
        var a = item("reinforced_alloy");
        var c = item("elite_circuit");
        var fuel = item("bio_fuel");
        h.assertTrue(craft(h, a, c, a, fuel, item("steel_casing"), fuel, a, c, a)
                .is(Station.PLANTER.block.asItem()), "Planting grid");
        a = item("infused_alloy");
        c = item("advanced_circuit");
        var metal = item("osmium_ingot");
        h.assertTrue(craft(h, a, c, a, metal, item("juganism_crusher"), metal, a, c, a)
                .is(Station.RECYCLER.block.asItem()), "Recycler grid");
        var recipes = h.getLevel().getServer().getRecipeManager();
        var crops = recipes.getRecipes().stream().map(r -> r.value())
                .filter(r -> r.getType() == WorkshopRecipe.PLANTING).map(r -> (WorkshopRecipe)r).toList();
        int expected = 48 + (JugcraftConfig.isFeatureEnabled("agriculture") ? 4 : 0)
                + (JugcraftConfig.isFeatureEnabled("concordance") ? 10 : 0);
        h.assertTrue(crops.size() == expected && crops.stream().allMatch(r -> r.material == Infusion.NUTRIENT
                && r.units == 200 && r.ticks == 200 && r.feedCount() == 0), "Gas-fed crops and enabled expansions");
        var wheat = recipes.getRecipeFor(WorkshopRecipe.PLANTING,
                new SingleRecipeInput(new ItemStack(Items.WHEAT_SEEDS)), h.getLevel()).orElseThrow().value();
        var second = wheat.secondary.orElseThrow();
        h.assertTrue(second.chance() == .8f && second.result().create().is(Items.WHEAT_SEEDS)
                && wheat.output().create().getCount() == 5, "Source seed return and wheat yield");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pasteVaporFeedsDissolutionAndPlanting(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(AT);
        level.setBlockAndUpdate(base.east(2), Juganism.rotary.defaultBlockState());
        var rotary = (GasProcessEntity)level.getBlockEntity(base.east(2));
        var paste = FluidVariant.of(PetroFluids.NUTRITIONAL_PASTE.source());
        var vapor = FluidVariant.of(PetroFluids.NUTRITIONAL_PASTE_VAPOR.fluid());
        h.assertTrue(insert(rotary.gauge(1), paste, 400) == 400, "Accept the Liquifier's paste");
        rotary.energy().setAmount(100_000);
        for (int i = 0; i < 400; i++) rotary.tick(level, rotary.getBlockState());
        h.assertTrue(rotary.gauge(0).getResource().equals(vapor) && rotary.gauge(0).getAmount() == 400 * MB,
                "One-to-one paste vapor");
        level.setBlockAndUpdate(base.west(2), Juganism.dissolution.defaultBlockState());
        var chamber = (SlurryEntity)level.getBlockEntity(base.west(2));
        h.assertTrue(chamber.canPlaceItem(2, item("bio_fuel")), "Accept Bio Fuel");
        chamber.setItem(2, item("bio_fuel").copyWithCount(4));
        try (var tx = Transaction.openOuter()) {
            long moved = rotary.gauge(0).extract(vapor, 400 * MB, tx);
            h.assertTrue(moved == 400 * MB && chamber.gauge(0).insert(vapor, moved, tx) == moved, "Feed chamber");
            tx.commit();
        }
        for (int i = 0; i < 400; i++) {
            if (i % 200 == 0) chamber.energy().setAmount(80_000);
            chamber.tick(level, chamber.getBlockState());
        }
        var gas = FluidVariant.of(PetroFluids.NUTRIENT_SOLUTION_GAS.fluid());
        h.assertTrue(chamber.gauge(1).getResource().equals(gas) && chamber.gauge(1).getAmount() == 200 * MB
                && chamber.gauge(0).getAmount() == 0 && chamber.getItem(2).isEmpty(), "Two batches make one crop's gas");
        var unit = place(h, Station.PLANTER, 0);
        var inlet = FluidStorage.SIDED.find(level, base, Direction.WEST);
        h.assertTrue(insert(inlet, FluidVariant.of(PetroFluids.NUTRIENT_SOLUTION.source()), 200) == 0
                && insert(inlet, vapor, 200) == 0, "Do not accept liquid fertilizer or raw vapor");
        try (var tx = Transaction.openOuter()) {
            long moved = chamber.gauge(1).extract(gas, 200 * MB, tx);
            h.assertTrue(moved == 200 * MB && inlet.insert(gas, moved, tx) == moved, "Nutrients via tube");
            tx.commit();
        }
        unit.setItem(0, new ItemStack(Items.WHEAT_SEEDS));
        unit.energy().setAmount(10_000);
        run(h, unit, 200);
        h.assertTrue(unit.getItem(0).isEmpty() && unit.getItem(1).is(Items.WHEAT) && unit.getItem(1).getCount() == 5
                && unit.energy().getAmount() == 0 && unit.stored(Infusion.NUTRIENT) == 0, "Harvest wheat");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void reservesGasPerLaneAndWonTConsumeSeedReturns(GameTestHelper h) {
        var unit = place(h, Station.PLANTER, 1);
        unit.toggleSort();
        unit.energy().setAmount(30_000);
        for (int i = 0; i < 3; i++) unit.setItem(unit.inputSlot(i), new ItemStack(Items.WHEAT_SEEDS));
        unit.setItem(2, new ItemStack(Items.WHEAT_SEEDS, 64));
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(unit.inlet.insert(FluidVariant.of(PetroFluids.NUTRIENT_SOLUTION_GAS.fluid()),
                    999 * MB, tx) == 630 * MB, "Three 210 mB reserves");
        }
        h.assertTrue(unit.stored(Infusion.NUTRIENT) == 0 && supply(unit, 399) == 399, "Rollback");
        run(h, unit, 200);
        h.assertTrue(unit.getItem(2).getCount() == 64 && unit.getItem(1).isEmpty() && unit.getItem(4).getCount() == 5
                && unit.getItem(7).isEmpty() && unit.progress(2) == 0 && unit.stored(Infusion.NUTRIENT) == 199
                && unit.energy().getAmount() == 20_000, "Blocked first lane, only second funded");
        unit.setItem(2, new ItemStack(Items.WHEAT_SEEDS, 32));
        run(h, unit, 1);
        h.assertTrue(unit.getItem(2).getCount() == 32 && unit.progress() == 0, "Seed returns are not solid feed");
        h.assertTrue(supply(unit, 201) == 201, "Top up two lanes");
        run(h, unit, 200);
        h.assertTrue(unit.getItem(1).getCount() == 5 && unit.getItem(7).getCount() == 5
                && unit.stored(Infusion.NUTRIENT) == 0 && unit.energy().getAmount() == 0, "Two paid lanes");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void topAccessUpgradeAndDropOnce(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var unit = place(h, Station.PLANTER, 0);
        var base = unit.getBlockPos();
        player.setPos(base.getX() + .5, base.getY(), base.getZ() + 1.5);
        var block = (PlantingBlock)unit.workshop;
        var top = base.above();
        var upper = level.getBlockState(top);
        var hit = new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(top), Direction.SOUTH, top, false);
        h.assertTrue(upper.is(block) && level.getBlockEntity(top) == null
                && block.getContainer(upper, level, top) == unit && unit.canPlaceItemThroughFace(0,
                new ItemStack(Items.CACTUS), Direction.UP), "Hopper through the glass roof");
        block.useWithoutItem(upper, level, top, player, hit);
        h.assertTrue(player.containerMenu instanceof WorkshopMenu, "Top opens the lower inventory");
        player.closeContainer();
        unit.setItem(0, new ItemStack(Items.CACTUS));
        unit.setItem(2, new ItemStack(Items.WHEAT_SEEDS, 4));
        unit.setItem(block.chemicalSlot(), new ItemStack(Juganism.chemicalUpgrade));
        unit.energy().setAmount(10_000);
        supply(unit, 210);
        run(h, unit, 73);
        var kit = item("basic_tier_installer");
        h.assertTrue(block.useItemOn(kit, upper, level, top, player, InteractionHand.MAIN_HAND, hit)
                == InteractionResult.SUCCESS && kit.isEmpty(), "Install through upper face");
        var after = (WorkshopEntity)level.getBlockEntity(base);
        var factory = Station.PLANTER.tier(1);
        h.assertTrue(after.workshop == factory && level.getBlockState(top).is(factory) && level.getBlockEntity(top) == null
                && after.getItem(2).getCount() == 4 && after.progress() == 73 && after.energy().getAmount() == 6350
                && after.stored(Infusion.NUTRIENT) == 210 && after.getItem(factory.chemicalSlot()).is(Juganism.chemicalUpgrade),
                "Both halves upgrade with items, work, modules, energy and gas intact");
        run(h, after, 127);
        h.assertTrue(after.getItem(1).getCount() == 5 && after.getItem(0).isEmpty(), "Finish once");
        level.destroyBlock(top, true);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(2));
        h.assertTrue(level.isEmptyBlock(base) && level.isEmptyBlock(top)
                && drops.stream().filter(e -> e.getItem().is(factory.asItem())).count() == 1
                && drops.stream().filter(e -> e.getItem().is(Items.CACTUS)).mapToInt(e -> e.getItem().getCount()).sum() == 5,
                "Only one machine and one harvest when broken from above");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void planterWonTReplaceTheCeiling(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var base = h.absolutePos(AT);
        level.setBlockAndUpdate(base.above(), Blocks.STONE.defaultBlockState());
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base), Direction.UP, base, false);
        var machine = Station.PLANTER.block;
        var context = new BlockPlaceContext(player, hand, new ItemStack(machine), hit);
        h.assertTrue(machine.getStateForPlacement(context) == null, "Blocked above");
        level.removeBlock(base.above(), false);
        h.assertTrue(machine.getStateForPlacement(new BlockPlaceContext(player, hand, new ItemStack(machine), hit))
                != null, "Allowed with headroom");
        place(h, Station.PLANTER, 4);
        level.destroyBlock(base, true);
        h.assertTrue(level.isEmptyBlock(base.above()), "Breaking the controller clears its glass");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void recyclerChargesForEachAttemptAndWaitsForRoom(GameTestHelper h) {
        var unit = place(h, Station.RECYCLER, 0);
        var level = h.getLevel();
        for (var stack : new ItemStack[]{new ItemStack(Items.DIRT), new ItemStack(Items.GRASS_BLOCK),
                new ItemStack(Items.STONE), item("substrate")}) {
            var job = level.recipeAccess().getRecipeFor(WorkshopRecipe.RECYCLING,
                    new SingleRecipeInput(stack), level).orElseThrow().value();
            h.assertTrue(job.chance == (stack.is(item("substrate").getItem()) ? .43f : .17f) && unit.canPlaceItem(0, stack),
                    "Correct chance for " + stack);
        }
        unit.setItem(1, item("scrap").copyWithCount(64));
        unit.setItem(0, new ItemStack(Items.DIRT, 2));
        unit.energy().setAmount(20_000);
        run(h, unit, 200);
        h.assertTrue(unit.progress() == 0 && unit.energy().getAmount() == 20_000
                && unit.getItem(0).getCount() == 2, "No rolling against a full output");
        unit.setItem(1, ItemStack.EMPTY);
        run(h, unit, 199);
        h.assertTrue(unit.getItem(1).isEmpty() && unit.getItem(0).getCount() == 2, "No early roll");
        unit.accelerate(level, 999);
        h.assertTrue(unit.getItem(0).isEmpty() && unit.energy().getAmount() == 0
                && unit.getItem(1).getCount() <= 2, "Two attempts paid including failures");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void compressOnlyFullStackOfScrap(GameTestHelper h) {
        var unit = place(h, Station.COMPRESSOR, 0);
        unit.setItem(0, item("scrap").copyWithCount(63));
        unit.setItem(2, item("osmium_ingot"));
        unit.energy().setAmount(20_000);
        run(h, unit, 1);
        h.assertTrue(unit.getItem(2).getCount() == 1 && unit.progress() == 0, "Wait for the last scrap");
        unit.setItem(0, item("scrap").copyWithCount(64));
        run(h, unit, 200);
        h.assertTrue(unit.getItem(0).isEmpty() && unit.getItem(2).isEmpty()
                && unit.getItem(1).is(item("scrap_box").getItem()), "One Scrap Box");
        h.succeed();
    }
}
