package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;

public final class SeparatorMenu extends FluidWorkshopMenu {
    private static final SeparatorEntity.Mode[] MODES = SeparatorEntity.Mode.values();
    private static final SeparatorEntity.Status[] STATES = SeparatorEntity.Status.values();

    SeparatorMenu(int sync, Inventory inventory) {
        this(sync, inventory, new SimpleContainer(2), new SimpleContainerData(SeparatorEntity.FIELDS));
    }
    SeparatorMenu(int sync, Inventory inventory, Container container, ContainerData data) {
        super(Juganism.separatorMenu, sync, inventory, container, data, SeparatorEntity.FIELDS);
    }

    public int amount(int tank) { return data.get(2 + tank) & 65535 | data.get(13 + tank) << 16; }
    public boolean large() { return data.get(16) == 1; }
    public int tankSize(int tank) { return SeparatorEntity.tankSize(large(), tank); }
    public int batches() {
        var speed = getSlot(0).getItem();
        return large() ? LargeMachine.batches(speed) : SeparatorEntity.speed(speed);
    }
    public int kind(int tank) { return data.get(5 + tank); }
    public SeparatorEntity.Mode mode(int index) { return MODES[Math.clamp(data.get(8 + index), 0, MODES.length - 1)]; }
    public int cost() { return data.get(12); }
    public int cycles() { return data.get(10); }
    public SeparatorEntity.Status status() { return STATES[Math.clamp(data.get(11), 0, STATES.length - 1)]; }
    public int capacity() {
        return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()).capacity(large() ? LargeMachine.CAPACITY : SeparatorEntity.CAPACITY);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button >= DRAW) return super.clickMenuButton(player, button);
        if (button < 0 || button > 1 || !(container instanceof SeparatorEntity cell)
                || !stillValid(player) || !cell.canOpen(player)
                || !Juganism.canModify(player, player.level(), cell.getBlockPos(), net.minecraft.core.Direction.UP,
                player.getMainHandItem())) return false;
        cell.changeMode(button);
        return true;
    }
}
