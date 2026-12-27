package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import static io.github.jimbozoomer.jugcraft.juganism.CrafterEntity.Status;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static io.github.jimbozoomer.jugcraft.juganism.QioStorage.Exchange;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismQioGameTests.mounted;

public final class JuganismCrafterGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static QioStorage.View storage(GameTestHelper h) {
        var array = mounted(h, TestPlayers.survivor(h));
        return QioStorage.get(h.getLevel()).open(array.channel());
    }

    static ItemVariant key(Item item) { return ItemVariant.of(item); }

    static CrafterPlanner plan(GameTestHelper h, QioStorage.View view, Item target, int count) {
        var index = CrafterCatalog.get(h.getLevel());
        index.advance(h.getLevel(), Integer.MAX_VALUE);
        var planner = new CrafterPlanner(index, view, target, count);
        for (int i = 0; i < 8200 && planner.state() == CrafterPlanner.State.SEARCHING; i++)
            planner.advance(h.getLevel(), 32);
        h.assertTrue(planner.state() != CrafterPlanner.State.SEARCHING, "Finite planning budget");
        return planner;
    }

    static CrafterPlanner.Plan ready(GameTestHelper h, QioStorage.View view, Item target, int count) {
        var planner = plan(h, view, target, count);
        h.assertTrue(planner.state() == CrafterPlanner.State.READY,
                "Expected " + target + ", got " + planner.state() + " after " + planner.nodes() + " with " + planner.missing());
        return planner.plan();
    }

    @GameTest(structure = ROOM)
    public void onlyFreshParts(GameTestHelper h) {
        var a = item("ultimate_induction_provider");
        var b = item("qio_drive_supermassive");
        var grid = new ItemStack[]{a, b, a, b, item("robit"), b, a, b, a};
        h.assertTrue(craft(h, grid).is(Juganism.crafter.asItem()), "Four providers, four drives and a Robit");
        grid[1] = b.copy();
        grid[1].set(Juganism.qioSerial, java.util.UUID.randomUUID());
        h.assertTrue(craft(h, grid).isEmpty(), "No stored drives");
        grid[1] = b;
        grid[4].set(DataComponents.CUSTOM_NAME, Component.literal("My Robit"));
        h.assertTrue(craft(h, grid).isEmpty(), "No named robot");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void craftPickFromLogs(GameTestHelper h) {
        var view = storage(h);
        view.insert(key(Items.OAK_LOG), 2);
        var job = ready(h, view, Items.WOODEN_PICKAXE, 1);
        h.assertTrue(job.crafts() == 4 && job.ticks() == 37 && view.used() == 2,
                "Two log conversions, sticks and pick, no actual withdrawal before payment " + job);
        h.assertTrue(view.exchange(job.consume(), job.produce(), false) == Exchange.OK
                && view.amount(key(Items.OAK_LOG)) == 2, "Preview only");
        h.assertTrue(view.exchange(job.consume(), job.produce(), true) == Exchange.OK
                && view.amount(key(Items.WOODEN_PICKAXE)) == 1 && view.amount(key(Items.STICK)) == 2
                && view.amount(key(Items.OAK_PLANKS)) == 3 && view.used() == 6, "All leftovers in storage " + job);
        h.assertTrue(view.exchange(job.consume(), job.produce(), true) == Exchange.MISSING && view.used() == 6,
                "A second machine cannot spend the same logs");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void mixedPlanksAndOutputRounding(GameTestHelper h) {
        var view = storage(h);
        view.insert(key(Items.OAK_PLANKS), 3);
        view.insert(key(Items.BIRCH_PLANKS), 1);
        view.insert(key(Items.STICK), 7);
        var job = ready(h, view, Items.STICK, 5);
        h.assertTrue(view.exchange(job.consume(), job.produce(), true) == Exchange.OK && view.used() == 15
                && view.amount(key(Items.STICK)) == 15 && job.ticks() == 28, "Make at least five new sticks " + job);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void exactBucketReturns(GameTestHelper h) {
        var view = storage(h);
        view.insert(key(Items.MILK_BUCKET), 3);
        view.insert(key(Items.SUGAR), 2);
        view.insert(key(Items.WHEAT), 3);
        view.insert(key(Items.EGG), 1);
        var job = ready(h, view, Items.CAKE, 1);
        h.assertTrue(job.ticks() == 26 && view.exchange(job.consume(), job.produce(), true) == Exchange.OK
                && view.amount(key(Items.BUCKET)) == 3 && view.amount(key(Items.CAKE)) == 1 && view.used() == 4,
                "Return exactly three empty buckets and one cake " + job);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void cutSingleStair(GameTestHelper h) {
        var view = storage(h);
        view.insert(key(Items.STONE), 1);
        var job = ready(h, view, Items.STONE_STAIRS, 1);
        h.assertTrue(job.ticks() == 24 && view.exchange(job.consume(), job.produce(), true) == Exchange.OK
                && view.used() == 1 && view.amount(key(Items.STONE_STAIRS)) == 1, "One stonecut, one stair " + job);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void doNotEatNamedInputs(GameTestHelper h) {
        var view = storage(h);
        var sample = new ItemStack(Items.DIAMOND);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        view.insert(ItemVariant.of(sample), 3);
        view.insert(key(Items.STICK), 2);
        var planner = plan(h, view, Items.DIAMOND_PICKAXE, 1);
        h.assertTrue(planner.state() == CrafterPlanner.State.MISSING
                && planner.missing().stream().anyMatch(m -> m.item() == Items.DIAMOND && m.count() == 3)
                && view.amount(ItemVariant.of(sample)) == 3, "Three ordinary diamonds missing " + planner.missing());
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void blockCyclesAndHugeRequests(GameTestHelper h) {
        var view = storage(h);
        var planner = plan(h, view, Items.IRON_BLOCK, 1);
        h.assertTrue(planner.plan() == null && planner.nodes() < 300 && view.used() == 0, "Packing routes need real metal");
        h.assertTrue(plan(h, view, Items.STICK, 0).state() == CrafterPlanner.State.INVALID
                && plan(h, view, Items.STICK, Integer.MAX_VALUE).state() == CrafterPlanner.State.INVALID,
                "Reject zero and oversized requests before planning");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void simulateAcrossFullDrives(GameTestHelper h) {
        var array = mounted(h, TestPlayers.survivor(h));
        array.install(1, JuganismQioGameTests.drive("base"));
        var view = QioStorage.get(h.getLevel()).open(array.channel());
        view.insert(key(Items.OAK_LOG), 16_001);
        view.insert(key(Items.DIRT), 15_999);
        var job = ready(h, view, Items.OAK_PLANKS, 4);
        h.assertTrue(view.exchange(job.consume(), job.produce(), true) == Exchange.FULL
                && view.amount(key(Items.OAK_LOG)) == 16_001 && view.used() == 32_000, "No partial insert or extraction");
        view.extract(key(Items.DIRT), 3);
        h.assertTrue(view.exchange(job.consume(), job.produce(), true) == Exchange.OK
                && view.amount(key(Items.OAK_LOG)) == 16_000 && view.amount(key(Items.OAK_PLANKS)) == 4
                && view.used() == 32_000, "Reuse one freed slot and three free slots on another drive");
        h.assertTrue(view.exchange(Map.of(key(Items.OAK_LOG), 16_001L), Map.of(key(Items.STICK), 1L), true)
                == Exchange.MISSING && view.used() == 32_000, "Partial withdrawal is rolled back");
        h.succeed();
    }

    record Rig(ServerLevel world, ServerPlayer actor, QioEntity rack, CrafterEntity unit, QioStorage.View view) {
        void run(int ticks) {
            for (int i = 0; i < ticks; i++) unit.tick(world);
        }

        void enqueue(Item item, int count) {
            if (!unit.enqueue(actor, item, count)) throw new AssertionError("Failed to queue " + item);
        }
    }

    private static Rig rig(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var rack = mounted(h, player);
        var pos = rack.getBlockPos().east();
        world.setBlockAndUpdate(pos, Juganism.crafter.defaultBlockState());
        var unit = (CrafterEntity)world.getBlockEntity(pos);
        CrafterCatalog.get(world).advance(world, Integer.MAX_VALUE);
        h.assertTrue(unit.assign(player) && !unit.enqueue(player, Items.STICK, 4) && unit.bind(player, 0),
                "Link a portable dashboard before queueing");
        unit.energy.setAmount(100_000);
        return new Rig(world, player, rack, unit, QioStorage.get(world).open(rack.channel()));
    }

    @GameTest(structure = ROOM)
    public void paidJobSurvivesSaveAndPause(GameTestHelper h) {
        var r = rig(h);
        r.view.insert(key(Items.OAK_LOG), 2);
        r.enqueue(Items.WOODEN_PICKAXE, 1);
        r.run(8);
        int paid = r.unit.active().paid();
        h.assertTrue(paid > 0 && r.view.used() == 2, "Plan without extraction");
        var pos = r.unit.getBlockPos();
        r.world.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        r.run(4);
        h.assertTrue(r.unit.active().status() == Status.SIGNAL && r.unit.active().paid() == paid, "Paused");
        var reg = r.world.registryAccess();
        var saved = r.unit.saveWithoutMetadata(reg);
        r.unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(r.unit.permits(r.actor) && r.unit.frequency == 0 && r.unit.active().paid() == paid,
                "Private queue and JE progress survived");
        r.world.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        r.run(60);
        h.assertTrue(r.unit.active() == null && r.unit.queue.getFirst().status() == Status.DONE
                && r.unit.energy.getAmount() == 100_000 - 37 * 400
                && r.view.amount(key(Items.WOODEN_PICKAXE)) == 1, "One pick and exactly one charge");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void lostDriveThenChangedStock(GameTestHelper h) {
        var r = rig(h);
        r.view.insert(key(Items.BIRCH_PLANKS), 2);
        r.enqueue(Items.STICK, 1);
        r.run(10);
        var drive = r.rack.eject(0);
        r.run(25);
        h.assertTrue(r.unit.active().status() == Status.OFFLINE && r.unit.active().paid() == 24,
                "Offline drive not committed");
        h.assertTrue(r.rack.install(0, drive), "Remount");
        var view = QioStorage.get(r.world).open(r.rack.channel());
        h.assertTrue(view.extract(key(Items.BIRCH_PLANKS), 2) == 2, "Another dashboard spends inputs");
        // Let the scheduler slice the missing-material search over real ticks.
        h.runAfterDelay(55, () -> {
            h.assertTrue(view.used() == 0 && r.unit.active().status() == Status.MISSING && !r.unit.missing.isEmpty(),
                    "Wait for new stock, no free outputs " + r.unit.active());
            view.insert(key(Items.OAK_PLANKS), 2);
            h.runAfterDelay(25, () -> {
                h.assertTrue(view.amount(key(Items.STICK)) == 4 && r.unit.energy.getAmount() == 100_000 - 24 * 400,
                        "Resume with valid substitutes once");
                h.succeed();
            });
        });
    }

    @GameTest(structure = ROOM)
    public void queuePrivacyAndCancel(GameTestHelper h) {
        var r = rig(h);
        var other = TestPlayers.survivor(h);
        r.view.insert(key(Items.OAK_LOG), 5);
        r.enqueue(Items.STICK, 8);
        var id = r.unit.active().id();
        for (int i = 1; i < CrafterEntity.LIMIT; i++) r.enqueue(Items.OAK_PLANKS, 1);
        r.run(4);
        h.assertTrue(!r.unit.enqueue(r.actor, Items.OAK_PLANKS, 1) && !r.unit.bind(r.actor, 3)
                && !r.unit.permits(other) && !r.unit.bind(other, 0) && !r.unit.cancel(other, id)
                && !r.unit.enqueue(other, Items.STICK, 2), "Private, bounded queue locks to the frequency");
        h.assertTrue(r.unit.cancel(r.actor, id) && r.unit.active().id() != id && !r.unit.cancel(r.actor, id),
                "Use stable order IDs");
        r.unit.clear(r.actor);
        h.assertTrue(r.unit.queue.size() == 23 && !r.unit.cancel(r.actor, id)
                && r.view.amount(key(Items.OAK_LOG)) == 5, "No extraction or stale cancellation");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void powerUpgradesAndBreak(GameTestHelper h) {
        var r = rig(h);
        r.unit.energy.setAmount(0);
        r.unit.equipment.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
        r.view.insert(key(Items.OAK_LOG), 8);
        r.enqueue(Items.OAK_PLANKS, 1);
        r.run(3);
        h.assertTrue(r.unit.capacity() == 100_000_000 && r.unit.cost() == 40 && r.unit.active().status() == Status.POWER,
                "Eight upgrades and no power " + r.unit.capacity() + " " + r.unit.cost() + " " + r.unit.active());
        r.unit.energy.setAmount(90_000_000);
        r.unit.equipment.removeItemNoUpdate(1);
        var registry = r.world.registryAccess();
        var saved = r.unit.saveWithoutMetadata(registry);
        r.unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registry, saved));
        h.assertTrue(r.unit.energy.getAmount() == 90_000_000 && r.unit.capacity() == 10_000_000,
                "Surplus power drains after removing upgrades, including after a save");
        r.unit.equipment.setItem(1, new ItemStack(Juganism.energyUpgrade, 8));
        r.unit.energy.setAmount(10_000);
        r.run(32);
        h.assertTrue(r.unit.queue.getFirst().status() == Status.DONE && r.unit.energy.getAmount() == 9_040
                && r.view.amount(key(Items.OAK_PLANKS)) == 4, "Efficient one-log job");
        r.enqueue(Items.OAK_PLANKS, 4);
        var pos = r.unit.getBlockPos();
        var drop = Block.getDrops(r.unit.getBlockState(), r.world, pos, r.unit, r.actor, ItemStack.EMPTY).getFirst();
        var machine = new CrafterEntity(pos, Juganism.crafter.defaultBlockState());
        machine.applyImplicitComponents(drop);
        h.assertTrue(machine.queue.isEmpty() && machine.frequency == -1 && machine.equipment.getItem(1).getCount() == 8
                && machine.energy.getAmount() == 9_040 && r.view.amount(key(Items.OAK_LOG)) == 7,
                "Keep upgrades, never move a private QIO binding into a drop");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void menuRejectsBadRequests(GameTestHelper h) {
        var r = rig(h);
        var m = new CrafterMenu(2, r.actor.getInventory(), r.unit.getBlockPos(), r.unit);
        int item = Item.getId(Items.STICK);
        for (var request : java.util.List.of(
                new CrafterMenu.Request(3, CrafterMenu.CRAFT, item, 1),
                new CrafterMenu.Request(2, CrafterMenu.CRAFT, item, -1),
                new CrafterMenu.Request(2, CrafterMenu.CRAFT, item, 4097),
                new CrafterMenu.Request(2, CrafterMenu.CRAFT, Integer.MAX_VALUE, 1),
                new CrafterMenu.Request(2, CrafterMenu.CRAFT, Item.getId(Items.BEDROCK), 1)))
            m.handle(r.actor, request);
        h.assertTrue(r.unit.queue.isEmpty(), "Reject forged orders");
        m.handle(r.actor, new CrafterMenu.Request(2, CrafterMenu.CRAFT, item, 5));
        h.assertTrue(r.unit.active() != null && r.unit.active().count() == 5, "Accept a valid order");
        h.succeed();
    }
}
