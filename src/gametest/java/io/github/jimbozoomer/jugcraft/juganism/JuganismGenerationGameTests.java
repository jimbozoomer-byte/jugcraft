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
import net.minecraft.network.chat.Component;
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


public final class JuganismGenerationGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);

    static LargeGeneratorEntity place(ServerLevel level, BlockPos pos, LargeGeneratorBlock machine, Direction facing) {
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        level.setBlockAndUpdate(pos, state);
        machine.setPlacedBy(level, pos, state, null, new ItemStack(machine));
        return (LargeGeneratorEntity)level.getBlockEntity(pos);
    }

    private static void run(LargeGeneratorEntity unit, int count) {
        for (int i = 0; i < count; i++) unit.tick((ServerLevel)unit.getLevel(), unit.getBlockState());
    }

    @GameTest(structure = ROOM)
    public void preserveChargeAndRejectNonemptyParts(GameTestHelper h) {
        var steel = item("steel_block");
        var element = item("superheating_element");
        var core = item("advanced_electrolysis_core");
        var r = item("robit");
        var chemical = item("ultimate_max_chemical_tank");
        var liquid = item("ultimate_fluid_tank");
        r.set(JugcraftTools.ENERGY, 1_990_000L);
        var heat = craft(h, steel, element, steel, liquid, r, liquid, steel, element, steel);
        h.assertTrue(heat.is(Juganism.largeHeat.asItem()) && heat.getOrDefault(JugcraftTools.ENERGY, 0L) == 1_990_000, "Charged heat grid");
        var motor = craft(h, chemical, core, chemical, steel, r, steel, chemical, core, chemical);
        h.assertTrue(motor.is(Juganism.largeGas.asItem()) && motor.getOrDefault(JugcraftTools.ENERGY, 0L) == 1_990_000, "Charged gas grid");
        chemical.set(JugcraftFluids.STORED_FLUID, new StoredFluid(gas("hydrogen"), 1));
        h.assertTrue(craft(h, chemical, core, chemical, steel, r, steel, chemical, core, chemical).isEmpty(), "Filled tank");
        r.set(DataComponents.CUSTOM_NAME, Component.literal("Skip"));
        h.assertTrue(craft(h, steel, element, steel, liquid, r, liquid, steel, element, steel).isEmpty(), "Named companion");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void gasStartsSmallAndPaysForEveryDroplet(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var unit = place(level, pos, Juganism.largeGas, Direction.NORTH);
        var feed = FluidStorage.SIDED.find(level, pos.south(), Direction.SOUTH);
        h.assertTrue(feed == unit.tank && insert(feed, LAVA, 1) == 0 && insert(feed, gas("hydrogen"), 2) == 2, "Gas feed");
        run(unit, 2);
        h.assertTrue(unit.energy.getAmount() == SeparatorEntity.POWER && unit.tank.amount == 0, "Hydrogen split has no gain");
        insert(feed, gas("ethylene"), 1);
        run(unit, 1);
        h.assertTrue(unit.generation == 705 && unit.tank.amount == 0 && unit.tank.credit == 27_495, "First burn slice");
        var registries = level.registryAccess();
        var save = unit.saveWithoutMetadata(registries);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
        insert(feed, gas("hydrogen"), 2);
        run(unit, 39);
        h.assertTrue(unit.energy.getAmount() == 28_600 && unit.tank.amount == 2 * MB, "Complete the previous fuel after reload");
        run(unit, 3);
        h.assertTrue(unit.energy.getAmount() == 29_000 && unit.tank.credit == 0 && unit.tank.amount == 0, "No repeat payment");
        try (var tx = Transaction.openOuter()) {
            feed.insert(gas("ethylene"), 180_000 * MB, tx);
        }
        h.assertTrue(unit.tank.amount == 0 && insert(feed, gas("ethylene"), 181_000) == 180_000, "Abort and refill");
        run(unit, 1);
        h.assertTrue(unit.generation == 705 * 256 * 64 && unit.generation + unit.tank.credit == 410 * 28_200,
                "Full tank speeds up without free energy");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void nearlyFullAndPackedMachineKeepRemainingFuel(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var unit = place(level, pos, Juganism.largeGas, Direction.NORTH);
        insert(unit.tank, gas("ethylene"), 40);
        unit.energy.setAmount(LargeGeneratorEntity.BUFFER - 1);
        run(unit, 2);
        h.assertTrue(unit.energy.getAmount() == LargeGeneratorEntity.BUFFER && unit.tank.amount == 39 * MB
                && unit.tank.credit == 28_199 && unit.generation == 0, "Stop at one JE");
        unit.setItem(0, item("basic_chemical_tank"));
        level.destroyBlock(pos.above().east().north(), true);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().map(ItemEntity::getItem).toList();
        h.assertTrue(drops.stream().filter(s -> s.is(Juganism.largeGas.asItem())).count() == 1
                && drops.stream().filter(s -> s.is(item("basic_chemical_tank").getItem())).count() == 1, "One machine and one loose tank");
        var packed = drops.stream().filter(s -> s.is(Juganism.largeGas.asItem())).findFirst().orElseThrow();
        var restored = place(level, pos, Juganism.largeGas, Direction.EAST);
        restored.applyComponentsFromItemStack(packed);
        h.assertTrue(restored.tank.amount == 39 * MB && restored.energy.getAmount() == LargeGeneratorEntity.BUFFER
                && restored.tank.credit == 28_199 && restored.isEmpty(), "Packed credit and gas survive once");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void heatUsesOnlyTouchingLavaAndHonoursRedstone(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var unit = place(level, pos, Juganism.largeHeat, Direction.SOUTH);
        level.setBlockAndUpdate(pos.west(2), Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(pos.east(2).south(2), Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(pos.above(3).north(), Blocks.LAVA.defaultBlockState());
        h.assertTrue(insert(unit.tank, gas("hydrogen"), 1) == 0 && insert(unit.tank, LAVA, 2) == 2, "Lava only");
        run(unit, 1);
        h.assertTrue(unit.passive == 700 && unit.generation == 900 && unit.tank.amount == 0, "Two touching faces and a short burn");
        unit.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        unit.setItem(1, new ItemStack(Items.COAL));
        run(unit, 1);
        h.assertTrue(unit.generation == 700 && unit.getItem(0).is(Items.LAVA_BUCKET) && unit.tank.amount == 0, "Blocked bucket");
        unit.setItem(1, ItemStack.EMPTY);
        level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        run(unit, 1);
        h.assertTrue(unit.generation == 0 && unit.getItem(0).is(Items.LAVA_BUCKET), "Redstone stops both sources");
        level.removeBlock(pos.below(), false);
        run(unit, 1);
        h.assertTrue(unit.tank.amount == 990 * MB && unit.getItem(1).is(Items.BUCKET) && unit.generation == 1_700,
                "Return one bucket");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void solidsAndPartialTanksAreConserved(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var unit = place(level, pos, Juganism.largeHeat, Direction.EAST);
        unit.setItem(0, new ItemStack(Items.COAL));
        run(unit, 9);
        h.assertTrue(unit.energy.getAmount() == 8_000 && unit.tank.amount == 0 && unit.tank.credit == 0, "Burn without creating liquid");
        insert(unit.tank, LAVA, 239_999);
        var full = item("ultimate_fluid_tank");
        full.set(JugcraftFluids.STORED_FLUID, new StoredFluid(LAVA, 1_000 * MB));
        unit.setItem(0, full);
        run(unit, 1);
        h.assertTrue(unit.getItem(0).isEmpty() && unit.getItem(1).get(JugcraftFluids.STORED_FLUID).amount() == 999 * MB
                && unit.tank.amount == 239_000 * MB && unit.generation == 100_000, "Take 1 mB and return the remainder");
        var user = TestPlayers.survivor(h);
        user.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        var m = new LargeGeneratorMenu(13, user.getInventory(), unit);
        h.assertTrue(m.amount() == 239_000 && m.stored() == 108_000 && m.generated() == 100_000, "Full-width menu counters");
        h.assertTrue(!m.quickMoveStack(user, 1).isEmpty() && unit.getItem(1).isEmpty(), "Collect returned tank");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void socketsTurnWithMachineAndDeliverPower(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var unit = place(level, pos, Juganism.largeHeat, front);
            var back = front.getOpposite();
            var port = pos.relative(back).above();
            h.assertTrue(FluidStorage.SIDED.find(level, port.above(), back) == unit.tank
                    && FluidStorage.SIDED.find(level, port, back) == null
                    && FluidStorage.SIDED.find(level, pos, Direction.DOWN) == null
                    && FluidStorage.SIDED.find(level, pos, Direction.UP) == null
                    && EnergyStorage.SIDED.find(level, port, back) == unit.energy
                    && EnergyStorage.SIDED.find(level, port, Direction.UP) == null, "Heat rear sockets " + front);
            var target = port.relative(back);
            h.assertTrue(io.github.jimbozoomer.jugcraft.energy.CableBlock.connectsTo(level, target, front, level.getBlockState(port))
                    && !io.github.jimbozoomer.jugcraft.energy.CableBlock.connectsTo(level, target.above(), front,
                    level.getBlockState(port.above())), "Cables only attach to the green heat outlet");
            level.setBlockAndUpdate(target, Juganism.CUBES.getFirst().defaultBlockState().setValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, back));
            unit.energy.setAmount(500);
            run(unit, 1);
            h.assertTrue(unit.sent == 500 && unit.energy.getAmount() == 0, "Connected receiver");
            level.destroyBlock(pos, false);
            level.destroyBlock(target, false);
            unit = place(level, pos, Juganism.largeGas, front);
            h.assertTrue(FluidStorage.SIDED.find(level, pos.relative(front), front) == null
                    && FluidStorage.SIDED.find(level, pos.above().relative(front.getClockWise()), front.getClockWise()) == unit.tank
                    && EnergyStorage.SIDED.find(level, pos.above(2), Direction.UP) == unit.energy, "Gas ports " + front);
            unit.setItem(2, item("energy_tablet"));
            unit.energy.setAmount(7);
            run(unit, 1);
            h.assertTrue(unit.getItem(2).getOrDefault(JugcraftTools.ENERGY, 0L) == 7 && unit.energy.getAmount() == 0, "Tablet dock");
            level.destroyBlock(pos, false);
        }
        h.succeed();
    }
}
