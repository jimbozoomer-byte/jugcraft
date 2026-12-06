package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.menagerie.HouseholdBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class WinterFurnitureGameTests {
    @GameTest
    public void kitchenFrontFacesTheBuilder(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var level = h.getLevel();
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        for (String id : ("household_oak_kitchen_sink household_light_fridge household_oak_kitchen_storage_cabinet "
                + "household_oak_kitchen_drawer homeworks_iron_sink homeworks_oak_storage_counter homeworks_oak_sink_counter "
                + "furnitureworks_oak_kitchen_sink furnitureworks_oak_double_kitchen_cabinet furnitureworks_oak_drawer_counter "
                + "crafted_oak_cupboard cavern_confection_oven").split(" ")) {
            var block = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(id));
            boolean conventional = id.startsWith("crafted_") || id.startsWith("cavern_");
            for (var look : Direction.Plane.HORIZONTAL) {
                player.setYRot(look.toYRot());
                for (var face : Direction.values()) {
                    var support = at.relative(face.getOpposite());
                    level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
                    var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(face,.5), face, support, false);
                    var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
                    var placed = block.getStateForPlacement(context);
                    h.assertTrue(placed != null && HouseholdBlock.facing(placed) == (conventional ? look.getOpposite() : look),
                            id + " looking " + look + " against " + face + " gave " + placed);
                    level.removeBlock(support,false);
                }
            }
        }
        h.succeed();
    }

    @GameTest
    public void everyCraftedCouchHasOutsideArmsAndAnOpenSeam(GameTestHelper h) {
        var level = h.getLevel();
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        int woods = 0;
        for (var key : BuiltInRegistries.BLOCK.keySet()) {
            if (!key.getNamespace().equals("jugcraft") || !key.getPath().matches("crafted_.*_couch")) continue;
            woods++;
            var base = BuiltInRegistries.BLOCK.getValue(key).defaultBlockState();
            for (var facing : Direction.Plane.HORIZONTAL) {
                var side = facing.getClockWise();
                var next = at.relative(side);
                var seat = base.setValue(HorizontalDirectionalBlock.FACING, facing);
                level.setBlockAndUpdate(at, seat);
                level.setBlockAndUpdate(next, seat);
                // Update the raw second state as placement would.
                level.setBlockAndUpdate(next, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(seat,level,next));
                for (var pos : java.util.List.of(at,next)) {
                    var boxes = level.getBlockState(pos).getCollisionShape(level,pos).toAabbs();
                    var outer = pos.equals(at) ? side.getOpposite() : side;
                    var center = new Vec3(.5,.47,.5);
                    h.assertTrue(boxes.stream().anyMatch(b -> b.contains(center.relative(outer,.4)))
                            && boxes.stream().noneMatch(b -> b.contains(center.relative(outer,-.4))), key + " arms " + facing + " " + pos);
                }
                var turn = at.relative(facing);
                level.setBlockAndUpdate(turn,base.setValue(HorizontalDirectionalBlock.FACING,side));
                h.assertTrue(HouseholdBlock.value(level.getBlockState(at),"shape").equals("inner_right"), "Inside bend " + key);
                level.removeBlock(turn,false);
                level.removeBlock(next,false);
                h.assertTrue(HouseholdBlock.value(level.getBlockState(at),"shape").equals("single"), "Restore both arms " + key);
                level.removeBlock(at,false);
            }
        }
        h.assertTrue(woods >= 11, "Expected the full wood range");
        h.succeed();
    }
}
