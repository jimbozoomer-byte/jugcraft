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
import static io.github.jimbozoomer.jugcraft.juganism.EngineeringForge.*;
import static io.github.jimbozoomer.jugcraft.juganism.ForgeEntity.*;

public final class ForgeMenu extends AbstractContainerMenu {
    public final EngineeringForge forge;
    public final int inventoryStart;
    private final Player viewer;
    private final Container box;
    private final ContainerData data;
    private final ForgeRecipes recipes;

    ForgeMenu(EngineeringForge forge, int id, Inventory player) {
        this(forge, id, player, new SimpleContainer(forge.size()), new SimpleContainerData(FIELDS + forge.lines * 2));
    }
    ForgeMenu(EngineeringForge forge, int id, Inventory player, Container container, ContainerData data) {
        super(forge.menu, id);
        this.forge = forge;
        this.box = container;
        this.data = data;
        recipes = ForgeRecipes.of(forge.circuit);
        checkContainerSize(box, forge.size());
        checkContainerDataCount(data, FIELDS + 2 * forge.lines);
        viewer = player.player;
        for (int cell = 0; cell < forge.cells; cell++) add(cell, cellX(cell), 58);
        add(POWER, 198, 88);
        add(SPEED, 222, 88);
        add(ECONOMY, 198, 115);
        add(MUFFLER, 222, 115);
        for (int line = 0; line < forge.lines; line++) {
            add(input(line), lineX(line), 88);
            add(output(line), lineX(line), 115);
        }
        inventoryStart = slots.size();
        addStandardInventorySlots(player, 14, 143);
        addDataSlots(data);
    }
    private void add(int slot, int x, int y) {
        addSlot(new Slot(box, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return forge.accepts(slot, stack); }
            @Override public int getMaxStackSize() { return slot == MUFFLER ? 4 : super.getMaxStackSize(); }
        });
    }

    public int cellX(int cell) { return 13 + 11 * (4 - forge.cells) + 22 * cell; }
    public int lineX(int line) { return 14 + (9 - forge.lines) * 9 + 18 * line; }
    public int target() { return Math.clamp(data.get(0), 1, forge.tiers); }
    public boolean distributing() { return data.get(1) > 0; }
    public int working() { return data.get(3); }
    public int stored() { return (data.get(4) & 65535) | (data.get(5) << 16); }
    public int draw() { return (data.get(6) & 65535) | (data.get(7) << 16); }
    public int bonus() { return data.get(8); }
    public int balance(int cell) { return data.get(9 + cell); }
    public int progress(int line) { return data.get(FIELDS + 2 * line); }
    public int runningTarget(int line) { return data.get(FIELDS + 2 * line + 1); }
    public int capacity() { return WorkshopUpgrades.rates(box.getItem(SPEED), box.getItem(ECONOMY)).capacity(forge.capacity); }
    public String cellName(int cell) {
        return forge.circuit && cell > 0 ? ForgeRecipes.alloy(cell).getDefaultInstance().getHoverName().getString() : FEEDS[cell].title;
    }
    public ItemStack example(int cell) {
        return new ItemStack(forge.circuit && cell > 0 ? ForgeRecipes.alloy(cell) : FEEDS[cell].fuels.getFirst().item());
    }
    public ItemStack equipment(int index) {
        return new ItemStack(switch (index) {
            case 0 -> Juganism.energyTablet;
            case 1 -> Juganism.speedUpgrade;
            case 2 -> Juganism.energyUpgrade;
            default -> Juganism.mufflingUpgrade;
        });
    }
    public String slotStyle(int index) {
        if (index >= inventoryStart) return "normal";
        int slot = getSlot(index).getContainerSlot();
        if (slot < POWER) return "extra";
        if (slot == POWER) return "power";
        return slot < FIRST ? "normal" : (slot & 1) == 0 ? "input" : "output";
    }
    public String status() {
        return switch (data.get(2)) {
            case RUNNING -> working() + " / " + forge.lines + " working";
            case NO_POWER -> "Needs power";
            case BLOCKED -> "Output full";
            case AT_TARGET -> "Raise desired tier";
            case IDLE -> forge.circuit ? "Add osmium" : "Add iron or alloy";
            default -> "Needs " + cellName(data.get(2) - MISSING);
        };
    }

    // Preview the first occupied input, or a single ingot while planning an empty machine.
    private ForgeRecipes.Job preview() {
        for (int i = 0; i < forge.lines; i++) {
            ItemStack input = box.getItem(input(i));
            if (input.isEmpty()) continue;
            var plan = recipes.find(input, target());
            if (plan != null) return plan;
        }
        return recipes.ingot(target());
    }
    public int cost(int cell) { return preview().cost()[cell]; }
    public int yieldCount() { return preview().count(); }
    public int ticks() {
        int base = WorkshopUpgrades.rates(box.getItem(SPEED), box.getItem(ECONOMY)).ticks(preview().ticks());
        return Math.ceilDiv(base * 100, 100 + bonus());
    }
    @Override public boolean stillValid(Player player) {
        return player == viewer && player.isAlive() && box.stillValid(player);
    }
    @Override public boolean clickMenuButton(Player player, int command) {
        if (!(box instanceof ForgeEntity unit) || command < 0 || command > forge.tiers || !stillValid(player)
                || !unit.canOpen(player) || command == 0 && forge.lines == 1) return false;
        unit.configure(command);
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
