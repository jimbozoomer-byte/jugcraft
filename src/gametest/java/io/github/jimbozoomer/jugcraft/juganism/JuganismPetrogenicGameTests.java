package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

public final class JuganismPetrogenicGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static PetrogenicEntity place(GameTestHelper h, boolean plant) {
        return place(h, plant, Direction.NORTH);
    }
    private static PetrogenicEntity place(GameTestHelper h, boolean plant, Direction facing) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var machine = plant ? Juganism.synthesisPlant : Juganism.rockSynthesizer;
        var state = machine.defaultBlockState().setValue(HORIZONTAL_FACING, facing);
        world.setBlockAndUpdate(pos, state);
        machine.setPlacedBy(world, pos, state, null, new ItemStack(machine));
        return (PetrogenicEntity)world.getBlockEntity(pos);
    }
    private static void run(GameTestHelper h, PetrogenicEntity unit, int ticks) {
        for (int i = 0; i < ticks; i++) unit.run(h.getLevel());
    }
    private static void fill(GameTestHelper h, PetrogenicEntity unit, int water, int lava) {
        long mb = FluidNetworks.DROPLETS_PER_MB;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(unit.inlet(WATER).insert(FluidVariant.of(Fluids.WATER), water * mb, tx) == water * mb, "Fill water");
            h.assertTrue(unit.inlet(LAVA).insert(FluidVariant.of(Fluids.LAVA), lava * mb, tx) == lava * mb, "Fill lava");
            tx.commit();
        }
    }
    private static void reload(GameTestHelper h, PetrogenicEntity unit) {
        var reg = h.getLevel().registryAccess();
        var saved = unit.saveWithoutMetadata(reg);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
    }

    @GameTest(structure = ROOM)
    public void stoneCraftsAndLoadedTank(GameTestHelper h) {
        var t = item("basic_fluid_tank");
        var c = item("advanced_circuit");
        var a = item("infused_alloy");
        var s = item("steel_casing");
        var p = item("juganism_electric_pump");
        var small = craft(h, t,c,t, a,s,a, c,p,c);
        h.assertTrue(small.is(Juganism.rockSynthesizer.asItem()), "Pump and basic tanks");
        var tank = item("ultimate_fluid_tank");
        var u = item("ultimate_circuit");
        var atomic = item("atomic_alloy");
        h.assertTrue(craft(h, small,u,small, tank,atomic,tank, small,u,small).is(Juganism.synthesisPlant.asItem()), "Scale up");
        var unit = place(h, false);
        fill(h, unit, 1, 2);
        var packed = Block.getDrops(unit.getBlockState(), h.getLevel(), unit.getBlockPos(), unit,
                TestPlayers.survivor(h), ItemStack.EMPTY).getFirst();
        h.assertTrue(craft(h, small,u,small, tank,atomic,tank, small,u,packed).isEmpty(), "Reject loaded machines");
        var steel = item("steel_ingot");
        var elite = item("elite_circuit");
        var alloy = item("reinforced_alloy");
        h.assertTrue(craft(h, steel,elite,steel, alloy,item("rotary_condensentrator"),alloy, steel,elite,steel)
                .is(Juganism.hydroCondenser), "Water module");
        if (JugcraftConfig.isFeatureEnabled("uranium")) {
            var po = item("polonium_pellet");
            var blank = ItemStack.EMPTY;
            var stabilizer = craft(h, blank,po,blank, atomic,item("teleportation_core"),atomic, blank,po,blank);
            var heater = item("superheating_element");
            h.assertTrue(stabilizer.is(Juganism.sourceStabilizer)
                    && craft(h, u,po,u, heater,stabilizer,heater, atomic,blank,atomic).is(Juganism.magmaSynthesizer),
                    "Stabilizer and lava module");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void everyRockConservesResourcesAcrossReload(GameTestHelper h) {
        var unit = place(h, false);
        var all = PetrogenicRecipes.ALL;
        h.assertTrue(all.size() == 13, "Thirteen supplied choices");
        for (int i = 0; i < all.size(); i++) {
            var row = all.get(i);
            unit.select(0, i);
            unit.energy.setAmount(row.power() * row.ticks() - 1);
            fill(h, unit, row.water(), row.lava());
            run(h, unit, 3);
            reload(h, unit);
            run(h, unit, row.ticks());
            h.assertTrue(unit.count() == 0 && unit.energy.getAmount() == 0, "Missing last JE for " + row.item());
            unit.energy.setAmount(1);
            run(h, unit, 1);
            h.assertTrue(unit.count() == 1 && unit.getItem(FIRST).is(row.item()) && unit.energy.getAmount() == 0
                    && unit.tank(0) == 0 && unit.tank(1) == 0, "Exactly one " + row.item());
            unit.setItem(FIRST, ItemStack.EMPTY);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void partialDeliveryAndOutputBlockage(GameTestHelper h) {
        var unit = place(h, false);
        unit.select(0, 0);
        unit.energy.setAmount(30_000);
        fill(h, unit, 5, 500);
        run(h, unit, 1);
        h.assertTrue(unit.energy.getAmount() == 29_980 && unit.tank(1) == 495 && unit.progress(0) > 0, "One fifth speed");
        run(h, unit, 50);
        h.assertTrue(unit.energy.getAmount() == 29_980 && unit.tank(1) == 495, "No water means no cost");
        unit.setItem(FIRST, new ItemStack(Items.STONE));
        fill(h, unit, 495, 0);
        run(h, unit, 30);
        h.assertTrue(unit.energy.getAmount() == 29_980 && unit.status(0) == PetrogenicEntity.FULL, "Foreign output");
        unit.setItem(FIRST, ItemStack.EMPTY);
        run(h, unit, 20);
        h.assertTrue(unit.count() == 2 && unit.energy.getAmount() == 28_000 && unit.tank(0) + unit.tank(1) == 0, "Resume");
        unit.setItem(FIRST, new ItemStack(Items.COBBLESTONE, 64));
        unit.setItem(WATER, new ItemStack(Items.WATER_BUCKET));
        unit.setItem(LAVA, new ItemStack(Items.LAVA_BUCKET));
        run(h, unit, 1);
        h.assertTrue(unit.tank(0) == 1000 && unit.tank(1) == 1000 && unit.getItem(WATER).is(Items.BUCKET)
                && unit.getItem(LAVA).is(Items.BUCKET) && unit.progress(0) == 0, "Buckets refill behind blocked output");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void speedThirstAndPlantYield(GameTestHelper h) {
        var unit = place(h, false);
        unit.setItem(SPEED, new ItemStack(Juganism.speedUpgrade, 8));
        unit.select(0, 0);
        unit.energy.setAmount(10_000);
        fill(h, unit, 2500, 2500);
        run(h, unit, 1);
        h.assertTrue(unit.count() == 1 && unit.tank(0) + unit.tank(1) + unit.energy.getAmount() == 0,
                "Maximum speed small machine needs 2500 of each");
        h.getLevel().removeBlock(unit.getBlockPos(), false);
        unit = place(h, true);
        unit.setItem(SPEED, new ItemStack(Juganism.speedUpgrade, 8));
        unit.setItem(ECONOMY, new ItemStack(Juganism.energyUpgrade, 8));
        unit.select(-1, 0);
        unit.energy.setAmount(12_800);
        fill(h, unit, 4_000, 4_000);
        run(h, unit, 1);
        h.assertTrue(unit.count() == 16 && unit.tank(0) + unit.tank(1) + unit.energy.getAmount() == 0,
                "Eight lines complete two blocks apiece with unchanged fluid bill");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void allFourFacingsAndSocketIsolation(GameTestHelper h) {
        var world = h.getLevel();
        var water = FluidVariant.of(Fluids.WATER);
        var lava = FluidVariant.of(Fluids.LAVA);
        for (var facing : Direction.Plane.HORIZONTAL) {
            var unit = place(h, true, facing);
            var center = unit.getBlockPos();
            var rear = facing.getOpposite();
            var left = facing.getClockWise();
            var right = left.getOpposite();
            int powerPorts = 0, fluidPorts = 0;
            for (int part = 0; part < Plant.SHELL.shape().size(); part++) {
                var at = Plant.SHELL.shape().partPos(center, facing, part);
                h.assertTrue(master(world.getBlockState(at), world, at) == unit, "Access part " + part);
                for (var side : Direction.values()) {
                    var energy = EnergyStorage.SIDED.find(world, at, side);
                    if (energy != null) {
                        powerPorts++;
                        h.assertTrue(at.equals(center.relative(rear)) && side == rear && energy == unit.energy, "Rear JE only");
                    }
                    var liquid = FluidStorage.SIDED.find(world, at, side);
                    if (liquid == null) continue;
                    fluidPorts++;
                    boolean blue = at.equals(center.relative(rear).relative(left));
                    h.assertTrue(side == rear && (blue || at.equals(center.relative(rear).relative(right))), "Rear tanks only");
                    long mb = FluidNetworks.DROPLETS_PER_MB;
                    try (var tx = Transaction.openOuter()) {
                        h.assertTrue(liquid.insert(blue ? lava : water, mb, tx) == 0
                                && liquid.insert(blue ? water : lava, mb + 1, tx) == mb, "Dedicated liquid " + facing);
                    }
                }
            }
            h.assertTrue(powerPorts == 1 && fluidPorts == 2 && unit.tank(0) + unit.tank(1) == 0, "Socket count and rollback");
            unit.setItem(FIRST, new ItemStack(Items.STONE, 4));
            for (var side : new Direction[]{left,right}) {
                var pos = center.relative(facing).relative(side);
                var output = ItemStorage.SIDED.find(world, pos, side);
                var wrong = ItemStorage.SIDED.find(world, pos, side.getOpposite());
                try (var tx = Transaction.openOuter()) {
                    var item = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.STONE);
                    h.assertTrue(output != null && output.extract(item, 1, tx) == 1
                            && (wrong == null || wrong.extract(item, 1, tx) == 0), "Outside corner only " + facing);
                }
            }
            world.removeBlock(center, false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void suppliesPowerAndStoppedPlant(GameTestHelper h) {
        var unit = place(h, true);
        unit.setItem(HYDRO, new ItemStack(Juganism.hydroCondenser, 4));
        unit.setItem(MAGMA, new ItemStack(Juganism.magmaSynthesizer, 4));
        unit.setItem(ECONOMY, new ItemStack(Juganism.energyUpgrade, 8));
        unit.setItem(WATER, new ItemStack(Items.WATER_BUCKET));
        unit.setItem(LAVA, new ItemStack(Items.LAVA_BUCKET));
        unit.energy.setAmount(4_020_000);
        run(h, unit, 1);
        h.assertTrue(unit.tank(0) == 4000 && unit.tank(1) == 4000 && unit.energy.getAmount() == 0, "Idle modules pay full price");
        h.assertTrue(unit.getItem(WATER).is(Items.WATER_BUCKET) && unit.getItem(LAVA).is(Items.LAVA_BUCKET), "Bays override buckets");
        fill(h, unit, 1_995_999, 1_995_998);
        unit.energy.setAmount(6000);
        run(h, unit, 2);
        h.assertTrue(unit.energy.getAmount() == 3995 && unit.tank(0) == 2_000_000 && unit.tank(1) == 2_000_000, "Only pay deficit");
        unit.select(-1, 0);
        unit.toggle();
        run(h, unit, 10);
        h.assertTrue(unit.energy.getAmount() == 3995 && unit.count() == 0, "High requires signal");
        h.getLevel().setBlockAndUpdate(unit.getBlockPos().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        run(h, unit, 5);
        h.assertTrue(unit.progress(0) > 0 && unit.count() == 0 && unit.energy.getAmount() < 100,
                "High starts the lines and wakes both module banks");
        unit.energy.setAmount(6_000_000);
        run(h, unit, 5);
        h.assertTrue(unit.count() == 8, "Power the eight lines and the deficit for both tanks");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void eightIndependentOrdersAndFullBuffer(GameTestHelper h) {
        var unit = place(h, true);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(unit.getBlockPos().north(3)));
        var menu = (PetrogenicMenu)unit.createMenu(1, player.getInventory());
        h.assertTrue(menu.clickMenuButton(player, PetrogenicMenu.command(-1, 4)), "All lines");
        for (int i = 0; i < 8; i++) {
            h.assertTrue(unit.target(i) == 4, "Shift selection");
            h.assertTrue(menu.clickMenuButton(player, PetrogenicMenu.command(i, i)), "Individual selection");
        }
        h.assertTrue(!menu.clickMenuButton(player, PetrogenicMenu.command(8, 4))
                && !menu.clickMenuButton(player, PetrogenicMenu.command(6, 13)), "Bad index and product refused");
        unit.energy.setAmount(16_000_000);
        fill(h, unit, 200_000, 200_000);
        run(h, unit, 5);
        reload(h, unit);
        h.assertTrue(unit.count() == 2 && unit.progress(3) > 0 && unit.target(7) == 7, "Different durations");
        int progress = unit.progress(3);
        menu.clickMenuButton(player, PetrogenicMenu.command(2, -1));
        h.assertTrue(unit.target(2) == -1 && unit.progress(2) == 0 && unit.progress(3) == progress, "Isolated reset");
        for (int i = FIRST; i < unit.getContainerSize(); i++) unit.setItem(i, new ItemStack(Items.TUFF, 64));
        long before = unit.energy.getAmount() + unit.tank(0) + unit.tank(1);
        run(h, unit, 50);
        h.assertTrue(unit.count() == 2304 && before == unit.energy.getAmount() + unit.tank(0) + unit.tank(1)
                && unit.progress(3) == progress, "No cost with full buffer");
        player.snapTo(Vec3.atBottomCenterOf(unit.getBlockPos().north(15)));
        h.assertTrue(!menu.clickMenuButton(player, PetrogenicMenu.command(2, 1)), "Reject stale menu");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void eitherCornerAndBlockedChest(GameTestHelper h) {
        var unit = place(h, true);
        var world = h.getLevel();
        var east = unit.getBlockPos().north().east(2);
        var west = unit.getBlockPos().north().west(2);
        world.setBlockAndUpdate(east, Blocks.BARREL.defaultBlockState());
        world.setBlockAndUpdate(west, Blocks.BARREL.defaultBlockState());
        var left = (net.minecraft.world.Container)world.getBlockEntity(east);
        var right = (net.minecraft.world.Container)world.getBlockEntity(west);
        for (int i = 0; i < 2; i++) {
            unit.setItem(FIRST, new ItemStack(Items.DIORITE, 3));
            run(h, unit, 1);
        }
        h.assertTrue(unit.count() == 0 && left.getItem(0).getCount() == 3 && right.getItem(0).getCount() == 3, "Alternate");
        for (int i = 0; i < left.getContainerSize(); i++) left.setItem(i, new ItemStack(Items.DIORITE, 64));
        unit.setItem(FIRST, new ItemStack(Items.DIORITE, 5));
        run(h, unit, 1);
        h.assertTrue(unit.count() == 0 && right.getItem(0).getCount() == 8, "Try second port when first is full");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void towerBreakReturnsOneCompleteController(GameTestHelper h) {
        var unit = place(h, true, Direction.WEST);
        var world = h.getLevel();
        var center = unit.getBlockPos();
        fill(h, unit, 50_000, 80_000);
        unit.energy.setAmount(60_000_000);
        unit.select(0, 3);
        unit.select(7, 4);
        unit.setItem(FIRST + 22, new ItemStack(Items.STONE, 18));
        unit.setItem(MUFFLER, new ItemStack(Juganism.mufflingUpgrade, 3));
        run(h, unit, 4);
        var water = unit.tank(WATER);
        var lava = unit.tank(LAVA);
        var charge = unit.energy.getAmount();
        var progress = unit.progress(0);
        world.destroyBlock(center.east().north().above(2), true);
        for (var at : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 2, 1)))
            h.assertTrue(!world.getBlockState(at).is(Juganism.synthesisPlant), "Leftover part at " + at);
        var drops = world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(center).inflate(3));
        h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(Juganism.synthesisPlant.asItem()),
                "Single packed controller from the water tower. Drops " + drops.size());
        var stack = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        var rebuilt = place(h, true, Direction.SOUTH);
        rebuilt.applyComponentsFromItemStack(stack);
        h.assertTrue(rebuilt.tank(WATER) == water && rebuilt.tank(LAVA) == lava && rebuilt.energy.getAmount() == charge
                && rebuilt.getItem(MUFFLER).getCount() == 3 && rebuilt.count() == 18 && rebuilt.progress(0) == progress
                && rebuilt.target(7) == 4, "All contents and unfinished work");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void sidePipesAndSleepingFrontOutput(GameTestHelper h) {
        var unit = place(h, false, Direction.EAST);
        var world = h.getLevel();
        var pos = unit.getBlockPos();
        for (var face : Direction.values()) {
            var fluid = FluidStorage.SIDED.find(world, pos, face);
            h.assertTrue((fluid != null) == (face == Direction.NORTH || face == Direction.SOUTH), "Fluid " + face);
            h.assertTrue(EnergyStorage.SIDED.find(world, pos, face) == unit.energy, "JE from any side");
        }
        unit.select(0, 0);
        unit.energy.setAmount(1_000);
        world.setBlockAndUpdate(pos.east(), Blocks.BARREL.defaultBlockState());
        try (var tx = Transaction.openOuter()) {
            var port = FluidStorage.SIDED.find(world, pos, Direction.NORTH);
            for (var fluid : new FluidVariant[]{FluidVariant.of(Fluids.WATER), FluidVariant.of(Fluids.LAVA)})
                h.assertTrue(port.insert(fluid, 250L * FluidNetworks.DROPLETS_PER_MB, tx) > 0, "Dual inlet");
            tx.commit();
        }
        h.succeedWhen(() -> {
            var barrel = (net.minecraft.world.Container)world.getBlockEntity(pos.east());
            h.assertTrue(barrel.getItem(0).is(Items.COBBLESTONE) && unit.count() == 0 && unit.energy.getAmount() == 0
                    && !unit.getBlockState().getValue(LIT), "Stop cleanly after one output");
        });
    }
}
