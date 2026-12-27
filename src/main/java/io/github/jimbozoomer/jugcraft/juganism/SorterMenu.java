package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.SorterEntity.SIZE;

public final class SorterMenu extends AbstractContainerMenu {
    public static final int SINGLE = 10, EJECT = 11, ROUND = 12;
    static final int TAG_STATUS = 2 * SIZE + 3;
    // Keep all existing button IDs stable. The two arrows follow the original nine rows.
    static final int EDIT_COUNT = Edit.PREVIOUS_TAG.ordinal(), TAG_START = SIZE * EDIT_COUNT;
    public enum Edit {
        MIN_DOWN(-1), MIN_UP(1), MAX_DOWN(-1), MAX_UP(1),
        MIN_DOWN_8(-8), MIN_UP_8(8), MAX_DOWN_8(-8), MAX_UP_8(8),
        SCOPE(0), RESET(0), PREVIOUS_TAG(-1), NEXT_TAG(1);

        final int delta;
        Edit(int delta) { this.delta = delta; }
        public int button(int slot) {
            return ROUND + 1 + (ordinal() < EDIT_COUNT ? slot * EDIT_COUNT + ordinal()
                    : TAG_START + slot * 2 + ordinal() - EDIT_COUNT);
        }
    }
    private final @Nullable SorterEntity sorter;
    private final Player viewer;
    private final DataSlot[] fields = new DataSlot[TAG_STATUS + 1];

    SorterMenu(int sync, Inventory player, @Nullable SorterEntity sorter) {
        super(Juganism.sorterMenu, sync);
        this.sorter = sorter;
        viewer = player.player;
        var ghosts = new SimpleContainer(SIZE);
        for (int i = 0; i < SIZE; i++) {
            int index = i;
            addSlot(new Slot(ghosts, i, 11 + i % 3 * 100, 32 + i / 3 * 21) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public ItemStack getItem() { return sorter != null ? sorter.sample(index) : super.getItem(); }
            });
        }
        addStandardInventorySlots(player, 78, 151);
        for (int i = 0; i < fields.length; i++) {
            int key = i;
            fields[i] = addDataSlot(sorter == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return sorter.field(key); }
                @Override public void set(int value) {}
            });
        }
    }

    public int color(int slot) { return fields[slot].get() - 1; }
    private int flags() { return fields[SIZE + 1].get(); }
    public boolean single() { return (flags() & 1) != 0; }
    public boolean eject() { return (flags() & 2) != 0; }
    public boolean roundRobin() { return (flags() & 4) != 0; }
    public boolean sameMod(int slot) { return (fields[SIZE + 2].get() & (1 << slot)) != 0; }
    public boolean byTag(int slot) { return (fields[TAG_STATUS].get() & (1 << slot)) != 0; }
    public int unavailableTag() { return (fields[TAG_STATUS].get() >>> SIZE) - 1; }
    public String tagName(int slot) { return byTag(slot) ? getSlot(slot).getItem().getHoverName().getString() : ""; }
    public int minimum(int slot) { return SorterEntity.minimum(fields[SIZE + 3 + slot].get()); }
    public int maximum(int slot) { return SorterEntity.maximum(fields[SIZE + 3 + slot].get()); }

    @Override public boolean stillValid(Player player) {
        return viewer == player && player.isAlive() && (sorter == null || !sorter.isRemoved() && player.level() == sorter.getLevel()
                && net.minecraft.world.Container.stillValidBlockEntity(sorter, player)
                && Juganism.canModify(player, player.level(), sorter.getBlockPos(), Direction.UP, ItemStack.EMPTY));
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        return sorter != null && stillValid(player) && sorter.control(id);
    }

    @Override public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot >= 0 && slot < SIZE) {
            if (sorter != null && stillValid(player) && input == ContainerInput.PICKUP
                    && (button == 1 || button == 0 && !getCarried().isEmpty()))
                sorter.assign(slot, button == 1 ? ItemStack.EMPTY : getCarried());
            return;
        }
        super.clicked(slot, button, input, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (sorter == null || slot < SIZE || slot >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        var stack = getSlot(slot).getItem();
        if (!stack.isEmpty()) for (int i = 0; i < SIZE; i++) {
            if (sorter.sample(i).isEmpty()) {
                sorter.assign(i, stack);
                break;
            }
        }
        return ItemStack.EMPTY;
    }
}
