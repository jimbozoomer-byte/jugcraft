package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;


public final class ChargerMenu extends AbstractContainerMenu {
    public static final int DISCONNECT = 2, SIGNAL = 3, MODE = 4, SIDE = 5;
    public static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST,
            Direction.UP, Direction.DOWN};
    public final QuantumCharger machine;
    private final Player player;
    private final @Nullable ChargerEntity node;
    private final SimpleContainerData data = new SimpleContainerData(23);

    ChargerMenu(QuantumCharger machine, int id, Inventory inventory, @Nullable ChargerEntity node) {
        super(machine.menu, id);
        player = inventory.player;
        this.node = node;
        this.machine = machine;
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
    public boolean wireless() { return data.get(1) != 0; }
    public int control() { return data.get(2); }
    public ChargerEntity.Status status() { return ChargerEntity.Status.values()[data.get(3)]; }
    public int side() { return data.get(4); }
    public int reserve() { return read(5); }
    public int available() { return wireless() ? read(7) : reserve(); }
    public int rate() { return read(9); }
    public ItemStack neighbor(int index) {
        return BuiltInRegistries.ITEM.byId(read(11 + 2 * index)).getDefaultInstance();
    }

    @Override public boolean stillValid(Player actor) {
        return actor == player && player.isAlive() && !player.isSpectator()
                && (!(actor instanceof ServerPlayer) || node != null && node.allows(actor));
    }

    private void refresh() {
        if (node == null || !(player.level() instanceof ServerLevel world) || !stillValid(player)) return;
        var link = node.link();
        data.set(0, node.frequency() + 1);
        data.set(1, node.wireless() ? 1 : 0);
        data.set(2, node.control());
        data.set(3, node.status(world).ordinal());
        write(5, (int)node.reserve.getAmount());
        write(7, link == null ? 0 : (int)link.power.getAmount());
        write(9, (int)Math.min(Integer.MAX_VALUE, node.recent(world)));
        if (machine.pad()) return;
        for (int i = 0; i < SIDES.length; i++) {
            if (node.output() == SIDES[i]) data.set(4, i);
            var pos = node.getBlockPos().relative(SIDES[i]);
            var block = world.hasChunkAt(pos) ? world.getBlockState(pos).getBlock() : Blocks.AIR;
            write(11 + 2 * i, BuiltInRegistries.ITEM.getId(block.asItem()));
        }
    }

    @Override public void broadcastChanges() {
        if (player.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player actor, int id) {
        if (!(actor instanceof ServerPlayer) || node == null || !stillValid(actor) || id < 0 || id >= SIDE + SIDES.length)
            return false;
        int frequency = node.frequency(), signal = node.control();
        boolean wireless = node.wireless();
        Direction output = node.output();
        if (id <= DISCONNECT) {
            if (!wireless) return false;
            frequency = id == DISCONNECT ? -1 : Math.floorMod(Math.max(id == 0 ? 0 : -1, frequency)
                    + (id == 0 ? -1 : 1), 16);
        } else if (id == SIGNAL) signal = (signal + 1) % 3;
        else if (id == MODE && machine.pad()) wireless = !wireless;
        else if (id >= SIDE && !machine.pad()) output = SIDES[id - SIDE];
        else return false;
        node.configure(frequency, wireless, signal, output);
        refresh();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
