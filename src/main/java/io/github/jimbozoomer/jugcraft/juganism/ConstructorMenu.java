package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayList;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorEntity.Status;
import static io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.*;

public final class ConstructorMenu extends AbstractContainerMenu {
    public static final int START = 0, STOP = 1, VERIFY = 2, REMOVE = 3, PREV = 4, NEXT = 5,
            TYPE = 6, WIDTH = 8, HEIGHT = 10, DEPTH = 12, GAP = 14, PORTS = 16, TIER = 18, FLAGS = 20,
            MODE = 24, INTO = 40, SINGLE = 45, TAKE = 50, HALF = 55, SHIFT = 60, ALL = 65;
    private static final int FIRST = 32, STRIDE = 4;
    private final SimpleContainerData fields = new SimpleContainerData(FIRST + STRIDE * 5);
    private final Player viewer;
    private final @Nullable ConstructorEntity unit;
    public final BlockPos pos;
    private int start;
    private @Nullable Config cached;

    ConstructorMenu(int id, Inventory inv, BlockPos pos, @Nullable ConstructorEntity unit) {
        super(Juganism.constructorMenu, id);
        this.unit = unit;
        this.pos = pos;
        this.viewer = inv.player;
        var gear = unit == null ? new SimpleContainer(4) : unit.gear;
        for (int i = 0; i < 4; i++) {
            int bay = i;
            addSlot(new Slot(gear, i, i == 0 ? 20 : 258, i == 0 ? 171 : 149 + (i - 1) * 27) {
                @Override public boolean mayPlace(ItemStack stack) { return accepts(bay, stack); }
                @Override public int getMaxStackSize() { return bay == 0 ? 1 : bay == 3 ? 4 : 8; }
            });
        }
        addStandardInventorySlots(inv, 66, 151);
        addDataSlots(fields);
        refresh();
    }

    private static boolean accepts(int bay, ItemStack stack) {
        return switch (bay) {
            case 0 -> stack.getItem() instanceof EnergyItems.Reservoir;
            case 1 -> stack.is(Juganism.speedUpgrade);
            case 2 -> stack.is(Juganism.energyUpgrade);
            case 3 -> stack.is(Juganism.mufflingUpgrade);
            default -> false;
        };
    }

    public Config config() {
        if (cached == null) {
            var values = new ArrayList<Integer>();
            for (int i = 0; i < 8; i++) values.add(fields.get(i));
            values.add(fields.get(8) & 65535 | fields.get(9) << 16);
            cached = Config.read(values);
        }
        return cached;
    }
    @Override public void setData(int key, int value) {
        super.setData(key, value);
        if (key < 10) cached = null;
    }
    public int energy() { return fields.get(10) & 65535 | fields.get(11) << 16; }
    public Status status() { return Status.values()[fields.get(12)]; }
    public boolean busy() { return fields.get(13) == 1; }
    public int total() { return fields.get(14); }
    public int progress() { return fields.get(15); }
    public int missing() { return fields.get(16); }
    public int cost() { return fields.get(17); }
    public int speed() { return fields.get(18); }
    public int rows() { return fields.get(19); }
    public int offset() { return fields.get(20); }
    public int obstructions() { return fields.get(21); }
    public Direction facing() { return Direction.from3DDataValue(fields.get(22)); }
    public boolean enabled() { return fields.get(23) == 1; }
    public @Nullable BlockPos problem() {
        return fields.get(24) == 0 ? null : pos.offset(fields.get(25), fields.get(26), fields.get(27));
    }
    public Item item(int line) { return BuiltInRegistries.ITEM.byId(fields.get(FIRST + line * STRIDE) & 65535); }
    public int goal(int line) { return fields.get(FIRST + line * STRIDE + 1); }
    public int stock(int line) { return fields.get(FIRST + line * STRIDE + 2); }
    public int built(int line) { return fields.get(FIRST + line * STRIDE + 3); }

    private void refresh() {
        if (unit == null) return;
        if (cached != unit.plan.config) {
            cached = unit.plan.config;
            var spec = cached.pack();
            for (int i = 0; i < 9; i++) fields.set(i, spec.get(i) & 65535);
            fields.set(9, cached.modes() >>> 16);
        }
        fields.set(10, (int)unit.energy.getAmount() & 65535);
        fields.set(11, (int)unit.energy.getAmount() >>> 16);
        fields.set(12, unit.status.ordinal());
        fields.set(13, unit.busy() ? 1 : 0);
        fields.set(14, unit.plan.blocks);
        fields.set(15, unit.fitted);
        fields.set(16, unit.missing());
        fields.set(17, unit.cost());
        fields.set(18, unit.rate());
        while (start >= unit.lines.size() && start > 0) start -= 5;
        fields.set(19, unit.lines.size());
        fields.set(20, start);
        fields.set(21, unit.blocked);
        fields.set(22, unit.plan.facing.get3DDataValue());
        fields.set(23, unit.plan.config.enabled() ? 1 : 0);
        var issue = unit.problem();
        fields.set(24, issue == null ? 0 : 1);
        if (issue != null) {
            fields.set(25, issue.getX() - pos.getX());
            fields.set(26, issue.getY() - pos.getY());
            fields.set(27, issue.getZ() - pos.getZ());
        }
        for (int i = 0; i < 5 && start + i < unit.lines.size(); i++) {
            var item = unit.lines.get(start + i);
            int base = FIRST + i * STRIDE;
            fields.set(base, BuiltInRegistries.ITEM.getId(item));
            fields.set(base + 1, unit.required(item));
            fields.set(base + 2, unit.count(item));
            fields.set(base + 3, unit.built(item));
        }
    }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return player == viewer && (unit == null || player instanceof ServerPlayer actor
                && Container.stillValidBlockEntity(unit, player) && unit.permits(actor));
    }

    private boolean configure(int key) {
        var c = unit.plan.config;
        int delta = (key & 1) == 0 ? -1 : 1;
        var kind = c.kind();
        if (key == TYPE || key == TYPE + 1) {
            var kinds = Kind.values();
            return unit.replan(Config.initial(kinds[Math.floorMod(kind.ordinal() + delta, kinds.length)]));
        }
        int w = c.width(), h = c.height(), d = c.depth(), gap = c.gap(), ports = c.ports(),
                flags = c.flags(), tier = c.tier(), modes = c.modes();
        switch (key & ~1) {
            case WIDTH -> w += kind == Kind.TURBINE ? 2 * delta : delta;
            case HEIGHT -> h += delta;
            case DEPTH -> d += delta;
            case GAP -> gap += delta;
            case PORTS -> ports += delta;
            case TIER -> tier += delta;
            default -> {
                if (key >= MODE) {
                    int index = key - MODE;
                    if (index >= ports || kind.modeCount() == 1) return false;
                    int shift = index * 2;
                    int next = (c.mode(index) + 1) % kind.modeCount();
                    modes = (modes & ~(3 << shift)) | next << shift;
                } else flags ^= 1 << (key - FLAGS);
            }
        }
        var next = new Config(kind, w, h, d, gap, ports, flags, tier, modes);
        return !c.equals(next) && unit.replan(next);
    }

    private boolean supply(int key) {
        int index = start + (key - INTO) % 5;
        if (index >= unit.lines.size()) return false;
        var item = unit.lines.get(index);
        if (key < TAKE) return getCarried().is(item) && unit.deposit(getCarried(), key >= SINGLE) > 0;
        if (!getCarried().isEmpty() || unit.count(item) == 0) return false;
        int limit = item.getDefaultMaxStackSize();
        if (key < SHIFT) {
            int count = Math.min(limit, unit.count(item));
            if (key >= HALF) count = (count + 1) / 2;
            setCarried(new ItemStack(item, count));
            unit.take(item, count);
            return true;
        }
        int moved = 0;
        do {
            int n = Math.min(limit, unit.count(item) - moved);
            var out = new ItemStack(item, n);
            if (!moveItemStackTo(out, 4, slots.size(), false)) break;
            moved += n - out.getCount();
            if (!out.isEmpty()) break;
        } while (key >= ALL && moved < unit.count(item));
        unit.take(item, moved);
        return moved > 0;
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (unit == null || !(player instanceof ServerPlayer actor) || !stillValid(player)
                || action < 0 || action >= ALL + 5) return false;
        boolean result = switch (action) {
            case START -> unit.start(actor, Status.CHECK);
            case STOP -> { unit.pause(); yield true; }
            case VERIFY -> unit.start(actor, Status.VERIFY);
            case REMOVE -> unit.start(actor, Status.INSPECT);
            case PREV -> { start = Math.max(0, start - 5); yield true; }
            case NEXT -> { if (start + 5 < unit.lines.size()) start += 5; yield true; }
            default -> {
                if (action >= INTO) yield supply(action);
                if (unit.busy() || !configure(action)) yield false;
                start = 0;
                yield true;
            }
        };
        if (getCarried().isEmpty()) setCarried(ItemStack.EMPTY);
        broadcastChanges();
        return result;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (unit == null || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < 4) {
            if (!moveItemStackTo(stack, 4, slots.size(), true)) return ItemStack.EMPTY;
        } else if (unit.deposit(stack, false) == 0) {
            // Induction Cells belong in Supply. A charged cell must never silently become a plain block.
            if (unit.required(stack.getItem()) > 0 || !moveItemStackTo(stack, 0, 4, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
