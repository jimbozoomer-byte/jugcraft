package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class GingerbreadStorefrontGameTests {
    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name));
    }

    @GameTest public void craftTheStorefrontAtABench(GameTestHelper helper) {
        var biscuit = BuiltInRegistries.ITEM.getValue(Jugcraft.id("gingerbread_cookie"));
        var tile = block("chocolate_roof_tiles");
        craft(helper, "embossed_biscuit_panel", 6, 3, biscuit, biscuit, biscuit,
                Blocks.OAK_SLAB, Blocks.OAK_SLAB, Blocks.OAK_SLAB);
        craft(helper, "piped_icing_corner", 4, 2, null, Items.SUGAR, Items.SUGAR, biscuit, null, Items.SUGAR);
        craft(helper, "boiled_sweet_window", 4, 3, biscuit, Items.SUGAR, biscuit,
                Items.SWEET_BERRIES, Blocks.GLASS_PANE, Items.SWEET_BERRIES, biscuit, Items.SUGAR, biscuit);
        craft(helper, "chocolate_roof_tiles", 4, 2, Items.COCOA_BEANS, Items.COCOA_BEANS, Items.BRICK, Items.BRICK);
        craft(helper, "chocolate_roof_stairs", 4, 3, tile, null, null, tile, tile, null, tile, tile, tile);
        craft(helper, "chocolate_roof_slab", 6, 3, tile, tile, tile);
        craft(helper, "peppermint_door_handle", 2, 2, Items.DYE.red(), Items.SUGAR, null, Blocks.STONE_BUTTON);
        helper.succeed();
    }

    private static void craft(GameTestHelper helper, String name, int count, int width, ItemLike... slots) {
        var stacks = Arrays.stream(slots).map(s -> s == null ? ItemStack.EMPTY : new ItemStack(s)).toList();
        var input = CraftingInput.of(width, slots.length / width, stacks);
        var level = helper.getLevel();
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        var result = recipe.map(entry -> entry.value().assemble(input)).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(block(name).asItem()) && result.getCount() == count, "Wrong recipe result for " + name);
    }

    @GameTest(maxTicks = 50) public void peppermintHandleOperatesShopDoor(GameTestHelper helper) {
        var level = helper.getLevel();
        var door = helper.absolutePos(new BlockPos(1, 1, 1));
        var button = door.east();
        level.setBlockAndUpdate(door.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(button.south(), Blocks.BRICKS.defaultBlockState());
        var closed = Blocks.IRON_DOOR.defaultBlockState();
        level.setBlock(door, closed.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
        level.setBlock(door.above(), closed.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        var handle = block("peppermint_door_handle").defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        level.setBlockAndUpdate(button, handle);
        var player = helper.makeMockServerPlayerInLevel();
        var hit = new BlockHitResult(Vec3.atCenterOf(button), Direction.NORTH, button, false);
        level.getBlockState(button).useWithoutItem(level, player, hit);
        helper.assertTrue(level.getBlockState(door).getValue(DoorBlock.OPEN), "The peppermint handle must open the shop door");
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(!level.getBlockState(button).getValue(BlockStateProperties.POWERED), "Handle must release");
            helper.assertTrue(!level.getBlockState(door).getValue(DoorBlock.OPEN), "The shop door must close when the pulse ends");
            helper.succeed();
        });
    }

    @GameTest public void connectedBordersFollowExistingAndRotatedFronts(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        var property = BlockStateProperties.HORIZONTAL_FACING;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var window = GingerbreadStorefront.SWEET_WINDOW.defaultBlockState().setValue(property, facing);
            var panel = GingerbreadStorefront.BISCUIT_PANEL.defaultBlockState().setValue(property, facing);
            var opposite = window.setValue(property, facing.getOpposite());
            Direction plane = GingerbreadStorefront.modelFacing(window);
            Direction right = plane.getClockWise();
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            level.setBlock(pos, window, flags);
            level.setBlock(pos.relative(right), opposite, flags);
            level.setBlock(pos.relative(right.getOpposite()), window.setValue(property, right), flags);
            level.setBlock(pos.above(), opposite, flags);
            level.setBlock(pos.below(), panel, flags);
            test.assertTrue(GingerbreadStorefront.joinedEdges(level, pos, window) == 6,
                    "Opposite-facing sugar panes join in plane, with a border at a perpendicular return");
            level.setBlock(pos.relative(right), Blocks.AIR.defaultBlockState(), flags);
            test.assertTrue(GingerbreadStorefront.joinedEdges(level, pos, window) == 4, "Removing a pane restores the exposed edge");

            level.setBlock(pos, panel, flags);
            level.setBlock(pos.relative(facing.getCounterClockWise()), panel, flags);
            level.setBlock(pos.relative(facing.getClockWise()), panel.setValue(property, facing.getOpposite()), flags);
            test.assertTrue(GingerbreadStorefront.joinedEdges(level, pos, panel) == 9,
                    "Only panels mounted on the same face share their baked crust");
            for (Direction side : Direction.values()) level.setBlock(pos.relative(side), Blocks.AIR.defaultBlockState(), flags);
        }
        test.succeed();
    }

    @GameTest public void storefrontFittingsFollowPlacementAndSupport(GameTestHelper helper) {
        var level = helper.getLevel();
        var floor = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(floor, Blocks.BRICKS.defaultBlockState());
        var player = helper.makeMockServerPlayerInLevel();
        var trim = block("piped_icing_corner");
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                var click = new Vec3(floor.getX()+.2+x*.6, floor.getY()+1, floor.getZ()+.2+z*.6);
                var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(trim),
                        new BlockHitResult(click, Direction.UP, floor, false));
                var corner = trim.getStateForPlacement(context);
                var shape = corner.getShape(level, floor.above()).bounds();
                helper.assertTrue(shape.minX == .75*x && shape.minZ == .75*z, "Icing must snap to the clicked corner");
                var acrossX = corner.mirror(Mirror.FRONT_BACK).getShape(level, floor.above()).bounds();
                var acrossZ = corner.mirror(Mirror.LEFT_RIGHT).getShape(level, floor.above()).bounds();
                helper.assertTrue(acrossX.minX == .75*(1-x) && acrossX.minZ == shape.minZ, "Reflect icing east/west");
                helper.assertTrue(acrossZ.minZ == .75*(1-z) && acrossZ.minX == shape.minX, "Reflect icing north/south");
            }
        }
        var window = block("boiled_sweet_window").defaultBlockState();
        var east = window.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).getShape(level, floor.above()).bounds();
        var north = window.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).getShape(level, floor.above()).bounds();
        helper.assertTrue(east.minX == 6/16.0 && north.minZ == 6/16.0, "Sugar windows must turn across their openings");
        var panelPos = floor.north();
        var panel = block("embossed_biscuit_panel").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        helper.assertTrue(panel.rotate(Rotation.CLOCKWISE_90).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST
                && panel.mirror(Mirror.LEFT_RIGHT).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH,
                "Biscuit cladding must turn with its supporting wall");
        level.setBlockAndUpdate(panelPos, panel);
        helper.assertTrue(level.getBlockState(panelPos).is(panel.getBlock()), "Cladding must hang against a solid wall");
        level.removeBlock(floor, false);
        helper.assertTrue(level.getBlockState(panelPos).isAir(), "Unsupported panels must pop off");
        var slab = block("chocolate_roof_slab");
        for (SlabType type : SlabType.values()) {
            var drops = Block.getDrops(slab.defaultBlockState().setValue(SlabBlock.TYPE, type), level, floor, null);
            int total = drops.stream().filter(s -> s.is(slab.asItem())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(total == (type == SlabType.DOUBLE ? 2 : 1), "Preserve roof slab quantity for " + type);
        }
        helper.succeed();
    }
}

