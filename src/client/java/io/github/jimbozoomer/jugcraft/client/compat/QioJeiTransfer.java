package io.github.jimbozoomer.jugcraft.client.compat;

import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.QioBlock;
import io.github.jimbozoomer.jugcraft.juganism.QioMenu;
import io.github.jimbozoomer.jugcraft.juganism.QioTransfer;
import java.util.Optional;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferContext;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jspecify.annotations.Nullable;

/** JEI sees one page of stock. Ask the server to fill the active grid by recipe ID. */
record QioJeiTransfer(IRecipeTransferHandlerHelper errors)
        implements IRecipeTransferHandler<QioMenu, RecipeHolder<CraftingRecipe>> {
    @Override public Class<QioMenu> getContainerClass() { return QioMenu.class; }
    @Override public Optional<MenuType<QioMenu>> getMenuType() { return Optional.of(Juganism.qioMenu); }
    @Override public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() { return RecipeTypes.CRAFTING; }

    @Override public @Nullable IRecipeTransferError transferRecipe(
            IRecipeTransferContext<RecipeHolder<CraftingRecipe>, QioMenu> context, boolean doTransfer) {
        return transfer(context.getContainer(), context.getRecipe(), context.getPlayer(), context.isMaxTransfer(), doTransfer);
    }

    // JEI 31.8 still requires this abstract method in addition to the context API.
    @SuppressWarnings("removal")
    @Override public @Nullable IRecipeTransferError transferRecipe(QioMenu menu, RecipeHolder<CraftingRecipe> holder,
            IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        return transfer(menu, holder, player, maxTransfer, doTransfer);
    }

    private @Nullable IRecipeTransferError transfer(QioMenu menu, RecipeHolder<CraftingRecipe> holder,
            Player player, boolean maxTransfer, boolean doTransfer) {
        if (menu.kind != QioBlock.Kind.DASHBOARD) return errors.createInternalError();
        if (!player.isAlive() || player.isSpectator() || !menu.stillValid(player) || (doTransfer && player.containerMenu != menu))
            return error("Open your QIO dashboard to fill a crafting grid.");
        if (!menu.getCarried().isEmpty()) return error("Put down the item on your cursor first.");
        if (!fits(holder.value())) return error("Place the ingredients for this recipe by hand.");
        if (!ClientPlayNetworking.canSend(QioTransfer.Request.TYPE))
            return error("This server does not support QIO recipe transfer.");
        if (!doTransfer) return new Hint(menu.tab() + 1, menu.frequency() + 1);
        // A click requests a transfer. Only the server knows whether the ingredients are available.
        ClientPlayNetworking.send(new QioTransfer.Request(menu.containerId, menu.tab(),
                menu.frequency(), holder.id().identifier(), maxTransfer));
        return null;
    }

    private static boolean fits(CraftingRecipe recipe) {
        if (recipe.isSpecial() || !(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)) return false;
        var placement = recipe.placementInfo();
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        int cells = placement.slotsToIngredientIndex().size();
        return !placement.isImpossibleToPlace() && width >= 1 && width <= 3 && cells > 0 && cells <= width * 3;
    }

    // JEI uses COSMETIC for extra tooltip text on enabled transfer buttons.
    private record Hint(int grid, int frequency) implements IRecipeTransferError {
        @Override public Type getType() { return Type.COSMETIC; }
        @Override public int getButtonHighlightColor() { return 0; }
        @Override public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.add(Component.literal("Fill QIO grid " + grid + " from F" + frequency + " and your inventory"));
            tooltip.add(Component.literal("Shift-click to fill as many sets as fit.").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Named and modified items are skipped.").withStyle(ChatFormatting.GRAY));
        }
    }

    private IRecipeTransferError error(String message) {
        return errors.createUserErrorWithTooltip(Component.literal(message));
    }
}
