package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.LargeGeneratorBlock.Kind;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class LargeGeneratorMenu extends AbstractContainerMenu {
    private static final WindTowerBlock.Wind[] WIND = WindTowerBlock.Wind.values();
    private static final Kind[] KINDS = Kind.values();
    private static final LargeGeneratorEntity.Status[] STATES = LargeGeneratorEntity.Status.values();
    private static final GeneratorFuel.Fuel[] FUELS = GeneratorFuel.Fuel.values();
    private final @Nullable LargeGeneratorEntity unit;
    private final Player owner;
    private final SimpleContainerData data = new SimpleContainerData(16);

    LargeGeneratorMenu(int sync, Inventory inv, @Nullable LargeGeneratorEntity unit) {
        super(Juganism.largeGeneratorMenu, sync);
        this.unit = unit;
        owner = inv.player;
        Container slots = unit == null ? new SimpleContainer(3) : unit;
        addSlot(new Slot(slots, 0, 14, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return LargeGeneratorFuel.accepts(kind(), stack); }
            @Override public boolean isActive() { return kind().volume > 0; }
        });
        addSlot(new Slot(slots, 1, 14, 69) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean isActive() { return kind().volume > 0; }
        });
        addSlot(new Slot(slots, 2, 192, 34) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof Chargeable && stack.getCount() == 1;
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        addStandardInventorySlots(inv, 30, 116);
        addDataSlots(data);
        refresh();
    }

    private void write(int index, int value) {
        data.set(index, value & 65535);
        data.set(index + 1, value >>> 16);
    }
    private int read(int index) { return (data.get(index) & 65535) | (data.get(index + 1) << 16); }
    public Kind kind() { return KINDS[Math.clamp(data.get(0), 0, KINDS.length - 1)]; }
    public LargeGeneratorEntity.Status status() { return STATES[Math.clamp(data.get(1), 0, STATES.length - 1)]; }
    public WindTowerBlock.Wind wind() { return WIND[Math.clamp(data.get(15), 0, WIND.length - 1)]; }
    public int stored() { return read(2); }
    public int generated() { return read(4); }
    public int sent() { return read(6); }
    public int amount() { return read(8); }
    public int ambient() { return read(10); }
    public int credit() { return read(12); }
    public String fuel() {
        if (kind() == Kind.HEAT) return "Lava";
        return FUELS[Math.clamp(data.get(14), 0, FUELS.length - 1)].title;
    }

    private void refresh() {
        if (unit == null) return;
        data.set(0, unit.machine.kind.ordinal());
        data.set(1, unit.status.ordinal());
        write(2, (int)unit.energy.getAmount());
        write(4, unit.generation);
        write(6, unit.sent);
        write(8, unit.tank.millibuckets());
        write(10, Math.max(0, unit.passive));
        write(12, unit.tank.credit);
        data.set(14, LargeGeneratorFuel.gas(unit.tank.variant).ordinal());
        data.set(15, unit.wind.ordinal());
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player actor) {
        return actor == owner && actor.isAlive() && !actor.isSpectator()
                && (!(actor instanceof ServerPlayer) || unit != null && unit.stillValid(actor));
    }
    @Override public ItemStack quickMoveStack(Player actor, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(actor)) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(actor)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        if (index < 3 ? !moveItemStackTo(stack, 3, slots.size(), true) : !moveItemStackTo(stack, 0, 3, false))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(actor, stack);
        return original;
    }
}
