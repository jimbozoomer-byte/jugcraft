package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryEntity.*;

public final class RefineryMenu extends AbstractContainerMenu {
    public static final int FALLBACK = 6, SIGNAL = 7, ROUTE = 8, PREV = 9, NEXT = 10, CHECK = 11;
    private final @Nullable RefineryEntity unit;
    private final Player viewer;
    private final SimpleContainerData data = new SimpleContainerData(56);
    public final BlockPos pos;

    RefineryMenu(int id, Inventory inv, BlockPos pos, @Nullable RefineryEntity unit) {
        super(Juganism.refineryMenu, id);
        this.unit = unit;
        this.pos = pos;
        viewer = inv.player;
        var stock = unit == null ? new SimpleContainer(9) : unit.ore;
        for (int i = 0; i < 9; i++) addSlot(new Slot(stock, i, 54 + i * 18, 124) {
            @Override public boolean mayPlace(ItemStack stack) { return RefineryRecipes.accepts(stack); }
        });
        addStandardInventorySlots(inv, 54, 148);
        addDataSlots(data);
        refresh();
    }

    private void put(int p, long value) {
        data.set(p, (int)value & 65535);
        data.set(p + 1, (int)(value >>> 16) & 65535);
    }
    private int get(int p) { return (data.get(p) & 65535) | (data.get(p + 1) << 16); }
    private long total(int p) { return Integer.toUnsignedLong(get(p)) | (long)get(p + 2) << 32; }
    public Status status() { return Status.values()[data.get(0)]; }
    public int level() { return Math.max(1, data.get(1)); }
    public boolean fallback() { return data.get(2) != 0; }
    public int signal() { return data.get(3); }
    public Route route() { return Route.values()[data.get(4)]; }
    public int frequency() { return data.get(5); }
    public boolean module() { return data.get(6) != 0; }
    public int speed() { return data.get(7); }
    public boolean output() { return data.get(8) != 0; }
    public int running() { return data.get(9); }
    public int progress() { return data.get(10); }
    public int duration() { return data.get(11); }
    public ItemStack result() { return new ItemStack(BuiltInRegistries.ITEM.byId(data.get(12) & 65535)); }
    public int quantity() { return get(13); }
    public int energy() { return get(15); }
    public int mb(int i) { return get(17 + i * 2); }
    public boolean formed() { return data.get(25) != 0; }
    public String fault() {
        if (formed()) return "";
        return switch (RefineryLayout.Fault.values()[data.get(26)]) {
            case NONE -> "Checking frame";
            case CHUNK -> "Waiting for chunks";
            case BLOCK -> data.get(27) == 0 ? "Clear this cell" : RefineryBlock.Part.values()[data.get(27) - 1]
                    .block().getName().getString().replace("Ore Refinery ", "");
            case CLAIM -> "Protected area";
            case OVERLAP -> "Overlaps a refinery";
            case INPUTS -> "Needs five inputs";
            case ENERGY -> "Needs Energy Port";
            case OUTPUT -> "Too many outputs";
            case MODULE -> "Two modules";
        };
    }
    public @Nullable BlockPos problem() {
        return !formed() && data.get(31) != 0 ? pos.offset(data.get(28), data.get(29), data.get(30)) : null;
    }
    public long processed() { return total(32); }
    public long produced() { return total(36); }
    public long spent() { return total(40); }
    public int draw() { return get(44); }
    public boolean linked() { return data.get(46) != 0; }
    public int selected() { return data.get(47) - 1; }
    public boolean canSmelt() { return data.get(48) != 0; }
    public ItemStack sample() { return selected() < 0 ? new ItemStack(Items.IRON_ORE) : getSlot(selected()).getItem(); }

    private void refresh() {
        if (unit == null || !(unit.getLevel() instanceof ServerLevel world)) return;
        var layout = unit.layout;
        var job = unit.job;
        data.set(0, unit.status.ordinal());
        data.set(1, unit.maximum);
        data.set(2, unit.fallback ? 1 : 0);
        data.set(3, unit.signal);
        data.set(4, unit.route.ordinal());
        data.set(5, unit.frequency);
        data.set(6, unit.formed && layout.module ? 1 : 0);
        data.set(7, unit.formed ? layout.accelerators : 0);
        data.set(8, unit.formed && layout.output != null ? 1 : 0);
        data.set(9, job == null ? 0 : job.level());
        data.set(10, job == null ? 0 : job.progress());
        data.set(11, job == null ? 0 : job.duration());
        data.set(12, job == null ? 0 : BuiltInRegistries.ITEM.getId(job.product().getItem()));
        put(13, job == null ? 0 : job.quantity());
        put(15, unit.energy.getAmount());
        for (int i = 0; i < 4; i++) put(17 + 2 * i, unit.tanks[i] / MB);
        data.set(25, unit.formed ? 1 : 0);
        data.set(26, layout.fault.ordinal());
        data.set(27, layout.expected == null ? 0 : layout.expected.ordinal() + 1);
        if (layout.problem != null) {
            var delta = layout.problem.subtract(pos);
            data.set(28, delta.getX());
            data.set(29, delta.getY());
            data.set(30, delta.getZ());
        }
        data.set(31, layout.problem == null ? 0 : 1);
        put(32, unit.processed); put(34, unit.processed >>> 32);
        put(36, unit.produced); put(38, unit.produced >>> 32);
        put(40, unit.spent); put(42, unit.spent >>> 32);
        put(44, job == null || job.complete() ? 0 : job.debit());
        boolean linked = false;
        if (unit.owner != null && module()) {
            if (unit.route == Route.QUANTUM) linked = (QuantumStore.get(world).active(unit.owner) & (1 << frequency())) != 0;
            if (unit.route == Route.QIO) linked = QioStorage.get(world).open(new QioStorage.Channel(unit.owner, frequency())).size() > 0;
        }
        data.set(46, linked ? 1 : 0);
        data.set(47, 0);
        for (int i = 0; i < 9; i++) {
            int slot = (unit.nextSlot + i) % 9;
            if (!unit.ore.getItem(slot).isEmpty()) { data.set(47, slot + 1); break; }
        }
        data.set(48, RefineryRecipes.recipe(world, sample(), 1) == null ? 0 : 1);
    }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        if (viewer != player || !player.isAlive()) return false;
        if (unit == null) return true;
        if (!(player instanceof ServerPlayer actor) || !unit.permits(actor) || !player.level().hasChunkAt(pos)
                || player.level().getBlockEntity(pos) != unit) return false;
        if (pos.closerToCenterThan(player.position(), 8)) return true;
        if (unit.formed) for (var p : unit.layout.corners) if (p.closerToCenterThan(player.position(), 8)) return true;
        return false;
    }
    @Override public boolean clickMenuButton(Player player, int action) {
        if (unit == null || !stillValid(player) || !(unit.getLevel() instanceof ServerLevel world)) return false;
        if (action >= 1 && action <= 5) unit.maximum = action;
        else if (action == FALLBACK) unit.fallback = !unit.fallback;
        else if (action == SIGNAL) unit.signal = (unit.signal + 1) % 3;
        else if (action == CHECK) unit.form(world);
        else if (!unit.formed || !unit.layout.module) return false;
        else if (action == ROUTE) unit.route = Route.values()[(unit.route.ordinal() + 1) % 3];
        else if (action == PREV || action == NEXT) unit.frequency = (unit.frequency + (action == NEXT ? 1 : 15)) % 16;
        else return false;
        unit.wake();
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < 9 ? !moveItemStackTo(stack, 9, slots.size(), true)
                : !RefineryRecipes.accepts(stack) || !moveItemStackTo(stack, 0, 9, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
