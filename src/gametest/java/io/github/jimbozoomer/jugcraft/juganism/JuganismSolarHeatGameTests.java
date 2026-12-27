package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.gas;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;


public final class JuganismSolarHeatGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 1, 6);
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

    private static boolean enabled(GameTestHelper h) {
        if (SolarHeatEntity.enabled()) return true;
        h.succeed();
        return false;
    }

    private static SolarHeatEntity place(GameTestHelper h, Direction front) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var machine = Juganism.solarHeat;
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front);
        level.setBlockAndUpdate(pos, state);
        machine.setPlacedBy(level, pos, state, null, new ItemStack(machine));
        return (SolarHeatEntity)level.getBlockEntity(pos);
    }

    private static void run(SolarHeatEntity plant, int ticks) {
        for (int i = 0; i < ticks; i++) plant.tick((ServerLevel)plant.getLevel(), plant.getBlockState());
    }

    @GameTest(structure = ROOM)
    public void collectorUpgradePreinstallsExactlyFourMirrors(GameTestHelper h) {
        var r = item("reflector");
        var p = item("advanced_solar_generator");
        var heat = item("large_heat_generator");
        heat.set(JugcraftTools.ENERGY, 4_500_000L);
        var output = craft(h, r, p, r, p, heat, p, r, p, r);
        h.assertTrue(output.is(Juganism.solarHeat.asItem()) == SolarHeatEntity.enabled(), "Grid follows salt and silver");
        if (!enabled(h)) return;
        var collector = place(h, Direction.WEST);
        collector.applyComponentsFromItemStack(output);
        h.assertTrue(collector.energy.getAmount() == 4_500_000 && collector.getItem(4).isEmpty(), "Generator energy");
        for (int i = 0; i < 4; i++) h.assertTrue(collector.getItem(i).is(Juganism.reflector)
                && collector.getItem(i).getMaxDamage() == 250, "Mirror " + i);
        var worn = r.copy();
        worn.setDamageValue(2);
        h.assertTrue(craft(h, worn, p, r, p, heat, p, r, p, r).isEmpty(), "Do not silently repair a used panel");
        heat.set(JugcraftFluids.STORED_FLUID, new StoredFluid(FluidVariant.of(Fluids.LAVA), MB));
        h.assertTrue(craft(h, r, p, r, p, heat, p, r, p, r).isEmpty(), "Do not void fuel");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void energyAndCoolantFollowTheHousing(GameTestHelper h) {
        if (!enabled(h)) return;
        var world = h.getLevel();
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var unit = place(h, front);
            var base = unit.getBlockPos();
            var back = front.getOpposite();
            var rear = base.relative(back, 3);
            var left = rear.relative(front.getCounterClockWise());
            var right = rear.relative(front.getClockWise());
            for (var socket : new BlockPos[]{rear, rear.above(), base.relative(front, 3).relative(front.getClockWise()),
                    base.relative(front, 3).relative(front.getCounterClockWise())}) {
                var outward = socket.equals(rear) || socket.equals(rear.above()) ? back : front;
                h.assertTrue(EnergyStorage.SIDED.find(world, socket, outward) == unit.energy
                        && EnergyStorage.SIDED.find(world, socket, Direction.UP) == null
                        && Juganism.solarHeat.connectsEnergy(world.getBlockState(socket), outward), "JE " + front);
            }
            h.assertTrue(FluidStorage.SIDED.find(world, left, back) == unit.water
                    && FluidStorage.SIDED.find(world, right, back) == unit.water
                    && FluidStorage.SIDED.find(world, right.above(), back) == unit.cold
                    && FluidStorage.SIDED.find(world, left.above(), back) == unit.hot
                    && FluidStorage.SIDED.find(world, right.above(), Direction.DOWN) == null
                    && EnergyStorage.SIDED.find(world, left, back) == null, "Rear sockets " + front);
            h.assertTrue(insert(unit.cold, WATER, 5) == 0 && insert(unit.water, gas("sodium"), 5) == 0
                    && insert(unit.hot, gas("superheated_sodium"), 1) == 0, "Do not mix reservoirs");
            world.destroyBlock(rear.above(6), false);
            h.assertTrue(world.isEmptyBlock(base) && world.isEmptyBlock(right)
                    && insert(unit.cold, gas("sodium"), 1) == 0, "Retire cached ports");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void oneBatchConservesCoolantAndHeat(GameTestHelper h) {
        if (!enabled(h)) return;
        var plant = place(h, Direction.EAST);
        h.assertTrue(insert(plant.water, WATER, 99) == 99 && insert(plant.cold, gas("sodium"), 2000) == 2000, "Fill");
        plant.temperature = 100_000;
        run(plant, 1);
        h.assertTrue(plant.status == SolarHeatEntity.Status.ADD_WATER && plant.cold.millibuckets() == 2000
                && plant.energy.getAmount() == 0, "Short on water");
        insert(plant.water, WATER, 1);
        double afterLoss = plant.temperature - 2 * (plant.temperature - 300) / 10105;
        int expected = (int)(2000 * 5 * 100 * (5.0 / 3) * (afterLoss - 1400) / (242820 - 1400));
        run(plant, 1);
        h.assertTrue(plant.generation == expected && plant.converted == 2000 && plant.water.amount == 0
                && plant.cold.amount == 0 && plant.hot.amount == 2000 * MB
                && Math.abs(plant.temperature - (afterLoss - 1)) < .00001, "Heat and energy ledger");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(plant.hot.extract(gas("superheated_sodium"), MB, tx) == MB, "Hot outlet");
        }
        h.assertTrue(plant.hot.amount == 2000 * MB, "Cancelled transfer");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noConsumptionWhenBlocked(GameTestHelper h) {
        if (!enabled(h)) return;
        var plant = place(h, Direction.SOUTH);
        var level = h.getLevel();
        insert(plant.water, WATER, 500);
        insert(plant.cold, gas("sodium"), 1500);
        plant.temperature = 50_000;
        plant.energy.setAmount(SolarHeatEntity.BUFFER - 1);
        run(plant, 2);
        h.assertTrue(plant.status == SolarHeatEntity.Status.FULL && plant.generation == 0, "Insufficient capacity");
        plant.energy.setAmount(0);
        plant.hot.store(SolarHeatEntity.TANK * MB - MB + 1);
        run(plant, 2);
        h.assertTrue(plant.status == SolarHeatEntity.Status.DRAIN && plant.generation == 0, "Fractional hot capacity");
        plant.hot.store(0);
        level.setBlockAndUpdate(plant.getBlockPos().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        run(plant, 10);
        h.assertTrue(plant.status == SolarHeatEntity.Status.PAUSED && plant.cold.millibuckets() == 1500
                && plant.water.millibuckets() == 500, "Pause is lossless");
        level.removeBlock(plant.getBlockPos().below(), false);
        plant.hot.store((SolarHeatEntity.TANK - 40L) * MB);
        run(plant, 1);
        h.assertTrue(plant.converted == 40 && plant.cold.millibuckets() == 1460
                && plant.water.millibuckets() == 400 && plant.hot.millibuckets() == SolarHeatEntity.TANK, "Limited by outlet");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void damageAndOvernightStorage(GameTestHelper h) {
        if (!enabled(h)) return;
        var plant = place(h, Direction.NORTH);
        var mirror = item("reflector");
        mirror.setDamageValue(249);
        plant.setItem(0, mirror);
        plant.setItem(3, item("reflector"));
        plant.temperature = 260_000;
        run(plant, 6);
        var regs = h.getLevel().registryAccess();
        var saved = plant.saveWithoutMetadata(regs);
        plant.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        run(plant, 5);
        h.assertTrue(plant.getItem(0).isEmpty() && plant.getItem(3).getDamageValue() == 1
                && plant.panelMask() == 8, "Wear accumulated across reload");
        h.assertTrue(SolarHeatEntity.tilt(Direction.EAST, 0) == 30 && SolarHeatEntity.tilt(Direction.EAST, 12000) == -30
                && SolarHeatEntity.tilt(Direction.WEST, 0) == -30 && SolarHeatEntity.tilt(Direction.NORTH, 0) == 0,
                "Trough follows sunrise, orientation and sunset");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void brokenPanelDropsInventoryAndPacksTanksOnce(GameTestHelper h) {
        if (!enabled(h)) return;
        var level = h.getLevel();
        var unit = place(h, Direction.WEST);
        var pos = unit.getBlockPos();
        unit.setItem(2, item("reflector"));
        unit.setItem(4, item("energy_tablet"));
        unit.energy.setAmount(8_009_000);
        unit.temperature = 15_789;
        unit.cold.store(5401 * MB - 1);
        unit.hot.store(286 * MB);
        unit.water.store(15_000_000L * MB);
        level.destroyBlock(pos.west(3).above(5), true);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(7)).stream().map(ItemEntity::getItem).toList();
        var stacks = drops.stream().filter(s -> s.is(Juganism.solarHeat.asItem())).toList();
        h.assertTrue(stacks.size() == 1 && drops.stream().filter(s -> s.is(Juganism.reflector)).count() == 1
                && drops.stream().filter(s -> s.is(item("energy_tablet").getItem())).count() == 1, "Single controller and contents");
        var packed = stacks.getFirst();
        h.assertTrue(!packed.has(DataComponents.CONTAINER), "No duplicated panels");
        var restored = place(h, Direction.WEST);
        restored.applyComponentsFromItemStack(packed);
        h.assertTrue(restored.energy.getAmount() == 8_009_000 && restored.temperature == 15_789
                && restored.hot.amount == 286 * MB && restored.cold.amount == 5401 * MB - 1
                && restored.water.amount == 15_000_000L * MB && restored.isEmpty(), "Exact restoration");
        h.succeed();
    }
}
