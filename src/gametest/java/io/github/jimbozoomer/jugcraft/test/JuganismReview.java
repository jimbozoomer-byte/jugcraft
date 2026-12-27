package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.List;
import io.github.jimbozoomer.jugcraft.client.juganism.WorkshopScreen;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.FormulaEntity;
import io.github.jimbozoomer.jugcraft.juganism.FormulaMenu;
import io.github.jimbozoomer.jugcraft.client.juganism.FormulaScreen;
import io.github.jimbozoomer.jugcraft.juganism.GasProcessEntity;
import io.github.jimbozoomer.jugcraft.client.juganism.GasProcessScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.SlurryScreen;
import io.github.jimbozoomer.jugcraft.client.juganism.PumpScreen;
import io.github.jimbozoomer.jugcraft.juganism.SlurryEntity;
import io.github.jimbozoomer.jugcraft.juganism.PumpEntity;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import io.github.jimbozoomer.jugcraft.juganism.Juganism.Station;
import io.github.jimbozoomer.jugcraft.juganism.WorkshopEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Private test world only. Inspect the supplied skins, their active states and the real menu sync. */
public final class JuganismReview implements FabricClientGameTest {
    private static final BlockPos BASE = new BlockPos(8, 80, 8);

    private static WorkshopEntity machine(ServerLevel level, Station station, int x) {
        return machine(level, station, x, 0);
    }

    private static WorkshopEntity machine(ServerLevel level, Station station, int x, int tier) {
        BlockPos pos = BASE.east(x);
        level.setBlock(pos, station.tier(tier).defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
        return (WorkshopEntity) level.getBlockEntity(pos);
    }

    private static ItemStack sample(String name, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Jugcraft.id(name)), count);
    }

    private static void open(ClientGameTestContext context, TestSingleplayerContext world, int x, String name) {
        world.getServer().runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            var shop = (WorkshopEntity) s.overworld().getBlockEntity(BASE.east(x));
            p.openMenu(shop);
        });
        context.waitTicks(12);
        context.runOnClient(mc -> {
            if (!(mc.gui.screen() instanceof WorkshopScreen screen)) throw new AssertionError("Missing workshop screen");
            if (screen.getMenu().energy() <= 0) throw new AssertionError("Missing synced JE");
        });
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.waitTicks(2);
        context.takeScreenshot("juganism_" + name);
        if (name.equals("purifying_factory")) context.runOnClient(mc -> {
            var menu = ((WorkshopScreen)mc.gui.screen()).getMenu();
            if (menu.chemicalPercent() != 32 || menu.required(0) != 63) throw new AssertionError("Chemical cost sync");
        });
        if (name.equals("factory")) {
            context.runOnClient(mc -> {
                var menu = ((WorkshopScreen) mc.gui.screen()).getMenu();
                if (!menu.autoSort() || menu.energy() <= 65_535) throw new AssertionError("Factory sync");
                if (menu.usage() != 38 || menu.capacity() < 1_000_000)
                    throw new AssertionError("Upgrades did not synchronize with the factory");
                mc.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            });
            context.waitTicks(12);
            world.getServer().runOnServer(s -> {
                var entity = (WorkshopEntity) s.overworld().getBlockEntity(BASE.east(x));
                if (entity.autoSort()) throw new AssertionError("Sort button did not reach the server");
            });
            context.runOnClient(mc -> {
                if (((WorkshopScreen) mc.gui.screen()).getMenu().autoSort())
                    throw new AssertionError("Sort toggle did not reach the client");
            });
        }
        context.runOnClient(mc -> mc.gui.screen().onClose());
        context.waitTicks(5);
    }

    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(s -> {
            for (var preset : s.getNormalPresetList()) if (preset.preset().is(WorldPresets.FLAT)) s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()) {
            var server = world.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("fill -2 79 3 18 79 18 minecraft:stone_bricks");
            server.runCommand("fill -2 80 6 18 85 6 minecraft:polished_andesite");
            server.runCommand("fill -2 80 6 18 80 6 minecraft:polished_deepslate");
            server.runCommand("fill -2 83 6 18 83 6 minecraft:cut_copper");
            server.runCommand("tp @p 8.5 80 13.8 180 12");
            context.waitTicks(15);
            server.runOnServer(s -> {
                var level = s.overworld();
                var generator = machine(level, Station.HEAT, -2);
                var infuser = machine(level, Station.INFUSER, -1);
                level.setBlock(BASE, Juganism.universalCable.defaultBlockState(), Block.UPDATE_ALL);
                var chamber = machine(level, Station.CHAMBER, 1);
                var crusher = machine(level, Station.CRUSHER, 2);
                var smelter = machine(level, Station.SMELTER, 3);
                level.setBlock(BASE.west(3), BuiltInRegistries.BLOCK.getValue(Jugcraft.id("osmium_ore")).defaultBlockState(), 3);
                level.setBlock(BASE.west(4), BuiltInRegistries.BLOCK.getValue(Jugcraft.id("deepslate_osmium_ore")).defaultBlockState(), 3);
                for (int x = -2; x < 4; x++)
                    level.setBlock(BASE.north().east(x), Juganism.universalCable.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE.west(2).above(), Blocks.LANTERN.defaultBlockState(), 3);
                level.setBlock(BASE.east(3).above(), Blocks.LANTERN.defaultBlockState(), 3);
                generator.energy().setAmount(130_000);
                generator.setItem(0, new ItemStack(Items.COAL, 12));
                infuser.setItem(0, sample("osmium_ingot", 12));
                infuser.setItem(2, new ItemStack(Items.REDSTONE, 32));
                chamber.setItem(0, sample("raw_osmium", 48));
                crusher.setItem(0, new ItemStack(Items.OBSIDIAN, 8));
                smelter.setItem(0, sample("steel_dust", 8));
                var inventory = s.getPlayerList().getPlayers().getFirst().getInventory();
                int slot = 0;
                for (String item : new String[]{"raw_osmium", "osmium_ingot", "osmium_dust", "enriched_iron", "steel_dust",
                        "basic_circuit", "infused_alloy", "enriched_redstone", "basic_universal_cable"}) {
                    inventory.setItem(slot++, sample(item, 1));
                }
            });
            context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            context.waitTicks(34);
            context.runOnClient(mc -> {
                if (mc.level == null || !mc.level.getBlockState(BASE.west()).is(Station.INFUSER.block))
                    throw new AssertionError("Infuser did not reach the client");
            });
            context.takeScreenshot("juganism_row");
            server.runCommand("tp @p 5.8 80 10.5 -143 25");
            context.waitTicks(18);
            context.takeScreenshot("juganism_close");
            open(context, world, -1, "infuser");
            open(context, world, -2, "heat");
            server.runCommand("tp @p 9.5 80 11 180 20");
            context.waitTicks(10);
            open(context, world, 1, "chamber");
            server.runCommand("tp @p 9.0 80 11.7 180 16");
            server.runOnServer(s -> {
                var level = s.overworld();
                var stations = new Station[]{Station.SMELTER, Station.CRUSHER, Station.CHAMBER, Station.INFUSER};
                var inputs = new ItemStack[]{sample("steel_dust", 12), new ItemStack(Items.OBSIDIAN, 15),
                        sample("raw_osmium", 63), sample("osmium_ingot", 36)};
                for (int i = 0; i < stations.length; i++) {
                    var shop = machine(level, stations[i], i - 1, i + 1);
                    if (i == 3) {
                        shop.setItem(shop.workshop.speedSlot(), sample("juganism_speed_upgrade", 3));
                        shop.setItem(shop.workshop.energySlot(), sample("juganism_energy_upgrade", 7));
                    }
                    shop.energy().setAmount((3 + 2 * i) * 20_000);
                    shop.setItem(0, inputs[i]);
                    if (i == 3) shop.setItem(2, sample("enriched_redstone", 9));
                }
            });
            server.runCommand("kill @e[type=minecraft:item]");
            context.waitTicks(60);
            context.takeScreenshot("juganism_tiers");
            open(context, world, 2, "factory");
            open(context, world, -1, "smelting_factory");
            open(context, world, 0, "crushing_factory");
            open(context, world, 1, "enriching_factory");
            server.runOnServer(s -> {
                var level = s.overworld();
                var single = machine(level, Station.PURIFIER, 0);
                single.energy().setAmount(80_000);
                single.setItem(0, new ItemStack(Items.IRON_ORE, 2));
                single.setItem(2, new ItemStack(Items.FLINT, 44));
                var factory = machine(level, Station.PURIFIER, 1, 2);
                factory.setItem(factory.workshop.chemicalSlot(), sample("juganism_chemical_upgrade", 4));
                factory.energy().setAmount(82_000);
                factory.setItem(0, sample("raw_osmium", 12));
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    var side = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(
                            level, factory.getBlockPos(), Direction.NORTH);
                    side.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                            io.github.jimbozoomer.jugcraft.chemistry.PetroFluids.OXYGEN.fluid()),
                            2345 * io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB, tx);
                    tx.commit();
                }
            });
            context.waitTicks(16);
            open(context, world, 0, "purification");
            open(context, world, 1, "purifying_factory");
            server.runOnServer(s -> {
                var unit = machine(s.overworld(), Station.COMPRESSOR, 0);
                unit.energy().setAmount(20_000);
                unit.setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 2));
                unit.setItem(2, sample("osmium_block", 2));
            });
            context.waitTicks(20);
            open(context, world, 0, "compressing");
            server.runOnServer(s -> {
                var unit = machine(s.overworld(), Station.INJECTOR, 0);
                unit.energy().setAmount(160_000);
                unit.setItem(0, new ItemStack(Items.RAW_GOLD, 3));
                unit.setItem(2, sample("salt", 64));
            });
            context.waitTicks(10);
            open(context, world, 0, "injecting");
            server.runOnServer(s -> {
                var level = s.overworld();
                var combiner = machine(level, Station.COMBINER, -1);
                combiner.energy().setAmount(20_000);
                combiner.setItem(0, new ItemStack(Items.RAW_IRON, 16));
                combiner.setItem(2, new ItemStack(Items.COBBLED_DEEPSLATE, 2));
                var mill = machine(level, Station.SAWMILL, 0);
                mill.energy().setAmount(20_000);
                mill.setItem(0, new ItemStack(Items.BOOKSHELF, 2));
                mill.setItem(1, new ItemStack(Items.OAK_PLANKS, 6));
                mill.setItem(2, new ItemStack(Items.BOOK, 3));
                var saws = machine(level, Station.SAWMILL, 1, 4);
                saws.energy().setAmount(175_000);
                var pairs = machine(level, Station.COMBINER, 2, 3);
                pairs.energy().setAmount(135_000);
                pairs.setItem(2, new ItemStack(Items.COBBLESTONE, 16));
                pairs.setItem(0, new ItemStack(Items.RAW_IRON, 56));
                for (int i = 0; i < 9; i++) {
                    saws.setItem(saws.inputSlot(i), new ItemStack(Items.BOOKSHELF, 2));
                    saws.setItem(saws.outputSlot(i), new ItemStack(Items.OAK_PLANKS, 6));
                    saws.setItem(saws.outputSlot(i) + 1, new ItemStack(Items.BOOK, 3));
                }
            });
            server.runCommand("kill @e[type=minecraft:item]");
            context.waitTicks(30);
            context.takeScreenshot("juganism_recovery");
            open(context, world, -1, "combining");
            open(context, world, 0, "sawing");
            open(context, world, 1, "sawing_factory");
            open(context, world, 2, "combining_factory");
            server.runOnServer(s -> {
                var level = s.overworld();
                var state = Juganism.separator.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlock(BASE, state, Block.UPDATE_ALL);
                var cell = (io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity) level.getBlockEntity(BASE);
                cell.setItem(0, sample("juganism_speed_upgrade", 4));
                cell.setItem(1, sample("juganism_energy_upgrade", 7));
                cell.energy().setAmount(820_000);
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    cell.port(Direction.UP).insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                            net.minecraft.world.level.material.Fluids.WATER),
                            18900 * io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB, tx);
                    tx.commit();
                }
                s.getPlayerList().getPlayers().getFirst().openMenu(cell);
            });
            context.waitTicks(32);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.SeparatorScreen screen)
                        || screen.getMenu().amount(1) <= 0 || screen.getMenu().energy() < 65_536)
                    throw new AssertionError("Missing separator values");
            });
            context.takeScreenshot("juganism_separating");
            context.runOnClient(mc -> {
                var gui = (io.github.jimbozoomer.jugcraft.client.juganism.SeparatorScreen) mc.gui.screen();
                mc.gameMode.handleInventoryButtonClick(gui.getMenu().containerId, 0);
            });
            context.waitTicks(8);
            context.runOnClient(mc -> {
                var gui = (io.github.jimbozoomer.jugcraft.client.juganism.SeparatorScreen) mc.gui.screen();
                if (gui.getMenu().mode(0) != io.github.jimbozoomer.jugcraft.juganism.SeparatorEntity.Mode.EXCESS)
                    throw new AssertionError("Separator toggle not synchronized");
                gui.onClose();
            });
            context.waitTicks(8);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(BASE, Juganism.plenisher.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.SOUTH), Block.UPDATE_ALL);
                var machine = (io.github.jimbozoomer.jugcraft.juganism.PlenisherEntity)level.getBlockEntity(BASE);
                machine.energy().setAmount(28_000);
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    machine.tank().insert(FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                            7500L * io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB, tx);
                    tx.commit();
                }
                s.getPlayerList().getPlayers().getFirst().openMenu(machine);
            });
            context.waitTicks(16);
            context.takeScreenshot("juganism_plenisher");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(BASE, Juganism.liquifier.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.SOUTH), Block.UPDATE_ALL);
                var machine = (io.github.jimbozoomer.jugcraft.juganism.LiquifierEntity)level.getBlockEntity(BASE);
                machine.setItem(0, sample("juganism_speed_upgrade", 8));
                machine.setItem(1, sample("juganism_energy_upgrade", 8));
                machine.energy().setAmount(400_000);
                machine.setItem(2, new ItemStack(Items.COOKED_BEEF, 16));
                s.getPlayerList().getPlayers().getFirst().openMenu(machine);
            });
            context.waitTicks(80);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.LiquifierScreen screen)
                        || screen.getMenu().amount() < 400) throw new AssertionError("Missing paste on client");
            });
            context.takeScreenshot("juganism_liquifier");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(8);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(BASE.below(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE, Juganism.pump.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.SOUTH), Block.UPDATE_ALL);
                var pump = (PumpEntity)level.getBlockEntity(BASE);
                pump.energy().setAmount(40_000);
                s.getPlayerList().getPlayers().getFirst().openMenu(pump);
            });
            context.waitTicks(64);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof PumpScreen screen) || screen.getMenu().kind() != 1
                        || screen.getMenu().amount() < 1000) throw new AssertionError("Pump water never reached client");
            });
            context.takeScreenshot("juganism_pump");
            server.runOnServer(s -> {
                var pump = (PumpEntity)s.overworld().getBlockEntity(BASE);
                var tank = pump.output();
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    tank.extract(tank.getResource(), tank.getAmount(), tx);
                    tx.commit();
                }
                pump.setItem(2, sample("juganism_filter_upgrade", 1));
                s.getPlayerList().getPlayers().getFirst().getInventory().setItem(9, sample("gauge_dropper", 1));
            });
            context.waitTicks(32);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof PumpScreen screen) || screen.getMenu().kind() != 3
                        || !screen.getMenu().filter() || screen.getMenu().amount() < 10)
                    throw new AssertionError("Pump filter sync");
            });
            context.takeScreenshot("juganism_heavy_water");
            context.runOnClient(mc -> {
                var screen = (PumpScreen)mc.gui.screen();
                mc.gameMode.handleContainerInput(screen.getMenu().containerId, 3, 0,
                        net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
                var w = mc.getWindow();
                screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(
                        (w.getGuiScaledWidth() - 240) / 2 + 24, (w.getGuiScaledHeight() - 228) / 2 + 55,
                        new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                var screen = (PumpScreen)mc.gui.screen();
                var stored = screen.getMenu().getCarried().get(io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids.STORED_FLUID);
                if (stored == null || stored.variant().getFluid() != PetroFluids.HEAVY_WATER.source())
                    throw new AssertionError("Dropper failed client gauge click");
                mc.gameMode.handleContainerInput(screen.getMenu().containerId, 3, 0,
                        net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
                screen.onClose();
            });
            context.waitTicks(8);
            server.runOnServer(s -> s.overworld().setBlock(BASE.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL));
            var machines = List.of(Juganism.dissolution, Juganism.washer, Juganism.crystallizer, Juganism.oxidizer,
                    Juganism.reactionChamber, Juganism.pigmentExtractor, Juganism.paintingMachine);
            for (var machine : machines) {
                server.runOnServer(s -> {
                    var level = s.overworld();
                    level.setBlock(BASE, machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                            Direction.SOUTH), Block.UPDATE_ALL);
                    var cell = (SlurryEntity)level.getBlockEntity(BASE);
                    cell.setItem(0, sample("juganism_speed_upgrade", 5));
                    cell.setItem(1, sample("juganism_energy_upgrade", 8));
                    cell.energy().setAmount(800_000);
                    if (machine == Juganism.dissolution) cell.setItem(2, new ItemStack(Items.IRON_ORE, 6));
                    if (machine == Juganism.oxidizer) cell.setItem(2, sample("bio_fuel", 12));
                    if (machine == Juganism.reactionChamber) cell.setItem(2, sample("bio_fuel", 50));
                    if (machine == Juganism.pigmentExtractor) cell.setItem(2, new ItemStack(Items.CORNFLOWER, 16));
                    if (machine == Juganism.paintingMachine) cell.setItem(2, new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("minecraft:white_wool")), 16));
                    String id = machine == Juganism.paintingMachine ? "pigment_magenta" :
                            machine == Juganism.reactionChamber ? "hydrogen" :
                            machine == Juganism.dissolution ? "sulfuric_acid_vapor" :
                            machine == Juganism.washer ? "dirty_iron_slurry" : "clean_iron_slurry";
                    long mb = io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB;
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        if (machine.step.hasGasInput())
                            cell.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.GASES.get(id).fluid()), 6500 * mb, tx);
                        if (machine == Juganism.reactionChamber) cell.port(Direction.NORTH).insert(
                                FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), 7000 * mb, tx);
                        if (machine == Juganism.washer) cell.port(Direction.UP).insert(
                                FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), 10000 * mb, tx);
                        tx.commit();
                    }
                    s.getPlayerList().getPlayers().getFirst().openMenu(cell);
                });
                context.waitTicks(machine == Juganism.washer ? 38 : 76);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof SlurryScreen screen)
                            || (machine.step.hasGasInput() && screen.getMenu().amount(0) == 0)
                            || (machine.step.hasResultSlot() ? !screen.getMenu().getSlot(3).hasItem()
                            : screen.getMenu().energy() < 65_536)
                            || (machine == Juganism.crystallizer ? !screen.getMenu().getSlot(2).hasItem()
                            : machine.step.hasGasOutput() && screen.getMenu().amount(1) == 0)) throw new AssertionError("Process never reached client " + machine.step);
                });
                context.takeScreenshot("juganism_" + machine.step.name().toLowerCase(java.util.Locale.ROOT));
                context.runOnClient(mc -> ((SlurryScreen)mc.gui.screen()).onClose());
                context.waitTicks(8);
            }
            server.runOnServer(s -> {
                for (int i = 0; i < machines.size(); i++) s.overworld().setBlock(BASE.east(i-1),
                        machines.get(i).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH),
                        Block.UPDATE_ALL);
            });
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 9.5 80 13 180 14");
            context.waitTicks(22);
            context.takeScreenshot("juganism_slurry_line");
            for (var machine : List.of(Juganism.chemicalInfuser, Juganism.rotary, Juganism.pigmentMixer)) {
                boolean rotary = machine.rotary;
                server.runOnServer(s -> {
                    var level = s.overworld();
                    level.setBlock(BASE, machine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                            Direction.SOUTH), Block.UPDATE_ALL);
                    var cell = (GasProcessEntity)level.getBlockEntity(BASE);
                    cell.setItem(0, sample("juganism_speed_upgrade", 5));
                    cell.setItem(1, sample("juganism_energy_upgrade", 8));
                    cell.energy().setAmount(rotary ? 200_000 : 800_000);
                    long mb = io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB;
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        if (rotary) {
                            cell.port(Direction.EAST).insert(FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                                    7000 * mb, tx);
                        } else if (machine == Juganism.pigmentMixer) {
                            cell.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.GASES.get("pigment_red").fluid()), 7000 * mb, tx);
                            cell.port(Direction.EAST).insert(FluidVariant.of(PetroFluids.GASES.get("pigment_blue").fluid()), 7000 * mb, tx);
                        } else {
                            cell.port(Direction.WEST).insert(FluidVariant.of(PetroFluids.HYDROGEN.fluid()), 6000 * mb, tx);
                            cell.port(Direction.EAST).insert(FluidVariant.of(PetroFluids.CHLORINE.fluid()), 8000 * mb, tx);
                        }
                        tx.commit();
                    }
                    s.getPlayerList().getPlayers().getFirst().openMenu(cell);
                });
                context.waitTicks(38);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof GasProcessScreen screen)
                            || screen.getMenu().amount(rotary ? 0 : 2) <= 0 || screen.getMenu().energy() < 65_536)
                        throw new AssertionError("Missing gas tanks or energy");
                });
                context.takeScreenshot(rotary ? "juganism_rotary" : machine == Juganism.pigmentMixer ? "juganism_mixer" : "juganism_chemical_infuser");
                if (rotary) {
                    context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(
                            ((GasProcessScreen)mc.gui.screen()).getMenu().containerId, 0));
                    context.waitTicks(8);
                    context.runOnClient(mc -> {
                        if (!((GasProcessScreen)mc.gui.screen()).getMenu().condense())
                            throw new AssertionError("Rotary direction failed to sync");
                    });
                    context.takeScreenshot("juganism_condense");
                }
                context.runOnClient(mc -> ((GasProcessScreen)mc.gui.screen()).onClose());
                context.waitTicks(8);
            }
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int i = 0; i < 4; i++) {
                    level.setBlock(BASE.east(i - 1), Juganism.CUBES.get(i).defaultBlockState().setValue(
                            BlockStateProperties.FACING, i == 1 ? Direction.NORTH : Direction.SOUTH), Block.UPDATE_ALL);
                    level.setBlock(BASE.east(i - 1).above(), Juganism.CABLES.get(i).defaultBlockState(), Block.UPDATE_ALL);
                }
            });
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 9.4 80 12.3 180 10");
            context.waitTicks(20);
            context.takeScreenshot("juganism_cubes");
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(BASE.west(), Juganism.plenisher.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.SOUTH), Block.UPDATE_ALL);
                level.setBlock(BASE, Juganism.liquifier.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.SOUTH), Block.UPDATE_ALL);
                var machine = (io.github.jimbozoomer.jugcraft.juganism.LiquifierEntity)level.getBlockEntity(BASE);
                machine.energy().setAmount(40_000);
                machine.setItem(2, new ItemStack(Items.CARROT, 3));
                level.setBlock(BASE.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE.east().above(), Juganism.alarm.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE.east(2), Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE.east(2).above(), Juganism.alarm.defaultBlockState(), Block.UPDATE_ALL);
            });
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 9.0 80 11.7 180 13");
            context.waitTicks(22);
            context.takeScreenshot("juganism_utilities");
            server.runCommand("tp @p 9.0 80 14.2 180 8");
            context.waitTicks(14);
            context.takeScreenshot("juganism_utilities_room");
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int x = -1; x < 3; x++) {
                    level.setBlock(BASE.east(x).above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(BASE.east(x), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            });
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 9.4 80 12.3 180 10");
            server.runOnServer(s -> {
                var level = s.overworld();
                var goods = List.of(sample("osmium_ingot", 1), sample("infused_alloy", 1),
                        new ItemStack(Items.GOLD_BLOCK), sample("ultimate_circuit", 1));
                for (int i = 0; i < 4; i++) {
                    var pos = BASE.east(i - 1);
                    level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(pos, Juganism.BINS.get(i).defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                            .setValue(BlockStateProperties.LIT, i == 2), Block.UPDATE_ALL);
                    var port = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, Direction.UP);
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        port.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(goods.get(i)),
                                Juganism.BINS.get(i).capacity, tx);
                        tx.commit();
                    }
                }
            });
            server.runCommand("tp @p 9 80 12.2 180 16");
            context.waitTicks(24);
            context.runOnClient(mc -> {
                for (int i = 0; i < 4; i++) {
                    var bin = (io.github.jimbozoomer.jugcraft.juganism.BinEntity) mc.level.getBlockEntity(BASE.east(i - 1));
                    if (bin.count() != Juganism.BINS.get(i).capacity) throw new AssertionError("Bin count " + i);
                }
            });
            context.takeScreenshot("juganism_bins");
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int i = 0; i < 4; i++) {
                    var pos = BASE.east(i - 1);
                    level.setBlock(pos, Juganism.FLUID_TANKS.get(i).defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(pos.above(), Juganism.CHEMICAL_TANKS.get(i).defaultBlockState(), Block.UPDATE_ALL);
                    var tank = (io.github.jimbozoomer.jugcraft.juganism.TankEntity) level.getBlockEntity(pos);
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        tank.storage.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                                net.minecraft.world.level.material.Fluids.WATER), (i + 1) * tank.storage.getCapacity() / 4, tx);
                        tx.commit();
                    }
                }
            });
            server.runCommand("tp @p 9 80 12.5 180 8");
            context.waitTicks(25);
            context.runOnClient(mc -> {
                for (int i = 0; i < 4; i++) {
                    var tank = (io.github.jimbozoomer.jugcraft.juganism.TankEntity) mc.level.getBlockEntity(BASE.east(i - 1));
                    if (tank.storage.amount * 4 != tank.storage.getCapacity() * (i + 1))
                        throw new AssertionError("Tank fill " + i);
                }
            });
            context.takeScreenshot("juganism_tanks");
            server.runCommand("tp @p 7.5 81.6 12.5 -159 26");
            context.waitTicks(14);
            context.takeScreenshot("juganism_valves");
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int row = 0; row < 3; row++) {
                    var lines = switch (row) {
                        case 0 -> Juganism.TRANSPORTERS;
                        case 1 -> Juganism.PIPES;
                        default -> Juganism.TUBES;
                    };
                    var start = BASE.west(1).above(row);
                    var end = switch (row) {
                        case 0 -> Blocks.BARREL;
                        case 1 -> Juganism.FLUID_TANKS.getFirst();
                        default -> Juganism.CHEMICAL_TANKS.getFirst();
                    };
                    level.setBlock(start.west(), end.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(start.east(4), end.defaultBlockState(), Block.UPDATE_ALL);
                    for (int tier = 0; tier < 4; tier++) {
                        level.setBlock(start.east(tier), lines.get(tier).defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            });
            server.runCommand("tp @p 9 80 14 180 0");
            context.waitTicks(24);
            context.takeScreenshot("juganism_lines");
            server.runOnServer(s -> {
                for (int row = 0; row < 3; row++) for (int x = -2; x <= 3; x++)
                    s.overworld().setBlock(BASE.east(x).above(row), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            });
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int i = -4; i <= 5; i++) {
                    level.setBlock(BASE.east(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(BASE.east(i).above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(BASE.north().east(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
                var inventory = s.getPlayerList().getPlayers().getFirst().getInventory();
                int slot = 0;
                for (String part : new String[]{"solar_cell", "solar_generator", "advanced_solar_generator", "energy_tablet",
                        "basic_energy_cube", "advanced_energy_cube", "elite_energy_cube", "ultimate_energy_cube", "bio_fuel"})
                    inventory.setItem(slot++, sample(part, 1));
                var bio = machine(level, Station.BIO, -1);
                bio.setItem(0, sample("bio_fuel", 18));
                var gas = machine(level, Station.GAS, 0);
                var tank = new ItemStack(io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids.FLUID_TANK);
                tank.set(io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids.STORED_FLUID,
                        new io.github.jimbozoomer.jugcraft.fluid.StoredFluid(
                                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                                        io.github.jimbozoomer.jugcraft.chemistry.PetroFluids.METHANE.fluid()), 810_000));
                gas.setItem(0, tank);
                level.setBlock(BASE.west(2), Juganism.solar.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(BASE.east(), Juganism.universalCable.defaultBlockState(), Block.UPDATE_ALL);
                var state = Juganism.advancedSolar.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlock(BASE.east(2), state, Block.UPDATE_ALL);
                Juganism.advancedSolar.setPlacedBy(level, BASE.east(2), state, null, new ItemStack(Juganism.advancedSolar));
            });
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 8.9 80 14.5 180 2");
            context.waitTicks(30);
            context.takeScreenshot("juganism_power");
            open(context, world, -1, "bio");
            open(context, world, 0, "gas");
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 5.4 83.2 13.1 -141 31");
            context.waitTicks(15);
            context.takeScreenshot("juganism_sun");
            server.runOnServer(s -> {
                var level = s.overworld();
                var pos = BASE.east(6);
                var state = Juganism.wind.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlock(pos, state, Block.UPDATE_ALL);
                Juganism.wind.setPlacedBy(level, pos, state, null, new ItemStack(Juganism.wind));
                s.getPlayerList().getPlayers().getFirst().getInventory().setItem(1, new ItemStack(Juganism.wind));
            });
            server.runCommand("tp @p 10 82 16 -158 3");
            context.waitTicks(22);
            context.takeScreenshot("juganism_wind");
            context.waitTicks(5);
            context.takeScreenshot("juganism_wind_turn");
            server.runCommand("gamemode creative @p");
            server.runCommand("fill 3 80 10 13 85 16 minecraft:air");
            server.runCommand("tp @p 8.5 80 15.6 180 9");
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                var center = BASE.south(3);
                for (int x = 0; x <= 2; x++) for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++) {
                    int mid = (x == 1 ? 1 : 0) + (y == 1 ? 1 : 0) + (z == 0 ? 1 : 0);
                    if (mid == 3) continue;
                    var block = mid < 2 ? Juganism.dynamicTank : z == 1 ? Juganism.dynamicValve : Juganism.structuralGlass;
                    level.setBlock(center.offset(x,y,z), block.defaultBlockState(), Block.UPDATE_ALL);
                }
                level.setBlock(center.west(), Juganism.personalBarrel.defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                var state = Juganism.personalChest.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                level.setBlock(center.west(2), state, Block.UPDATE_ALL);
                Juganism.personalChest.setPlacedBy(level, center.west(2), state, player, new ItemStack(Juganism.personalChest));
                var chest = (io.github.jimbozoomer.jugcraft.juganism.PersonalStorageEntity)level.getBlockEntity(center.west(2));
                chest.setItem(0, sample("steel_casing", 12));
                chest.setItem(1, sample("infused_alloy", 32));
                chest.setItem(53, new ItemStack(Juganism.oxidizer));
            });
            context.waitTicks(20);
            context.takeScreenshot("juganism_storage");
            server.runCommand("tp @p 6.7 80 14 180 22");
            server.runOnServer(s -> {
                var chest = (io.github.jimbozoomer.jugcraft.juganism.PersonalStorageEntity)
                        s.overworld().getBlockEntity(BASE.south(3).west(2));
                s.getPlayerList().getPlayers().getFirst().openMenu(chest);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (mc.player.containerMenu.slots.size() != 90 ||
                        !mc.player.containerMenu.getSlot(53).getItem().is(Juganism.oxidizer.asItem()))
                    throw new AssertionError("Personal Chest sixth row");
            });
            context.takeScreenshot("juganism_personal");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runCommand("setblock 6 80 11 jugcraft:personal_chest[facing=south,open=true]");
            server.runCommand("setblock 7 80 11 jugcraft:personal_barrel[facing=south,open=true]");
            context.waitTicks(14);
            context.takeScreenshot("juganism_storage_open");
            server.runCommand("fill 1 80 7 14 88 17 minecraft:air");
            var controller = BASE.south(5).above();
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int x = -1; x <= 2; x++) for (int z = -3; z <= 0; z++) for (int y = -1; y <= 2; y++) {
                    var pos = controller.offset(x,y,z);
                    int edges = (x == -1 || x == 2 ? 1 : 0) + (z == -3 || z == 0 ? 1 : 0);
                    if (y >= 0 && edges == 0) continue;
                    if (y == 2 && edges == 2) {
                        var state = Juganism.advancedSolar.defaultBlockState();
                        level.setBlock(pos, state, Block.UPDATE_ALL);
                        Juganism.advancedSolar.setPlacedBy(level, pos, state, null, new ItemStack(Juganism.advancedSolar));
                    } else {
                        var block = edges == 1 && y == 1 ? Juganism.structuralGlass : Juganism.evaporationBlock;
                        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
                level.setBlock(controller.east(), Juganism.evaporationValve.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(controller, Juganism.evaporationController.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 4.5 83 20 -151 14");
            context.waitTicks(25);
            server.runOnServer(s -> {
                var valve = (io.github.jimbozoomer.jugcraft.juganism.EvaporationValveEntity)
                        s.overworld().getBlockEntity(controller.east());
                long water = 750_000L * io.github.jimbozoomer.jugcraft.fluid.FluidNetworks.DROPLETS_PER_MB;
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    if (valve.port.insert(FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), water, tx) != water)
                        throw new AssertionError("Plant feed");
                    tx.commit();
                }
            });
            context.waitTicks(25);
            context.takeScreenshot("juganism_evaporation");
            server.runCommand("tp @p 9 80 16.4 180 2");
            server.runCommand("gamemode creative @p");
            server.runCommand("kill @e[type=minecraft:item]");
            context.waitTicks(14);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (io.github.jimbozoomer.jugcraft.juganism.EvaporationEntity)s.overworld().getBlockEntity(controller)));
            context.waitTicks(70);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.EvaporationScreen screen)
                        || screen.getMenu().height() != 4 || screen.getMenu().panels() != 4
                        || screen.getMenu().amount(0) < 600_000 || screen.getMenu().amount(1) <= 0)
                    throw new AssertionError("Evaporation panel sync");
            });
            context.takeScreenshot("juganism_controller");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            var heaterPos = controller.east(3).south();
            var fuelPos = controller.south().west(2);
            server.runCommand("tp @p 9 80 19 180 4");
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(controller.south().east(), Juganism.CONDUCTORS.get(1).defaultBlockState(), Block.UPDATE_ALL);
                for (int dx : new int[]{-1, 0, 2}) {
                    level.setBlock(controller.south().east(dx), Juganism.CONDUCTORS.get(1).defaultBlockState(), Block.UPDATE_ALL);
                }
                for (var foot : List.of(fuelPos.below(), heaterPos.below()))
                    level.setBlock(foot, Juganism.evaporationBlock.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(heaterPos, Juganism.resistiveHeater.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
                level.setBlock(fuelPos, Juganism.fuelwoodHeater.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
                ((io.github.jimbozoomer.jugcraft.juganism.HeaterEntity)level.getBlockEntity(heaterPos)).energy().setAmount(40000);
                ((io.github.jimbozoomer.jugcraft.juganism.HeaterEntity)level.getBlockEntity(fuelPos))
                        .setItem(0, new ItemStack(Items.COAL, 8));
            });
            context.waitTicks(42);
            context.takeScreenshot("juganism_heaters");
            server.runCommand("tp @p 9 80 17 180 4");
            context.waitTicks(8);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (io.github.jimbozoomer.jugcraft.juganism.HeaterEntity)s.overworld().getBlockEntity(heaterPos)));
            context.waitTicks(30);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.HeaterScreen screen)
                        || !screen.getMenu().electric() || screen.getMenu().targets() != 1
                        || screen.getMenu().setting() != 100 || screen.getMenu().energy() == 0)
                    throw new AssertionError("Resistive heater sync");
                mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId, 7);
            });
            context.waitTicks(16);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.HeaterScreen screen)
                        || screen.getMenu().setting() != 200) throw new AssertionError("Heater setting packet");
            });
            context.takeScreenshot("juganism_resistive");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                    (io.github.jimbozoomer.jugcraft.juganism.HeaterEntity)s.overworld().getBlockEntity(fuelPos)));
            context.waitTicks(26);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.HeaterScreen screen)
                        || screen.getMenu().electric() || screen.getMenu().burn() <= 0 || screen.getMenu().delivered() == 0)
                    throw new AssertionError("Fuelwood heater sync");
            });
            context.takeScreenshot("juganism_fuelwood");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(heaterPos, Juganism.assemblicator.defaultBlockState(), Block.UPDATE_ALL);
                var machine = (FormulaEntity)level.getBlockEntity(heaterPos);
                machine.energy().setAmount(40000);
                machine.setItem(2, new ItemStack(Juganism.craftingFormula));
                for (int i : List.of(3,4,5,6,8,9,10,11)) machine.setItem(i, new ItemStack(Items.COBBLESTONE));
                machine.setItem(12, new ItemStack(Items.COBBLESTONE, 64));
                s.getPlayerList().getPlayers().getFirst().openMenu(machine);
            });
            context.waitTicks(15);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof FormulaScreen screen) || screen.getMenu().energy() != 40000)
                    throw new AssertionError("Assemblicator screen");
                mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId, FormulaMenu.RECORD);
            });
            context.waitTicks(10);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof FormulaScreen screen) || screen.getMenu().pattern() == null)
                    throw new AssertionError("Record a furnace");
                mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId, FormulaMenu.AUTO);
            });
            context.waitTicks(60);
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof FormulaScreen screen) || screen.getMenu().mode() != 2
                        || !screen.getMenu().getSlot(30).getItem().is(Items.FURNACE))
                    throw new AssertionError("Automatic furnace craft");
            });
            context.takeScreenshot("juganism_formula");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(heaterPos, Juganism.sorter.defaultBlockState(), Block.UPDATE_ALL);
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(9, new ItemStack(Items.APPLE, 22));
                player.getInventory().setItem(10, new ItemStack(Items.CARROT, 17));
                player.openMenu((io.github.jimbozoomer.jugcraft.juganism.SorterEntity)level.getBlockEntity(heaterPos));
            });
            context.waitTicks(16);
            context.runOnClient(mc -> {
                var menu = (io.github.jimbozoomer.jugcraft.juganism.SorterMenu)mc.player.containerMenu;
                for (int i : List.of(9, 10)) mc.gameMode.handleContainerInput(menu.containerId, i, 0,
                        net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
                for (int i : List.of(0, 0, 1, 11, 12)) mc.gameMode.handleInventoryButtonClick(menu.containerId, i);
            });
            context.waitTicks(21);
            context.runOnClient(mc -> {
                var menu = (io.github.jimbozoomer.jugcraft.juganism.SorterMenu)mc.player.containerMenu;
                if (!menu.getSlot(0).getItem().is(Items.APPLE) || !menu.getSlot(1).getItem().is(Items.CARROT)
                        || menu.getSlot(9).getItem().getCount() != 22 || !menu.eject() || !menu.roundRobin()
                        || menu.color(0) != 1 || menu.color(1) != 0) throw new AssertionError("Sorter filter sync");
            });
            context.takeScreenshot("juganism_sorter");
            context.runOnClient(mc -> mc.gui.screen().onClose());
            context.waitTicks(6);
            server.runCommand("gamemode spectator @p");
            server.runCommand("tp @p 4.5 83 20 -151 14");
            server.runCommand("fill 1 80 7 14 88 17 minecraft:air");
            server.runOnServer(s -> {
                var level = s.overworld();
                for (int x = 0; x < 4; x++) for (int z = 0; z < 4; z++) for (int y = 0; y < 3; y++) {
                    int faces = (x == 0 || x == 3 ? 1 : 0) + (z == 0 || z == 3 ? 1 : 0) + (y == 1 ? 0 : 1);
                    var pos = BASE.offset(x-1, y, z+2);
                    var wall = faces == 1 ? Juganism.structuralGlass : Juganism.inductionCasing;
                    var unit = faces > 0 ? wall : x == 1 ? Juganism.CELLS.get(z-1) : Juganism.PROVIDERS.get(z-1);
                    level.setBlock(pos, unit.defaultBlockState(), Block.UPDATE_ALL);
                }
                var port = BASE.offset(0, 1, 5);
                level.setBlock(port, Juganism.inductionPort.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(port.east(), Juganism.inductionPort.defaultBlockState()
                        .setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
                if (!(level.getBlockEntity(port) instanceof io.github.jimbozoomer.jugcraft.juganism.InductionPortEntity bus)
                        || bus.rate() != 2_304_000) throw new AssertionError("Matrix formation");
            });
            context.waitTicks(30);
            context.takeScreenshot("juganism_matrix");
            server.runCommand("fill 1 80 7 14 88 17 minecraft:air");
            server.runOnServer(s -> {
                for (int x = 0; x < 4; x++) {
                    var pos = BASE.offset(x - 1, 0, 5);
                    s.overworld().setBlock(pos, Juganism.CELLS.get(x).defaultBlockState(), Block.UPDATE_ALL);
                    s.overworld().setBlock(pos.above(), Juganism.PROVIDERS.get(x).defaultBlockState(), Block.UPDATE_ALL);
                }
            });
            server.runCommand("tp @p 7 81 19 -160 11");
            context.waitTicks(22);
            context.takeScreenshot("juganism_induction");
            server.runCommand("fill 1 80 7 14 88 17 minecraft:air");
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 4.5 80 15.5 180 6");
            context.waitTicks(6);
            var boilerBase = BASE.offset(-5, 0, 2);
            var turbineBase = boilerBase.offset(5, 0, -1);
            var heaterAt = boilerBase.offset(1, 1, 3);
            server.runOnServer(s -> {
                var level = s.overworld();
                var boiler = JuganismSteamGameTests.boiler(level, boilerBase);
                var engine = JuganismSteamGameTests.turbine(level, turbineBase);
                JuganismSteamGameTests.supply(boiler, 145000);
                JuganismSteamGameTests.supply(engine, 500000);
                for (int x = 3; x < 5; x++) level.setBlock(boilerBase.offset(x, 3, 1),
                        Juganism.TUBES.getFirst().defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(heaterAt, Juganism.resistiveHeater.defaultBlockState(), Block.UPDATE_ALL);
                var heater = (io.github.jimbozoomer.jugcraft.juganism.HeaterEntity)level.getBlockEntity(heaterAt);
                var player = s.getPlayerList().getPlayers().getFirst();
                var controls = (io.github.jimbozoomer.jugcraft.juganism.HeaterMenu)heater.createMenu(
                        7, player.getInventory(), player);
                if (!controls.clickMenuButton(player, 9)) throw new AssertionError("Heater rate adjustment");
                heater.energy().setAmount(4_000_000);
            });
            server.runCommand("gamemode spectator @p");
            server.runCommand("kill @e[type=minecraft:item]");
            server.runCommand("tp @p 5.5 84 21 -165 11");
            context.waitTicks(65);
            context.takeScreenshot("juganism_steam_line");
            server.runCommand("tp @p 10.5 82.4 17.5 180 8");
            context.waitTicks(16);
            context.takeScreenshot("juganism_rotor");
            server.runCommand("gamemode creative @p");
            for (int k = 0; k < 2; k++) {
                boolean turbine = k == 1;
                var target = turbine ? turbineBase.offset(2, 1, 4) : boilerBase.offset(1, 1, 2);
                server.runCommand(turbine ? "tp @p 10.5 80 15.5 180 6" : "tp @p 4.5 80 15.5 180 6");
                context.waitTicks(8);
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(
                        (io.github.jimbozoomer.jugcraft.juganism.SteamPlant)s.overworld().getBlockEntity(target)));
                context.waitTicks(12);
                context.runOnClient(mc -> {
                    if (!(mc.gui.screen() instanceof io.github.jimbozoomer.jugcraft.client.juganism.SteamScreen steam)
                            || steam.getMenu().turbine() != turbine || steam.getMenu().amount(0) <= 0
                            || turbine && (steam.getMenu().maxEnergy() != 2_400_000_000L || steam.getMenu().generated() <= 0)
                            || !turbine && steam.getMenu().temperature() < 373)
                        throw new AssertionError("Steam panel sync " + turbine);
                });
                context.takeScreenshot(turbine ? "juganism_industrial_turbine" : "juganism_boiler");
                context.runOnClient(mc -> mc.gui.screen().onClose());
                context.waitTicks(6);
            }
            server.runCommand("tp @p 7.5 80 15.5 176 3");
            server.runCommand("item replace entity @p armor.chest with jugcraft:hdpe_elytra");
            context.waitTicks(8);
            var previousCamera = context.computeOnClient(mc -> mc.options.getCameraType());
            try {
                context.runOnClient(mc -> {
                    var slot = net.minecraft.world.entity.EquipmentSlot.CHEST;
                    var worn = mc.player.getItemBySlot(slot);
                    if (!worn.is(sample("hdpe_elytra", 1).getItem()) ||
                            !net.minecraft.world.entity.LivingEntity.canGlideUsing(worn, slot)) {
                        throw new AssertionError("Reinforced wings did not reach the client");
                    }
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                });
                context.waitTicks(10);
                context.takeScreenshot("juganism_hdpe_wings");
            } finally {
                context.runOnClient(mc -> mc.options.setCameraType(previousCamera));
                server.runCommand("item replace entity @p armor.chest with minecraft:air");
            }
            int[] guide = context.computeOnClient(mc -> {
                var id = Jugcraft.id("handbook/en_us.json");
                try (var reader = mc.getResourceManager().getResourceOrThrow(id).openAsReader()) {
                    var chapters = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("chapters");
                    for (int i = 0; i < chapters.size(); i++) {
                        var section = chapters.get(i).getAsJsonObject();
                        if (!section.get("title").getAsString().equals("JUGANISM")) continue;
                        var pages = section.getAsJsonArray("pages");
                        if (pages.size() < 148) throw new AssertionError("Missing workshop guide pages");
                        for (var entry : pages) {
                            var page = entry.getAsJsonObject();
                            if (BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(
                                    page.get("icon").getAsString())) == Items.AIR) throw new AssertionError("Bad workshop icon");
                        }
                        return new int[] {i, pages.size()};
                    }
                } catch (Exception e) { throw new AssertionError(e); }
                throw new AssertionError("Missing JUGANISM chapter");
            });
            for (int index = 0; index < guide[1]; index++) {
                int page = index, chapter = guide[0];
                context.runOnClient(mc -> mc.gui.setScreen(new io.github.jimbozoomer.jugcraft.client.HandbookScreen(chapter, page)));
                context.waitTicks(5);
                context.takeScreenshot("juganism_guide_" + page);
            }
            context.runOnClient(mc -> mc.gui.setScreen(null));
            context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        }
    }
}
