package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.tools.EquipmentSettings;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A frequency number travels with the item. Authority to withdraw is always the current carrier's. */
final class Magnetizer extends MekaWeapons.Device {
    static final long RATE = 2_500_000L;
    private static final String SETTING = "magnetizer";
    private static final Map<ServerPlayer, Transfer> transfers = new WeakHashMap<>();

    private static final class Transfer {
        long next;
        long time = -1;
        long amount;
        int channel;
    }

    Magnetizer(Properties props) { super(props); }

    @Override boolean accepts(MekaEquipment.Upgrade unit) { return unit == MekaEquipment.Upgrade.COLOR; }
    @Override public long baseCapacity() { return 0; }
    @Override String controls(ItemStack stack) {
        return (active(stack) ? "On" : "Off") + "  /  Private frequency " + (frequency(stack) + 1)
                + ". Use to tune, sneak-use for power.";
    }

    // Magnitude is the one-based channel, sign is the switch. New chargers start switched off.
    private static int setting(ItemStack stack) {
        int n = EquipmentSettings.number(stack, SETTING, -1);
        return n >= -16 && n <= 16 && n != 0 ? n : -1;
    }
    static int frequency(ItemStack stack) { return Math.abs(setting(stack)) - 1; }
    static boolean active(ItemStack stack) { return setting(stack) > 0; }
    static void configure(ItemStack stack, int index, boolean on) {
        if (index >= 0 && index < 16) EquipmentSettings.setNumber(stack, SETTING, on ? index + 1 : -index - 1);
    }

    static QuantumStore.Link source(ServerPlayer player, int frequency) {
        return QuantumStore.get(player.level()).peek(new QuantumStore.Key(player.getUUID(), frequency));
    }

    static long recent(ServerPlayer player, int frequency) {
        var last = transfers.get(player);
        return last != null && last.channel == frequency && player.level().getGameTime() - last.time < 5 ? last.amount : 0;
    }

    @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (!(entity instanceof ServerPlayer player) || !active(stack) || !player.isAlive()
                || player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines")) return;
        long now = level.getGameTime();
        var transfer = transfers.computeIfAbsent(player, p -> new Transfer());
        if (now < transfer.next) return;
        int channel = frequency(stack);
        var link = source(player, channel);
        if (link == null || link.sending || link.power.getAmount() <= 0) return;

        // One allowance across all carried copies. Poll a full inventory only four times per second.
        transfer.next = now + 1;
        long used = ChargerEntity.chargePlayer(player, Math.min(RATE, link.power.getAmount()), true, true, true);
        if (used == 0) {
            transfer.next = now + 5;
            return;
        }
        link.pay(used);
        transfer.amount = used;
        transfer.time = now;
        transfer.channel = channel;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!JugcraftConfig.isFeatureEnabled("machines") || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            var stack = player.getItemInHand(hand);
            if (player.isShiftKeyDown()) {
                configure(stack, frequency(stack), !active(stack));
                player.sendOverlayMessage(Component.literal("Magnetizer " + (active(stack) ? "on" : "off")
                        + "  /  Private frequency " + (frequency(stack) + 1)));
            } else {
                int mode = hand == InteractionHand.MAIN_HAND ? 1 : 2;
                server.openMenu(new ExtendedMenuProvider<Integer>() {
                    @Override public Component getDisplayName() { return Component.literal("Magnetizer"); }
                    @Override public Integer getScreenOpeningData(ServerPlayer p) { return mode; }
                    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                        return new MagnetizerMenu(id, inventory, mode);
                    }
                });
            }
        }
        return InteractionResult.SUCCESS;
    }
}
