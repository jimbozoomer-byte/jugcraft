package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.crafting.CraftingChoices;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Three scratch grids per viewer. Only the active one has slots on the wire.
 * The other two hold real ingredients, never a cached output or a drive reservation. */
final class QioCrafting {
    private final QioMenu menu;
    final TransientCraftingContainer grid;
    final ResultContainer result = new ResultContainer();
    private final SimpleContainer[] saved = new SimpleContainer[3];
    private boolean editing;

    QioCrafting(QioMenu menu, Player player, Consumer<Slot> add) {
        this.menu = menu;
        grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < saved.length; i++) saved[i] = new SimpleContainer(9);
        for (int i = 0; i < 9; i++) add.accept(new Slot(grid, i, 255 + i % 3 * 18, 48 + i / 3 * 18));
        add.accept(new ResultSlot(player, grid, result, 0, 273, 119) {
            @Override public boolean mayPickup(Player actor) {
                return menu.stillValid(actor) && super.mayPickup(actor);
            }

            @Override public void onTake(Player actor, ItemStack output) {
                if (!(actor instanceof ServerPlayer server)) {
                    super.onTake(actor, output);
                    return;
                }
                // Let the selected recipe consume its inputs and produce remainders first.
                // In particular, never replace a returned empty bucket with a fresh full one.
                ItemVariant[] missing = null;
                if (menu.refill()) {
                    missing = new ItemVariant[9];
                    for (int i = 0; i < 9; i++) {
                        var stack = grid.getItem(i);
                        if (stack.getCount() == 1) missing[i] = ItemVariant.of(stack);
                    }
                }
                editing = true;
                try {
                    super.onTake(server, output);
                    if (missing != null && menu.stillValid(server)) refillEmptyCells(missing);
                } finally {
                    editing = false;
                }
                update(server);
            }
        });
    }

    private void refillEmptyCells(ItemVariant[] wanted) {
        var view = menu.stock();
        for (int i = 0; i < 9; i++) {
            var item = wanted[i];
            if (item != null && grid.getItem(i).isEmpty() && view.extract(item, 1) == 1)
                grid.setItem(i, item.toStack());
        }
    }

    void update(ServerPlayer server) {
        if (!editing) CraftingChoices.update(menu, server, grid, result, null);
    }

    void select(ServerPlayer server, int from, int to) {
        if (from == to) return;
        editing = true;
        try {
            for (int i = 0; i < 9; i++) {
                saved[from].setItem(i, grid.removeItemNoUpdate(i));
                grid.setItem(i, saved[to].removeItemNoUpdate(i));
            }
        } finally {
            editing = false;
        }
        update(server);
    }

    void store(ServerPlayer server) {
        var view = menu.stock();
        for (int i = 0; i < 9; i++) {
            var stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            int amount = (int)view.insert(ItemVariant.of(stack), stack.getCount());
            stack.shrink(amount);
        }
        update(server);
    }

    void fill(ServerPlayer player, ItemStack[] items, RecipeHolder<CraftingRecipe> recipe) {
        editing = true;
        try {
            for (int i = 0; i < items.length; i++) grid.setItem(i, items[i]);
        } finally {
            editing = false;
        }
        CraftingChoices.update(menu, player, grid, result, recipe);
    }

    void close(Consumer<net.minecraft.world.Container> giveBack) {
        editing = true;
        result.clearContent();
        giveBack.accept(grid);
        for (var other : saved) giveBack.accept(other);
    }
}
