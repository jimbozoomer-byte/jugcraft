package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.juganism.TransmissionEntity.Change;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismTransmissionGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;

    static TransmissionEntity place(ServerLevel world, BlockPos pos, ServerPlayer owner) {
        var block = Juganism.transmissionStation;
        var state = block.defaultBlockState();
        world.setBlockAndUpdate(pos, state);
        block.setPlacedBy(world, pos, state, owner, new ItemStack(block));
        var node = (TransmissionEntity)world.getBlockEntity(pos);
        if (!node.assign(owner)) throw new AssertionError("Station ownership");
        return node;
    }

    static void supply(ServerLevel world, TransmissionEntity node, boolean commit) {
        var pos = node.getBlockPos();
        var input = EnergyStorage.SIDED.find(world, pos, Direction.EAST);
        var load = ItemStorage.SIDED.find(world, pos, Direction.NORTH);
        var wet = FluidStorage.SIDED.find(world, pos, Direction.WEST);
        try (var tx = Transaction.openOuter()) {
            if (input.insert(399_999_999, tx) != 399_999_999 || input.extract(100, tx) != 0)
                throw new AssertionError("Energy in only");
            if (load.insert(ItemVariant.of(Items.EMERALD), 41, tx) != 41 || load.insert(ItemVariant.of(Items.APPLE), 2, tx) != 0)
                throw new AssertionError("Single load slot");
            if (wet.insert(FluidVariant.of(Fluids.WATER), 12000 * MB, tx) != 10000 * MB
                    || wet.insert(FluidVariant.of(PetroFluids.GASES.get("nuclear_waste").fluid()), 1, tx) != 0
                    || wet.insert(FluidVariant.of(PetroFluids.STEAM.fluid()), 12500 * MB, tx) != 10000 * MB)
                throw new AssertionError("Two independent tanks and no waste");
            if (commit) tx.commit();
        }
        if (commit && node.addHeat(50000) != 50000) throw new AssertionError("Load heat");
    }

    @GameTest(structure = ROOM)
    public void transmitterGridAndConnector(GameTestHelper h) {
        var s = item("hdpe_sheet");
        var p = item("plutonium_pellet");
        var robot = item("robit");
        Chargeable.setEnergy(robot, 76543);
        var stack = craft(h, s,item("supercharged_coil"),s, s,robot,s, p,item("quantum_entangloporter"),p);
        if (JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(stack.is(Juganism.transmissionStation.asItem()) && Chargeable.energy(stack) == 76543,
                    "Transmitter inherits the Robit's charge");
        } else {
            h.assertTrue(stack.isEmpty(), "Plutonium recipe is absent without uranium");
        }
        var e = ItemStack.EMPTY;
        var tool = craft(h, new ItemStack(Items.IRON_INGOT),item("teleportation_core"),e, e,item("osmium_ingot"),e, e,item("steel_ingot"),e);
        h.assertTrue(tool.is(Juganism.connector), "Connector grid");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fiveLinesConserveAndShareOneRateEach(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        var node = place(world, pos, owner);
        var port = JuganismQuantumGameTests.place(world, pos.east(2), owner);
        var destination = port.link();
        supply(world, node, false);
        for (var line : Line.values()) {
            h.assertTrue(node.amount(line) == 0, "Rollback " + line);
            var change = node.toggle(owner, line, port.getBlockPos(), Direction.NORTH);
            h.assertTrue(change == Change.LINKED, "Valid input " + line + " " + change);
            h.assertTrue(node.route(line).rate == 0, "Rates start disabled");
        }
        supply(world, node, true);
        node.setRate(Line.ENERGY, 123456);
        node.setRate(Line.ITEMS, 7);
        node.setRate(Line.LIQUID, 350);
        node.setRate(Line.CHEMICAL, 170);
        node.setRate(Line.HEAT, 100);
        node.pulse(world);
        node.pulse(world);
        h.assertTrue(destination.power.getAmount() == 123456 && node.energy.getAmount() == 399876543, "Exact JE");
        h.assertTrue(destination.items.amount == 7 && node.getItem(1).getCount() == 34, "Item count " + destination.items.amount);
        h.assertTrue(destination.liquid.amount == 350 * MB && node.amount(Line.LIQUID) == 9650, "Water budget");
        h.assertTrue(destination.gas.amount == 170 * MB && node.amount(Line.CHEMICAL) == 9830, "Gas budget");
        h.assertTrue(destination.heat() == 100 && node.amount(Line.HEAT) == 49900, "Heat budget");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void ownerConfigAndLinkRoundTrip(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var visitor = TestPlayers.survivor(h);
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        visitor.snapTo(owner.position());
        var node = place(world, pos, owner);
        var target = pos.west(2);
        world.setBlockAndUpdate(target, Blocks.BARREL.defaultBlockState());
        var menu = new TransmissionMenu(2, owner.getInventory(), node);
        h.assertTrue(!menu.clickMenuButton(visitor, 1) && !menu.clickMenuButton(owner, -1)
                && !menu.clickMenuButton(owner, Integer.MAX_VALUE) && !menu.clickMenuButton(owner, 11), "Invalid requests");
        h.assertTrue(node.toggle(visitor, Line.ITEMS, target, Direction.UP) == Change.DENIED
                && node.toggle(owner, Line.ITEMS, pos, Direction.UP) == Change.SELF
                && node.toggle(owner, Line.ENERGY, target, Direction.UP) == Change.NO_PORT, "Owner, self, wrong input");
        h.assertTrue(node.toggle(owner, Line.ITEMS, target, Direction.UP) == Change.LINKED, "Barrel link");
        h.assertTrue(menu.clickMenuButton(owner, Line.ITEMS.ordinal())
                && !menu.clickMenuButton(owner, TransmissionMenu.rateCommand(Line.ITEMS, 65))
                && !menu.clickMenuButton(owner, TransmissionMenu.rateCommand(Line.ENERGY, 1))
                && menu.clickMenuButton(owner, TransmissionMenu.rateCommand(Line.ITEMS, 13)), "Only a legal rate for this line");
        supply(world, node, true);
        var access = world.registryAccess();
        var saved = node.saveWithoutMetadata(access);
        node.setRate(Line.ITEMS, 0);
        node.toggle(owner, Line.ITEMS, target, Direction.UP);
        node.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, access, saved));
        menu.broadcastChanges();
        h.assertTrue(menu.rate() == 13 && menu.pos().equals(target) && menu.face() == Direction.UP
                && menu.online() && node.amount(Line.LIQUID) == 10000 && node.amount(Line.CHEMICAL) == 10000
                && menu.energy() == 399_999_999 && node.amount(Line.HEAT) == 50000, "Saved rates, links and contents");
        world.setBlockAndUpdate(target, Blocks.CHEST.defaultBlockState());
        node.pulse(world);
        menu.broadcastChanges();
        h.assertTrue(node.amount(Line.ITEMS) == 41 && !menu.online(), "Replacement inventory cannot inherit an old delivery");
        h.assertTrue(menu.clickMenuButton(owner, TransmissionMenu.REMOVE) && menu.count() == 0, "Remote unlink");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void mastDropsTanksAndSettingsOnce(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var node = place(world, pos, TestPlayers.survivor(h));
        supply(world, node, true);
        node.setRate(Line.ENERGY, 9_999_999);
        world.destroyBlock(pos.above(), true);
        var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().map(ItemEntity::getItem).toList();
        var stations = drops.stream().filter(stack -> stack.is(Juganism.transmissionStation.asItem())).toList();
        h.assertTrue(stations.size() == 1 && drops.stream().filter(s -> s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum() == 41,
                "Single station, cargo detached");
        var packed = stations.getFirst();
        h.assertTrue(Chargeable.energy(packed) == 399_999_999 && packed.get(JugcraftFluids.STORED_FLUID).amount() == 10000 * MB
                && packed.get(Juganism.transmissionGas).amount() == 10000 * MB && packed.get(Juganism.transmissionHeat) == 50000
                && packed.get(Juganism.transmissionRates).getFirst() == 9_999_999, "Retain both tanks, heat, energy and rate");
        h.succeed();
    }

    private static void click(ServerPlayer player, BlockPos pos) {
        ConnectorItem.connect(player, player.level(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false));
    }

    @GameTest(structure = ROOM)
    public void bindByAntennaAndRepeatToDisconnect(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        var node = place(world, pos, owner);
        var item = new ItemStack(Juganism.connector);
        owner.setItemInHand(InteractionHand.MAIN_HAND, item);
        var target = pos.east(2);
        world.setBlockAndUpdate(target, Blocks.BARREL.defaultBlockState());
        click(owner, pos.above(2));
        Juganism.connector.use(world, owner, InteractionHand.MAIN_HAND);
        h.assertTrue(ConnectorItem.mode(item) == Line.ITEMS && item.get(Juganism.connectorSource).pos().equals(pos), "Select mast and switch modes");
        click(owner, target);
        h.assertTrue(node.route(Line.ITEMS).links.size() == 1, "Add the target");
        click(owner, target);
        h.assertTrue(node.route(Line.ITEMS).links.isEmpty(), "Disconnect the same face");
        for (int i = 0; i < 4; i++) Juganism.connector.use(world, owner, InteractionHand.MAIN_HAND);
        h.assertTrue(ConnectorItem.mode(item) == Line.ENERGY, "Cycle five modes");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void skipFullReceiverAndRetainRemainder(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var node = place(world, pos, owner);
        var first = JuganismQuantumGameTests.place(world, pos.west(2), owner);
        var second = JuganismQuantumGameTests.place(world, pos.east(2), owner);
        second.tune(2);
        first.link().power.setAmount(first.link().power.getCapacity());
        second.link().power.setAmount(second.link().power.getCapacity() - 13);
        for (var port : new QuantumEntity[]{first, second})
            h.assertTrue(node.toggle(owner, Line.ENERGY, port.getBlockPos(), Direction.NORTH) == Change.LINKED, "Add energy target");
        node.setRate(Line.ENERGY, 26);
        node.energy.setAmount(70);
        node.pulse(world);
        h.assertTrue(node.energy.getAmount() == 57 && node.route(Line.ENERGY).sent == 13, "Only accepted JE is debited");
        h.succeed();
    }
}
