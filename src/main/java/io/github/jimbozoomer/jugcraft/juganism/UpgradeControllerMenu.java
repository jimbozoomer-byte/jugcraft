package io.github.jimbozoomer.jugcraft.juganism;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerModule.ALL;
import static io.github.jimbozoomer.jugcraft.juganism.UpgradeControllerEntity.*;

public final class UpgradeControllerMenu extends AbstractContainerMenu {
    public static final int SCAN = 0, CANCEL = 1, APPLY = 2, MAX = 3, REDSTONE = 4, PREV = 5, NEXT = 6,
            TOGGLE = 7, LESS = 10, MORE = 13, LIMIT = 16, SELECT = 20, TAKE = 30, TAKE_ALL = 40,
            DEPOSIT = 50, ONE = 51, GATHER = 52;
    private static final int STOCK = 20, ROW = 30, STRIDE = 6;
    private final SimpleContainerData fields = new SimpleContainerData(ROW + STRIDE * 3);
    private final @Nullable UpgradeControllerEntity unit;
    private final Player viewer;
    public final BlockPos pos;
    private int start;
    private UpgradeControllerSurvey lastSurvey;
    private int lastType = -1;
    private boolean lastComplete;
    private List<UpgradeControllerSurvey.Group> groups = List.of();

    UpgradeControllerMenu(int id, Inventory inv, BlockPos pos, @Nullable UpgradeControllerEntity unit) {
        super(Juganism.upgradeControllerMenu, id);
        this.unit = unit;
        viewer = inv.player;
        this.pos = pos;
        var equipment = unit == null ? new SimpleContainer(2) : unit.equipment;
        addSlot(new Slot(equipment, 0, 19, 173) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof EnergyItems.Reservoir; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(equipment, 1, 253, 173) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.speedUpgrade); }
            @Override public int getMaxStackSize() { return 8; }
        });
        addStandardInventorySlots(inv, 64, 151);
        addDataSlots(fields);
        refresh();
    }

    public int energy() { return fields.get(0) & 65535 | fields.get(1) << 16; }
    public int stock(int i) { return fields.get(STOCK + i); }
    public int selected() { return fields.get(2); }
    public boolean busy() { return fields.get(3) == 1; }
    public boolean scanned() { return fields.get(4) == 1; }
    public int signal() { return fields.get(5); }
    public int offset() { return fields.get(6); }
    public int rows() { return fields.get(7); }
    public int shortfall() { return fields.get(8) & 65535; }
    public int returning() { return fields.get(9) & 65535; }
    public int managed() { return fields.get(10); }
    public boolean partial() { return fields.get(11) == 1; }
    public int skipped() { return fields.get(12); }
    public int cost() { return fields.get(17) & 65535; }
    public int demand() { return fields.get(18) & 65535; }
    public int capacity() { return ENERGY; }
    public int count(int i) { return fields.get(ROW + i * STRIDE + 1); }
    public int installed(int i) { return fields.get(ROW + i * STRIDE + 2) & 65535; }
    public boolean enabled(int i) { return fields.get(ROW + i * STRIDE + 3) == 1; }
    public int desired(int i) { return fields.get(ROW + i * STRIDE + 4); }
    public int returns(int i) { return fields.get(ROW + i * STRIDE + 5) & 65535; }
    public Block block(int i) { return BuiltInRegistries.BLOCK.byId(fields.get(ROW + i * STRIDE) & 65535); }

    public String status() {
        int progress = fields.get(14) & 65535, total = fields.get(15) & 65535, held = fields.get(16) & 65535;
        return switch (fields.get(13)) {
            case FIRST, READY -> "Press Scan";
            case SCANNING -> "Scanning " + progress + "/" + total;
            case APPLYING -> "Applying " + progress + "/" + total;
            case POWER -> "Need power";
            case SIGNAL -> "Redstone stop";
            case STOP -> "Stopped";
            case CHANGED -> skipped() + " skipped";
            case DONE -> held > 0 ? held + " held" : shortfall() > 0 ? shortfall() + " missing" : "Done";
            case NOTHING -> "No changes";
            default -> rows() == 0 ? "None in range" : partial() ? "Partial scan" : "Scanned";
        };
    }

    private void refresh() {
        if (unit == null) return;
        var survey = unit.survey;
        int type = unit.selected;
        if (lastSurvey != survey || lastType != type || lastComplete != survey.complete) {
            lastSurvey = survey;
            lastType = type;
            lastComplete = survey.complete;
            groups = survey.rows(type);
            start = 0;
        }
        fields.set(0, (int)unit.energy.getAmount() & 65535);
        fields.set(1, (int)unit.energy.getAmount() >> 16);
        fields.set(2, type);
        fields.set(3, unit.busy() ? 1 : 0);
        fields.set(4, survey.complete ? 1 : 0);
        fields.set(5, unit.redstone);
        fields.set(6, start);
        fields.set(7, groups.size());
        int net = 0, returns = 0, managed = 0;
        for (var row : groups) if (row.managed) {
            net += row.need(type);
            returns += row.excess[type];
            managed++;
        }
        fields.set(8, Math.max(0, net - unit.stock[type]));
        fields.set(9, returns);
        fields.set(10, managed);
        fields.set(11, survey.partial ? 1 : 0);
        fields.set(12, survey.skipped);
        fields.set(13, unit.status);
        fields.set(14, survey.moved);
        fields.set(15, survey.total);
        fields.set(16, survey.held);
        fields.set(17, unit.cost());
        fields.set(18, net + returns);
        for (int i = 0; i < ALL.length; i++) fields.set(STOCK + i, unit.stock[i]);
        for (int i = 0; i < 3; i++) {
            int base = ROW + STRIDE * i;
            if (i + start >= groups.size()) { fields.set(base + 1, 0); continue; }
            var row = groups.get(start + i);
            fields.set(base, BuiltInRegistries.BLOCK.getId(row.block));
            fields.set(base + 1, row.machines.size());
            fields.set(base + 2, row.installed[type]);
            fields.set(base + 3, row.managed ? 1 : 0);
            fields.set(base + 4, row.wanted[type]);
            fields.set(base + 5, row.excess[type]);
        }
    }

    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return player == viewer && (unit == null || player instanceof ServerPlayer actor
                && Container.stillValidBlockEntity(unit, player) && unit.permits(actor));
    }

    private boolean withdraw(int type, boolean all) {
        var item = ALL[type].item();
        int original = unit.stock[type];
        while (unit.stock[type] > 0) {
            var stack = new ItemStack(item, Math.min(unit.stock[type], item.getDefaultMaxStackSize()));
            int before = stack.getCount();
            if (!moveItemStackTo(stack, 2, slots.size(), false)) break;
            unit.stock[type] -= before - stack.getCount();
            if (!all || !stack.isEmpty()) break;
        }
        return unit.stock[type] != original;
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (unit == null || !(player instanceof ServerPlayer actor) || !stillValid(player)
                || action < 0 || action >= GATHER + ALL.length) return false;
        refresh();
        int type = unit.selected;
        if (action == CANCEL) unit.stop();
        else if (action == REDSTONE) { unit.redstone = (unit.redstone + 1) % 3; unit.wake(); }
        else if (action == DEPOSIT || action == ONE) {
            if (unit.deposit(getCarried(), action == ONE) == 0) return false;
            if (getCarried().isEmpty()) setCarried(ItemStack.EMPTY);
        } else if (action >= GATHER) {
            var mod = ALL[action - GATHER];
            for (int i = 2; i < slots.size(); i++) {
                var slot = getSlot(i);
                if (mod.plain(slot.getItem()) && unit.deposit(slot.getItem(), false) > 0) slot.setChanged();
            }
        } else if (action >= TAKE && action < DEPOSIT) {
            if (!getCarried().isEmpty() || !withdraw((action - TAKE) % 10, action >= TAKE_ALL)) return false;
        } else if (action == PREV) start = Math.max(0, start - 3);
        else if (action == NEXT) { if (start + 3 < groups.size()) start += 3; }
        else if (unit.busy()) return false;
        else if (action == SCAN || action == APPLY) unit.start(actor, action == SCAN);
        else if (action >= SELECT && action < TAKE) {
            unit.selected = action - SELECT;
            unit.status = unit.survey.complete ? FOUND : READY;
        } else if (action == MAX) {
            for (var group : groups) if (group.managed) group.goal(type, ALL[type].limit);
            unit.status = FOUND;
        } else if (action >= TOGGLE && action < LIMIT + 3) {
            int index = start + (action - TOGGLE) % 3;
            if (index >= groups.size()) return false;
            var row = groups.get(index);
            if (action < LESS) row.enable(!row.managed);
            else row.goal(type, action < MORE ? row.wanted[type] - 1
                    : action < LIMIT ? row.wanted[type] + 1 : ALL[type].limit);
            unit.status = FOUND;
        } else return false;
        unit.setChanged();
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (unit == null || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (getSlot(0).mayPlace(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (unit.deposit(stack, false) == 0) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
