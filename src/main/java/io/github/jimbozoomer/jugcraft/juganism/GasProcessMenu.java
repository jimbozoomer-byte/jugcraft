package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;

public final class GasProcessMenu extends FluidWorkshopMenu {
    public final GasProcessBlock machine;
    private static final GasProcessEntity.Status[] STATES = GasProcessEntity.Status.values();

    GasProcessMenu(GasProcessBlock machine, int sync, Inventory inventory) {
        this(machine, sync, inventory, new SimpleContainer(2), new SimpleContainerData(GasProcessEntity.FIELDS));
    }
    GasProcessMenu(GasProcessBlock machine, int sync, Inventory inventory, Container container, ContainerData data) {
        super(machine.menu, sync, inventory, container, data, GasProcessEntity.FIELDS);
        this.machine = machine;
    }

    public int amount(int tank) { return data.get(2 + tank) & 65535 | data.get(11 + tank) << 16; }
    public net.minecraft.world.level.material.Fluid fluid(int tank) {
        var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(data.get(5 + tank) & 65535);
        return fluid == null ? net.minecraft.world.level.material.Fluids.EMPTY : fluid;
    }
    public boolean condense() { return data.get(8) != 0; }
    public int cycles() { return data.get(9); }
    public GasProcessEntity.Status status() { return STATES[Math.clamp(data.get(10), 0, STATES.length - 1)]; }
    public int capacity() {
        return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()).capacity(machine.capacity);
    }

    @Override protected boolean hasEnergySlot() { return !machine.solar; }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button >= DRAW) return super.clickMenuButton(player, button);
        if (!machine.rotary || button != 0 || !(container instanceof GasProcessEntity cell)
                || !stillValid(player) || !cell.canOpen(player)
                || !Juganism.canModify(player, player.level(), cell.getBlockPos(), net.minecraft.core.Direction.UP,
                player.getMainHandItem())) return false;
        cell.reverse();
        return true;
    }
}
