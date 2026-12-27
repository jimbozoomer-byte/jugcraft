package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** A single paid snapshot. Scrolling never requests a second column or opens a container. */
public final class SeismicMenu extends AbstractContainerMenu {
    public final BlockPos origin;
    private final Player viewer;

    public SeismicMenu(int id, Inventory inv, BlockPos origin) {
        super(Juganism.seismicMenu, id);
        this.origin = origin.immutable();
        viewer = inv.player;
    }

    @Override public boolean stillValid(Player player) { return player == viewer && player.isAlive() && origin.closerToCenterThan(player.position(), 8); }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
