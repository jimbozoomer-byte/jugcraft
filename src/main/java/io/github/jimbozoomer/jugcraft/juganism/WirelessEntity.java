package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Charged on a scheduled server tick. Resolve the owner's UUID directly, never search player inventories by radius. */
public final class WirelessEntity extends AntennaEntity {
    public static final int CAPACITY = 40_000_000, RATE = 100_000;
    public static final int ARMOR = 1, INVENTORY = 2, TRINKETS = 4;
    private static final int[] NONE = {};
    public enum Status { OFF, PAUSED, OFFLINE, PROTECTED, EMPTY, READY, CHARGING, DOCKED }
    int flags, sent;
    Status status = Status.OFF;

    WirelessEntity(BlockPos pos, BlockState state) {
        super(Juganism.wirelessType, pos, state, CAPACITY, 0);
    }

    static ItemStack assembled(CraftingInput input, ItemStack result) {
        long capacity = Chargeable.capacity(result), sum = 0;
        for (var part : input.items()) {
            long amount = Chargeable.energy(part);
            if (amount < 0 || amount > capacity - sum) return ItemStack.EMPTY;
            sum += amount;
        }
        if (sum > 0) Chargeable.setEnergy(result, sum);
        return result;
    }

    void toggle(int mask) {
        if (mask == ARMOR || mask == INVENTORY || mask == TRINKETS) {
            flags ^= mask;
            wake();
        }
    }

    private boolean readyToCharge() {
        var stack = getItem(1);
        return !stack.isEmpty() && Chargeable.capacity(stack) > Chargeable.energy(stack);
    }

    @Override void transfer(ServerLevel world) {
        sent = 0;
        boolean dock = readyToCharge();
        if (!permitted(world)) status = Status.PROTECTED;
        else if (world.hasNeighborSignal(worldPosition)) status = Status.PAUSED;
        else {
            feed(RATE);
            if (!dock && flags == 0) status = Status.OFF;
            else if (energy.getAmount() == 0) status = Status.EMPTY;
            else {
                long budget = Math.min(energy.getAmount(), RATE);
                if (dock) sent = (int)Chargeable.charge(getItem(1), budget);
                var player = flags == 0 ? null : world.getServer().getPlayerList().getPlayer(owner);
                if (player != null && player.isAlive() && !player.isSpectator() && sent < budget)
                    sent += (int)ChargerEntity.chargePlayer(player, budget - sent,
                            (flags & ARMOR) != 0, (flags & INVENTORY) != 0, (flags & TRINKETS) != 0);
                if (sent > 0) {
                    energy.setAmount(energy.getAmount() - sent);
                    setChanged();
                    status = dock ? Status.DOCKED : Status.CHARGING;
                } else status = player == null && flags != 0 ? Status.OFFLINE : Status.READY;
            }
        }
        // Empty stations wake on energy insertion. Full kits and offline owners only need an occasional check.
        if (sent != 0 || readyToSupply() || (energy.getAmount() != 0 && (flags != 0 || dock))) {
            int delay = status == Status.PROTECTED || status == Status.PAUSED || status == Status.OFFLINE ? 20
                    : sent > 0 || readyToSupply() ? 1 : 10;
            world.scheduleTick(worldPosition, getBlockState().getBlock(), delay);
        }
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof Chargeable && stack.getCount() == 1;
    }
    @Override public int[] getSlotsForFace(@Nullable Direction face) { return NONE; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) { return false; }
    @Override protected @Nullable AbstractContainerMenu createMenu(int sync, Inventory inventory) {
        return stillValid(inventory.player) ? new WirelessMenu(sync, inventory, this) : null;
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        flags = input.getIntOr("flags", 0) & 7;
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("flags", flags);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (flags != 0) builder.set(Juganism.chargerMode, flags);
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        flags = components.getOrDefault(Juganism.chargerMode, 0) & 7;
    }
}
