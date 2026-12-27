package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

import net.minecraft.server.level.ServerPlayer;
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerMenu.*;

public final class JuganismUpgradeControllerGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private record Rig(UpgradeControllerEntity unit, UpgradeControllerMenu menu, ServerPlayer actor,
                       ServerLevel world, BlockPos pos) {
        boolean click(int action) { return menu.clickMenuButton(actor, action); }
        void work() {
            for (int i = 0; i < 200 && unit.busy(); i++) unit.tick(world);
            menu.broadcastChanges();
        }
        void survey() {
            if (!click(SCAN)) throw new AssertionError("Scan refused");
            work();
            if (!menu.scanned()) throw new AssertionError("Scan interrupted " + menu.status());
        }
        DistributorEntity machine(int n) {
            var p = pos.east(n);
            world.setBlockAndUpdate(p, Juganism.distributor.defaultBlockState());
            return (DistributorEntity)world.getBlockEntity(p);
        }
    }

    private static Rig setup(GameTestHelper h) {
        var world = h.getLevel();
        var p = h.absolutePos(new BlockPos(5, 4, 5));
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(p.south(2)));
        world.setBlockAndUpdate(p, Juganism.upgradeController.defaultBlockState());
        var unit = (UpgradeControllerEntity)world.getBlockEntity(p);
        h.assertTrue(unit.assign(player), "Placement binds controller");
        unit.energy.setAmount(200000);
        var menu = new UpgradeControllerMenu(1, player.getInventory(), p, unit);
        return new Rig(unit, menu, player, world, p);
    }

    private static int speed(DistributorEntity d) { return d.buffer.getItem(9).getCount(); }

    @GameTest(structure = ROOM)
    public void controllerRecipeAndInput(GameTestHelper h) {
        var a = item("infused_alloy");
        var c = item("advanced_circuit");
        var t = item("basic_logistical_transporter");
        var grid = new ItemStack[]{a,c,a,t,item("steel_casing"),t,a,c,a};
        h.assertTrue(craft(h, grid).is(Juganism.upgradeController.asItem()), "Upgrade controller recipe");
        var r = setup(h);
        var key = ItemVariant.of(Juganism.speedUpgrade);
        for (var side : Direction.values()) {
            var port = ItemStorage.SIDED.find(r.world, r.pos, side);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(port != null && !port.supportsExtraction(), "No automatic withdrawal");
                h.assertTrue(port.insert(ItemVariant.of(Items.DIAMOND), 5, tx) == 0, "Upgrades only");
                h.assertTrue(port.insert(key, 2000, tx) == 1024, "Vault capacity");
                h.assertTrue(port.extract(key, 1, tx) == 0, "No extraction");
            }
            h.assertTrue(r.unit.stock[0] == 0, "Aborted transaction restores the shared count");
        }
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(r.unit.vault.insert(key, 1023, tx) == 1023, "Fill");
            tx.commit();
        }
        r.menu.setCarried(new ItemStack(Juganism.speedUpgrade, 4));
        h.assertTrue(r.click(DEPOSIT) && r.menu.getCarried().getCount() == 3 && r.menu.stock(0) == 1024, "Leave overflow");
        r.menu.setCarried(ItemStack.EMPTY);
        for (int i = 2; i < r.menu.slots.size(); i++)
            r.menu.getSlot(i).set(i < 4 ? ItemStack.EMPTY : new ItemStack(Items.STONE, 64));
        h.assertTrue(r.click(TAKE) && r.menu.stock(0) == 1016, "One stack");
        h.assertTrue(r.click(TAKE_ALL) && r.menu.stock(0) == 1008 && r.menu.getSlot(2).getItem().getCount() == 8
                && r.menu.getSlot(3).getItem().getCount() == 8, "Two free slots, left " + r.menu.stock(0));
        h.assertTrue(!r.click(TAKE) && r.click(GATHER) && r.menu.stock(0) == 1024, "No drop or loss");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void nearestFirstFairShortageAndRecovery(GameTestHelper h) {
        var r = setup(h);
        var a = r.machine(1);
        var b = r.machine(2);
        var c = r.machine(3);
        r.unit.stock[0] = 5;
        r.survey();
        h.assertTrue(r.menu.count(0) == 3 && !r.menu.enabled(0), "All three are initially excluded");
        h.assertTrue(r.menu.energy() == 198400, "Four 400 JE scan steps");
        r.click(MORE);
        r.click(MORE);
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(a) == 0 && r.unit.stock[0] == 5, "Excluded kinds unchanged");
        r.click(TOGGLE);
        h.assertTrue(r.menu.shortfall() == 1, "One short for three pairs");
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(a) == 2 && speed(b) == 2 && speed(c) == 1 && r.unit.stock[0] == 0, "Fair shortage");
        h.assertTrue(r.menu.energy() == 196400, "Only successful moves are charged");
        r.unit.stock[0] = 1;
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(c) == 2 && r.menu.installed(0) == 6, "Resume after restock");
        r.click(LESS);
        h.assertTrue(r.menu.returning() == 3 && r.menu.returns(0) == 3, "Red warning includes surplus");
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(c) == 1 && r.menu.stock(0) == 3 && r.menu.installed(0) == 3, "Collect extras");
        r.unit.stock[0] = 1023;
        r.click(LESS);
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(a) == 0 && r.menu.stock(0) == 1024 && r.menu.installed(0) == 2, "Hold when full");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void abandonedScanAndChangedMachines(GameTestHelper h) {
        var r = setup(h);
        var a = r.machine(1);
        r.machine(2);
        r.click(SCAN);
        r.unit.tick(r.world);
        r.click(CANCEL);
        r.click(APPLY);
        h.assertTrue(!r.unit.busy() && !r.menu.scanned(), "Stop discards a partial scan");
        r.survey();
        r.unit.stock[0] = 8;
        r.click(TOGGLE);
        r.click(MAX);
        r.click(APPLY);
        h.assertTrue(!r.click(SELECT + 1), "No changing upgrade during Apply");
        r.unit.tick(r.world);
        r.world.removeBlock(r.pos.east(2), false);
        var replacement = r.machine(2);
        r.unit.tick(r.world);
        r.click(CANCEL);
        h.assertTrue(speed(a) == 2 && speed(replacement) == 0 && r.menu.skipped() == 1
                && r.menu.stock(0) == 6, "Stale targets skipped and no half move");
        r.survey();
        h.assertTrue(r.menu.enabled(0) && r.menu.desired(0) == 8, "Goals survive scans");
        a.buffer.setItem(9, new ItemStack(Juganism.speedUpgrade, 3));
        r.click(APPLY);
        r.work();
        h.assertTrue(speed(a) == 3 && speed(replacement) == 6 && r.menu.skipped() == 1, "Manual edits are preserved");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void markedStackAndCompetingControllers(GameTestHelper h) {
        var r = setup(h);
        var target = r.machine(1);
        var named = new ItemStack(Juganism.speedUpgrade);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keep"));
        h.assertTrue(r.unit.deposit(named, false) == 0 && named.getCount() == 1, "Never strip named items");
        var east = r.pos.west();
        r.world.setBlockAndUpdate(east, Juganism.upgradeController.defaultBlockState());
        var u = (UpgradeControllerEntity)r.world.getBlockEntity(east);
        u.assign(r.actor);
        u.energy.setAmount(200000);
        var other = new Rig(u, new UpgradeControllerMenu(2, r.actor.getInventory(), east, u), r.actor, r.world, east);
        r.unit.stock[0] = 8;
        r.survey();
        r.click(TOGGLE);
        r.click(MAX);
        r.click(APPLY);
        r.unit.tick(r.world);
        other.survey();
        other.click(TOGGLE);
        other.click(APPLY);
        other.work();
        h.assertTrue(other.menu.skipped() == 1 && speed(target) == 1, "Second controller cannot take from active target");
        r.click(CANCEL);
        other.survey();
        other.click(APPLY);
        other.work();
        h.assertTrue(speed(target) == 0 && u.stock[0] == 1, "Stop releases target");
        target.buffer.setItem(9, named);
        other.survey();
        other.click(APPLY);
        other.work();
        h.assertTrue(speed(target) == 1 && u.stock[0] == 1, "Marked upgrade stays installed");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void perKindAndPackedSettings(GameTestHelper h) {
        var r = setup(h);
        var center = r.pos.east();
        var block = Juganism.Station.PURIFIER.block;
        r.world.setBlockAndUpdate(center, block.defaultBlockState());
        var machine = (WorkshopEntity)r.world.getBlockEntity(center);
        r.survey();
        r.click(TOGGLE);
        r.click(MORE);
        r.click(SELECT + 2);
        r.click(MAX);
        r.unit.stock[0] = 1;
        r.unit.stock[2] = 1000;
        r.unit.equipment.setItem(1, new ItemStack(Juganism.speedUpgrade, 3));
        r.click(APPLY);
        r.work();
        h.assertTrue(machine.getItem(block.speedSlot()).isEmpty() && machine.getItem(block.chemicalSlot()).getCount() == 8
                && r.menu.stock(2) == 992, "Only selected type changed");
        r.click(REDSTONE);
        var level = r.world;
        var owner = r.actor;
        var pos = r.pos;
        long stored = r.unit.energy.getAmount();
        var drops = net.minecraft.world.level.block.Block.getDrops(r.unit.getBlockState(), level, pos, r.unit, owner,
                new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().has(Juganism.controllerSettings), "Packed controller");
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        owner.setItemInHand(hand, drops.getFirst());
        owner.getMainHandItem().useOn(new net.minecraft.world.item.context.BlockPlaceContext(owner, hand,
                owner.getMainHandItem(), hit));
        var placed = (UpgradeControllerEntity)level.getBlockEntity(pos);
        h.assertTrue(placed != null && placed.permits(owner) && !placed.survey.complete && placed.selected == 2
                && placed.redstone == 1 && placed.energy.getAmount() == stored && placed.speed() == 3
                && placed.stock[2] == 992 && placed.stock[0] == 1, "Packed inventory, settings and JE");
        var next = new Rig(placed, new UpgradeControllerMenu(3, owner.getInventory(), pos, placed), owner, level, pos);
        placed.redstone = 0;
        next.survey();
        h.assertTrue(next.menu.enabled(0) && next.menu.desired(0) == 8, "Restored Chemical goal");
        next.click(SELECT);
        h.assertTrue(next.menu.desired(0) == 1, "Restored separate Speed goal");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void changedLandOwnershipAndVerticalRange(GameTestHelper h) {
        var world = h.getLevel();
        var center = h.absolutePos(new BlockPos(5, 4, 5));
        var at = center.offset(15 - (center.getX() & 15), 46, 0);
        var land = io.github.jimbozoomer.jugcraft.finance.LandRegistry.get(world.getServer());
        var key = io.github.jimbozoomer.jugcraft.finance.LandRegistry.keyOf(at.east());
        var book = io.github.jimbozoomer.jugcraft.finance.Ledger.get(world.getServer()).book();
        var actor = TestPlayers.survivor(h);
        var other = TestPlayers.mock(h);
        actor.snapTo(Vec3.atBottomCenterOf(at.south(2)));
        var spots = java.util.List.of(at, at.east(), at.above(8), at.above(9));
        h.assertTrue(spots.stream().allMatch(world::isEmptyBlock), "Empty test space");
        boolean assigned = false;
        try {
            world.setBlockAndUpdate(at, Juganism.upgradeController.defaultBlockState());
            var controller = (UpgradeControllerEntity)world.getBlockEntity(at);
            controller.assign(actor);
            h.assertTrue(!controller.assign(other), "Only the placing player may control it");
            controller.energy.setAmount(200000);
            controller.stock[0] = 5;
            var r = new Rig(controller, new UpgradeControllerMenu(4, actor.getInventory(), at, controller), actor, world, at);
            var border = r.machine(1);
            world.setBlockAndUpdate(at.above(8), Juganism.distributor.defaultBlockState());
            world.setBlockAndUpdate(at.above(9), Juganism.distributor.defaultBlockState());
            r.survey();
            h.assertTrue(r.menu.count(0) == 2, "Eight blocks inclusive, nine excluded");
            r.click(TOGGLE);
            r.click(MORE);
            land.assign(book, key, book.account(other.getUUID(), "ControllerPlots"), 0);
            assigned = true;
            r.click(APPLY);
            r.work();
            h.assertTrue(speed(border) == 0 && r.menu.skipped() == 1 && r.menu.stock(0) == 4,
                    "Changed claim blocks a previously surveyed target without charging it");
            r.survey();
            h.assertTrue(r.menu.count(0) == 1, "New scan excludes inaccessible machines");
        } finally {
            for (var pos : spots) world.removeBlock(pos, false);
            if (assigned) land.abandon(other, book, key, true, 0);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void powerSignalAndBattery(GameTestHelper h) {
        var r = setup(h);
        r.machine(1);
        r.unit.energy.setAmount(399);
        r.click(SCAN);
        r.unit.tick(r.world);
        h.assertTrue(r.unit.busy() && r.unit.energy.getAmount() == 399 && r.unit.survey.moved == 0, "Wait for power");
        var battery = new ItemStack(Juganism.energyTablet);
        battery.set(io.github.jimbozoomer.jugcraft.tools.JugcraftTools.ENERGY, 80000L);
        r.unit.equipment.setItem(0, battery);
        r.unit.equipment.setItem(1, new ItemStack(Juganism.speedUpgrade, 8));
        r.click(REDSTONE);
        r.unit.tick(r.world);
        h.assertTrue(r.unit.busy() && r.unit.energy.getAmount() == 80399, "Battery works under redstone stop");
        r.world.setBlockAndUpdate(r.pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        r.unit.tick(r.world);
        h.assertTrue(!r.unit.busy() && r.unit.survey.complete && r.unit.energy.getAmount() == 40399,
                "Fast scan completes in one tick for the upgraded price");
        r.unit.tick(r.world);
        h.assertTrue(r.unit.energy.getAmount() == 40399, "No idle cost");
        h.succeed();
    }
}
