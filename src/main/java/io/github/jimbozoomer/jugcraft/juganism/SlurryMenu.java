package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import io.github.jimbozoomer.jugcraft.juganism.SlurryBlock.Step;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;

public final class SlurryMenu extends FluidWorkshopMenu {
    public final SlurryBlock machine;
    private static final SlurryEntity.Status[] STATES = SlurryEntity.Status.values();

    SlurryMenu(SlurryBlock machine, int sync, Inventory inventory) {
        this(machine, sync, inventory, new SimpleContainer(machine.slots()), new SimpleContainerData(SlurryEntity.fields(machine)));
    }
    SlurryMenu(SlurryBlock machine, int sync, Inventory inventory, Container container, ContainerData data) {
        this(machine, sync, inventory, container, data, processSlots(machine, container));
    }

    private SlurryMenu(SlurryBlock machine, int sync, Inventory inventory, Container container, ContainerData data, Slot[] slots) {
        super(machine.menu, sync, inventory, container, data, SlurryEntity.fields(machine),
                machine.tier > 0 ? FACTORY_WIDTH : WIDTH, slots.length == 0 ? null : slots[0],
                slots.length < 2 ? new Slot[0] : java.util.Arrays.copyOfRange(slots, 1, slots.length));
        this.machine = machine;
    }

    public static final int FACTORY_WIDTH = 258, SORT = 32;
    public int laneCenter(int lane) { return center(machine, lane); }
    private static int center(SlurryBlock block, int lane) {
        int middle = block.step == Step.REACTING || block.step == Step.WASHING ? 139 : 129;
        return middle + (lane - block.lanes / 2) * 19;
    }
    private static Slot[] processSlots(SlurryBlock block, Container container) {
        Slot[] slots = new Slot[block.slots() - 2];
        var step = block.step;
        for (int lane = 0; lane < block.lanes; lane++) {
            int x = center(block, lane) - 8;
            if (step.takesItems()) {
                int input = block.input(lane);
                int left = block.tier > 0 ? x : switch (step) {
                    case EXTRACTING, OXIDIZING -> 24;
                    case REACTING -> 53;
                    default -> 83;
                };
                slots[input - 2] = new Slot(container, input, left, block.tier > 0 ? 25 : 48) {
                    @Override public boolean mayPlace(ItemStack stack) { return SlurryRecipes.accepts(step, stack); }
                };
            }
            if (step.hasResultSlot() || step == Step.CRYSTALLIZING) {
                int output = block.output(lane);
                slots[output - 2] = new Slot(container, output, block.tier > 0 ? x : step == Step.REACTING ? 112 : 142,
                        block.tier > 0 ? 70 : 48) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                };
            }
        }
        return slots;
    }

    public static final int ADD_SULFUR = 30, ADD_ONE_SULFUR = 31;

    @Override public boolean clickMenuButton(Player player, int button) {
        if (button != ADD_SULFUR && button != ADD_ONE_SULFUR && button != SORT) return super.clickMenuButton(player, button);
        if (!(container instanceof SlurryEntity cell) || !stillValid(player) || !cell.canOpen(player)
                || !Juganism.canModify(player, player.level(), cell.getBlockPos(), net.minecraft.core.Direction.UP,
                        getCarried())) return false;
        if (button == SORT) {
            if (!machine.step.takesItems() || machine.tier == 0) return false;
            cell.toggleSort();
            broadcastChanges();
            return true;
        }
        int count = cell.addSulfur(getCarried(), button == ADD_ONE_SULFUR);
        if (count <= 0) return false;
        if (!player.hasInfiniteMaterials()) getCarried().shrink(count);
        broadcastChanges();
        return true;
    }

    public int amount(int tank) {
        int high = machine.tier > 0 ? data.get(SlurryEntity.FIELDS + tank) : 0;
        return data.get(2 + tank) & 65535 | high << 16;
    }
    public boolean autoSort() { return data.get(SlurryEntity.FIELDS + 3) == 1; }
    public int running() { return data.get(SlurryEntity.FIELDS + 4); }
    public int draw() { return data.get(SlurryEntity.FIELDS + 5) & 65535 | data.get(SlurryEntity.FIELDS + 6) << 16; }
    public int progress(int lane) { return data.get(SlurryEntity.FIELDS + 7 + 2 * lane); }
    public SlurryEntity.Status status(int lane) { return STATES[data.get(SlurryEntity.FIELDS + 8 + 2 * lane)]; }
    public net.minecraft.world.level.material.Fluid fluid(int tank) {
        var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(data.get(5 + tank) & 65535);
        return fluid == null ? net.minecraft.world.level.material.Fluids.EMPTY : fluid;
    }
    public int progress() { return data.get(8); }
    public int cycles() { return data.get(9); }
    public SlurryEntity.Status status() { return STATES[Math.clamp(data.get(10), 0, STATES.length - 1)]; }
    public int baseCost() { return Math.max(machine.step.cost, data.get(11)); }
    public int ticks() { return Math.max(1, data.get(12)); }
    public int batch() { return machine.bulkSynthesis() ? data.get(SlurryEntity.FIELDS + 1) : 1; }
    public long stored() {
        if (!machine.bulkSynthesis()) return energy();
        return Integer.toUnsignedLong(energy()) | ((long)data.get(SlurryEntity.FIELDS) & 65535) << 32;
    }
    public long storageLimit() {
        if (!machine.bulkSynthesis()) return capacity();
        var rates = WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem());
        return Math.max(stored(), (long)(machine.reservoir() * rates.storage()));
    }

    public int capacity() {
        var rates = WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem());
        return Math.max(energy(), Math.max(machine.lanes * rates.usage(baseCost()), rates.capacity(machine.baseCapacity())));
    }
}
