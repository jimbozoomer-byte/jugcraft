package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public final class PlenisherMenu extends FluidWorkshopMenu {
    private static final PlenisherEntity.Status[] STATES = PlenisherEntity.Status.values();

    PlenisherMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(PlenisherEntity.FIELDS));
    }
    PlenisherMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Juganism.plenisherMenu, id, inventory, container, data, PlenisherEntity.FIELDS);
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (button != 0) return super.clickMenuButton(player, button);
        if (!(container instanceof PlenisherEntity machine) || !stillValid(player) || !machine.canOpen(player)
                || !Juganism.canModify(player, player.level(), machine.getBlockPos(), Direction.UP, getCarried()))
            return false;
        machine.restart();
        return true;
    }
    public int amount() { return data.get(2); }
    public int kind() { return data.get(3); }
    public int progress() { return data.get(4); }
    public PlenisherEntity.Status status() { return STATES[Math.clamp(data.get(5), 0, STATES.length - 1)]; }
    public int filled() { return data.get(6); }
    public WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()); }
}
