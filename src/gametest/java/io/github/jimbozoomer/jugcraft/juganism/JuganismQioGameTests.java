package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.logistics.ItemNetworks;
import io.github.jimbozoomer.jugcraft.logistics.ItemPipeBlock;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;

public final class JuganismQioGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final ItemVariant IRON = ItemVariant.of(Items.IRON_INGOT);

    // Called by the opt-in, two-process workshop review, never an existing player save.
    public static void saveNetwork(net.minecraft.server.level.ServerLevel level) {
        var pos = new BlockPos(9, 80, 8);
        var player = level.getServer().getPlayerList().getPlayers().getFirst();
        level.setBlockAndUpdate(pos, Juganism.QIO.get(Kind.ARRAY).defaultBlockState());
        var rack = (QioEntity)level.getBlockEntity(pos);
        if (!rack.assign(player)) throw new AssertionError("New array");
        rack.tune(9);
        if (!rack.install(11, drive("supermassive")) || !rack.install(1, drive("base")))
            throw new AssertionError("Drive insertion");
        var network = QioStorage.get(level).open(rack.channel());
        if (network.insert(IRON, 12_345_678_901L) != 12_345_678_901L)
            throw new AssertionError("Save exact item count");
        player.getInventory().setItem(16, rack.eject(1));
        level.setBlockAndUpdate(pos.east(), Juganism.QIO.get(Kind.EXPORT).defaultBlockState());
        var bus = (QioEntity)level.getBlockEntity(pos.east());
        if (!bus.assign(player)) throw new AssertionError("New exporter");
        bus.tune(9);
        bus.copyFilter(IRON.toStack());
    }

    public static void resumeNetwork(net.minecraft.server.level.ServerLevel level) {
        var pos = new BlockPos(9, 80, 8);
        var player = level.getServer().getPlayerList().getPlayers().getFirst();
        var rack = (QioEntity)level.getBlockEntity(pos);
        var bus = (QioEntity)level.getBlockEntity(pos.east());
        if (rack == null || bus == null || rack.channel().number() != 9 || !rack.channel().equals(bus.channel())
                || !rack.channel().owner().equals(player.getUUID()) || !bus.filter().equals(IRON) || bus.running())
            throw new AssertionError("Private frequency, sample and pause state must survive");
        var store = QioStorage.get(level);
        var view = store.open(bus.channel());
        if (view.size() != 1 || view.amount(IRON) != 12_345_662_901L)
            throw new AssertionError("Wrong mounted count after reopening " + view.amount(IRON));
        if (!rack.install(0, player.getInventory().getItem(16))) throw new AssertionError("Remount ejected drive");
        view = store.open(bus.channel());
        if (view.size() != 2 || view.amount(IRON) != 12_345_678_901L
                || view.extract(IRON, Long.MAX_VALUE) != 12_345_678_901L || view.used() != 0)
            throw new AssertionError("Both drives should return exactly their contents once");
    }

    static ItemStack drive(String tier) {
        return BuiltInRegistries.ITEM.getValue(Jugcraft.id("qio_drive_" + tier)).getDefaultInstance();
    }
    static QioEntity place(GameTestHelper h, Kind kind, ServerPlayer player, int x) {
        var pos = h.absolutePos(new BlockPos(x, 2, 3));
        var block = Juganism.QIO.get(kind);
        var level = h.getLevel();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var node = (QioEntity)level.getBlockEntity(pos);
        player.snapTo(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0, -2));
        h.assertTrue(node.assign(player), "Place " + kind);
        return node;
    }
    static QioEntity mounted(GameTestHelper h, ServerPlayer owner) {
        var array = place(h, Kind.ARRAY, owner, 2);
        h.assertTrue(array.install(0, drive("base")), "Fit first drive");
        return array;
    }

    private static ItemVariant named(net.minecraft.world.item.Item item, String name) {
        var stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return ItemVariant.of(stack);
    }

    @GameTest(structure = ROOM)
    public void dashboardSearchTracksTheSelectedFrequency(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var store = QioStorage.get(h.getLevel());
        var stock = store.open(mounted(h, owner).channel());
        var pole = named(Items.OAK_LOG, "Orchard pole");
        stock.insert(pole, 12);
        stock.insert(ItemVariant.of(Items.SPRUCE_LOG), 15);
        stock.insert(ItemVariant.of(Juganism.energyTablet), 1);
        stock.insert(IRON, 30);
        var second = place(h, Kind.ARRAY, owner, 4);
        second.tune(1);
        second.install(0, drive("base"));
        store.open(second.channel()).insert(ItemVariant.of(Items.BIRCH_LOG), 7);
        var terminal = place(h, Kind.DASHBOARD, owner, 3);
        owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Juganism.portableDashboard));
        var placed = (QioMenu)terminal.createMenu(1, owner.getInventory(), owner);
        var portable = new QioMenu(2, owner.getInventory(), InteractionHand.OFF_HAND);
        for (var menu : new QioMenu[]{placed, portable}) {
            for (var text : new String[]{"Orchard pole", " MINECRAFT:oak_log ", "@minecraft orchard", "#logs orchard"}) {
                menu.search(text);
                h.assertTrue(ItemVariant.of(menu.getSlot(0).getItem()).equals(pole) && menu.amount(0) == 12
                        && !menu.getSlot(1).hasItem(), "Find the named stack with " + text);
            }
            for (var text : new String[]{"@JugFactory", "@JUGANISM tablet", "@jugcraft", "energy storage", "@jugfactory battery"}) {
                menu.search(text);
                h.assertTrue(menu.getSlot(0).getItem().is(Juganism.energyTablet) && !menu.getSlot(1).hasItem(),
                        "Find the workshop entry with " + text);
            }
            menu.search("#minecraft:logs");
            h.assertTrue(menu.amount(0) + menu.amount(1) == 27 && !menu.getSlot(2).hasItem(), "Filter by item tag");
            menu.clickMenuButton(owner, QioMenu.NEXT_CHANNEL);
            h.assertTrue(menu.frequency() == 1 && menu.getSlot(0).getItem().is(Items.BIRCH_LOG) && menu.amount(0) == 7
                    && !menu.getSlot(1).hasItem() && menu.amount(1) == 0, "Reapply the filter and clear stale slots");
            menu.search("orchard");
            h.assertTrue(menu.pages() == 1 && menu.page() == 0 && !menu.getSlot(0).hasItem() && menu.amount(0) == 0,
                    "One empty page on no matches");
            menu.clickMenuButton(owner, QioMenu.PREVIOUS_CHANNEL);
            h.assertTrue(menu.amount(0) == 12 && !menu.getSlot(1).hasItem() && stock.used() == 58, "Keep the query across tunes");
        }
        // Packed machines cannot be nested. Check their search terms in JEI and use a
        // storable QIO component to exercise the same alias lookup on both dashboards.
        h.assertTrue(stock.insert(ItemVariant.of(Juganism.crafter.asItem()), 1) == 0,
                "A packed Autocrafter cannot be nested in a drive");
        var dashboard = Juganism.QIO.get(Kind.DASHBOARD).asItem();
        h.assertTrue(stock.insert(ItemVariant.of(dashboard), 1) == 1, "Store one dashboard");
        for (var menu : new QioMenu[]{placed, portable}) {
            for (var text : new String[]{"quantum item orchestration", "QIO crafting terminal", "crafting grid"}) {
                menu.search(text);
                h.assertTrue(menu.getSlot(0).getItem().is(dashboard) && !menu.getSlot(1).hasItem(),
                        "Find the Dashboard by family and function with " + text);
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dashboardSortsComponentsBeforePaging(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var stock = QioStorage.get(h.getLevel()).open(mounted(h, owner).channel());
        for (int i = 0; i < 25; i++) stock.insert(named(Items.STICK, "Supply " + (100 + i)), i + 1);
        stock.insert(named(Items.DIRT, "Supply 100"), 1);
        stock.insert(named(Juganism.energyTablet, "Zinc"), 3);
        var terminal = place(h, Kind.DASHBOARD, owner, 3);
        var menu = (QioMenu)terminal.createMenu(1, owner.getInventory(), owner);
        h.assertTrue(menu.sort() == QioMenu.Sort.NAME && menu.pages() == 2 && menu.getSlot(0).getItem().is(Items.DIRT),
                "Tied names use item ID");
        h.assertTrue(menu.clickMenuButton(owner, QioMenu.NEXT) && menu.page() == 1 && menu.amount(0) == 24, "Second page");
        menu.clickMenuButton(owner, QioMenu.REVERSE);
        h.assertTrue(menu.descending() && menu.page() == 0 && menu.getSlot(0).getItem().is(Juganism.energyTablet),
                "Reverse the full list before paging");
        menu.clickMenuButton(owner, QioMenu.TOGGLE);
        h.assertTrue(menu.sort() == QioMenu.Sort.COUNT && menu.descending() && menu.amount(0) == 25, "Most stored first");
        var first = named(Items.STICK, "Supply 100");
        stock.insert(first, 64);
        owner.tickCount = 5;
        menu.broadcastChanges();
        h.assertTrue(menu.amount(0) == 65 && ItemVariant.of(menu.getSlot(0).getItem()).equals(first), "Reorder on quantity change");
        menu.clickMenuButton(owner, QioMenu.REVERSE);
        h.assertTrue(menu.amount(0) == 1 && menu.getSlot(0).getItem().is(Items.DIRT), "Least stored first");
        menu.clickMenuButton(owner, QioMenu.TOGGLE);
        h.assertTrue(menu.sort() == QioMenu.Sort.ID && menu.getSlot(0).getItem().is(Juganism.energyTablet)
                && menu.getSlot(1).getItem().is(Items.DIRT) && menu.amount(2) == 65, "Item ID then variant name");
        menu.clickMenuButton(owner, QioMenu.TOGGLE);
        h.assertTrue(menu.sort() == QioMenu.Sort.MOD && menu.getSlot(0).getItem().is(Juganism.energyTablet), "Group by mod");
        menu.clickMenuButton(owner, QioMenu.REVERSE);
        menu.clickMenuButton(owner, QioMenu.NEXT);
        menu.search("Supply 100");
        h.assertTrue(menu.page() == 0 && menu.pages() == 1 && menu.amount(0) == 1 && menu.amount(1) == 65,
                "Keep both component variants and reset page after filtering");
        menu.clicked(1, 1, ContainerInput.PICKUP, owner);
        h.assertTrue(ItemVariant.of(menu.getCarried()).equals(first) && menu.amount(1) == 64 && stock.amount(first) == 64,
                "Withdraw exactly one of the selected variant");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portableDashboardFollowsTheHolder(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var stock = QioStorage.get(h.getLevel()).open(rack.channel());
        stock.insert(IRON, 90);
        owner.snapTo(owner.position().add(14, 0, 0));
        var portable = new ItemStack(Juganism.portableDashboard);
        owner.setItemInHand(InteractionHand.MAIN_HAND, portable);
        var menu = new QioMenu(2, owner.getInventory(), InteractionHand.MAIN_HAND);
        h.assertTrue(menu.drives() == 1 && menu.used() == 90, "Remote access");
        menu.quickMoveStack(owner, menu.icons + 27 + owner.getInventory().getSelectedSlot());
        h.assertTrue(menu.used() == 90 && menu.stillValid(owner), "Never deposit the active device");
        menu.clicked(0, 1, ContainerInput.PICKUP, owner);
        h.assertTrue(menu.getCarried().is(Items.IRON_INGOT) && stock.used() == 89, "Withdraw one");
        menu.clicked(0, 0, ContainerInput.PICKUP, owner);
        menu.clickMenuButton(owner, QioMenu.PREVIOUS_CHANNEL);
        h.assertTrue(menu.frequency() == 15 && menu.used() == 0 && stock.used() == 90, "New channel");
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        owner.setItemInHand(InteractionHand.OFF_HAND, portable);
        h.assertTrue(!menu.stillValid(owner) && !menu.clickMenuButton(owner, QioMenu.NEXT_CHANNEL), "Stale hand");
        var left = new QioMenu(3, owner.getInventory(), InteractionHand.OFF_HAND);
        h.assertTrue(left.frequency() == 15 && left.clickMenuButton(owner, QioMenu.NEXT_CHANNEL)
                && left.frequency() == 0 && left.used() == 90, "Off-hand and saved frequency");
        owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var friend = TestPlayers.survivor(h);
        friend.setItemInHand(InteractionHand.MAIN_HAND, portable);
        var borrowed = new QioMenu(4, friend.getInventory(), InteractionHand.MAIN_HAND);
        left.clicked(0, 0, ContainerInput.QUICK_MOVE, owner);
        h.assertTrue(borrowed.drives() == 0 && borrowed.used() == 0 && !borrowed.stillValid(owner)
                && stock.used() == 90, "A shared device conveys no access or ownership");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portableDashboardRefreshesWhileOpen(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var stock = QioStorage.get(h.getLevel()).open(rack.channel());
        owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Juganism.portableDashboard));
        var menu = new QioMenu(2, owner.getInventory(), InteractionHand.OFF_HAND);
        stock.insert(IRON, 8);
        owner.tickCount = 1;
        menu.broadcastChanges();
        h.assertTrue(menu.used() == 0, "Wait for the usual five-tick refresh");
        owner.tickCount = 5;
        menu.broadcastChanges();
        h.assertTrue(menu.getSlot(0).getItem().is(Items.IRON_INGOT) && menu.amount(0) == 8,
                "A new item appears without clicking the handheld dashboard");
        stock.extract(IRON, 3);
        owner.tickCount = 10;
        menu.broadcastChanges();
        h.assertTrue(menu.amount(0) == 5 && menu.used() == 5, "External withdrawals update the displayed quantity");
        rack.eject(0);
        owner.tickCount = 15;
        menu.broadcastChanges();
        h.assertTrue(menu.drives() == 0 && menu.used() == 0 && menu.getSlot(0).getItem().isEmpty(),
                "Removing the last drive clears the handheld dashboard");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void onlyRefreshWhenTheVisibleDrivesChange(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var store = QioStorage.get(h.getLevel());
        var view = store.open(rack.channel());
        var other = place(h, Kind.ARRAY, owner, 4);
        other.tune(1);
        other.install(0, drive("base"));
        store.open(other.channel()).insert(IRON, 1);
        h.assertTrue(view.same(store.open(rack.channel())), "Do not rebuild an unrelated dashboard");
        view.insert(IRON, 10);
        var first = store.open(rack.channel());
        h.assertFalse(view.sameTypes(first), "A new type changes the name index");
        first.insert(IRON, 3);
        var next = store.open(rack.channel());
        h.assertTrue(first.sameTypes(next) && !first.same(next), "Existing type can update only its quantity");
        rack.update(h.getLevel());
        var tag = rack.getUpdateTag(h.getLevel().registryAccess());
        h.assertTrue(tag.size() == 1 && tag.getLongOr("bay_lights", 0) == 3, "The public update carries indicator bits only");
        next.extract(IRON, 13);
        h.assertFalse(next.sameTypes(store.open(rack.channel())), "Last withdrawal removes the row");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void privateFrequenciesAndDriveRemoval(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var stranger = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var store = QioStorage.get(h.getLevel());
        var network = store.open(rack.channel());
        h.assertTrue(network.capacity() == 16_000 && network.insert(IRON, 16_020) == 16_000, "Drive item limit");
        var terminal = place(h, Kind.DASHBOARD, owner, 3);
        var other = place(h, Kind.ARRAY, stranger, 4);
        h.assertTrue(!terminal.assign(stranger) && !rack.assign(stranger), "Other player cannot claim an active frequency");
        h.assertTrue(store.open(other.channel()).used() == 0, "Identical frequency numbers are private");
        terminal.tune(1);
        h.assertTrue(store.open(terminal.channel()).used() == 0, "Separate owner frequencies");
        rack.tune(1);
        h.assertTrue(store.open(terminal.channel()).used() == 16_000, "Drives move with the array");
        var disk = rack.eject(0);
        h.assertTrue(!disk.isEmpty() && store.open(terminal.channel()).size() == 0, "Detached drive leaves immediately");
        h.assertTrue(!other.install(0, disk), "No reading another player's disk");
        var copy = disk.copy();
        h.assertTrue(rack.install(2, disk) && disk.isEmpty(), "Reinstall after removal");
        h.assertTrue(rack.install(3, copy), "Simulate a creative copy");
        var restored = store.open(terminal.channel());
        h.assertTrue(restored.size() == 1 && restored.used() == 16_000, "Same serial counted once");
        h.assertTrue(restored.extract(IRON, 20_000) == 16_000 && restored.extract(IRON, 1) == 0, "No second withdrawal");
        h.assertFalse(rack.eject(2).has(Juganism.qioSerial), "An empty ejected disk can be reused");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void distinctNamesAndDriveLimits(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var network = QioStorage.get(h.getLevel()).open(rack.channel());
        for (int i = 0; i < 129; i++) {
            var sample = Items.APPLE.getDefaultInstance();
            sample.set(DataComponents.CUSTOM_NAME, Component.literal("Orchard " + i));
            h.assertTrue(network.insert(ItemVariant.of(sample), 1) == (i < 128 ? 1 : 0), "Named type " + i);
        }
        h.assertTrue(network.space(IRON) == 0 && network.catalog().size() == 128, "Types can fill before items");
        var first = Items.APPLE.getDefaultInstance();
        first.set(DataComponents.CUSTOM_NAME, Component.literal("Orchard 0"));
        var key = ItemVariant.of(first);
        h.assertTrue(network.insert(key, 19) == 19 && network.amount(key) == 20, "Existing types can still stack");
        h.assertTrue(network.extract(key, 20) == 20 && network.insert(IRON, 3) == 3, "Removing a type frees space");
        h.assertTrue(network.insert(ItemVariant.of(drive("base")), 1) == 0, "Refuse recursive storage");
        h.assertTrue(network.insert(ItemVariant.of(Items.SHULKER_BOX), 1) == 0, "Refuse portable containers");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void ledgerAndArrayRoundTrip(GameTestHelper h) {
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        for (int i = 1; i < QioEntity.BAYS; i++) h.assertTrue(rack.install(i, drive("supermassive")), "Drive bay " + i);
        var store = QioStorage.get(level);
        var view = store.open(rack.channel());
        long total = 176_000_016_000L;
        h.assertTrue(view.capacity() == total && view.insert(IRON, total + 1) == total, "Counts above integer range");
        var dashboard = place(h, Kind.DASHBOARD, owner, 3);
        var menu = (QioMenu)dashboard.createMenu(1, owner.getInventory(), owner);
        h.assertTrue(menu.amount(0) == total && menu.used() == total && menu.capacity() == total, "64-bit display");
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var tag = QioStorage.CODEC.encodeStart(ops, store).getOrThrow();
        var saved = rack.saveWithoutMetadata(level.registryAccess());
        rack.leave(level);
        h.assertTrue(store.open(dashboard.channel()).used() == 0, "Unloaded arrays go offline");
        rack.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertTrue(store.open(dashboard.channel()).amount(IRON) == total, "Rack loads its bay references");
        var restored = QioStorage.CODEC.parse(ops, tag).getOrThrow();
        restored.connect(rack);
        h.assertTrue(restored.open(dashboard.channel()).amount(IRON) == total, "Drive ledger loads without narrowing");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void menuMovesActualStacksOnly(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var inventory = player.getInventory();
        var rack = place(h, Kind.ARRAY, player, 2);
        var bays = (QioMenu)rack.createMenu(1, inventory, player);
        inventory.setItem(9, drive("base"));
        bays.quickMoveStack(player, bays.icons);
        h.assertTrue(inventory.getItem(9).isEmpty() && !rack.bay(0).isEmpty(), "Shift-click loads drive");
        var terminal = place(h, Kind.DASHBOARD, player, 3);
        var menu = (QioMenu)terminal.createMenu(2, inventory, player);
        var second = (QioMenu)terminal.createMenu(3, inventory, player);
        inventory.setItem(9, new ItemStack(Items.IRON_INGOT, 60));
        menu.quickMoveStack(player, menu.icons);
        h.assertTrue(menu.amount(0) == 60 && inventory.getItem(9).isEmpty(), "Deposited actual inventory");
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().getCount() == 1 && menu.amount(0) == 59, "Right click withdraws one");
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().isEmpty() && menu.amount(0) == 60, "Put it back");
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Items.DIRT, 64));
        inventory.setItem(12, new ItemStack(Items.IRON_INGOT, 61));
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(menu.amount(0) == 57 && inventory.getItem(12).getCount() == 64, "Only insert what fits");
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(menu.amount(0) == 57, "Full inventory is unchanged");
        player.getAbilities().instabuild = true;
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(menu.amount(0) == 57, "Creative overflow must not delete stock");
        player.getAbilities().instabuild = false;
        second.clickMenuButton(player, QioMenu.TOGGLE);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        second.clicked(0, 0, ContainerInput.PICKUP, player);
        h.assertTrue(second.getCarried().isEmpty() && menu.getCarried().getCount() == 57, "Stale screens cannot duplicate");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void idleNodesFollowLoadedValidDrives(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var level = h.getLevel();
        var store = QioStorage.get(level);
        var rack = place(h, Kind.ARRAY, owner, 2);
        var dashboard = place(h, Kind.DASHBOARD, owner, 3);
        var input = place(h, Kind.IMPORT, owner, 4);
        var output = place(h, Kind.EXPORT, owner, 5);
        output.toggle(); // Running without a filter cannot export.
        h.assertFalse(dashboard.update(level) || input.update(level) || output.update(level), "No mounted drive");
        h.assertTrue(rack.install(11, drive("base")) && rack.update(level)
                && rack.bayLights() == (2L << 33), "Last bay online");
        h.assertTrue(dashboard.update(level) && input.update(level) && output.update(level), "Idle lamps agree");
        rack.leave(level);
        h.assertFalse(dashboard.update(level) || input.update(level) || output.update(level), "Array unloaded");
        rack.join(level);
        rack.tune(1);
        h.assertFalse(dashboard.update(level), "No previous frequency access after retuning");
        rack.tune(-1);
        h.assertTrue(dashboard.update(level), "Reconnected");
        // A duplicate of an empty disk loses its serial's ledger when the original is ejected.
        var second = place(h, Kind.ARRAY, owner, 6);
        h.assertTrue(second.install(0, rack.bay(11).copy()), "Copy points at the same ledger");
        rack.eject(11);
        h.assertFalse(rack.update(level) || rack.bayLights() != 0 || second.update(level)
                || second.bayLights() != 1, "Empty rack clears and stale serial has an offline light");
        h.assertFalse(dashboard.update(level) || store.open(rack.channel()).size() != 0,
                "A stale serial grants neither light nor stock");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void distinctDrivesShareOneAtomicBudget(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var store = QioStorage.get(h.getLevel());
        var other = place(h, Kind.ARRAY, owner, 3);
        h.assertTrue(other.install(1, rack.bay(0).copy()), "Second reference to one ledger");
        var first = store.open(rack.channel());
        h.assertTrue(first.size() == 1 && first.insert(IRON, 15_980) == 15_980
                && first.space(IRON, 64) == 20, "A duplicate serial cannot grant a second budget");
        h.assertTrue(other.install(11, drive("base")) && rack.install(9, other.bay(11).copy()), "Second distinct disk");
        var view = store.open(rack.channel());
        h.assertTrue(view.size() == 2 && view.space(IRON, 64) == 64 && view.space(IRON) == 16_020
                && view.capacity() == 32_000 && !view.full(), "Slots may span drives but not aliases");
        var gold = ItemVariant.of(Items.GOLD_INGOT);
        var pay = Map.of(IRON, 15L);
        var fits = Map.of(gold, 16_035L);
        h.assertTrue(view.exchange(pay, Map.of(gold, 16_036L), true) == QioStorage.Exchange.FULL
                && view.exchange(pay, fits, false) == QioStorage.Exchange.OK
                && !view.contains(gold) && view.amount(IRON) == 15_980, "Failed and simulated jobs leave no changes");
        h.assertTrue(view.exchange(pay, fits, true) == QioStorage.Exchange.OK
                && view.full() && view.contains(gold) && view.amount(gold) == 16_035
                && view.used() == view.capacity(), "A real job can reuse the slots it freed");
        h.assertTrue(view.extract(gold, 3) == 3 && !view.full() && view.space(IRON, 64) == 3,
                "Room is live in the same view");
        h.succeed();
    }

    private static Container barrel(GameTestHelper h, BlockPos pos) {
        h.getLevel().setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        return (Container)h.getLevel().getBlockEntity(pos);
    }

    private static void fill(Container barrel) {
        for (int i = 0; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.STONE, 64));
    }

    @GameTest(structure = ROOM)
    public void transporterExportsKeepExactComponentsAndRespectEveryTier(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var stock = QioStorage.get(world).open(mounted(h, owner).channel());
        var marked = named(Items.IRON_INGOT, "Batch 24");
        stock.insert(marked, 123);
        stock.insert(IRON, 7);
        var bus = place(h, Kind.EXPORT, owner, 5);
        bus.copyFilter(marked.toStack());
        bus.toggle();
        var pipe = bus.getBlockPos().south();
        var target = barrel(h, pipe.south());
        world.setBlockAndUpdate(pipe, Juganism.TRANSPORTERS.getFirst().defaultBlockState());
        h.assertTrue(ItemPipeBlock.connectsTo(world, pipe, Direction.NORTH, bus.getBlockState())
                && !ItemPipeBlock.connectsTo(world, pipe, Direction.SOUTH, bus.getBlockState())
                && !ItemPipeBlock.connectsTo(world, pipe, Direction.NORTH, Juganism.QIO.get(Kind.IMPORT).defaultBlockState())
                && ItemStorage.SIDED.find(world, bus.getBlockPos(), Direction.SOUTH) == null,
                "Only the outlet draws a connection and no private stock is exposed for pulling");
        world.setBlockAndUpdate(bus.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(bus.update(world) && target.isEmpty() && stock.used() == 130, "Power pauses the exporter");
        world.setBlockAndUpdate(bus.getBlockPos().above(), Blocks.AIR.defaultBlockState());
        int sent = 0;
        int[] caps = {1, 16, 32, 64};
        for (int i = 0; i < caps.length; i++) {
            world.setBlockAndUpdate(pipe, Juganism.TRANSPORTERS.get(i).defaultBlockState());
            sent += caps[i];
            h.assertTrue(bus.update(world) && target.getItem(0).getCount() == caps[i] && marked.matches(target.getItem(0))
                    && stock.amount(marked) == 123 - sent && stock.amount(IRON) == 7, "Transporter limit " + caps[i]);
            target.clearContent();
        }
        fill(target);
        target.setItem(0, marked.toStack(62));
        h.assertTrue(bus.update(world) && target.getItem(0).getCount() == 64 && stock.amount(marked) == 8
                && bus.update(world) && stock.amount(marked) == 8, "Pay only for space available");
        target.clearContent();
        h.assertTrue(bus.update(world) && bus.update(world) && target.countItem(Items.IRON_INGOT) == 8
                && stock.used() == 7 && stock.amount(IRON) == 7, "Plain ingots never replace a missing named batch");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void transporterRoundRobinOnlyAdvancesOnCommittedDelivery(GameTestHelper h) {
        var world = h.getLevel();
        var regs = world.registryAccess();
        var owner = TestPlayers.survivor(h);
        var rack = mounted(h, owner);
        var stock = QioStorage.get(world).open(rack.channel());
        stock.insert(IRON, 300);
        var importer = place(h, Kind.IMPORT, owner, 4);
        var invalid = new QioMenu(8, owner.getInventory(), Kind.IMPORT, importer);
        h.assertFalse(invalid.clickMenuButton(owner, QioMenu.ROUND_ROBIN), "Only exporters rotate");
        var bus = place(h, Kind.EXPORT, owner, 5);
        var pipe = bus.getBlockPos().south();
        var a = barrel(h, pipe.west());
        var b = barrel(h, pipe.east());
        world.setBlockAndUpdate(pipe, Juganism.TRANSPORTERS.getLast().defaultBlockState());
        bus.copyFilter(IRON.toStack());
        bus.toggle();
        var menu = new QioMenu(9, owner.getInventory(), Kind.EXPORT, bus);
        var old = bus.saveWithoutMetadata(regs);
        h.assertTrue(!menu.roundRobin() && bus.update(world) && bus.update(world)
                && (a.countItem(Items.IRON_INGOT) == 128 || b.countItem(Items.IRON_INGOT) == 128)
                && stock.used() == 172, "A legacy device keeps the first destination");
        a.clearContent();
        b.clearContent();
        h.assertTrue(!menu.clickMenuButton(TestPlayers.mock(h), QioMenu.ROUND_ROBIN)
                && menu.clickMenuButton(owner, QioMenu.ROUND_ROBIN) && menu.roundRobin() && menu.toggled(),
                "Only the owner can enable rotation without changing the run switch");
        h.assertTrue(bus.update(world) && stock.used() == 108, "First rotating batch");
        var first = a.isEmpty() ? b : a;
        var second = a.isEmpty() ? a : b;
        h.assertTrue(first.countItem(Items.IRON_INGOT) == 64 && second.isEmpty(), "One initial recipient");
        fill(first);
        fill(second);
        h.assertTrue(bus.update(world) && stock.used() == 108, "Blocked route retains the next turn");
        var saved = bus.saveWithoutMetadata(regs);
        bus.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, old));
        h.assertTrue(!bus.roundRobin() && bus.running(), "Old saves default to fixed order");
        bus.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        first.clearContent();
        second.clearContent();
        rack.leave(world);
        h.assertTrue(!bus.update(world) && stock.used() == 108 && first.isEmpty() && second.isEmpty(),
                "Offline drives cannot be spent");
        rack.join(world);
        h.assertTrue(bus.roundRobin() && bus.update(world) && second.countItem(Items.IRON_INGOT) == 64
                && first.isEmpty() && stock.used() == 44, "Restart and reconnect retain the next recipient");
        h.assertTrue(bus.update(world) && first.countItem(Items.IRON_INGOT) == 44 && stock.used() == 0,
                "The final short stack returns to the first branch");
        bus.copyFilter(IRON.toStack());
        h.assertTrue(!bus.running() && bus.roundRobin() && bus.saveWithoutMetadata(regs).getIntOr("turn", -1) == 0,
                "New samples reset the turn and pause without erasing the setting");
        h.succeed();
    }

    @GameTest(structure = "jugcraft-test:tatterlace_arena")
    public void exporterRechecksClaimAcrossCachedTransporter(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var other = TestPlayers.mock(h);
        var stock = QioStorage.get(world).open(mounted(h, owner).channel());
        stock.insert(IRON, 150);
        var origin = h.absolutePos(new BlockPos(3, 3, 8));
        var edge = new BlockPos(origin.getX() | 15, origin.getY(), origin.getZ());
        world.setBlockAndUpdate(edge.west(), Juganism.QIO.get(Kind.EXPORT).defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        var bus = (QioEntity)world.getBlockEntity(edge.west());
        h.assertTrue(bus.assign(owner), "Own the outlet");
        bus.copyFilter(IRON.toStack());
        bus.toggle();
        world.setBlockAndUpdate(edge, Juganism.TRANSPORTERS.getLast().defaultBlockState());
        var target = barrel(h, edge.east());
        h.assertTrue(bus.update(world) && target.countItem(Items.IRON_INGOT) == 64 && stock.used() == 86, "Warm route");
        var land = LandRegistry.get(world.getServer());
        var book = Ledger.get(world.getServer()).book();
        var key = LandRegistry.keyOf(edge.east());
        land.assign(book, key, book.account(other.getUUID(), "OutletPlot"), 0);
        try {
            h.assertTrue(bus.update(world) && target.countItem(Items.IRON_INGOT) == 64 && stock.used() == 86,
                    "A newly claimed destination cannot receive through a cached network");
        } finally {
            land.abandon(other, book, key, true, 0);
        }
        h.assertTrue(bus.update(world) && target.countItem(Items.IRON_INGOT) == 128 && stock.used() == 22,
                "The line recovers after access is restored");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void exporterWaitsAtAnUnloadedBorder(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var stock = QioStorage.get(world).open(mounted(h, owner).channel());
        stock.insert(IRON, 11);
        var origin = h.absolutePos(new BlockPos(4, 3, 4));
        var edge = new BlockPos(origin.getX() | 15, world.getMaxY() - 9, (origin.getZ() & ~15) + 8);
        for (int i = 0; i < 64 && world.hasChunkAt(edge.east()); i++) edge = edge.east(16);
        h.assertTrue(world.hasChunkAt(edge) && !world.hasChunkAt(edge.east()), "Find unloaded neighbor");
        var local = world.getChunkAt(edge);
        var state = Juganism.QIO.get(Kind.EXPORT).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        int flags = Block.UPDATE_SKIP_ON_PLACE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;
        var old = local.getBlockState(edge);
        var second = local.getBlockState(edge.west());
        var third = local.getBlockState(edge.west(2));
        h.assertTrue(old.isAir() && second.isAir() && third.isAir(), "Empty cells high above the test");
        try {
            local.setBlockState(edge, state, flags);
            var direct = (QioEntity)world.getBlockEntity(edge);
            h.assertTrue(direct.assign(owner), "Own boundary outlet");
            direct.copyFilter(IRON.toStack());
            direct.toggle();
            h.assertTrue(direct.update(world) && !world.hasChunkAt(edge.east()) && stock.used() == 11,
                    "Probing for power or an adjacent outlet cannot load terrain");
            local.setBlockState(edge, Juganism.TRANSPORTERS.getLast().defaultBlockState(), flags);
            local.setBlockState(edge.west(), Juganism.TRANSPORTERS.getLast().defaultBlockState(), flags);
            local.setBlockState(edge.west(2), state, flags);
            var bus = (QioEntity)world.getBlockEntity(edge.west(2));
            h.assertTrue(bus.assign(owner), "Own line source");
            bus.copyFilter(IRON.toStack());
            bus.toggle();
            h.assertTrue(bus.update(world) && !world.hasChunkAt(edge.east()) && stock.used() == 11,
                    "Transport to an unloaded endpoint waits without debiting");
            var remote = world.getChunkAt(edge.east()); // Only the fixture loads the destination.
            var previous = remote.getBlockState(edge.east());
            h.assertTrue(previous.isAir(), "Clear receiving cell");
            try {
                remote.setBlockState(edge.east(), Blocks.BARREL.defaultBlockState(), flags);
                var target = (Container)world.getBlockEntity(edge.east());
                h.assertTrue(bus.update(world) && target.countItem(Items.IRON_INGOT) == 11 && stock.used() == 0,
                        "The unchanged network resumes when the destination loads");
            } finally {
                remote.setBlockState(edge.east(), previous, flags);
            }
        } finally {
            local.setBlockState(edge, old, flags);
            local.setBlockState(edge.west(), second, flags);
            local.setBlockState(edge.west(2), third, flags);
            ItemNetworks.invalidate(world);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void transferAndRedstone(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var level = h.getLevel();
        var rack = mounted(h, owner);
        var input = place(h, Kind.IMPORT, owner, 3);
        var output = place(h, Kind.EXPORT, owner, 4);
        var signal = place(h, Kind.SENSOR, owner, 5);
        var start = input.getBlockPos().south();
        var end = output.getBlockPos().south();
        level.setBlockAndUpdate(start, Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(end, Blocks.BARREL.defaultBlockState());
        var from = (Container)level.getBlockEntity(start);
        var to = (Container)level.getBlockEntity(end);
        from.setItem(0, new ItemStack(Items.IRON_INGOT, 32));
        var view = QioStorage.get(level).open(rack.channel());
        view.insert(IRON, 15_990);
        input.update(level);
        h.assertTrue(from.getItem(0).getCount() == 32, "Bus starts paused");
        input.toggle();
        input.update(level);
        h.assertTrue(from.getItem(0).getCount() == 22 && view.used() == 16_000, "Limited by remaining drive capacity");
        h.assertTrue(input.update(level) && from.getItem(0).getCount() == 22, "Full drives leave the source alone");
        output.copyFilter(Items.GOLD_INGOT.getDefaultInstance());
        output.toggle();
        h.assertTrue(output.update(level) && to.isEmpty() && view.used() == 16_000, "Missing exports stay online");
        signal.copyFilter(IRON.toStack());
        signal.threshold(16_000);
        signal.update(level);
        h.assertTrue(signal.emitting(), "Threshold met");
        output.copyFilter(IRON.toStack());
        output.toggle();
        for (int i = 0; i < to.getContainerSize(); i++) to.setItem(i, new ItemStack(Items.DIRT, 64));
        output.update(level);
        h.assertTrue(view.used() == 16_000, "Blocked output keeps stock");
        to.setItem(2, new ItemStack(Items.IRON_INGOT, 62));
        output.update(level);
        h.assertTrue(view.used() == 15_998 && to.getItem(2).getCount() == 64, "Partial export");
        signal.update(level);
        h.assertFalse(signal.emitting(), "Threshold lost");
        signal.toggle();
        signal.update(level);
        h.assertTrue(signal.emitting(), "Inverted sensor");
        input.update(level);
        h.assertTrue(view.used() == 16_000 && from.getItem(0).getCount() == 20, "Importer wakes when space returns");
        view.extract(IRON, 2);
        level.setBlockAndUpdate(input.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        input.update(level);
        h.assertTrue(view.used() == 15_998, "Powered importer pauses");
        h.succeed();
    }
}
