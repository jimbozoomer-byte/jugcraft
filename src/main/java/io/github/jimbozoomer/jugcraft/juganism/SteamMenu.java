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
public final class SteamMenu extends AbstractContainerMenu {
    private final @Nullable SteamPlant port, master;
    private final DataSlot[] fields = new DataSlot[39];

    SteamMenu(int sync, Inventory player) { this(sync, player, null); }
    SteamMenu(int sync, Inventory player, @Nullable SteamPlant valve) {
        super(Juganism.steamMenu, sync);
        port = valve;
        master = port == null ? null : port.resolve();
        addStandardInventorySlots(player, 39, 146);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(master == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return read(master, field); }
                @Override public void set(int value) {}
            });
        }
    }

    private int read(SteamPlant master, int field) {
        var shape = master.layout();
        if (shape == null) return 0;
        if (field < 10) return switch (field) {
            case 0 -> master.turbine() ? 1 : 0;
            case 1 -> shape.box().width();
            case 2 -> shape.box().height();
            case 3 -> shape.box().depth();
            case 4 -> shape.activeParts().size();
            case 5 -> shape.blades();
            case 6 -> shape.coils();
            case 7 -> shape.vents();
            case 8 -> shape.condensers();
            default -> Math.clamp(Math.round(master.temperature() * 10), 0, 32767);
        };
        if (field == 38) return port.selectedGauge();
        if (field < 18 || field >= 30) {
            var tank = master.gauge((field < 18 ? field - 10 : field - 22) / 4);
            if (tank == null) return 0;
            long value = ((field - 10) % 4 < 2 ? tank.getAmount() : tank.getCapacity()) / SteamPlant.MB;
            return (int)(value >> ((field % 2) * 16)) & 65535;
        }
        if (field < 24) {
            long value = field < 21 ? master.storedEnergy() : shape.energy();
            return (int)(value >> ((field % 3) * 16)) & 65535;
        }
        int value = field < 26 ? master.flow() : field < 28 ? master.generated() : shape.limit();
        return value >> ((field % 2) * 16) & 65535;
    }

    private int part(int offset) { return fields[offset].get() & 65535; }
    private int pair(int offset) { return part(offset) | part(offset + 1) << 16; }
    private long triple(int offset) { return Integer.toUnsignedLong(pair(offset)) | (long)part(offset + 2) << 32; }
    public boolean turbine() { return part(0) != 0; }
    public String size() { return part(1) + " x " + part(2) + " x " + part(3); }
    public int parts() { return part(4); }
    public int blades() { return part(5); }
    public int coils() { return part(6); }
    public int vents() { return part(7); }
    public int condensers() { return part(8); }
    public double temperature() { return part(9) / 10.0; }
    private int offset(int tank) { return (tank < 2 ? 10 : 22) + 4 * tank; }
    public int amount(int tank) { return pair(offset(tank)); }
    public int capacity(int tank) { return pair(offset(tank) + 2); }
    public int selectedGauge() { return part(38); }
    public long energy() { return triple(18); }
    public long maxEnergy() { return triple(21); }
    public int flow() { return pair(24); }
    public int generated() { return pair(26); }
    public int limit() { return pair(28); }

    @Override public boolean stillValid(Player player) {
        return port == null || master != null && Container.stillValidBlockEntity(port, player)
                && port.resolve() == master && Juganism.canModify(player, player.level(), port.getBlockPos(),
                        Direction.UP, ItemStack.EMPTY);
    }

    public static final int FILL = FluidWorkshopMenu.DRAW + 4;
    @Override public boolean clickMenuButton(Player player, int button) {
        if (master == null || !stillValid(player)) return false;
        if (button < FluidWorkshopMenu.DRAW || button >= FILL + 4) return false;
        boolean draw = button < FILL;
        var tank = master.gauge(button - (draw ? FluidWorkshopMenu.DRAW : FILL));
        if (tank == null || !GaugeDropper.move(getCarried(), tank, draw)) return false;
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
