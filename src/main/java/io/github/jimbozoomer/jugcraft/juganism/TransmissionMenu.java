package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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

public final class TransmissionMenu extends AbstractContainerMenu {
    public static final int PREVIOUS = 5, NEXT = 6, REMOVE = 7;
    private static final int SET_RATE = 32;
    private final SimpleContainerData data = new SimpleContainerData(26);
    private final @Nullable TransmissionEntity unit;
    private final Player owner;
    private Line selection = Line.ENERGY;
    private int index;
    private TransmissionEntity.@Nullable Target shown;

    TransmissionMenu(int id, Inventory inv, @Nullable TransmissionEntity unit) {
        super(Juganism.transmissionMenu, id);
        this.unit = unit;
        owner = inv.player;
        Container slots = unit == null ? new SimpleContainer(2) : unit;
        addSlot(new Slot(slots, 0, 209, 62) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof Chargeable && stack.getCount() == 1 && Chargeable.energy(stack) > 0;
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(slots, 1, 240, 62) {
            @Override public boolean mayPlace(ItemStack stack) { return QioStorage.accepts(ItemVariant.of(stack)); }
        });
        addStandardInventorySlots(inv, 55, 151);
        addDataSlots(data);
        refresh();
    }

    public static String name(Line line) {
        return switch (line) {
            case ENERGY -> "Power";
            case ITEMS -> "Items";
            case LIQUID -> "Liquid";
            case CHEMICAL -> "Chemical";
            case HEAT -> "Heat";
        };
    }

    public static int rateCommand(Line line, int rate) {
        return SET_RATE + rate * TransmissionEntity.LINES.length + line.ordinal();
    }

    private void write(int field, int value) {
        data.set(field, value & 65535);
        data.set(field + 1, value >>> 16);
    }
    private int read(int field) { return (data.get(field) & 65535) | (data.get(field + 1) << 16); }
    public Line line() { return TransmissionEntity.LINES[data.get(0)]; }
    public TransmissionEntity.State state() { return TransmissionEntity.State.values()[data.get(1)]; }
    public int amount() { return read(2); }
    public int rate() { return read(4); }
    public int sent() { return read(6); }
    public int count() { return data.get(8); }
    public int number() { return data.get(9) + 1; }
    public BlockPos pos() { return new BlockPos(read(10), read(12), read(14)); }
    public Direction face() { return Direction.values()[data.get(16)]; }
    public boolean online() { return data.get(17) != 0; }
    public String block() { return BuiltInRegistries.BLOCK.byId(read(18)).getName().getString(); }
    public String material() {
        if (line() == Line.ITEMS && getSlot(1).hasItem()) return getSlot(1).getItem().getHoverName().getString();
        if ((line() == Line.LIQUID || line() == Line.CHEMICAL) && read(20) >= 0)
            return net.minecraft.network.chat.Component.translatable(
                    BuiltInRegistries.FLUID.getKey(BuiltInRegistries.FLUID.byId(read(20))).toLanguageKey("block")).getString();
        return name(line());
    }
    public int energy() { return read(22); }
    public int temperature() { return read(24); }

    private void refresh() {
        if (unit == null) return;
        var route = unit.route(selection);
        data.set(0, selection.ordinal());
        data.set(1, route.state.ordinal());
        write(2, (int)Math.ceil(unit.amount(selection)));
        write(4, route.rate);
        write(6, (int)Math.round(route.sent));
        data.set(8, route.links.size());
        if (index >= route.links.size()) index = 0;
        data.set(9, index);
        shown = route.links.isEmpty() ? null : route.links.get(index);
        if (shown != null) {
            var pos = shown.pos();
            write(10, pos.getX());
            write(12, pos.getY());
            write(14, pos.getZ());
            data.set(16, shown.face().ordinal());
            var world = unit.getLevel();
            data.set(17, world != null && world.hasChunkAt(pos) && world.getBlockState(pos).is(shown.block()) ? 1 : 0);
            write(18, BuiltInRegistries.BLOCK.getId(shown.block()));
        }
        write(20, unit.fluidId(selection));
        write(22, (int)unit.energy.getAmount());
        write(24, (int)unit.temperature());
    }
    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }
    @Override public boolean stillValid(Player actor) {
        return actor == owner && actor.isAlive() && !actor.isSpectator()
                && (!(actor instanceof ServerPlayer) || unit != null && unit.stillValid(actor));
    }
    @Override public boolean clickMenuButton(Player actor, int button) {
        if (unit == null || !stillValid(actor) || button < 0) return false;
        if (button < TransmissionEntity.LINES.length) {
            selection = TransmissionEntity.LINES[button];
            index = 0;
        } else if (button >= SET_RATE) {
            int code = button - SET_RATE;
            if (code % TransmissionEntity.LINES.length != selection.ordinal()
                    || !unit.setRate(selection, code / TransmissionEntity.LINES.length)) return false;
        } else {
            int size = unit.route(selection).links.size();
            if (size == 0) return false;
            if (button == PREVIOUS || button == NEXT) index = Math.floorMod(index + (button == NEXT ? 1 : -1), size);
            else if (button != REMOVE || shown == null || !unit.remove(shown)) return false;
        }
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player actor, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(actor)) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(actor)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        if (index < 2 ? !moveItemStackTo(stack, 2, slots.size(), true) : !moveItemStackTo(stack, 0, 2, false))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(actor, stack);
        return original;
    }
}
