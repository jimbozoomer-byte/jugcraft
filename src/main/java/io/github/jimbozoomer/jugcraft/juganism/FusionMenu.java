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
public final class FusionMenu extends AbstractContainerMenu {
    private final @Nullable FusionPlant port, master;
    private final DataSlot[] fields = new DataSlot[18];

    FusionMenu(int sync, Inventory player, @Nullable FusionPlant valve) {
        super(Juganism.fusionMenu, sync);
        port = valve;
        master = port == null ? null : port.resolve();
        addStandardInventorySlots(player, 55, 151);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(master == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return read(master, field); }
                @Override public void set(int value) {}
            });
        }
    }

    private int read(FusionPlant plant, int field) {
        if (field < 10) return (plant.amount(field / 2) >>> (16 * (field & 1))) & 65535;
        return switch (field) {
            case 10 -> plant.stored() & 65535;
            case 11 -> plant.stored() >>> 16;
            case 12 -> plant.charge() & 65535;
            case 13 -> plant.charge() >>> 16;
            case 14 -> plant.rate();
            case 15 -> plant.last();
            case 16 -> plant.status().ordinal();
            default -> (plant.enabled() ? 1 : 0) | (plant.fitted() ? 2 : 0) | (plant.primed() ? 4 : 0)
                    | (port.isPort() ? 8 : 0) | (port.output() ? 16 : 0);
        };
    }
    // Five gauges need separate ranges for draw and fill. The smaller workshop menus have only three.
    public static final int FILL = FluidWorkshopMenu.DRAW + 5;
    private static final FusionPlant.Status[] STATES = FusionPlant.Status.values();
    private int part(int i) { return fields[i].get() & 65535; }
    private int wide(int i) { return part(i) | part(i + 1) << 16; }
    public int amount(int i) { return wide(i * 2); }
    public int capacity(int i) { return i < 3 ? FusionPlant.TANK : FusionPlant.COOLANT; }
    public int stored() { return wide(10); }
    public int charge() { return wide(12); }
    public int rate() { return part(14); }
    public int last() { return part(15); }
    public int power() { return last() * FusionPlant.YIELD; }
    public String status() { return STATES[Math.min(part(16), STATES.length - 1)].label; }
    public boolean enabled() { return (part(17) & 1) != 0; }
    public boolean fitted() { return (part(17) & 2) != 0; }
    public boolean primed() { return (part(17) & 4) != 0; }
    public boolean isPort() { return (part(17) & 8) != 0; }
    public boolean output() { return (part(17) & 16) != 0; }

    @Override public boolean stillValid(Player player) {
        return port == null || master != null && Container.stillValidBlockEntity(port, player)
                && port.resolve() == master && Juganism.canModify(player, player.level(), port.getBlockPos(),
                        Direction.UP, ItemStack.EMPTY);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer server)
                || master == null || port == null || !stillValid(player)) return false;
        if (button == 0 && port.isPort()) port.switchMode(server.level());
        else if (button == 1) master.toggle();
        else if (button == 2 || button == 3) master.adjust(button == 2 ? -1 : 1);
        else {
            boolean draw = button < FILL;
            int index = button - (draw ? FluidWorkshopMenu.DRAW : FILL);
            if (index < 0 || index >= 5 || !GaugeDropper.move(getCarried(), master.gauge(index), draw)) return false;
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
