package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A separate pair of slots keeps Robit's pickup and shift-click cargo out of the furnace. */
final class RobitSmelter extends SimpleContainer {
    static final int INTERVAL = 5, TICKS = 200;
    private int ticks;
    private String job = "";

    RobitSmelter() {
        super(2);
    }

    @Override public void setChanged() {
        super.setChanged();
        if (getItem(0).isEmpty()) reset();
    }

    static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.getComponentsPatch().isEmpty()
                && !stack.is(Juganism.robit) && PersonalStorageMenu.accepts(stack);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && accepts(stack);
    }

    int progress() { return ticks; }

    private void reset() {
        ticks = 0;
        job = "";
    }

    /** Called only on the five-tick owner update. Return the exact JE to debit. */
    int step(ServerLevel level, long energy) {
        ItemStack input = getItem(0);
        if (input.isEmpty()) return 0;
        if (!accepts(input)) {
            reset();
            return 0;
        }
        var probe = new SingleRecipeInput(input.copyWithCount(1));
        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, probe, level).orElse(null);
        if (recipe == null) {
            reset();
            return 0;
        }
        // A tag recipe can accept different materials. Credit only work done on this input.
        String next = recipe.id().identifier() + "/" + BuiltInRegistries.ITEM.getKey(input.getItem());
        if (!job.equals(next)) {
            ticks = 0;
            job = next;
        }
        int fee = INTERVAL * Juganism.Station.SMELTER.usage();
        if (energy < fee) return 0;
        ItemStack result = recipe.value().assemble(probe);
        ItemStack stored = getItem(1);
        if (result.isEmpty() || !PersonalStorageMenu.accepts(result)
                || !stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, result)
                || result.getCount() > Math.min(result.getMaxStackSize(), getMaxStackSize()) - stored.getCount()) return 0;
        ticks += INTERVAL;
        if (ticks >= TICKS) {
            reset();
            removeItem(0, 1);
            setItem(1, result.copyWithCount(stored.getCount() + result.getCount()));
        }
        return fee;
    }

    void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output, getItems());
        if (ticks > 0) {
            output.putString("recipe", job);
            output.putInt("ticks", ticks);
        }
    }

    void load(ValueInput input) {
        clearContent();
        ContainerHelper.loadAllItems(input, getItems());
        job = input.getStringOr("recipe", "");
        ticks = input.getIntOr("ticks", 0);
        if (getItem(0).isEmpty() || ticks < 0 || ticks >= TICKS || ticks % INTERVAL != 0) reset();
    }
}
