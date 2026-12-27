package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity.*;

public final class DigitalMinerMenu extends AbstractContainerMenu {
    public static final int START = 0, RESET = 1, SAMPLE = 2, SILK = 3, ADJUST = 4, FILL = 16, CONFIG = 17;
    public final boolean quantum;
    private final int start;
    private final @Nullable DigitalMinerEntity miner;
    private final Player viewer;
    private final SimpleContainerData data = new SimpleContainerData(25 + 2 * MinerPlan.LIMIT);
    private static final Status[] STATES = Status.values();

    public DigitalMinerMenu(int id, Inventory inv, @Nullable DigitalMinerEntity miner) {
        this(id, inv, miner, miner != null && miner.quantum != null);
    }

    public DigitalMinerMenu(int id, Inventory inv, @Nullable DigitalMinerEntity miner, boolean quantum) {
        super(quantum ? Juganism.quantumMinerMenu : Juganism.minerMenu, id);
        this.quantum = quantum;
        start = quantum ? QuantumMining.SLOTS : SIZE;
        viewer = inv.player;
        this.miner = miner;
        var container = miner == null ? new SimpleContainer(start) : miner;
        for (int i = 0; i < OUTPUTS; i++) {
            addSlot(new Slot(container, i, 10 + (i % 9) * 18, 55 + (i / 9) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(container, BATTERY, 156, 27) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof EnergyItems.Reservoir; }
        });
        addSlot(new Slot(container, STONE, 10, 113) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.stoneUpgrade); }
        });
        addSlot(new Slot(container, ANCHOR, 156, 113) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.anchorUpgrade); }
        });
        if (quantum) for (int i = QuantumMining.SPEED; i <= QuantumMining.FILLER; i++) {
            int index = i;
            addSlot(new Slot(container, i, 187 + 35 * (i - SIZE), 162) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (index == QuantumMining.FILLER) return miner == null ? stack.is(Item.byId(value(21)))
                            : miner.canPlaceItem(index, stack);
                    return paid() == 0 && stack.is(index == QuantumMining.SPEED ? Juganism.speedUpgrade : Juganism.energyUpgrade);
                }
                @Override public int getMaxStackSize() { return index == QuantumMining.FILLER ? 64 : 8; }
                @Override public boolean mayPickup(Player player) {
                    if (index == QuantumMining.FILLER) return true;
                    if (paid() != 0) return false;
                    return index != QuantumMining.ECONOMY || (miner == null ? power() : miner.energy().getAmount()) <= QuantumMining.RESERVE;
                }
            });
        }
        if (quantum) for (int i = 1; i <= MinerPlan.LIMIT; i++) {
            int rule = i;
            addSlot(new Slot(container, QuantumMining.FILLER + i, 179 + 18 * (i - 1), 182) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return miner == null ? stack.is(supply(rule).getItem())
                            : miner.canPlaceItem(QuantumMining.FILLER + rule, stack);
                }
            });
        }
        addStandardInventorySlots(inv, 10, 136);
        addDataSlots(data);
        refresh();
    }

    private void refresh() {
        if (miner == null) return;
        data.set(0, miner.duration());
        setInt(15, (int)miner.energy().getAmount());
        setInt(17, miner.capacity());
        setInt(19, miner.cost());
        if (quantum) {
            setInt(21, Item.getId(miner.survey.plan.replacement()));
            data.set(23, miner.survey.plan.rules().size());
            data.set(24, miner.supplyIndex());
            for (int i = 1; i <= MinerPlan.LIMIT; i++)
                setInt(23 + i * 2, Item.getId(miner.survey.plan.supply(i)));
        }
        data.set(1, miner.paid);
        data.set(8, miner.survey.missed());
        data.set(2, miner.status.ordinal());
        data.set(3, (miner.silk ? 1 : 0) | (miner.enabled ? 2 : 0)
                | (miner.cobble ? 4 : 0) | (miner.anchored ? 8 : 0) | (miner.ready() ? 16 : 0));
        data.set(4, miner.survey.radius);
        data.set(5, miner.survey.low);
        data.set(6, miner.survey.high);
        data.set(7, miner.survey.progress());
        setInt(9, miner.mined);
        setInt(11, miner.denied);
        setInt(13, Item.getId(miner.survey.sample));
    }

    private void setInt(int i, int n) { data.set(i, n & 65535); data.set(i + 1, n >>> 16); }
    private int value(int i) { return (data.get(i) & 65535) | (data.get(i + 1) << 16); }
    public int power() { return value(15); }
    public int duration() { return Math.max(1, data.get(0)); }
    public int capacity() { return Math.max(1, value(17)); }
    public int cost() { return value(19); }
    public int filters() { return data.get(23); }
    public int needed() { return data.get(24); }
    public ItemStack supply(int i) { return Item.byId(value(i == 0 ? 21 : 23 + 2 * i)).getDefaultInstance(); }
    private boolean fitsSupply(ItemStack stack) {
        for (int i = QuantumMining.FILLER; i < start; i++) if (getSlot(i).mayPlace(stack)) return true;
        return false;
    }
    public int paid() { return data.get(1); }
    public Status status() { return STATES[Math.clamp(data.get(2), 0, STATES.length - 1)]; }
    public boolean silk() { return (data.get(3) & 1) != 0; }
    public boolean cobble() { return (data.get(3) & 4) != 0; }
    public boolean anchored() { return (data.get(3) & 8) != 0; }
    public boolean hasStone() { return getSlot(STONE).getItem().is(Juganism.stoneUpgrade); }
    public boolean ready() { return (data.get(3) & 16) != 0; }
    public boolean running() { return (data.get(3) & 2) != 0; }
    public int radius() { return data.get(4); }
    public int low() { return (short)data.get(5); }
    public int high() { return (short)data.get(6); }
    public int progress() { return data.get(7); }
    public int missed() { return data.get(8); }
    public int mined() { return value(9); }
    public int denied() { return value(11); }
    public ItemStack sample() { return Item.byId(value(13)).getDefaultInstance(); }

    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return player == viewer && (miner == null ? player.level().isClientSide() : miner.stillValid(player));
    }
    @Override public boolean clickMenuButton(Player player, int command) {
        if (!(player instanceof ServerPlayer server) || !stillValid(player) || miner == null) return false;
        if (command == CONFIG && quantum && getCarried().isEmpty()) {
            MinerCompanion.open(server, miner, null);
            return true;
        }
        boolean changed = miner.control(server, command, getCarried());
        refresh();
        return changed;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < start) {
            if (!moveItemStackTo(stack, start, slots.size(), true)) return ItemStack.EMPTY;
        } else if (getSlot(BATTERY).mayPlace(stack) || getSlot(STONE).mayPlace(stack) || getSlot(ANCHOR).mayPlace(stack)
                || quantum && (getSlot(QuantumMining.SPEED).mayPlace(stack) || getSlot(QuantumMining.ECONOMY).mayPlace(stack)
                    || fitsSupply(stack))) {
            if (!moveItemStackTo(stack, BATTERY, start, false)) return ItemStack.EMPTY;
        } else if (index < start + 27) {
            if (!moveItemStackTo(stack, start + 27, slots.size(), false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, start, start + 27, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
