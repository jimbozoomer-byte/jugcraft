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

public final class JuganismDistributorGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final ItemVariant IRON = ItemVariant.of(Items.IRON_INGOT);
    private static final ItemVariant GOLD = ItemVariant.of(Items.GOLD_INGOT);

    static DistributorEntity place(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Juganism.distributor.defaultBlockState());
        for (var side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST})
            level.setBlockAndUpdate(pos.relative(side), Blocks.BARREL.defaultBlockState());
        return (DistributorEntity)level.getBlockEntity(pos);
    }

    @GameTest(structure = ROOM)
    public void engineeringGuideHasAShapelessRecipe(GameTestHelper h) {
        var pieces = new ItemStack[9];
        java.util.Arrays.fill(pieces, ItemStack.EMPTY);
        pieces[2] = item("infused_alloy");
        pieces[6] = new ItemStack(Items.BOOK);
        h.assertTrue(craft(h, pieces).is(Juganism.engineeringGuide), "Book plus infused alloy");
        pieces[2] = item("atomic_alloy");
        h.assertTrue(craft(h, pieces).isEmpty(), "The basic alloy is required");
        h.succeed();
    }

    private static DistributorEntity rig(GameTestHelper h) {
        return place(h.getLevel(), h.absolutePos(new BlockPos(5, 4, 5)));
    }

    static int insert(DistributorEntity d, Direction face, ItemVariant key, int count) {
        try (var tx = Transaction.openOuter()) {
            var port = ItemStorage.SIDED.find(d.getLevel(), d.getBlockPos(), face);
            if (port == null || port.supportsExtraction()) throw new AssertionError("Invalid input port");
            int n = (int)port.insert(key, count, tx);
            tx.commit();
            return n;
        }
    }

    static Container outlet(DistributorEntity d, Direction side) {
        return (Container)d.getLevel().getBlockEntity(d.getBlockPos().relative(side));
    }

    @GameTest(structure = ROOM)
    public void weightedRecipeAndTrickle(GameTestHelper h) {
        var a = item("reinforced_alloy");
        var t = item("elite_logistical_transporter");
        h.assertTrue(craft(h, a, item("elite_circuit"), a.copy(), t, item("steel_casing"), t.copy(),
                a.copy(), item("logistical_sorter"), a.copy()).is(Juganism.distributor.asItem()), "Recipe");
        var d = rig(h);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atCenterOf(d.getBlockPos().south(2)));
        var menu = new DistributorMenu(1, player.getInventory(), d.getBlockPos(), d);
        h.assertTrue(menu.clickMenuButton(player, DistributorMenu.MORE_TEN), "Set 32 front");
        h.assertTrue(menu.clickMenuButton(player, DistributorMenu.MORE_TEN + 1), "Set 26 right");
        d.config.adjust(1, 24 - d.config.weight[1]);
        menu.broadcastChanges();
        int[] expected = menu.preview(64);
        h.assertTrue(expected[0] == 32 && expected[1] == 24 && expected[2] == 8, "32/24/8 preview");
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 51), "Reject invalid commands");
        for (int i = 0; i < 64; i++) {
            h.assertTrue(insert(d, Direction.SOUTH, IRON, 1) == 1, "Single input");
            d.route(h.getLevel());
        }
        insert(d, Direction.SOUTH, IRON, 64);
        d.route(h.getLevel());
        for (int f = 0; f < 3; f++)
            h.assertTrue(outlet(d, menu.side(f)).countItem(Items.IRON_INGOT) == 2 * expected[f], "Incorrect share " + f);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void atomicAndPartialCapacity(GameTestHelper h) {
        var d = rig(h);
        var west = outlet(d, Direction.WEST);
        for (int i = 0; i < west.getContainerSize(); i++) west.setItem(i, IRON.toStack(64));
        west.setItem(0, IRON.toStack(62));
        d.config.waitForAll = true;
        insert(d, Direction.SOUTH, IRON, 64);
        h.assertTrue(d.route(h.getLevel()) == DistributorEntity.WAIT, "Should wait");
        h.assertTrue(d.buffer.countItem(Items.IRON_INGOT) == 64 && d.config.cursor[3] == 0
                && outlet(d, Direction.NORTH).isEmpty() && outlet(d, Direction.EAST).isEmpty()
                && west.getItem(0).getCount() == 62, "Roll back partial acceptance and both earlier inventories");
        d.config.waitForAll = false;
        d.route(h.getLevel());
        h.assertTrue(!d.stocked() && west.getItem(0).getCount() == 64
                && outlet(d, Direction.NORTH).countItem(Items.IRON_INGOT) == 31
                && outlet(d, Direction.EAST).countItem(Items.IRON_INGOT) == 31, "Redistribute remaining 62");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void twoPipesShareOneBarrel(GameTestHelper h) {
        var world = h.getLevel();
        var d = rig(h);
        var pos = d.getBlockPos();
        var pipe = Juganism.TRANSPORTERS.get(3).defaultBlockState();
        world.setBlockAndUpdate(pos.north(), pipe);
        world.setBlockAndUpdate(pos.east(), pipe);
        world.setBlockAndUpdate(pos.north().east(), Blocks.BARREL.defaultBlockState());
        var shared = (Container)world.getBlockEntity(pos.north().east());
        for (int i = 0; i < shared.getContainerSize(); i++) shared.setItem(i, IRON.toStack(64));
        shared.setItem(0, IRON.toStack(34));
        d.config.cycle(2);
        d.config.cycle(2);
        d.config.waitForAll = true;
        insert(d, Direction.SOUTH, IRON, 40);
        h.assertTrue(d.route(world) == DistributorEntity.WAIT && shared.getItem(0).getCount() == 34
                && d.buffer.countItem(Items.IRON_INGOT) == 40, "Shared target cannot spend the same room twice");
        shared.setItem(0, IRON.toStack(24));
        h.assertTrue(d.route(world) == DistributorEntity.ACTIVE && shared.getItem(0).getCount() == 64
                && !d.stocked(), "Two paths can fill a shared inventory exactly");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void originSurvivesReload(GameTestHelper h) {
        var world = h.getLevel();
        var d = rig(h);
        d.config.cycle(0);
        d.config.cycle(1);
        d.config.cycle(2);
        d.config.cycle(2);
        try (var tx = Transaction.openOuter()) {
            d.inlet(Direction.NORTH).insert(IRON, 10, tx);
            d.inlet(Direction.EAST).insert(GOLD, 14, tx);
        }
        h.assertTrue(!d.stocked() && d.inlet(Direction.UP) == null, "Rolled back inputs");
        insert(d, Direction.NORTH, IRON, 7);
        insert(d, Direction.EAST, IRON, 13);
        d.buffer.setItem(9, new ItemStack(Juganism.speedUpgrade, 8));
        var save = d.saveWithoutMetadata(world.registryAccess());
        d.buffer.clearContent();
        d.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), save));
        h.assertTrue(d.interval() == 4 && d.config.mode[0] == 3, "Port and upgrade retention");
        d.route(world);
        h.assertTrue(outlet(d, Direction.NORTH).countItem(Items.IRON_INGOT) == 13
                && outlet(d, Direction.EAST).countItem(Items.IRON_INGOT) == 7, "Never send back through the intake");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void scheduledBatch(GameTestHelper h) {
        var d = rig(h);
        h.assertTrue(d.interval() == 40 && insert(d, Direction.SOUTH, IRON, 600) == 576, "Nine stacks only");
        h.runAfterDelay(30, () -> h.assertTrue(d.buffer.countItem(Items.IRON_INGOT) == 576, "First batch too early"));
        h.runAfterDelay(46, () -> {
            h.assertTrue(!d.stocked() && outlet(d, Direction.WEST).countItem(Items.IRON_INGOT) == 192,
                    "Expected a full nine-stack batch");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void packedAndRotated(GameTestHelper h) {
        var d = rig(h);
        var pos = d.getBlockPos();
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(2)));
        d.config.adjust(0, 10);
        d.config.color[2] = 12;
        d.config.waitForAll = true;
        d.redstone = 1;
        d.buffer.setItem(9, new ItemStack(Juganism.speedUpgrade, 3));
        insert(d, Direction.SOUTH, IRON, 91);
        var drops = net.minecraft.world.level.block.Block.getDrops(d.getBlockState(), level, pos, d, owner,
                new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().has(Juganism.distribution)
                && drops.getFirst().has(net.minecraft.core.component.DataComponents.CONTAINER), "One packed drop");
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        owner.setItemInHand(hand, drops.getFirst());
        owner.getMainHandItem().useOn(new net.minecraft.world.item.context.BlockPlaceContext(owner, hand,
                owner.getMainHandItem(), hit));
        var placed = (DistributorEntity)level.getBlockEntity(pos);
        h.assertTrue(placed != null && placed.buffer.countItem(Items.IRON_INGOT) == 91 && placed.config.waitForAll
                && placed.config.weighted && placed.config.weight[0] == 32 && placed.config.color[2] == 12
                && placed.redstone == 1 && placed.buffer.getItem(9).getCount() == 3, "Settings and stock after placement");
        var state = placed.getBlockState();
        var back = state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                .getOpposite();
        var cached = placed.inlet(back);
        level.setBlockAndUpdate(pos, state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90));
        h.assertTrue(placed.inlet(back) == null && placed.inlet(back.getClockWise()) != null, "Rotating rotates sockets");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(cached.insert(GOLD, 1, tx) == 0, "Cached access obeys rotation");
            tx.commit();
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void oneKindPerPulse(GameTestHelper h) {
        var d = rig(h);
        var level = h.getLevel();
        d.redstone = 3;
        insert(d, Direction.SOUTH, IRON, 12);
        insert(d, Direction.SOUTH, GOLD, 9);
        d.tick(level);
        h.assertTrue(d.buffer.countItem(Items.IRON_INGOT) == 12 && d.buffer.countItem(Items.GOLD_INGOT) == 9,
                "Unpowered pulse mode accepts and stores");
        level.setBlockAndUpdate(d.getBlockPos().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        d.tick(level);
        h.assertTrue(d.buffer.countItem(Items.IRON_INGOT) == 0 && d.buffer.countItem(Items.GOLD_INGOT) == 9, "One kind");
        d.tick(level);
        h.assertTrue(d.buffer.countItem(Items.GOLD_INGOT) == 9, "Holding the signal cannot repeat");
        level.removeBlock(d.getBlockPos().below(), false);
        d.tick(level);
        level.setBlockAndUpdate(d.getBlockPos().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        d.tick(level);
        h.assertTrue(!d.stocked() && outlet(d, Direction.NORTH).countItem(Items.GOLD_INGOT) == 3, "Second pulse");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void tierLimitAndNoReturn(GameTestHelper h) {
        var d = rig(h);
        var world = h.getLevel();
        var pos = d.getBlockPos();
        world.setBlockAndUpdate(pos.north(), Juganism.TRANSPORTERS.getFirst().defaultBlockState());
        world.setBlockAndUpdate(pos.north(2), Blocks.BARREL.defaultBlockState());
        var sink = (Container)world.getBlockEntity(pos.north(2));
        for (int f : new int[]{1, 2}) { d.config.cycle(f); d.config.cycle(f); }
        insert(d, Direction.SOUTH, IRON, 60);
        d.route(world);
        h.assertTrue(sink.countItem(Items.IRON_INGOT) == 1 && d.buffer.countItem(Items.IRON_INGOT) == 59,
                "One basic transporter retains its one-item budget across retries");
        d.config.cycle(0);
        insert(d, Direction.NORTH, GOLD, 15);
        d.route(world);
        h.assertTrue(d.buffer.countItem(Items.GOLD_INGOT) == 15 && sink.countItem(Items.GOLD_INGOT) == 0,
                "The sole bidirectional route cannot send back a received item");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void manualStockSkipsBareOutputs(GameTestHelper h) {
        var d = rig(h);
        var pos = d.getBlockPos();
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atCenterOf(pos.south(2)));
        var menu = new DistributorMenu(8, player.getInventory(), pos, d);
        d.config.cycle(0);
        d.config.waitForAll = true;
        level.removeBlock(pos.east(), false);
        level.removeBlock(pos.west(), false);
        insert(d, Direction.NORTH, GOLD, 4);
        menu.getSlot(10).set(GOLD.toStack(11));
        h.assertTrue(!menu.quickMoveStack(player, 10).isEmpty() && d.buffer.getItem(0).getCount() == 4
                && d.buffer.getItem(1).getCount() == 11, "Manual and two-way stock stay separate");
        h.assertTrue(d.route(level) == DistributorEntity.WAIT, "Mixed batch waits for an eligible outlet");
        d.buffer.removeItem(0, 4);
        h.assertTrue(d.route(level) == DistributorEntity.ACTIVE && !d.stocked()
                && outlet(d, Direction.NORTH).countItem(Items.GOLD_INGOT) == 11, "Unconnected outputs do not veto");
        h.succeed();
    }
}
