package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import static io.github.jimbozoomer.jugcraft.juganism.ModificationStation.*;

public final class ModificationMenu extends MachineInventoryMenu {
    public static final int BLAST_AREA = 2 * UNITS.length, FARM_AREA = BLAST_AREA + 1;
    private final ContainerData data;

    ModificationMenu(int id, Inventory player, BlockPos pos) {
        this(id, player, new SimpleContainer(2), new SimpleContainerData(3));
    }

    ModificationMenu(int id, Inventory player, Container container, ContainerData data) {
        super(Juganism.modificationMenu, id, player, container);
        this.data = data;
        addSlot(new Socket(0, 25));
        addSlot(new Socket(1, 73));
        addStandardInventorySlots(player, 51, 140);
        addDataSlots(data);
    }

    private class Socket extends Slot {
        Socket(int index, int x) { super(ModificationMenu.this.container, index, x, 39); }
        @Override public boolean mayPickup(Player player) { return !busy(); }
        @Override public boolean mayPlace(ItemStack stack) {
            return !busy() && (getContainerSlot() == 0 ? stack.getItem() instanceof MekaEquipment.Gear
                    : stack.getItem() instanceof MekaEquipment.UnitItem);
        }
    }

    public int energy() { return data.get(0) & 65535; }
    public boolean busy() { return data.get(1) > 0; }
    public int elapsed() { return data.get(2); }
    public ItemStack equipment() { return container.getItem(0); }
    public ItemStack unit() { return container.getItem(1); }
    public static int action(Upgrade type, boolean add) { return type.ordinal() + (add ? 0 : UNITS.length); }

    static String problem(ItemStack stack, ItemStack unit, Upgrade type, boolean install) {
        if (stack.isEmpty()) return "Insert equipment";
        String problem = type.problem(stack, install);
        if (!problem.isEmpty()) return problem;
        if (install) return unit.is(type.item()) ? "" : "Insert matching unit";
        if (!unit.isEmpty() && (!ItemStack.isSameItemSameComponents(unit, new ItemStack(type.item()))
                || unit.getCount() >= unit.getMaxStackSize())) return "Clear unit slot";
        return "";
    }

    public String status(Upgrade type, boolean install) {
        if (busy()) return data.get(1) <= UNITS.length ? "Installing..." : "Removing...";
        String reason = problem(equipment(), unit(), type, install);
        if (!reason.isEmpty()) return reason;
        return energy() < DRAW * DURATION ? "Needs 4,000 JE" : "";
    }

    private boolean cycleArea(Upgrade type) {
        if (busy() || !getCarried().isEmpty()) return false;
        var tool = equipment().copy();
        if (!type.cycleArea(tool)) return false;
        container.setItem(0, tool);
        return true;
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(container instanceof Bench cell) || !stillValid(player)
                || !Juganism.canModify(player, player.level(), cell.getBlockPos(), Direction.UP, getCarried())) return false;
        if (button == BLAST_AREA || button == FARM_AREA) {
            if (!cycleArea(button == BLAST_AREA ? Upgrade.BLASTING : Upgrade.FARMING)) return false;
        } else if (!cell.start(button)) return false;
        broadcastChanges();
        return true;
    }

    @Override protected ItemStack transfer(Player player, int index) {
        if (busy()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var copy = stack.copy();
        if (!moveItemStackTo(stack, index < 2 ? 2 : 0, index < 2 ? slots.size() : 2, index < 2))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
