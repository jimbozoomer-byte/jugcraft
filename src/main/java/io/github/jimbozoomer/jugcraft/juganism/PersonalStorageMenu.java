package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import static io.github.jimbozoomer.jugcraft.juganism.PersonalStorageEntity.SIZE;

/** Use the vanilla six-row protocol. Only the server owns the carried stack and its contents. */
final class PersonalStorageMenu extends ChestMenu {
    private final int locked;

    PersonalStorageMenu(int id, Inventory inventory, Container box, int locked) {
        super(MenuType.GENERIC_9x6, id, inventory, box, 6);
        this.locked = locked;
    }

    static boolean accepts(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems() && !stack.has(DataComponents.CONTAINER);
    }

    static PersonalStorageMenu held(int id, Inventory inventory, ItemStack carrier, int slot) {
        var box = new SimpleContainer(SIZE) {
            @Override public boolean stillValid(Player player) {
                return player == inventory.player && player.isAlive() && !player.isSpectator()
                        && inventory.getItem(slot) == carrier && carrier.getCount() == 1
                        && player.getUUID().equals(carrier.get(Juganism.personalOwner));
            }
            @Override public boolean canPlaceItem(int i, ItemStack stack) { return accepts(stack); }
            @Override public void setChanged() {
                super.setChanged();
                if (!stillValid(inventory.player)) return;
                if (isEmpty()) carrier.remove(DataComponents.CONTAINER);
                else carrier.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
                inventory.setChanged();
            }
        };
        carrier.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        return new PersonalStorageMenu(id, inventory, box, slot);
    }

    @Override protected Slot addSlot(Slot slot) {
        if (slots.size() >= SIZE) return super.addSlot(slot);
        return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
            @Override public boolean mayPlace(ItemStack stack) { return accepts(stack); }
        });
    }

    private boolean carrier(int index) {
        return locked >= 0 && index >= SIZE && index < slots.size() && getSlot(index).getContainerSlot() == locked;
    }

    @Override public void clicked(int slot, int button, ContainerInput action, Player player) {
        if (!stillValid(player) || carrier(slot) || action == ContainerInput.SWAP && button == locked) return;
        super.clicked(slot, button, action, player);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !carrier(slot.index) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size() || carrier(index)) return ItemStack.EMPTY;
        return super.quickMoveStack(player, index);
    }
}
