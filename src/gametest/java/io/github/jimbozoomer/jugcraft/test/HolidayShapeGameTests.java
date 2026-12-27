package io.github.jimbozoomer.jugcraft.test;

import com.google.gson.JsonParser;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.building.AuthoredBoxShapes;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HolidayShapeGameTests {
    @GameTest(maxTicks = 40)
    public void presentWallDecorationFollowsClickedFace(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id("holidayworks_present_wall_deco"));
        var wall = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        for (Direction face : Direction.Plane.HORIZONTAL) {
            var pos = wall.relative(face);
            var center = Vec3.atCenterOf(wall).relative(face, 0.5);
            player.setPos(Vec3.atCenterOf(pos).relative(face, 2));
            player.setYRot(face.getClockWise().toYRot());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(center, face, wall, false)));
            var placed = level.getBlockState(pos);
            helper.assertTrue(placed.is(block), "Present placed on " + face);
            helper.assertTrue(placed.getValue(HorizontalDirectionalBlock.FACING) == face.getCounterClockWise(),
                    "Model lies on clicked wall even when viewed obliquely");
            var shape = placed.getShape(level, pos);
            var bounds = shape.bounds();
            var middle = center.relative(face, 0.5 / 16).subtract(Vec3.atLowerCornerOf(pos));
            helper.assertTrue(bounds.getCenter().equals(middle) && bounds.getYsize() == 14.0 / 16
                    && Math.min(bounds.getXsize(), bounds.getZsize()) == 1.0 / 16
                    && Math.max(bounds.getXsize(), bounds.getZsize()) == 12.0 / 16,
                    "Present has a thin upright outline against " + face);
            helper.assertTrue(placed.getCollisionShape(level, pos).isEmpty(), "Cutout leaves walking space clear");
            helper.assertTrue(shape.clip(center.relative(face, 1), center.relative(face, -1), pos) != null,
                    "Can target the present from the front");
            helper.assertTrue(level.destroyBlock(pos, false), "Can remove the present");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void treeOutlinesRetainAuthoredGeometry(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var compiled = AuthoredBoxShapes.forBlock();
        var verified = new IdentityHashMap<VoxelShape, VoxelShape>();
        try (var reader = new InputStreamReader(HolidayShapeGameTests.class.getResourceAsStream(
                "/jugcraft/newest_building.json"), StandardCharsets.UTF_8)) {
            var blocks = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("blocks");
            int states = 0;
            for (var entry : blocks.entrySet()) {
                String id = entry.getKey();
                if (!id.startsWith("holidayworks_") || !id.contains("christmas_tree_")) continue;
                var shapes = entry.getValue().getAsJsonObject().getAsJsonObject("shapes");
                var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    var state = block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
                    var actual = state.getShape(helper.getLevel(), pos);
                    var original = compiled.get(shapes.getAsJsonArray("facing=" + facing.getName()));
                    states++;
                    var shared = verified.put(original, actual);
                    if (shared != null) {
                        helper.assertTrue(shared == actual, id + " shares its identical shape across colors");
                        continue;
                    }
                    var expectedBoxes = original.toAabbs();
                    helper.assertTrue(!expectedBoxes.isEmpty() && expectedBoxes.equals(actual.toAabbs()), id + " pick boxes");
                    var picked = actual.toAabbs();
                    helper.assertTrue(picked.getFirst() == actual.toAabbs().getFirst(), id + " reuses computed pick boxes");
                    picked.clear();
                    helper.assertTrue(expectedBoxes.equals(actual.toAabbs()), id + " cache survives caller edits");
                    helper.assertTrue(expectedBoxes.equals(state.getCollisionShape(helper.getLevel(), pos).toAabbs()),
                            id + " collision boxes");
                    var lines = edges(original);
                    helper.assertTrue(lines.equals(edges(actual)) && lines.equals(edges(actual)), id + " exact repeated outline");
                }
            }
            helper.assertTrue(states >= 112, "All plain and decorated tree sections in four directions");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        helper.succeed();
    }

    private static List<List<Double>> edges(VoxelShape shape) {
        var edges = new ArrayList<List<Double>>();
        shape.forAllEdges((a, b, c, d, e, f) -> edges.add(List.of(a, b, c, d, e, f)));
        return edges;
    }
}
