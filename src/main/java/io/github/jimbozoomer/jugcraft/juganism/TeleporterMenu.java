package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class TeleporterMenu extends AbstractContainerMenu {
    public static final int PREVIOUS = 0, NEXT = 1, TRAVEL = 2;
    public enum Status { FRAME, WAITING, POWER, READY }

    private final Player player;
    private final @Nullable TeleporterEntity gate;
    private final @Nullable InteractionHand hand;
    private final ItemStack remote;
    private final SimpleContainerData data = new SimpleContainerData(13);
    private final List<ResourceKey<Level>> dimensions;
    private TeleporterEntity.Route quote;

    TeleporterMenu(int id, Inventory inventory, @Nullable TeleporterEntity gate, int mode) {
        super(Juganism.teleporterMenu, id);
        player = inventory.player;
        this.gate = gate;
        hand = mode == 0 ? null : mode == 1 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        remote = hand == null ? ItemStack.EMPTY : player.getItemInHand(hand);
        dimensions = player instanceof ServerPlayer server ? ordered(server.level().getServer().levelKeys()) : List.of();
        addDataSlots(data);
        refresh();
    }

    public static List<ResourceKey<Level>> ordered(Set<ResourceKey<Level>> worlds) {
        return worlds.stream().sorted(Comparator.comparing(key -> key.identifier().toString())).toList();
    }

    private void write(int field, int value) {
        data.set(field, value & 65535);
        data.set(field + 1, value >>> 16);
    }

    private int read(int field) {
        return (data.get(field) & 65535) | (data.get(field + 1) << 16);
    }

    public int frequency() { return data.get(0); }
    public Status status() { return Status.values()[data.get(1)]; }
    public int energy() { return read(2); }
    public int fare() { return read(4); }
    public BlockPos destination() { return new BlockPos(read(6), read(8), read(10)); }
    public int dimension() { return data.get(12); }
    public boolean portable() { return hand != null; }

    @Override public boolean stillValid(Player actor) {
        if (actor != player || !player.isAlive() || player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines")) return false;
        if (!(player instanceof ServerPlayer)) return true;
        return portable() ? remote.is(Juganism.portableTeleporter) && player.getItemInHand(hand) == remote
                : gate != null && gate.allows(actor);
    }

    private void refresh() {
        if (!(player instanceof ServerPlayer server) || !stillValid(player)) return;
        int channel = portable() ? remote.getOrDefault(Juganism.teleporterFrequency, 0) : gate.frequency();
        data.set(0, channel);
        write(2, (int)(portable() ? Chargeable.energy(remote) : gate.energy().getAmount()));
        quote = portable() ? TeleporterEntity.nearest(server.level(), server.blockPosition(), player.getUUID(), channel, null)
                : gate.route();
        if (quote == null) {
            data.set(1, (!portable() && gate.frame() == null ? Status.FRAME : Status.WAITING).ordinal());
            write(4, 0);
            data.set(12, -1);
            return;
        }
        data.set(1, (energy() < quote.cost() ? Status.POWER : Status.READY).ordinal());
        write(4, (int)quote.cost());
        var target = quote.at();
        write(6, target.pos().getX());
        write(8, target.pos().getY());
        write(10, target.pos().getZ());
        data.set(12, dimensions.indexOf(target.dimension()));
    }

    @Override public void broadcastChanges() {
        if (player.tickCount % 10 == 0) refresh();
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player actor, int id) {
        if (!(actor instanceof ServerPlayer server) || !stillValid(actor)) return false;
        if (id == PREVIOUS || id == NEXT) {
            int number = Math.floorMod(frequency() + (id == NEXT ? 1 : -1), 16);
            if (portable()) remote.set(Juganism.teleporterFrequency, number);
            else gate.tune(number);
            refresh();
            return true;
        }
        if (id != TRAVEL || !portable() || quote == null || status() != Status.READY) return false;
        if (!TeleporterEntity.travel(server, null, remote, quote)) {
            server.sendOverlayMessage(Component.literal("Check your destination and try again."));
            refresh();
            return false;
        }
        server.closeContainer();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
