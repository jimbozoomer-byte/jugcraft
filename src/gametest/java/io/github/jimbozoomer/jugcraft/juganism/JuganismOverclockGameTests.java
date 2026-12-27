package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockBlock.Tier.*;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockTarget.Reason;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockMenu.*;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;

public final class JuganismOverclockGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos CENTER = new BlockPos(6, 45, 6);
    private static final int NORTH = Direction.NORTH.ordinal();

    private OverclockEntity clock(GameTestHelper h, OverclockBlock.Tier tier, int x) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER).east(x);
        var state = tier.block().defaultBlockState();
        world.setBlockAndUpdate(pos, state);
        if (tier.zone()) EngineeringShell.place(OverclockBlock.Zone.SHELL, world, pos, state);
        var unit = (OverclockEntity)world.getBlockEntity(pos);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        h.assertTrue(unit.assign(player), "Placed by survivor");
        unit.energy.setAmount(unit.tier.capacity);
        return unit;
    }

    private WorkshopEntity machine(GameTestHelper h, BlockPos pos, Station kind, int tier) {
        var world = h.getLevel();
        world.setBlockAndUpdate(pos, kind.tier(tier).defaultBlockState());
        var unit = (WorkshopEntity)world.getBlockEntity(pos);
        unit.energy().setAmount(20_000L * unit.workshop.lanes);
        return unit;
    }

    @GameTest(structure = ROOM)
    public void stepsAndPrivatePower(GameTestHelper h) {
        var world = h.getLevel();
        var block = clock(h, SUPRAQUANTUM, 0);
        var actor = TestPlayers.survivor(h);
        actor.snapTo(Vec3.atBottomCenterOf(block.getBlockPos().south()));
        block.owner = actor.getUUID();
        var menu = new OverclockMenu(6, actor.getInventory(), block.getBlockPos(), block);
        h.assertTrue(menu.speed() == 16 && !menu.clickMenuButton(actor, SLOWER), "Safe speed at first placement");
        for (int speed : new int[]{32,64,256,1024})
            h.assertTrue(menu.clickMenuButton(actor, FASTER) && menu.speed() == speed, "Select " + speed);
        h.assertTrue(!menu.clickMenuButton(actor, FASTER) && !menu.clickMenuButton(actor, 255), "Clamp to tier");
        h.assertTrue(OverclockBudget.floor(100) == 64 && OverclockBudget.floor(15) == 0, "Round server cap down");
        menu.clickMenuButton(actor, FACE + NORTH);
        menu.clickMenuButton(actor, SIGNAL);
        block.tick(world);
        h.assertTrue(block.status == Reason.STOP && block.paid == 0, "Redstone stops and never charges");
        var save = block.saveWithoutMetadata(world.registryAccess());
        block.speed = 16;
        block.mask = 0;
        block.owner = null;
        block.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), save));
        h.assertTrue(block.speed == 1024 && block.mask == 1 << NORTH && block.redstone == 1 && block.permits(actor),
                "Speed, faces, owner and signal survive reload");
        block.owner = java.util.UUID.randomUUID();
        h.assertTrue(!menu.clickMenuButton(actor, SIGNAL), "Stale menu does not change settings");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void adjacentCostsAndDoubleServe(GameTestHelper h) {
        var world = h.getLevel();
        var first = clock(h, BASIC, 0);
        var another = clock(h, ULTIMATE, 2);
        var target = machine(h, first.getBlockPos().east(), Station.SMELTER, 0);
        target.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        target.tick(world, target.getBlockState());
        var pool = OverclockBudget.get(world.getServer());
        int before = pool.left;
        long power = target.energy().getAmount();
        first.tick(world);
        first.tick(world);
        another.tick(world);
        h.assertTrue(first.paid == 15 && first.active == 1 && first.energy.getAmount() == BASIC.capacity - 1500,
                "x16 pays for exactly fifteen extra ticks " + first.status);
        h.assertTrue(before - pool.left == 15 && another.status == Reason.SERVED && another.paid == 0,
                "One target is accelerated at most once across clocks " + another.status);
        h.assertTrue(power - target.energy().getAmount() == 750, "Machine still pays ordinary JE");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void capAndPowerAreHardLimits(GameTestHelper h) {
        var world = h.getLevel();
        var c = clock(h, ULTIMATE, 0);
        c.energy.setAmount(741);
        var target = machine(h, c.getBlockPos().north(), Station.SMELTER, 0);
        target.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        target.tick(world, target.getBlockState());
        var pool = OverclockBudget.get(world.getServer());
        int before = pool.left;
        try {
            pool.left = 5;
            c.tick(world);
            h.assertTrue(c.paid == 5 && pool.left == 0 && c.energy.getAmount() == 241, "Global limit stops mid step");
            var d = clock(h, ULTIMATE, 3);
            var other = machine(h, d.getBlockPos().north(), Station.SMELTER, 0);
            other.setItem(0, new ItemStack(Items.RAW_IRON, 4));
            other.tick(world, other.getBlockState());
            d.tick(world);
            h.assertTrue(d.status == Reason.LIMIT && d.paid == 0, "No extra work after server budget");
        } finally { pool.left = before; }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void stoppedOrEmptyTargetsAreFree(GameTestHelper h) {
        var world = h.getLevel();
        var c = clock(h, BASIC, 0);
        var target = machine(h, c.getBlockPos().north(), Station.SMELTER, 0);
        target.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        target.tick(world, target.getBlockState());
        target.energy().setAmount(0);
        world.setBlockAndUpdate(c.getBlockPos().east(), ELITE.block().defaultBlockState());
        var other = machine(h, c.getBlockPos().west(), Station.CHAMBER, 0);
        other.tick(world, other.getBlockState());
        c.tick(world);
        h.assertTrue(c.energy.getAmount() == BASIC.capacity && c.active == 0 && c.faces[NORTH] == Reason.WAIT
                && c.faces[Direction.EAST.ordinal()] == Reason.SKIP, "No payment for dead machines or other clocks");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void compareNineLanesToUnacceleratedFactory(GameTestHelper h) {
        var world = h.getLevel();
        var origin = h.absolutePos(CENTER);
        var normal = machine(h, origin, Station.INFUSER, 4);
        var fast = machine(h, origin.east(2), Station.INFUSER, 4);
        for (var unit : List.of(normal, fast)) {
            unit.setItem(WorkshopEntity.FEED, new ItemStack(Items.REDSTONE, 56));
            for (int i = 0; i < 9; i++) unit.setItem(unit.inputSlot(i), new ItemStack(Items.COPPER_INGOT, 6));
            unit.tick(world, unit.getBlockState());
        }
        int work = fast.accelerate(world, 1023);
        h.assertTrue(work == 399, "Buffer pays for exactly 400 full ticks including startup, got " + work);
        h.assertTrue(fast.getItem(fast.outputSlot(8)).getCount() == 2, "Two batches completed on the last lane");
        for (int i = 0; i < work; i++) normal.tick(world, normal.getBlockState());
        for (int i = 0; i < fast.getContainerSize(); i++)
            h.assertTrue(ItemStack.matches(fast.getItem(i), normal.getItem(i)), "Same input, shared feed and output in " + i
                    + " fast=" + fast.getItem(i) + " baseline=" + normal.getItem(i));
        for (int i = 0; i < 9; i++)
            h.assertTrue(normal.progress(i) == fast.progress(i), "Equal partial work on lane " + i);
        h.assertTrue(fast.energy().getAmount() == normal.energy().getAmount()
                && fast.stored(Infusion.REDSTONE) == normal.stored(Infusion.REDSTONE), "Paid once per active lane");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void illuminatedForgePaysOnce(GameTestHelper h) {
        var w = h.getLevel();
        var pos = h.absolutePos(CENTER);
        w.setBlockAndUpdate(pos, Juganism.FORGES.get(0).defaultBlockState());
        var unit = (ForgeEntity)w.getBlockEntity(pos);
        long now = w.getGameTime();
        for (long tick = now - 4799; tick <= now; tick++) unit.illuminate(tick, 1);
        unit.configure(1);
        unit.energy.setAmount(10_000);
        unit.setItem(EngineeringForge.input(0), new ItemStack(Items.IRON_INGOT));
        unit.setItem(0, new ItemStack(Items.REDSTONE));
        unit.run(w);
        int extra = unit.accelerate(w, 1023);
        h.assertTrue(extra == 66 && unit.energy.getAmount() == 3300 && unit.getItem(EngineeringForge.output(0)).getCount() == 1,
                "One real tick and 66 extra ticks at +50 percent, got " + extra);
        h.assertTrue(unit.bonus(now + 2) == 0 && unit.accelerate(w, 15) == 0, "No artificial laser warmup");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void growOnceAndRespectObstruction(GameTestHelper h) {
        var w = h.getLevel();
        var c = clock(h, SUPRAQUANTUM, 0);
        var crop = c.getBlockPos().north();
        w.setBlockAndUpdate(crop.below(), Blocks.SOUL_SAND.defaultBlockState());
        w.setBlockAndUpdate(crop, Blocks.NETHER_WART.defaultBlockState());
        var cane = c.getBlockPos().east();
        w.setBlockAndUpdate(cane.below(), Blocks.SAND.defaultBlockState());
        w.setBlockAndUpdate(cane.east().below(), Blocks.WATER.defaultBlockState());
        w.setBlockAndUpdate(cane, Blocks.SUGAR_CANE.defaultBlockState());
        w.setBlockAndUpdate(cane.above(), Blocks.STONE.defaultBlockState());
        c.tick(w);
        h.assertTrue(w.getBlockState(crop).getValue(net.minecraft.world.level.block.NetherWartBlock.AGE) == 3
                && w.getBlockState(cane.above()).is(Blocks.STONE) && c.paid == 15, "One ripe crop, no blocked growth charge");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void zoneFiltersAndBounds(GameTestHelper h) {
        var world = h.getLevel();
        var c = clock(h, QUANTUM_DIGITAL, 0);
        var pos = c.getBlockPos();
        var actor = TestPlayers.survivor(h);
        actor.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        c.owner = actor.getUUID();
        var menu = new OverclockMenu(8, actor.getInventory(), pos, c);
        var target = machine(h, pos.east(2), Station.SMELTER, 0);
        var ignored = machine(h, pos.west(2), Station.CHAMBER, 0);
        target.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        target.tick(world, target.getBlockState());
        h.assertTrue(!menu.clickMenuButton(actor, START) && !c.zone.running && !menu.edit(actor, RADIUS, "19")
                && !menu.edit(actor, RULE, "bad filter"), "Stopped, empty whitelist, server radius ceiling");
        h.assertTrue(!menu.edit(actor, RULE, "#") && !menu.edit(actor, RULE, "@") && !menu.edit(actor, RULE, "@bad:mod")
                && !menu.edit(actor, RULE, "#" + "w".repeat(99)), "Reject invalid or oversized canonical filter IDs");
        h.assertTrue(menu.edit(actor, RADIUS, "2") && menu.edit(actor, RULE, "jugcraft:energized_smelter")
                && !menu.edit(actor, RULE, "jugcraft:energized_smelter") && menu.clickMenuButton(actor, START)
                && !menu.edit(actor, RADIUS, "3"), "Only stopped edits, no duplicate rule");
        c.tick(world);
        menu.broadcastChanges();
        h.assertTrue(menu.targets() == 1 && menu.groups() == 1 && menu.count(0) == 1 && menu.rate(0) == 100
                && c.paid == 15 && menu.rule().equals("jugcraft:energized_smelter"), "Only matching target accelerated " + c.status);
        menu.clickMenuButton(actor, START);
        menu.clickMenuButton(actor, MODE);
        menu.clickMenuButton(actor, LINK);
        h.assertTrue(menu.blacklist() && menu.channel() == 0 && menu.edit(actor, RULE, "@jugcraft")
                && menu.edit(actor, RULE, "#minecraft:crops"), "Mod and tag entries");
        h.assertTrue(!menu.edit(actor, BOTTOM, "2147483647") && !menu.edit(actor, TOP, "-2147483648"), "Reject bad heights");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void zoneColumnsDoNotCrossTheCeiling(GameTestHelper h) {
        var w = h.getLevel();
        var c = clock(h, QUANTUM_DIGITAL, 0);
        c.zone.running = c.zone.blacklist = true;
        c.zone.radius = 2;
        c.zone.high = 1;
        c.zone.low = 0;
        var cane = c.getBlockPos().east(2);
        w.setBlockAndUpdate(cane.below(), Blocks.SAND.defaultBlockState());
        w.setBlockAndUpdate(cane.east().below(), Blocks.WATER.defaultBlockState());
        w.setBlockAndUpdate(cane, Blocks.SUGAR_CANE.defaultBlockState());
        c.tick(w);
        h.assertTrue(w.getBlockState(cane.above()).is(Blocks.SUGAR_CANE) && w.isEmptyBlock(cane.above(2))
                && c.paid == 15, "Only grow within the selected Y bounds");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void twentyThousandPaidTicks(GameTestHelper h) {
        var w = h.getLevel();
        var factories = new WorkshopEntity[20];
        for (int i = 0; i < factories.length; i++) {
            var pos = h.absolutePos(CENTER).offset(i % 5 - 2, 0, i / 5 - 2);
            var target = factories[i] = machine(h, pos, Station.SMELTER, 4);
            target.setItem(target.workshop.energySlot(), new ItemStack(Juganism.energyUpgrade, 8));
            for (int lane = 0; lane < 9; lane++)
                target.setItem(target.inputSlot(lane), new ItemStack(Items.RAW_IRON, 64));
            target.tick(w, target.getBlockState());
        }
        long started = System.nanoTime();
        int remaining = 20_000;
        for (var target : factories)
            remaining -= target.accelerate(w, Math.min(remaining, 1023));
        long micros = (System.nanoTime() - started) / 1000;
        System.out.println("Overclock sample of 20000 extra smelting ticks across 20 nine-lane factories took " + micros + " us");
        h.assertTrue(remaining == 0, "Use full budget");
        for (int i = 0; i < factories.length; i++) {
            var unit = factories[i];
            int ticks = 1 + Math.min(1023, 20_000 - i * 1023);
            int expected = ticks / 200;
            h.assertTrue(unit.energy().getAmount() == 180_000 - ticks * 5 * 9, "Exact per-lane energy");
            for (int lane = 0; lane < 9; lane++)
                h.assertTrue(unit.getItem(unit.outputSlot(lane)).getCount() == expected
                        && unit.getItem(unit.inputSlot(lane)).getCount() == 64 - expected
                        && unit.progress(lane) == ticks % 200, "Exact per-lane result " + i + " got "
                        + unit.getItem(unit.outputSlot(lane)) + " and " + unit.progress(lane));
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paidChemicalBatchesAndResidues(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        var water = FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
        long mb = FluidNetworks.DROPLETS_PER_MB;
        world.setBlockAndUpdate(at, Juganism.separator.defaultBlockState().setValue(facing, Direction.SOUTH));
        var split = (SeparatorEntity)world.getBlockEntity(at);
        world.setBlockAndUpdate(at.east(2), Juganism.chemicalInfuser.defaultBlockState().setValue(facing, Direction.SOUTH));
        var mix = (GasProcessEntity)world.getBlockEntity(at.east(2));
        world.setBlockAndUpdate(at.west(2), Juganism.washer.defaultBlockState().setValue(facing, Direction.SOUTH));
        var wash = (SlurryEntity)world.getBlockEntity(at.west(2));
        var dirty = FluidVariant.of(PetroFluids.GASES.get("dirty_iron_slurry").fluid());
        try (var tx = Transaction.openOuter()) {
            split.port(Direction.UP).insert(water, 235 * mb + 3, tx);
            mix.port(Direction.EAST).insert(FluidVariant.of(PetroFluids.SULFUR_DIOXIDE.fluid()), 34 * mb, tx);
            mix.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.OXYGEN.fluid()), 19 * mb, tx);
            wash.port(Direction.WEST).insert(dirty, 200 * mb + 5, tx);
            wash.port(Direction.NORTH).insert(water, 509 * mb, tx);
            tx.commit();
        }
        split.energy().setAmount(160_000);
        split.setItem(0, new ItemStack(Juganism.speedUpgrade, 3));
        split.tick(world, split.getBlockState());
        h.assertTrue(split.accelerate(world, 1023) == 14 && split.energy().getAmount() == 113_200
                && split.port(Direction.UP).getAmount() == mb + 3 && split.port(Direction.EAST).getAmount() == 117 * mb,
                "117 cycles take 15 ticks, leave the partial feed in place");
        mix.energy().setAmount(8000);
        mix.setItem(0, new ItemStack(Juganism.speedUpgrade, 3));
        mix.tick(world, mix.getBlockState());
        h.assertTrue(mix.accelerate(world, 1023) == 2 && mix.energy().getAmount() == 4600
                && mix.port(Direction.UP).getAmount() == 34 * mb && mix.port(Direction.WEST).getAmount() == 2 * mb,
                "17 reactions take 3 ticks including a short final batch");
        wash.energy().setAmount(40_000);
        wash.setItem(0, new ItemStack(Juganism.speedUpgrade, 2));
        wash.tick(world, wash.getBlockState());
        h.assertTrue(wash.accelerate(world, 1023) == 25 && wash.energy().getAmount() == 19_800
                && wash.port(Direction.UP).getAmount() == 4 * mb && wash.port(Direction.WEST).getAmount() == 99 * mb + 5,
                "Wash 101 mB in 26 ticks, keep both partial inputs");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paidFoodAndHeat(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        world.setBlockAndUpdate(pos, Juganism.liquifier.defaultBlockState());
        var unit = (LiquifierEntity)world.getBlockEntity(pos);
        unit.setItem(2, new ItemStack(Items.MUSHROOM_STEW));
        unit.energy().setAmount(40_000);
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.accelerate(world, 1023) == 99 && unit.energy().getAmount() == 20_000
                && unit.getItem(2).isEmpty() && unit.getItem(3).is(Items.BOWL), "Return the bowl once");
        var heat = machine(h, pos.east(2), Station.HEAT, 0);
        heat.energy().setAmount(0);
        heat.setItem(0, new ItemStack(Items.COAL, 2));
        heat.tick(world, heat.getBlockState());
        h.assertTrue(heat.accelerate(world, 1023) == 159 && heat.energy().getAmount() == 32_000
                && heat.getItem(0).isEmpty(), "No extra passive power or free fuel");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void growthRollDoesNotStack(GameTestHelper h) {
        var w = h.getLevel();
        var a = clock(h, BASIC, 0);
        var b = clock(h, BASIC, 2);
        var pos = a.getBlockPos().east();
        w.setBlockAndUpdate(pos.below(), Blocks.SOUL_SAND.defaultBlockState());
        w.setBlockAndUpdate(pos, Blocks.NETHER_WART.defaultBlockState());
        a.tick(w);
        b.tick(w);
        h.assertTrue(a.growing && b.faces[Direction.WEST.ordinal()] == Reason.SERVED && b.paid == 0,
                "One plant roll per tick, including a miss");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void upgradeReturnsTheBattery(GameTestHelper h) {
        if (!io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var u = item("ultimate_circuit");
        var p = item("polonium_pellet");
        var a = item("atomic_alloy");
        var t = item("teleportation_core");
        var cube = item("ultimate_energy_cube");
        Chargeable.charge(cube, 37000);
        var clock = craft(h, u, p, u, t, cube, t, u, a, u);
        h.assertTrue(clock.is(BASIC.block().asItem()) && clock.getOrDefault(JugcraftTools.ENERGY, 0L) == 37000, "Basic keeps JE");
        var battery = item("energy_tablet");
        Chargeable.charge(battery, 189);
        clock.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(battery)));
        var input = CraftingInput.of(3,3,List.of(a,item("antimatter_pellet"),a,u,clock,u,a,t,a));
        var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).orElseThrow().value();
        var result = recipe.assemble(input);
        h.assertTrue(result.is(ADVANCED.block().asItem()) && result.getOrDefault(JugcraftTools.ENERGY, 0L) == 37000
                && !result.has(DataComponents.CONTAINER) && Chargeable.energy(recipe.getRemainingItems(input).get(4)) == 189,
                "The battery returns to the donor square, exactly once");
        h.succeed();
    }
}
