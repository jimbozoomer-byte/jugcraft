package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFissionGameTests.gas;
import static io.github.jimbozoomer.jugcraft.juganism.FusionPlant.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class JuganismFusionGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos CENTER = new BlockPos(5, 4, 5);
    private static final String[] FACE = {"..#..", ".#o#.", "#ooo#", ".#o#.", "..#.."};
    record Rig(FusionPlant main, FusionPlant inlet, FusionPlant outlet, FusionPlant matrix, WorkshopLaser.Cell light) {}

    static Rig place(ServerLevel world, BlockPos c) {
        for (var pos : BlockPos.betweenClosed(c.offset(-2,-2,-2), c.offset(2,2,2)))
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            char part = FACE[i].charAt(j);
            if (part == '.') continue;
            var state = (part == '#' ? fusionFrame : reactorGlass).defaultBlockState();
            int a = i - 2, b = j - 2;
            for (int s : new int[]{-2, 2}) {
                world.setBlockAndUpdate(c.offset(a, b, s), state);
                world.setBlockAndUpdate(c.offset(a, s, b), state);
                world.setBlockAndUpdate(c.offset(s, a, b), state);
            }
        }
        var in = c.offset(-1, 0, 2);
        var out = c.offset(1, 0, 2);
        var top = c.above(2);
        var focus = c.east(2);
        world.setBlockAndUpdate(top, fusionController.defaultBlockState());
        world.setBlockAndUpdate(in, fusionPort.defaultBlockState());
        world.setBlockAndUpdate(out, fusionPort.defaultBlockState().setValue(LIT, true));
        world.setBlockAndUpdate(focus, focusMatrix.defaultBlockState());
        world.setBlockAndUpdate(c.west(2), fusionLogic.defaultBlockState());
        world.setBlockAndUpdate(c.east(3), Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(c.east(4), laser.defaultBlockState().setValue(FACING, Direction.WEST));
        return new Rig((FusionPlant)world.getBlockEntity(top), (FusionPlant)world.getBlockEntity(in),
                (FusionPlant)world.getBlockEntity(out), (FusionPlant)world.getBlockEntity(focus),
                (WorkshopLaser.Cell)world.getBlockEntity(c.east(4)));
    }

    static long supply(Rig rig, FluidVariant fluid, int mb) {
        try (var tx = Transaction.openOuter()) {
            long n = rig.inlet.pipes.insert(fluid, mb * (long)MB, tx);
            tx.commit();
            return n;
        }
    }
    static boolean available() {
        return JugcraftConfig.isFeatureEnabled("uranium") && JugcraftConfig.isFeatureEnabled("lithium");
    }

    private static Rig ready(GameTestHelper h) {
        var world = h.getLevel();
        var rig = place(world, h.absolutePos(CENTER));
        var starter = new ItemStack(hohlraum, 2);
        var player = TestPlayers.survivor(h);
        rig.main.fit(player, starter);
        rig.inlet.fit(player, starter);
        h.assertTrue(starter.getCount() == 1 && rig.main.fitted(), "Only one starter fits");
        rig.light.energy.setAmount(START);
        for (int i = 0; i < START / WorkshopLaser.RATE; i++) rig.light.send(world);
        h.assertTrue(rig.main.charge() == START && rig.light.energy.getAmount() == 0, "Remote start charge");
        rig.main.toggle();
        return rig;
    }

    @GameTest(structure = ROOM)
    public void shellAndConnections(GameTestHelper h) {
        var world = h.getLevel();
        var c = h.absolutePos(CENTER);
        var rig = place(world, c);
        if (!available()) {
            h.assertTrue(rig.inlet.resolve() == null && supply(rig, gas("fusion_fuel"), 50) == 0, "Optional fuel disabled");
            h.succeed();
            return;
        }
        h.assertTrue(rig.outlet.resolve() == rig.main && rig.inlet.resolve() == rig.main
                && rig.matrix.resolve() == rig.main, "All faces agree");
        h.assertTrue(rig.matrix.focus(Direction.NORTH) == null && rig.matrix.focus(Direction.EAST) != null,
                "Only the outside face accepts the laser");
        h.assertTrue(supply(rig, gas("polonium"), 10) == 0, "Reject foreign fuel");
        var stale = rig.inlet.pipes;
        world.removeBlock(c.above(2).east(2), false);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(stale.insert(gas("fusion_fuel"), MB, tx) == 0 && !rig.outlet.power.supportsExtraction(),
                    "Broken frame invalidates cached transfers");
        }
        world.setBlockAndUpdate(c.above(2).east(2), fusionFrame.defaultBlockState());
        world.setBlockAndUpdate(c, Blocks.STONE.defaultBlockState());
        h.assertTrue(rig.main.resolve() == null, "Require clear interior");
        world.removeBlock(c, false);
        FusionPlant.invalidate(world);
        h.assertTrue(rig.inlet.resolve() == rig.main, "Repair without replacing any stored balances");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void controlledGeneration(GameTestHelper h) {
        if (!available()) { h.succeed(); return; }
        var world = h.getLevel();
        var c = h.absolutePos(CENTER);
        var rig = ready(h);
        var plant = rig.main;
        plant.tick(world);
        h.assertTrue(plant.status() == Status.FUEL && plant.charge() == START && plant.fitted(), "Wait before ignition");
        h.assertTrue(supply(rig, gas("fusion_fuel"), 1010) == 1_000 * MB
                && supply(rig, FluidVariant.of(Fluids.WATER), 1_234) == 1_234 * MB, "Fuel and water through the port");
        world.setBlockAndUpdate(c.west(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        plant.tick(world);
        h.assertTrue(plant.status() == Status.STOP && plant.amount(MIX) == 1000, "Adapter pause");
        world.removeBlock(c.west(3), false);
        plant.tick(world);
        h.assertTrue(plant.primed() && !plant.fitted() && plant.charge() == 0 && plant.stored() == 2 * YIELD
                && plant.amount(MIX) == 998 && plant.amount(WATER) == 234 && plant.amount(STEAM) == 1_000, "Start exactly once");
        h.assertTrue(rig.matrix.focus(Direction.EAST) == null, "No idle laser drain");
        var storage = rig.outlet.power;
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(storage.extract(YIELD, tx) == YIELD, "Can take JE");
        }
        h.assertTrue(plant.stored() == 2 * YIELD, "Return aborted transfer");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.outlet.pipes.extract(FluidVariant.of(PetroFluids.STEAM.fluid()), 500 * MB, tx) == 500 * MB
                    && storage.extract(YIELD, tx) == YIELD, "Take JE and steam");
            tx.commit();
        }
        rig.outlet.switchMode(world);
        plant.tick(world);
        h.assertTrue(plant.status() == Status.PORT && !storage.supportsExtraction() && plant.amount(STEAM) == 500
                && plant.stored() == YIELD && plant.amount(MIX) == 998, "Recheck outlet direction");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullOutputSavesLastPair(GameTestHelper h) {
        if (!available()) { h.succeed(); return; }
        var world = h.getLevel();
        var rig = ready(h);
        var plant = rig.main;
        h.assertTrue(supply(rig, gas("deuterium"), 1000) == 1000 * MB
                && supply(rig, gas("tritium"), 999) == 999 * MB, "Accept both feeds separately");
        plant.adjust(48);
        for (int i = 0; i < 22; i++) plant.tick(world);
        h.assertTrue(plant.amount(DEUTERIUM) == 1 && plant.amount(TRITIUM) == 0
                && plant.stored() == CAPACITY - 2 * YIELD, "Spend pairs only");
        supply(rig, gas("fusion_fuel"), 10);
        plant.tick(world);
        plant.tick(world);
        h.assertTrue(plant.status() == Status.BUFFER && plant.stored() == CAPACITY && plant.amount(MIX) == 8,
                "Stop with unused feed and a full JE store");
        var reg = world.registryAccess();
        var saved = plant.saveWithoutMetadata(reg);
        plant.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(plant.stored() == CAPACITY && plant.rate() == 98 && plant.enabled() && plant.primed()
                && plant.amount(MIX) == 8 && plant.amount(DEUTERIUM) == 1, "Restore controls, fuel and energy");
        var at = plant.getBlockPos();
        var state = plant.getBlockState();
        var drops = Block.getDrops(state, world, at, plant, TestPlayers.mock(h), new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().has(fusionContents)
                && drops.getFirst().getMaxStackSize() == 1, "Single filled controller drop");
        world.removeBlock(at, false);
        h.assertTrue(rig.outlet.power.getAmount() == 0, "Old handles cannot claim the dropped contents");
        world.setBlockAndUpdate(at, state);
        var restored = (FusionPlant)world.getBlockEntity(at);
        restored.applyComponentsFromItemStack(drops.getFirst());
        h.assertTrue(!restored.enabled() && restored.primed() && restored.stored() == CAPACITY
                && restored.amount(MIX) == 8 && rig.outlet.resolve() == restored, "Replace safely in paused state");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void craftShellAndVerifyFuelJobs(GameTestHelper h) {
        if (!available()) { h.succeed(); return; }
        var alloy = item("atomic_alloy");
        var pellet = item("polonium_pellet");
        var frame = craft(h, alloy, pellet, alloy, pellet, item("steel_casing"), pellet, alloy, pellet, alloy);
        h.assertTrue(frame.is(fusionFrame.asItem()) && frame.getCount() == 4, "Four frames");
        var c = item("ultimate_circuit");
        var tank = item("basic_chemical_tank");
        h.assertTrue(craft(h, c, new ItemStack(Items.GLASS_PANE), c, frame, tank, frame, frame, frame, frame)
                .is(fusionController.asItem()), "Controller recipe");
        var e = ItemStack.EMPTY;
        h.assertTrue(craft(h, e, frame, e, frame, c, frame, e, frame, e).getCount() == 2, "Two ports");
        var iron = item("enriched_iron");
        var lead = item("lead_ingot");
        var glass = craft(h, iron, lead, iron, lead, new ItemStack(Items.GLASS), lead, iron, lead, iron);
        h.assertTrue(glass.is(reactorGlass.asItem()) && glass.getCount() == 4, "Reactor glass");
        h.assertTrue(craft(h, e, glass, e, glass, new ItemStack(Items.REDSTONE_BLOCK), glass, e, glass, e)
                .is(focusMatrix.asItem()), "Focus panels");
        var dust = new ItemStack(Items.REDSTONE);
        h.assertTrue(craft(h, e, dust, e, dust, frame, dust, e, dust, e).is(fusionLogic.asItem()), "Logic adapter");
        var d = gas("deuterium");
        var t = gas("tritium");
        var dt = gas("fusion_fuel");
        h.assertTrue(GasRecipes.forMachine(GasProcessBlock.Kind.ACTIVATING).stream().anyMatch(job ->
                job.left().fluid().equals(gas("lithium_vapor")) && job.product().fluid().equals(t)), "Sunlit vapor");
        h.assertTrue(GasRecipes.forMachine(GasProcessBlock.Kind.INFUSING).stream().anyMatch(job ->
                job.matches(d, t) && job.product().fluid().equals(dt) && job.product().amount() == 2 * MB), "D-T job");
        for (String id : new String[]{"tritium", "fusion_fuel"}) {
            var condensed = FluidVariant.of(PetroFluids.FLUIDS.get("liquid_" + id).source());
            var vapor = gas(id);
            // The left port always holds vapor. Verify both directions on the live machine.
            var world = h.getLevel();
            var pos = h.absolutePos(CENTER);
            world.setBlockAndUpdate(pos, rotary.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
            var machine = (GasProcessEntity)world.getBlockEntity(pos);
            var left = machine.port(Direction.WEST);
            var right = machine.port(Direction.EAST);
            machine.reverse();
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(left.insert(vapor, MB, tx) == MB, "Insert " + id);
                tx.commit();
            }
            machine.energy().setAmount(100);
            machine.tick(world, machine.getBlockState());
            h.assertTrue(left.getAmount() == 0 && right.getResource().equals(condensed) && right.getAmount() == MB,
                    "Condense " + id);
            machine.reverse();
            machine.tick(world, machine.getBlockState());
            h.assertTrue(right.getAmount() == 0 && left.getResource().equals(vapor) && left.getAmount() == MB
                    && machine.energy().getAmount() == 0, "Vaporize " + id);
            world.removeBlock(pos, false);
        }
        h.succeed();
    }
}
