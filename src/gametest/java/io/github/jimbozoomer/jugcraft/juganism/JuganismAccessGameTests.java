package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Check a live trust change while the two survival players are still looking at the same stock. */
public final class JuganismAccessGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    @GameTest(structure = ROOM)
    public void revokeAtRunningFactory(GameTestHelper h) {
        revoke(h, Juganism.Station.SMELTER.tier(1), 1, new ItemStack(Items.GLASS, 3));
    }

    @GameTest(structure = ROOM)
    public void revokeAtSeparator(GameTestHelper h) {
        revoke(h, Juganism.separator, 0, new ItemStack(Juganism.speedUpgrade, 2));
    }

    @GameTest(structure = ROOM)
    public void revokeAtModificationStation(GameTestHelper h) {
        revoke(h, Juganism.modificationStation, 0, new ItemStack(MekaEquipment.helmet));
    }

    private static void revoke(GameTestHelper h, Block block, int slot, ItemStack stock) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var guest = TestPlayers.survivor(h);
        var at = new BlockPos(5, 2, 5);
        var pos = h.absolutePos(at);
        var land = LandRegistry.get(world.getServer());
        var book = Ledger.get(world.getServer()).book();
        var key = LandRegistry.keyOf(pos);
        var name = "Guest" + guest.getUUID().toString().substring(0, 8);
        book.account(guest.getUUID(), name);
        h.assertTrue(land.assign(book, key, book.account(owner.getUUID(), "WorkshopOwner"), 0).ok(), "Claim factory floor");
        try {
            h.setBlock(at, block);
            var machine = h.getBlockEntity(at, BaseContainerBlockEntity.class);
            machine.setItem(slot, stock.copy());
            if (machine instanceof WorkshopEntity factory) {
                factory.energy().setAmount(5_000);
                factory.setItem(0, new ItemStack(Items.SAND));
                factory.tick(world, factory.getBlockState());
            }
            owner.snapTo(Vec3.atBottomCenterOf(pos.south()));
            guest.snapTo(Vec3.atBottomCenterOf(pos.east()));
            h.assertTrue(land.trust(owner, book, name, true).ok() && LandRegistry.mayBuild(guest, world, pos), "Trust guest");
            h.assertTrue(owner.openMenu(machine).isPresent() && guest.openMenu(machine).isPresent(), "Two live menus");
            var theirs = guest.containerMenu;
            var mine = owner.containerMenu;
            h.assertTrue(theirs.stillValid(guest) && mine.stillValid(owner), "Both players may work");
            h.assertTrue(land.trust(owner, book, name, false).ok() && !LandRegistry.mayBuild(guest, world, pos), "Withdraw trust");
            h.assertTrue(!theirs.stillValid(guest) && mine.stillValid(owner), "Only the visitor loses access");
            h.assertTrue(!theirs.stillValid(owner), "A visitor's menu cannot be reused by a different actor");
            if (theirs instanceof WorkshopMenu menu) {
                boolean sort = menu.autoSort();
                h.assertTrue(!menu.clickMenuButton(guest, 0) && menu.autoSort() == sort, "Sort mode is protected");
            }
            theirs.clicked(slot, 0, ContainerInput.PICKUP, guest);
            h.assertTrue(theirs.getCarried().isEmpty() && ItemStack.matches(stock, machine.getItem(slot)), "No stale pickup");
            h.assertTrue(theirs.quickMoveStack(guest, slot).isEmpty() && guest.getInventory().countItem(stock.getItem()) == 0
                    && ItemStack.matches(stock, machine.getItem(slot)), "Stale shift-click cannot extract stock");
            guest.closeContainer();
            h.assertTrue(land.trust(owner, book, name, true).ok() && guest.openMenu(machine).isPresent(), "Restore permission");
            h.assertTrue(ItemStack.matches(stock, guest.containerMenu.quickMoveStack(guest, slot))
                    && mine.quickMoveStack(owner, slot).isEmpty() && machine.getItem(slot).isEmpty()
                    && guest.getInventory().countItem(stock.getItem()) == stock.getCount(), "Stock moves only once");
        } finally {
            guest.closeContainer();
            owner.closeContainer();
            land.trust(owner, book, name, false);
            land.abandon(owner, book, key, true, 0);
        }
        h.succeed();
    }
}
