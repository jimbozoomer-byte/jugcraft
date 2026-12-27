package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

/** Each operator keeps a private pair of temporary slots. All operators and
 * cables use the same two transactional port limits on the block. */
public final class EnergyCubeMenu extends AbstractContainerMenu {
    public static ExtendedMenuType<EnergyCubeMenu, Integer> TYPE;
    public static final int CHARGE = 0, DRAIN = 1;
    public static final int TRAY_Y = 74, INVENTORY_Y = 140;
    public static final java.util.List<Direction> SIDES = java.util.List.of(Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN);
    private final SimpleContainerData data = new SimpleContainerData(7);
    private final SimpleContainer trays = new SimpleContainer(2);
    private final @Nullable EnergyCubeEntity cube;
    private final Player viewer;
    private long lastTransfer = Long.MIN_VALUE;
    public final EnergyCubeBlock block;

    static void register() {
        TYPE = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("energy_cube"),
                new ExtendedMenuType<>((id, inventory, tier) -> new EnergyCubeMenu(id, inventory,
                        Juganism.CUBES.get(tier - 1), null), ByteBufCodecs.VAR_INT.cast()));
    }

    static void open(ServerPlayer player, EnergyCubeBlock block, EnergyCubeEntity cube) {
        player.openMenu(new ExtendedMenuProvider<Integer>() {
            @Override public Component getDisplayName() { return block.getName(); }
            @Override public Integer getScreenOpeningData(ServerPlayer p) { return block.tier; }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return new EnergyCubeMenu(id, inventory, block, cube);
            }
        });
    }

    EnergyCubeMenu(int id, Inventory inventory, EnergyCubeBlock block, @Nullable EnergyCubeEntity cube) {
        super(TYPE, id);
        this.viewer = inventory.player;
        this.block = block;
        this.cube = cube;
        for (int i = 0; i < 2; i++) {
            addSlot(new Slot(trays, i, 15 + 99 * i, TRAY_Y) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof Chargeable && stack.getCount() == 1;
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        addStandardInventorySlots(inventory, 24, INVENTORY_Y);
        addDataSlots(data);
        refresh();
    }

    @Override public boolean stillValid(Player actor) {
        if (actor != viewer || !actor.isAlive() || actor.isSpectator()) return false;
        if (cube == null) return actor.level().isClientSide();
        var pos = cube.getBlockPos();
        return actor instanceof ServerPlayer server && !server.hasDisconnected() && !cube.isRemoved()
                && actor.level() == cube.getLevel() && actor.level().hasChunkAt(pos)
                && Container.stillValidBlockEntity(cube, actor) && actor.isWithinBlockInteractionRange(pos, 1)
                && Juganism.canModify(actor, actor.level(), pos, Direction.UP, ItemStack.EMPTY);
    }

    private void write(int index, int amount) {
        data.set(index, amount & 0xffff);
        data.set(index + 1, amount >>> 16);
    }

    private int read(int index) { return (data.get(index) & 0xffff) | ((data.get(index + 1) & 0xffff) << 16); }
    public int stored() { return read(0); }
    public int received() { return read(2); }
    public int delivered() { return read(4); }
    public int output() { return data.get(6); }

    private void refresh() {
        if (cube == null) return;
        long now = viewer.level().getGameTime();
        write(0, (int)cube.energy().getAmount());
        write(2, cube.received(now));
        write(4, cube.delivered(now));
        data.set(6, SIDES.indexOf(cube.getBlockState().getValue(FACING)));
    }

    @Override public void broadcastChanges() {
        if (cube != null && viewer.containerMenu == this && stillValid(viewer)) {
            long now = viewer.level().getGameTime();
            if (!trays.isEmpty() && lastTransfer != now) {
                lastTransfer = now;
                transfer(cube, DRAIN);
                transfer(cube, CHARGE);
            }
            refresh();
        }
        super.broadcastChanges();
    }

    private void transfer(EnergyCubeEntity node, int slot) {
        var item = trays.getItem(slot);
        if (item.getCount() != 1 || !(item.getItem() instanceof Chargeable chargeable)) return;
        boolean charge = slot == CHARGE;
        long amount = Chargeable.energy(item);
        long request = charge ? Math.min(Chargeable.capacity(item) - amount, chargeable.chargeLimit()) : amount;
        if (amount < 0 || request <= 0) return;
        Direction output = node.getBlockState().getValue(FACING);
        var port = node.port(charge ? output : output.getOpposite());
        try (var transaction = Transaction.openOuter()) {
            long moved = charge ? port.extract(request, transaction) : port.insert(request, transaction);
            if (moved == 0) return;
            if (charge) Chargeable.charge(item, moved);
            else Chargeable.drain(item, moved);
            transaction.commit();
        }
        trays.setChanged();
    }

    @Override public boolean clickMenuButton(Player actor, int index) {
        if (cube == null || index < 0 || index >= SIDES.size() || !stillValid(actor) || actor.containerMenu != this)
            return false;
        var state = cube.getBlockState();
        var next = state.setValue(FACING, SIDES.get(index));
        if (state != next && !actor.level().setBlockAndUpdate(cube.getBlockPos(), next)) return false;
        refresh();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (!stillValid(player) || slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        var source = slots.get(slot);
        ItemStack item = source.getItem();
        if (item.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var prior = item.copy();
        if (slot < 2) {
            if (!moveItemStackTo(item, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // Never discharge a tool by shift-clicking it.
            if (!slots.get(CHARGE).mayPlace(item) || Chargeable.energy(item) >= Chargeable.capacity(item)
                    || !moveItemStackTo(item, CHARGE, CHARGE + 1, false)) return ItemStack.EMPTY;
        }
        if (item.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, item);
        return prior;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) clearContainer(player, trays);
    }
}
