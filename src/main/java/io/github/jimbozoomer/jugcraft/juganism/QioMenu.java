package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.guide.ContentFamily;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock.Kind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Only the displayed page and counters are synchronized. The client never specifies an item to create. */
public final class QioMenu extends AbstractContainerMenu {
    public static final int BACK = 0, NEXT = 1, PREVIOUS_CHANNEL = 2, NEXT_CHANNEL = 3, TOGGLE = 4,
            LESS = 5, MORE = 6, DIVIDE = 7, MULTIPLY = 8, REVERSE = 9;
    public enum Sort { NAME, COUNT, ID, MOD }
    private static final Sort[] ORDERS = Sort.values();
    private static final int PAGE_SIZE = 24, COUNTS = 22;
    public static final int GRID = PAGE_SIZE + 36, RESULT = GRID + 9;
    public static final int TAB = 10, REFILL = 13, SEND_GRID = 14, RETURN_GRID = 15;
    public static final int DIRECTORY = 16, TUNE = 17, ROUND_ROBIN = 40;
    private final SimpleContainerData listings = new SimpleContainerData(QioFrequencies.SIZE);
    private final @Nullable QioCrafting crafting;
    private final Inventory inventory;
    public final Kind kind;
    public final int icons;
    private final SimpleContainer display;
    private final ContainerData fields;
    private final @Nullable QioEntity node;
    private final @Nullable InteractionHand hand;
    private final ItemStack handset;
    private QioStorage.View previous;
    private int page;
    private Filter search = Filter.parse("");

    public record Search(int menu, String text) implements CustomPacketPayload {
        static final Type<Search> TYPE = new Type<>(Jugcraft.id("qio_search"));
        static final StreamCodec<RegistryFriendlyByteBuf, Search> STREAM = new StreamCodec<>() {
            @Override public Search decode(RegistryFriendlyByteBuf in) { return new Search(in.readVarInt(), in.readUtf(48)); }
            @Override public void encode(RegistryFriendlyByteBuf out, Search p) {
                out.writeVarInt(p.menu);
                out.writeUtf(p.text, 48);
            }
        };
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        QioTransfer.register();
        QioFrequencies.register();
        PayloadTypeRegistry.serverboundPlay().register(Search.TYPE, Search.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Search.TYPE, (packet, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof QioMenu menu && menu.containerId == packet.menu()
                    && menu.kind == Kind.DASHBOARD && menu.stillValid(player) && RateGate.allow(player, "qio_search", 2)) {
                menu.search(packet.text());
                menu.broadcastChanges();
            }
        });
    }

    QioMenu(int id, Inventory inventory, Kind kind, @Nullable QioEntity node) {
        this(id, inventory, kind, node, null);
    }

    QioMenu(int id, Inventory inventory, InteractionHand hand) {
        this(id, inventory, Kind.DASHBOARD, null, hand);
    }

    private QioMenu(int id, Inventory inventory, Kind kind, @Nullable QioEntity node, @Nullable InteractionHand hand) {
        super(Juganism.qioMenu, id);
        this.hand = hand;
        handset = hand == null ? ItemStack.EMPTY : inventory.player.getItemInHand(hand);
        this.inventory = inventory;
        this.node = node;
        this.kind = kind;
        this.icons = switch (kind) { case DASHBOARD -> PAGE_SIZE; case ARRAY -> QioEntity.BAYS; default -> 1; };
        display = new SimpleContainer(icons);
        fields = new SimpleContainerData(COUNTS + 4 * icons);
        for (int i = 0; i < icons; i++) {
            int x = kind == Kind.DASHBOARD ? 16 + i % 8 * 28 : kind == Kind.ARRAY ? 19 + i % 6 * 32 : 22;
            int y = kind == Kind.DASHBOARD ? 56 + i / 8 * 28 : kind == Kind.ARRAY ? 57 + i / 6 * 34 : 58;
            addSlot(new Slot(display, i, x, y) {
                @Override public boolean mayPlace(ItemStack s) { return false; }
                @Override public boolean mayPickup(Player p) { return false; }
            });
        }
        addStandardInventorySlots(inventory, storageWidth() / 2 - 80, 145);
        crafting = kind == Kind.DASHBOARD ? new QioCrafting(this, inventory.player, this::addSlot) : null;
        addDataSlots(fields);
        addDataSlots(listings);
        refresh(true);
    }

    public int storageWidth() { return kind == Kind.DASHBOARD ? 244 : 210; }
    public int width() { return kind == Kind.DASHBOARD ? 318 : 210; }
    public int tab() { return fields.get(20); }
    boolean isTunedTo(int index) { return channel().number() == index; }
    /** A snapshot on request. Zero means no mounted drives, 1..101 is the percentage used plus one. */
    public int usage(int index) { return listings.get(index) - 1; }

    private void loadDirectory(ServerPlayer player) {
        var store = storage();
        for (int i = 0; i < QioFrequencies.SIZE; i++) {
            var view = store.open(new QioStorage.Channel(player.getUUID(), i));
            long capacity = view.capacity();
            listings.set(i, capacity == 0 ? 0 : 1 + (int)(100.0 * view.used() / capacity));
        }
    }

    public boolean refill() { return fields.get(21) != 0; }
    QioStorage.View stock() { return storage().open(channel()); }

    @Nullable QioCrafting workbench(int tab, int frequency) {
        return tab == tab() && frequency == channel().number() ? crafting : null;
    }

    void changedStock() {
        refresh(false);
        broadcastChanges();
    }

    @Override public void slotsChanged(net.minecraft.world.Container changed) {
        if (crafting != null && changed == crafting.grid && inventory.player instanceof ServerPlayer server)
            crafting.update(server);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != display && (crafting == null || slot.container != crafting.result)
                && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (crafting != null && player instanceof ServerPlayer)
            crafting.close(container -> clearContainer(player, container));
    }
    public int frequency() { return fields.get(0); }
    public int page() { return fields.get(1); }
    public int pages() { return Math.max(1, fields.get(2)); }
    public int drives() { return fields.get(3); }
    public boolean toggled() { return (fields.get(4) & 1) != 0; }
    public boolean roundRobin() { return (fields.get(4) & 2) != 0; }
    public boolean emitting() { return fields.get(5) != 0; }
    public Sort sort() { return ORDERS[fields.get(6)]; }
    public boolean descending() { return fields.get(7) != 0; }
    public long used() { return number(8); }
    public long capacity() { return number(12); }
    public long threshold() { return number(16); }
    public long amount(int i) { return number(COUNTS + i * 4); }

    private void number(int index, long value) {
        for (int i = 0; i < 4; i++) fields.set(index + i, (int)(value >>> (16 * i)) & 65535);
    }
    private long number(int index) {
        long n = 0;
        for (int i = 0; i < 4; i++) n |= (long)(fields.get(index + i) & 65535) << (16 * i);
        return n;
    }

    @Override public boolean stillValid(Player player) {
        if (player != inventory.player) return false;
        if (node != null) return node.allows(player);
        if (hand == null) return player.level().isClientSide();
        return !player.isSpectator() && handset.is(Juganism.portableDashboard) && player.getItemInHand(hand) == handset;
    }

    private boolean active(Player player) {
        return player instanceof ServerPlayer && stillValid(player);
    }

    private QioStorage.Channel channel() {
        if (node != null) return node.channel();
        return new QioStorage.Channel(inventory.player.getUUID(), handset.getOrDefault(Juganism.qioFrequency, 0));
    }

    private QioStorage storage() {
        return QioStorage.get(((ServerPlayer)inventory.player).level());
    }
    private void refresh(boolean force) {
        if (!active(inventory.player)) return;
        var store = storage();
        var channel = channel();
        var view = store.open(channel);
        fields.set(0, channel.number());
        fields.set(3, view.size());
        boolean enabled = kind == Kind.DASHBOARD ? sort() == Sort.COUNT : kind == Kind.SENSOR ? node.inverted() : node.running();
        fields.set(4, (enabled ? 1 : 0) | (kind == Kind.EXPORT && node.roundRobin() ? 2 : 0));
        fields.set(5, node != null && node.emitting() ? 1 : 0);
        number(8, view.used());
        number(12, view.capacity());
        number(16, node != null ? node.threshold() : 0);
        if (kind == Kind.DASHBOARD) {
            if (force || !view.sameTypes(previous) || sort() == Sort.COUNT && !view.same(previous)) {
                catalog(view);
            } else if (!view.same(previous)) {
                // Only count sorting can move an existing row when a quantity changes.
                for (int i = 0; i < icons; i++) {
                    var stack = display.getItem(i);
                    if (!stack.isEmpty()) number(COUNTS + i * 4, view.amount(ItemVariant.of(stack)));
                }
            }
        } else if (kind == Kind.ARRAY) {
            for (int i = 0; i < icons; i++) {
                var stack = node.bay(i);
                var drive = store.read(stack, node.channel().owner());
                show(i, stack, drive == null ? 0 : drive.used());
            }
        } else {
            var filter = node.filter();
            show(0, filter.isBlank() ? ItemStack.EMPTY : filter.toStack(),
                    filter.isBlank() ? view.used() : view.amount(filter));
        }
        previous = view;
    }

    private void show(int slot, ItemStack stack, long count) {
        if (!ItemStack.matches(display.getItem(slot), stack)) display.setItem(slot, stack.copy());
        number(COUNTS + slot * 4, count);
    }

    // An optional @namespace / @guide-family or #item-tag narrows the usual name or ID search.
    private record Filter(char mode, String term, String text) {
        static Filter parse(String raw) {
            String query = raw.strip().toLowerCase(Locale.ROOT);
            if (!query.startsWith("@") && !query.startsWith("#")) return new Filter(' ', "", query);
            int space = query.indexOf(' ');
            return new Filter(query.charAt(0), query.substring(1, space < 0 ? query.length() : space),
                    space < 0 ? "" : query.substring(space).strip());
        }

        boolean matches(ItemVariant key, Identifier id, String name) {
            if (!text.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(text) && !id.toString().contains(text)) {
                boolean match = false;
                for (String alias : WorkshopAliases.of(id)) if (alias.contains(text)) { match = true; break; }
                if (!match) return false;
            }
            if (term.isEmpty()) return true;
            if (mode == '#')
                return key.getItem().builtInRegistryHolder().tags().anyMatch(tag -> tag.location().toString().contains(term));
            if (id.getNamespace().contains(term)) return true;
            var family = ContentFamily.of(key.getItem());
            return family != null && family.keywords().toLowerCase(Locale.ROOT).contains(term);
        }
    }

    void search(String text) {
        var filter = Filter.parse(text);
        if (search.equals(filter)) return;
        search = filter;
        page = 0;
        refresh(true);
    }

    private record Result(ItemVariant key, Identifier id, String name, long count) {
        String mod() {
            var family = ContentFamily.of(key.getItem());
            return family == null ? id.getNamespace() : family.group();
        }
    }

    private void catalog(QioStorage.View view) {
        var rows = new ArrayList<Result>();
        view.catalog().forEach((key, count) -> {
            String name = key.toStack().getHoverName().getString();
            var id = BuiltInRegistries.ITEM.getKey(key.getItem());
            if (search.matches(key, id, name)) rows.add(new Result(key, id, name, count));
        });
        Comparator<Result> alphabetic = Comparator.comparing(Result::name, String.CASE_INSENSITIVE_ORDER);
        Comparator<Result> byId = Comparator.comparing(Result::id,
                Comparator.comparing(Identifier::getNamespace).thenComparing(Identifier::getPath));
        Comparator<Result> primary = switch (sort()) {
            case NAME -> alphabetic;
            case COUNT -> Comparator.comparingLong(Result::count);
            case ID -> byId;
            case MOD -> Comparator.comparing(Result::mod, String.CASE_INSENSITIVE_ORDER);
        };
        rows.sort((descending() ? primary.reversed() : primary).thenComparing(alphabetic).thenComparing(byId));
        int pages = Math.max(1, (rows.size() + icons - 1) / icons);
        page = Math.clamp(page, 0, pages - 1);
        fields.set(1, page);
        fields.set(2, pages);
        for (int i = 0; i < icons; i++) {
            int offset = i + page * icons;
            if (offset >= rows.size()) show(i, ItemStack.EMPTY, 0);
            else {
                var row = rows.get(offset);
                show(i, row.key().toStack(), row.count());
            }
        }
    }

    @Override public void broadcastChanges() {
        if (inventory.player.tickCount % 5 == 0) refresh(false);
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!active(player)) return false;
        if (id == DIRECTORY) {
            if (!getCarried().isEmpty() || !RateGate.allow((ServerPlayer)player, "qio_directory", 4)) return false;
            loadDirectory((ServerPlayer)player);
            return true;
        }
        boolean direct = id >= TUNE && id < TUNE + QioFrequencies.SIZE;
        if (direct || id == PREVIOUS_CHANNEL || id == NEXT_CHANNEL) {
            if (!getCarried().isEmpty()) return false;
            int delta = direct ? id - TUNE - channel().number() : id == NEXT_CHANNEL ? 1 : -1;
            if (delta == 0) return true;
            fields.set(21, 0);
            if (node != null) node.tune(delta);
            else {
                handset.set(Juganism.qioFrequency, Math.floorMod(channel().number() + delta, 16));
                inventory.setChanged();
            }
            page = 0;
        } else if (kind == Kind.DASHBOARD) {
            if (id >= TAB && id < TAB + 3 && crafting != null) {
                if (!getCarried().isEmpty()) return false;
                crafting.select((ServerPlayer)player, tab(), id - TAB);
                fields.set(20, id - TAB);
            } else if (id == REFILL) fields.set(21, refill() ? 0 : 1);
            else if (id == SEND_GRID && crafting != null) crafting.store((ServerPlayer)player);
            else if (id == RETURN_GRID && crafting != null) {
                for (int i = GRID; i < RESULT; i++) {
                    var slot = getSlot(i);
                    if (slot.hasItem() && slot.mayPickup(player)) moveItemStackTo(slot.getItem(), icons, GRID, true);
                }
                crafting.update((ServerPlayer)player);
            } else if (id == BACK && page > 0) page--;
            else if (id == NEXT && page + 1 < pages()) page++;
            else if (id == TOGGLE) {
                fields.set(6, (sort().ordinal() + 1) % ORDERS.length);
                fields.set(7, sort() == Sort.COUNT ? 1 : 0);
                page = 0;
            } else if (id == REVERSE) {
                fields.set(7, descending() ? 0 : 1);
                page = 0;
            } else return false;
        } else if (id == ROUND_ROBIN && kind == Kind.EXPORT) {
            node.toggleRoundRobin();
        } else if (id == TOGGLE && kind != Kind.ARRAY) {
            node.toggle();
        } else if (kind == Kind.SENSOR) {
            long old = node.threshold();
            switch (id) {
                case LESS -> node.threshold(old - 1);
                case MORE -> node.threshold(old + 1);
                case DIVIDE -> node.threshold(old / 10);
                case MULTIPLY -> node.threshold(old * 10);
                default -> { return false; }
            }
        } else return false;
        refresh(true);
        return true;
    }

    private void deposit(ItemStack stack, boolean one) {
        if (stack.isEmpty() || stack == handset) return;
        var view = storage().open(channel());
        int moved = (int)view.insert(ItemVariant.of(stack), one ? 1 : stack.getCount());
        stack.shrink(moved);
    }

    private void take(int i, boolean single, boolean shift) {
        var sample = display.getItem(i);
        if (sample.isEmpty()) return;
        var key = ItemVariant.of(sample);
        var view = storage().open(channel());
        int count = (int)Math.min(view.amount(key), single ? 1 : sample.getMaxStackSize());
        if (count == 0) return;
        if (shift) {
            var request = sample.copyWithCount(count);
            // Inventory.add discards overflow in creative. Only debit what reached a real slot.
            moveItemStackTo(request, icons, icons + 36, false);
            count -= request.getCount();
        } else setCarried(sample.copyWithCount(count));
        if (count > 0) view.extract(key, count);
    }

    private void bay(int slot, boolean shift) {
        if (!getCarried().isEmpty()) {
            if (!shift) node.install(slot, getCarried());
        } else if (!node.bay(slot).isEmpty()) {
            if (shift) {
                if (inventory.getFreeSlot() >= 0) inventory.add(node.eject(slot));
            } else setCarried(node.eject(slot));
        }
    }

    @Override public void clicked(int slot, int button, ContainerInput mode, Player player) {
        if (slot < 0 || slot >= icons) {
            if (crafting != null && slot >= GRID && player instanceof ServerPlayer && !active(player)) return;
            super.clicked(slot, button, mode, player);
            if (slot == RESULT && active(player)) refresh(false);
            return;
        }
        boolean shift = mode == ContainerInput.QUICK_MOVE;
        if (!active(player) || !shift && mode != ContainerInput.PICKUP
                || button < 0 || button > 1) return;
        switch (kind) {
            case ARRAY -> bay(slot, shift);
            case DASHBOARD -> {
                if (getCarried().isEmpty()) take(slot, button == 1, shift);
                else if (!shift) deposit(getCarried(), button == 1);
            }
            default -> node.copyFilter(button == 1 ? ItemStack.EMPTY : getCarried());
        }
        inventory.setChanged();
        refresh(false);
        broadcastChanges();
    }

    private boolean fits(ItemStack product) {
        int left = product.getCount();
        for (int i = icons; i < GRID; i++) {
            var slot = getSlot(i);
            var present = slot.getItem();
            if (slot.mayPlace(product) && (present.isEmpty() || ItemStack.isSameItemSameComponents(present, product)))
                left -= Math.max(0, slot.getMaxStackSize(product) - present.getCount());
            if (left <= 0) return true;
        }
        return false;
    }

    private void craftStack(Player player) {
        var output = getSlot(RESULT);
        var sample = output.getItem().copy();
        if (sample.isEmpty()) return;
        int left = sample.getMaxStackSize();
        // Complete recipes only. A changing output or inventory limit ends the batch,
        // even when automatic restocking could supply another craft.
        while (output.hasItem() && output.mayPickup(player)) {
            var product = output.getItem();
            if (product.getCount() > left || !ItemStack.isSameItemSameComponents(sample, product) || !fits(product)) break;
            int count = product.getCount();
            var taken = output.remove(count);
            if (taken.isEmpty()) break;
            var crafted = taken.copy();
            moveItemStackTo(taken, icons, GRID, true);
            output.onTake(player, crafted);
            if (!taken.isEmpty()) player.getInventory().placeItemBackInInventory(taken, net.minecraft.util.Prediction.SERVER_ONLY);
            left -= count;
        }
        refresh(false);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (!active(player) || slot < icons || slot >= slots.size()) return ItemStack.EMPTY;
        if (crafting != null && slot == RESULT) {
            craftStack(player);
            return ItemStack.EMPTY; // We handled the complete batch. Do not repeat it in the vanilla shift loop.
        }
        var source = getSlot(slot);
        var stack = source.getItem();
        if (crafting != null && slot >= GRID) {
            if (stack.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, icons, GRID, true)) return ItemStack.EMPTY;
            if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
            else slotsChanged(crafting.grid);
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) return ItemStack.EMPTY;
        switch (kind) {
            case ARRAY -> {
                for (int i = 0; i < icons; i++) if (node.install(i, stack)) break;
            }
            case DASHBOARD -> deposit(stack, false);
            default -> node.copyFilter(stack);
        }
        source.setChanged();
        refresh(false);
        return ItemStack.EMPTY;
    }
}
