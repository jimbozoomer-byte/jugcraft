package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Open the panel at any valve. A viewer is bound to the clicked port and the original shared reservoir. */
public final class SpsMenu extends AbstractContainerMenu {
    private final @Nullable SpsPlant port, master;
    private final DataSlot[] fields = new DataSlot[9];

    SpsMenu(int sync, Inventory player) { this(sync, player, null); }
    SpsMenu(int sync, Inventory player, @Nullable SpsPlant valve) {
        super(Juganism.spsMenu, sync);
        port = valve;
        master = port == null ? null : port.resolve();
        addStandardInventorySlots(player, 47, 146);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(master == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return read(master, field); }
                @Override public void set(int value) {}
            });
        }
    }

    private int read(SpsPlant plant, int field) {
        return switch (field) {
            case 0 -> (int)(plant.gauge(0).getAmount() / SpsPlant.MB);
            case 1 -> (int)(plant.gauge(1).getAmount() / SpsPlant.MB);
            case 2 -> plant.progress();
            case 3 -> plant.rate();
            case 4 -> plant.energy() & 65535;
            case 5 -> plant.energy() >>> 16;
            case 6 -> plant.coils();
            case 7 -> port.poweredPort() ? 1 : 0;
            default -> port.output() ? 1 : 0;
        };
    }
    private int part(int i) { return fields[i].get() & 65535; }
    public int amount(int tank) { return part(tank); }
    public int capacity(int tank) { return tank == 0 ? SpsPlant.INPUT : SpsPlant.OUTPUT; }
    public int progress() { return part(2); }
    public int rate() { return part(3); }
    public int energy() { return part(4) | part(5) << 16; }
    public int coils() { return part(6); }
    public boolean poweredPort() { return part(7) == 1; }
    public boolean output() { return part(8) == 1; }
    public String status() {
        if (amount(1) >= SpsPlant.OUTPUT) return "Drain antimatter";
        if (rate() > 0) return "Processing";
        if (amount(0) == 0) return "Add polonium";
        if (energy() < SpsPlant.COST) return "Supply JE to a coil";
        return "Ready";
    }

    @Override public boolean stillValid(Player player) {
        return port == null || master != null && Container.stillValidBlockEntity(port, player)
                && port.resolve() == master && Juganism.canModify(player, player.level(), port.getBlockPos(),
                        Direction.UP, ItemStack.EMPTY);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer server)
                || master == null || port == null || !stillValid(player)) return false;
        if (button == 0) port.switchMode(server.level());
        else {
            boolean draw = button < FluidWorkshopMenu.FILL;
            int index = button - (draw ? FluidWorkshopMenu.DRAW : FluidWorkshopMenu.FILL);
            if (index < 0 || index >= 2 || !GaugeDropper.move(getCarried(), master.gauge(index), draw)) return false;
        }
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var target = getSlot(slot);
        if (!target.hasItem()) return ItemStack.EMPTY;
        var stack = target.getItem();
        var original = stack.copy();
        if (!moveItemStackTo(stack, slot < 27 ? 27 : 0, slot < 27 ? 36 : 27, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) target.setByPlayer(ItemStack.EMPTY);
        else target.setChanged();
        target.onTake(player, stack);
        return original;
    }
}
