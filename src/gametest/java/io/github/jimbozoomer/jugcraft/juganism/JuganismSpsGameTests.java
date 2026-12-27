package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import net.minecraft.world.entity.item.ItemEntity;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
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
import net.minecraft.world.level.storage.TagValueInput;
import static io.github.jimbozoomer.jugcraft.juganism.Juganism.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.*;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismFissionGameTests.gas;
import static io.github.jimbozoomer.jugcraft.juganism.SpsPlant.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class JuganismSpsGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos CENTER = new BlockPos(5, 4, 5);
    // Independently build all six CORE faces. Dots are open, # is the rim, G is glass.
    private static final String[] FACE = {"..###..", ".#GGG#.", "#GGGGG#", "#GGGGG#", "#GGGGG#", ".#GGG#.", "..###.."};
    record Rig(SpsPlant inlet, SpsPlant outlet, SpsPlant power) {}

    static Rig place(ServerLevel world, BlockPos c) {
        for (var pos : BlockPos.betweenClosed(c.offset(-3,-3,-3), c.offset(3,3,3)))
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) {
            char part = FACE[i].charAt(j);
            if (part == '.') continue;
            var state = (part == '#' ? spsCasing : structuralGlass).defaultBlockState();
            int a = i - 3, b = j - 3;
            for (int s : new int[]{-3, 3}) {
                world.setBlockAndUpdate(c.offset(a, b, s), state);
                world.setBlockAndUpdate(c.offset(a, s, b), state);
                world.setBlockAndUpdate(c.offset(s, a, b), state);
            }
        }
        var in = c.offset(-2, -1, 3);
        var out = c.offset(2, -1, 3);
        var power = c.below(3);
        world.setBlockAndUpdate(in, spsPort.defaultBlockState());
        world.setBlockAndUpdate(out, spsPort.defaultBlockState().setValue(LIT, true));
        world.setBlockAndUpdate(power, spsPort.defaultBlockState());
        world.setBlockAndUpdate(power.above(), superchargedCoil.defaultBlockState().setValue(FACING, Direction.UP));
        return new Rig((SpsPlant)world.getBlockEntity(in), (SpsPlant)world.getBlockEntity(out),
                (SpsPlant)world.getBlockEntity(power));
    }
    static long supply(Rig rig, int mb, long je) {
        try (var tx = Transaction.openOuter()) {
            if (mb > 0 && rig.inlet.port.insert(gas("polonium"), mb * MB, tx) != mb * MB)
                throw new AssertionError("SPS charge did not fit");
            long n = rig.power.power.insert(je, tx);
            tx.commit();
            return n;
        }
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void coilAndWindowChecks(GameTestHelper h) {
        var world = h.getLevel();
        var c = h.absolutePos(CENTER);
        var rig = place(world, c);
        var main = rig.inlet.resolve();
        if (!JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(main == null && supply(rig, 0, COST) == 0, "Hidden SPS refuses JE");
            h.succeed();
            return;
        }
        h.assertTrue(main != null && main == rig.outlet.resolve() && main == rig.power.resolve()
                && main.coils() == 1, "One shared account from an off-center inlet");
        h.assertTrue(!rig.inlet.power.supportsInsertion() && rig.power.power.supportsInsertion(), "Coil required");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(rig.outlet.port.insert(gas("antimatter"), MB, tx) == 0
                    && rig.inlet.port.insert(gas("steam"), MB, tx) == 0
                    && rig.inlet.port.insert(gas("polonium"), MB, tx) == MB
                    && rig.power.power.insert(COST, tx) == COST, "Only polonium at inlets");
        }
        h.assertTrue(rig.inlet.port.getAmount() == 0 && main.energy() == 0, "Rollback both transfers");
        var cached = rig.power.power;
        world.setBlockAndUpdate(c.below(2), Blocks.AIR.defaultBlockState());
        h.assertTrue(!cached.supportsInsertion() && rig.inlet.resolve() == null, "Disconnected power");
        world.setBlockAndUpdate(c.below(2), superchargedCoil.defaultBlockState().setValue(FACING, Direction.SOUTH));
        h.assertTrue(rig.inlet.resolve() == null, "Reject outward coil");
        world.setBlockAndUpdate(c.below(2), Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(c.below(2), superchargedCoil.defaultBlockState());
        h.assertTrue(cached.supportsInsertion(), "Reconnected coil");
        world.setBlockAndUpdate(c.offset(3,3,0), structuralGlass.defaultBlockState());
        h.assertTrue(!cached.supportsInsertion(), "Solid rim required");
        world.setBlockAndUpdate(c.offset(3,3,0), spsCasing.defaultBlockState());
        h.assertTrue(rig.power.resolve() == main, "Reformed from floor port");
        world.removeBlock(c.north(3), false);
        h.assertTrue(rig.outlet.resolve() == null && rig.inlet.port.getCapacity() == 0, "Open panel");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void paymentAndPortPersistence(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var rig = place(world, h.absolutePos(CENTER));
        var main = rig.power.resolve();
        h.assertTrue(supply(rig, 2000, 999 * COST + 127) == 999 * COST + 127, "Partial power");
        main.tick(world);
        h.assertTrue(main.progress() == 999 && main.energy() == 127 && rig.inlet.port.getAmount() == 1001 * MB
                && rig.outlet.port.getAmount() == 0, "Whole work units and a JE remainder");
        var reg = world.registryAccess();
        var saved = main.saveWithoutMetadata(reg);
        main.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        h.assertTrue(main.progress() == 999 && main.energy() == 127, "Save partial payment");
        var player = TestPlayers.survivor(h);
        var at = main.getBlockPos();
        var state = main.getBlockState();
        var drops = Block.getDrops(state, world, at, main, player, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().getMaxStackSize() == 1
                && drops.getFirst().has(spsContents), "Single packed port");
        world.removeBlock(at, false);
        h.assertTrue(rig.outlet.port.getCapacity() == 0, "Disabled until rebuilt");
        world.setBlockAndUpdate(at, state);
        var restored = (SpsPlant)world.getBlockEntity(at);
        restored.applyComponentsFromItemStack(drops.getFirst());
        var after = new Rig(main == rig.inlet ? restored : rig.inlet, main == rig.outlet ? restored : rig.outlet,
                main == rig.power ? restored : rig.power);
        h.assertTrue(supply(after, 0, COST - 127) == COST - 127, "Finish one");
        restored.tick(world);
        h.assertTrue(restored.progress() == 0 && restored.energy() == 0 && after.inlet.port.getAmount() == 1000 * MB
                && after.outlet.port.getAmount() == MB, "A single mB after one billion JE");
        var packed = new ItemStack(spsPort);
        packed.set(spsContents, new SpsPlant.Contents(MB, 1000 * MB, 999, COST));
        restored.applyComponentsFromItemStack(packed);
        restored.tick(world);
        h.assertTrue(restored.progress() == 999 && restored.energy() == COST && after.inlet.port.getAmount() == MB,
                "Output full, keep payment");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(after.outlet.port.extract(gas("antimatter"), MB, tx) == MB, "Make room");
            tx.commit();
        }
        restored.tick(world);
        h.assertTrue(restored.progress() == 0 && restored.energy() == 0 && after.outlet.port.getAmount() == 1000 * MB,
                "Resume after draining");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void energyLinkHonorsBlockageAndConservesCharge(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        var player = TestPlayers.survivor(h);
        var tablet = item("energy_tablet");
        var alloy = item("reinforced_alloy");
        Chargeable.charge(tablet, 200_000);
        var stack = craft(h, alloy, tablet, ItemStack.EMPTY, alloy, item("steel_casing"), new ItemStack(Items.DIAMOND),
                alloy, tablet.copy(), ItemStack.EMPTY);
        h.assertTrue(stack.is(laser.asItem()) && Chargeable.energy(stack) == 400_000, "Both ingredient tablets");
        world.setBlockAndUpdate(at, laser.defaultBlockState().setValue(FACING, Direction.EAST));
        var cell = (WorkshopLaser.Cell)world.getBlockEntity(at);
        cell.applyComponentsFromItemStack(stack);
        world.setBlockAndUpdate(at.east(4), CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.NORTH));
        var cube = (EnergyCubeEntity)world.getBlockEntity(at.east(4));
        world.setBlockAndUpdate(at.east(2), Blocks.GLASS.defaultBlockState());
        cell.send(world);
        h.assertTrue(cube.energy().getAmount() == 0 && cell.energy.getAmount() == 400_000, "Clear line required");
        world.removeBlock(at.east(2), false);
        cell.send(world);
        long moved = cube.energy().getAmount();
        h.assertTrue(moved == Math.min(WorkshopLaser.RATE, CUBES.getFirst().rate)
                && cell.energy.getAmount() + moved == 400_000, "JE delivered once, respect receiver limit");
        var drops = Block.getDrops(cell.getBlockState(), world, at, cell, player, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(Chargeable.energy(drops.getFirst()) + moved == 400_000, "Preserve charge on removal");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void crystallizeAndCraftFinalDrive(GameTestHelper h) {
        if (!JugcraftConfig.isFeatureEnabled("uranium")) { h.succeed(); return; }
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        world.setBlockAndUpdate(pos, crystallizer.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
        var machine = (SlurryEntity)world.getBlockEntity(pos);
        machine.energy().setAmount(400_000);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(machine.port(Direction.WEST).insert(gas("antimatter"), 1000 * MB, tx) == 1000 * MB, "Accept SPS output");
            tx.commit();
        }
        for (int i = 0; i < 200; i++) machine.tick(world, machine.getBlockState());
        var pellet = machine.getItem(2);
        h.assertTrue(pellet.is(item("antimatter_pellet").getItem()) && pellet.getCount() == 1, "One pellet");
        var q = item("polonium_pellet");
        var d = item("qio_drive_time_dilating");
        var drive = craft(h, q, d, q, d, pellet, d, q, d, q);
        h.assertTrue(drive.is(item("qio_drive_supermassive").getItem()), "Final drive");
        var cu = new ItemStack(Items.COPPER_INGOT);
        var circuit = item("ultimate_circuit");
        var light = item("laser");
        Chargeable.charge(light, 1);
        h.assertTrue(craft(h, cu, cu, cu, circuit, light, circuit, q, q, q).isEmpty(), "Empty before crafting");
        Chargeable.drain(light, 1);
        h.assertTrue(craft(h, cu, cu, cu, circuit, light, circuit, q, q, q).is(superchargedCoil.asItem()), "Coil recipe");
        h.succeed();
    }

    static SlurryEntity setupSynthesis(ServerLevel world, BlockPos pos) {
        world.setBlockAndUpdate(pos, synthesizer.defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH));
        var machine = (SlurryEntity)world.getBlockEntity(pos);
        machine.energy().setAmount(1_000_000_000);
        try (var tx = Transaction.openOuter()) {
            if (machine.port(Direction.WEST).insert(gas("antimatter"), 7 * MB, tx) != 7 * MB)
                throw new AssertionError("Missing antimatter input");
            tx.commit();
        }
        machine.setItem(2, new ItemStack(Items.COAL, 2));
        return machine;
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void synthesisRespectsOutputAndIdentity(GameTestHelper h) {
        var step = SlurryBlock.Step.NUCLEOSYNTHESIZING;
        var recipes = SlurryRecipes.jobs(step);
        h.assertTrue(recipes.size() == 22, "Expected the 21 CORE recipes and MM UU-Matter");
        if (!JugcraftConfig.isFeatureEnabled("uranium")) {
            h.assertTrue(recipes.stream().noneMatch(SlurryRecipes.Job::enabled), "Hide all synthesis recipes");
            h.succeed();
            return;
        }
        for (var job : recipes) {
            if (!job.enabled()) continue;
            boolean found = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                    .anyMatch(i -> job.accepts().test(i.getDefaultInstance()));
            h.assertTrue(found, "No input for " + job.id());
        }
        var world = h.getLevel();
        var machine = setupSynthesis(world, h.absolutePos(CENTER));
        var named = new ItemStack(Items.CHEST);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keep"));
        h.assertTrue(!machine.canPlaceItem(2, named) && machine.canPlaceItem(2, new ItemStack(Items.CHEST)), "Protect custom items");
        machine.setItem(3, new ItemStack(Items.DIAMOND, 64));
        machine.tick(world, machine.getBlockState());
        h.assertTrue(machine.energy().getAmount() == 1_000_000_000, "Full output should pause for free");
        machine.setItem(3, ItemStack.EMPTY);
        for (int i = 0; i < 377; i++) machine.tick(world, machine.getBlockState());
        var reg = world.registryAccess();
        var saved = machine.saveWithoutMetadata(reg);
        machine.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        var menu = (SlurryMenu)machine.createMenu(1, TestPlayers.survivor(h).getInventory());
        h.assertTrue(menu.progress() == 377 && menu.energy() == 962_300_000 && menu.amount(0) == 7
                && menu.baseCost() == 100_000 && menu.capacity() == 1_000_000_000, "High JE and saved work");
        for (int i = 377; i < 999; i++) machine.tick(world, machine.getBlockState());
        h.assertTrue(machine.getItem(3).isEmpty() && menu.amount(0) == 7, "No partial output or early withdrawal");
        machine.tick(world, machine.getBlockState());
        h.assertTrue(machine.getItem(3).is(Items.DIAMOND) && machine.getItem(3).getCount() == 1
                && machine.getItem(2).getCount() == 1 && menu.amount(0) == 3 && menu.energy() == 900_000_000, "One conversion");
        machine.tick(world, machine.getBlockState());
        h.assertTrue(menu.energy() == 900_000_000, "Stop on insufficient gas");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void chargedWorkshopOptics(GameTestHelper h) {
        var steel = item("steel_ingot");
        var cube = item("basic_energy_cube");
        Chargeable.charge(cube, 3_999_999);
        var amp = craft(h, steel, steel, steel, steel, cube, new ItemStack(Items.DIAMOND), steel, steel, steel);
        h.assertTrue(amp.is(amplifier.asItem()) && Chargeable.energy(amp) == 3_999_999, "Amplifier inherits charge");
        var empty = ItemStack.EMPTY;
        var barrel = item("personal_barrel");
        var beam = craft(h, barrel, empty, empty, amp, empty, empty, empty, empty, empty);
        h.assertTrue(beam.is(tractor.asItem()) && Chargeable.energy(beam) == 3_999_999, "Tractor inherits charge");
        barrel.set(personalOwner, java.util.UUID.randomUUID());
        h.assertTrue(craft(h, barrel, empty, empty, amp, empty, empty, empty, empty, empty).isEmpty(), "Locked donor");
        barrel.remove(personalOwner);
        barrel.set(net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(steel)));
        h.assertTrue(craft(h, barrel, empty, empty, amp, empty, empty, empty, empty, empty).isEmpty(), "Stocked donor");
        var player = TestPlayers.survivor(h);
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        world.setBlockAndUpdate(at, tractor.defaultBlockState());
        var relay = (WorkshopLaser.Cell)world.getBlockEntity(at);
        Chargeable.charge(beam, 5_000_000_000L);
        relay.applyComponentsFromItemStack(beam);
        var drops = Block.getDrops(relay.getBlockState(), world, at, relay, player, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(Chargeable.energy(drops.getFirst()) == 5_000_000_000L, "Long JE survives harvesting");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 65)
    public void amplifyAroundCornerAndFinishPartialPulse(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(CENTER);
        world.setBlockAndUpdate(pos.west(3), laser.defaultBlockState().setValue(FACING, Direction.EAST));
        world.setBlockAndUpdate(pos, amplifier.defaultBlockState().setValue(FACING, Direction.NORTH));
        world.setBlockAndUpdate(pos.north(3), CUBES.getFirst().defaultBlockState().setValue(FACING, Direction.UP));
        var light = (WorkshopLaser.Cell)world.getBlockEntity(pos.west(3));
        var amp = (WorkshopLaser.Cell)world.getBlockEntity(pos);
        var cube = (EnergyCubeEntity)world.getBlockEntity(pos.north(3));
        h.assertTrue(io.github.jimbozoomer.jugcraft.energy.EnergyStorage.SIDED.find(world, pos, Direction.WEST) == null,
                "No direct cable charging");
        light.energy.setAmount(100_000);
        for (int i = 0; i < 9; i++) light.send(world);
        amp.send(world);
        h.assertTrue(amp.energy.getAmount() == 90_000 && cube.energy().getAmount() == 0, "Hold until pulse is ready");
        light.send(world);
        world.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        amp.send(world);
        h.assertTrue(amp.energy.getAmount() == 100_000, "Redstone inhibits release");
        world.removeBlock(pos.above(), false);
        amp.send(world);
        h.assertTrue(cube.energy().getAmount() == 4_000 && amp.energy.getAmount() == 96_000, "Receiver limits pulse");
        var reg = world.registryAccess();
        var saved = amp.saveWithoutMetadata(reg);
        amp.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        amp.send(world);
        h.assertTrue(cube.energy().getAmount() == 4_000 && amp.energy.getAmount() == 96_000,
                "Reloading the laser cannot spend the receiving cube's tick allowance twice");
        // The amplifier wakes itself on scheduled ticks until the remainder has drained.
        h.runAfterDelay(36, () -> {
            h.assertTrue(cube.energy().getAmount() == 100_000 && amp.energy.getAmount() == 0, "Finish after reload");
            amp.cycle();
            h.assertTrue(amp.setting().contains("1,000,000"), "Fusion pulse");
            amp.energy.setAmount(999_999);
            amp.send(world);
            h.assertTrue(amp.energy.getAmount() == 999_999, "Hold new threshold");
            h.succeed();
        });
    }

    private static ItemEntity loose(ServerLevel world, BlockPos target, int amount) {
        var drop = new ItemEntity(world, target.getX() + .5, target.getY() + .25, target.getZ() + .5,
                new ItemStack(Items.DIAMOND, amount));
        drop.setNoPickUpDelay();
        world.addFreshEntity(drop);
        return drop;
    }

    @GameTest(structure = ROOM)
    public void tractorBeamHonorsReservationsAndStock(GameTestHelper h) {
        var world = h.getLevel();
        var at = h.absolutePos(CENTER);
        var player = TestPlayers.survivor(h);
        world.setBlockAndUpdate(at, tractor.defaultBlockState().setValue(FACING, Direction.EAST));
        world.setBlockAndUpdate(at.west(), Blocks.BARREL.defaultBlockState());
        var beam = (WorkshopLaser.Cell)world.getBlockEntity(at);
        var store = (net.minecraft.world.Container)world.getBlockEntity(at.west());
        for (int i = 1; i < store.getContainerSize(); i++) store.setItem(i, new ItemStack(Items.STONE, 64));
        store.setItem(0, new ItemStack(Items.DIAMOND, 61));
        var reserved = loose(world, at.east(), 12);
        reserved.setTarget(player.getUUID());
        var delayed = loose(world, at.east(), 15);
        delayed.setPickUpDelay(40);
        world.setBlockAndUpdate(at.east(3), Blocks.GLASS.defaultBlockState());
        var blocked = loose(world, at.east(4), 10);
        var reachable = loose(world, at.east(2), 8);
        beam.energy.setAmount(249);
        beam.send(world);
        h.assertTrue(store.getItem(0).getCount() == 61, "Minimum pickup cost");
        beam.energy.setAmount(600);
        beam.send(world);
        h.assertTrue(store.getItem(0).getCount() == 64 && reachable.getItem().getCount() == 5
                && beam.energy.getAmount() == 350, "Insert just the space available");
        h.assertTrue(delayed.getItem().getCount() == 15 && reserved.getItem().getCount() == 12
                && blocked.getItem().getCount() == 10, "Keep reservations and walls");
        beam.send(world);
        h.assertTrue(beam.energy.getAmount() == 350, "No double debit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void laserClaimEdge(GameTestHelper h) {
        var world = h.getLevel();
        var center = h.absolutePos(CENTER);
        var at = center.offset(15 - (center.getX() & 15), 40, 0);
        var land = LandRegistry.get(world.getServer());
        var key = LandRegistry.keyOf(at.east());
        var book = Ledger.get(world.getServer()).book();
        var owner = TestPlayers.mock(h);
        var original = world.getBlockState(at);
        var other = world.getBlockState(at.east());
        h.assertTrue(original.isAir() && other.isAir(), "Empty border fixture");
        try {
            land.assign(book, key, book.account(owner.getUUID(), "OpticsOwner"), 0);
            world.setBlockAndUpdate(at, laser.defaultBlockState().setValue(FACING, Direction.EAST));
            world.setBlockAndUpdate(at.east(), amplifier.defaultBlockState().setValue(FACING, Direction.NORTH));
            var cell = (WorkshopLaser.Cell)world.getBlockEntity(at);
            cell.energy.setAmount(100_000);
            cell.send(world);
            h.assertTrue(cell.energy.getAmount() == 100_000, "No energy across claims");
        } finally {
            world.setBlockAndUpdate(at, original);
            world.setBlockAndUpdate(at.east(), other);
            land.abandon(owner, book, key, true, 0);
        }
        h.succeed();
    }
}
