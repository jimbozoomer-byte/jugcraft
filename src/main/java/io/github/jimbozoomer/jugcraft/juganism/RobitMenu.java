package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The cargo and paint views have separate command sets. The server owns the robot and unlocks. */
public final class RobitMenu extends AbstractContainerMenu {
    public static final int FOLLOW = 0, COLLECT = 1, HOME = 2, CRAFT = 3, REPAIR = 4;
    public static final int PAINT = 5, BACK = 6, SELECT = 16;
    public static final int INPUT = RobitEntity.SIZE, OUTPUT = INPUT + 1, PLAYER = OUTPUT + 1;
    public static final int SMELT_TICKS = RobitSmelter.TICKS;
    private final @Nullable RobitEntity bot;
    private final SimpleContainerData data = new SimpleContainerData(9);
    private final boolean paint;
    private final Player viewer;

    RobitMenu(int id, Inventory inventory, @Nullable RobitEntity bot, boolean paint) {
        super(RobitEntity.MENU, id);
        this.bot = bot;
        viewer = inventory.player;
        this.paint = paint;
        addDataSlots(data);
        if (paint && viewer instanceof ServerPlayer player) data.set(8, RobitSkin.ALLAY.unlocked(player) ? 1 : 0);
        refresh();
        if (paint) return;
        var box = bot == null ? new SimpleContainer(RobitEntity.SIZE) : bot.storage;
        for (int i = 0; i < RobitEntity.SIZE; i++) {
            addSlot(new Slot(box, i, 10 + i % 9 * 18, 51 + i / 9 * 18) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return PersonalStorageMenu.accepts(stack) && !stack.is(Juganism.robit);
                }
            });
        }
        var furnace = bot == null ? new RobitSmelter() : bot.smelter;
        addSlot(new Slot(furnace, 0, 182, 130) {
            @Override public boolean mayPlace(ItemStack stack) { return RobitSmelter.accepts(stack); }
        });
        addSlot(new Slot(furnace, 1, 224, 130) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(inventory, 10, 119);
    }

    private void refresh() {
        if (bot == null) return;
        for (int i = 0; i < 4; i++) data.set(i, (int)(bot.energy() >>> (16 * i)) & 65535);
        data.set(4, (bot.following() ? 1 : 0) | (bot.collecting() ? 2 : 0));
        data.set(5, bot.docked() ? 1 : 0);
        data.set(6, bot.smelter.progress());
        data.set(7, bot.skin().ordinal());
    }

    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    public boolean painting() { return paint; }
    public RobitSkin skin() { return RobitSkin.byId(data.get(7)); }
    public boolean unlocked(RobitSkin skin) { return skin != RobitSkin.ALLAY || data.get(8) != 0; }
    public boolean following() { return (data.get(4) & 1) != 0; }
    public boolean collecting() { return (data.get(4) & 2) != 0; }
    public boolean docked() { return data.get(5) != 0; }
    public int progress() { return data.get(6); }
    public long energy() {
        long result = 0;
        for (int i = 0; i < 4; i++) result |= ((long)data.get(i) & 65535) << (i * 16);
        return result;
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && (bot == null ? player.level().isClientSide() : bot.allows(player));
    }
    @Override public boolean clickMenuButton(Player who, int id) {
        if (!(who instanceof ServerPlayer player) || bot == null || !stillValid(player)) return false;
        if (paint) {
            if (id == BACK) {
                player.openMenu(bot);
                return true;
            }
            if (id < SELECT || id >= SELECT + RobitSkin.STYLES.size()) return false;
            boolean changed = bot.paint(player, RobitSkin.byId(id - SELECT));
            refresh();
            return changed;
        }
        if (id == PAINT) {
            bot.openPaint(player);
            return true;
        }
        boolean acted = bot.action(player, id);
        refresh();
        return acted;
    }
    @Override public ItemStack quickMoveStack(Player who, int index) {
        if (!stillValid(who) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        ItemStack input = slot.getItem();
        if (input.isEmpty()) return ItemStack.EMPTY;
        var copy = input.copy();
        if (index < PLAYER) {
            if (!moveItemStackTo(input, PLAYER, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!getSlot(0).mayPlace(input) || !moveItemStackTo(input, 0, RobitEntity.SIZE, false)) return ItemStack.EMPTY;
        if (input.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(who, input);
        return copy;
    }
}
