package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** An observer samples committed changes to one frequency, never a list of world chunks. */
public final class NetworkMenu extends AbstractContainerMenu {
    private static final Map<ServerPlayer, Integer> LAST = new WeakHashMap<>();
    public static final int TABS = 16, FAMILIES = QuantumFlow.FAMILIES, INTERVAL = 40;
    private final Player viewer;
    private final Level world;
    private final @Nullable BlockPos pos;
    private final @Nullable InteractionHand hand;
    private final ItemStack tablet;
    private final SimpleContainerData fields = new SimpleContainerData(18 + FAMILIES * 5);
    private QuantumFlow flow;
    private QuantumFlow.Window window;
    private long previousIn, previousOut, start;
    private final long[] previous = new long[FAMILIES];

    NetworkMenu(int id, Inventory inventory, @Nullable BlockPos pos, @Nullable InteractionHand hand) {
        super(Juganism.networkMenu, id);
        viewer = inventory.player;
        world = viewer.level();
        this.pos = pos;
        this.hand = hand;
        tablet = hand == null ? ItemStack.EMPTY : viewer.getItemInHand(hand);
        addDataSlots(fields);
        if (viewer instanceof ServerPlayer server) {
            int last = LAST.getOrDefault(server, 0);
            fields.set(0, last & 15);
            fields.set(1, last >> 4);
            sample(server, true);
        }
    }

    @Override public boolean stillValid(Player player) {
        if (player != viewer || player.level() != world || !player.isAlive() || player.isSpectator()) return false;
        if (!(player instanceof ServerPlayer)) return true;
        if (!JugcraftConfig.isFeatureEnabled("machines")) return false;
        if (pos != null) return player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= 64 && world.hasChunkAt(pos)
                && world.getBlockState(pos).is(Juganism.networkController);
        return hand != null && tablet.is(Juganism.networkTablet) && player.getItemInHand(hand) == tablet;
    }

    private void put(int index, long value) {
        for (int i = 0; i < 4; i++) fields.set(index + i, (int)(value >>> (16 * i)) & 65535);
    }
    private long get(int index) {
        long value = 0;
        for (int i = 3; i >= 0; i--) value = (value << 16) | (fields.get(index + i) & 65535);
        return value;
    }
    public int frequency() { return fields.get(0); }
    public int tab() { return fields.get(1); }
    public int ticks() { return fields.get(2); }
    public boolean active(int channel) { return (fields.get(3) & (1 << channel)) != 0; }
    public int content() { return (fields.get(4) & 65535) | (fields.get(5) << 16); }
    public long stock() { return get(6); }
    public long input() { return get(10); }
    public long output() { return get(14); }
    public int devices(int id) { return fields.get(18 + 5 * id) & 65535; }
    public long amount(int id) { return get(19 + 5 * id); }
    public static long droplets() { return QuantumStore.MB; }

    private void release() {
        if (flow != null) flow.close();
        flow = null;
        window = null;
    }
    @Override public void removed(Player player) {
        release();
        super.removed(player);
    }
    void sample(ServerPlayer server, boolean restart) {
        var store = QuantumStore.get(server.level());
        var link = store.peek(new QuantumStore.Key(server.getUUID(), frequency()));
        int tab = tab();
        var current = link == null ? null : link.flow;
        long now = world.getGameTime();
        boolean reset = restart || flow != current;
        if (flow != current) {
            release();
            flow = current;
            if (current != null) window = current.watch();
        }
        fields.set(2, reset ? 0 : Math.clamp(now - start, 1, 32767));
        start = now;
        fields.set(3, store.active(server.getUUID()));
        int content = link == null ? 0 : switch (tab) {
            case 1 -> BuiltInRegistries.ITEM.getId(link.items.variant.getItem());
            case 2 -> BuiltInRegistries.FLUID.getId(link.liquid.variant.getFluid());
            case 3 -> BuiltInRegistries.FLUID.getId(link.gas.variant.getFluid());
            default -> 0;
        };
        fields.set(4, content & 65535);
        fields.set(5, content >>> 16);
        put(6, link == null ? 0 : switch (tab) {
            case 0 -> link.power.getAmount();
            case 1 -> link.items.amount;
            case 2 -> link.liquid.amount;
            case 3 -> link.gas.amount;
            default -> (long)link.temperature();
        });
        long in = window == null ? 0 : window.input(tab);
        long out = window == null ? 0 : window.output(tab);
        put(10, reset ? 0 : in - previousIn);
        put(14, reset ? 0 : out - previousOut);
        previousIn = in;
        previousOut = out;
        for (int i = 0; i < FAMILIES; i++) {
            int count = flow == null ? 0 : flow.online[i];
            long amount = window == null ? 0 : tab == 0 ? window.family(i) : i == QuantumFlow.PORT ? out : 0;
            fields.set(18 + i * 5, Math.clamp(count, 0, 65535));
            put(19 + i * 5, reset ? 0 : amount - previous[i]);
            previous[i] = amount;
        }
    }

    @Override public boolean clickMenuButton(Player actor, int command) {
        if (!(actor instanceof ServerPlayer server) || !stillValid(server) || command < 0 || command >= TABS + 5)
            return false;
        if (command < TABS) fields.set(0, command);
        else fields.set(1, command - TABS);
        LAST.put(server, frequency() | (tab() << 4));
        sample(server, true);
        return true;
    }
    @Override public void broadcastChanges() {
        if (viewer instanceof ServerPlayer server && world.getGameTime() - start >= INTERVAL && stillValid(server))
            sample(server, false);
        super.broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
