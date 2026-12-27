package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismWirelessGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);

    private static WirelessEntity place(GameTestHelper h, ServerPlayer owner) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var block = Juganism.wirelessCharger;
        var state = block.defaultBlockState();
        world.setBlockAndUpdate(pos, state);
        owner.snapTo(Vec3.atBottomCenterOf(pos.east(2)));
        block.setPlacedBy(world, pos, state, owner, new ItemStack(block));
        var node = (WirelessEntity)world.getBlockEntity(pos);
        h.assertTrue(node.stillValid(owner), "The placer owns the station");
        return node;
    }

    @GameTest(structure = ROOM)
    public void stationUsesTheEnergyFromBothParts(GameTestHelper h) {
        var s = item("hdpe_sheet");
        var t = item("teleportation_core");
        var c = item("ultimate_circuit");
        var r = item("robit");
        var e = item("ultimate_energy_cube");
        Chargeable.setEnergy(e, 39_999_890);
        Chargeable.setEnergy(r, 110);
        var full = craft(h, s,t,s, s,r,s, c,e,c);
        h.assertTrue(full.is(Juganism.wirelessCharger.asItem()) && Chargeable.energy(full) == 40_000_000,
                "Carry charge from Robit and cube");
        Chargeable.setEnergy(e, 39_999_891);
        h.assertTrue(craft(h, s,t,s, s,r,s, c,e,c).isEmpty(), "Do not silently destroy 1 JE");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void ownerAndControlsSurviveSavedData(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var other = TestPlayers.survivor(h);
        var node = place(h, owner);
        other.snapTo(owner.position());
        var menu = new WirelessMenu(1, owner.getInventory(), node);
        h.assertTrue(node.flags == 0 && !node.assign(other) && !node.stillValid(other)
                && !menu.clickMenuButton(other, 1) && !menu.clickMenuButton(owner, 3), "Private and initially off");
        for (int i = 0; i < 3; i++) h.assertTrue(menu.clickMenuButton(owner, i), "Enable charging group");
        node.energy.setAmount(37_654_321);
        node.setItem(1, item("energy_tablet"));
        var access = h.getLevel().registryAccess();
        var saved = node.saveWithoutMetadata(access);
        node.energy.setAmount(0);
        node.flags = 0;
        node.clearContent();
        node.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, access, saved));
        menu.broadcastChanges();
        h.assertTrue(node.stillValid(owner) && !node.stillValid(other) && node.flags == 7 && !node.getItem(1).isEmpty()
                && menu.stored() == 37_654_321 && menu.enabled(WirelessEntity.TRINKETS), "Restore owner, groups, JE and dock");
        owner.snapTo(owner.position().add(18, 0, 0));
        h.assertTrue(!menu.clickMenuButton(owner, 1), "Stale menu cannot change charging");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dockHonorsRateAndBreakReturnsExactlyOneStation(GameTestHelper h) {
        var world = h.getLevel();
        var node = place(h, TestPlayers.survivor(h));
        var pos = node.getBlockPos();
        var source = item("energy_tablet");
        Chargeable.setEnergy(source, 350_000);
        node.setItem(0, source);
        node.setItem(1, item("energy_tablet"));
        node.energy.setAmount(54321);
        node.toggle(WirelessEntity.INVENTORY);
        node.pulse(world);
        node.pulse(world);
        h.assertTrue(node.sent == 100_000 && node.energy.getAmount() == 54321 && Chargeable.energy(node.getItem(0)) == 250_000
                && Chargeable.energy(node.getItem(1)) == 100_000, "One charging budget per tick");
        h.assertTrue(EnergyStorage.SIDED.find(world, pos, Direction.EAST) == node.energy
                && world.getBlockEntity(pos.above()) == null && world.getBlockEntity(pos.above(2)) == null,
                "Connect to base only");
        world.destroyBlock(pos.above(2), true);
        var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().map(ItemEntity::getItem).toList();
        var stations = drops.stream().filter(s -> s.is(Juganism.wirelessCharger.asItem())).toList();
        h.assertTrue(world.isEmptyBlock(pos) && world.isEmptyBlock(pos.above()) && stations.size() == 1
                && Chargeable.energy(stations.getFirst()) == 54321
                && stations.getFirst().get(Juganism.chargerMode) == WirelessEntity.INVENTORY
                && drops.stream().mapToLong(Chargeable::energy).sum() == 404321, "One packed station and both dock items " + drops);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void redstoneStopsBothTransfers(GameTestHelper h) {
        var world = h.getLevel();
        var node = place(h, TestPlayers.survivor(h));
        world.setBlockAndUpdate(node.getBlockPos().west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var feed = item("energy_tablet");
        Chargeable.setEnergy(feed, 200_000);
        node.setItem(0, feed);
        node.setItem(1, item("energy_tablet"));
        node.energy.setAmount(270_000);
        node.pulse(world);
        h.assertTrue(node.status == WirelessEntity.Status.PAUSED && node.energy.getAmount() == 270_000
                && Chargeable.energy(feed) == 200_000 && Chargeable.energy(node.getItem(1)) == 0, "Signal pauses feed and dock");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void separateArmorHandsAndAccessories(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        owner.setItemSlot(EquipmentSlot.HEAD, item("energy_tablet"));
        owner.setItemSlot(EquipmentSlot.OFFHAND, item("energy_tablet"));
        owner.getInventory().setItem(9, item("energy_tablet"));
        h.assertTrue(ChargerEntity.chargePlayer(owner, 7000, false, false, true) == 0, "No spill into disabled groups");
        h.assertTrue(ChargerEntity.chargePlayer(owner, 200, true, false, false) == 200
                && Chargeable.energy(owner.getItemBySlot(EquipmentSlot.HEAD)) == 200, "Armor only");
        h.assertTrue(ChargerEntity.chargePlayer(owner, 1_000_001, false, true, false) == 1_000_001
                && Chargeable.energy(owner.getOffhandItem()) == 1_000_000
                && Chargeable.energy(owner.getInventory().getItem(9)) == 1, "Hands and inventory only");
        h.succeed();
    }
}
