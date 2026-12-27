package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.juganism.EnergyCubeEntity;
import io.github.jimbozoomer.jugcraft.juganism.HeaterEntity;
import io.github.jimbozoomer.jugcraft.juganism.HeaterMenu;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.SteamBlock;
import io.github.jimbozoomer.jugcraft.juganism.SteamMenu;
import io.github.jimbozoomer.jugcraft.juganism.SteamPlant;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

public final class JuganismSteamGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final long MB = FluidNetworks.DROPLETS_PER_MB;
    public static SteamPlant boiler(ServerLevel level, BlockPos base) {
        for (int x = 0; x < 3; x++) for (int y = 0; y < 5; y++) for (int z = 0; z < 3; z++) {
            Block block = Juganism.boilerCasing;
            if (x == 1 && z == 1 && y > 0 && y < 4) block = y == 1 ? Juganism.superheatingElement
                    : y == 2 ? Juganism.pressureDisperser : Blocks.AIR;
            if (x == 1 && z == 2 && y == 1 || x == 2 && z == 1 && y == 3) block = Juganism.boilerValve;
            if (x == 1 && z == 2 && y == 3) block = Juganism.structuralGlass;
            var state = block.defaultBlockState();
            if (block == Juganism.boilerValve && x == 2) state = state.setValue(BlockStateProperties.LIT, true);
            level.setBlock(base.offset(x, y, z), state, Block.UPDATE_ALL);
        }
        return (SteamPlant)level.getBlockEntity(base.offset(1, 1, 2));
    }

    public static SteamPlant turbine(ServerLevel level, BlockPos base) {
        for (int x = 0; x < 5; x++) for (int y = 0; y < 6; y++) for (int z = 0; z < 5; z++) {
            Block block = Juganism.turbineCasing;
            if (x > 0 && x < 4 && z > 0 && z < 4 && y > 0 && y < 5) {
                block = y == 3 ? Juganism.pressureDisperser : Blocks.AIR;
                if (x == 2 && z == 2) block = y == 4 ? Juganism.electromagneticCoil
                        : y == 3 ? Juganism.rotationalComplex : Juganism.turbineRotor;
                if (x == 1 && z == 2 && y == 4 && JugcraftConfig.isFeatureEnabled("tin")) block = Juganism.saturatingCondenser;
            }
            if (z == 4 && x >= 1 && x <= 3 && y > 0 && y <= 4) block = Juganism.structuralGlass;
            if (z == 4 && x == 2 && y == 4) block = Juganism.turbineVent;
            if (z == 4 && x == 2 && y == 1 || x == 0 && y == 3 && z == 2) block = Juganism.turbineValve;
            var state = block.defaultBlockState();
            if (block == Juganism.turbineRotor) state = state.setValue(SteamBlock.Rotor.BLADES, 2);
            level.setBlock(base.offset(x, y, z), state, Block.UPDATE_ALL);
        }
        return (SteamPlant)level.getBlockEntity(base.offset(2, 1, 4));
    }

    public static void supply(SteamPlant target, int mb) {
        var variant = FluidVariant.of(target.turbine() ? PetroFluids.STEAM.fluid() : Fluids.WATER);
        try (var tx = Transaction.openOuter()) {
            if (target.port.insert(variant, mb * MB, tx) != mb * MB) throw new AssertionError("Steam assembly rejected input");
            tx.commit();
        }
    }

    @GameTest(structure = ROOM, maxTicks = 720)
    public void heaterToTurbineThroughTubesAndCube(GameTestHelper h) {
        var level = h.getLevel();
        var start = h.absolutePos(new BlockPos(1, 1, 2));
        var end = start.offset(5, 0, -1);
        var input = boiler(level, start);
        var engine = turbine(level, end);
        var outlet = (SteamPlant)level.getBlockEntity(start.offset(2, 3, 1));
        var vent = (SteamPlant)level.getBlockEntity(end.offset(2, 4, 4));
        h.assertTrue(input.formed() && outlet.formed() && engine.formed() && vent.formed(), "Build both shells");
        supply(input, 5000);
        level.setBlock(start.offset(3, 3, 1), Juganism.TUBES.getFirst().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(start.offset(4, 3, 1), Juganism.TUBES.getFirst().defaultBlockState(), Block.UPDATE_ALL);
        var chargeAt = engine.getBlockPos().south();
        level.setBlock(chargeAt, Juganism.CUBES.getFirst().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        var cube = (EnergyCubeEntity)level.getBlockEntity(chargeAt);
        var heaterAt = input.getBlockPos().south();
        boolean electric = JugcraftConfig.isFeatureEnabled("tin");
        var source = electric ? Juganism.resistiveHeater : Juganism.fuelwoodHeater;
        level.setBlock(heaterAt, source.defaultBlockState(), Block.UPDATE_ALL);
        var heater = (HeaterEntity)level.getBlockEntity(heaterAt);
        if (electric) {
            var player = TestPlayers.survivor(h);
            player.snapTo(heaterAt.getX()+.5, heaterAt.getY(), heaterAt.getZ()+1.5, 0, 0);
            var control = (HeaterMenu)heater.createMenu(12, player.getInventory(), player);
            h.assertTrue(control.clickMenuButton(player, 9) && heater.setting() == 10100, "Heat above boiling");
            heater.energy().setAmount(2_000_000);
        } else {
            heater.setItem(0, new ItemStack(Items.OAK_LOG, 4));
        }
        h.runAfterDelay(electric ? 118 : 625, () -> {
            long fluid = input.port.getAmount() + outlet.port.getAmount() + engine.port.getAmount();
            long used = 5000 - fluid / MB;
            h.assertTrue(used > 0 && fluid % MB == 0, "Boil and run via tube. Water " + input.port.getAmount()
                    + " steam " + outlet.port.getAmount() + " turbine " + engine.port.getAmount() + " K " + input.temperature());
            h.assertTrue(cube.energy().getAmount() > 0 && cube.energy().getAmount() + engine.power.getAmount() == used * 40 / 28,
                    "Return the exact four-blade yield through a turbine valve");
            h.assertTrue(vent.port.getAmount() == (JugcraftConfig.isFeatureEnabled("tin") ? used * MB : 0),
                    "Only the fitted condenser recovers water");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void steamLimitsRollbackPersistenceAndUnforming(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2, 1, 2));
        var valve = turbine(level, base);
        var other = (SteamPlant)level.getBlockEntity(base.offset(0, 3, 2));
        var player = TestPlayers.survivor(h);
        var pos = valve.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        h.assertTrue(valve.formed() && valve.port.getCapacity() == 4_800_000L * MB, "Steam room under complex");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(valve.port.insert(FluidVariant.of(PetroFluids.WATER_VAPOR.fluid()), MB, tx) == 0,
                    "Rotary water vapor cannot drive a turbine");
            valve.port.insert(FluidVariant.of(PetroFluids.STEAM.fluid()), 200 * MB, tx);
        }
        h.assertTrue(valve.port.getAmount() == 0, "Cancelled fill rolls back");
        var menu = valve.createMenu(1, player.getInventory(), player);
        h.assertTrue(menu instanceof SteamMenu && menu.stillValid(player) && menu.blades() == 4
                && menu.limit() == 32_000 && menu.maxEnergy() == 2_400_000_000L, "Large capacities survive menu splitting");
        supply(valve, 4_800_000);
        h.runAfterDelay(7, () -> {
            long gas = valve.port.getAmount(), stored = valve.power.getAmount();
            long used = 4_800_000 - gas / MB;
            h.assertTrue(used > 0 && stored == used * 40 / 28 && stored == other.power.getAmount(),
                    "One reservoir with exact fractional credit");
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(other.power.extract(stored, tx) == stored && valve.power.getAmount() == 0, "Spend once");
            }
            h.assertTrue(valve.power.getAmount() == stored, "Energy extraction rollback");
            var regs = level.registryAccess();
            var saved = other.saveWithoutMetadata(regs);
            other.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
            h.assertTrue(other.port.getAmount() == gas && other.power.getAmount() == stored, "Keep both tanks and JE");
            var coil = base.offset(2,4,2);
            level.setBlock(coil, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(!valve.formed() && !menu.stillValid(player) && valve.power.getCapacity() == 0,
                    "Removing a coil closes access immediately");
            level.setBlock(coil, Juganism.electromagneticCoil.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(valve.port.getAmount() == gas && valve.power.getAmount() == stored, "Repair restores access");
            var shaft = base.offset(2,1,2);
            var drops = Block.getDrops(level.getBlockState(shaft), level, shaft, level.getBlockEntity(shaft), player,
                    new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(drops.stream().filter(s -> s.is(Juganism.turbineBlade)).mapToInt(ItemStack::getCount).sum() == 2,
                    "Recover both blades on break");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void packingAValvePreservesOneReservoir(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2, 1, 2));
        var front = turbine(level, base);
        var side = (SteamPlant)level.getBlockEntity(base.offset(0, 3, 2));
        var vent = (SteamPlant)level.getBlockEntity(base.offset(2, 4, 4));
        var player = TestPlayers.survivor(h);
        supply(front, 200_000);
        h.runAfterDelay(6, () -> {
            long gas = front.port.getAmount(), water = vent.port.getAmount(), energy = side.power.getAmount();
            h.assertTrue(gas > 0 && energy > 0, "Running before removal");
            BlockPos packed = null, empty = null;
            var cargo = ItemStack.EMPTY;
            for (var target : new SteamPlant[]{front, side}) {
                var at = target.getBlockPos();
                var drops = Block.getDrops(level.getBlockState(at), level, at, target, player,
                        new ItemStack(Items.DIAMOND_PICKAXE));
                h.assertTrue(drops.size() == 1 && drops.getFirst().is(Juganism.turbineValve.asItem()), "One valve");
                var drop = drops.getFirst();
                if (drop.getMaxStackSize() == 1) {
                    packed = at;
                    cargo = drop;
                } else empty = at;
            }
            h.assertTrue(packed != null && empty != null, "Exactly one valve carries the shared tanks");
            level.setBlock(packed, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(!vent.formed() && vent.port.getAmount() == 0, "No access while open");
            level.setBlock(packed, Juganism.turbineValve.defaultBlockState(), Block.UPDATE_ALL);
            var restored = (SteamPlant)level.getBlockEntity(packed);
            restored.applyComponentsFromItemStack(cargo);
            h.assertTrue(restored.port.getAmount() == gas && vent.port.getAmount() == water
                    && restored.power.getAmount() == energy, "Carry steam, condensate and charge together");
            level.setBlock(empty, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(empty, Juganism.turbineValve.defaultBlockState(), Block.UPDATE_ALL);
            ((SteamPlant)level.getBlockEntity(empty)).applyComponentsFromItemStack(cargo.copy());
            h.assertTrue(!restored.formed() && restored.port.getAmount() == 0, "Reject a second filled valve");
            level.setBlock(empty, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(empty, Juganism.turbineValve.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(restored.port.getAmount() == gas && restored.power.getAmount() == energy, "No merging or loss");
            h.succeed();
        });
    }
}
