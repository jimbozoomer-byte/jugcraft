package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class WinterMasonryGameTests {
    @GameTest
    public void winterCatalog(GameTestHelper h) {
        var world = h.getLevel();
        int pieces = 0;
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            String name = id.getPath();
            if (!id.getNamespace().equals("jugcraft") || !(name.startsWith("bluebell_")
                    || name.startsWith("coquette_bluebell_") || name.startsWith("chocolate_shop_"))) continue;
            pieces++;
            var block = BuiltInRegistries.BLOCK.getValue(id);
            var state = block.defaultBlockState();
            h.assertTrue(block.asItem() != Items.AIR, "Placeable " + id);
            h.assertTrue(world.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE,id)).isPresent(), "Recipe for " + id);
            var drops = Block.getDrops(state, world, h.absolutePos(new BlockPos(2,2,2)), null);
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), "Recover " + id);
            if (block instanceof io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock) {
                h.assertTrue(state.is(BlockTags.MINEABLE_WITH_AXE), "Axe for " + id);
                continue;
            }
            if (name.startsWith("chocolate_shop_") || name.startsWith("bluebell_porcelain")) {
                h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), "Pickaxe for " + id);
            }
            if (name.endsWith("_wall")) {
                var diagonal = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("diagonal_" + name)).defaultBlockState();
                h.assertTrue(diagonal.is(BlockTags.WALLS) && diagonal.is(BlockTags.MINEABLE_WITH_PICKAXE), "Wall tags for " + id);
                var loot = Block.getDrops(diagonal, world, h.absolutePos(new BlockPos(2,2,2)), null);
                h.assertTrue(loot.size() == 1 && loot.getFirst().is(block.asItem()), "Diagonal drops " + id);
            }
        }
        h.assertTrue(pieces >= 78, "Missing winter catalog entries");
        h.succeed();
    }

    @GameTest
    public void tableAndCeilingLights(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var world = h.getLevel();
        var at = h.absolutePos(new BlockPos(2,2,2));
        for (String name : new String[]{"porcelain_fir","toy_train","moon","bells"}) {
            var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("coquette_bluebell_" + name));
            var face = name.equals("moon") || name.equals("bells") ? Direction.DOWN : Direction.UP;
            var support = at.relative(face.getOpposite());
            world.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(block));
            player.gameMode.useItemOn(player,world,player.getMainHandItem(),InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).relative(face,.5),face,support,false));
            h.assertTrue(world.getBlockState(at).is(block) && world.getBlockState(at).getLightEmission() == 12,"Place lit " + name);
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            for (boolean lit : new boolean[]{false,true}) {
                player.gameMode.useItemOn(player,world,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at),face,at,false));
                h.assertTrue(world.getBlockState(at).getValue(BlockStateProperties.LIT) == lit,"Switch " + name);
            }
            world.removeBlock(support,false);
            h.assertTrue(world.getBlockState(at).isAir(),"Needs support " + name);
        }
        h.succeed();
    }
}
