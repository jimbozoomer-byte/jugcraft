package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class WirelessMenu extends AbstractContainerMenu {
    private final @Nullable WirelessEntity unit;
    private final Player owner;
    private final SimpleContainerData data = new SimpleContainerData(6);

    WirelessMenu(int sync, Inventory inv, @Nullable WirelessEntity unit) {
        super(Juganism.wirelessMenu, sync);
        this.unit = unit;
        owner = inv.player;
        Container docks = unit == null ? new SimpleContainer(2) : unit;
        for (int i = 0; i < 2; i++) {
            addSlot(new Slot(docks, i, 13 + i * 160, 38) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (!(stack.getItem() instanceof Chargeable) || stack.getCount() != 1) return false;
                    return getContainerSlot() == 0 ? Chargeable.energy(stack) > 0
                            : Chargeable.energy(stack) < Chargeable.capacity(stack);
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        addStandardInventorySlots(inv, 20, 116);
        addDataSlots(data);
        refresh();
    }

    private void write(int index, int value) {
        data.set(index, value & 65535);
        data.set(index + 1, value >>> 16);
    }
    private int read(int index) { return (data.get(index) & 65535) | (data.get(index + 1) << 16); }
    public boolean enabled(int mask) { return (data.get(0) & mask) != 0; }
    public WirelessEntity.Status status() { return WirelessEntity.Status.values()[data.get(1)]; }
    public int stored() { return read(2); }
    public int sent() { return read(4); }

    private void refresh() {
        if (unit == null) return;
        data.set(0, unit.flags);
        data.set(1, unit.status.ordinal());
        write(2, (int)unit.energy.getAmount());
        write(4, unit.sent);
    }
    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }
    @Override public boolean stillValid(Player actor) {
        return actor == owner && actor.isAlive() && !actor.isSpectator()
                && (!(actor instanceof ServerPlayer) || unit != null && unit.stillValid(actor));
    }
    @Override public boolean clickMenuButton(Player actor, int button) {
        if (unit == null || !stillValid(actor) || button < 0 || button > 2) return false;
        unit.toggle(1 << button);
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player actor, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(actor)) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(actor)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        // Partially charged gear goes to the charging dock first. Drag it to the left to supply power.
        if (index < 2 ? !moveItemStackTo(stack, 2, slots.size(), true) : !moveItemStackTo(stack, 0, 2, true))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(actor, stack);
        return original;
    }
}
