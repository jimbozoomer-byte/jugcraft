package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

public final class JuganismQuantumGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = QuantumStore.MB;

    public static void saveChannel(ServerLevel level) {
        var owner = level.getServer().getPlayerList().getPlayers().getFirst();
        var source = place(level, new BlockPos(6, 80, 9), owner);
        source.tune(11);
        fill(source, true);
        source.configure(Line.ITEMS, Direction.DOWN.ordinal() + 1);
        source.configure(Line.CHEMICAL, QuantumEntity.CLOSED);
        var gate = JuganismTeleporterGameTests.build(level, new BlockPos(7, 80, 5), Direction.EAST, owner);
        gate.tune(12);
        gate.energy().setAmount(345_678);
    }

    public static void resumeChannel(ServerLevel level) {
        var owner = level.getServer().getPlayerList().getPlayers().getFirst();
        var source = (QuantumEntity)level.getBlockEntity(new BlockPos(6, 80, 9));
        if (source == null || source.frequency() != 11 || source.outlet(Line.ITEMS) != Direction.DOWN
                || source.mode(Line.CHEMICAL) != QuantumEntity.CLOSED || source.link() == null)
            throw new AssertionError("Frequency, output and closed mode must survive");
        var link = source.link();
        if (!link.key.owner().equals(owner.getUUID()) || link.power.getAmount() != 123_456_789
                || link.items.amount != 37 || link.liquid.amount != 2000 * MB
                || link.gas.amount != 1000 * MB || link.temperature() != 600 || !link.outputs.contains(source))
            throw new AssertionError("Reload all five buffers and reconnect the sender");
        var gate = (TeleporterEntity)level.getBlockEntity(new BlockPos(7, 80, 5));
        if (gate == null || gate.frame() != Direction.Axis.X || gate.frequency() != 12
                || gate.energy().getAmount() != 345_678 || !gate.assign(owner))
            throw new AssertionError("Gate owner, frame, charge and frequency must survive");
    }

    static QuantumEntity place(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        level.setBlockAndUpdate(pos, Juganism.entangloporter.defaultBlockState());
        var port = (QuantumEntity)level.getBlockEntity(pos);
        if (!port.assign(owner)) throw new AssertionError("Cannot claim Entangloporter");
        return port;
    }

    static void fill(QuantumEntity port, boolean commit) {
        var level = port.getLevel();
        var pos = port.getBlockPos();
        var power = EnergyStorage.SIDED.find(level, pos, Direction.NORTH);
        var input = ItemStorage.SIDED.find(level, pos, Direction.EAST);
        var fluids = FluidStorage.SIDED.find(level, pos, Direction.WEST);
        try (var tx = Transaction.openOuter()) {
            if (power.insert(123_456_789, tx) != 123_456_789 || power.extract(1, tx) != 0)
                throw new AssertionError("Input power");
            if (input.insert(ItemVariant.of(Items.EMERALD), 37, tx) != 37
                    || input.insert(ItemVariant.of(Items.APPLE), 1, tx) != 0) throw new AssertionError("Input items");
            if (fluids.insert(FluidVariant.of(Fluids.WATER), 2000 * MB, tx) != 2000 * MB
                    || fluids.insert(FluidVariant.of(PetroFluids.STEAM.fluid()), 1000 * MB, tx) != 1000 * MB)
                throw new AssertionError("Independent tanks");
            if (commit) tx.commit();
        }
        if (commit && port.addHeat(30_000) != 30_000) throw new AssertionError("Heat input");
    }

    @GameTest(structure = ROOM)
    public void separateBuffersPersistAcrossRemoval(GameTestHelper h) {
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(3, 2, 3));
        var source = place(level, pos, owner);
        var link = source.link();
        fill(source, false);
        h.assertTrue(link.empty() && link.outputs.isEmpty(), "Aborted transfer, dormant receiver");
        fill(source, true);
        var old = source.inventory(Direction.EAST);
        level.removeBlock(pos, false);
        var other = place(level, pos.east(4), owner);
        h.assertTrue(!old.supportsInsertion() && other.link() == link, "Replace a device without discarding its frequency");
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var tag = QuantumStore.CODEC.encodeStart(ops, QuantumStore.get(level)).getOrThrow();
        var copy = QuantumStore.CODEC.parse(ops, tag).getOrThrow().link(link.key);
        h.assertTrue(copy.power.getAmount() == 123_456_789 && copy.items.amount == 37
                && copy.items.variant.getItem() == Items.EMERALD && copy.temperature() == 600, "Energy, items and heat");
        h.assertTrue(copy.liquid.amount == 2000 * MB && copy.liquid.variant.getFluid() == Fluids.WATER
                && copy.gas.amount == 1000 * MB && copy.gas.variant.getFluid() == PetroFluids.STEAM.fluid(), "Both tanks");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void activeOutputsShareOneInventory(GameTestHelper h) {
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(7, 2, 5));
        var source = place(level, pos.west(4), owner);
        var outlet = place(level, pos, owner);
        level.setBlockAndUpdate(pos.east(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.north(), Juganism.FLUID_TANKS.getFirst().defaultBlockState());
        level.setBlockAndUpdate(pos.south(), Juganism.CHEMICAL_TANKS.getFirst().defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Juganism.CUBES.getFirst().defaultBlockState());
        outlet.configure(Line.ITEMS, 1 + Direction.EAST.ordinal());
        outlet.configure(Line.ENERGY, 1 + Direction.UP.ordinal());
        outlet.configure(Line.LIQUID, 1 + Direction.NORTH.ordinal());
        outlet.configure(Line.CHEMICAL, 1 + Direction.SOUTH.ordinal());
        h.assertTrue(outlet.inventory(Direction.WEST) == null && outlet.inventory(Direction.EAST).supportsExtraction()
                && !outlet.inventory(Direction.EAST).supportsInsertion(), "Only the configured face can extract");
        fill(source, true);
        h.runAfterDelay(8, () -> {
            var link = source.link();
            var chest = (Container)level.getBlockEntity(pos.east());
            var cube = (EnergyCubeEntity)level.getBlockEntity(pos.above());
            var water = (TankEntity)level.getBlockEntity(pos.north());
            var steam = (TankEntity)level.getBlockEntity(pos.south());
            h.assertTrue(chest.getItem(0).is(Items.EMERALD) && chest.getItem(0).getCount() == 37
                    && link.items.amount == 0, "Insertion wakes a sleeping endpoint");
            h.assertTrue(cube.energy().getAmount() > 0 && cube.energy().getAmount() + link.power.getAmount() == 123_456_789, "JE conserved");
            h.assertTrue(water.storage.amount == 2000 * MB && steam.storage.amount == 1000 * MB
                    && link.liquid.amount == 0 && link.gas.amount == 0, "Distinct tank outputs");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void heatRespectsDirectionAndInsulation(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(2, 1, 2));
        var valve = JuganismSteamGameTests.boiler(world, base);
        h.assertTrue(valve.formed(), "Boiler assembled");
        JuganismSteamGameTests.supply(valve, 2000);
        var master = valve.boiler();
        var port = place(world, valve.getBlockPos().south(2), player);
        var inlet = place(world, base.east(6), player);
        world.setBlockAndUpdate(port.getBlockPos().north(), Juganism.CONDUCTORS.getFirst().defaultBlockState());
        var heater = inlet.getBlockPos().east();
        var routes = new HeatConductor.Network().routes(world, heater);
        h.assertTrue(routes.size() == 1 && routes.getFirst().resolve(world) == inlet, "Heater recognizes quantum input");
        inlet.addHeat(30_000);
        port.configure(Line.HEAT, 1 + Direction.SOUTH.ordinal());
        port.pulse(world);
        h.assertTrue(master.temperature() == 300 && port.temperature() == 600, "Wrong side stays isolated");
        port.configure(Line.HEAT, 1 + Direction.NORTH.ordinal());
        port.pulse(world);
        h.assertTrue(master.temperature() > 300 && port.temperature() < 600 && port.addHeat(10) == 0,
                "Heat reached the boiler through a conductor");
        world.removeBlock(port.getBlockPos().north(), false);
        double after = port.temperature();
        port.pulse(world);
        h.assertTrue(port.temperature() == after, "Breaking the route stops transfer");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void privateChannelGuardsOldHandles(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var visitor = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(4, 2, 3));
        var port = place(level, pos, player);
        var neighbor = place(level, pos.east(), visitor);
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        var menu = new QuantumMenu(42, player.getInventory(), port);
        var power = port.energy(Direction.NORTH);
        var liquid = port.fluids(Direction.SOUTH);
        fill(port, true);
        h.assertTrue(neighbor.link().empty() && !port.assign(visitor) && !menu.clickMenuButton(visitor, 1), "Private owner");
        h.assertTrue(menu.clickMenuButton(player, 0) && menu.frequency() == 15 && menu.amount(Line.ENERGY) == 0, "Fresh channel");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(power.insert(1, tx) == 0 && liquid.insert(FluidVariant.of(Fluids.WATER), MB, tx) == 0,
                    "Stale sided handles refuse inserts");
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, 1) && menu.amount(Line.ENERGY) == 123_456_789
                && menu.amount(Line.CHEMICAL) == 1000 && menu.amount(Line.HEAT) == 600, "Return to original channel");
        h.assertTrue(!menu.clickMenuButton(player, 12) && menu.clickMenuButton(player, 2)
                && port.energy(Direction.NORTH) == null && power.getAmount() == 0, "Closed side is unavailable");
        h.succeed();
    }
}
