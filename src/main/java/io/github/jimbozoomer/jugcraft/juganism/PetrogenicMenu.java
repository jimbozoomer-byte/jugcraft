package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.PetrogenicEntity.*;

public final class PetrogenicMenu extends AbstractContainerMenu {
    public final PetrogenicBlock machine;
    public final int inventoryStart;
    private final Player viewer;
    private final Container box;
    private final ContainerData data;
    public boolean buffer;

    PetrogenicMenu(PetrogenicBlock machine, int id, Inventory player) {
        this(machine, id, player, new SimpleContainer(FIRST + machine.outputs), new SimpleContainerData(FIELDS + machine.lines * 4));
    }
    PetrogenicMenu(PetrogenicBlock machine, int id, Inventory player, Container container, ContainerData data) {
        super(machine.menu, id);
        this.machine = machine;
        this.box = container;
        this.data = data;
        checkContainerDataCount(data, FIELDS + machine.lines * 4);
        viewer = player.player;
        add(WATER, 13, 53);
        add(LAVA, 227, 53);
        add(POWER, 187, 158);
        add(SPEED, 207, 158);
        add(ECONOMY, 227, 158);
        add(MUFFLER, 187, 178);
        if (machine.plant) {
            add(HYDRO, 13, 81);
            add(MAGMA, 227, 81);
            add(ANCHOR, 207, 178);
            for (int i = 0; i < machine.outputs; i++) add(FIRST + i, 48 + i % 9 * 18, 52 + i / 9 * 18);
        } else add(FIRST, 185, 105);
        inventoryStart = slots.size();
        addStandardInventorySlots(player, 13, 141);
        addDataSlots(data);
    }
    private void add(int slot, int x, int y) {
        addSlot(new Slot(box, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return machine.accepts(slot, stack); }
            @Override public boolean isActive() { return slot < FIRST || !machine.plant || buffer; }
            @Override public int getMaxStackSize() {
                return switch (slot) {
                    case MUFFLER, HYDRO, MAGMA -> 4;
                    case ANCHOR, WATER, LAVA -> 1;
                    default -> super.getMaxStackSize();
                };
            }
        });
    }
    private int pair(int index) { return (data.get(index) & 65535) | (data.get(index + 1) << 16); }
    public int stored() { return pair(0); }
    public int draw() { return pair(2); }
    public int tank(int index) { return pair(4 + index * 2); }
    public int count() { return data.get(8); }
    public boolean paused() { return data.get(9) != data.get(10); }
    public boolean high() { return data.get(10) == 1; }
    public boolean anchored() { return data.get(11) == 1; }
    public int target(int line) { return data.get(FIELDS + line * 4) - 1; }
    public int progress(int line) { return data.get(FIELDS + line * 4 + 1); }
    public int status(int line) { return data.get(FIELDS + line * 4 + 2); }
    public int rate(int line) { return data.get(FIELDS + line * 4 + 3); }
    public int rate() {
        int total = 0;
        for (int line = 0; line < machine.lines; line++) total += rate(line);
        return total;
    }
    public boolean warning(int line) { return status(line) > RUNNING; }
    private WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(box.getItem(SPEED), box.getItem(ECONOMY)); }
    public int capacity() { return rates().capacity(machine.capacity); }
    public int cost(int id, int resource) {
        var job = PetrogenicRecipes.ALL.get(id);
        return resource == POWER ? job.energy(machine.plant, rates()) : job.liquid(resource, machine.plant, rates());
    }
    public String reason(int line) {
        return switch (status(line)) {
            case FULL -> "Output full";
            case WATER_SHORT -> rate(line) > 0 ? "Slowed by water" : "Waiting for water";
            case LAVA_SHORT -> rate(line) > 0 ? "Slowed by lava" : "Waiting for lava";
            case LOW_POWER -> rate(line) > 0 ? "Slowed by power" : "Waiting for power";
            case STOP -> "Stopped by redstone";
            case RUNNING -> "Producing";
            default -> target(line) < 0 ? "Choose a product" : "Starting";
        };
    }
    public String status() {
        if (paused()) return "Stopped by redstone";
        int current = 0;
        for (int line = 0; line < machine.lines; line++) {
            if (status(line) == RUNNING && rate(line) > 0) return "Producing";
            if (target(line) >= 0) current = line;
        }
        return reason(current);
    }
    public ItemStack example(int index) {
        if (index >= inventoryStart) return ItemStack.EMPTY;
        return switch (getSlot(index).getContainerSlot()) {
            case WATER -> new ItemStack(Items.WATER_BUCKET);
            case LAVA -> new ItemStack(Items.LAVA_BUCKET);
            case POWER -> new ItemStack(Juganism.energyTablet);
            case SPEED -> new ItemStack(Juganism.speedUpgrade);
            case ECONOMY -> new ItemStack(Juganism.energyUpgrade);
            case MUFFLER -> new ItemStack(Juganism.mufflingUpgrade);
            case ANCHOR -> new ItemStack(Juganism.anchorUpgrade);
            case HYDRO -> new ItemStack(Juganism.hydroCondenser);
            case MAGMA -> new ItemStack(Juganism.magmaSynthesizer);
            default -> ItemStack.EMPTY;
        };
    }
    public String style(int index) {
        if (index >= inventoryStart) return "normal";
        int slot = getSlot(index).getContainerSlot();
        return slot >= FIRST ? "output" : slot == POWER ? "power" : slot < POWER ? "input" : "normal";
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && player.isAlive() && box.stillValid(player);
    }
    public static int command(int line, int product) { return (line + 1) * 16 + product + 1; }
    public static final int REDSTONE = 14;
    @Override public boolean clickMenuButton(Player player, int command) {
        if (!(box instanceof PetrogenicEntity unit) || !stillValid(player) || !unit.canOpen(player)) return false;
        if (command == REDSTONE) { unit.toggle(); return true; }
        int line = command / 16 - 1, product = command % 16 - 1;
        if (command < 0 || line >= machine.lines || line == -1 && !machine.plant || product >= PetrogenicRecipes.ALL.size())
            return false;
        unit.select(line, product);
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var stack = source.getItem();
        var copy = stack.copy();
        if (index < inventoryStart) {
            if (!moveItemStackTo(stack, inventoryStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            for (int i = 0; i < inventoryStart && !stack.isEmpty(); i++)
                if (getSlot(i).mayPlace(stack)) moveItemStackTo(stack, i, i + 1, false);
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
