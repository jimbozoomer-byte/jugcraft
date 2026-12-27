package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class MagnetizerMenu extends AbstractContainerMenu {
    public static ExtendedMenuType<MagnetizerMenu, Integer> TYPE;
    public static final int SWITCH = 16;
    private final SimpleContainerData data = new SimpleContainerData(7);
    private final InteractionHand hand;
    private final Player carrier;
    private final ItemStack held;

    static void register() {
        TYPE = Registry.register(BuiltInRegistries.MENU, Jugcraft.id("magnetizer"),
                new ExtendedMenuType<>(MagnetizerMenu::new, ByteBufCodecs.VAR_INT.cast()));
    }

    MagnetizerMenu(int id, Inventory inventory, int mode) {
        super(TYPE, id);
        carrier = inventory.player;
        hand = mode == 1 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        held = carrier.getItemInHand(hand);
        addDataSlots(data);
        refresh();
    }

    private void write(int offset, long amount) {
        data.set(offset, (int)(amount & 65535));
        data.set(offset + 1, (int)(amount >>> 16));
    }

    private long read(int offset) {
        return (data.get(offset) & 65535L) | ((data.get(offset + 1) & 65535L) << 16);
    }

    public int frequency() { return data.get(0); }
    public boolean enabled() { return data.get(1) != 0; }
    public boolean online(int index) { return (data.get(2) & (1 << index)) != 0; }
    public long energy() { return read(3); }
    public long rate() { return read(5); }

    private void refresh() {
        if (!(carrier instanceof ServerPlayer owner) || !stillValid(owner)) return;
        int index = Magnetizer.frequency(held);
        data.set(0, index);
        data.set(1, Magnetizer.active(held) ? 1 : 0);
        var store = QuantumStore.get(owner.level());
        data.set(2, store.active(owner.getUUID()));
        var link = Magnetizer.source(owner, index);
        write(3, link == null ? 0 : link.power.getAmount());
        write(5, enabled() ? Magnetizer.recent(owner, index) : 0);
    }

    @Override public boolean stillValid(Player actor) {
        return actor == carrier && actor.isAlive() && !actor.isSpectator()
                && JugcraftConfig.isFeatureEnabled("machines") && (!(actor instanceof ServerPlayer server)
                || !server.hasDisconnected() && held.is(MekaWeapons.magnetizer) && actor.getItemInHand(hand) == held);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
    @Override public void broadcastChanges() {
        if (carrier.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player actor, int key) {
        if (!(actor instanceof ServerPlayer) || !stillValid(actor) || key < 0 || key > SWITCH) return false;
        if (key == SWITCH) Magnetizer.configure(held, Magnetizer.frequency(held), !Magnetizer.active(held));
        else Magnetizer.configure(held, key, Magnetizer.active(held));
        actor.getInventory().setChanged();
        refresh();
        super.broadcastChanges();
        return true;
    }
}
