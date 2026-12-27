package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismChargerGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6,3,6);

    private static ChargerEntity place(GameTestHelper h, ServerPlayer player, int index, BlockPos pos) {
        var world = h.getLevel();
        var machine = Juganism.CHARGERS.get(index);
        world.setBlockAndUpdate(pos, machine.defaultBlockState());
        player.snapTo(Vec3.atBottomCenterOf(pos.east(2)));
        var node = (ChargerEntity)world.getBlockEntity(pos);
        h.assertTrue(node.assign(player), "Place the charger as the owner");
        return node;
    }

    @GameTest(structure = ROOM)
    public void allPlatesPayOnlyAcceptedEnergy(GameTestHelper h) {
        var world = h.getLevel();
        var user = TestPlayers.survivor(h);
        for (int tier = 0; tier < 4; tier++) {
            var pos = h.absolutePos(AT.east(tier));
            var plate = place(h, user, tier, pos);
            var cube = Juganism.CUBES.getLast();
            world.setBlockAndUpdate(pos.south(), cube.defaultBlockState().setValue(FACING, Direction.SOUTH));
            var store = ((EnergyCubeEntity)world.getBlockEntity(pos.south())).energy();
            h.assertTrue(plate.status(world) == ChargerEntity.Status.UNLINKED
                    && EnergyStorage.SIDED.find(world, pos, Direction.UP) == null, "No link or exposed plate port");
            plate.configure(tier, true, 0, Direction.SOUTH);
            var link = plate.link();
            link.power.setAmount(1_000_000);
            plate.pulse(world);
            long rate = Juganism.CUBES.get(tier).rate;
            h.assertTrue(store.getAmount() == rate && link.power.getAmount() == 1_000_000 - rate, "Tier " + tier);
            // The receiving tier has its own per-tick budget. Check a different nearly full cube.
            if (rate == cube.rate) {
                plate.pulse(world);
                h.assertTrue(store.getAmount() == rate && link.power.getAmount() == 1_000_000 - rate,
                        "A second push cannot exceed this tick's receiving limit");
                world.removeBlock(pos.south(), false);
                world.setBlockAndUpdate(pos.south(), cube.defaultBlockState().setValue(FACING, Direction.SOUTH));
                store = ((EnergyCubeEntity)world.getBlockEntity(pos.south())).energy();
            }
            store.setAmount(store.getCapacity() - 31);
            plate.pulse(world);
            h.assertTrue(store.getAmount() == store.getCapacity() && link.power.getAmount() == 999_969 - rate,
                    "Only 31 JE still fit");
            plate.pulse(world);
            h.assertTrue(link.power.getAmount() == 999_969 - rate, "No loss into a full cube");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sixWaySwitchAndOwnerOnlyControls(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var plate = place(h, player, 1, h.absolutePos(AT));
        var menu = (ChargerMenu)plate.createMenu(1, player.getInventory(), player);
        var guest = TestPlayers.survivor(h);
        guest.snapTo(player.position());
        h.assertTrue(!plate.assign(guest) && !menu.clickMenuButton(guest, 1) && !menu.clickMenuButton(player, 4)
                && !menu.clickMenuButton(player, 11), "Reject guests, wrong device and invalid button");
        menu.clickMenuButton(player, 0);
        h.assertTrue(plate.frequency() == 15, "Select last channel from empty");
        menu.clickMenuButton(player, 1);
        for (int i = 0; i < 6; i++) {
            menu.clickMenuButton(player, ChargerMenu.SIDE + i);
            h.assertTrue(plate.output() == ChargerMenu.SIDES[i] && menu.side() == i, "Rotated plate " + i);
        }
        menu.clickMenuButton(player, ChargerMenu.SIGNAL);
        h.assertTrue(plate.status(world) == ChargerEntity.Status.STOPPED, "Needs a high signal");
        world.setBlockAndUpdate(plate.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(plate.status(world) == ChargerEntity.Status.NO_TARGET, "Powered but facing air");
        menu.clickMenuButton(player, ChargerMenu.DISCONNECT);
        h.assertTrue(plate.frequency() == -1 && plate.link() == null, "Explicit disconnect");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void reserveAndModeSurvivePickupButLinkStaysPrivate(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var pad = place(h, player, 4, pos);
        var port = EnergyStorage.SIDED.find(world, pos, Direction.DOWN);
        h.assertTrue(port != null && pad.port(Direction.SOUTH) != null && pad.port(Direction.NORTH) == null
                && pad.port(Direction.EAST) == null && pad.port(Direction.UP) == null, "Rear and bottom only");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(port.insert(2_000_000_000L, tx) == QuantumCharger.RESERVE
                    && port.extract(5, tx) == 0, "One billion JE supply only");
            tx.commit();
        }
        var controls = (ChargerMenu)pad.createMenu(5, player.getInventory(), player);
        h.assertTrue(controls.clickMenuButton(player, ChargerMenu.MODE) && controls.wireless() && pad.wireless()
                && controls.clickMenuButton(player, 1) && controls.frequency() == 0 && controls.available() == 0,
                "Switch to wireless before tuning, leaving the local supply isolated");
        pad.configure(6, true, 2, Direction.SOUTH);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(pad.port(Direction.DOWN) == null && port.insert(1, tx) == 0 && !port.supportsInsertion(),
                    "Cached local connection also closes");
        }
        pad.link().power.setAmount(700);
        h.assertTrue(pad.dock(world, 1000) == 700 && pad.reserve.getAmount() == QuantumCharger.RESERVE, "Dock quantum only");
        var reg = world.registryAccess();
        var saved = pad.saveWithoutMetadata(reg);
        pad.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(pad.frequency() == 6 && pad.allows(player), "Save retains the owner and channel");
        var drop = Block.getDrops(pad.getBlockState(), world, pos, pad, player, ItemStack.EMPTY).getFirst();
        world.removeBlock(pos, false);
        var second = place(h, player, 4, pos);
        second.applyComponentsFromItemStack(drop);
        h.assertTrue(second.wireless() && second.control() == 2 && second.frequency() == -1
                && second.reserve.getAmount() == QuantumCharger.RESERVE && second.dock(world, 100) == 0, "Carry reserve only");
        second.configure(-1, false, 0, Direction.SOUTH);
        h.assertTrue(second.dock(world, 100) == 100 && second.reserve.getAmount() == 999_999_900, "Recover local reserve");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void padServesArmorThenHandsThenBagInOnePass(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pad = place(h, player, 4, h.absolutePos(AT));
        var table = item("energy_tablet");
        var inv = player.getInventory();
        player.setItemSlot(EquipmentSlot.HEAD, table.copy());
        player.setItemSlot(EquipmentSlot.FEET, table.copy());
        player.setItemSlot(EquipmentSlot.OFFHAND, table.copy());
        player.setItemSlot(EquipmentSlot.MAINHAND, table.copy());
        inv.setItem(8, table.copy());
        inv.setItem(10, table.copy());
        pad.reserve.setAmount(2_000_011);
        h.assertTrue(pad.charge(world, player, Long.MAX_VALUE) == 2_000_011
                && Chargeable.energy(player.getItemBySlot(EquipmentSlot.HEAD)) == 1_000_000
                && Chargeable.energy(player.getItemBySlot(EquipmentSlot.FEET)) == 1_000_000
                && Chargeable.energy(player.getOffhandItem()) == 11 && Chargeable.energy(player.getMainHandItem()) == 0,
                "Armor first, then offhand");
        pad.configure(0, true, 0, Direction.SOUTH);
        pad.link().power.setAmount(1_999_997);
        h.assertTrue(pad.charge(world, player, Long.MAX_VALUE) == 1_999_997 && Chargeable.energy(inv.getItem(8)) == 8
                && Chargeable.energy(inv.getItem(10)) == 0 && pad.link().power.getAmount() == 0,
                "One quantum debit, hands before other hotbar slots");
        pad.link().power.setAmount(4_000_000);
        h.assertTrue(pad.charge(world, player, Long.MAX_VALUE) == 1_999_992
                && Chargeable.energy(inv.getItem(10)) == 1_000_000, "Remaining loose inventory");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void twoPadsShareOnePlayerLimitAtAnEdge(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var guest = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var left = place(h, owner, 4, pos);
        var right = place(h, owner, 4, pos.east());
        left.reserve.setAmount(33_000_000);
        right.reserve.setAmount(500_000_000);
        guest.getInventory().setItem(3, new ItemStack(Juganism.CUBES.getLast()));
        guest.getInventory().setItem(4, new ItemStack(Juganism.CUBES.getLast()));
        guest.snapTo(Vec3.atBottomCenterOf(pos).add(.6, .0625, 0));
        QuantumCharger.chargeFeet(world, guest);
        h.assertTrue(Chargeable.energy(guest.getInventory().getItem(3)) == QuantumCharger.PLAYER_LIMIT
                && Chargeable.energy(guest.getInventory().getItem(4)) == 0
                && left.reserve.getAmount() == 0 && right.reserve.getAmount() == 277_000_000, "Shared cap and guest use");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void receiverCraftingRetainsPaidEnergyAndControl(GameTestHelper h) {
        var r = new ItemStack(Items.REDSTONE);
        var c = item("teleportation_core");
        var e = item("energy_tablet");
        var b = new ItemStack(Juganism.CUBES.getFirst());
        Chargeable.setEnergy(e, 450);
        Chargeable.setEnergy(b, 100);
        var first = craft(h, r,c,r, e,b,e, r,new ItemStack(Items.IRON_INGOT),r);
        h.assertTrue(first.is(Juganism.CHARGERS.getFirst().asItem()) && Chargeable.energy(first) == 1000, "Basic bill");
        first.set(Juganism.chargerMode, 2);
        var alloy = item("infused_alloy");
        var circuit = item("advanced_circuit");
        var second = craft(h, alloy,first,alloy, circuit,new ItemStack(Juganism.CUBES.get(1)),circuit,
                alloy,item("osmium_ingot"),alloy);
        h.assertTrue(second.is(Juganism.CHARGERS.get(1).asItem()) && Chargeable.energy(second) == 1000
                && second.getOrDefault(Juganism.chargerMode, 0) == 2, "Keep signal mode across tiers");
        h.succeed();
    }
}
