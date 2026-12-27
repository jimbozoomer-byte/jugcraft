package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

public final class EvaporationMenu extends AbstractContainerMenu {
    private final @Nullable EvaporationEntity tower;
    private final DataSlot[] fields = new DataSlot[10];
    private static final EvaporationEntity.State[] STATES = EvaporationEntity.State.values();

    EvaporationMenu(int sync, Inventory player) { this(sync, player, null); }

    EvaporationMenu(int sync, Inventory player, @Nullable EvaporationEntity tower) {
        super(Juganism.evaporationMenu, sync);
        this.tower = tower;
        addStandardInventorySlots(player, 29, 146);
        for (int i = 0; i < fields.length; i++) {
            int field = i;
            fields[i] = addDataSlot(tower == null ? DataSlot.standalone() : new DataSlot() {
                @Override public int get() { return read(tower, field); }
                @Override public void set(int value) {}
            });
        }
    }

    private static int read(EvaporationEntity tower, int field) {
        int mb = (int)(tower.feedAmount() / EvaporationEntity.MB);
        return switch (field) {
            case 0 -> mb & 65535;
            case 1 -> mb >>> 16;
            case 2 -> (int)(tower.outputAmount() / EvaporationEntity.MB);
            case 3 -> BuiltInRegistries.FLUID.getId(tower.feed.variant.getFluid());
            case 4 -> BuiltInRegistries.FLUID.getId(tower.product.variant.getFluid());
            case 5 -> tower.height();
            case 6 -> (int)Math.round(tower.temperature() * 10);
            case 7 -> tower.activePanels();
            case 8 -> tower.status().ordinal();
            default -> tower.hundredths() / 10;
        };
    }

    public int amount(int index) {
        return index == 0 ? (fields[0].get() & 65535) | (fields[1].get() << 16) : fields[2].get();
    }
    public Fluid fluid(int index) {
        var fluid = BuiltInRegistries.FLUID.byId(fields[3 + index].get() & 65535);
        return fluid == null ? Fluids.EMPTY : fluid;
    }
    public int height() { return fields[5].get(); }
    public int capacity(int index) { return index == 0 ? Math.max(1, height() * 256_000) : 10_000; }
    public int tenthsKelvin() { return fields[6].get(); }
    public int panels() { return fields[7].get(); }
    public EvaporationEntity.State status() { return STATES[Math.clamp(fields[8].get(), 0, STATES.length - 1)]; }
    public int rate() { return fields[9].get(); }

    @Override public boolean stillValid(Player player) {
        return tower == null || Container.stillValidBlockEntity(tower, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        var target = getSlot(slot);
        if (!target.hasItem()) return ItemStack.EMPTY;
        var stack = target.getItem();
        var original = stack.copy();
        if (!moveItemStackTo(stack, slot < 27 ? 27 : 0, slot < 27 ? 36 : 27, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) target.setByPlayer(ItemStack.EMPTY);
        else target.setChanged();
        return original;
    }
}
