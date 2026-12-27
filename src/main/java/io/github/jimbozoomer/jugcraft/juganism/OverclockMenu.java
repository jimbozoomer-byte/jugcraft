package io.github.jimbozoomer.jugcraft.juganism;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jspecify.annotations.Nullable;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import static io.github.jimbozoomer.jugcraft.juganism.OverclockTarget.Reason;

public final class OverclockMenu extends AbstractContainerMenu {
    public static final int SLOWER = 0, FASTER = 1, SIGNAL = 2, FACE = 3, START = 9, RESET = 10,
            MODE = 11, LINK = 12, PREV = 13, NEXT = 14, REMOVE = 15, BACK = 16, FORWARD = 17;
    public static final int RULE = 0, RADIUS = 1, BOTTOM = 2, TOP = 3;
    private static final int GROUP = 30, ROW = 4, TEXT = 46;
    private static final int[] SPEEDS = {16, 32, 64, 256, 1024};
    private static final Reason[] REASONS = Reason.values();
    public final BlockPos pos;
    public final OverclockBlock.Tier tier;
    private final Player viewer;
    private final @Nullable OverclockEntity unit;
    private final SimpleContainerData fields = new SimpleContainerData(TEXT + 50);
    private int first, selected;

    public record Edit(int menu, int key, String value) implements CustomPacketPayload {
        static final Type<Edit> TYPE = new Type<>(Jugcraft.id("clock_edit"));
        static final StreamCodec<RegistryFriendlyByteBuf, Edit> STREAM = new StreamCodec<>() {
            @Override public Edit decode(RegistryFriendlyByteBuf in) {
                return new Edit(in.readVarInt(), in.readUnsignedByte(), in.readUtf(100));
            }
            @Override public void encode(RegistryFriendlyByteBuf out, Edit msg) {
                out.writeVarInt(msg.menu);
                out.writeByte(msg.key);
                out.writeUtf(msg.value, 100);
            }
        };
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Edit.TYPE, Edit.STREAM);
        ServerPlayNetworking.registerGlobalReceiver(Edit.TYPE, (msg, ctx) -> {
            var player = ctx.player();
            if (player.containerMenu instanceof OverclockMenu menu && menu.containerId == msg.menu
                    && RateGate.allow(player, "clock_settings", 2)
                    && !menu.edit(player, msg.key, msg.value))
                player.sendOverlayMessage(Component.literal("Stop the clock and check the value or filter."));
        });
    }
    OverclockMenu(int id, Inventory inv, BlockPos pos, @Nullable OverclockEntity unit) {
        super(Juganism.clockMenu, id);
        viewer = inv.player;
        this.pos = pos;
        this.unit = unit;
        tier = viewer.level().getBlockState(pos).getBlock() instanceof OverclockBlock b ? b.tier : OverclockBlock.Tier.BASIC;
        var box = unit == null ? new SimpleContainer(1) : unit.equipment;
        addSlot(new Slot(box, 0, 16, 110) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof EnergyItems.Reservoir; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addStandardInventorySlots(inv, 62, 151);
        addDataSlots(fields);
        refresh();
    }

    private int field(int i) { return fields.get(i); }
    public int energy() { return field(0) & 65535 | field(1) << 16; }
    public int speed() { return field(2); }
    public int maximum() { return field(3); }
    public int active() { return field(4); }
    public int cost() { return field(5) * OverclockTarget.PRICE; }
    public Reason reason() { return REASONS[field(6)]; }
    public int signal() { return field(7); }
    public Reason face(int i) { return REASONS[field(8 + i)]; }
    public boolean off(int i) { return (field(14) & 1 << i) != 0; }
    public boolean running() { return field(15) == 1; }
    public int radius() { return field(16); }
    public int low() { return pos.getY() + field(17); }
    public int high() { return pos.getY() + field(18); }
    public boolean blacklist() { return field(19) == 1; }
    public int channel() { return field(20) - 1; }
    public int targets() { return field(21); }
    public int progress() { return field(22); }
    public int rules() { return field(23); }
    public int which() { return field(24); }
    public int start() { return field(25); }
    public int groups() { return field(26); }
    public int count(int i) { return field(GROUP + i * ROW); }
    public int rate(int i) { return field(GROUP + i * ROW + 1); }
    public ItemStack icon(int i) {
        int k = GROUP + i * ROW + 2;
        return new ItemStack(BuiltInRegistries.BLOCK.byId((field(k) & 65535) | field(k + 1) << 16).asItem());
    }
    public String rule() {
        var name = new StringBuilder();
        for (int i = 0; i < field(27); i++)
            name.append((char)((field(TEXT + i / 2) >> (i % 2) * 8) & 127));
        return name.toString();
    }

    private void refresh() {
        if (unit == null) return;
        var zone = unit.zone;
        int stored = (int)unit.energy.getAmount();
        fields.set(0, stored & 65535);
        fields.set(1, stored >> 16);
        fields.set(2, zone != null ? unit.maximum : Math.min(unit.speed, unit.maximum));
        fields.set(3, unit.maximum);
        fields.set(4, unit.active);
        fields.set(5, unit.paid);
        fields.set(6, unit.status.ordinal());
        fields.set(7, unit.redstone);
        for (int i = 0; i < 6; i++) fields.set(8 + i, unit.faces[i].ordinal());
        fields.set(14, unit.mask);
        if (zone == null) return;
        fields.set(15, zone.running ? 1 : 0);
        fields.set(16, zone.radius);
        fields.set(17, zone.low);
        fields.set(18, zone.high);
        fields.set(19, zone.blacklist ? 1 : 0);
        fields.set(20, zone.frequency + 1);
        fields.set(21, zone.count());
        fields.set(22, zone.progress());
        fields.set(23, zone.filters.size());
        selected = Math.clamp(selected, 0, Math.max(0, zone.filters.size() - 1));
        fields.set(24, selected);
        first = Math.clamp(first, 0, Math.max(0, zone.summary.size() - 1) / 4 * 4);
        fields.set(25, first);
        fields.set(26, zone.summary.size());
        String rule = zone.filters.isEmpty() ? "" : zone.filters.get(selected).text();
        fields.set(27, rule.length());
        for (int i = 0; i < rule.length(); i += 2) {
            int next = i + 1 < rule.length() ? rule.charAt(i + 1) : 0;
            fields.set(TEXT + i / 2, rule.charAt(i) | next << 8);
        }
        for (int r = 0; r < 4; r++) {
            int base = GROUP + r * ROW;
            if (first + r >= zone.summary.size()) { fields.set(base, 0); continue; }
            var group = zone.summary.get(first + r);
            int code = BuiltInRegistries.BLOCK.getId(group.block);
            fields.set(base, group.count);
            fields.set(base + 1, group.grown == group.count ? -1 :
                    group.applied * 100 / Math.max(1, group.count * (unit.maximum - 1)));
            fields.set(base + 2, code & 65535);
            fields.set(base + 3, code >> 16);
        }
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && (unit == null || player instanceof ServerPlayer actor
                && Container.stillValidBlockEntity(unit, player) && unit.permits(actor));
    }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }

    boolean edit(ServerPlayer actor, int key, String entry) {
        if (unit == null || !stillValid(actor) || unit.zone == null || unit.zone.running) return false;
        var z = unit.zone;
        entry = entry.strip().toLowerCase(Locale.ROOT);
        if (key == RULE) {
            var filter = OverclockZone.Filter.parse(entry);
            if (filter == null || z.filters.size() >= 64 || z.filters.contains(filter)) return false;
            selected = z.filters.size();
            z.filters.add(filter);
        } else {
            int n;
            try { n = Integer.parseInt(entry); } catch (NumberFormatException e) { return false; }
            if (key == RADIUS) {
                if (n < 1 || n > 18) return false;
                if (z.high == z.radius) z.high = n;
                if (z.low == -z.radius) z.low = -n;
                z.radius = n;
                z.low = Math.clamp(z.low, -n, n);
                z.high = Math.clamp(z.high, z.low, n);
            } else {
                if (n < pos.getY() - z.radius || n > pos.getY() + z.radius) return false;
                int y = n - pos.getY();
                if (key == BOTTOM && y <= z.high) z.low = y;
                else if (key == TOP && y >= z.low) z.high = y;
                else return false;
            }
        }
        z.clear();
        unit.changed();
        broadcastChanges();
        return true;
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (unit == null || !stillValid(player)) return false;
        var z = unit.zone;
        if (id == SIGNAL) unit.redstone = (unit.redstone + 1) % 3;
        else if (z == null) {
            if (id >= FACE && id < FACE + 6) {
                int i = id - FACE;
                if (!off(i) && unit.faces[i] == Reason.SKIP) return false;
                unit.mask ^= 1 << i;
            } else if (id == FASTER || id == SLOWER) {
                int target = Math.min(unit.maximum, unit.speed);
                for (int i = 0; i < SPEEDS.length; i++) if (target == SPEEDS[i]) {
                    int k = i + (id == FASTER ? 1 : -1);
                    if (k < 0 || k >= SPEEDS.length || SPEEDS[k] > unit.maximum) return false;
                    unit.speed = SPEEDS[k];
                    break;
                }
            } else return false;
        } else {
            if (id == START) {
                if (!z.running && !z.blacklist && z.filters.isEmpty()) return false;
                z.running = !z.running;
            } else if (id == RESET) z.clear();
            else if (id == BACK || id == FORWARD) first += id == BACK ? -4 : 4;
            else if (id == PREV || id == NEXT) selected += id == PREV ? -1 : 1;
            else if (z.running) return false;
            else if (id == MODE) { z.blacklist = !z.blacklist; z.clear(); }
            else if (id == LINK) z.frequency = z.frequency == 15 ? -1 : z.frequency + 1;
            else if (id == REMOVE && selected >= 0 && selected < z.filters.size()) {
                z.filters.remove(selected);
                z.clear();
            } else return false;
        }
        unit.changed();
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (unit == null || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!getSlot(0).mayPlace(stack) || !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
