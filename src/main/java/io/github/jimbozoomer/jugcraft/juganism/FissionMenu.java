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
public final class FissionMenu extends AbstractContainerMenu {
    private final @Nullable FissionPlant port, master;
    private final DataSlot[] fields = new DataSlot[25];

    FissionMenu(int sync, Inventory player) { this(sync, player, null); }
    FissionMenu(int sync, Inventory player, @Nullable FissionPlant valve) {
        super(Juganism.fissionMenu, sync);
        port = valve;
        master = port == null ? null : port.resolve();
        addStandardInventorySlots(player, 62, 146);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(master == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return read(master, field); }
                @Override public void set(int value) {}
            });
        }
    }

    private static final FissionPlant.Status[] STATES = FissionPlant.Status.values();
    private int read(FissionPlant plant, int field) {
        if (field < 16) {
            var tank = plant.gauge(field / 4);
            long mb = (field % 4 < 2 ? tank.getAmount() : tank.getCapacity()) / FissionPlant.MB;
            return (int)(mb >> ((field % 2) * 16)) & 65535;
        }
        return switch (field) {
            case 16 -> plant.enabled() ? 1 : 0;
            case 17 -> plant.status().ordinal();
            case 18 -> plant.rate();
            case 19 -> plant.limit();
            case 20 -> plant.produced();
            case 21 -> plant.columns();
            case 22 -> port.mode().ordinal();
            case 23 -> plant.sodium() ? 1 : 0;
            default -> plant.canSwitchCoolant() ? 1 : 0;
        };
    }

    private int part(int offset) { return fields[offset].get() & 65535; }
    private int pair(int offset) { return part(offset) | part(offset + 1) << 16; }
    public int amount(int tank) { return pair(4 * tank); }
    public int capacity(int tank) { return pair(4 * tank + 2); }
    public boolean enabled() { return part(16) != 0; }
    public FissionPlant.Status status() { return STATES[part(17)]; }
    public int rate() { return part(18); }
    public int limit() { return part(19); }
    public boolean sodium() { return part(23) != 0; }
    public boolean canSwitchCoolant() { return part(24) != 0; }
    public int flow() { return part(20) * (sodium() ? FissionPlant.SODIUM_PER_BATCH : FissionPlant.STEAM_PER_BATCH); }
    public int columns() { return part(21); }
    public FissionBlock.Mode mode() { return FissionBlock.MODES[part(22)]; }

    @Override public boolean stillValid(Player player) {
        return port == null || master != null && Container.stillValidBlockEntity(port, player)
                && port.resolve() == master && Juganism.canModify(player, player.level(), port.getBlockPos(),
                        Direction.UP, ItemStack.EMPTY);
    }

    // The first three gauges use normal workshop button ids. Leave space for the fourth draw.
    public static final int FILL = FluidWorkshopMenu.DRAW + 4;
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer server)
                || master == null || port == null || !stillValid(player)) return false;
        switch (button) {
            case 0 -> master.toggle();
            case 1 -> master.adjust(-1);
            case 2 -> master.adjust(1);
            case 3 -> port.changeMode(server);
            case 4 -> { if (!master.switchCoolant()) return false; }
            default -> {
                if (button < FluidWorkshopMenu.DRAW || button >= FILL + 4) return false;
                boolean draw = button < FILL;
                var tank = master.gauge(button - (draw ? FluidWorkshopMenu.DRAW : FILL));
                if (!GaugeDropper.move(getCarried(), tank, draw)) return false;
            }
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
