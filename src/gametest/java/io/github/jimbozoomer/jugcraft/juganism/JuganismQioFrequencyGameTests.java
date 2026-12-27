package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismQioGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.QioFrequencies.*;
import static io.github.jimbozoomer.jugcraft.juganism.QioMenu.*;

public final class JuganismQioFrequencyGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    @GameTest(structure = ROOM)
    public void sameNumberDifferentOwnerAndStaleRename(GameTestHelper h) {
        var a = TestPlayers.survivor(h);
        var b = TestPlayers.survivor(h);
        var shelf = mounted(h, a);
        var drive = QioStorage.get(h.getLevel()).open(shelf.channel());
        drive.insert(ItemVariant.of(Items.OAK_LOG), 8_000);
        a.openMenu(place(h, Kind.DASHBOARD, a, 3));
        b.openMenu(place(h, Kind.DASHBOARD, b, 4));
        var first = (QioMenu)a.containerMenu;
        var second = (QioMenu)b.containerMenu;
        int id = first.containerId;
        h.assertTrue(first.clickMenuButton(a, DIRECTORY) && first.usage(0) == 50 && first.usage(1) == -1,
                "Half full and unmounted frequencies are different");
        h.assertTrue(second.clickMenuButton(b, DIRECTORY) && second.usage(0) == -1,
                "Other owner's drives stay private");
        h.assertTrue(rename(a, new Rename(id, 0, " Oak yard ")) && label(a, 0).equals("Oak yard")
                && label(b, 0).isEmpty(), "Trim and keep labels private");
        h.assertTrue(!rename(a, new Rename(id, 0, "Untrusted\nText"))
                && !rename(a, new Rename(id, 0, "12345678901234567"))
                && !rename(a, new Rename(id + 1, 0, "Wrong window"))
                && !first.clickMenuButton(a, TUNE + 16), "Reject invalid or stale requests");
        first.clickMenuButton(a, REFILL);
        h.assertTrue(first.clickMenuButton(a, TUNE + 15) && !first.refill() && first.frequency() == 15,
                "Switch directly without arming refill");
        h.assertTrue(!rename(a, new Rename(id, 0, "Late packet")) && label(a, 0).equals("Oak yard"),
                "An old request cannot rename the previous channel");
        h.assertTrue(rename(a, new Rename(id, 15, "Furnace")) && label(a, 15).equals("Furnace"),
                "Name the last frequency without filling intervening names");
        a.closeContainer();
        h.assertTrue(!rename(a, new Rename(id, 15, "Closed")), "No rename after closing");
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Juganism.portableDashboard));
        Juganism.portableDashboard.use(a.level(), a, InteractionHand.MAIN_HAND);
        var portable = (QioMenu)a.containerMenu;
        portable.clickMenuButton(a, TUNE + 15);
        h.assertTrue(label(a, portable.frequency()).equals("Furnace") &&
                rename(a, new Rename(portable.containerId, 15, "")) && label(a, 15).isEmpty()
                && label(a, 0).equals("Oak yard"), "Portable dashboard sees and clears one label");
        portable.clickMenuButton(a, TUNE);
        h.assertTrue(portable.used() == 8_000 && drive.amount(ItemVariant.of(Items.OAK_LOG)) == 8_000,
                "Selecting and naming a frequency never moves its contents");
        a.closeContainer();
        b.closeContainer();
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void retuningBusStopsTransfersAndKeepsFilter(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var bus = place(h, Kind.EXPORT, player, 3);
        bus.copyFilter(new ItemStack(Items.APPLE));
        player.openMenu(bus);
        var menu = (QioMenu)player.containerMenu;
        menu.clickMenuButton(player, TOGGLE);
        menu.setCarried(new ItemStack(Items.STICK));
        h.assertTrue(!menu.clickMenuButton(player, TUNE + 3)
                && bus.channel().number() == 0 && bus.running(), "Occupied cursor cannot retune");
        menu.setCarried(ItemStack.EMPTY);
        h.assertTrue(menu.clickMenuButton(player, TUNE + 3) && bus.channel().number() == 3
                && !bus.running() && menu.getSlot(0).getItem().is(Items.APPLE), "Review the same filter before restarting");
        player.closeContainer();
        h.succeed();
    }
}
