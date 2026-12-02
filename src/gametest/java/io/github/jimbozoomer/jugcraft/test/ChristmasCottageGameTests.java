package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ChristmasCottageGameTests {
    private static final String ARENA = "jugcraft-test:tatterlace_arena";

    @GameTest
    public void allFifteenPiecesHaveSurvivalRecipesAndToolSpeeds(GameTestHelper h) {
        checkMaterials(h, Items.IRON_AXE, "blush_beadboard", "winter_rose_wallpaper", "ivory_wainscot",
                "bow_parquet", "lace_fascia", "fluted_column", "ribbon_door");
        checkMaterials(h, Items.IRON_PICKAXE, "ribbon_frieze", "checkerboard_tile", "pearl_mosaic",
                "cranberry_shingles", "cranberry_stairs", "cranberry_slab", "bow_railing", "rose_casement");
        ItemStack shingle = new ItemStack(block("cranberry_shingles"));
        var input = CraftingInput.of(3, 1, List.of(shingle, shingle.copy(), shingle.copy()));
        var slab = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .orElseThrow().value().assemble(input);
        h.assertTrue(slab.is(block("cranberry_slab").asItem()) && slab.getCount() == 6,
                "Three cranberry shingles craft six matching slabs");
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void balconyRailAndDoorJoinAndDropCorrectly(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        BlockPos a = h.absolutePos(new BlockPos(4, 4, 4));
        player.snapTo(Vec3.atCenterOf(a.south(3)));
        var rail = block("bow_railing");
        level.setBlockAndUpdate(a.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(a.east().below(), Blocks.STONE.defaultBlockState());
        place(h, player, rail, a.below(), Direction.UP);
        place(h, player, rail, a.east().below(), Direction.UP);
        h.assertTrue(level.getBlockState(a).getValue(BlockStateProperties.EAST)
                && level.getBlockState(a.east()).getValue(BlockStateProperties.WEST), "Adjacent bow rails connect both ways");
        level.removeBlock(a.east(), false);
        h.assertTrue(!level.getBlockState(a).getValue(BlockStateProperties.EAST), "Removing the rail opens the end");

        BlockPos entry = a.north(2);
        var door = block("ribbon_door");
        level.setBlockAndUpdate(entry.below(), Blocks.STONE.defaultBlockState());
        place(h, player, door, entry.below(), Direction.UP);
        var lower = level.getBlockState(entry);
        var upper = level.getBlockState(entry.above());
        h.assertTrue(lower.is(door) && lower.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                && upper.is(door) && upper.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER,
                "Placing one ribbon door supplies both halves");
        h.assertTrue(Block.getDrops(upper, level, entry.above(), null).isEmpty()
                && Block.getDrops(lower, level, entry, null).stream().filter(s -> s.is(door.asItem()))
                        .mapToInt(ItemStack::getCount).sum() == 1, "The door drops one item from its lower half");
        lower.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(entry), Direction.SOUTH, entry, false));
        h.assertTrue(level.getBlockState(entry).getValue(BlockStateProperties.OPEN)
                && level.getBlockState(entry.above()).getValue(BlockStateProperties.OPEN), "Both halves open together");
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void shinglesFormRoofCornersAndDoubleSlabs(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        BlockPos a = h.absolutePos(new BlockPos(5, 4, 5));
        player.snapTo(Vec3.atCenterOf(a.south(3)));
        var stair = block("cranberry_stairs");
        level.setBlockAndUpdate(a.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(a.north().below(), Blocks.STONE.defaultBlockState());
        player.setYRot(180);
        place(h, player, stair, a.below(), Direction.UP);
        player.setYRot(270);
        place(h, player, stair, a.north().below(), Direction.UP);
        var shape = level.getBlockState(a).getValue(BlockStateProperties.STAIRS_SHAPE);
        h.assertTrue(shape == StairsShape.OUTER_LEFT || shape == StairsShape.OUTER_RIGHT, "Perpendicular shingles form an outside corner");
        level.removeBlock(a.north(), false);
        h.assertTrue(level.getBlockState(a).getValue(BlockStateProperties.STAIRS_SHAPE) == StairsShape.STRAIGHT,
                "Breaking the neighboring stair straightens the eave");

        BlockPos b = a.east(2);
        var slab = block("cranberry_slab");
        level.setBlockAndUpdate(b.below(), Blocks.STONE.defaultBlockState());
        place(h, player, slab, b.below(), Direction.UP);
        h.assertTrue(level.getBlockState(b).getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM, "First shingle slab is low");
        place(h, player, slab, b, Direction.UP);
        var doubled = level.getBlockState(b);
        h.assertTrue(doubled.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE, "Second slab fills the block");
        var drops = Block.getDrops(doubled, level, b, null, player, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.stream().filter(s -> s.is(slab.asItem())).mapToInt(ItemStack::getCount).sum() == 2,
                "Mining joined shingle slabs returns both pieces");
        h.succeed();
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("cottage_" + id));
    }

    private static void checkMaterials(GameTestHelper h, Item tool, String... ids) {
        for (String id : ids) {
            var block = block(id);
            h.assertTrue(block != Blocks.AIR && block.asItem() != Items.AIR, "Buildable cottage block " + id);
            var state = block.defaultBlockState();
            h.assertTrue(new ItemStack(tool).getDestroySpeed(state) > ItemStack.EMPTY.getDestroySpeed(state),
                    "Correct tool works faster on " + id);
            var key = ResourceKey.create(Registries.RECIPE, Jugcraft.id("cottage_" + id));
            h.assertTrue(h.getLevel().recipeAccess().byKey(key).isPresent(), "Survival recipe for " + id);
        }
    }

    private static void place(GameTestHelper h, ServerPlayer player, Block block, BlockPos support, Direction face) {
        var stack = new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(support).relative(face, 0.5);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, support, false));
        h.assertTrue(stack.useOn(context).consumesAction(), "Placed " + block + " against " + support);
    }
}
