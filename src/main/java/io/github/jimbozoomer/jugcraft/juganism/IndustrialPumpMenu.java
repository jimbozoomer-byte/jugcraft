package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpEntity.*;

public final class IndustrialPumpMenu extends AbstractContainerMenu {
    public final IndustrialPumpBlock machine;
    public final int inventoryStart;
    private final Player viewer;
    private final Container box;
    private final ContainerData data;
    public static final int BEGIN = 0, EXPORT = 1, PORT = 2, INVERSE = 3, CHANNEL = 4, DRAW = 5, POWER_LINK = 6,
            SELECT = 10, FILTER_SLOT = 20, REMOVE = 24, ZONE = 30;
    private static final Status[] STATES = Status.values();

    IndustrialPumpMenu(IndustrialPumpBlock machine, int id, Inventory player) {
        this(machine, id, player, new SimpleContainer(SLOTS), new SimpleContainerData(FIELDS));
    }
    IndustrialPumpMenu(IndustrialPumpBlock machine, int id, Inventory player, Container container, ContainerData data) {
        super(machine.menu, id);
        this.machine = machine;
        box = container;
        this.data = data;
        checkContainerDataCount(data, FIELDS);
        viewer = player.player;
        add(POWER, 187, 153);
        add(SPEED, 207, 153);
        add(ECONOMY, 227, 153);
        add(MUFFLER, 187, 173);
        add(ANCHOR, 207, 173);
        if (!machine.digital) {
            add(FILTER, 227, 173);
            add(STABILIZER, 187, 193);
        }
        inventoryStart = slots.size();
        addStandardInventorySlots(player, 13, 141);
        addDataSlots(data);
    }
    private void add(int slot, int x, int y) {
        addSlot(new Slot(box, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return machine.accepts(slot, stack); }
            @Override public int getMaxStackSize() {
                return switch (slot) {
                    case SPEED, ECONOMY -> 8;
                    case MUFFLER -> 4;
                    default -> 1;
                };
            }
        });
    }
    public ItemStack example(int index) {
        if (index >= inventoryStart) return ItemStack.EMPTY;
        return new ItemStack(switch (getSlot(index).getContainerSlot()) {
            case POWER -> Juganism.energyTablet;
            case SPEED -> Juganism.speedUpgrade;
            case ECONOMY -> Juganism.energyUpgrade;
            case MUFFLER -> Juganism.mufflingUpgrade;
            case ANCHOR -> Juganism.anchorUpgrade;
            case FILTER -> Juganism.filterUpgrade;
            default -> Juganism.sourceStabilizer;
        });
    }
    private int pair(int field) { return (data.get(field) & 65535) | (data.get(field + 1) << 16); }
    private Fluid fluid(int field) {
        var type = BuiltInRegistries.FLUID.byId(data.get(field) & 65535);
        return type == null ? Fluids.EMPTY : type;
    }
    public int stored() { return pair(0); }
    public int capacity() { return WorkshopUpgrades.rates(getSlot(1).getItem(), getSlot(2).getItem()).capacity(CAPACITY); }
    public int draw() { return pair(2); }
    public int flow() { return pair(4); }
    public Status status() { return STATES[Math.clamp(data.get(6), 0, STATES.length - 1)]; }
    public int radius() { return data.get(7); }
    public int low() { return data.get(8); }
    public int high() { return data.get(9); }
    public boolean running() { return data.get(10) != 0; }
    public boolean exporting() { return data.get(11) != 0; }
    public boolean inverse() { return data.get(12) != 0; }
    public int port(int side) { return ROUTES[data.get(13)][side]; }
    public int powerLink() { return data.get(52); }
    public int channel() { return data.get(14); }
    public boolean anchored() { return data.get(15) != 0; }
    public int progress() { return data.get(16); }
    public Fluid pumping() { return fluid(17); }
    public int retry() { return Math.ceilDiv(data.get(18), 20); }
    public int rate() { return data.get(19); }
    public Fluid sample(int i) { return fluid(20 + i * 2); }
    public String selection(int i) {
        var sample = sample(i);
        int mode = data.get(21 + i * 2);
        if (mode == 0) return BuiltInRegistries.FLUID.getKey(sample).toString();
        if (mode == 1) return BuiltInRegistries.FLUID.getKey(sample).getNamespace() + ":*";
        var tags = PumpSettings.Rule.tags(sample);
        return mode > 1 && mode - 2 < tags.size() ? "#" + tags.get(mode - 2) : "Tag missing";
    }
    public Fluid type(int i) { return fluid(28 + 3 * i); }
    public int amount(int i) { return pair(29 + 3 * i); }
    public int total() {
        int sum = 0;
        for (int i = 0; i < 8; i++) sum += amount(i);
        return sum;
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && player.isAlive() && box.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int command) {
        if (!(box instanceof IndustrialPumpEntity pump) || !stillValid(player) || !pump.canOpen(player)
                || !(player.level() instanceof ServerLevel world)) return false;
        if (command == BEGIN) {
            pump.running = !pump.running;
            pump.configure();
        } else if (command == EXPORT) pump.exporting = !pump.exporting;
        else if (command == DRAW) {
            var outlet = pump.stock.selected();
            if (outlet == null || !GaugeDropper.move(getCarried(), outlet, true)) return false;
        } else if (!machine.digital) {
            if (command != PORT) return false;
            pump.route = (pump.route + 1) % ROUTES.length;
            pump.configure();
        } else if (command == CHANNEL) pump.frequency = pump.frequency == 15 ? -1 : pump.frequency + 1;
        else if (command == POWER_LINK) {
            pump.powerLink = pump.powerLink == 15 ? -1 : pump.powerLink + 1;
            pump.join(world);
        }
        else if (command >= SELECT && command < SELECT + 8) {
            if (!pump.stock.select(command - SELECT)) return false;
        } else {
            if (pump.running) return false;
            if (command == INVERSE) pump.inverse = !pump.inverse;
            else if (command >= ZONE && command < ZONE + 12) {
                int id = command - ZONE;
                int step = (id % 2 == 0 ? -1 : 1) * (id >= 6 ? 8 : 1);
                switch ((id % 6) / 2) {
                    case 0 -> pump.radius = Math.clamp(pump.radius + step, 1, PumpSettings.MAX_RADIUS);
                    case 1 -> pump.low = Math.clamp(pump.low + step, world.getMinY(), pump.high);
                    case 2 -> pump.high = Math.clamp(pump.high + step, pump.low, world.getMaxY());
                }
            } else if (command >= FILTER_SLOT && command < REMOVE + PumpSettings.FILTERS) {
                int slot = (command - FILTER_SLOT) % PumpSettings.FILTERS;
                if (command >= REMOVE) {
                    if (slot >= pump.rules.size()) return false;
                    pump.rules.remove(slot);
                } else if (!getCarried().isEmpty()) {
                    if (!(getCarried().getItem() instanceof BucketItem bucket) || bucket.getContent() == Fluids.EMPTY
                            || bucket.getContent().getBucket() != bucket) return false;
                    var rule = new PumpSettings.Rule(bucket.getContent(), "exact");
                    if (slot < pump.rules.size()) pump.rules.set(slot, rule);
                    else pump.rules.add(rule);
                } else {
                    if (slot >= pump.rules.size()) return false;
                    pump.rules.set(slot, pump.rules.get(slot).next());
                }
            } else return false;
            pump.configure();
        }
        pump.setChanged();
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var stack = source.getItem();
        var copy = stack.copy();
        if (index < inventoryStart) {
            if (!moveItemStackTo(stack, inventoryStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            for (int i = 0; i < inventoryStart && !stack.isEmpty(); i++)
                if (getSlot(i).mayPlace(stack)) moveItemStackTo(stack, i, i + 1, false);
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
