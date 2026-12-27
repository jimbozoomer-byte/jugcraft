package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.RadioactiveEntity.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismRadioactiveGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(5,3,6);
    static FluidVariant gas(String name) { return FluidVariant.of(PetroFluids.GASES.get(name).fluid()); }

    static RadioactiveEntity place(ServerLevel world, ServerPlayer owner, BlockPos pos, boolean out) {
        world.setBlockAndUpdate(pos, Juganism.radioactivePort.defaultBlockState());
        var unit = (RadioactiveEntity)world.getBlockEntity(pos);
        if (!unit.assign(owner)) throw new AssertionError("Assign port");
        unit.configure(0, out, false, ALL);
        unit.energy.setAmount(100_000);
        return unit;
    }
    static long insert(RadioactiveEntity port, String name, long mb) {
        try (var tx = Transaction.openOuter()) {
            long n = port.port(Direction.UP).insert(gas(name), mb * MB, tx);
            tx.commit();
            return n;
        }
    }

    @GameTest(structure = ROOM)
    public void bothPelletJobsUseTheReactorOutlet(GameTestHelper h) {
        var world = h.getLevel();
        var enabled = JugcraftConfig.isFeatureEnabled("uranium");
        var pos = h.absolutePos(AT);
        var block = Juganism.reactionChamber;
        world.setBlockAndUpdate(pos, block.defaultBlockState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var cell = (SlurryEntity)world.getBlockEntity(pos);
        var feed = cell.port(Direction.WEST);
        var water = cell.port(Direction.NORTH);
        var waste = cell.port(Direction.EAST);
        var liquid = FluidVariant.of(Fluids.WATER);
        var spent = gas("spent_nuclear_waste");
        long bucket = 1000 * MB;
        for (var material : java.util.List.of("plutonium", "polonium")) {
            var dust = item("fluorite_dust");
            h.assertTrue(cell.canPlaceItemThroughFace(2, dust, Direction.UP) == enabled, "Gate the fluorite input");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(feed.insert(gas(material), bucket, tx) == (enabled ? bucket : 0), "Gate " + material);
                if (!enabled) continue;
                h.assertTrue(water.insert(liquid, bucket + 1, tx) == bucket + 1, "Water feed");
                tx.commit();
            }
            cell.setItem(2, dust);
            cell.setItem(3, item("hdpe_sheet"));
            cell.energy().setAmount(500);
            cell.tick(world, cell.getBlockState());
            h.assertTrue(cell.energy().getAmount() == 500 && feed.amount == bucket, "Blocked solid outlet");
            cell.removeItem(3, 1);
            for (int i = 0; i < 99; i++) cell.tick(world, cell.getBlockState());
            h.assertTrue(cell.getItem(3).isEmpty() && cell.energy().getAmount() == 5 && waste.amount == 0,
                    "99 paid ticks before " + material);
            var saved = cell.saveWithoutMetadata(world.registryAccess());
            cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved));
            cell.tick(world, cell.getBlockState());
            h.assertTrue(cell.getItem(2).isEmpty() && cell.getItem(3).getCount() == 1
                    && cell.getItem(3).is(item(material + "_pellet").getItem())
                    && cell.energy().getAmount() == 0 && feed.amount == 0 && water.amount == 1
                    && waste.amount == bucket && waste.variant.equals(spent), "Exact " + material + " products");
            cell.removeItem(3, 1);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(waste.extract(spent, bucket, tx) == bucket && water.extract(liquid, 1, tx) == 1,
                        "Drain the waste outlet and residual droplet");
                tx.commit();
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void productGateAndCraft(GameTestHelper h) {
        var p = item("plutonium_pellet");
        var q = item("polonium_pellet");
        var sheet = item("hdpe_sheet");
        var output = craft(h,p,sheet,p,q,new ItemStack(Juganism.entangloporter),q,p,sheet,p);
        h.assertTrue(output.is(Juganism.radioactivePort.asItem()) == JugcraftConfig.isFeatureEnabled("uranium"),
                "Follows the uranium feature switch");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void isolatedTypesAndBreakLock(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var unit = place(world, owner, pos, false);
        var input = FluidStorage.SIDED.find(world, pos, Direction.UP);
        h.assertTrue(input != null && !input.supportsExtraction(), "One-way input");
        var link = QuantumStore.get(world).link(new QuantumStore.Key(owner.getUUID(),0));
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(input.insert(gas("steam"), MB, tx) == 0
                    && input.insert(FluidVariant.of(Fluids.WATER), MB, tx) == 0, "Reject ordinary resources");
            for (String key : java.util.List.of("polonium","plutonium","nuclear_waste","spent_nuclear_waste")) {
                h.assertTrue(link.gas.insert(gas(key), MB, tx) == 0, "Common channel must not accept " + key);
                try (var child = tx.openNested()) {
                    h.assertTrue(input.insert(gas(key), 2 * CAPACITY, child) == CAPACITY, "Dedicated port accepts " + key);
                }
            }
        }
        h.assertTrue(unit.empty() && insert(unit, "nuclear_waste", 17) == 17 * MB
                && insert(unit, "spent_nuclear_waste", 1) == 0, "Rollback and reject mixed gas");
        h.assertTrue(!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, owner, pos, unit.getBlockState(), unit),
                "Nonempty tank locks player breaking");
        unit.configure(-1, true, false, 1 << Direction.SOUTH.ordinal());
        h.assertTrue(!input.supportsInsertion() && !input.supportsExtraction() && unit.port(Direction.UP) == null,
                "Revoked input handle");
        world.setBlockAndUpdate(pos.south(), Juganism.wasteBarrel.defaultBlockState());
        unit.pulse(world);
        var barrel = (WasteBarrel.Cell)world.getBlockEntity(pos.south());
        h.assertTrue(unit.empty() && barrel.storage.amount == 17 * MB
                && RadioactivePort.allowBreak(world,owner,pos,unit.getBlockState(),unit), "Drain locally without a network");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void noPowerAtEitherEndAndSignalPause(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var from = place(world, owner, pos, false);
        var to = place(world, owner, pos.east(3), true);
        insert(from, "nuclear_waste", 99);
        from.energy.setAmount(99);
        from.pulse(world);
        h.assertTrue(to.empty() && to.energy.getAmount() == 100000, "Sender short");
        from.energy.setAmount(5000);
        to.energy.setAmount(99);
        from.pulse(world);
        h.assertTrue(to.empty() && from.energy.getAmount() == 5000, "Receiver short");
        to.energy.setAmount(726);
        world.setBlockAndUpdate(to.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        from.pulse(world);
        h.assertTrue(to.empty(), "Receiver paused");
        world.removeBlock(to.getBlockPos().above(), false);
        world.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        from.pulse(world);
        h.assertTrue(to.empty(), "Sender paused");
        world.removeBlock(pos.above(), false);
        from.pulse(world);
        h.assertTrue(to.stock() == 7 * MB && from.stock() == 92 * MB && to.energy.getAmount() == 26
                && from.energy.getAmount() == 4300, "Exact payment at both ends");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sharedCapRoundRobinAndUnloading(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        var first = place(world, owner, pos, false);
        var second = place(world, owner, pos.east(2), false);
        var a = place(world, owner, pos.east(4), true);
        var b = place(world, owner, pos.south(2), true);
        insert(first, "polonium", 8);
        first.pulse(world);
        h.assertTrue(a.millibuckets() == 4 && b.millibuckets() == 4, "Share across two receivers");
        insert(second, "polonium", 50);
        second.pulse(world);
        h.assertTrue(a.stock() == RATE && b.stock() == RATE && second.stock() == 38 * MB, "Ten per receiver in one tick");
        b.leave();
        h.assertTrue(first.peers() == 1, "No unloaded receiver in the directory");
        world.removeBlock(a.getBlockPos(), false);
        h.assertTrue(second.peers() == 0 && b.stock() == RATE && b.energy.getAmount() == 99000, "Do not force a reload");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void personalPublicAndEnergyUpgradePersistence(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var guest = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        owner.snapTo(Vec3.atBottomCenterOf(pos.north()));
        var a = place(world, owner, pos, false);
        var b = place(world, guest, pos.east(3), true);
        var menu = (RadioactiveMenu)a.createMenu(5,owner.getInventory(),owner);
        h.assertTrue(!menu.clickMenuButton(guest, RadioactiveMenu.NETWORK) && a.peers() == 0, "Private links");
        insert(a, "plutonium", 100);
        a.pulse(world);
        h.assertTrue(b.empty(), "No cross-owner transfer");
        menu.clickMenuButton(owner, RadioactiveMenu.NETWORK);
        h.assertTrue(a.shared && a.frequency == -1 && !menu.clickMenuButton(owner,11), "Sharing requires reselecting");
        menu.clickMenuButton(owner, 0);
        b.configure(63, true, true, ALL);
        for (int i = 0; i < 8; i++) h.assertTrue(a.upgrade(owner,false), "Energy upgrade " + (i + 1));
        h.assertTrue(!a.upgrade(owner,false) && a.price() == 10 && a.energy.getCapacity() == 10_000_000, "Upgrade limit");
        a.energy.setAmount(10_000_000);
        h.assertTrue(!a.upgrade(owner,true), "Cannot void excess power");
        a.pulse(world);
        var registry = world.registryAccess();
        var saved = a.saveWithoutMetadata(registry);
        a.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registry, saved));
        h.assertTrue(a.shared && a.frequency == 63 && a.peers() == 1 && b.peers() == 1 && a.upgrades == 8
                && a.energy.getAmount() == 9_999_900 && a.stock() == 90 * MB && b.stock() == 10 * MB
                && b.energy.getAmount() == 99000, "Restore tank and link exactly once, independent prices");
        h.succeed();
    }
}
