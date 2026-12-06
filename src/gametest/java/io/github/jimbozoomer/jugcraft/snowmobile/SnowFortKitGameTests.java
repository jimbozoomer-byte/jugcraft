package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class SnowFortKitGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    @GameTest
    public void packAndTurnOutSnowFromAReusableMould(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(Vec3.atCenterOf(pos).add(0, 0, 1.1));
        player.getInventory().clearContent();
        level.setBlockAndUpdate(pos, block("snow_brick_mould").defaultBlockState());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0, .3, 0), Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 4));
        for (int filled = 0; filled <= 4; filled++) {
            var drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
            test.assertTrue(drops.stream().filter(s -> s.is(block("snow_brick_mould").asItem())).mapToInt(ItemStack::getCount).sum() == 1,
                    "Breaking the mould returns one frame at fill " + filled);
            int snowballs = drops.stream().filter(s -> s.is(Items.SNOWBALL)).mapToInt(ItemStack::getCount).sum();
            int bricks = drops.stream().filter(s -> s.is(block("ecology_snow_bricks").asItem())).mapToInt(ItemStack::getCount).sum();
            test.assertTrue(snowballs == (filled == 4 ? 0 : filled) && bricks == (filled == 4 ? 1 : 0),
                    "Salvaged contents at fill " + filled + " were " + drops);
            if (filled < 4) use(test, player, hit);
        }
        test.assertTrue(player.getMainHandItem().isEmpty(), "The mould charged exactly four snowballs");
        use(test, player, hit);
        var brick = block("ecology_snow_bricks");
        test.assertTrue(player.getInventory().countItem(brick.asItem()) == 1, "Four servings produced one existing snow brick block");
        player.getInventory().clearContent();
        use(test, player, hit);
        test.assertTrue(player.getInventory().countItem(brick.asItem()) == 0, "An emptied mould cannot dispense twice");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.SNOW_BLOCK));
        use(test, player, hit);
        use(test, player, hit);
        test.assertTrue(player.getInventory().countItem(brick.asItem()) == 1, "A second batch accepts a whole snow block");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 2));
        use(test, player, hit);
        use(test, player, hit);
        use(test, player, hit);
        test.assertTrue(player.getInventory().countItem(Items.SNOWBALL) == 2, "A half-filled mould returns both snowballs");
        test.succeed();
    }

    private static void use(GameTestHelper test, ServerPlayer player, BlockHitResult hit) {
        player.gameMode.useItemOn(player, test.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    @GameTest
    public void templatesMirrorTheEntireRoundedCorner(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var corner = block("snow_fort_corner");
        for (var facing : Direction.Plane.HORIZONTAL) {
            var before = corner.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            var original = before.getCollisionShape(level, pos).toAabbs();
            for (var mirror : Mirror.values()) {
                var after = before.mirror(mirror).getCollisionShape(level, pos).toAabbs();
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    double cx = (x + .5) / 16, cz = (z + .5) / 16;
                    double mx = mirror == Mirror.FRONT_BACK ? 1 - cx : cx;
                    double mz = mirror == Mirror.LEFT_RIGHT ? 1 - cz : cz;
                    boolean solid = original.stream().anyMatch(box -> box.contains(cx, .5, cz));
                    boolean mirrored = after.stream().anyMatch(box -> box.contains(mx, .5, mz));
                    test.assertTrue(solid == mirrored, "Mismatched corner " + facing + " " + mirror + " at " + x + "," + z);
                }
            }
        }
        test.succeed();
    }

    @GameTest
    public void playerCanCrawlThroughEveryTunnelFacing(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var center = Vec3.atBottomCenterOf(pos).add(0, .02, 0);
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        for (var facing : Direction.Plane.HORIZONTAL) {
            var state = block("snow_fort_tunnel").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            level.setBlockAndUpdate(pos, state);
            var step = Vec3.atLowerCornerOf(facing.getUnitVec3i());
            for (var pose : new Pose[]{Pose.STANDING, Pose.CROUCHING, Pose.SWIMMING}) {
                var body = player.getDimensions(pose).makeBoundingBox(center);
                test.assertTrue(level.noCollision(player, body) == (pose == Pose.SWIMMING),
                        "Tunnel clearance for " + pose + " facing " + facing);
            }
            player.setPose(Pose.SWIMMING);
            player.refreshDimensions();
            player.snapTo(center.subtract(step.scale(.85)));
            player.move(MoverType.SELF, step.scale(1.7));
            test.assertTrue(player.position().distanceToSqr(center.add(step.scale(.85))) < .0001,
                    "Crawling player passes through both ends facing " + facing);
        }
        test.succeed();
    }

    @GameTest
    public void buildTheFortAtACraftingTable(GameTestHelper test) {
        var bricks = block("ecology_snow_bricks");
        var wall = block("snow_fort_wall");
        craft(test, "snow_brick_mould", 1, 3, Items.STICK, null, Items.STICK,
                Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_PLANKS);
        craft(test, "snow_fort_wall", 6, 2, bricks, bricks, bricks, bricks);
        craft(test, "snow_fort_corner", 3, 2, wall, wall, wall, null);
        craft(test, "snow_fort_tunnel", 4, 3, bricks, bricks, bricks, bricks, null, bricks);
        craft(test, "snow_fort_battlement", 4, 3, bricks, null, bricks, wall, wall, wall);
        craft(test, "snow_fort_crawl_hatch", 2, 3, Items.SNOWBALL, null, Items.SNOWBALL,
                Blocks.SPRUCE_SLAB, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_SLAB);
        test.succeed();
    }

    private static void craft(GameTestHelper test, String name, int count, int width, ItemLike... items) {
        var stacks = Arrays.stream(items).map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList();
        var input = CraftingInput.of(width, items.length / width, stacks);
        var recipe = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel());
        var result = recipe.map(entry -> entry.value().assemble(input)).orElse(ItemStack.EMPTY);
        test.assertTrue(result.is(block(name).asItem()) && result.getCount() == count, "Recipe for " + name + " gave " + result);
    }
}

