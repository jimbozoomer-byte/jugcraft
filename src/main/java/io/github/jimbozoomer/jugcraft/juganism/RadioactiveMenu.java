package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;



public final class RadioactiveMenu extends AbstractContainerMenu {
    public static final int NEXT = 1, DISCONNECT = 2, NETWORK = 3, MODE = 4, SIDE = 5;
    public static final Direction[] FACES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST,
            Direction.UP, Direction.DOWN};
    public enum Status { PROTECTED, REDSTONE, UNLINKED, NO_POWER, FULL, DISCONNECTED, RECEIVING, SENDING, READY, WAITING }
    private final Player player;
    private final @Nullable RadioactiveEntity node;
    private final SimpleContainerData data = new SimpleContainerData(17);

    RadioactiveMenu(int id, Inventory inventory, @Nullable RadioactiveEntity node) {
        super(Juganism.radioactiveMenu, id);
        player = inventory.player;
        this.node = node;
        addDataSlots(data);
        refresh();
    }

    private void write(int field, int value) {
        data.set(field, value & 65535);
        data.set(field + 1, value >>> 16);
    }

    private int read(int field) {
        return (data.get(field) & 65535) | (data.get(field + 1) << 16);
    }

    public int frequency() { return data.get(0) - 1; }
    public boolean receiving() { return data.get(1) == 1; }
    public boolean shared() { return data.get(2) == 1; }
    public boolean face(int i) { return (data.get(3) & (1 << FACES[i].ordinal())) != 0; }
    public int upgrades() { return data.get(4); }
    public int price() { return data.get(5); }
    public int peers() { return data.get(6); }
    public Status status() { return Status.values()[data.get(7)]; }
    public int charge() { return read(8); }
    public int capacity() { return read(10); }
    public int stock() { return read(12); }
    public int gas() { return read(14); }
    public int flow() { return data.get(16); }

    @Override public boolean stillValid(Player actor) {
        return actor == player && player.isAlive() && !player.isSpectator()
                && (!(actor instanceof ServerPlayer) || node != null && node.allows(actor));
    }
    private Status status(ServerLevel world) {
        if (!node.allowed()) return Status.PROTECTED;
        if (!node.live()) return Status.REDSTONE;
        if (node.frequency < 0) return Status.UNLINKED;
        if (node.energy.getAmount() < node.price()) return Status.NO_POWER;
        if (node.receiving && node.stock() == RadioactiveEntity.CAPACITY) return Status.FULL;
        if (node.peers() == 0) return Status.DISCONNECTED;
        if (node.recent(world) > 0) return node.receiving ? Status.RECEIVING : Status.SENDING;
        return node.empty() ? Status.READY : Status.WAITING;
    }
    private void refresh() {
        if (node == null || !(player.level() instanceof ServerLevel world) || !stillValid(player)) return;
        data.set(0, node.frequency + 1);
        data.set(1, node.receiving ? 1 : 0);
        data.set(2, node.shared ? 1 : 0);
        data.set(3, node.mask);
        data.set(4, node.upgrades);
        data.set(5, node.price());
        data.set(6, Math.min(32767, node.peers()));
        data.set(7, status(world).ordinal());
        write(8, (int)node.energy.getAmount());
        write(10, (int)node.energy.getCapacity());
        write(12, (int)node.millibuckets());
        write(14, BuiltInRegistries.FLUID.getId(node.type().getFluid()));
        data.set(16, Math.clamp(Math.ceilDiv(node.recent(world), RadioactiveEntity.MB), 0, 32767));
    }
    @Override public void broadcastChanges() {
        if (player.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player actor, int id) {
        if (!(actor instanceof ServerPlayer) || node == null || !stillValid(actor) || id < 0 || id >= SIDE + FACES.length)
            return false;
        int channel = node.frequency;
        boolean shared = node.shared, receiving = node.receiving;
        int mask = node.mask;
        if (id <= NEXT) {
            if (channel < 0) channel = id == 0 ? RadioactiveEntity.CHANNELS - 1 : 0;
            else channel = Math.floorMod(channel + (id == 0 ? -1 : 1), RadioactiveEntity.CHANNELS);
        } else if (id == DISCONNECT) channel = -1;
        else if (id == NETWORK) {
            shared = !shared;
            channel = -1;
        } else if (id == MODE) receiving = !receiving;
        else mask ^= 1 << FACES[id - SIDE].ordinal();
        node.configure(channel, receiving, shared, mask);
        refresh();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
