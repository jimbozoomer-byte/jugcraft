package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import static io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderEntity.*;

public final class BlueprintBuilderMenu extends MachineInventoryMenu {
    public static final int START = 0, PAUSE = 1, SOURCE = 2, RATE = 3;
    private final DataSlot[] fields = new DataSlot[26];
    private final @Nullable BlueprintBuilderEntity builder;

    BlueprintBuilderMenu(int sync, Inventory player, @Nullable BlueprintBuilderEntity builder) {
        super(Juganism.blueprintBuilderMenu, sync, player, builder != null ? builder : new SimpleContainer(SLOTS));
        this.builder = builder;
        for (int n = 0; n < SLOTS; n++) {
            int x = n >= BATTERY ? 12 : 36 + n % 9 * 18;
            int y = switch (n) {
                case BATTERY -> 101;
                case SPEED_SLOT -> 146;
                case ENERGY_SLOT -> 182;
                default -> 92 + n / 9 * 18;
            };
            int index = n;
            addSlot(new Slot(container, index, x, y) {
                @Override public boolean mayPlace(ItemStack stack) { return accepts(index, stack); }
                @Override public int getMaxStackSize() { return index > BATTERY ? 8 : super.getMaxStackSize(); }
            });
        }
        addStandardInventorySlots(player, 36, 146);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(builder == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() {
                    BlockPos pos = builder.next();
                    int value = switch (field / 2) {
                        case 0 -> (int) builder.energy.getAmount();
                        case 1 -> builder.status().ordinal();
                        case 2 -> builder.progress();
                        case 3 -> builder.total();
                        case 4 -> BuiltInRegistries.ITEM.getId(builder.requested().getItem());
                        case 5 -> builder.requested().getCount();
                        case 6 -> pos == null ? 0 : pos.getX();
                        case 7 -> pos == null ? 0 : pos.getY();
                        case 8 -> pos == null ? 0 : pos.getZ();
                        case 9 -> builder.source();
                        case 10 -> builder.speed();
                        case 11 -> builder.cost();
                        default -> builder.batch();
                    };
                    return (value >>> (16 * (field & 1))) & 65535;
                }
                @Override public void set(int value) {}
            });
        }
    }

    private int read(int pair) { return (fields[2 * pair].get() & 65535) | (fields[2 * pair + 1].get() << 16); }
    public int source() { return read(9); }
    public int speed() { return read(10); }
    public int cost() { return read(11); }
    public int batch() { return read(12); }
    public int energy() { return read(0); }
    public Status status() { return Status.values()[Math.clamp(read(1), 0, Status.values().length - 1)]; }
    public int progress() { return read(2); }
    public int total() { return read(3); }
    public ItemStack requested() {
        var item = BuiltInRegistries.ITEM.byId(read(4));
        return item == null || read(5) == 0 ? ItemStack.EMPTY : new ItemStack(item, read(5));
    }
    public BlockPos target() { return new BlockPos(read(6), read(7), read(8)); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (builder == null || !(player instanceof ServerPlayer actor) || !stillValid(actor)) return false;
        if (id == SOURCE) return builder.cycleSource();
        if (id == RATE) {
            builder.cycleSpeed();
            return true;
        }
        return (id == START || id == PAUSE) && builder.control(actor, id == START);
    }

    @Override protected ItemStack transfer(Player player, int index) {
        Slot source = getSlot(index);
        if (!source.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = source.getItem(), original = stack.copy();
        boolean moved;
        if (index < SLOTS) moved = moveItemStackTo(stack, SLOTS, slots.size(), true);
        else if (accepts(BATTERY, stack)) moved = moveItemStackTo(stack, BATTERY, BATTERY + 1, false);
        else if (accepts(SPEED_SLOT, stack)) moved = moveItemStackTo(stack, SPEED_SLOT, SPEED_SLOT + 1, false);
        else if (accepts(ENERGY_SLOT, stack)) moved = moveItemStackTo(stack, ENERGY_SLOT, ENERGY_SLOT + 1, false);
        else if (accepts(0, stack)) moved = moveItemStackTo(stack, 0, MATERIALS, false);
        else if (index < SLOTS + 27) moved = moveItemStackTo(stack, SLOTS + 27, SLOTS + 36, false);
        else moved = moveItemStackTo(stack, SLOTS, SLOTS + 27, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }
}
