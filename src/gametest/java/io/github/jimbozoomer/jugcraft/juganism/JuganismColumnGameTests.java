package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;

public final class JuganismColumnGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    static final long MB = FluidNetworks.DROPLETS_PER_MB;

    static GasProcessEntity place(ServerPlayer player, BlockPos base, GasProcessBlock machine) {
        var world = player.level();
        var state = machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        world.setBlockAndUpdate(base, state);
        machine.setPlacedBy(world, base, state, player, new ItemStack(machine));
        return (GasProcessEntity)world.getBlockEntity(base);
    }

    static long feed(GasProcessEntity cell, String key, int amount) {
        var fluid = FluidVariant.of(PetroFluids.GASES.get(key).fluid());
        try (var tx = Transaction.openOuter()) {
            var inserted = cell.port(Direction.DOWN).insert(fluid, amount * MB, tx);
            tx.commit();
            return inserted;
        }
    }

    @GameTest(structure = ROOM)
    public void columnsRespectInputsAndPower(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(4, 3, 4));
        var world = h.getLevel();
        var machine = place(player, base, Juganism.centrifuge);
        var in = machine.port(Direction.WEST);
        var out = machine.port(Direction.SOUTH);
        h.assertTrue(world.getBlockState(base.above()).is(Juganism.centrifuge)
                && world.getBlockEntity(base.above()) == null, "One controller per column");
        h.assertTrue(in == machine.port(Direction.DOWN) && out == machine.port(Direction.EAST)
                && !out.supportsInsertion() && feed(machine, "oxygen", 10) == 0, "One-way ports");
        if (!JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(feed(machine, "nuclear_waste", 10) == 0, "Hidden line remains off");
        } else {
            h.assertTrue(feed(machine, "nuclear_waste", 25) == 25 * MB, "Column inlet");
            machine.tick(world, machine.getBlockState());
            h.assertTrue(in.getAmount() == 25 * MB && out.getAmount() == 0, "No power");
            machine.energy().setAmount(700);
            machine.tick(world, machine.getBlockState());
            h.assertTrue(in.getAmount() == 15 * MB && out.getAmount() == MB && machine.energy().getAmount() == 500,
                    "One paid batch");
            for (int i = 0; i < 4; i++) machine.tick(world, machine.getBlockState());
            h.assertTrue(in.getAmount() == 5 * MB && out.getAmount() == 2 * MB && machine.energy().getAmount() == 300
                    && out.getResource().getFluid() == PetroFluids.GASES.get("plutonium").fluid(),
                    "Keep partial input and charge only once");
        }
        world.destroyBlock(base.above(), true);
        h.assertTrue(world.getBlockState(base).isAir() && machine.isRemoved(), "Upper break removes column");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void panelNeedsSunlight(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var player = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(5, 2, 4));
        var world = h.getLevel();
        var machine = place(player, base, Juganism.activator);
        world.setBlockAndUpdate(base.above(2), Blocks.STONE.defaultBlockState());
        h.assertTrue(feed(machine, "nuclear_waste", 12) == 12 * MB, "Activator inlet");
        machine.tick(world, machine.getBlockState());
        h.assertTrue(machine.port(Direction.DOWN).getAmount() == 12 * MB, "No work under a roof");
        world.removeBlock(base.above(2), false);
        if (world.isBrightOutside() && SolarGeneratorEntity.exposed(world, base.above())) {
            machine.tick(world, machine.getBlockState());
            var result = machine.port(Direction.SOUTH);
            h.assertTrue(result.getAmount() == MB && result.getResource().getFluid() == PetroFluids.GASES.get("polonium").fluid()
                    && machine.energy().getAmount() == 0, "No JE needed");
        }
        world.destroyBlock(base, true);
        h.assertTrue(world.getBlockState(base.above()).isAir(), "Lower break clears top");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void upgradeOnlyEmptyQioDrives(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var player = TestPlayers.survivor(h);
        var rack = JuganismQioGameTests.mounted(h, player);
        var store = QioStorage.get(h.getLevel());
        var key = ItemVariant.of(Items.IRON_INGOT);
        store.open(rack.channel()).insert(key, 7);
        var p = item("plutonium_pellet");
        var core = item("teleportation_core");
        var disk = item("qio_drive_base");
        var ingredients = new ItemStack[]{p, rack.eject(0), p.copy(), disk, core, disk.copy(), p.copy(), disk.copy(), p.copy()};
        h.assertTrue(craft(h, ingredients).isEmpty(), "Never destroy stored contents in a recipe");
        h.assertTrue(rack.install(0, ingredients[1]) && store.open(rack.channel()).extract(key, 7) == 7, "Recover contents");
        ingredients[1] = rack.eject(0);
        var upgraded = craft(h, ingredients);
        h.assertTrue(upgraded.is(item("qio_drive_hyper_dense").getItem()), "Empty upgrade");
        var q = item("polonium_pellet");
        h.assertTrue(craft(h, p, upgraded, p, upgraded, q, upgraded, p, upgraded, p)
                .is(item("qio_drive_time_dilating").getItem()), "Time-Dilating Drive");
        h.assertTrue(craft(h, q, q, q, q, item("qio_dashboard"), q, q, core, q)
                .is(Juganism.portableDashboard), "Portable access");
        h.succeed();
    }
}
