package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity.*;

public final class WorkshopMenu extends MachineInventoryMenu {
    public static final int HEIGHT = 204;
    public static final int UPGRADE_WIDTH = 58, SPEED_Y = 36, ENERGY_Y = 80;
    public static final int SLOT_Y = 46, CHEMICAL_Y = 176;
    public static final int INVENTORY_Y = HEIGHT - 82;
    public static final int FACTORY_WIDTH = 224, FACTORY_HEIGHT = 222;
    public static final int TOP = 43, BOTTOM = 84, SECONDARY_Y = BOTTOM + 19;
    public final Station station;
    public final WorkshopBlock workshop;
    private final ContainerData data;
    private static final Status[] STATES = Status.values();
    private static final Infusion[] MATERIALS = Infusion.values();

    WorkshopMenu(WorkshopBlock workshop, int sync, Inventory inventory) {
        this(workshop, sync, inventory, new SimpleContainer(workshop.slots), new SimpleContainerData(fields(workshop.lanes)));
    }

    WorkshopMenu(WorkshopBlock workshop, int sync, Inventory inventory, Container container, ContainerData data) {
        super(workshop.menu, sync, inventory, container);
        this.workshop = workshop;
        this.station = workshop.station;
        this.data = data;
        checkContainerSize(container, workshop.slots);
        checkContainerDataCount(data, fields(workshop.lanes));
        for (int i = 0; i < workshop.lanes; i++) {
            int index = workshop.inputs[i];
            int x = laneX(i);
            addSlot(new Slot(container, index, x, factory() ? TOP : SLOT_Y) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (station.fluidFuel()) return GeneratorFuel.accepts(station, stack);
                    if (station == Station.HEAT) return acceptsFuel(stack);
                    if (station.acceptsFeed(stack)) return false;
                    return container.canPlaceItem(index, stack);
                }
            });
            addSlot(new Slot(container, workshop.outputs[i], factory() ? x : outputX(), factory() ? BOTTOM : SLOT_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
            if (station.twoOutputs()) {
                addSlot(new Slot(container, workshop.outputs[workshop.lanes + i], factory() ? x : outputX() + 20,
                        factory() ? SECONDARY_Y : SLOT_Y) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
            if (i == 0 && station.usesFeed()) {
                addSlot(new Slot(container, FEED, feedX(), feedY()) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return station.sharedItems() ? container.canPlaceItem(FEED, stack) : station.acceptsFeed(stack);
                    }
                });
                if (station == Station.PRESSER) {
                    addSlot(new Slot(container, THIRD, thirdX(), thirdY()) {
                        @Override public boolean mayPlace(ItemStack stack) {
                            return container.canPlaceItem(THIRD, stack);
                        }
                    });
                }
            }
        }
        if (!station.generator()) {
            addSlot(new Slot(container, workshop.speedSlot(), panelX() + 21, SPEED_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.speedUpgrade); }
            });
            addSlot(new Slot(container, workshop.energySlot(), panelX() + 21, ENERGY_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.energyUpgrade); }
            });
            if (station.usesChemicalUpgrades()) addSlot(new Slot(container, workshop.chemicalSlot(), panelX() + 21, CHEMICAL_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.chemicalUpgrade); }
            });
        }
        addStandardInventorySlots(inventory, factory() ? 32 : 8, factory() ? height() - 82 : INVENTORY_Y);
        addDataSlots(data);
    }

    public boolean factory() { return workshop.tier > 0; }
    public int laneX(int lane) { return factory() ? 108 + 19 * (lane - workshop.lanes / 2) : inputX(); }
    public int panelX() { return factory() ? FACTORY_WIDTH : 176; }
    public int width() { return panelX() + (station.generator() ? 0 : UPGRADE_WIDTH); }
    public WorkshopUpgrades.Rates rates() {
        return WorkshopUpgrades.rates(getSlot(workshop.speedSlot()).getItem(), getSlot(workshop.energySlot()).getItem());
    }
    public int chemicalPercent() {
        return station.usesChemicalUpgrades() ? WorkshopUpgrades.required(100, getSlot(workshop.speedSlot()).getItem(),
                getSlot(workshop.chemicalSlot()).getItem()) : 100;
    }
    public int usage() { return rates().usage(station.usage()); }
    public int capacity() {
        return station.generator() ? station.capacity() : rates().capacity(workshop.lanes * station.capacity());
    }
    /** Current jobs only, with the installed upgrades and no future power deliveries. */
    public record WorkEstimate(int jobs, long remainingJE, long missingJE) {
        public long redstoneDust() {
            int value = Infusion.energyPerDust();
            return value > 0 ? Math.ceilDiv(missingJE, value) : 0;
        }
    }

    public int remainingWorkTicks() {
        return station.generator() ? 0 : (data.get(5) & 0xffff) | (data.get(6) << 16);
    }

    public WorkEstimate workEstimate() {
        if (station.generator()) return new WorkEstimate(0, 0, 0);
        long remaining = (long)remainingWorkTicks() * usage();
        return new WorkEstimate(data.get(7), remaining, Math.max(0L, remaining - energy()));
    }

    public boolean autoSort() { return data.get(DATA_COUNT) == 1; }
    private int field(int lane, int offset) { return data.get(DATA_COUNT + 1 + lane * 6 + offset); }
    public int progress(int lane) { return field(lane, 0); }
    public int ticks(int lane) { return field(lane, 1); }
    public Status status(int lane) { return STATES[Math.clamp(field(lane, 2), 0, STATES.length - 1)]; }
    public Infusion material(int lane) { return MATERIALS[Math.clamp(field(lane, 3), 0, MATERIALS.length - 1)]; }
    public int required(int lane) { return field(lane, 4); }
    public int inputCount(int lane) { return field(lane, 5); }

    public static final int ADD_POWER = 1;

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button == ADD_POWER) {
            if (station.generator() || !(container instanceof WorkshopEntity machine) || !stillValid(player)
                    || !Juganism.canModify(player, player.level(), machine.getBlockPos(),
                    net.minecraft.core.Direction.UP, getCarried())) return false;
            int value = Infusion.energyValue(getCarried());
            var buffer = machine.energy();
            if (value == 0 || value > buffer.getCapacity() - buffer.getAmount()) return false;
            buffer.setAmount(buffer.getAmount() + value);
            if (!player.hasInfiniteMaterials()) getCarried().shrink(1);
            machine.setChanged();
            broadcastChanges();
            return true;
        }
        if (button != 0 || !factory() || !stillValid(player) || !(container instanceof WorkshopEntity entity))
            return false;
        entity.toggleSort();
        return true;
    }

    public int height() { return factory() ? FACTORY_HEIGHT + extraHeight() : HEIGHT; }
    public int extraHeight() { return station.twoOutputs() ? 18 : 0; }
    public int outputX() { return station.twoOutputs() ? 111 : 124; }
    public int feedX() { return factory() ? 10 : station == Station.PRESSER ? 8 : 16; }
    public int feedY() { return factory() ? (station == Station.PRESSER ? TOP : 63) : SLOT_Y; }
    public int thirdX() { return factory() ? 10 : 28; }
    public int thirdY() { return factory() ? BOTTOM : SLOT_Y; }
    public int inputX() { return station.usesFeed() ? 53 : 31; }
    public int energy() { return (data.get(0) & 0xffff) | (data.get(1) << 16); }
    public int progress() { return data.get(2); }
    public int ticks() { return station.generator() ? 0 : data.get(3); }
    public Status status() { return STATES[Math.clamp(data.get(4), 0, STATES.length - 1)]; }
    private static final GeneratorFuel.Fuel[] FUELS = GeneratorFuel.Fuel.values();
    public String tankLabel() {
        int kind = data.get(3);
        return kind > 0 && kind < FUELS.length ? FUELS[kind].title + "  " + data.get(2) + " mB" : "";
    }
    public int burn() { return station.generator() ? data.get(5) : 0; }
    public int fuelBar() {
        return station.fluidFuel() && burn() == 0 ? 32 * data.get(2) / GeneratorFuel.CAPACITY_MB
                : 32 * burn() / Math.max(1, fuelLength());
    }
    public int fuelLength() { return station.generator() ? data.get(6) : 0; }
    public int generation() { return station.generator() ? (data.get(7) & 0xffff) | (data.get(9) << 16) : 0; }
    public Infusion material() { return MATERIALS[Math.clamp(data.get(8), 0, MATERIALS.length - 1)]; }
    public int required() { return data.get(9); }
    public int inputCount() { return data.get(10); }
    public int storageLimit(Infusion material) { return Math.max(data.get(DATA_COUNT - 1), stored(material)); }
    public int stored(Infusion material) { return data.get(11 + material.ordinal()); }


    @Override protected ItemStack transfer(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        int firstPlayerSlot = workshop.slots;
        if (index < firstPlayerSlot) {
            if (!moveItemStackTo(source, firstPlayerSlot, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (station.usesChemicalUpgrades() && source.is(Juganism.chemicalUpgrade)) {
                int target = workshop.chemicalSlot();
                if (!moveItemStackTo(source, target, target + 1, false)) return ItemStack.EMPTY;
            } else if (!station.generator() && source.getItem() instanceof WorkshopUpgrades.Module) {
                int target = source.is(Juganism.speedUpgrade) ? workshop.speedSlot() : workshop.energySlot();
                if (!moveItemStackTo(source, target, target + 1, false)) return ItemStack.EMPTY;
            } else if (station == Station.PRESSER && slots.get(THIRD).mayPlace(source)
                    && !slots.get(INPUT).mayPlace(source)) {
                if (!moveItemStackTo(source, THIRD, THIRD + 1, false)) return ItemStack.EMPTY;
            } else if (station.acceptsFeed(source) || (station.sharedItems()
                    && slots.get(FEED).mayPlace(source)
                    && (slots.get(INPUT).hasItem() || !slots.get(INPUT).mayPlace(source)))) {
                if (!moveItemStackTo(source, FEED, FEED + 1, false)) return ItemStack.EMPTY;
            } else {
                for (int dest : workshop.inputs) {
                    if (source.isEmpty()) break;
                    if (slots.get(dest).mayPlace(source)) moveItemStackTo(source, dest, dest + 1, false);
                }
            }
        }
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (original.getCount() == source.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, source);
        return original;
    }
}
