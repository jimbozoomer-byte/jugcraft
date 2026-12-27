package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.juganism.FissionBlock.Mode;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static io.github.jimbozoomer.jugcraft.juganism.FissionPlant.MB;

public final class JuganismFissionGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos BASE = new BlockPos(1, 1, 2);

    private static FissionPlant port(ServerLevel world, BlockPos pos, Mode role) {
        world.setBlockAndUpdate(pos, fissionPort.defaultBlockState().setValue(FissionBlock.MODE, role));
        return (FissionPlant)world.getBlockEntity(pos);
    }
    record Rig(FissionPlant fuel, FissionPlant water, FissionPlant steam, FissionPlant waste) {
        void fill(int fuelMb, int waterMb) {
            insert(fuel, gas("fissile_fuel"), fuelMb * MB);
            insert(water, FluidVariant.of(Fluids.WATER), waterMb * MB);
        }
    }
    static Rig place(ServerLevel world, BlockPos base) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) for (int y = 0; y < 5; y++) {
            Block block = fissionCasing;
            if (x == 1 && z == 1 && y > 0 && y < 4) block = y == 3 ? fissionControl : fissionAssembly;
            if (x == 1 && (z == 0 || z == 2) && y > 1 && y < 4) block = structuralGlass;
            if (x != 1 && z == 1 && y == 2) block = x == 0 ? fissionLogic : structuralGlass;
            world.setBlockAndUpdate(base.offset(x, y, z), block.defaultBlockState());
        }
        return new Rig(port(world, base.offset(0, 1, 1), Mode.FUEL), port(world, base.offset(1, 1, 2), Mode.WATER),
                port(world, base.offset(2, 3, 1), Mode.STEAM), port(world, base.offset(1, 1, 0), Mode.WASTE));
    }
    static FluidVariant gas(String id) { return FluidVariant.of(PetroFluids.GASES.get(id).fluid()); }
    private static long insert(FissionPlant plant, FluidVariant resource, long amount) {
        try (var tx = Transaction.openOuter()) {
            long n = plant.port.insert(resource, amount, tx);
            tx.commit();
            return n;
        }
    }

    @GameTest(structure = ROOM)
    public void shareRateAndPreserveInterruptedInputs(GameTestHelper h) {
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var rig = place(world, base);
        var main = rig.fuel.resolve();
        if (!JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(main == null && insert(rig.fuel, gas("fissile_fuel"), MB) == 0, "Hidden line remains off");
            h.succeed();
            return;
        }
        h.assertTrue(main != null && main == rig.steam.resolve() && main == rig.waste.resolve()
                && main == rig.water.resolve(), "Four ports share one inventory");
        var player = TestPlayers.survivor(h);
        var pos = rig.water.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = rig.water.createMenu(1, player.getInventory(), player);
        h.assertTrue(menu.stillValid(player) && menu.limit() == 2 && menu.columns() == 1
                && menu.capacity(2) == 7_200_000 && menu.capacity(1) == 2_880_000, "Real wall panel");
        h.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 28), "Reject invalid controls");
        h.assertTrue(insert(rig.fuel, gas("steam"), MB) == 0 && insert(rig.steam, gas("steam"), MB) == 0,
                "Wrong inlet and locked outlet");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.fuel.port.insert(gas("fissile_fuel"), MB, tx) == MB, "Simulate inlet");
        }
        h.assertTrue(rig.fuel.port.getAmount() == 0, "Cancelled fill rolls back");
        rig.fill(6, 3456);
        main.tick(world);
        h.assertTrue(!menu.enabled() && menu.amount(0) == 6, "Manual start");
        menu.clickMenuButton(player, 2);
        menu.clickMenuButton(player, 2);
        menu.clickMenuButton(player, 0);
        world.setBlockAndUpdate(base.offset(-1, 2, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
        main.tick(world);
        h.assertTrue(menu.enabled() && menu.rate() == 2 && menu.status() == FissionPlant.Status.REDSTONE
                && menu.amount(0) == 6 && menu.flow() == 0, "Pause without spending");
        world.setBlockAndUpdate(base.offset(-1, 2, 1), Blocks.AIR.defaultBlockState());
        main.tick(world);
        h.assertTrue(menu.flow() == 2000 && menu.amount(2) == 2000 && menu.amount(3) == 2, "First batch");
        main.tick(world);
        main.tick(world);
        h.assertTrue(menu.status() == FissionPlant.Status.WATER && menu.amount(0) == 3 && menu.amount(1) == 456
                && menu.amount(2) == 3000 && menu.amount(3) == 3, "Throttle to one and pause with remainder");
        menu.clickMenuButton(player, 3);
        h.assertTrue(rig.water.mode() == Mode.STEAM && rig.water.port.getAmount() == 3000 * MB
                && rig.steam.port.getAmount() == 3000 * MB, "Cycle the clicked port only");
        world.setBlockAndUpdate(base.offset(1, 2, 2), Blocks.AIR.defaultBlockState());
        h.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, 0)
                && rig.water.port.getAmount() == 0, "Break glass seals existing handles");
        world.setBlockAndUpdate(base.offset(1, 2, 2), structuralGlass.defaultBlockState());
        h.assertTrue(rig.water.port.getAmount() == 3000 * MB, "Reseal restores access");
        h.succeed();
    }

    static SteamPlant coolantValve(ServerLevel level, BlockPos pos, boolean output) {
        level.setBlockAndUpdate(pos, boilerValve.defaultBlockState().setValue(SteamBlock.COOLANT, true)
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, output));
        return (SteamPlant)level.getBlockEntity(pos);
    }

    @GameTest(structure = ROOM, maxTicks = 220)
    public void sodiumLoopReusesOneCharge(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium") || !JugcraftConfig.isFeatureEnabled("salt")) {
            h.succeed();
            return;
        }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var rig = place(world, base);
        var player = TestPlayers.survivor(h);
        var pos = rig.water.getBlockPos();
        player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+1.5, 0, 0);
        var menu = rig.water.createMenu(1, player.getInventory(), player);
        var water = FluidVariant.of(Fluids.WATER);
        h.assertTrue(insert(rig.water, water, 1) == 1 && !menu.clickMenuButton(player, 4), "Even a droplet locks selection");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.water.port.extract(water, 1, tx) == 1, "Remove residue");
            tx.commit();
        }
        h.assertTrue(menu.clickMenuButton(player, 4) && menu.sodium() && insert(rig.water, water, MB) == 0, "Coolant selector");
        long charge = 10_000 * MB;
        h.assertTrue(insert(rig.water, gas("sodium"), charge) == charge, "Prime the loop");
        insert(rig.fuel, gas("fissile_fuel"), 7 * MB);
        var boiler = base.east(5);
        io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests.boiler(world, boiler);
        var hot = coolantValve(world, boiler.offset(0, 3, 1), false);
        var back = coolantValve(world, boiler.offset(1, 1, 2), true);
        // Relocate the water inlet to the back wall. The front wall is now the sodium return.
        world.setBlockAndUpdate(boiler.offset(1, 1, 0), boilerValve.defaultBlockState());
        var fresh = (SteamPlant)world.getBlockEntity(boiler.offset(1, 1, 0));
        var outlet = (SteamPlant)world.getBlockEntity(boiler.offset(2, 3, 1));
        h.assertTrue(fresh.formed() && hot.formed() && back.formed(), "Four boiler valves");
        var tube = TUBES.getLast().defaultBlockState();
        for (int x = 3; x <= 4; x++) world.setBlockAndUpdate(base.offset(x, 3, 1), tube);
        for (int x = 1; x <= 6; x++) world.setBlockAndUpdate(base.offset(x, 1, 3), tube);
        h.assertTrue(menu.clickMenuButton(player, 0) && !menu.clickMenuButton(player, 4), "Running lock");
        h.runAfterDelay(22, () -> {
            h.assertTrue(hot.port.getAmount() == charge && hot.port.getResource().equals(gas("superheated_sodium"))
                    && menu.amount(3) == 1 && menu.amount(0) == 6, "Dry loop, expected 10k held. Inlet " + hot.port.getAmount() / MB
                    + ", reactor " + menu.amount(0) + "/" + menu.amount(1) + "/" + menu.amount(2) + "/" + menu.amount(3)
                    + ", mode " + menu.sodium() + " " + menu.status() + ", formed " + hot.formed());
            io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests.supply(fresh, 10_000);
        });
        h.runAfterDelay(170, () -> {
            long steam = outlet.port.getAmount();
            h.assertTrue(menu.amount(3) == 7 && menu.amount(0) == 0 && menu.amount(2) == 0
                    && rig.water.port.getAmount() == charge && back.port.getAmount() == 0 && hot.port.getAmount() == 0,
                    "Seven batches recycle one charge. Waste " + menu.amount(3) + ", sodium " + menu.amount(1));
            h.assertTrue(steam > 0 && steam <= 7000 * MB && steam + fresh.port.getAmount() == 10_000 * MB,
                    "Boiler cannot create water or heat beyond the seven direct batches");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void sodiumReturnBlocksWithoutSpendingHeat(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("salt")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var inlet = io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests.boiler(world, base);
        var hot = coolantValve(world, base.offset(0, 3, 1), false);
        var back = coolantValve(world, base.offset(0, 1, 1), true);
        var master = inlet.resolve();
        long capacity = back.port.getCapacity();
        var pack = new ItemStack(boilerValve);
        pack.set(steamContents, new SteamPlant.Contents(10_000 * MB, 0, 0, 0, 100 * MB+1, capacity));
        master.applyComponentsFromItemStack(pack);
        master.resolve();
        master.tick(world);
        h.assertTrue(capacity > 0 && hot.port.getAmount() == 100 * MB+1 && back.port.getAmount() == capacity
                && master.temperature() == 300, "No heat without space to return the sodium");
        var regs = world.registryAccess();
        var save = master.saveWithoutMetadata(regs);
        master.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, regs, save));
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(back.port.extract(gas("sodium"), 51 * MB, tx) == 51 * MB, "Make room");
            tx.commit();
        }
        h.runAfterDelay(5, () -> {
            h.assertTrue(hot.port.getAmount() == 49 * MB+1 && back.port.getAmount() == capacity
                    && master.temperature() > 300 && master.temperature() < 300.13, "Transfer only 51 mB after reload");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void fullOutletsAndPacking(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var rig = place(world, base);
        var main = rig.fuel.resolve();
        rig.fill(10, 8000);
        main.toggle();
        main.adjust(1);
        main.tick(world);
        var save = main.saveWithoutMetadata(world.registryAccess());
        var full = new FissionPlant.Contents(8 * MB, 6000 * MB, 7_200_000 * MB, 16_000 * MB, false);
        var pack = new ItemStack(fissionPort);
        pack.set(fissionContents, full);
        main.applyComponentsFromItemStack(pack);
        main.resolve();
        main.toggle();
        main.tick(world);
        h.assertTrue(main.status() == FissionPlant.Status.STEAM && rig.fuel.port.getAmount() == 8 * MB,
                "No spending when steam is full");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.steam.port.extract(gas("steam"), 1000 * MB, tx) == 1000 * MB, "Drain steam");
            tx.commit();
        }
        main.tick(world);
        h.assertTrue(main.status() == FissionPlant.Status.WASTE && rig.water.port.getAmount() == 6000 * MB,
                "No spending when waste is full");
        main.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess(), save));
        h.assertTrue(main.resolve() == main && main.enabled() && main.rate() == 2 && rig.steam.port.getAmount() == 2000 * MB,
                "Placed settings and balances survive a save");
        var player = TestPlayers.survivor(h);
        ItemStack cargo = ItemStack.EMPTY;
        for (var v : new FissionPlant[]{rig.fuel, rig.water, rig.steam, rig.waste}) {
            var at = v.getBlockPos();
            var drops = Block.getDrops(world.getBlockState(at), world, at, v, player, new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(drops.size() == 1, "One drop per port");
            var drop = drops.getFirst();
            h.assertTrue(drop.has(fissionContents) == (v == main), "Only one port carries the tanks");
            if (v == main) cargo = drop;
        }
        h.assertTrue(cargo.getMaxStackSize() == 1, "Do not stack full ports");
        var pos = main.getBlockPos();
        var role = main.mode();
        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var restored = port(world, pos, role);
        restored.applyComponentsFromItemStack(cargo);
        h.assertTrue(restored.resolve() == restored && !restored.enabled() && restored.rate() == 1
                && restored.gauge(0).getAmount() == 8 * MB && restored.gauge(1).getAmount() == 6000 * MB
                && restored.gauge(2).getAmount() == 2000 * MB && restored.gauge(3).getAmount() == 2 * MB,
                "Carry all four reservoirs, require manual restart after moving");
        var second = restored == rig.water ? rig.steam : rig.water;
        second.applyComponentsFromItemStack(cargo.copy());
        h.assertTrue(restored.resolve() == null && second.resolve() == null, "Do not merge multiple loaded ports");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void turbineRunsOnPipedOutput(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var base = h.absolutePos(BASE);
        var rig = place(world, base);
        var engine = io.github.jimbozoomer.jugcraft.test.JuganismSteamGameTests.turbine(world, base.offset(5, 0, -1));
        h.assertTrue(engine.formed(), "Assemble the turbine");
        rig.fill(2, 2000);
        rig.fuel.resolve().toggle();
        world.setBlockAndUpdate(base.offset(3, 3, 1), TUBES.getFirst().defaultBlockState());
        world.setBlockAndUpdate(base.offset(4, 3, 1), TUBES.getFirst().defaultBlockState());
        h.runAfterDelay(16, () -> {
            long used = 2000 - engine.port.getAmount() / MB;
            h.assertTrue(rig.waste.port.getAmount() == 2 * MB && rig.steam.port.getAmount() == 0
                    && used > 0 && engine.power.getAmount() == used * 40 / 28,
                    "Steam must reach the turbine. Consumed " + used + ", generated " + engine.power.getAmount()
                            + ", left at outlet " + rig.steam.port.getAmount() / MB);
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void barrelKeepsRawAndClearsSpent(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(BASE);
        world.setBlockAndUpdate(pos, wasteBarrel.defaultBlockState());
        var cell = (WasteBarrel.Cell)world.getBlockEntity(pos);
        var tank = cell.storage;
        var raw = gas("nuclear_waste");
        var spent = gas("spent_nuclear_waste");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(tank.insert(gas("steam"), MB, tx) == 0 && tank.insert(raw, MB, tx) == MB, "Only waste");
            tx.commit();
        }
        wasteBarrel.tick(cell.getBlockState(), world, pos, world.getRandom());
        h.assertTrue(tank.amount == MB, "Retain useful by-product");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(tank.extract(raw, MB, tx) == MB && tank.insert(spent, 3 * MB, tx) == 3 * MB, "Spent input");
            tx.commit();
        }
        wasteBarrel.tick(cell.getBlockState(), world, pos, world.getRandom());
        var drops = Block.getDrops(cell.getBlockState(), world, pos, cell, TestPlayers.survivor(h),
                new ItemStack(Items.DIAMOND_PICKAXE));
        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(pos, wasteBarrel.defaultBlockState());
        var placed = (WasteBarrel.Cell)world.getBlockEntity(pos);
        placed.applyComponentsFromItemStack(drops.getFirst());
        h.assertTrue(placed.storage.amount == 2 * MB && placed.storage.variant.equals(spent)
                && drops.getFirst().getMaxStackSize() == 1, "Packed barrel carries exactly its remaining contents");
        h.succeed();
    }
}
