package io.github.jimbozoomer.jugcraft.grave;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.mixin.ApartmentPlayerSaveAccess;
import io.github.jimbozoomer.jugcraft.mixin.GraveStorageAccess;
import io.github.jimbozoomer.jugcraft.town.Jugs;
import java.io.IOException;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Server-thread settlement shared by graves, the recovery command and the office.
 * The original goods stay locked in the grave until the wallet and inventory each save a matching receipt. */
public final class GraveClaims {
    private static final String KEY = "grave_delivery";
    private static final AttachmentType<String> RECEIVED = AttachmentRegistry.<String>builder()
            .persistent(Codec.STRING).copyOnDeath().buildAndRegister(Jugcraft.id(KEY));
    private static final String RETRY = "Recovery is reserved. Reconnect or try again to finish it without paying twice.";

    private GraveClaims() {}

    static void register() {
        ServerPlayConnectionEvents.JOIN.register((connection, sender, server) -> {
            ServerPlayer player = connection.player;
            if (GraveStore.get(server).claims.containsKey(player.getUUID())) {
                Result result = resume(player);
                player.sendSystemMessage(Component.literal(result.message()));
            }
        });
    }

    public record Result(int count, String message) {
        static Result error(String message) { return new Result(0, message); }
    }

    public static long fee(GraveStore.Grave grave) {
        return grave.marked() ? Math.min(100L, 5L * grave.items().size()) : 0;
    }

    /** Held server-side by one open menu. The client can select a row but cannot supply goods or a price. */
    public record Quote(UUID id, long fee, List<ItemStack> stacks, Map<EquipmentSlot, Integer> worn) {
        public static Quote of(GraveStore.Grave grave) {
            return new Quote(grave.id(), GraveClaims.fee(grave), grave.items().stream().map(ItemStack::copy).toList(), grave.worn());
        }

        boolean matches(GraveStore.Grave current) {
            if (!id.equals(current.id()) || fee != GraveClaims.fee(current) || stacks.size() != current.items().size()
                    || !worn.equals(current.worn())) return false;
            for (int i = 0; i < stacks.size(); i++) {
                if (!ItemStack.matches(stacks.get(i), current.items().get(i))) return false;
            }
            return true;
        }
    }

    /** Simulate on copies, merging identical components before filling vacant main slots. Extra slots
     * are virtual so the shortfall includes partial stacks, unusual stack limits and multiple identical drops. */
    private record Plan(List<ItemStack> slots, Map<EquipmentSlot, ItemStack> armor, List<Integer> counts, int missing) {
        static Plan fit(ServerPlayer player, GraveStore.Grave grave, List<Integer> limits) {
            var goods = grave.items();
            var armor = new EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
            var inventory = player.getInventory();
            List<ItemStack> slots = new ArrayList<>();
            for (ItemStack item : inventory.getNonEquipmentItems()) slots.add(item.copy());
            int real = slots.size();
            List<Integer> counts = new ArrayList<>();
            for (int i = 0; i < goods.size(); i++) {
                ItemStack item = goods.get(i);
                int left = limits == null ? item.getCount() : limits.get(i);
                if (left < 0 || left > item.getCount()) throw new IllegalStateException("Invalid grave receipt");
                int delivered = 0;
                var worn = grave.slotAt(i);
                if (left > 0 && worn != null && player.canUseSlot(worn) && !player.hasItemInSlot(worn)
                        && player.isEquippableInSlot(item, worn)) {
                    armor.put(worn, item.copyWithCount(1));
                    left--;
                    delivered++;
                }
                for (int j = 0; j < slots.size() && left > 0; j++) {
                    ItemStack slot = slots.get(j);
                    if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(item, slot)) continue;
                    int n = Math.min(left, Math.max(0, inventory.getMaxStackSize(slot) - slot.getCount()));
                    slot.grow(n);
                    left -= n;
                    if (j < real) delivered += n;
                }
                for (int j = 0; left > 0; j++) {
                    if (j == slots.size()) slots.add(ItemStack.EMPTY);
                    if (!slots.get(j).isEmpty()) continue;
                    int n = Math.min(left, Math.max(1, inventory.getMaxStackSize(item)));
                    slots.set(j, item.copyWithCount(n));
                    left -= n;
                    if (j < real) delivered += n;
                }
                counts.add(delivered);
            }
            return new Plan(slots.subList(0, real), armor, List.copyOf(counts), slots.size() - real);
        }

        void give(ServerPlayer player) {
            var inventory = player.getInventory();
            for (int i = 0; i < slots.size(); i++) {
                if (!ItemStack.matches(inventory.getItem(i), slots.get(i))) inventory.setItem(i, slots.get(i));
            }
            armor.forEach(player::setItemSlot);
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
        }
    }

    public static int missingSlots(ServerPlayer player, GraveStore.Grave grave) {
        return Plan.fit(player, grave, null).missing();
    }

    private static Result space(int missing) {
        return Result.error("Free " + missing + " more inventory slot" + (missing == 1 ? "" : "s") + " and try again.");
    }

    static Result atMarker(ServerPlayer player, UUID id) {
        return begin(player, id, null);
    }

    /** Called only by DeathLedger after validating the open container and proximity to the desk. */
    static Result purchase(ServerPlayer player, Quote quote) {
        return begin(player, quote.id(), quote);
    }

    private static Result begin(ServerPlayer player, UUID id, Quote quote) {
        if (!player.isAlive() || player.isSpectator()) return Result.error("Return when alive.");
        MinecraftServer server = player.level().getServer();
        UUID owner = player.getUUID();
        var store = GraveStore.get(server);
        if (store.claims.containsKey(owner)) return resume(player);
        var grave = store.get(id);
        if (grave == null || !grave.owner().equals(owner)) return Result.error("That grave is no longer available.");
        long fee = 0;
        if (quote == null) {
            var level = server.getLevel(grave.location().dimension());
            var pos = grave.location().pos();
            if (grave.marked() && (level == null || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null))
                return Result.error("Travel to the grave or visit Death’s Office.");
            if (grave.marked() && GraveMarkers.matches(level, pos, id)
                    && (level != player.level() || player.distanceToSqr(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5) > 64))
                return Result.error("Move within 8 blocks of your grave.");
        } else {
            if (!quote.matches(grave)) return Result.error("This grave changed. Check its contents and fee again.");
            fee = quote.fee();
            if (Jugs.balance(server, owner) < fee) return Result.error("You need " + fee + " Jugs for this recovery.");
        }
        Plan plan = Plan.fit(player, grave, null);
        if (quote != null && plan.missing() > 0) return space(plan.missing());
        if (plan.counts().stream().noneMatch(n -> n > 0)) return space(plan.missing());
        store.claims.put(owner, new GraveStore.Claim(UUID.randomUUID(), id, fee, plan.counts()));
        if (!checkpoint(server, store)) return Result.error(RETRY);
        return settle(player, true);
    }

    static Result resume(ServerPlayer player) {
        var server = player.level().getServer();
        if (!player.isAlive() || player.isSpectator()) return Result.error(RETRY);
        var store = GraveStore.get(server);
        var claim = store.claims.get(player.getUUID());
        if (claim == null) return Result.error("No pending recovery.");
        // A restart before the debit must never silently spend money. Release the quote for a fresh choice.
        if (claim.fee() > 0 && !Jugs.data(server).paidForGrave(player.getUUID(), claim.receipt())) {
            store.claims.remove(player.getUUID());
            store.setDirty();
            return Result.error("No payment was taken. Select the grave again.");
        }
        if (!checkpoint(server, store)) return Result.error(RETRY);
        return settle(player, false);
    }

    private static Result settle(ServerPlayer player, boolean allowPayment) {
        MinecraftServer server = player.level().getServer();
        UUID owner = player.getUUID();
        var store = GraveStore.get(server);
        var claim = store.claims.get(owner);
        var grave = store.get(claim.grave());
        if (grave == null || !owner.equals(grave.owner()) || claim.counts().size() != grave.items().size())
            return Result.error("Recovery record needs administrator review.");
        String receipt = claim.receipt().toString();
        // Persist the starting inventory before debiting. A crash here must not restore a pre-death inventory.
        if (!receipt.equals(player.getAttached(RECEIVED))) {
            String prepared = "prepare:" + receipt;
            player.setAttached(RECEIVED, prepared);
            if (!savePlayer(player, prepared)) return Result.error(RETRY);
        }
        if (claim.fee() > 0) {
            var wallet = Jugs.data(server);
            if (!wallet.paidForGrave(owner, claim.receipt()) &&
                    (!allowPayment || !wallet.payForGrave(owner, claim.receipt(), claim.fee()))) return Result.error(RETRY);
            wallet.setDirty();
            if (!saved(server, "jugs").getCompoundOrEmpty("grave_payments").getStringOr(owner.toString(), "").equals(receipt))
                return Result.error(RETRY);
        }
        if (!receipt.equals(player.getAttached(RECEIVED))) {
            Plan plan = Plan.fit(player, grave, claim.counts());
            if (plan.missing() > 0) return space(plan.missing());
            plan.give(player);
            player.setAttached(RECEIVED, receipt);
        }
        if (!savePlayer(player, receipt)) return Result.error(RETRY);

        List<ItemStack> left = new ArrayList<>();
        var worn = new EnumMap<EquipmentSlot, Integer>(EquipmentSlot.class);
        int count = 0;
        for (int i = 0; i < claim.counts().size(); i++) {
            ItemStack original = grave.items().get(i);
            int moved = claim.counts().get(i);
            count += moved;
            if (moved < original.getCount()) {
                var slot = grave.slotAt(i);
                if (slot != null && moved == 0) worn.put(slot, left.size());
                left.add(original.copyWithCount(original.getCount() - moved));
            }
        }
        store.claims.remove(owner);
        GraveStore.Retired retired = null;
        if (left.isEmpty()) {
            store.remove(grave.id());
            if (grave.marked()) {
                retired = new GraveStore.Retired(grave.id(), grave.location());
                store.retire(retired);
            }
        } else {
            store.put(new GraveStore.Grave(grave.id(), owner, grave.location(), List.copyOf(left), grave.marked(), worn));
        }
        if (!checkpoint(server, store)) {
            // Keep the lock and original stacks until a later save acknowledges closure. The receipt prevents redelivery.
            store.put(grave);
            store.claims.put(owner, claim);
            if (retired != null) store.forgetMarker(grave.location());
            return Result.error(RETRY);
        }
        if (retired != null) GraveMarkers.clean(server.getLevel(grave.location().dimension()), store, retired, false);
        return new Result(count, "Recovered " + count + " items" + (claim.fee() > 0 ? " for " + claim.fee() + " Jugs" : "")
                + (left.isEmpty() ? ". Grave emptied." : ". Make room and return for the rest."));
    }

    private static boolean savePlayer(ServerPlayer player, String receipt) {
        var players = player.level().getServer().getPlayerList();
        ((ApartmentPlayerSaveAccess)players).jugcraft$saveApartmentRecipient(player);
        var disk = players.loadPlayerData(player.nameAndId());
        return disk.flatMap(tag -> tag.getCompound("fabric:attachments"))
                .flatMap(tag -> tag.getString("jugcraft:" + KEY)).filter(receipt::equals).isPresent();
    }

    private static boolean checkpoint(MinecraftServer server, GraveStore store) {
        store.checkpoint = UUID.randomUUID().toString();
        store.setDirty();
        return store.checkpoint.equals(saved(server, "death_graves").getStringOr("checkpoint", ""));
    }

    private static CompoundTag saved(MinecraftServer server, String name) {
        var storage = server.overworld().getDataStorage();
        try {
            storage.saveAndJoin();
            var file = ((GraveStorageAccess)storage).jugcraft$graveDataFile(Jugcraft.id(name));
            return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data");
        } catch (IOException | RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger(GraveClaims.class).error("Could not confirm {}", name, error);
            return new CompoundTag();
        }
    }
}
