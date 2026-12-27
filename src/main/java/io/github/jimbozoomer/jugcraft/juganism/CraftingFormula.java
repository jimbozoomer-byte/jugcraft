package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import org.jspecify.annotations.Nullable;

/** A portable template. Outputs and container returns always come from the current server recipe. */
public record CraftingFormula(List<Identifier> grid, Identifier recipe) {
    private static final Identifier AIR = Identifier.withDefaultNamespace("air");
    static final Codec<CraftingFormula> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.listOf(9, 9).fieldOf("grid").forGetter(CraftingFormula::grid),
            Identifier.CODEC.fieldOf("recipe").forGetter(CraftingFormula::recipe)).apply(i, CraftingFormula::new));

    public CraftingFormula {
        grid = List.copyOf(grid);
        if (grid.size() != 9) throw new IllegalArgumentException("Expected nine formula slots");
    }

    public ItemStack sample(int slot) {
        Identifier id = grid.get(slot);
        return AIR.equals(id) ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(id)
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    static @Nullable CraftingFormula record(ServerLevel level, List<ItemStack> items) {
        if (items.stream().anyMatch(stack -> !stack.isEmpty() && !stack.getComponentsPatch().isEmpty())) return null;
        var input = CraftingInput.of(3, 3, items);
        if (input.isEmpty()) return null;
        var match = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
        if (match == null || match.value().assemble(input).isEmpty()) return null;
        return new CraftingFormula(items.stream().map(s -> s.isEmpty() ? AIR :
                BuiltInRegistries.ITEM.getKey(s.getItem())).toList(), match.id().identifier());
    }

    record Job(List<ItemStack> inputs, CraftingRecipe recipe) {}

    @Nullable Job resolve(ServerLevel level) {
        var items = new java.util.ArrayList<ItemStack>(9);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = sample(i);
            if (stack.isEmpty() && !AIR.equals(grid.get(i))) return null;
            items.add(stack);
        }
        var input = CraftingInput.of(3, 3, items);
        if (input.isEmpty()) return null;
        var holder = level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, recipe)).orElse(null);
        return holder != null && holder.value() instanceof CraftingRecipe r && r.matches(input, level)
                ? new Job(items, r) : null;
    }

    static final class Card extends Item {
        Card(Properties properties) { super(properties.stacksTo(1)); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              Consumer<Component> tooltip, TooltipFlag flag) {
            var saved = stack.get(Juganism.formulaData);
            tooltip.accept(Component.literal(saved == null ? "Record a recipe in a Formulaic Assemblicator."
                    : "Recorded recipe  " + saved.recipe()));
        }
    }
}
