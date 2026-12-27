package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.QuantumEntity.Line;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class QuantumMenu extends AbstractContainerMenu {
    private static final Line[] LINES = Line.values();
    private final Player player;
    private final @Nullable QuantumEntity node;
    private final SimpleContainerData data = new SimpleContainerData(22);

    QuantumMenu(int id, Inventory inventory, @Nullable QuantumEntity node) {
        super(Juganism.entangloporterMenu, id);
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

    public int frequency() { return data.get(0); }
    public int mode(Line line) { return data.get(1 + line.ordinal()); }
    public int amount(Line line) { return read(6 + line.ordinal() * 2); }
    public int item() { return read(16); }
    public int liquid() { return read(18); }
    public int chemical() { return read(20); }

    @Override public boolean stillValid(Player actor) {
        return actor == player && player.isAlive() && !player.isSpectator()
                && (!(actor instanceof ServerPlayer) || node != null && node.allows(actor));
    }

    private void refresh() {
        if (node == null || !stillValid(player)) return;
        var link = node.link();
        data.set(0, node.frequency());
        for (var line : LINES) data.set(1 + line.ordinal(), node.mode(line));
        write(6, (int)link.power.getAmount());
        write(8, (int)link.items.amount);
        write(10, (int)(link.liquid.amount / QuantumStore.MB));
        write(12, (int)(link.gas.amount / QuantumStore.MB));
        write(14, (int)link.temperature());
        write(16, BuiltInRegistries.ITEM.getId(link.items.variant.getItem()));
        write(18, BuiltInRegistries.FLUID.getId(link.liquid.variant.getFluid()));
        write(20, BuiltInRegistries.FLUID.getId(link.gas.variant.getFluid()));
    }

    @Override public void broadcastChanges() {
        if (player.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player actor, int id) {
        if (!(actor instanceof ServerPlayer) || node == null || !stillValid(actor)
                || id < 0 || id >= 2 + 2 * LINES.length) return false;
        int step = (id & 1) == 0 ? -1 : 1;
        if (id < 2) node.tune(Math.floorMod(node.frequency() + step, 16));
        else {
            var line = LINES[(id - 2) / 2];
            node.configure(line, Math.floorMod(node.mode(line) + step, 8));
        }
        refresh();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
