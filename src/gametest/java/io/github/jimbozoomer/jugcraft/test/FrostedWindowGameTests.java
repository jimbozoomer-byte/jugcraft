package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FrostedWindowGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    private static ItemStack craft(GameTestHelper h, int width, int height, List<ItemStack> ingredients) {
        var input = CraftingInput.of(width, height, ingredients);
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    @GameTest public void craftFrostedBlocksAndSixteenMatchingPanes(GameTestHelper h) {
        for (String family : List.of("rime_glass", "rime_oak_window", "rime_abbey_glass")) {
            var glass = new ItemStack(family.equals("rime_abbey_glass") ? block("abbey_glass") : Blocks.GLASS);
            var ingredients = family.equals("rime_oak_window")
                    ? List.of(glass, new ItemStack(Items.OAK_TRAPDOOR), new ItemStack(Items.SNOWBALL))
                    : List.of(glass, new ItemStack(Items.SNOWBALL));
            var result = craft(h, ingredients.size(), 1, ingredients);
            h.assertTrue(result.is(block(family).asItem()), "Glass and snow produce " + family);
            var panes = craft(h, 3, 2, Collections.nCopies(6, result));
            h.assertTrue(panes.is(block(family + "_pane").asItem()) && panes.getCount() == 16,
                    "Six matching blocks yield sixteen panes");
        }
        h.succeed();
    }

    @GameTest public void frostedPanesJoinWallsAndGlassAndKeepWater(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2.5, pos.getY(), pos.getZ() + 2.5);
        for (String name : List.of("rime_glass_pane", "rime_oak_window_pane", "rime_abbey_glass_pane")) {
            level.setBlockAndUpdate(pos.west(), Blocks.COBBLESTONE_WALL.defaultBlockState());
            level.setBlockAndUpdate(pos.east(), Blocks.GLASS_PANE.defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block(name)));
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            var placed = level.getBlockState(pos);
            h.assertTrue(placed.is(block(name)) && player.getMainHandItem().isEmpty(), "Survival placement in water");
            h.assertTrue(placed.getValue(CrossCollisionBlock.WEST) && placed.getValue(CrossCollisionBlock.EAST)
                    && placed.getFluidState().is(Fluids.WATER), "Window connects to both neighbours and holds water");
            level.removeBlock(pos.east(), false);
            h.assertTrue(!level.getBlockState(pos).getValue(CrossCollisionBlock.EAST), "Exposed end releases its connection");
            level.removeBlock(pos, false);
        }
        h.succeed();
    }

    @GameTest public void silkTouchRecoversExactlyOneMatchingWindow(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var plain = new ItemStack(Items.IRON_PICKAXE);
        var silk = plain.copy();
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (String family : List.of("rime_glass", "rime_oak_window", "rime_abbey_glass")) {
            for (String name : List.of(family, family + "_pane")) {
                var block = block(name);
                var state = block.defaultBlockState();
                h.assertTrue(Block.getDrops(state, level, pos, null, null, plain).isEmpty(), "Ordinary glass break: " + name);
                var drops = Block.getDrops(state, level, pos, null, null, silk);
                h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                        "Silk Touch recovers " + name);
            }
        }
        h.succeed();
    }
}
