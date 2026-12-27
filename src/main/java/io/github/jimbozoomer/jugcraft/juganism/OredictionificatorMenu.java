package io.github.jimbozoomer.jugcraft.juganism;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.OredictionificatorEntity.FILTERS;

public final class OredictionificatorMenu extends AbstractContainerMenu {
    public static final int BACK = 0, NEXT = 1, SAVE = 2, DELETE = 3;
    private final @Nullable OredictionificatorEntity unit;
    private final Player viewer;
    private final SimpleContainerData fields = new SimpleContainerData(2 * (1 + FILTERS) + 2);
    private ItemStack last = ItemStack.EMPTY;
    private List<ItemStack> choices = List.of();
    private int index;

    OredictionificatorMenu(int id, Inventory inv, @Nullable OredictionificatorEntity unit) {
        super(Juganism.oreMenu, id);
        this.unit = unit;
        viewer = inv.player;
        Container container = unit == null ? new SimpleContainer(2) : unit;
        addSlot(new Slot(container, 0, 18, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return OredictionificatorEntity.material(stack) != null; }
        });
        addSlot(new Slot(container, 1, 195, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(inv, 34, 125);
        addDataSlots(fields);
        refresh();
    }
    private void set(int i, ItemStack stack) {
        int id = Item.getId(stack.getItem());
        fields.set(i * 2, id & 65535);
        fields.set(i * 2 + 1, id >>> 16);
    }
    private ItemStack item(int i) { return Item.byId((fields.get(i * 2) & 65535) | (fields.get(i * 2 + 1) << 16)).getDefaultInstance(); }
    public ItemStack preview() { return item(0); }
    public ItemStack filter(int row) { return item(1 + row); }
    public int options() { return fields.get(10); }
    public boolean paused() { return fields.get(11) != 0; }

    private void refresh() {
        if (unit == null) return;
        var input = unit.getItem(0);
        if (!ItemStack.isSameItemSameComponents(last, input)) {
            choices = OredictionificatorEntity.choices(input);
            last = input.copyWithCount(1);
            index = 0;
            for (int i = 0; i < choices.size(); i++) if (choices.get(i).is(input.getItem())) index = i;
        }
        set(0, choices.isEmpty() ? ItemStack.EMPTY : choices.get(index));
        for (int i = 0; i < FILTERS; i++) set(i + 1, unit.filter(i));
        fields.set(10, choices.size());
        fields.set(11, viewer.level().hasNeighborSignal(unit.getBlockPos()) ? 1 : 0);
    }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return viewer == player && player.isAlive() && (unit == null || player instanceof ServerPlayer
                && unit.stillValid(player) && Juganism.canModify(player, player.level(), unit.getBlockPos(),
                Direction.UP, ItemStack.EMPTY));
    }
    @Override public boolean clickMenuButton(Player player, int command) {
        if (unit == null || !stillValid(player)) return false;
        boolean ok;
        if (command >= DELETE) ok = unit.clear(command - DELETE);
        else {
            if (choices.isEmpty() || !ItemStack.isSameItemSameComponents(last, unit.getItem(0))) return false;
            if (command == SAVE) ok = unit.configure(choices.get(index));
            else if (command == BACK || command == NEXT) {
                index = Math.floorMod(index + (command == NEXT ? 1 : -1), choices.size());
                ok = true;
            } else return false;
        }
        refresh();
        return ok;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (!stillValid(player) || slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(slot);
        var stack = source.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (!(slot < 2 ? moveItemStackTo(stack, 2, slots.size(), true)
                : getSlot(0).mayPlace(stack) && moveItemStackTo(stack, 0, 1, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
