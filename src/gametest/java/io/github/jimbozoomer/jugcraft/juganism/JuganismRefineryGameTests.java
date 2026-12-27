package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;

import io.github.jimbozoomer.jugcraft.chemistry.PetroFluids;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryBlock.Part.*;
import static io.github.jimbozoomer.jugcraft.juganism.RefineryEntity.*;

public final class JuganismRefineryGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    record Rig(ServerLevel world, BlockPos base, ServerPlayer player, RefineryEntity unit,
               RefineryMenu menu, Container output) {
        BlockPos pos(int x, int y, int depth) { return base.offset(1 - x, y, depth); }
        void click(int id) {
            if (!menu.clickMenuButton(player, id)) throw new AssertionError("Command " + id);
        }
        void tick(int n) {
            for (int i = 0; i < n; i++) unit.tick(world);
            menu.broadcastChanges();
        }
        void supply(int count) {
            unit.tanks[0] = 1_000 * MB * count;
            unit.tanks[1] = 1_000 * MB * count;
            unit.tanks[2] = 200 * MB * count;
            unit.tanks[3] = 5_000 * MB * count;
        }
    }
    private Rig build(GameTestHelper h, int speed, boolean module) {
        var world = h.getLevel();
        var base = h.absolutePos(new BlockPos(10, 44, 3));
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(base.north(2)));
        for (var site : RefineryLayout.plan(Direction.NORTH, speed, module)) {
            if (!site.state().isAir()) world.setBlockAndUpdate(base.offset(site.offset()), site.state());
        }
        var barrel = base.offset(-9, 0, 1);
        world.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
        var unit = (RefineryEntity)world.getBlockEntity(base);
        unit.initialize(player, 5);
        h.assertTrue(unit.form(world) && unit.layout.accelerators == speed && unit.layout.module == module,
                "Build " + unit.layout.fault);
        unit.energy.setAmount(ENERGY);
        return new Rig(world, base, player, unit, new RefineryMenu(7, player.getInventory(), base, unit),
                (Container)world.getBlockEntity(barrel));
    }

    @GameTest(structure = ROOM)
    public void gridAndLoadedDonors(GameTestHelper h) {
        var circuit = item("ultimate_circuit");
        var alloy = item("atomic_alloy");
        var casing = item("ore_refinery_casing");
        var chamber = item("enrichment_chamber");
        var cube = item("ultimate_energy_cube");
        var core = item("teleportation_core");
        var plain = craft(h, circuit, core, circuit, alloy, cube, alloy, chamber, casing, chamber);
        h.assertTrue(plain.is(CONTROLLER.block().asItem()), "Controller from nine plain parts");
        Chargeable.charge(cube, 1000);
        h.assertTrue(craft(h, circuit, core, circuit, alloy, cube, alloy, chamber, casing, chamber).isEmpty(),
                "Charged cube retained");
        var steel = item("steel_casing");
        var e = ItemStack.EMPTY;
        h.assertTrue(craft(h, e, steel, e, steel, alloy, steel, e, steel, e).getCount() == 4, "Four casings");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void exactLinesAndEnergy(GameTestHelper h) {
        var r = build(h, 0, false);
        var u = r.unit;
        r.supply(1);
        u.ore.setItem(0, new ItemStack(Items.IRON_ORE, 64));
        r.tick(1);
        h.assertTrue(u.ore.countItem(Items.IRON_ORE) == 63 && u.job.quantity() == 5 && u.job.duration() == 200
                && u.job.progress() == 1 && u.energy.getAmount() == ENERGY - 50, "Reserve the affordable part only");
        r.click(2);
        u.energy.setAmount(0);
        r.tick(9);
        h.assertTrue(u.job.progress() == 1 && u.status == Status.POWER, "Power loss pauses payment");
        u.energy.setAmount(9950);
        r.tick(199);
        h.assertTrue(r.output.countItem(Items.IRON_INGOT) == 5 && u.energy.getAmount() == 0 && u.job == null
                && r.menu.processed() == 1 && r.menu.produced() == 5 && r.menu.spent() == PRICE,
                "Exact x5 job survives a changed setting");
        for (long amount : u.tanks) h.assertTrue(amount == 0, "No extra chemical debit");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void portsAndRollback(GameTestHelper h) {
        var r = build(h, 8, false);
        var w = r.world;
        var u = r.unit;
        u.energy.setAmount(0);
        var inlet = r.pos(0, 0, 1);
        var gas = r.pos(2, 0, 2);
        var items = ItemStorage.SIDED.find(w, inlet, Direction.WEST);
        var gases = FluidStorage.SIDED.find(w, gas, Direction.SOUTH);
        var water = FluidStorage.SIDED.find(w, r.pos(3, 0, 2), Direction.SOUTH);
        var power = EnergyStorage.SIDED.find(w, r.pos(7, 0, 2), Direction.SOUTH);
        var oxygen = FluidVariant.of(PetroFluids.OXYGEN.fluid());
        var liquid = FluidVariant.of(Fluids.WATER);
        var ore = ItemVariant.of(Items.IRON_ORE);
        h.assertTrue(items != null && gases != null && water != null && power != null && !items.supportsExtraction()
                && !gases.supportsExtraction() && !power.supportsExtraction(), "Typed inputs");
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(gases.insert(oxygen, Long.MAX_VALUE, tx) == 600_000 * MB
                    && gases.insert(liquid, 1, tx) == 0 && water.insert(oxygen, 1, tx) == 0
                    && water.insert(liquid, Long.MAX_VALUE, tx) == 3_000_000 * MB, "Tank limits in droplets");
            h.assertTrue(items.insert(ItemVariant.of(Items.STONE), 1, tx) == 0
                    && items.insert(ore, Long.MAX_VALUE, tx) == 576 && power.insert(471, tx) == 471, "Nine slots");
        }
        h.assertTrue(u.ore.isEmpty() && u.energy.getAmount() == 0 && u.tanks[0] + u.tanks[3] == 0, "All inputs rolled back");
        try (var tx = Transaction.openOuter()) {
            items.insert(ore, 64, tx);
            power.insert(640_000, tx);
            gases.insert(oxygen, 64_000 * MB, tx);
            gases.insert(FluidVariant.of(PetroFluids.HYDROGEN_CHLORIDE.fluid()), 64_000 * MB, tx);
            gases.insert(FluidVariant.of(PetroFluids.SULFURIC_ACID_VAPOR.fluid()), 12_800 * MB, tx);
            water.insert(liquid, 320_000 * MB, tx);
            tx.commit();
        }
        r.tick(4);
        h.assertTrue(r.output.countItem(Items.IRON_INGOT) == 320 && u.ore.isEmpty() && u.energy.getAmount() == 0,
                "Full stack delivered in four ticks " + u.status);
        w.setBlockAndUpdate(gas, w.getBlockState(gas).cycle(RefineryBlock.MODE));
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(gases.insert(oxygen, 100, tx) == 0, "Old gas mode cannot feed");
        }
        w.removeBlock(r.pos(5, 0, 0), false);
        try (var tx = Transaction.openOuter()) {
            h.assertTrue(items.insert(ore, 9, tx) == 0 && power.insert(500, tx) == 0 && water.insert(liquid, 400, tx) == 0,
                    "Old handles cannot feed after a missing module");
        }
        r.click(RefineryMenu.CHECK);
        h.assertTrue(!r.menu.formed() && r.menu.problem().equals(r.pos(5, 0, 0)) && r.menu.fault().contains("Injection"),
                "Show wrong cell and expected part " + r.menu.fault());
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void quantumOverflow(GameTestHelper h) {
        var r = build(h, 8, true);
        var destination = JuganismQuantumGameTests.place(r.world, r.base.north(3), r.player);
        r.click(RefineryMenu.ROUTE);
        r.click(RefineryMenu.ROUTE);
        r.click(2);
        r.unit.ore.setItem(0, new ItemStack(Items.IRON_ORE, 49));
        r.tick(1);
        var stock = destination.link().items;
        h.assertTrue(r.menu.linked() && stock.amount == 64 && stock.variant.equals(ItemVariant.of(Items.IRON_INGOT))
                && r.output.countItem(Items.IRON_INGOT) == 34 && r.unit.job == null,
                "One private stack then local overflow " + stock.amount + " " + r.unit.status);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void driveAndRawOre(GameTestHelper h) {
        var r = build(h, 8, true);
        var rack = JuganismQioGameTests.mounted(h, r.player);
        r.player.snapTo(Vec3.atBottomCenterOf(r.base.north(2)));
        r.click(RefineryMenu.ROUTE);
        r.supply(2);
        r.unit.ore.setItem(0, new ItemStack(Items.RAW_IRON, 5));
        h.assertTrue(!r.menu.clickMenuButton(TestPlayers.mock(h), RefineryMenu.NEXT), "No forged channel changes");
        r.tick(4);
        var view = QioStorage.get(r.world).open(rack.channel());
        h.assertTrue(view.amount(ItemVariant.of(Items.IRON_INGOT)) == 10 && r.output.isEmpty()
                && r.unit.ore.countItem(Items.RAW_IRON) == 2 && r.menu.spent() == 30_000,
                "One three-ore batch, remainder retained " + r.unit.status);
        r.tick(1);
        h.assertTrue(r.unit.status == Status.BATCH && r.unit.tanks[2] == 200 * MB && r.unit.tanks[3] == 0,
                "Correct raw acid and water per three");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void partialOutputAndSave(GameTestHelper h) {
        var r = build(h, 8, false);
        for (int i = 0; i < r.output.getContainerSize(); i++) r.output.setItem(i, new ItemStack(Items.STONE, 64));
        r.output.setItem(0, new ItemStack(Items.GOLD_INGOT, 61));
        r.unit.ore.setItem(1, new ItemStack(Items.GOLD_ORE, 8));
        r.tick(1);
        h.assertTrue(r.unit.job == null && r.unit.status == Status.WAIT, "Strict x5 waits for gas");
        r.click(RefineryMenu.FALLBACK);
        r.tick(1);
        h.assertTrue(r.output.countItem(Items.GOLD_INGOT) == 64 && r.unit.job.quantity() == 13
                && r.unit.job.level() == 2 && r.unit.status == Status.FULL, "Store only the undelivered 13");
        var reg = r.world.registryAccess();
        var saved = r.unit.saveWithoutMetadata(reg);
        r.unit.job = null;
        r.unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved));
        r.output.setItem(0, ItemStack.EMPTY);
        r.output.setChanged();
        h.runAfterDelay(15, () -> {
            h.assertTrue(r.unit.job == null && r.output.countItem(Items.GOLD_INGOT) == 13 && r.unit.spent == 80_000
                    && r.unit.produced == 16, "Resume output exactly once " + r.unit.status + " " + r.unit.job);
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void x1AndRedstone(GameTestHelper h) {
        var r = build(h, 0, false);
        r.click(1);
        r.click(RefineryMenu.SIGNAL);
        r.unit.ore.setItem(0, new ItemStack(Items.RAW_GOLD, 7));
        r.tick(1);
        h.assertTrue(r.unit.status == Status.REDSTONE && r.unit.energy.getAmount() == ENERGY, "Signal gate");
        r.world.setBlockAndUpdate(r.base.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        r.tick(1);
        h.assertTrue(r.output.countItem(Items.GOLD_INGOT) == 7 && r.unit.energy.getAmount() == ENERGY - 70_000,
                "Instant smelting x1");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void breakAndResume(GameTestHelper h) {
        var r = build(h, 4, true);
        var unit = r.unit;
        r.supply(3);
        unit.ore.setItem(0, new ItemStack(Items.IRON_ORE, 5));
        r.click(RefineryMenu.ROUTE);
        r.click(RefineryMenu.NEXT);
        r.tick(6);
        var level = r.world;
        var pos = r.base;
        var old = unit.job;
        long stored = unit.energy.getAmount();
        var drops = net.minecraft.world.level.block.Block.getDrops(unit.getBlockState(), level, pos, unit, r.player,
                new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().has(Juganism.refinerySettings)
                && drops.getFirst().has(net.minecraft.core.component.DataComponents.CONTAINER), "One packed controller");
        level.removeBlock(pos, false);
        h.assertTrue(RefineryLayout.at(level, r.pos(0, 0, 1)) == null && !r.menu.stillValid(r.player), "No orphan ports or menu");
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var receiver = TestPlayers.survivor(h);
        receiver.snapTo(Vec3.atBottomCenterOf(pos.north(2)));
        receiver.setYRot(0);
        receiver.setItemInHand(hand, drops.getFirst());
        receiver.getMainHandItem().useOn(new net.minecraft.world.item.context.BlockPlaceContext(receiver, hand,
                receiver.getMainHandItem(), hit));
        var placed = (RefineryEntity)level.getBlockEntity(pos);
        h.assertTrue(placed != null && placed.form(level) && placed.permits(receiver) && placed.route == Route.OFF
                && placed.frequency == 0 && placed.energy.getAmount() == stored && placed.job.progress() == 6
                && placed.job.duration() == old.duration() && placed.ore.countItem(Items.IRON_ORE) == 2,
                "Paid job preserved, owner and route reset");
        for (int i = 6; i < old.duration(); i++) placed.tick(level);
        h.assertTrue(r.output.countItem(Items.IRON_INGOT) == 15 && placed.energy.getAmount() == ENERGY - 30_000,
                "Replaced controller finishes once at original price");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void flexibleBackAndStoppedJob(GameTestHelper h) {
        var r = build(h, 8, false);
        var u = r.unit;
        var w = r.world;
        var back = r.pos(3, 1, 2);
        var out = r.pos(9, 0, 1);
        var from = r.pos(6, 0, 2);
        w.setBlockAndUpdate(from, CASING.block().defaultBlockState());
        h.assertTrue(!u.form(w) && u.layout.fault == RefineryLayout.Fault.INPUTS, "Five inputs required");
        w.setBlockAndUpdate(back, INPUT_PORT.block().defaultBlockState());
        w.setBlockAndUpdate(out, CASING.block().defaultBlockState());
        u.ore.setItem(0, new ItemStack(Items.DIAMOND_ORE, 5));
        r.supply(2);
        h.assertTrue(u.form(w), "No-output configuration forms");
        r.tick(1);
        h.assertTrue(u.status == Status.OUTPUT && u.ore.countItem(Items.DIAMOND_ORE) == 5, "No output retains ore");
        w.setBlockAndUpdate(out, OUTPUT_PORT.block().defaultBlockState());
        r.tick(2);
        var old = u.job;
        h.assertTrue(old != null && old.quantity() == 5 && u.tanks[2] == 0 && u.tanks[0] == 0, "Double gas cost for diamond");
        var a = r.pos(1, 2, 2);
        w.removeBlock(a, false);
        r.tick(3);
        h.assertTrue(u.job == old && u.status == Status.OFFLINE && !u.formed, "Pause incomplete frame");
        w.setBlockAndUpdate(a, CASING.block().defaultBlockState());
        r.click(RefineryMenu.CHECK);
        r.tick(2);
        h.assertTrue(r.output.countItem(Items.DIAMOND) == 5 && u.layout.accelerators == 7, "Original speed preserved");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void minerFilterAndSourceDoses(GameTestHelper h) {
        var actor = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(6, 5, 6));
        actor.snapTo(Vec3.atBottomCenterOf(base.south(3)));
        var miner = JuganismExcavationGameTests.build(actor, base, MinerPlan.DEFAULT.zone(0, base.getY() - 1, base.getY() - 1));
        var screen = new CompanionMenu(7, actor.getInventory(), miner, null);
        h.assertTrue(screen.clickMenuButton(actor, CompanionMenu.REFINERY) && screen.mode(0).equals("Refinery ores"),
                "Quick filter from settings");
        screen.clickMenuButton(actor, CompanionMenu.PUSH);
        var plan = miner.survey.plan;
        h.assertTrue(plan.accepts(Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState())
                && plan.accepts(Blocks.IRON_ORE.defaultBlockState()) && plan.accepts(Blocks.NETHER_QUARTZ_ORE.defaultBlockState())
                && !plan.accepts(Blocks.DIRT.defaultBlockState()) && !plan.accepts(Blocks.RAW_IRON_BLOCK.defaultBlockState()),
                "Only refinery ore blocks");
        var row = RefineryRecipes.recipe(h.getLevel(), new ItemStack(Items.RAW_IRON_BLOCK), 5);
        h.assertTrue(row.amount() == 30 && row.acid() == 400 && row.oxygen() == 6000 && row.water() == 30_000,
                "Raw blocks use block recipe");
        var ore = new ItemStack(Items.IRON_ORE);
        var four = RefineryRecipes.recipe(h.getLevel(), ore, 4);
        h.assertTrue(four.chloride() == 200 && four.oxygen() == 800 && four.amount() == 4, "Chain at four");
        ore.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Souvenir"));
        h.assertTrue(!RefineryRecipes.accepts(ore), "Do not consume custom samples");
        h.succeed();
    }


    @GameTest(structure = ROOM)
    public void repeatedSurveysAndAllSpeeds(GameTestHelper h) {
        var r = build(h, 4, true);
        var original = r.unit.layout;
        for (int pass = 0; pass < 4; pass++) {
            h.assertTrue(r.unit.form(r.world) && r.unit.layout == original && original.module
                    && original.accelerators == 4 && original.output != null, "Stable accelerator and module counts");
        }
        for (int tier = 1; tier <= 5; tier++) {
            int base = Math.max(1, 50 * (tier - 1));
            int fastest = Math.max(1, tier - 1);
            h.assertTrue(RefineryRecipes.ticks(tier, 0) == base && RefineryRecipes.ticks(tier, 8) == fastest, "Tier timings");
            for (int speed = 0; speed <= 8; speed++) {
                int duration = RefineryRecipes.ticks(tier, speed);
                var batch = new Job(new ItemStack(Items.IRON_INGOT), tier * 64, tier, 64 * PRICE, duration, 0);
                int paid = 0;
                while (!batch.complete()) {
                    paid += batch.debit();
                    batch = batch.advance();
                }
                h.assertTrue(paid == PRICE * 64, "Equal cost at every speed and yield");
            }
        }
        h.assertTrue(RefineryRecipes.ticks(5, 4) == 28, "Midpoint timing");
        h.succeed();
    }
}
