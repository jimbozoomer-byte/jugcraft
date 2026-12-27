package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.crafting.CraftingChoices;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismQioGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.QioMenu.*;

public final class JuganismQioCraftingGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final ItemVariant LOG = ItemVariant.of(Items.OAK_LOG);

    private static QioMenu dashboard(GameTestHelper h, ServerPlayer player) {
        player.openMenu(place(h, Kind.DASHBOARD, player, 3));
        h.assertTrue(player.containerMenu instanceof QioMenu, "Open a placed dashboard");
        return (QioMenu)player.containerMenu;
    }

    private static void put(ServerPlayer player, int cell, ItemStack stack) {
        var menu = player.containerMenu;
        if (!menu.getCarried().isEmpty()) throw new AssertionError("Cursor occupied before cell " + cell);
        menu.setCarried(stack);
        menu.clicked(GRID + cell, 0, ContainerInput.PICKUP, player);
        if (!menu.getCarried().isEmpty()) throw new AssertionError("Failed to place ingredient in cell " + cell);
    }

    @GameTest(structure = ROOM)
    public void tabsKeepSeparateInputsAndReturnAllOnClose(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = dashboard(h, player);
        h.assertTrue(menu.tab() == 0 && !menu.refill() && menu.slots.size() == RESULT + 1,
                "Start on the first grid with restocking off and only one visible result");
        put(player, 8, LOG.toStack(2));
        h.assertTrue(menu.getSlot(RESULT).getItem().is(Items.OAK_PLANKS), "First tab has a recipe");
        h.assertTrue(menu.clickMenuButton(player, TAB + 1) && menu.tab() == 1
                && !menu.getSlot(GRID + 8).hasItem() && !menu.getSlot(RESULT).hasItem(), "No stale preview");
        put(player, 8, new ItemStack(Items.SPRUCE_LOG, 3));
        menu.clickMenuButton(player, TAB + 2);
        put(player, 0, new ItemStack(Items.BIRCH_LOG, 4));
        menu.clickMenuButton(player, TAB);
        h.assertTrue(menu.tab() == 0 && menu.getSlot(GRID + 8).getItem().getCount() == 2
                && !menu.getSlot(GRID).hasItem(), "Switching back restores the exact positions");
        menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().is(Items.OAK_PLANKS) && menu.getCarried().getCount() == 4
                && menu.getSlot(GRID + 8).getItem().getCount() == 1, "One real craft from the selected tab");
        h.assertTrue(!menu.clickMenuButton(player, TAB + 2) && menu.tab() == 0, "Cannot switch with a full cursor");
        player.closeContainer();
        var inv = player.getInventory();
        h.assertTrue(inv.countItem(Items.OAK_LOG) == 1 && inv.countItem(Items.SPRUCE_LOG) == 3
                && inv.countItem(Items.BIRCH_LOG) == 4 && inv.countItem(Items.OAK_PLANKS) == 4
                && inv.countItem(Items.SPRUCE_PLANKS) == 0 && inv.countItem(Items.BIRCH_PLANKS) == 0,
                "Closing returns cursor and three grids exactly once, never a preview");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void shiftCraftStopsAtOneStackWithRefillEnabled(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var stock = QioStorage.get(h.getLevel()).open(mounted(h, player).channel());
        stock.insert(LOG, 32);
        var menu = dashboard(h, player);
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        menu.clicked(GRID, 0, ContainerInput.PICKUP, player);
        h.assertTrue(stock.amount(LOG) == 31 && menu.getSlot(GRID).getItem().getCount() == 1, "Withdraw one real log");
        menu.clickMenuButton(player, REFILL);
        menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(player.getInventory().countItem(Items.OAK_PLANKS) == 64 && menu.getCarried().isEmpty(),
                "Shift-click crafts one stack even with more logs available");
        h.assertTrue(stock.amount(LOG) == 15 && menu.amount(0) == 15 && menu.getSlot(GRID).getItem().getCount() == 1,
                "Sixteen consumed logs and one reserved in the grid");
        menu.clicked(GRID, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(!menu.getSlot(RESULT).hasItem() && !menu.getSlot(GRID).hasItem()
                && player.getInventory().countItem(Items.OAK_LOG) == 1 && stock.amount(LOG) == 15,
                "Shift-click returns the real input to the player without restocking it");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void shiftCraftRequiresRoomForEachWholeRecipe(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = dashboard(h, player);
        put(player, 0, LOG.toStack(3));
        var inv = player.getInventory();
        for (int i = 0; i < 36; i++) inv.setItem(i, new ItemStack(Items.DIRT, 64));
        inv.setItem(12, new ItemStack(Items.OAK_PLANKS, 61));
        menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(inv.countItem(Items.OAK_PLANKS) == 61 && menu.getSlot(GRID).getItem().getCount() == 3,
                "Three free spaces cannot take four planks");
        inv.setItem(13, new ItemStack(Items.OAK_PLANKS, 62));
        menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(inv.countItem(Items.OAK_PLANKS) == 127 && menu.getSlot(GRID).getItem().getCount() == 2
                && menu.getSlot(RESULT).hasItem() && menu.getCarried().isEmpty(),
                "Split five free spaces across two stacks, craft once and retain both remaining logs");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sendGridLeavesOverflowAndHiddenInputsAlone(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var stock = QioStorage.get(h.getLevel()).open(mounted(h, player).channel());
        stock.insert(LOG, stock.capacity() - 2);
        var menu = dashboard(h, player);
        put(player, 0, LOG.toStack(3));
        menu.clickMenuButton(player, TAB + 1);
        put(player, 0, LOG.toStack(5));
        menu.clickMenuButton(player, SEND_GRID);
        h.assertTrue(stock.used() == stock.capacity() && menu.getSlot(GRID).getItem().getCount() == 3
                && menu.getSlot(RESULT).hasItem(), "Only the two logs that fit were stored");
        stock.extract(LOG, 3);
        menu.clickMenuButton(player, SEND_GRID);
        h.assertTrue(!menu.getSlot(GRID).hasItem() && !menu.getSlot(RESULT).hasItem()
                && stock.amount(LOG) == stock.capacity(), "Successful send clears both input and output");
        menu.clickMenuButton(player, TAB);
        h.assertTrue(menu.getSlot(GRID).getItem().getCount() == 3, "Sending material never reaches the other grids");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void takeBackWorksOfflineAndKeepsOverflowOnTheActiveTab(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = dashboard(h, player);
        put(player, 0, new ItemStack(Items.SPRUCE_LOG, 3));
        menu.clickMenuButton(player, TAB + 1);
        put(player, 8, LOG.toStack(7));
        var inventory = player.getInventory();
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Items.DIRT, 64));
        inventory.setItem(1, LOG.toStack(61));
        h.assertTrue(menu.clickMenuButton(player, RETURN_GRID) && inventory.countItem(Items.OAK_LOG) == 64
                && menu.getSlot(GRID + 8).getItem().getCount() == 4 && menu.getSlot(RESULT).hasItem(),
                "Only the three that fit should move");
        inventory.setItem(4, ItemStack.EMPTY);
        menu.clickMenuButton(player, RETURN_GRID);
        h.assertTrue(inventory.countItem(Items.OAK_LOG) == 68 && !menu.getSlot(GRID + 8).hasItem()
                && !menu.getSlot(RESULT).hasItem(), "Returning ingredients clears the recipe without crafting");
        menu.clickMenuButton(player, TAB);
        h.assertTrue(menu.getSlot(GRID).getItem().getCount() == 3 && inventory.countItem(Items.SPRUCE_LOG) == 0,
                "Preserve the recipe on the other tab");
        player.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void refillRequiresIdenticalComponents(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var stock = QioStorage.get(h.getLevel()).open(mounted(h, player).channel());
        var named = LOG.toStack();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Orchard pole"));
        var special = ItemVariant.of(named);
        stock.insert(LOG, 10);
        stock.insert(special, 1);
        var menu = dashboard(h, player);
        put(player, 4, named);
        menu.clickMenuButton(player, REFILL);
        menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
        h.assertTrue(ItemVariant.of(menu.getSlot(GRID + 4).getItem()).equals(special)
                && stock.amount(special) == 0 && stock.amount(LOG) == 10, "Use the exact named log");
        menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().is(Items.OAK_PLANKS) && menu.getCarried().getCount() == 8
                && !menu.getSlot(GRID + 4).hasItem() && !menu.getSlot(RESULT).hasItem() && stock.amount(LOG) == 10,
                "Do not silently substitute a plain log when the named supply runs out");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void refillPreservesCakeBuckets(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var stock = QioStorage.get(h.getLevel()).open(mounted(h, player).channel());
        var milk = ItemVariant.of(Items.MILK_BUCKET);
        h.assertTrue(stock.insert(milk, 3) == 3, "Stored spare milk");
        stock.insert(ItemVariant.of(Items.WHEAT), 3);
        var menu = dashboard(h, player);
        for (int i = 0; i < 3; i++) {
            put(player, i, milk.toStack());
            put(player, 3 + i, new ItemStack(i == 1 ? Items.EGG : Items.SUGAR));
            put(player, 6 + i, new ItemStack(Items.WHEAT));
        }
        menu.clickMenuButton(player, REFILL);
        menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
        h.assertTrue(menu.getCarried().is(Items.CAKE) && !menu.getSlot(RESULT).hasItem() && stock.amount(milk) == 3
                && stock.used() == 3, "Restock wheat only, keep all spare milk on the drive");
        for (int i = 0; i < 3; i++) {
            h.assertTrue(menu.getSlot(GRID + i).getItem().is(Items.BUCKET)
                    && !menu.getSlot(GRID + 3 + i).hasItem() && menu.getSlot(GRID + 6 + i).getItem().is(Items.WHEAT),
                    "Each returned bucket takes precedence over refill");
        }
        player.closeContainer();
        h.assertTrue(player.getInventory().countItem(Items.BUCKET) == 3 && player.getInventory().countItem(Items.CAKE) == 1
                && player.getInventory().countItem(Items.WHEAT) == 3, "Keep all remainders and replenished ingredients");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portableRespectsChannelChangesAndLosingTheHandset(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var store = QioStorage.get(h.getLevel());
        var first = store.open(mounted(h, player).channel());
        var rack = place(h, Kind.ARRAY, player, 4);
        rack.tune(1);
        rack.install(0, drive("base"));
        var second = store.open(rack.channel());
        first.insert(LOG, 6);
        second.insert(LOG, 5);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Juganism.portableDashboard));
        Juganism.portableDashboard.use(h.getLevel(), player, InteractionHand.OFF_HAND);
        var menu = (QioMenu)player.containerMenu;
        put(player, 1, LOG.toStack());
        menu.clickMenuButton(player, REFILL);
        menu.clickMenuButton(player, NEXT_CHANNEL);
        h.assertTrue(!menu.refill() && menu.frequency() == 1, "Switching channels requires a fresh refill opt-in");
        menu.clickMenuButton(player, REFILL);
        menu.clicked(RESULT, 0, ContainerInput.PICKUP, player);
        h.assertTrue(first.amount(LOG) == 6 && second.amount(LOG) == 4 && menu.getSlot(GRID + 1).hasItem(),
                "Only the selected channel supplies the remote grid");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(!menu.clickMenuButton(player, SEND_GRID) && second.amount(LOG) == 4
                && player.getInventory().countItem(Items.OAK_PLANKS) == 0, "Stale handset cannot craft or store");
        player.closeContainer();
        h.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 1 && player.getInventory().countItem(Items.OAK_PLANKS) == 4,
                "Losing the portable device still returns inputs and the player's cursor");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void dashboardHonorsSelectedRecipe(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = dashboard(h, player);
        for (int i = 0; i < 9; i++) put(player, i, new ItemStack(Items.CARROT, 2));
        var grid = CraftingChoices.grid(menu);
        h.assertTrue(grid != null && grid.slot() == RESULT, "QIO exposes the active result to crafting choices");
        var crate = Jugcraft.id("carrot_crate");
        boolean chosen = CraftingChoices.select(player, menu.containerId, CraftingChoices.state(grid.result()).revision(), crate);
        if (!JugcraftConfig.isFeatureEnabled("agriculture")) {
            h.assertTrue(!chosen && !grid.result().getItem(0).is(BuiltInRegistries.ITEM.getValue(crate)),
                    "A client cannot select the disabled farm crate on a machines-only server");
            for (int i = 0; i < 9; i++) {
                var stack = grid.inputs().getItem(i);
                h.assertTrue(stack.is(Items.CARROT) && stack.getCount() == 2, "Rejected selection keeps every carrot");
            }
            h.succeed();
            return;
        }
        h.assertTrue(chosen, "Select one of several recipes for nine carrots");
        menu.clicked(RESULT, 0, ContainerInput.QUICK_MOVE, player);
        h.assertTrue(player.getInventory().countItem(BuiltInRegistries.ITEM.getValue(crate)) == 2 && grid.inputs().isEmpty(),
                "Shift-crafting respects the chosen recipe throughout the batch");
        h.succeed();
    }
}
