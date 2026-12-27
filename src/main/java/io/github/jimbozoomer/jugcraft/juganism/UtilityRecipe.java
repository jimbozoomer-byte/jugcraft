package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.MapCodec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** In-grid operations preserve the bin or card itself, including custom labels. Never modify the preview inputs. */
final class UtilityRecipe extends CustomRecipe {
    private enum Operation { PACK, UNPACK, CLEAR, BANNER }
    private final Operation operation;
    private final RecipeSerializer<UtilityRecipe> serializer;

    private UtilityRecipe(Operation operation) {
        this.operation = operation;
        serializer = new RecipeSerializer<>(MapCodec.unit(this), StreamCodec.unit(this));
    }

    static void register() {
        register("bin_insert", Operation.PACK);
        register("bin_extract", Operation.UNPACK);
        register("clear_configuration", Operation.CLEAR);
        register("banner_shield", Operation.BANNER);
    }
    private static void register(String name, Operation operation) {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Jugcraft.id(name), new UtilityRecipe(operation).serializer);
    }
    @Override public RecipeSerializer<UtilityRecipe> getSerializer() { return serializer; }

    @Override public boolean matches(CraftingInput input, Level level) {
        return !result(input, null).isEmpty();
    }
    @Override public ItemStack assemble(CraftingInput input) { return result(input, null); }
    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var rest = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        result(input, rest);
        return rest;
    }

    private ItemStack result(CraftingInput input, @org.jspecify.annotations.Nullable NonNullList<ItemStack> rest) {
        if (!JugcraftConfig.isFeatureEnabled("machines")) return ItemStack.EMPTY;
        if (operation == Operation.BANNER) return WorkshopTools.decorate(input);
        if (operation == Operation.CLEAR) {
            if (input.size() != 1) return ItemStack.EMPTY;
            var card = input.getItem(0);
            if (card.getCount() != 1) return ItemStack.EMPTY;
            if (card.is(Juganism.craftingFormula) && card.has(Juganism.formulaData)) {
                var copy = card.copy();
                copy.remove(Juganism.formulaData);
                return copy;
            }
            if (card.getItem() instanceof ConfigurationCard && card.has(Juganism.configData)) {
                var copy = card.copy();
                copy.remove(Juganism.configData);
                return copy;
            }
            return ItemStack.EMPTY;
        }

        int index = -1, ingredients = 0;
        ItemStack goods = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            var stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof BinBlock.Portable) {
                if (index != -1 || stack.getCount() != 1) return ItemStack.EMPTY;
                index = i;
            } else {
                if (operation != Operation.PACK || !BinEntity.accepts(stack)) return ItemStack.EMPTY;
                if (!goods.isEmpty() && !ItemStack.isSameItemSameComponents(goods, stack)) return ItemStack.EMPTY;
                goods = stack;
                ingredients++;
            }
        }
        if (index < 0) return ItemStack.EMPTY;
        var bin = input.getItem(index);
        var stored = bin.get(Juganism.binContents);
        if (operation == Operation.UNPACK) {
            if (stored == null || stored.count() <= 0 || stored.item().isBlank()) return ItemStack.EMPTY;
            var output = stored.item().toStack();
            int count = Math.min(stored.count(), output.getMaxStackSize());
            if (rest != null) {
                var remainder = bin.copy();
                if (count == stored.count() && !stored.locked()) remainder.remove(Juganism.binContents);
                else remainder.set(Juganism.binContents, new BinEntity.Contents(stored.item(), stored.count() - count, stored.locked()));
                rest.set(index, remainder);
            }
            return output.copyWithCount(count);
        }
        if (ingredients == 0) return ItemStack.EMPTY;
        var key = ItemVariant.of(goods);
        if (stored != null && !key.equals(stored.item())) return ItemStack.EMPTY;
        int old = stored == null ? 0 : stored.count();
        int room = ((BinBlock.Portable)bin.getItem()).bin.capacity - old;
        int take = Math.min(room, ingredients);
        if (take <= 0) return ItemStack.EMPTY;
        // Minecraft consumes one item per occupied position. Return any excess when the bin is nearly full.
        if (rest != null && ingredients > take) {
            int used = 0;
            for (int i = 0; i < input.size(); i++) {
                var stack = input.getItem(i);
                if (i != index && !stack.isEmpty() && ++used > take) rest.set(i, stack.copyWithCount(1));
            }
        }
        var packed = bin.copy();
        packed.set(Juganism.binContents, new BinEntity.Contents(key, old + take, stored != null && stored.locked()));
        return packed;
    }
}
