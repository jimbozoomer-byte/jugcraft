package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public final class PumpMenu extends FluidWorkshopMenu {
    private static final PumpEntity.Status[] STATES = PumpEntity.Status.values();

    PumpMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(3), new SimpleContainerData(PumpEntity.FIELDS));
    }
    PumpMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Juganism.pumpMenu, id, inventory, container, data, PumpEntity.FIELDS,
                new net.minecraft.world.inventory.Slot(container, 2, WIDTH + 21, 170) {
                    @Override public boolean mayPlace(net.minecraft.world.item.ItemStack stack) {
                        return isActive() && stack.is(Juganism.filterUpgrade);
                    }
                    @Override public boolean isActive() {
                        return data.get(7) == 0;
                    }
                });
    }

    public boolean collector() { return data.get(7) != 0; }
    public boolean filter() { return getSlot(2).getItem().is(Juganism.filterUpgrade); }
    public int amount() { return data.get(2); }
    public int kind() { return data.get(3); }
    public int progress() { return data.get(4); }
    public PumpEntity.Status status() { return STATES[Math.clamp(data.get(5), 0, STATES.length - 1)]; }
    public boolean lava() { return data.get(6) != 0; }
    public WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()); }
}
