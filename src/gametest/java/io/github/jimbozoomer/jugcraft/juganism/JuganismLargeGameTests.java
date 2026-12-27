package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismProcessGameTests.gas;

import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismPlantingGameTests.insert;


public final class JuganismLargeGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

    static GasProcessBlock large(GasProcessBlock.Kind kind) {
        return Juganism.LARGE_PROCESSORS.stream().filter(b -> b.kind == kind).findFirst().orElseThrow();
    }

    static FluidWorkshopEntity place(ServerLevel level, BlockPos pos, FluidWorkshopBlock machine, Direction facing) {
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        level.setBlockAndUpdate(pos, state);
        machine.setPlacedBy(level, pos, state, null, new ItemStack(machine));
        return (FluidWorkshopEntity)level.getBlockEntity(pos);
    }

    @GameTest(structure = ROOM)
    public void recipesUseEmptyTanksAndRobit(GameTestHelper h) {
        var a = item("atomic_alloy");
        var e = item("electrolytic_core");
        var core = craft(h, a, e, a, item("lapis_lazuli_dust"), item("netherite_dust"), item("diamond_dust"), a, e, a);
        h.assertTrue(core.is(item("advanced_electrolysis_core").getItem()), "Advanced core");
        var b = item("steel_block");
        var r = item("robit");
        var t = item("ultimate_max_chemical_tank");
        var w = item("ultimate_fluid_tank");
        var c = item("ultimate_circuit");
        h.assertTrue(craft(h, b, core, b, w, r, t, b, core, b).is(Juganism.largeSeparator.asItem()), "Large separator");
        h.assertTrue(craft(h, b, c, b, t, r, w, b, c, b).is(large(GasProcessBlock.Kind.ROTARY).asItem()), "Large rotary");
        h.assertTrue(craft(h, b, c, b, t, r, t, b, c, b).is(large(GasProcessBlock.Kind.INFUSING).asItem()), "Large infuser");
        h.assertTrue(craft(h, b, item("hdpe_rod"), b, t, r, t, b, t, b).is(large(GasProcessBlock.Kind.MIXING).asItem()), "Large mixer");
        var s = item("advanced_solar_generator");
        boolean tin = JugcraftConfig.isFeatureEnabled("tin");
        h.assertTrue(craft(h, s, s, s, b, r, b, t, item("laser"), t).is(large(GasProcessBlock.Kind.ACTIVATING).asItem()) == tin,
                "Solar recipe follows tin");
        var pellet = item("antimatter_pellet");
        for (String storage : new String[]{"personal_barrel", "personal_chest"})
            h.assertTrue(craft(h, b, pellet, b, t, r, item(storage), b, pellet, b).is(Juganism.largeSynthesizer.asItem())
                    == JugcraftConfig.isFeatureEnabled("uranium"), "Synthesis with " + storage);
        t.set(JugcraftFluids.STORED_FLUID, new StoredFluid(gas("hydrogen"), 1));
        h.assertTrue(craft(h, b, c, b, t, r, w, b, c, b).isEmpty(), "Never consume a filled tank");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void previewChecksTheWholeFloorAndRoof(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(AT);
        player.snapTo(Vec3.atBottomCenterOf(pos.south(4)));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var block = large(GasProcessBlock.Kind.INFUSING);
        var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
        var ghost = ((LargeMachine)block).ghost(ctx);
        h.assertTrue(ghost.fits() && ghost.cells().size() == 27 && block.getStateForPlacement(ctx) != null, "Clear 3x3x3");
        var corner = pos.offset(1, 2, -1);
        level.setBlockAndUpdate(corner, Blocks.IRON_BLOCK.defaultBlockState());
        h.assertTrue(block.getStateForPlacement(ctx) == null && ((LargeMachine)block).ghost(ctx).blocked().contains(corner),
                "Obstruction at the far corner");
        var low = Juganism.largeSeparator;
        var two = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(low), hit);
        h.assertTrue(low.getStateForPlacement(two) != null && ((LargeMachine)low).ghost(two).cells().size() == 18, "Two-high separator fits");
        place(level, pos, low, Direction.NORTH);
        level.destroyBlock(pos.above().north().east(), true);
        h.assertTrue(level.getBlockState(corner).is(Blocks.IRON_BLOCK) && level.isEmptyBlock(pos), "Clear only this housing");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void outerPortsFollowFacingAndDropOneMachine(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var block = large(GasProcessBlock.Kind.INFUSING);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var unit = (GasProcessEntity)place(level, pos, block, front);
            int parts = 0, tickers = 0;
            for (var cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
                if (level.getBlockState(cell).is(block)) parts++;
                if (level.getBlockEntity(cell) != null) tickers++;
            }
            h.assertTrue(parts == 27 && tickers == 1, "One controller for " + front);
            var side = front.getClockWise();
            var end = pos.relative(side).relative(front).above(2);
            h.assertTrue(EnergyStorage.SIDED.find(level, end, side) == unit.energy(), "Outer cable " + front);
            h.assertTrue(FluidStorage.SIDED.find(level, end, side) == unit.gauge(0)
                    && FluidStorage.SIDED.find(level, end, front) == unit.gauge(2), "Directional ports " + front);
            level.destroyBlock(end, true);
            for (var cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1)))
                h.assertTrue(level.isEmptyBlock(cell), "Remove whole shell");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(d -> d.getItem().is(block.asItem())).toList();
            h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1, "One machine drop");
            drops.getFirst().discard();
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void separatorChargesEachSplitAndStopsWithoutPower(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var unit = (SeparatorEntity)place(level, pos, Juganism.largeSeparator, Direction.SOUTH);
        var inlet = FluidStorage.SIDED.find(level, pos.above().west(), Direction.UP);
        h.assertTrue(insert(inlet, WATER, 25_000_000) == 24_000_000, "Large feed capacity");
        unit.energy().setAmount(1_601);
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.energy().getAmount() == 1 && unit.gauge(1).amount == 8 * MB
                && unit.gauge(2).amount == 4 * MB && unit.gauge(0).amount == 23_999_992 * MB, "Four paid splits");
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.gauge(2).amount == 4 * MB && unit.energy().getAmount() == 1, "No free extra split");
        unit.setItem(0, new ItemStack(Juganism.speedUpgrade, 8));
        unit.energy().setAmount(LargeMachine.CAPACITY);
        unit.tick(level, unit.getBlockState());
        h.assertTrue(unit.gauge(2).amount == 8_196 * MB && unit.energy().getAmount() == 819_200, "8192 upgraded splits");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pigmentAndInfuserRespectSeparateOutputLimits(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var mixer = (GasProcessEntity)place(level, pos, large(GasProcessBlock.Kind.MIXING), Direction.NORTH);
        insert(mixer.gauge(0), gas("pigment_white"), 10_000_000);
        insert(mixer.gauge(1), gas("pigment_black"), 10_000_000);
        mixer.energy().setAmount(1_500);
        mixer.tick(level, mixer.getBlockState());
        h.assertTrue(mixer.gauge(2).getCapacity() == 20_000_000 * MB && mixer.gauge(2).amount == 8 * MB
                && mixer.gauge(2).variant.equals(gas("pigment_gray")), "Four pigment blends");
        h.assertTrue(mixer.accelerate(level, 1024) == 3 && mixer.gauge(2).amount == 30 * MB, "Limit catch-up by paid operations");
        h.assertTrue(level.getBlockState(pos.above()).getValue(BlockStateProperties.LIT), "Light centre model");
        mixer.tick(level, mixer.getBlockState());
        h.assertTrue(!level.getBlockState(pos.above()).getValue(BlockStateProperties.LIT), "Switch off on power loss");
        level.removeBlock(pos, false);
        var infuser = (GasProcessEntity)place(level, pos, large(GasProcessBlock.Kind.INFUSING), Direction.EAST);
        h.assertTrue(insert(infuser.gauge(0), gas("hydrogen"), 6_000_000) == 5_000_000, "Limit left input");
        insert(infuser.gauge(1), gas("chlorine"), 20);
        infuser.gauge(2).variant = gas("hydrogen_chloride");
        infuser.gauge(2).amount = 9_999_998 * MB;
        infuser.energy().setAmount(1_000);
        infuser.tick(level, infuser.getBlockState());
        h.assertTrue(infuser.gauge(2).amount == 10_000_000 * MB && infuser.gauge(1).amount == 18 * MB
                && infuser.energy().getAmount() == 800, "Stop two batches short");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void synthesisLocksBatchAcrossReloadAndInputChanges(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var at = h.absolutePos(AT);
        var machine = Juganism.largeSynthesizer;
        var unit = (SlurryEntity)place(world, at, machine, Direction.NORTH);
        var roof = at.above(2).west();
        var hopper = ((net.minecraft.world.WorldlyContainerHolder)machine).getContainer(world.getBlockState(roof), world, roof);
        h.assertTrue(hopper == unit && hopper.getSlotsForFace(Direction.UP)[0] == 2
                && hopper.getSlotsForFace(Direction.DOWN)[0] == 3, "Single shared hopper inventory");
        unit.energy().setAmount(LargeMachine.SYNTHESIS_JE);
        insert(unit.gauge(0), gas("antimatter"), 256);
        unit.setItem(2, new ItemStack(Items.COAL, 8));
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.accelerate(world, 998) == 998, "Partial payment");
        var registry = world.registryAccess();
        var save = unit.saveWithoutMetadata(registry);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registry, save));
        unit.setItem(2, new ItemStack(Items.COAL, 7));
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.getItem(3).isEmpty() && unit.energy().getAmount() == LargeMachine.SYNTHESIS_JE - 999L * 800_000,
                "Missing input pauses the paid batch");
        unit.setItem(2, new ItemStack(Items.COAL, 64));
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.getItem(2).getCount() == 56 && unit.getItem(3).is(Items.DIAMOND) && unit.getItem(3).getCount() == 8
                && unit.gauge(0).amount == 224 * MB && unit.energy().getAmount() == 50_400_000_000L, "Late coal cannot inherit work");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullStackSynthesisAndOutputLimit(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var unit = (SlurryEntity)place(world, h.absolutePos(AT), Juganism.largeSynthesizer, Direction.EAST);
        unit.energy().setAmount(LargeMachine.SYNTHESIS_JE);
        insert(unit.gauge(0), gas("antimatter"), 300);
        unit.setItem(2, new ItemStack(Items.COAL, 64));
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.accelerate(world, 1024) == 999 && unit.getItem(3).getCount() == 64
                && unit.getItem(2).isEmpty() && unit.energy().getAmount() == 44_800_000_000L
                && unit.gauge(0).amount == 44 * MB, "One full stack in a single cycle");
        unit.setItem(2, new ItemStack(Items.COAL, 16));
        unit.tick(world, unit.getBlockState());
        h.assertTrue(unit.energy().getAmount() == 44_800_000_000L, "No payment when full");
        unit.getItem(3).shrink(3);
        unit.tick(world, unit.getBlockState());
        unit.accelerate(world, 999);
        h.assertTrue(unit.getItem(2).getCount() == 13 && unit.getItem(3).getCount() == 64
                && unit.gauge(0).amount == 32 * MB, "Stop at stack limit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void rotaryRoundTripAndRoofShade(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(AT);
        var rotary = (GasProcessEntity)place(level, pos, large(GasProcessBlock.Kind.ROTARY), Direction.WEST);
        insert(rotary.gauge(1), WATER, 10_000_000);
        rotary.energy().setAmount(400);
        rotary.tick(level, rotary.getBlockState());
        h.assertTrue(rotary.gauge(0).amount == 4 * MB, "Evaporate");
        rotary.reverse();
        rotary.tick(level, rotary.getBlockState());
        h.assertTrue(rotary.gauge(1).amount == 10_000_000 * MB && rotary.gauge(0).amount == 0
                && rotary.energy().getAmount() == 0, "Reverse without discarding fluid");
        level.removeBlock(pos, false);
        var roof = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        var top = pos.atY(Math.max(roof, pos.getY()) + 4);
        place(level, top, large(GasProcessBlock.Kind.ACTIVATING), Direction.NORTH);
        h.assertTrue(LargeMachine.sunlight(level, top) == 9, "Nine sunlit panels");
        level.setBlockAndUpdate(top.above(3).south().west(), Blocks.STONE.defaultBlockState());
        h.assertTrue(LargeMachine.sunlight(level, top) == 8, "Shade only one panel");
        for (var cell : BlockPos.betweenClosed(top.offset(-1, 3, -1), top.offset(1, 3, 1)))
            level.setBlockAndUpdate(cell, Blocks.STONE.defaultBlockState());
        h.assertTrue(LargeMachine.sunlight(level, top) == 0, "Full shade");
        for (var cell : BlockPos.betweenClosed(top.offset(-1, 3, -1), top.offset(1, 3, 1))) level.removeBlock(cell, false);
        level.removeBlock(top, false);
        h.succeed();
    }
}
