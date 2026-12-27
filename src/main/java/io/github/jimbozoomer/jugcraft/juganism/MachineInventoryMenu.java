package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

/** A machine may stay open while its claim, party membership or lock changes. */
public abstract class MachineInventoryMenu extends AbstractContainerMenu {
    private final Player viewer;
    protected final Container container;

    protected MachineInventoryMenu(MenuType<?> type, int sync, Inventory inventory, Container container) {
        super(type, sync);
        this.viewer = inventory.player;
        this.container = container;
    }

    @Override public final boolean stillValid(Player player) {
        if (player != viewer || !player.isAlive() || player.isSpectator()) return false;
        // Client screens have only a synchronized inventory. The server needs the original machine.
        if (player.level().isClientSide()) return container.stillValid(player);
        if (!(container instanceof BaseContainerBlockEntity machine) || machine.isRemoved()
                || player.level() != machine.getLevel()) return false;
        var pos = machine.getBlockPos();
        return player.level().hasChunkAt(pos) && machine.stillValid(player)
                && Juganism.canModify(player, player.level(), pos, Direction.UP, ItemStack.EMPTY)
                && machine.canOpen(player);
    }

    @Override public final void clicked(int slot, int button, ContainerInput input, Player player) {
        if (stillValid(player)) super.clicked(slot, button, input, player);
    }

    @Override public final ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        return transfer(player, index);
    }

    protected abstract ItemStack transfer(Player player, int index);
}
