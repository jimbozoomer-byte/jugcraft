package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpEntity.Status;
import static io.github.jimbozoomer.jugcraft.juganism.PumpStock.MB;
import java.util.List;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import io.github.jimbozoomer.jugcraft.fluid.FluidNetworks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.juganism.IndustrialPumpBlock.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;


public final class JuganismPumpGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(6, 3, 6);

    private static IndustrialPumpEntity build(GameTestHelper h, boolean digital) {
        return build(h, digital, TestPlayers.survivor(h), Direction.NORTH);
    }
    private static IndustrialPumpEntity build(GameTestHelper h, boolean digital, ServerPlayer owner, Direction facing) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var machine = digital ? Juganism.digitalPump : Juganism.industrialPump;
        var state = machine.defaultBlockState().setValue(HORIZONTAL_FACING, facing);
        world.setBlockAndUpdate(pos, state);
        owner.snapTo(Vec3.atBottomCenterOf(pos.relative(facing, 3)));
        machine.setPlacedBy(world, pos, state, owner, new ItemStack(machine));
        var unit = (IndustrialPumpEntity)world.getBlockEntity(pos);
        unit.energy().setAmount(16_000_000);
        return unit;
    }
    private static BlockPos pipe(GameTestHelper h, IndustrialPumpEntity unit, int tier, int source) {
        var first = unit.getBlockPos().south().east(2);
        var line = Juganism.PIPES.get(tier - 1).defaultBlockState();
        h.getLevel().setBlockAndUpdate(first, line);
        h.getLevel().setBlockAndUpdate(first.east(), line.setValue(MechanicalPipe.SOURCE, source));
        return first.east();
    }
    private static long amount(IndustrialPumpEntity unit) {
        return (unit.stock.capacity - unit.stock.room()) / MB;
    }

    @GameTest(structure = ROOM)
    public void wetPipeAndMetering(GameTestHelper h) {
        var world = h.getLevel();
        var unit = build(h, false);
        var nozzle = pipe(h, unit, 4, 0);
        world.setBlockAndUpdate(nozzle.below(), Blocks.WATER.defaultBlockState());
        unit.run(world);
        h.assertTrue(unit.status == Status.DRY && amount(unit) == 0, "Adjacent water is not an intake " + unit.status);
        var block = (MechanicalPipe)world.getBlockState(nozzle).getBlock();
        h.assertTrue(block.placeLiquid(world, nozzle, world.getBlockState(nozzle), Fluids.WATER.getSource(false)), "Immerse");
        unit.energy().setAmount(31_999);
        unit.run(world);
        h.assertTrue(unit.status == Status.NO_POWER && amount(unit) == 0, "Short energy leaves the source alone");
        unit.energy().setAmount(32_000);
        unit.run(world);
        h.assertTrue(unit.status == Status.RUNNING && amount(unit) == 16_000 && unit.energy().getAmount() == 0
                && world.getFluidState(nozzle).isSource(), "Meter one tick of renewable water " + unit.status);
        h.assertTrue(block.pickupBlock(null, world, nozzle, world.getBlockState(nozzle)).is(Items.WATER_BUCKET)
                && world.getFluidState(nozzle).isEmpty(), "Get the source back once");
        unit.run(world);
        h.assertTrue(unit.status == Status.LOST && amount(unit) == 16_000, "Source lost");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void narrowAndJoinedLines(GameTestHelper h) {
        var world = h.getLevel();
        var unit = build(h, false);
        var nozzle = pipe(h, unit, 4, 1);
        world.setBlockAndUpdate(nozzle.west(), Juganism.PIPES.getFirst().defaultBlockState());
        unit.run(world);
        h.assertTrue(unit.status == Status.SLOW && amount(unit) == 250 && unit.energy().getAmount() == 15_999_500,
                "Slowest pipe and proportional power");
        for (int x = -2; x <= 2; x++)
            world.setBlockAndUpdate(unit.getBlockPos().offset(x, 0, 2), Juganism.PIPES.getLast().defaultBlockState());
        world.setBlockAndUpdate(unit.getBlockPos().west(2).south(), Juganism.PIPES.getLast().defaultBlockState());
        unit.run(world);
        h.assertTrue(unit.status == Status.SHARED && amount(unit) == 250, "No recirculation " + unit.status);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void lavaAndStabilizer(GameTestHelper h) {
        var world = h.getLevel();
        var unit = build(h, false);
        var nozzle = pipe(h, unit, 4, 2);
        var neighbor = nozzle.south();
        world.setBlockAndUpdate(neighbor, Blocks.LAVA.defaultBlockState());
        unit.setItem(STABILIZER, new ItemStack(Juganism.sourceStabilizer));
        unit.setItem(ECONOMY, new ItemStack(Juganism.energyUpgrade, 8));
        unit.run(world);
        h.assertTrue(amount(unit) == 12_000 && unit.energy().getAmount() == 15_400_000
                && world.getFluidState(nozzle).isSource(), "Even max economy pays 50 JE/mB " + unit.status);
        unit.removeItemNoUpdate(STABILIZER);
        unit.run(world);
        h.assertTrue(amount(unit) == 14_000 && world.getBlockState(nozzle).is(Juganism.PIPES.getLast())
                && world.getFluidState(nozzle).isEmpty() && world.getBlockState(neighbor).isAir(),
                "Lose only the two sources " + amount(unit) + " " + unit.status);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void isotopeAndTankConflict(GameTestHelper h) {
        var world = h.getLevel();
        var unit = build(h, false);
        pipe(h, unit, 4, 1);
        unit.setItem(FILTER, new ItemStack(Juganism.filterUpgrade));
        unit.run(world);
        if (JugcraftConfig.isFeatureEnabled("tin")) {
            h.assertTrue(amount(unit) == 120 && unit.stock.selected().variant.getFluid() == PetroFluids.HEAVY_WATER.source(),
                    "Separate 120 mB of heavy water");
            unit.removeItemNoUpdate(FILTER);
            unit.run(world);
            h.assertTrue(unit.status == Status.CHANGE && amount(unit) == 120, "Never mix tank types");
        } else h.assertTrue(unit.status == Status.NO_TIN && amount(unit) == 0, "Optional isotope disabled");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void volumeCursorIsCompleteAndOrdered(GameTestHelper h) {
        for (int radius : new int[]{1, 2, 10, 32}) for (int y : new int[]{-8, 2, 7}) {
            var base = new BlockPos(-15, y, 33);
            var cursor = new PumpSources();
            var unique = new java.util.HashSet<BlockPos>();
            var at = new BlockPos.MutableBlockPos();
            int distance = -1;
            while (cursor.advance(base, radius, -2, 4, at)) {
                int r = Math.max(Math.abs(at.getX() - base.getX()), Math.abs(at.getZ() - base.getZ()));
                int d = r + Math.abs(at.getY() - Math.clamp(y, -2, 4));
                h.assertTrue(r <= radius && at.getY() >= -2 && at.getY() <= 4 && d >= distance
                        && unique.add(at.immutable()), "No repeats or skips " + at);
                distance = d;
            }
            h.assertTrue(unique.size() == (2 * radius + 1) * (2 * radius + 1) * 7, "Complete volume");
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void digitalDrawAndDrain(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var unit = build(h, true, player, Direction.NORTH);
        var pos = unit.getBlockPos();
        unit.low = unit.high = pos.getY() - 1;
        unit.radius = 2;
        var water = pos.below();
        var lava = water.west(2);
        world.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        world.setBlockAndUpdate(lava, Blocks.LAVA.defaultBlockState());
        world.setBlockAndUpdate(water.east(3), Blocks.WATER.defaultBlockState());
        unit.run(world);
        h.assertTrue(unit.status == Status.STOPPED && amount(unit) == 0 && !unit.exporting, "Safe by default");
        var menu = (IndustrialPumpMenu)unit.createMenu(5, player.getInventory());
        h.assertTrue(menu.clickMenuButton(player, IndustrialPumpMenu.BEGIN)
                && !menu.clickMenuButton(player, IndustrialPumpMenu.ZONE + 1), "Lock bounds");
        unit.energy().setAmount(2_666);
        unit.run(world);
        h.assertTrue(unit.status == Status.NO_POWER && world.getFluidState(water).isSource(), "Not free");
        unit.energy().setAmount(34_667);
        unit.run(world);
        h.assertTrue(amount(unit) == 2000 && unit.energy().getAmount() == 0 && world.getBlockState(water).isAir()
                && world.getBlockState(lava).isAir() && world.getFluidState(water.east(3)).isSource(),
                "Exact mixed-fluid bill " + unit.status + " " + unit.energy().getAmount() + " left");
        var outlet = FluidStorage.SIDED.find(world, pos.above().south(), Direction.SOUTH);
        h.assertTrue(outlet == unit.stock.selected() && menu.type(0) == Fluids.WATER && menu.type(1) == Fluids.LAVA,
                "Nearest first and output at the back");
        h.assertTrue(menu.clickMenuButton(player, IndustrialPumpMenu.SELECT + 1) && menu.type(0) == Fluids.LAVA,
                "Select second tank");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(outlet.extract(FluidVariant.of(Fluids.WATER), MB, tx) == 0, "Earlier outlet handle cannot extract");
            h.assertTrue(unit.stock.selected().extract(FluidVariant.of(Fluids.LAVA), 1000 * MB, tx) == 1000 * MB, "Drain tank");
            tx.commit();
        }
        h.assertTrue(menu.type(0) == Fluids.WATER && amount(unit) == 1000, "Next tank promoted");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void filterScopeAndOwnership(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var unit = build(h, true, player, Direction.WEST);
        var menu = (IndustrialPumpMenu)unit.createMenu(3, player.getInventory());
        var pos = unit.getBlockPos().below();
        unit.radius = 2;
        unit.low = unit.high = pos.getY();
        menu.setCarried(new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(menu.clickMenuButton(player, IndustrialPumpMenu.FILTER_SLOT)
                && menu.getCarried().is(Items.WATER_BUCKET) && menu.sample(0) == Fluids.WATER, "Ghost filter");
        h.assertTrue(!menu.clickMenuButton(TestPlayers.survivor(h), IndustrialPumpMenu.BEGIN), "Owner only");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, IndustrialPumpMenu.BEGIN);
        world.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        world.setBlockAndUpdate(pos.west(2), Blocks.LAVA.defaultBlockState());
        unit.run(world);
        h.assertTrue(DrainZone.draining(world, pos, Fluids.WATER) && !DrainZone.draining(world, pos.above(), Fluids.WATER)
                && !DrainZone.draining(world, pos.east(3), Fluids.WATER) && !DrainZone.draining(world, pos, Fluids.LAVA)
                && amount(unit) == 1000 && world.getFluidState(pos.west(2)).isSource(), "Only matching water");
        menu.clickMenuButton(player, IndustrialPumpMenu.BEGIN);
        h.assertTrue(!DrainZone.draining(world, pos, Fluids.WATER), "Stopping restores source renewal");
        menu.clickMenuButton(player, IndustrialPumpMenu.INVERSE);
        menu.clickMenuButton(player, IndustrialPumpMenu.BEGIN);
        unit.run(world);
        h.assertTrue(amount(unit) == 2000 && world.getBlockState(pos.west(2)).isAir(), "Inverse filter");
        world.destroyBlock(unit.getBlockPos().above(), true);
        h.assertTrue(!DrainZone.draining(world, pos, Fluids.LAVA) && world.getBlockState(unit.getBlockPos()).isAir(),
                "Dismantle clears the zone");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void localRenewalOnly(GameTestHelper h) {
        var world = h.getLevel();
        var unit = build(h, true);
        var inside = unit.getBlockPos().below();
        var outside = inside.south(4);
        unit.low = unit.high = inside.getY();
        unit.radius = 2;
        unit.running = true;
        unit.energy().setAmount(0);
        unit.run(world);
        for (var at : List.of(inside, outside)) {
            for (int x = -1; x <= 1; x++) {
                world.setBlockAndUpdate(at.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
                world.setBlockAndUpdate(at.offset(x, 0, -1), Blocks.STONE.defaultBlockState());
                world.setBlockAndUpdate(at.offset(x, 0, 1), Blocks.STONE.defaultBlockState());
            }
            world.setBlockAndUpdate(at.west(2), Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(at.east(2), Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(at.east(), Blocks.WATER.defaultBlockState());
            world.setBlockAndUpdate(at.west(), Blocks.WATER.defaultBlockState());
        }
        h.runAfterDelay(18, () -> {
            h.assertTrue(world.getFluidState(outside).isSource(), "Normal pool continues to renew " + world.getBlockState(outside));
            h.assertTrue(!world.getFluidState(inside).isSource() && !world.getFluidState(inside).isEmpty(),
                    "Flow continues without recreating the source " + world.getBlockState(inside));
            unit.running = false;
            unit.configure();
            world.scheduleTick(inside, world.getFluidState(inside).getType(), 1);
            h.runAfterDelay(10, () -> {
                h.assertTrue(world.getFluidState(inside).isSource(), "Renewal resumes after stop");
                h.succeed();
            });
        });
    }

    @GameTest(structure = ROOM)
    public void electricDonorCarriesItsContents(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(AT);
        var owner = TestPlayers.survivor(h);
        var state = Juganism.pump.defaultBlockState();
        world.setBlockAndUpdate(pos, state);
        var unit = (PumpEntity)world.getBlockEntity(pos);
        unit.energy().setAmount(29_000);
        unit.setItem(SPEED, new ItemStack(Juganism.speedUpgrade, 4));
        unit.setItem(FILTER, new ItemStack(Juganism.filterUpgrade));
        unit.output().variant = FluidVariant.of(Fluids.WATER);
        unit.output().amount = 8000 * MB;
        var electric = Block.getDrops(state, world, pos, unit, owner, ItemStack.EMPTY).getFirst();
        h.assertTrue(Chargeable.energy(electric) == 29_000 && electric.has(JugcraftFluids.STORED_FLUID)
                && electric.has(DataComponents.CONTAINER), "One packed electric pump");
        var u = item("ultimate_circuit");
        var q = item("quantum_entangloporter");
        var a = item("atomic_alloy");
        var t = item("ultimate_fluid_tank");
        var core = item("teleportation_core");
        var base = new ItemStack(Juganism.pump);
        var middle = craft(h, u,q,u, a,electric,a, u,t,u);
        h.assertTrue(middle.is(Juganism.industrialPump.asItem()) && Chargeable.energy(middle) == 29_000
                && middle.get(Juganism.pumpStock).getFirst().amount() == 8000 * MB, "Carry water and charge");
        h.assertTrue(craft(h, u,core,u, q,middle,q, electric,core,base).isEmpty(), "Reject spare containing cargo");
        var grid = CraftingInput.of(3,3,List.of(u,core,u, q,middle,q, base,core,base));
        var recipe = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, world).orElseThrow().value();
        var advanced = recipe.assemble(grid);
        var rest = recipe.getRemainingItems(grid).stream().filter(s -> !s.isEmpty()).toList();
        h.assertTrue(rest.size() == 1 && rest.getFirst().is(Juganism.filterUpgrade), "Return incompatible module");
        world.removeBlock(pos, false);
        var digital = build(h, true, owner, Direction.WEST);
        digital.applyComponentsFromItemStack(advanced);
        h.assertTrue(!digital.running && amount(digital) == 8000 && digital.getItem(SPEED).getCount() == 4
                && digital.getItem(FILTER).isEmpty() && digital.energy().getAmount() == 29_000, "All assets accounted for");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void allFacingConnections(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        for (var face : Direction.Plane.HORIZONTAL) for (boolean digital : new boolean[]{false, true}) {
            var unit = build(h, digital, player, face);
            var at = unit.getBlockPos();
            var back = at.relative(face.getOpposite());
            unit.stock.add(Fluids.WATER, 1000 * MB);
            var shell = unit.machine.shell();
            int energyCount = 0, outputCount = 0;
            for (int i = 0; i < shell.shape().size(); i++) {
                var pos = shell.shape().partPos(at, face, i);
                var state = world.getBlockState(pos);
                h.assertTrue(IndustrialPumpBlock.master(state, world, pos) == unit
                        && !state.getShape(world, pos).isEmpty(), "Occupied pump part " + i);
                for (var side : Direction.values()) {
                    var power = EnergyStorage.SIDED.find(world, pos, side);
                    var fluid = FluidStorage.SIDED.find(world, pos, side);
                    if (power != null) {
                        energyCount++;
                        h.assertTrue(power == unit.energy() && !pos.equals(at.above()), "Power resolves to controller");
                    }
                    if (fluid != null) {
                        outputCount++;
                        h.assertTrue(fluid == unit.stock.selected() && side == (digital ? face.getOpposite() : face.getCounterClockWise())
                                && pos.equals(digital ? back.above() : back.relative(side)), "Rotated output");
                    }
                }
            }
            h.assertTrue(energyCount == 3 && outputCount == 1, "Three JE sockets and one outlet " + face + " " + digital);
            world.removeBlock(at, false);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sideConfigurationAndBackPressure(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var unit = build(h, false, player, Direction.NORTH);
        var output = unit.getBlockPos().south().east(2);
        var input = unit.getBlockPos().south().west(2);
        var menu = (IndustrialPumpMenu)unit.createMenu(0, player.getInventory());
        menu.clickMenuButton(player, IndustrialPumpMenu.PORT);
        world.setBlockAndUpdate(input, Juganism.PIPES.getLast().defaultBlockState().setValue(MechanicalPipe.SOURCE, 1));
        world.setBlockAndUpdate(output, Juganism.FLUID_TANKS.getLast().defaultBlockState());
        unit.run(world);
        unit.run(world);
        var tank = (TankEntity)world.getBlockEntity(output);
        h.assertTrue(tank.storage.amount == 16_000 * MB && amount(unit) == 16_000, "Reversed transfer");
        menu.clickMenuButton(player, IndustrialPumpMenu.EXPORT);
        unit.stock.add(Fluids.WATER, 1_984_000 * MB);
        long power = unit.energy().getAmount();
        unit.run(world);
        h.assertTrue(amount(unit) == 2_000_000 && unit.status == Status.FULL && unit.energy().getAmount() == power,
                "No payment at capacity");
        try (var tx = Transaction.openOuter()) {
            unit.stock.selected().extract(FluidVariant.of(Fluids.WATER), unit.stock.capacity, tx);
        }
        h.assertTrue(amount(unit) == 2_000_000, "Abort extraction");
        var drop = Block.getDrops(unit.getBlockState(), world, unit.getBlockPos(), unit, player, ItemStack.EMPTY).getFirst();
        var u = item("ultimate_circuit");
        var t = item("teleportation_core");
        var q = item("quantum_entangloporter");
        var e = item("juganism_electric_pump");
        h.assertTrue(craft(h, u,t,u, q,drop,q, e,t,e).isEmpty(), "Reject overflow at a smaller tank");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void privateOutputAndReload(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var unit = build(h, true, player, Direction.WEST);
        var menu = (IndustrialPumpMenu)unit.createMenu(3, player.getInventory());
        unit.stock.add(Fluids.LAVA, 50_000 * MB);
        unit.stock.add(Fluids.WATER, 53_000 * MB);
        menu.clickMenuButton(player, IndustrialPumpMenu.EXPORT);
        menu.clickMenuButton(player, IndustrialPumpMenu.CHANNEL);
        menu.clickMenuButton(player, IndustrialPumpMenu.CHANNEL);
        menu.clickMenuButton(player, IndustrialPumpMenu.SELECT + 1);
        menu.setCarried(new ItemStack(Items.WATER_BUCKET));
        menu.clickMenuButton(player, IndustrialPumpMenu.FILTER_SLOT);
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, IndustrialPumpMenu.FILTER_SLOT);
        h.assertTrue(unit.accepts(Fluids.LAVA), "Namespace matches other vanilla liquids");
        menu.clickMenuButton(player, IndustrialPumpMenu.FILTER_SLOT);
        var tag = menu.selection(0);
        h.assertTrue(tag.startsWith("#") && unit.accepts(Fluids.WATER), "Choose a real fluid tag " + tag);
        var reg = world.registryAccess();
        var saved = unit.saveWithoutMetadata(reg);
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(tag.equals(menu.selection(0)) && unit.stock.selected().variant.getFluid() == Fluids.WATER
                && unit.frequency == 1 && unit.exporting && !unit.running, "Settings and outlet order survive reload");
        unit.run(world);
        var link = QuantumStore.get(world).link(new QuantumStore.Key(player.getUUID(), 1));
        h.assertTrue(link.liquid.amount == 32_000 * MB && link.liquid.variant.getFluid() == Fluids.WATER
                && amount(unit) == 71_000, "Move exact droplets to the selected private channel");
        var drop = Block.getDrops(unit.getBlockState(), world, unit.getBlockPos(), unit, player, ItemStack.EMPTY).getFirst();
        world.removeBlock(unit.getBlockPos(), false);
        var rebuilt = build(h, true);
        rebuilt.applyComponentsFromItemStack(drop);
        h.assertTrue(rebuilt.frequency == -1 && amount(rebuilt) == 71_000 && !rebuilt.running
                && rebuilt.rules.size() == 1 && rebuilt.stock.tank(1).amount == 50_000 * MB,
                "Move settings and both tanks without carrying a private link");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void differentPowerAndOutputChannels(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var unit = build(h, true, player, Direction.SOUTH);
        var menu = (IndustrialPumpMenu)unit.createMenu(5, player.getInventory());
        var source = QuantumStore.get(world).link(new QuantumStore.Key(player.getUUID(), 0));
        var sink = QuantumStore.get(world).link(new QuantumStore.Key(player.getUUID(), 1));
        unit.energy().setAmount(0);
        source.power.setAmount(5000);
        menu.clickMenuButton(player, IndustrialPumpMenu.POWER_LINK);
        menu.clickMenuButton(player, IndustrialPumpMenu.EXPORT);
        menu.clickMenuButton(player, IndustrialPumpMenu.CHANNEL);
        menu.clickMenuButton(player, IndustrialPumpMenu.CHANNEL);
        var water = unit.getBlockPos().below();
        unit.radius = 1;
        unit.low = unit.high = water.getY();
        world.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        menu.clickMenuButton(player, IndustrialPumpMenu.BEGIN);
        unit.run(world);
        unit.run(world);
        h.assertTrue(unit.energy().getAmount() == 2333 && source.power.getAmount() == 0
                && source.liquid.amount == 0 && sink.liquid.amount == 1000 * MB && sink.power.getAmount() == 0,
                "Power and output use independent frequencies");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void foreignSourcesAndUnloadedChunks(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var other = TestPlayers.survivor(h);
        var registry = io.github.jimbozoomer.jugcraft.finance.LandRegistry.get(world.getServer());
        var book = io.github.jimbozoomer.jugcraft.finance.Ledger.get(world.getServer()).book();
        var center = h.absolutePos(AT);
        var source = center.below();
        var key = io.github.jimbozoomer.jugcraft.finance.LandRegistry.keyOf(source);
        var far = center.offset(800_000, 0, 800_000);
        h.assertTrue(!world.hasChunkAt(far) && !PumpSources.take(world, center, owner.getUUID(), far, Fluids.LAVA, false)
                && !world.hasChunkAt(far), "Never request a chunk");
        world.setBlockAndUpdate(source, Blocks.LAVA.defaultBlockState());
        try {
            registry.assign(book, key, book.account(other.getUUID(), "OtherPump"), 0);
            h.assertTrue(!PumpSources.take(world, center, owner.getUUID(), source, Fluids.LAVA, false)
                    && world.getFluidState(source).isSource(), "Never drain another owner's pool");
        } finally {
            registry.abandon(other, book, key, true, 0);
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void eightTypesOneBudget(GameTestHelper h) {
        var unit = build(h, true);
        var world = h.getLevel();
        var target = unit.getBlockPos().below();
        unit.radius = 1;
        unit.low = unit.high = target.getY();
        unit.running = true;
        var fluids = PetroFluids.FLUIDS.values().stream().map(PetroFluids.Entry::source).limit(8).toList();
        if (fluids.size() == 8) {
            for (var fluid : fluids) unit.stock.add(fluid, MB);
            world.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
            unit.run(world);
            h.assertTrue(!unit.stock.fits(Fluids.WATER) && unit.status == Status.FULL && world.getFluidState(target).isSource(),
                    "No ninth liquid");
            unit.stock.restore(List.of());
        }
        unit.stock.add(Fluids.WATER, 999_001 * MB);
        world.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
        unit.run(world);
        h.assertTrue(unit.status == Status.FULL && amount(unit) == 999_001 && world.getFluidState(target).isSource(),
                "Require a full bucket of free space");
        h.succeed();
    }
}
