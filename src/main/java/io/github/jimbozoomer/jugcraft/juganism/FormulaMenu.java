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
import static io.github.jimbozoomer.jugcraft.juganism.FormulaEntity.*;

public final class FormulaMenu extends AbstractContainerMenu {
    public static final int RECORD = 0, ONCE = 1, AUTO = 2, ERASE = 3, STOCK_CONTROL = 4;
    private final @Nullable FormulaEntity machine;
    private final DataSlot[] fields = new DataSlot[6];
    private @Nullable CraftingFormula cached;
    private ItemStack[] reserved = new ItemStack[0];

    FormulaMenu(int sync, Inventory player, @Nullable FormulaEntity machine) {
        super(Juganism.formulaMenu, sync);
        this.machine = machine;
        Container items = machine != null ? machine : new SimpleContainer(END);
        addSlot(new Slot(items, 0, 14, 120) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.speedUpgrade); }
        });
        addSlot(new Slot(items, 1, 216, 120) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.energyUpgrade); }
        });
        addSlot(new Slot(items, CARD, 78, 47) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.craftingFormula); }
        });
        for (int k = 0; k < 9; k++) addSlot(new Slot(items, GRID + k, 12 + k%3*18, 28 + k/3*18) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getComponentsPatch().isEmpty(); }
        });
        for (int k = 0; k < OUT - STOCK; k++) addSlot(new Slot(items, STOCK + k, 43 + k%9*18, 111 + k/9*18) {
            @Override public boolean mayPlace(ItemStack stack) {
                if (machine != null) return machine.canPlaceItem(index, stack);
                return !stack.isEmpty() && stack.getComponentsPatch().isEmpty()
                        && (!stockControl() || ItemStack.isSameItemSameComponents(stack, reservation(index)));
            }
        });
        for (int k = 0; k < 6; k++) addSlot(new Slot(items, OUT + k, 182 + k%3*18, 37 + k/3*18) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(player, 43, 158);
        for (int i = 0; i < fields.length; i++) {
            int key = i;
            fields[i] = addDataSlot(machine == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return machine.field(key); }
                @Override public void set(int value) {}
            });
        }
    }

    public @Nullable CraftingFormula pattern() { return getSlot(CARD).getItem().get(Juganism.formulaData); }
    public Status status() { return Status.values()[fields[0].get()]; }
    public int mode() { return fields[1].get(); }
    public int progress() { return fields[2].get(); }
    public boolean stockControl() { return fields[5].get() != 0; }
    public boolean stockReady() { return fields[5].get() == 2; }
    public ItemStack reservation(int slot) {
        if (!stockReady() || slot < STOCK || slot >= OUT) return ItemStack.EMPTY;
        var pattern = pattern();
        if (pattern == null) return ItemStack.EMPTY;
        if (cached != pattern) {
            cached = pattern;
            reserved = FormulaEntity.reservations(pattern);
        }
        return reserved[slot - STOCK];
    }
    public int energy() { return (fields[3].get() & 65535) | fields[4].get() << 16; }
    public WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()); }

    @Override public boolean stillValid(Player player) {
        return machine == null || machine.stillValid(player) && Juganism.canModify(player, player.level(),
                machine.getBlockPos(), Direction.UP, ItemStack.EMPTY);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        return machine != null && stillValid(player) && machine.control(id);
    }

    private boolean restock(ItemStack stack) {
        if (!stockControl()) return stack.getComponentsPatch().isEmpty() && moveItemStackTo(stack, STOCK, OUT, false);
        // Vanilla can merge into occupied slots before checking mayPlace. Only
        // offer it matching cells, topping up partial stacks before empty ones.
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = STOCK; i < OUT && !stack.isEmpty(); i++) {
                var slot = getSlot(i);
                if (slot.hasItem() == (pass == 0) && slot.mayPlace(stack))
                    moved |= moveItemStackTo(stack, i, i + 1, false);
            }
        }
        return moved;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(slot);
        if (!source.hasItem()) return ItemStack.EMPTY;
        var stack = source.getItem();
        var original = stack.copy();
        boolean moved;
        if (slot < END) moved = moveItemStackTo(stack, END, slots.size(), true);
        else if (getSlot(CARD).mayPlace(stack)) moved = moveItemStackTo(stack, CARD, GRID, false);
        else if (getSlot(0).mayPlace(stack)) moved = moveItemStackTo(stack, 0, 1, false);
        else if (getSlot(1).mayPlace(stack)) moved = moveItemStackTo(stack, 1, 2, false);
        else moved = restock(stack);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }
}
