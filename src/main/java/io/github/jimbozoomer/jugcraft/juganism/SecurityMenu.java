package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Each action names a fixed row in this viewer's snapshot, never an index into a changing player list. */
public final class SecurityMenu extends AbstractContainerMenu {
    public static final int LIMIT = StorageTrust.MAX, ROWS = 2 * LIMIT, REMOVE = ROWS, ENABLE = 2 * ROWS, PAUSE = ENABLE + 1;
    static final Codec<List<String>> NAMES = Codec.string(1, 64).listOf(0, ROWS);
    public final List<String> names;
    private final SimpleContainerData fields = new SimpleContainerData(ROWS + 2);
    private final Player viewer;
    private final @Nullable Session session;

    static final class Session implements ExtendedMenuProvider<List<String>> {
        final ServerPlayer owner;
        final BlockPos pos;
        final ServerLevel world;
        final StorageTrust store;
        final List<StorageTrust.Guest> entries;
        private final List<String> names;

        Session(ServerPlayer owner, BlockPos pos) {
            this.owner = owner;
            this.pos = pos.immutable();
            world = owner.level();
            store = StorageTrust.get(world);
            var list = new ArrayList<>(store.friends(owner.getUUID()));
            world.players().stream().filter(this::nearby)
                    .filter(p -> !store.listed(owner.getUUID(), p.getUUID()))
                    .sorted(Comparator.comparingDouble(p -> owner.distanceToSqr(p)))
                    .limit(ROWS - list.size()).map(StorageTrust.Guest::of).forEach(list::add);
            entries = List.copyOf(list);
            names = list.stream().map(StorageTrust.Guest::name).toList();
        }
        private boolean nearby(@Nullable ServerPlayer other) {
            return other != null && other != owner && other.level() == world && !other.isSpectator()
                    && other.isAlive() && !other.isInvisibleTo(owner) && owner.distanceToSqr(other) <= 16 * 16;
        }
        @Override public List<String> getScreenOpeningData(ServerPlayer viewer) { return names; }
        @Override public Component getDisplayName() { return Juganism.securityDesk.getName(); }
        @Override public SecurityMenu createMenu(int id, Inventory inv, Player player) {
            return new SecurityMenu(id, inv, names, this);
        }
        boolean change(int command) {
            var uuid = owner.getUUID();
            if (command == ENABLE || command == PAUSE) return store.setSharing(uuid, command == ENABLE);
            if (command < 0 || command >= ENABLE || command % ROWS >= entries.size()) return false;
            var guest = entries.get(command % ROWS);
            if (command >= REMOVE) return store.remove(uuid, guest.id());
            var other = world.getServer().getPlayerList().getPlayer(guest.id());
            return nearby(other) && store.add(uuid, guest);
        }
    }

    SecurityMenu(int id, Inventory inv, List<String> names, @Nullable Session session) {
        super(Juganism.securityMenu, id);
        viewer = inv.player;
        this.names = List.copyOf(names);
        this.session = session;
        addDataSlots(fields);
        refresh();
    }
    public boolean trusted(int row) { return fields.get(row) != 0; }
    public boolean sharing() { return fields.get(ROWS) != 0; }
    public int count() { return fields.get(ROWS + 1); }
    private void refresh() {
        if (session == null) return;
        var owner = viewer.getUUID();
        int count = 0;
        for (int i = 0; i < names.size(); i++) {
            boolean friend = session.store.listed(owner, session.entries.get(i).id());
            fields.set(i, friend ? 1 : 0);
            if (friend) count++;
        }
        fields.set(ROWS, session.store.sharing(owner) ? 1 : 0);
        fields.set(ROWS + 1, count);
    }
    @Override public boolean stillValid(Player player) {
        if (player != viewer || !player.isAlive()) return false;
        return session == null || player == session.owner && player.level() == session.world
                && SecurityDesk.valid(session.owner, session.pos);
    }
    @Override public boolean clickMenuButton(Player player, int command) {
        if (session == null || !stillValid(player) || !session.change(command)) return false;
        refresh();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
