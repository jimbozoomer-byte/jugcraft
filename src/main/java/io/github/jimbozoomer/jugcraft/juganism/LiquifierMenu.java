package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class LiquifierMenu extends FluidWorkshopMenu {
    private static final LiquifierEntity.Status[] STATES = LiquifierEntity.Status.values();

    public final LiquifierBlock machine;
    public static final int SORT = 32;

    LiquifierMenu(LiquifierBlock machine, int id, Inventory inventory) {
        this(machine, id, inventory, new SimpleContainer(machine.slots()), new SimpleContainerData(LiquifierEntity.fields(machine)));
    }

    LiquifierMenu(LiquifierBlock machine, int id, Inventory inventory, Container container, ContainerData data) {
        this(machine, id, inventory, container, data, slots(machine, container));
    }

    private LiquifierMenu(LiquifierBlock machine, int id, Inventory inventory, Container container, ContainerData data,
                           Slot[] slots) {
        super(machine.menu, id, inventory, container, data, LiquifierEntity.fields(machine),
                machine.tier == 0 ? WIDTH : SlurryMenu.FACTORY_WIDTH, slots[0], java.util.Arrays.copyOfRange(slots, 1, slots.length));
        this.machine = machine;
    }

    private static int center(LiquifierBlock machine, int i) { return 129 + (i - machine.lanes / 2) * 19; }
    public int laneCenter(int lane) { return center(machine, lane); }
    private static Slot[] slots(LiquifierBlock machine, Container container) {
        var result = new Slot[machine.slots() - 2];
        boolean single = machine.tier == 0;
        for (int i = 0; i < machine.lanes; i++) {
            int input = machine.input(i), x = center(machine, i) - 8;
            result[input - 2] = new Slot(container, input, single ? 53 : x, single ? 40 : 25) {
                @Override public boolean mayPlace(ItemStack stack) { return LiquifierEntity.yieldMb(stack) > 0; }
            };
            result[input - 1] = new Slot(container, input + 1, single ? 100 : x, single ? 40 : 70) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            };
        }
        result[2] = new Slot(container, 4, single ? 144 : 230, single ? 40 : 47) {
            @Override public boolean mayPlace(ItemStack stack) { return Canteen.accepts(stack); }
        };
        return result;
    }

    @Override public boolean clickMenuButton(net.minecraft.world.entity.player.Player player, int button) {
        if (button != SORT) return super.clickMenuButton(player, button);
        if (machine.tier == 0 || !(container instanceof LiquifierEntity cell) || !stillValid(player)
                || !cell.canOpen(player) || !Juganism.canModify(player, player.level(), cell.getBlockPos(),
                        net.minecraft.core.Direction.UP, getCarried())) return false;
        cell.toggleSort();
        broadcastChanges();
        return true;
    }

    public int amount() { return data.get(2) & 65535 | data.get(5) << 16; }
    public boolean autoSort() { return data.get(6) == 1; }
    public int running() { return data.get(7); }
    public int progress(int lane) { return data.get(8 + lane * 2); }
    public LiquifierEntity.Status status(int lane) {
        return status() == LiquifierEntity.Status.PAUSED || status() == LiquifierEntity.Status.DISABLED
                ? status() : STATES[data.get(9 + lane * 2)];
    }

    public int progress() { return data.get(3); }
    public LiquifierEntity.Status status() { return STATES[Math.clamp(data.get(4), 0, STATES.length - 1)]; }
    public WorkshopUpgrades.Rates rates() { return WorkshopUpgrades.rates(getSlot(0).getItem(), getSlot(1).getItem()); }
}
