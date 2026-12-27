package io.github.jimbozoomer.jugcraft.juganism;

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

public final class SolarHeatMenu extends AbstractContainerMenu {
    private static final SolarHeatEntity.Status[] STATES = SolarHeatEntity.Status.values();
    private final @Nullable SolarHeatEntity unit;
    private final Player owner;
    private final SimpleContainerData data = new SimpleContainerData(20);

    SolarHeatMenu(int sync, Inventory inv, @Nullable SolarHeatEntity unit) {
        super(Juganism.solarHeatMenu, sync);
        this.unit = unit;
        owner = inv.player;
        Container slots = unit == null ? new SimpleContainer(5) : unit;
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(slots, i, 15 + i * 20, 37) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.reflector); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        addSlot(new Slot(slots, 4, 199, 37) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof Chargeable && stack.getCount() == 1;
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        addStandardInventorySlots(inv, 34, 134);
        addDataSlots(data);
        refresh();
    }

    private void write(int index, int value) {
        data.set(index, value & 65535);
        data.set(index + 1, value >>> 16);
    }
    private int read(int index) { return (data.get(index) & 65535) | (data.get(index + 1) << 16); }
    public SolarHeatEntity.Status status() { return STATES[Math.clamp(data.get(0), 0, STATES.length - 1)]; }
    public int exposure() { return data.get(1); }
    public int stored() { return read(2); }
    public int generated() { return read(4); }
    public int sent() { return read(6); }
    public int water() { return read(8); }
    public int cold() { return read(10); }
    public int hot() { return read(12); }
    public int temperature() { return read(14); }
    public int converted() { return read(16); }
    public int intensity() { return data.get(18); }
    public boolean tracksSun() { return data.get(19) != 0; }

    private void refresh() {
        if (unit == null) return;
        data.set(0, unit.status.ordinal());
        data.set(1, unit.visible);
        write(2, (int)unit.energy.getAmount());
        write(4, unit.generation);
        write(6, unit.sent);
        write(8, unit.water.millibuckets());
        write(10, unit.cold.millibuckets());
        write(12, unit.hot.millibuckets());
        write(14, (int)unit.temperature);
        write(16, unit.converted);
        data.set(18, (int)Math.round(100 * unit.light));
        data.set(19, unit.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
                .getAxis() == net.minecraft.core.Direction.Axis.X ? 1 : 0);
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
        if (index < 5 ? !moveItemStackTo(stack, 5, slots.size(), true) : !moveItemStackTo(stack, 0, 5, false))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(actor, stack);
        return original;
    }
}
