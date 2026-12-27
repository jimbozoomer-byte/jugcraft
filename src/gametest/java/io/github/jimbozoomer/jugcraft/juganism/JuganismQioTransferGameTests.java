package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.juganism.QioTransfer.Request;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismQioGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.QioMenu.*;

public final class JuganismQioTransferGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final Identifier PLANKS = Identifier.withDefaultNamespace("oak_planks");
    private static final Identifier CIRCUIT = Jugcraft.id("juganism/control_circuit/advanced");
    private static final ItemVariant LOG = ItemVariant.of(Items.OAK_LOG);

    private static QioMenu open(GameTestHelper h, ServerPlayer player) {
        player.getInventory().clearContent();
        mounted(h, player);
        player.openMenu(place(h, Kind.DASHBOARD, player, 3));
        return (QioMenu)player.containerMenu;
    }

    private static Request request(QioMenu menu, Identifier recipe, boolean maximum) {
        return new Request(menu.containerId, menu.tab(), menu.frequency(), recipe, maximum);
    }

    @GameTest(structure = ROOM)
    public void fillShapedGridAcrossAllThreeSources(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = open(h, player);
        var view = menu.stock();
        var alloy = ItemVariant.of(item("infused_alloy"));
        var circuit = ItemVariant.of(item("basic_circuit"));
        view.insert(alloy, 5);
        view.insert(circuit, 1);
        player.getInventory().setItem(10, circuit.toStack(5));
        menu.getSlot(GRID + 8).set(alloy.toStack(2));
        h.assertTrue(QioTransfer.transfer(player, request(menu, CIRCUIT, true)), "Fill advanced circuits");
        h.assertTrue(menu.getSlot(RESULT).getItem().is(item("advanced_circuit").getItem())
                && menu.getSlot(GRID).getItem().getCount() == 3 && menu.getSlot(GRID + 1).getItem().getCount() == 3
                && menu.getSlot(GRID + 2).getItem().getCount() == 3 && !menu.getSlot(GRID + 8).hasItem(),
                "Only three complete recipes fit");
        h.assertTrue(view.amount(alloy) == 1 && view.amount(circuit) == 0
                && player.getInventory().countItem(circuit.getItem()) == 3, "Grid first, drive second, inventory last");
        player.closeContainer();
        h.assertTrue(player.getInventory().countItem(alloy.getItem()) == 6
                && player.getInventory().countItem(circuit.getItem()) == 6
                && player.getInventory().countItem(item("advanced_circuit").getItem()) == 0, "No output awarded");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void impossibleAndStaleTransfersChangeNothing(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = open(h, player);
        var view = menu.stock();
        var old = request(menu, PLANKS, false);
        view.insert(LOG, 8);
        menu.clickMenuButton(player, TAB + 1);
        h.assertTrue(!QioTransfer.transfer(player, old), "Unexpected tab");
        var request = request(menu, PLANKS, false);
        menu.clickMenuButton(player, NEXT_CHANNEL);
        h.assertTrue(!QioTransfer.transfer(player, request), "Other channel");
        menu.clickMenuButton(player, PREVIOUS_CHANNEL);
        menu.setCarried(new ItemStack(Items.PAPER));
        h.assertTrue(!QioTransfer.transfer(player, request), "Busy cursor");
        menu.setCarried(ItemStack.EMPTY);
        h.assertTrue(!QioTransfer.transfer(player, request(menu, CIRCUIT, true))
                && !QioTransfer.transfer(player, request(menu, Jugcraft.id("no_such_recipe"), false))
                && !QioTransfer.transfer(player, request(menu, Identifier.withDefaultNamespace("iron_ingot_from_smelting_iron_ore"), false))
                && !menu.getSlot(GRID).hasItem() && !menu.getSlot(RESULT).hasItem()
                && view.amount(LOG) == 8, "Missing ingredients and invalid recipes");
        player.closeContainer();
        h.assertTrue(!QioTransfer.transfer(player, request), "Closed dashboard");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void namedStacksAreNeverAutomaticIngredients(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = open(h, player);
        var view = menu.stock();
        var log = LOG.toStack();
        log.set(DataComponents.CUSTOM_NAME, Component.literal("Keep"));
        var named = ItemVariant.of(log);
        view.insert(named, 2);
        player.getInventory().setItem(12, log.copy());
        h.assertTrue(!QioTransfer.transfer(player, request(menu, PLANKS, false)), "Do not use named items");
        view.insert(LOG, 70);
        h.assertTrue(QioTransfer.transfer(player, request(menu, PLANKS, true))
                && view.amount(LOG) == 6 && view.amount(named) == 2
                && menu.getSlot(GRID).getItem().getCount() == 64
                && menu.getSlot(RESULT).getItem().is(Items.OAK_PLANKS)
                && ItemVariant.of(player.getInventory().getItem(12)).equals(named), "64 plain items");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void clearOldGridOnlyWhenAllLeftoversFit(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var menu = open(h, player);
        var view = menu.stock();
        view.insert(LOG, view.capacity());
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        var spare = ItemVariant.of(Items.AMETHYST_SHARD);
        menu.getSlot(GRID + 7).set(spare.toStack(2));
        var order = request(menu, PLANKS, false);
        h.assertTrue(!QioTransfer.transfer(player, order) && view.amount(LOG) == view.capacity()
                && view.amount(spare) == 0 && menu.getSlot(GRID + 7).getItem().getCount() == 2,
                "A one-log withdrawal leaves too little space for two spare shards");
        view.extract(LOG, 1);
        h.assertTrue(QioTransfer.transfer(player, order) && view.amount(spare) == 2
                && view.amount(LOG) == view.capacity() - 2 && menu.getSlot(GRID).getItem().is(Items.OAK_LOG)
                && !menu.getSlot(GRID + 7).hasItem(), "Reuse newly free space atomically");
        h.succeed();
    }
}
