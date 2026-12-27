package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class DistributorMenu extends AbstractContainerMenu {
    public static final int MODE = 0, WAIT = 1, POWER = 2, PORT = 3, COLOR = 9,
            LESS = 15, MORE = 21, LESS_TEN = 27, MORE_TEN = 33, MIN = 39, MAX = 45;
    private final @Nullable DistributorEntity unit;
    private final SimpleContainerData fields = new SimpleContainerData(24);
    private final Player viewer;
    public final BlockPos pos;

    DistributorMenu(int id, Inventory inv, BlockPos pos, @Nullable DistributorEntity unit) {
        super(Juganism.distributorMenu, id);
        this.unit = unit;
        this.pos = pos;
        viewer = inv.player;
        var stock = unit == null ? new SimpleContainer(10) : unit.buffer;
        for (int i = 0; i < 9; i++) addSlot(new Slot(stock, i, 12 + i * 18, 124) {
            @Override public boolean mayPlace(ItemStack stack) {
                return DistributorEntity.accepts(stack) && (unit == null || unit.manual(getContainerSlot()));
            }
            @Override public void set(ItemStack stack) {
                if (unit != null && !stack.isEmpty()) unit.markManual(getContainerSlot());
                super.set(stack);
            }
        });
        addSlot(new Slot(stock, 9, 231, 124) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.speedUpgrade); }
            @Override public int getMaxStackSize() { return 8; }
        });
        addStandardInventorySlots(inv, 49, 148);
        addDataSlots(fields);
        refresh();
    }

    public int port(int face) { return fields.get(face); }
    public int weight(int face) { return fields.get(6 + face); }
    public int color(int face) { return fields.get(12 + face) - 1; }
    public boolean weighted() { return fields.get(18) != 0; }
    public boolean waitForAll() { return fields.get(19) != 0; }
    public int power() { return fields.get(20); }
    public int interval() { return Math.max(1, fields.get(21)); }
    public String status() {
        return switch (fields.get(22)) {
            case DistributorEntity.ACTIVE -> "Sending";
            case DistributorEntity.BLOCKED -> "Blocked";
            case DistributorEntity.FULL -> "Buffer full";
            case DistributorEntity.WAIT -> "Waiting for room";
            case DistributorEntity.NO_PORT -> "No outputs";
            case DistributorEntity.STOP -> "Redstone stop";
            default -> "Idle";
        };
    }
    public Direction side(int f) {
        return DistributorEntity.side(Direction.from3DDataValue(fields.get(23)), f);
    }
    public int[] preview(int batch) {
        var d = new Distribution();
        for (int f = 0; f < 6; f++) {
            d.mode[f] = port(f);
            d.weight[f] = weight(f);
        }
        d.weighted = weighted();
        var wheel = d.wheel(-1);
        int[] counts = new int[6];
        for (int i = 0; i < wheel.length; i++)
            counts[wheel[i]] += batch / wheel.length + (i < batch % wheel.length ? 1 : 0);
        return counts;
    }
    private void refresh() {
        if (unit == null) return;
        var config = unit.config;
        for (int f = 0; f < 6; f++) {
            fields.set(f, config.mode[f]);
            fields.set(f + 6, config.weight[f]);
            fields.set(f + 12, config.color[f] + 1);
        }
        fields.set(18, config.weighted ? 1 : 0);
        fields.set(19, config.waitForAll ? 1 : 0);
        fields.set(20, unit.redstone);
        fields.set(21, unit.interval());
        fields.set(22, unit.stocked() ? unit.status : DistributorEntity.IDLE);
        fields.set(23, unit.getBlockState().getValue(HORIZONTAL_FACING).get3DDataValue());
    }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player player) {
        return viewer == player && player.isAlive() && (unit == null || player instanceof ServerPlayer
                && unit.getLevel() == player.level() && !unit.isRemoved() && player.level().getBlockEntity(pos) == unit
                && net.minecraft.world.Container.stillValidBlockEntity(unit, player)
                && Juganism.canModify(player, player.level(), pos, Direction.UP, ItemStack.EMPTY));
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (unit == null || !stillValid(player) || action < 0 || action >= MAX + 6) return false;
        var d = unit.config;
        int face = (action - PORT) % 6;
        if (action == MODE) { d.weighted = !d.weighted; d.reset(); }
        else if (action == WAIT) d.waitForAll = !d.waitForAll;
        else if (action == POWER) unit.redstone = (unit.redstone + 1) % 4;
        else if (action < COLOR) d.cycle(face);
        else if (action < LESS) d.color[face] = (d.color[face] + 2) % 17 - 1;
        else {
            int amount = switch (action - face) {
                case LESS -> -1; case MORE -> 1; case LESS_TEN -> -10;
                case MORE_TEN -> 10; case MIN -> -64; default -> 64;
            };
            if (!d.adjust(face, amount)) return false;
        }
        unit.configured(action >= PORT && action < COLOR);
        refresh();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var source = getSlot(index);
        var stack = source.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < 10) {
            if (!moveItemStackTo(stack, 10, slots.size(), true)) return ItemStack.EMPTY;
        } else if (getSlot(9).mayPlace(stack)) {
            if (!moveItemStackTo(stack, 9, 10, false)) return ItemStack.EMPTY;
        } else {
            // Do not merge hand-fed items into pipe lots, which deliberately exclude their entry face.
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < 9 && !stack.isEmpty(); i++) {
                    var target = getSlot(i);
                    if (target.hasItem() == (pass == 0) && target.mayPlace(stack))
                        moveItemStackTo(stack, i, i + 1, false);
                }
            }
            if (copy.getCount() == stack.getCount()) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
