package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public abstract class FluidWorkshopMenu extends MachineInventoryMenu {
    public static final int WIDTH = 182, HEIGHT = 228;
    protected final ContainerData data;

    protected FluidWorkshopMenu(MenuType<?> type, int sync, Inventory inventory, Container container,
                                ContainerData data, int fields) {
        this(type, sync, inventory, container, data, fields, null);
    }

    protected FluidWorkshopMenu(MenuType<?> type, int sync, Inventory inventory, Container container,
                                ContainerData data, int fields, Slot processSlot, Slot... extraSlots) {
        this(type, sync, inventory, container, data, fields, WIDTH, processSlot, extraSlots);
    }

    protected FluidWorkshopMenu(MenuType<?> type, int sync, Inventory inventory, Container container,
                                ContainerData data, int fields, int width, Slot processSlot, Slot... extraSlots) {
        super(type, sync, inventory, container);
        this.data = data;
        checkContainerSize(container, (processSlot == null ? 2 : 3) + extraSlots.length);
        checkContainerDataCount(data, fields);
        addSlot(new Slot(container, 0, width + 21, WorkshopMenu.SPEED_Y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.speedUpgrade); }
        });
        addSlot(new Slot(container, 1, width + 21, WorkshopMenu.ENERGY_Y) {
            @Override public boolean isActive() { return hasEnergySlot(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && stack.is(Juganism.energyUpgrade); }
        });
        if (processSlot != null) addSlot(processSlot);
        for (var slot : extraSlots) addSlot(slot);
        addStandardInventorySlots(inventory, (width - 160) / 2, HEIGHT - 82);
        addDataSlots(data);
    }

    public int energy() { return data.get(0) & 65535 | data.get(1) << 16; }
    protected boolean hasEnergySlot() { return true; }

    public static final int DRAW = 20, FILL = 23;
    @Override public boolean clickMenuButton(Player player, int button) {
        if (button < DRAW || button >= FILL + 3 || !(container instanceof FluidWorkshopEntity machine)
                || !stillValid(player)
                || !Juganism.canModify(player, player.level(), machine.getBlockPos(), net.minecraft.core.Direction.UP,
                    getCarried())) return false;
        var port = machine.gauge(button - (button >= FILL ? FILL : DRAW));
        if (port == null || !GaugeDropper.move(getCarried(), port, button < FILL)) return false;
        broadcastChanges();
        return true;
    }

    @Override protected ItemStack transfer(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var copy = stack.copy();
        int first = container.getContainerSize();
        if (index < first ? !moveItemStackTo(stack, first, slots.size(), true)
                : !moveItemStackTo(stack, 0, first, false))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
