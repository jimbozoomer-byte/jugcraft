package io.github.jimbozoomer.jugcraft.juganism;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jspecify.annotations.Nullable;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import static io.github.jimbozoomer.jugcraft.juganism.CrafterEntity.*;

/** The client can request only a registered recipe, never supply ingredients or a result stack. */
public final class CrafterMenu extends AbstractContainerMenu {
    public static final int PREVIEW = 0, CRAFT = 1, CANCEL = 2, CLEAR = 3;
    public static final int MAX_AMOUNT = CrafterPlanner.MAX_AMOUNT, MAX_QUEUE = LIMIT;
    private final SimpleContainerData fields = new SimpleContainerData(14);
    private final @Nullable CrafterEntity unit;
    private final Player viewer;
    private CrafterCatalog index;
    private boolean sentCatalog;
    private CrafterPlanner preview;
    private Item target = Items.AIR;
    private int requested, estimate, previewState;
    private List<Need> deficits = List.of();
    private List<CrafterPlanner.Shortage> lastMissing = List.of();
    private List<Need> missing = List.of();
    private List<Row> rows = List.of();
    private boolean dirty = true;

    public record Request(int menu, int action, int value, int amount) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(Jugcraft.id("autocraft"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> STREAM = new StreamCodec<>() {
            @Override public Request decode(RegistryFriendlyByteBuf in) {
                return new Request(in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt());
            }

            @Override public void encode(RegistryFriendlyByteBuf out, Request p) {
                out.writeVarInt(p.menu);
                out.writeVarInt(p.action);
                out.writeVarInt(p.value);
                out.writeVarInt(p.amount);
            }
        };

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Row(int id, Item item, int count, Status status) {}
    public record Need(Item item, int amount, Item parent) {}
    public record Update(int menu, int[] catalog, List<Row> orders, List<Need> missing,
                         int target, int requested, int previewState, int ticks, List<Need> deficits)
            implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(Jugcraft.id("autocraft_update"));
        static final StreamCodec<RegistryFriendlyByteBuf, Update> STREAM = new StreamCodec<>() {
            @Override public Update decode(RegistryFriendlyByteBuf in) {
                int menu = in.readVarInt();
                int[] catalog = in.readVarIntArray(100_000);
                int count = length(in, LIMIT);
                List<Row> queue = new ArrayList<>(count);
                for (int i = 0; i < count; i++)
                    queue.add(new Row(in.readVarInt(), Item.byId(in.readVarInt()), in.readVarInt(), in.readEnum(Status.class)));
                return new Update(menu, catalog, queue, readNeeds(in), in.readVarInt(), in.readVarInt(),
                        in.readVarInt(), in.readVarInt(), readNeeds(in));
            }

            @Override public void encode(RegistryFriendlyByteBuf out, Update p) {
                out.writeVarInt(p.menu);
                out.writeVarIntArray(p.catalog);
                out.writeVarInt(p.orders.size());
                for (var r : p.orders) {
                    out.writeVarInt(r.id);
                    out.writeVarInt(Item.getId(r.item));
                    out.writeVarInt(r.count);
                    out.writeEnum(r.status);
                }
                writeNeeds(out, p.missing);
                out.writeVarInt(p.target);
                out.writeVarInt(p.requested);
                out.writeVarInt(p.previewState);
                out.writeVarInt(p.ticks);
                writeNeeds(out, p.deficits);
            }

            private List<Need> readNeeds(RegistryFriendlyByteBuf in) {
                int count = length(in, CrafterPlanner.MAX_TYPES);
                List<Need> needs = new ArrayList<>(count);
                for (int i = 0; i < count; i++)
                    needs.add(new Need(Item.byId(in.readVarInt()), in.readVarInt(), Item.byId(in.readVarInt())));
                return needs;
            }

            private int length(RegistryFriendlyByteBuf in, int max) {
                int count = in.readVarInt();
                if (count < 0 || count > max) throw new IllegalArgumentException("Invalid QIO list size");
                return count;
            }

            private void writeNeeds(RegistryFriendlyByteBuf out, List<Need> list) {
                out.writeVarInt(list.size());
                for (var n : list) {
                    out.writeVarInt(Item.getId(n.item));
                    out.writeVarInt(n.amount);
                    out.writeVarInt(Item.getId(n.parent));
                }
            }
        };
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Update.TYPE, Update.STREAM);
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (packet, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof CrafterMenu menu && menu.containerId == packet.menu()
                    && menu.stillValid(player) && RateGate.allow(player, packet.action == PREVIEW
                    ? "crafter_preview" : "crafter_action", packet.action == PREVIEW ? 3 : 1))
                menu.handle(player, packet);
        });
    }

    CrafterMenu(int id, Inventory inv, BlockPos pos, @Nullable CrafterEntity unit) {
        super(Juganism.crafterMenu, id);
        this.unit = unit;
        viewer = inv.player;
        var equipment = unit == null ? new SimpleContainer(2) : unit.equipment;
        addSlot(new Slot(equipment, 0, 22, 163) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof EnergyItems.Reservoir; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(equipment, 1, 254, 163) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Juganism.energyUpgrade); }
            @Override public int getMaxStackSize() { return 8; }
        });
        addStandardInventorySlots(inv, 65, 145);
        addDataSlots(fields);
        meters();
    }

    private Update snapshot;
    private int[] catalog = new int[0];

    public void receive(Update update) {
        if (containerId != update.menu || unit != null) return;
        if (update.catalog.length > 0) catalog = update.catalog;
        snapshot = update;
    }

    public int[] catalog() { return catalog; }
    public Update details() { return snapshot; }
    public int frequency() { return fields.get(0); }
    public int cost() { return fields.get(1); }
    public int energy() { return number(2); }
    public int capacity() { return number(4); }
    public int paid() { return number(6); }
    public int total() { return number(8); }
    public Item current() { return Item.byId(number(10)); }
    public int crafts() { return number(12); }
    private int number(int offset) { return fields.get(offset) & 65535 | fields.get(offset + 1) << 16; }
    private void number(int offset, int value) {
        fields.set(offset, value & 65535);
        fields.set(offset + 1, value >>> 16);
    }

    private void meters() {
        if (unit == null) return;
        var active = unit.active();
        var work = unit.work;
        fields.set(0, unit.frequency);
        fields.set(1, unit.cost());
        number(2, (int)unit.energy.getAmount());
        number(4, unit.capacity());
        number(6, active != null ? active.paid() : 0);
        number(8, work == null ? 0 : work.ticks());
        number(10, work == null || active == null ? 0 : Item.getId(work.current(active.paid())));
        number(12, work == null ? 0 : work.crafts());
    }

    public static final int NONE = 0, CALCULATING = 1, POSSIBLE = 2, SHORT = 3, OFFLINE = 4,
            TOO_COMPLEX = 5, NO_SPACE = 6, STALE = 7;

    void handle(ServerPlayer player, Request p) {
        if (unit == null || !stillValid(player) || p.menu != containerId) return;
        if (p.action == CANCEL) unit.cancel(player, p.value);
        else if (p.action == CLEAR) unit.clear(player);
        else if (p.action == CRAFT || p.action == PREVIEW) {
            if (p.value <= 0 || p.value >= BuiltInRegistries.ITEM.size() || p.amount < 1 || p.amount > MAX_AMOUNT)
                return;
            var item = Item.byId(p.value);
            if (p.action == CRAFT) {
                if (unit.enqueue(player, item, p.amount)) clearPreview();
            } else {
                var world = player.level();
                var book = CrafterCatalog.get(world);
                if (!book.ready() || unit.frequency < 0 || book.recipes(item).isEmpty()) return;
                clearPreview();
                if (index != book) sentCatalog = false;
                index = book;
                target = item;
                requested = p.amount;
                var view = open(world);
                if (view.size() == 0) previewState = OFFLINE;
                else {
                    preview = new CrafterPlanner(book, view, item, requested);
                    previewState = CALCULATING;
                }
            }
        }
    }

    private QioStorage.View open(ServerLevel world) {
        return QioStorage.get(world).open(new QioStorage.Channel(viewer.getUUID(), unit.frequency));
    }

    private void clearPreview() {
        dirty = true;
        target = Items.AIR;
        requested = estimate = previewState = 0;
        preview = null;
        deficits = List.of();
    }

    private static List<Need> needs(List<CrafterPlanner.Shortage> shortages) {
        return shortages.stream().limit(CrafterPlanner.MAX_TYPES)
                .map(s -> new Need(s.item(), s.count(), s.forItem())).toList();
    }

    private void check(ServerLevel world) {
        if (preview == null) return;
        preview.advance(world, index.allowance(world));
        if (preview.state() == CrafterPlanner.State.SEARCHING) return;
        deficits = needs(preview.missing());
        var plan = preview.plan();
        if (plan != null) {
            estimate = plan.ticks();
            previewState = switch (open(world).exchange(plan.consume(), plan.produce(), false)) {
                case OK -> POSSIBLE;
                case FULL -> NO_SPACE;
                case OFFLINE -> OFFLINE;
                default -> STALE;
            };
        } else previewState = deficits.isEmpty() ? TOO_COMPLEX : SHORT;
        preview = null;
        dirty = true;
    }

    private boolean queueChanged() {
        if (unit.queue.size() != rows.size()) return true;
        for (int i = 0; i < rows.size(); i++) {
            Order order = unit.queue.get(i);
            if (order.id() != rows.get(i).id() || order.status() != rows.get(i).status()) return true;
        }
        return false;
    }

    @Override public void broadcastChanges() {
        meters();
        super.broadcastChanges();
        if (unit == null || !(viewer instanceof ServerPlayer player) || !stillValid(viewer)) return;
        ServerLevel world = player.level();
        var book = CrafterCatalog.get(world);
        if (book != index) {
            index = book;
            sentCatalog = false;
            clearPreview();
        }
        check(world);
        if (queueChanged()) {
            rows = unit.queue.stream().map(q -> new Row(q.id(), q.item(), q.count(), q.status())).toList();
            dirty = true;
        }
        if (lastMissing != unit.missing) {
            lastMissing = unit.missing;
            missing = needs(lastMissing);
            dirty = true;
        }
        boolean send = !sentCatalog && index.ready();
        if (!dirty && !send) return;
        int[] ids = send ? index.items().stream().mapToInt(Item::getId).toArray() : new int[0];
        ServerPlayNetworking.send(player, new Update(containerId, ids, rows, missing, Item.getId(target),
                requested, previewState, estimate, deficits));
        dirty = false;
        sentCatalog |= send;
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && (unit == null || player instanceof ServerPlayer actor
                && Container.stillValidBlockEntity(unit, player) && unit.permits(actor));
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (unit == null || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (getSlot(0).mayPlace(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!getSlot(1).mayPlace(stack) || !moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
