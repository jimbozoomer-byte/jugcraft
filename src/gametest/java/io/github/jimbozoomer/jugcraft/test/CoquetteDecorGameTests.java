package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CoquetteDecorGameTests {
    private static final String ARENA = "jugcraft-test:tatterlace_arena";
    private static final List<String> WALL = List.of("velvet_tree_bow", "pearl_swag", "ballet_stocking", "velvet_wreath");
    private static final List<String> HANG = List.of("rosebud_baubles", "heart_locket", "mistletoe", "angel_chimes");
    private static final List<String> STAND = List.of("bottlebrush_tree", "lace_tree_skirt", "fairy_topper", "porcelain_swan",
            "slipper_globe", "ribbon_music_box", "bow_candlesticks", "teacup_candle", "hatbox_gifts", "velvet_runner", "bonbon_tray", "fireside_cushion");

    @GameTest
    public void everyListedRecipeCraftsItsOwnDecoration(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        for (var group : List.of(WALL, HANG, STAND)) for (String name : group) {
            var block = block(name);
            h.assertTrue(block != Blocks.AIR && block.asItem() != Items.AIR, "Block item exists for " + name);
            var stacks = new ArrayList<ItemStack>();
            var id = Jugcraft.id("recipe/coquette_" + name + ".json");
            try (var reader = level.getServer().getResourceManager().getResourceOrThrow(id).openAsReader()) {
                for (var ingredient : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("ingredients")) {
                    stacks.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(ingredient.getAsString()))));
                }
            }
            h.assertTrue(!stacks.isEmpty() && stacks.size() <= 9 && stacks.stream().noneMatch(ItemStack::isEmpty),
                    "Usable crafting ingredients for " + name);
            while (stacks.size() < 9) stacks.add(ItemStack.EMPTY);
            var grid = CraftingInput.of(3, 3, stacks);
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
            var result = recipe.assemble(grid);
            h.assertTrue(result.is(block.asItem()) && result.getCount() == 1, "Expected one " + name + " from its crafting grid, got " + result);
        }
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void allTwentyPlaceRotateAndDropOnLosingTheirSupport(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        int index = 0;
        for (var group : List.of(WALL, HANG, STAND)) for (String name : group) {
            var pos = h.absolutePos(new BlockPos(4 + 4 * (index % 5), 4, 4 + 4 * (index / 5)));
            index++;
            var face = group == WALL ? Direction.NORTH : group == HANG ? Direction.DOWN : Direction.UP;
            var support = pos.relative(face.getOpposite());
            var backing = group == WALL || group == HANG ? Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                    : Blocks.SPRUCE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
            level.setBlockAndUpdate(support, backing);
            player.snapTo(Vec3.atCenterOf(pos.north(2)));
            player.setYRot(0);
            var block = block(name);
            var stack = new ItemStack(block, 2);
            h.assertTrue(click(player, support, face, stack).consumesAction() && stack.getCount() == 1, "Place one " + name + " on " + backing);
            var state = level.getBlockState(pos);
            h.assertTrue(state.is(block) && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH,
                    "North-facing " + name + " in the target cell");
            var rotated = state;
            for (int n = 0; n < 4; n++) {
                h.assertTrue(!rotated.getShape(level, pos).isEmpty(), "Selectable " + rotated);
                var direction = rotated.getValue(BlockStateProperties.HORIZONTAL_FACING);
                rotated = rotated.rotate(Rotation.CLOCKWISE_90);
                h.assertTrue(rotated.getValue(BlockStateProperties.HORIZONTAL_FACING) == direction.getClockWise(), "Quarter-turn " + rotated);
            }
            level.removeBlock(support, false);
            h.assertTrue(level.getBlockState(pos).isAir() && drops(h, pos, block.asItem()) == 1,
                    "Removing the support releases exactly one " + name);
            var other = pos.east(2);
            var anchor = other.relative(face.getOpposite());
            level.setBlockAndUpdate(anchor, backing);
            player.snapTo(Vec3.atCenterOf(other.north(2)));
            click(player, anchor, face, new ItemStack(block));
            h.assertTrue(player.gameMode.destroyBlock(other) && level.getBlockState(other).isAir()
                    && drops(h, other, block.asItem()) == 1, "Breaking " + name + " returns one item in Survival");
        }
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void runnerConnectsOnlyEndToEndAndRestoresFringe(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(6, 4, 6));
        var runner = block("velvet_runner");
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atCenterOf(pos.north(3)));
        player.setYRot(0);
        for (var cell : List.of(pos, pos.north(), pos.south(), pos.east())) {
            level.setBlockAndUpdate(cell.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            click(player, cell.below(), Direction.UP, new ItemStack(runner));
        }
        var front = (BooleanProperty)runner.getStateDefinition().getProperty("front");
        var back = (BooleanProperty)runner.getStateDefinition().getProperty("back");
        h.assertTrue(level.getBlockState(pos).getValue(front) && level.getBlockState(pos).getValue(back), "Center tile sheds both end fringes");
        h.assertTrue(!level.getBlockState(pos.north()).getValue(front) && level.getBlockState(pos.north()).getValue(back), "North terminus keeps the outer fringe");
        h.assertTrue(!level.getBlockState(pos.east()).getValue(front) && !level.getBlockState(pos.east()).getValue(back), "Side-by-side strips stay separate");
        player.gameMode.destroyBlock(pos.north());
        h.assertTrue(!level.getBlockState(pos).getValue(front) && level.getBlockState(pos).getValue(back), "Removing an end restores the adjoining fringe");
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void treeSkirtSeatsAndReturnsBothKindsOfCenter(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var skirt = block("lace_tree_skirt");
        var pos = h.absolutePos(new BlockPos(4, 4, 4));
        for (var insert : List.of(block("bottlebrush_tree"), Blocks.SPRUCE_LOG)) {
            level.setBlockAndUpdate(pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            player.snapTo(Vec3.atCenterOf(pos.north(2)));
            click(player, pos.below(), Direction.UP, new ItemStack(skirt));
            var stack = new ItemStack(insert, 2);
            click(player, pos, Direction.UP, stack);
            var filled = level.getBlockState(pos);
            var center = skirt.getStateDefinition().getProperty("center");
            var expected = insert == Blocks.SPRUCE_LOG ? "trunk" : "tree";
            h.assertTrue(stack.getCount() == 1 && filled.is(skirt) && filled.getValue(center).equals(center.getValue(expected).orElseThrow()),
                    "Skirt seats one " + insert);
            click(player, pos, Direction.UP, ItemStack.EMPTY);
            h.assertTrue(level.getBlockState(pos).is(skirt) && level.getBlockState(pos) != filled
                    && player.getMainHandItem().is(insert.asItem()) && player.getMainHandItem().getCount() == 1, "Lift the center out intact");
            click(player, pos, Direction.UP, new ItemStack(insert));
            h.assertTrue(player.gameMode.destroyBlock(pos) && drops(h, pos, skirt.asItem()) == 1 && drops(h, pos, insert.asItem()) == 1,
                    "Breaking the filled skirt drops the cloth and " + insert);
            pos = pos.east(4);
        }
        h.succeed();
    }

    @GameTest(structure = ARENA)
    public void tabletopCandlesRespondToBothIgnitersAndAnEmptyHand(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(4, 4, 4));
        for (var name : List.of("bow_candlesticks", "teacup_candle")) {
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            player.snapTo(Vec3.atCenterOf(pos.north(2)));
            click(player, pos.below(), Direction.UP, new ItemStack(block(name)));
            var unlit = level.getBlockState(pos);
            for (var igniter : List.of(Items.FLINT_AND_STEEL, Items.FIRE_CHARGE)) {
                var stack = new ItemStack(igniter);
                click(player, pos, Direction.UP, stack);
                var lit = level.getBlockState(pos);
                h.assertTrue(!unlit.getValue(BlockStateProperties.LIT) && lit.getValue(BlockStateProperties.LIT)
                        && lit.getLightEmission() > unlit.getLightEmission(), "Igniting " + name + " illuminates the table");
                h.assertTrue(igniter == Items.FIRE_CHARGE ? stack.isEmpty() : stack.getDamageValue() == 1, "Pay once to light " + name);
                click(player, pos, Direction.UP, ItemStack.EMPTY);
                h.assertTrue(level.getBlockState(pos) == unlit && player.getMainHandItem().isEmpty(), "Snuff " + name + " by hand");
            }
            pos = pos.east(4);
        }
        h.succeed();
    }

    @GameTest(structure = ARENA, maxTicks = 100)
    public void chimesRingAndMusicBoxFinishesPlaying(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(5, 4, 4));
        var music = block("ribbon_music_box");
        var chimes = block("angel_chimes");
        var trim = pos.east(2);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(trim.above(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        player.snapTo(Vec3.atCenterOf(pos.north(2)));
        click(player, pos.below(), Direction.UP, new ItemStack(music));
        click(player, trim.above(), Direction.DOWN, new ItemStack(chimes));
        h.assertTrue(click(player, trim, Direction.NORTH, ItemStack.EMPTY).consumesAction(), "Ring hanging chimes by hand");
        h.assertTrue(click(player, pos, Direction.UP, ItemStack.EMPTY).consumesAction()
                && level.getBlockTicks().hasScheduledTick(pos, music), "Wind the music box and schedule the next note");
        var note = (IntegerProperty)music.getStateDefinition().getProperty("note");
        int first = level.getBlockState(pos).getValue(note);
        h.runAfterDelay(12, () -> {
            int next = level.getBlockState(pos).getValue(note);
            h.assertTrue(next > first, "The melody advances through its notes");
            click(player, pos, Direction.UP, ItemStack.EMPTY);
            h.assertTrue(level.getBlockState(pos).getValue(note) == next, "A second click cannot layer another tune");
        });
        h.runAfterDelay(65, () -> {
            h.assertTrue(level.getBlockState(pos).is(music) && level.getBlockState(pos).getValue(note) == 0
                    && !level.getBlockTicks().hasScheduledTick(pos, music), "Melody ends without a permanent tick");
            h.succeed();
        });
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("coquette_" + name));
    }

    private static int drops(GameTestHelper h, BlockPos pos, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.25)).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, .5), face, pos, false);
        return player.gameMode.useItemOn(player, player.level(), held, InteractionHand.MAIN_HAND, hit);
    }
}
