package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class HeaterMenu extends AbstractContainerMenu {
    public static final int[] ADJUSTMENTS = {-10000, -1000, -100, -10, -1, 1, 10, 100, 1000, 10000};
    private final @Nullable HeaterEntity heater;
    private final boolean electric;
    private final DataSlot[] fields = new DataSlot[14];

    HeaterMenu(int sync, Inventory player, @Nullable HeaterEntity heater, boolean electric) {
        super(electric ? Juganism.resistiveMenu : Juganism.fuelwoodMenu, sync);
        this.heater = heater;
        this.electric = electric;
        Container inventory = heater != null ? heater : new SimpleContainer(2);
        addSlot(new Slot(inventory, 0, 18, electric ? 43 : 29) {
            @Override public boolean mayPlace(ItemStack stack) { return HeaterEntity.accepts(electric, stack); }
        });
        if (!electric) addSlot(new Slot(inventory, 1, 18, 66) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(player, 29, 139);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(heater == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() {
                    int value = switch (field / 2) {
                        case 0 -> (int)heater.energy().getAmount();
                        case 1 -> heater.setting();
                        case 2 -> heater.used();
                        case 3 -> heater.burn();
                        case 4 -> heater.duration();
                        case 5 -> heater.delivered();
                        default -> field == 12 ? (int)Math.round(heater.temperature() * 10)
                                : heater.paused() ? -1 : heater.targets();
                    };
                    return field >= 12 ? value : (value >>> (16 * (field & 1))) & 65535;
                }
                @Override public void set(int value) {}
            });
        }
    }

    private int joined(int index) { return (fields[index].get() & 65535) | (fields[index + 1].get() << 16); }
    public boolean electric() { return electric; }
    public int energy() { return joined(0); }
    public int setting() { return joined(2); }
    public int used() { return joined(4); }
    public int burn() { return joined(6); }
    public int duration() { return joined(8); }
    public int delivered() { return joined(10); }
    public double temperature() { return fields[12].get() / 10.0; }
    public int targets() { return fields[13].get(); }

    @Override public boolean stillValid(Player player) {
        return heater == null || heater.stillValid(player) && Juganism.canModify(player, player.level(),
                heater.getBlockPos(), Direction.UP, ItemStack.EMPTY);
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (heater == null || !electric || id < 0 || id >= ADJUSTMENTS.length || !stillValid(player)) return false;
        heater.setRate(heater.setting() + ADJUSTMENTS[id]);
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(slot);
        if (!source.hasItem()) return ItemStack.EMPTY;
        var stack = source.getItem();
        var original = stack.copy();
        int start = electric ? 1 : 2;
        boolean moved;
        if (slot < start) moved = moveItemStackTo(stack, start, slots.size(), true);
        else if (getSlot(0).mayPlace(stack)) moved = moveItemStackTo(stack, 0, 1, false);
        else if (slot < start + 27) moved = moveItemStackTo(stack, start + 27, start + 36, false);
        else moved = moveItemStackTo(stack, start, start + 27, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }
}
