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

import static io.github.jimbozoomer.jugcraft.juganism.ConstructorPlan.*;

public final class JuganismConstructorGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static void validate(GameTestHelper h, BlockPos base, ConstructorPlan plan) {
        var world = h.getLevel();
        var last = base.offset(plan.sites.getLast().offset());
        var leader = world.getBlockEntity(last);
        String error = switch (plan.config.kind()) {
            case REFINERY -> ((RefineryEntity)leader).form(world) ? "" : "Refinery did not form";
            case TANK -> ((DynamicTankEntity)leader).port.getCapacity() > 0 ? "" : "Tank did not form";
            case MATRIX -> ((InductionPortEntity)leader).storage.getCapacity() > 0 ? "" : "Matrix did not form";
            case BOILER, TURBINE -> SteamLayout.assemble(world, last, plan.config.kind() == Kind.TURBINE, -1, 0);
            case FISSION -> FissionLayout.assemble(world, last, -1, 0);
            case FUSION -> FusionLayout.assemble(world, last, -1, 0);
            case SPS -> SpsLayout.assemble(world, last, -1, 0);
            case EVAPORATION -> {
                var unit = (EvaporationEntity)leader;
                unit.tick(world, unit.getBlockState());
                yield unit.height() == plan.config.height() ? "" : unit.status().name();
            }
        };
        h.assertTrue(error.isEmpty(), plan.config.kind() + " / " + plan.facing + " / " + error);
    }

    private record Rig(ServerLevel world, BlockPos base, ConstructorEntity unit, ConstructorMenu menu,
                       net.minecraft.server.level.ServerPlayer actor) {
        void click(int id) {
            if (!menu.clickMenuButton(actor, id)) throw new AssertionError("Command " + id + " at " + unit.status);
        }
        void run() {
            for (int i = 0; i < 400 && unit.busy(); i++) unit.tick(world);
            menu.broadcastChanges();
        }
        void fill() {
            for (var line : unit.plan.bill.entrySet()) {
                int missing = unit.room(line.getKey());
                if (missing > 0 && unit.deposit(new ItemStack(line.getKey(), missing), false) != missing)
                    throw new AssertionError("Supply " + line.getKey());
            }
        }
        void clear() {
            for (var site : unit.plan.sites) world.removeBlock(base.offset(site.offset()), false);
            world.removeBlock(base, false);
            world.removeBlock(base.below(), false);
        }
    }

    private static Rig setup(GameTestHelper h) {
        var world = h.getLevel();
        var base = h.absolutePos(new BlockPos(5, 48, 5));
        var actor = TestPlayers.survivor(h);
        actor.snapTo(Vec3.atBottomCenterOf(base.north(2)));
        world.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        var state = Juganism.constructor.defaultBlockState();
        world.setBlockAndUpdate(base, state);
        Juganism.constructor.setPlacedBy(world, base, state, actor, new ItemStack(Juganism.constructor));
        var unit = (ConstructorEntity)world.getBlockEntity(base);
        h.assertTrue(unit.permits(actor) && world.getBlockState(base.above()).is(Juganism.constructor), "Both halves");
        unit.energy.setAmount(4_000_000);
        var menu = new ConstructorMenu(1, actor.getInventory(), base, unit);
        return new Rig(world, base, unit, menu, actor);
    }

    @GameTest(structure = ROOM)
    public void buildVerifyRepairRemove(GameTestHelper h) {
        var r = setup(h);
        try {
            r.fill();
            var plan = r.unit.plan;
            var master = r.base.offset(plan.sites.getLast().offset());
            r.click(ConstructorMenu.START);
            for (int n = 0; n < 80 && r.unit.busy(); n++) {
                if (r.unit.fitted < plan.blocks) h.assertTrue(r.world.isEmptyBlock(master), "Master goes last");
                r.unit.tick(r.world);
            }
            h.assertTrue(r.unit.signal() == 15 && r.unit.energy.getAmount() == 4000000 - 26 * 5000,
                    "Tank complete at exact price " + r.unit.status);
            validate(h, r.base, plan);
            long after = r.unit.energy.getAmount();
            r.click(ConstructorMenu.VERIFY);
            r.run();
            h.assertTrue(r.unit.signal() == 15 && r.menu.energy() == after, "Verify is free");
            var first = plan.sites.getFirst();
            var test = r.base.offset(first.offset());
            r.world.removeBlock(test, false);
            r.click(ConstructorMenu.REMOVE);
            r.run();
            h.assertTrue(r.menu.status() == ConstructorEntity.Status.CHANGED && !r.world.isEmptyBlock(master),
                    "A changed structure is never dismantled");
            r.click(ConstructorMenu.VERIFY);
            r.run();
            h.assertTrue(r.menu.missing() == 1, "Only one casing needed");
            r.fill();
            r.click(ConstructorMenu.START);
            r.run();
            h.assertTrue(r.unit.signal() == 15 && r.menu.energy() == after - 5000, "One-block repair");
            r.click(ConstructorMenu.REMOVE);
            r.run();
            h.assertTrue(r.menu.progress() == 0 && r.menu.energy() == after - 5000 && r.unit.missing() == 0,
                    "Empty structure recovered");
            for (var part : plan.sites) h.assertTrue(r.world.isEmptyBlock(r.base.offset(part.offset())), "Recovered each block");
            for (var entry : plan.bill.entrySet())
                h.assertTrue(r.unit.count(entry.getKey()) == entry.getValue(), "Returned exactly " + entry.getKey());
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void boundedSupplyAndObstacles(GameTestHelper h) {
        var r = setup(h);
        try {
            var casing = Juganism.dynamicTank.asItem();
            var named = new ItemStack(casing);
            named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mine"));
            h.assertTrue(r.unit.deposit(named, false) == 0, "Keep named blocks out");
            h.assertTrue(!r.unit.accepts(Direction.NORTH) && !r.unit.accepts(Direction.DOWN), "Side ports only");
            var east = ItemStorage.SIDED.find(r.world, r.base, Direction.EAST);
            var west = ItemStorage.SIDED.find(r.world, r.base, Direction.WEST);
            var variant = ItemVariant.of(casing);
            try (var tx = Transaction.openOuter()) {
                h.assertTrue(east.insert(variant, 16, tx) == 16 && west.insert(variant, 99, tx) == 8,
                        "Shared bill cap across faces");
                h.assertTrue(east.extract(variant, 2, tx) == 0, "Cannot pull");
            }
            h.assertTrue(r.unit.count(casing) == 0, "Both inserts rolled back");
            r.menu.setCarried(new ItemStack(casing, 32));
            r.click(ConstructorMenu.INTO);
            h.assertTrue(r.unit.count(casing) == 24 && r.menu.getCarried().getCount() == 8, "Manual overflow");
            r.menu.setCarried(ItemStack.EMPTY);
            r.click(ConstructorMenu.HALF);
            h.assertTrue(r.unit.count(casing) == 12 && r.menu.getCarried().getCount() == 12, "Half a cell");
            r.fill();
            var p = r.base.offset(r.unit.plan.sites.get(24).offset());
            r.world.setBlockAndUpdate(p, Blocks.BARREL.defaultBlockState());
            r.click(ConstructorMenu.START);
            r.run();
            h.assertTrue(r.menu.status() == ConstructorEntity.Status.BLOCKED && p.equals(r.menu.problem())
                    && r.unit.count(casing) == 24 && r.menu.progress() == 0 && r.menu.energy() == 4000000,
                    "An obstruction prevents even the first placement");
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void pausePowerAndRotation(GameTestHelper h) {
        var r = setup(h);
        try {
            r.unit.energy.setAmount(4999);
            r.fill();
            r.click(ConstructorMenu.START);
            for (int i = 0; i < 12; i++) r.unit.tick(r.world);
            h.assertTrue(r.unit.status == ConstructorEntity.Status.POWER && r.unit.fitted == 0, "Wait at price minus one");
            r.unit.energy.setAmount(5000);
            r.unit.tick(r.world);
            h.assertTrue(r.unit.fitted == 1 && r.unit.energy.getAmount() == 0, "Exact JE boundary");
            r.click(ConstructorMenu.STOP);
            r.unit.gear.setItem(2, new ItemStack(Juganism.energyUpgrade, 8));
            r.unit.gear.setItem(1, new ItemStack(Juganism.speedUpgrade, 8));
            r.unit.energy.setAmount(25 * 500);
            r.click(ConstructorMenu.START);
            r.run();
            h.assertTrue(r.unit.signal() == 15 && r.unit.energy.getAmount() == 0 && r.menu.speed() == 64, "Resume at new price");
            r.click(ConstructorMenu.REMOVE);
            r.run();
            r.click(ConstructorMenu.VERIFY);
            ConstructorBlock.turn(r.actor, r.base);
            h.assertTrue(!r.unit.busy() && r.unit.plan.facing == Direction.EAST && r.unit.accepts(Direction.NORTH),
                    "Rotate both halves and pause");
            h.assertTrue(r.world.getBlockState(r.base.above()).getValue(ConstructorBlock.FACING) == Direction.EAST,
                    "Upper half follows rotation");
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void constructAndRecoverEveryPart(GameTestHelper h) {
        var r = setup(h);
        try {
            r.unit.gear.setItem(1, new ItemStack(Juganism.speedUpgrade, 8));
            r.unit.gear.setItem(2, new ItemStack(Juganism.energyUpgrade, 8));
            for (var kind : Kind.values()) {
                var c = Config.initial(kind);
                if (!c.enabled()) continue;
                var spec = new Config(kind, c.width(), c.height(), c.depth(), 1, c.ports(), GLASS | FILL | LOGIC, 1, c.modes());
                r.unit.replan(spec);
                r.fill();
                long before = r.unit.energy.getAmount();
                r.click(ConstructorMenu.START);
                r.run();
                var plan = r.unit.plan;
                h.assertTrue(r.unit.signal() == 15 && r.unit.energy.getAmount() == before - 500L * plan.blocks,
                        "Exact build " + kind + " " + r.unit.status);
                validate(h, r.base, plan);
                r.click(ConstructorMenu.REMOVE);
                r.run();
                h.assertTrue(r.unit.fitted == 0 && r.unit.status == ConstructorEntity.Status.IDLE,
                        "Recovery " + kind + " " + r.unit.status + " " + r.unit.problem());
                for (var part : plan.bill.entrySet()) h.assertTrue(r.unit.count(part.getKey()) == part.getValue(),
                        "Wrong recovery " + kind + " " + part.getKey());
                for (var part : plan.sites) h.assertTrue(r.world.isEmptyBlock(r.base.offset(part.offset())), "Leftover in " + kind);
                r.unit.stock.clear();
            }
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void fullTankAndOccupants(GameTestHelper h) {
        var r = setup(h);
        try {
            r.fill();
            var plan = r.unit.plan;
            var master = r.base.offset(plan.sites.getLast().offset());
            r.actor.snapTo(Vec3.atBottomCenterOf(r.base.offset(plan.sites.getFirst().offset())));
            r.click(ConstructorMenu.START);
            for (int i = 0; i < 13; i++) r.unit.tick(r.world);
            h.assertTrue(r.unit.status == ConstructorEntity.Status.OCCUPIED && r.unit.energy.getAmount() == 4000000,
                    "Do not trap players " + r.unit.status);
            r.actor.snapTo(Vec3.atBottomCenterOf(r.base.north(2)));
            r.run();
            var tank = (DynamicTankEntity)r.world.getBlockEntity(master);
            try (var tx = Transaction.openOuter()) {
                var water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
                h.assertTrue(tank.port.insert(water, 81000, tx) == 81000, "Filled tank");
                tx.commit();
            }
            r.click(ConstructorMenu.REMOVE);
            r.run();
            h.assertTrue(r.unit.status == ConstructorEntity.Status.STORED && r.unit.fitted == plan.blocks
                    && tank.port.getAmount() == 81000, "Drain before dismantling");
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void packingAndControlBounds(GameTestHelper h) {
        var r = setup(h);
        try {
            h.assertTrue(!r.menu.clickMenuButton(r.actor, -1) && !r.menu.clickMenuButton(r.actor, 70)
                    && !r.menu.clickMenuButton(r.actor, ConstructorMenu.MODE + 15), "Invalid commands");
            var config = new Config(Kind.TANK, 8, 8, 8, 2, 12, GLASS, 2, 0xdeadbeef);
            r.unit.replan(config);
            r.fill();
            r.unit.gear.setItem(1, new ItemStack(Juganism.speedUpgrade, 4));
            var level = r.world;
            var owner = r.actor;
            var pos = r.base;
            var drops = net.minecraft.world.level.block.Block.getDrops(r.unit.getBlockState(), level, pos, r.unit, owner,
                    new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().has(Juganism.constructionPlan), "Packed constructor");
            h.assertTrue(net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos.above()), level, pos.above(),
                    null, owner, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(), "No extra upper drop");
            level.removeBlock(pos, false);
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            owner.setItemInHand(hand, drops.getFirst());
            owner.getMainHandItem().useOn(new net.minecraft.world.item.context.BlockPlaceContext(owner, hand,
                    owner.getMainHandItem(), hit));
            var placed = (ConstructorEntity)level.getBlockEntity(pos);
            h.assertTrue(placed != null && placed.permits(owner) && placed.plan.config.equals(config)
                    && placed.energy.getAmount() == 4000000 && placed.gear.getItem(1).getCount() == 4
                    && placed.missing() == 0 && placed.stock.equals(r.unit.stock), "Packed stock, upgrades, plan and JE");
        } finally { r.clear(); }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void nativeLayoutsAndPortDirections(GameTestHelper h) {
        var world = h.getLevel();
        var base = h.absolutePos(new BlockPos(6, 53, 6));
        for (var kind : Kind.values()) {
            var c = Config.initial(kind);
            if (!c.enabled()) continue;
            for (var dir : Direction.Plane.HORIZONTAL) {
                var options = dir.getAxis() == Direction.Axis.Z ? c
                        : new Config(kind, 5, 7, 6, 0, 16, GLASS | FILL | LOGIC, 0, c.modes());
                var plan = new ConstructorPlan(options, dir);
                h.assertTrue(plan.sites.stream().map(Site::offset).distinct().count() == plan.sites.size(),
                        "Unique placement per cell");
                try {
                    for (var site : plan.sites) {
                        var pos = base.offset(site.offset());
                        h.assertTrue(world.isEmptyBlock(pos), "Empty test layout");
                        if (!site.state().isAir()) world.setBlockAndUpdate(pos, site.state());
                    }
                    validate(h, base, plan);
                } finally {
                    for (var site : plan.sites) if (!site.state().isAir()) world.removeBlock(base.offset(site.offset()), false);
                }
            }
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void supportedLimitsAndBills(GameTestHelper h) {
        for (var kind : Kind.values()) {
            for (int size : new int[]{-1, 3, 4, 9, 18, Integer.MAX_VALUE}) {
                var config = new Config(kind, size, size, size, 99, 80, 15, 8, -1);
                var plan = new ConstructorPlan(config, Direction.SOUTH);
                h.assertTrue(config.equals(Config.read(config.pack())) && config.gap() == 16, "Stable bounds");
                h.assertTrue(plan.sites.size() <= 5832 && plan.bill.size() <= (kind == Kind.REFINERY ? 22 : 12), "Bounded material list");
                h.assertTrue(plan.bill.values().stream().mapToInt(Integer::intValue).sum()
                        == plan.blocks + plan.sites.stream().mapToInt(Site::blades).sum(), "Count blades and blocks exactly once");
                h.assertTrue(!plan.sites.getLast().state().isAir(), "Master exists");
                h.assertTrue(plan.sites.stream().allMatch(s -> s.offset().getZ() <= -17), "Behind base");
            }
        }
        h.succeed();
    }
}
