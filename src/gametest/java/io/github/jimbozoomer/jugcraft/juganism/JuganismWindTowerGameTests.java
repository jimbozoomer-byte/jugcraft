package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.JugcraftTools;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGenerationGameTests.place;

public final class JuganismWindTowerGameTests {
    @GameTest(structure = "jugcraft-test:arms_arena")
    public void towerGridCarriesChargeAndRejectsOverflow(GameTestHelper h) {
        var metal = item("steel_block");
        var cell = item("ultimate_induction_cell");
        var robot = item("robit");
        var wind = item("wind_generator");
        robot.set(JugcraftTools.ENERGY, 2_000_000L);
        wind.set(JugcraftTools.ENERGY, 2_000_000L);
        cell.set(JugcraftTools.ENERGY, 234_567_890L);
        var tower = craft(h, metal, wind, metal, metal, robot, metal, metal, cell, metal);
        boolean enabled = JugcraftConfig.isFeatureEnabled("lithium");
        h.assertTrue(tower.is(Juganism.largeWind.asItem()) == enabled, "Respect lithium availability");
        if (enabled) h.assertTrue(tower.getOrDefault(JugcraftTools.ENERGY, 0L) == 238_567_890L, "All three reservoirs");
        cell.set(JugcraftTools.ENERGY, 100_000_000_000L);
        h.assertTrue(craft(h, metal, wind, metal, metal, robot, metal, metal, cell, metal).isEmpty(), "Drain excess first");
        h.succeed();
    }

    @GameTest(structure = "jugcraft-test:wind_farm", maxTicks = 200)
    public void fullHeightPlacementRotationsWindAndRemoval(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(22, 2, 22));
        var block = Juganism.largeWind;
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(pos.south(5)));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
        h.assertTrue(io.github.jimbozoomer.jugcraft.placement.StructureReach.longestSide(new ItemStack(block), false) == 37
                && io.github.jimbozoomer.jugcraft.placement.StructureReach.longestSide(new ItemStack(Juganism.largeGas), true) == 3,
                "Full multiblock placement reach");
        var ghost = block.ghost(ctx);
        h.assertTrue(ghost.fits() && ghost.cells().size() > 640 && block.getStateForPlacement(ctx) != null, "Clear tower site " + ghost.blocked().size());
        var blade = pos.relative(ctx.getHorizontalDirection().getOpposite(), 3).above(48);
        world.setBlockAndUpdate(blade, Blocks.GLASS.defaultBlockState());
        h.assertTrue(block.getStateForPlacement(ctx) == null && block.ghost(ctx).blocked().contains(blade), "Check the blade tips");
        world.removeBlock(blade, false);
        for (var face : Direction.Plane.HORIZONTAL) {
            var unit = place(world, pos, block, face);
            var state = unit.getBlockState();
            h.assertTrue(block.sample(world, pos, state) == WindTowerBlock.Wind.CLEAR, "Open sky " + face + " " + block.sample(world, pos, state));
            unit.tick(world, state);
            h.assertTrue(unit.generation == WindTowerBlock.output(world, pos) && unit.generation > 2_250_000, "Altitude scaling");
            var plug = pos.relative(face, 3).relative(face.getClockWise());
            h.assertTrue(EnergyStorage.SIDED.find(world, plug, face) == unit.energy
                    && EnergyStorage.SIDED.find(world, plug, Direction.UP) == null, "Rim socket");
            var roof = pos.above(39);
            world.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            h.assertTrue(block.sample(world, pos, state) == WindTowerBlock.Wind.ROOF, "Covered");
            world.removeBlock(roof, false);
            var tip = pos.relative(face, 3).above(33).relative(face.getClockWise(), 15);
            world.setBlockAndUpdate(tip, Blocks.IRON_BLOCK.defaultBlockState());
            h.assertTrue(block.sample(world, pos, state) == WindTowerBlock.Wind.BLOCKED, "Blade blocked");
            var other = pos.relative(face.getOpposite(), 10);
            world.setBlockAndUpdate(other, block.defaultBlockState());
            h.assertTrue(block.sample(world, pos, state) == WindTowerBlock.Wind.CROWDED, "Spacing");
            world.destroyBlock(other, false);
            world.destroyBlock(pos.above(24), true);
            var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).stream()
                    .filter(d -> d.getItem().is(block.asItem())).toList();
            h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getOrDefault(JugcraftTools.ENERGY, 0L) == unit.generation,
                    "Break mast for one charged tower");
            drops.getFirst().discard();
            h.assertTrue(world.getBlockState(tip).is(Blocks.IRON_BLOCK), "Preserve obstruction");
            world.removeBlock(tip, false);
            for (var at : BlockPos.betweenClosed(pos.offset(-5, 0, -5), pos.offset(5, 36, 5)))
                h.assertTrue(world.isEmptyBlock(at), "No orphan at " + at);
        }
        h.succeed();
    }
}
