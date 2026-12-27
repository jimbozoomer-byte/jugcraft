package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity.*;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import io.github.jimbozoomer.jugcraft.energy.EnergyStorage;
import static io.github.jimbozoomer.jugcraft.juganism.QuantumMining.*;
import static io.github.jimbozoomer.jugcraft.juganism.CompanionMenu.*;

public final class JuganismExcavationGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    static DigitalMinerEntity build(ServerPlayer player, BlockPos base, MinerPlan plan) {
        var world = player.level();
        var block = Juganism.quantumMiner;
        var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        world.setBlockAndUpdate(base, state);
        block.setPlacedBy(world, base, state, player, new ItemStack(block));
        var miner = (DigitalMinerEntity)world.getBlockEntity(base);
        if (!miner.install(world, plan)) throw new AssertionError("Could not install plan");
        return miner;
    }

    private static DigitalMinerEntity prepare(GameTestHelper h, ServerPlayer player) {
        var base = h.absolutePos(new BlockPos(6, 5, 6));
        player.snapTo(Vec3.atBottomCenterOf(base.south(3)));
        var miner = build(player, base, MinerPlan.DEFAULT.zone(0, base.getY() - 1, base.getY() - 1).append(MinerPlan.ORES));
        player.level().setBlockAndUpdate(base.below(), Blocks.DIAMOND_ORE.defaultBlockState());
        miner.energy().setAmount(RESERVE);
        return miner;
    }

    @GameTest(structure = ROOM)
    public void gridAndCargo(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var miner = JuganismMinerGameTests.prepare(h, owner);
        miner.enabled = false;
        miner.energy().setAmount(36001);
        miner.setItem(0, new ItemStack(Items.REDSTONE, 53));
        miner.setItem(STONE, item("juganism_stone_generator_upgrade"));
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(PackedMiner.safe(owner, miner), "Check shell and land");
        PackedMiner.pack(owner, miner);
        var packed = owner.getMainHandItem();
        h.assertTrue(packed.is(Juganism.digitalMiner.asItem()) && miner.isRemoved(), "Pick up one controller");
        var recipe = new ItemStack[]{item("qio_importer"), item("teleportation_core"), item("qio_exporter"),
                item("quantum_entangloporter"), packed, item("quantum_entangloporter"), item("ultimate_circuit"),
                item("ultimate_induction_cell"), item("ultimate_circuit")};
        var made = craft(h, recipe);
        if (!io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("lead")
                || !io.github.jimbozoomer.jugcraft.config.JugcraftConfig.isFeatureEnabled("lithium")) {
            h.assertTrue(made.isEmpty(), "Optional chain is disabled");
            h.succeed();
            return;
        }
        h.assertTrue(made.is(Juganism.quantumMiner.asItem()) && owner.getUUID().equals(made.get(Juganism.personalOwner)), "Carry owner");
        var base = miner.getBlockPos();
        var level = h.getLevel();
        level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false);
        var intruder = TestPlayers.survivor(h);
        intruder.snapTo(owner.position());
        var test = new BlockPlaceContext(intruder, InteractionHand.MAIN_HAND, made, hit);
        h.assertTrue(Juganism.quantumMiner.getStateForPlacement(test) == null, "Only the owner can unpack");
        owner.setItemInHand(InteractionHand.MAIN_HAND, made.copy());
        var context = new BlockPlaceContext(owner, InteractionHand.MAIN_HAND, owner.getMainHandItem(), hit);
        owner.getMainHandItem().useOn(context);
        var upgraded = (DigitalMinerEntity)level.getBlockEntity(base);
        h.assertTrue(upgraded != null && upgraded.quantum != null, "Place the upgraded item through its real use action");
        h.assertTrue(upgraded.getItem(0).is(Items.REDSTONE) && upgraded.getItem(0).getCount() == 53
                && upgraded.getItem(STONE).is(Juganism.stoneUpgrade) && upgraded.energy().getAmount() == 36001
                && upgraded.survey.radius == 1 && upgraded.survey.plan.rules().size() == 1, "Preserve cargo, filter and battery");
        Chargeable.charge(recipe[7], 3000);
        h.assertTrue(craft(h, recipe).isEmpty(), "Protect the charged secondary cell");
        var tablet = item("energy_tablet");
        Chargeable.charge(tablet, 700_001);
        var u = item("ultimate_circuit");
        var companion = craft(h, u, new ItemStack(Items.GLASS_PANE), u.copy(), item("atomic_alloy"), tablet,
                item("atomic_alloy"), u.copy(), item("teleportation_core"), u.copy());
        h.assertTrue(companion.is(Juganism.minerCompanion) && Chargeable.energy(companion) == 700_001, "Tablet charge carries over");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void loadedBudgetAndNoFilters(GameTestHelper h) {
        var world = h.getLevel();
        var p = TestPlayers.survivor(h);
        var miner = prepare(h, p);
        miner.install(world, MinerPlan.DEFAULT.zone(128, world.getMinY(), world.getMaxY()));
        h.assertFalse(miner.control(p, DigitalMinerMenu.START, ItemStack.EMPTY), "A blank list cannot mean everything");
        var survey = new MinerSurvey();
        survey.configure(miner.survey.plan.append(new MinerPlan.Rule(Items.END_STONE, "")));
        var in = miner.getBlockPos().offset(128, 0, 128);
        survey.seek(world, in);
        h.assertTrue(survey.cursor() <= 512 && survey.total() > 24000000 && !survey.done(), "Bound one survey tick");
        survey.reset();
        var far = in.offset(1800000, 0, 1800000);
        survey.seek(world, far);
        h.assertTrue(survey.waiting && survey.cursor() == 0 && !world.hasChunkAt(survey.target(far)), "No implicit tickets");
        var all = MinerPlan.DEFAULT.append(new MinerPlan.Rule(Items.STONE, "*"));
        h.assertTrue(all.accepts(Blocks.STONE.defaultBlockState()) && !all.accepts(Blocks.CHEST.defaultBlockState())
                && !all.settings(MinerPlan.INVERSE, Items.AIR).accepts(Blocks.STONE.defaultBlockState()), "Namespace and inverse");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void throughPortsAndSavedWork(GameTestHelper h) {
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var m = prepare(h, owner);
        var base = m.getBlockPos();
        h.assertTrue(EnergyStorage.SIDED.find(level, base, Direction.DOWN) == m.energy()
                && EnergyStorage.SIDED.find(level, base.west(), Direction.WEST) == m.energy()
                && EnergyStorage.SIDED.find(level, base.south(), Direction.SOUTH) == null, "Fixed JE ports");
        h.assertTrue(m.install(level, m.survey.plan.settings(MinerPlan.SILK, Items.COBBLESTONE)), "Choose refill");
        var top = Juganism.quantumMiner.getContainer(level.getBlockState(base.above()), level, base.above());
        var rear = Juganism.quantumMiner.getContainer(level.getBlockState(base.above().north()), level, base.above().north());
        var supply = new ItemStack(Items.COBBLESTONE, 2);
        h.assertTrue(top.canPlaceItem(0, supply) && !top.canTakeItemThroughFace(0, supply, Direction.UP)
                && !rear.canPlaceItem(0, supply), "Separate top and back");
        m.enabled = true;
        m.step(level);
        h.assertTrue(m.status == Status.NEED_FILL && m.paid == 0, "No dig without replacement " + m.status);
        top.setItem(0, supply);
        var battery = item("energy_tablet");
        Chargeable.charge(battery, 1_000_000);
        m.setItem(BATTERY, battery);
        for (int i = 0; i < 4; i++) m.step(level);
        var save = m.saveWithoutMetadata(level.registryAccess());
        m.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save));
        h.assertTrue(m.paid == 4 && m.silk && m.cost() == 48000, "Silk cost survives reload");
        for (int i = 4; i < 10; i++) m.step(level);
        h.assertTrue(m.mined == 1 && level.getBlockState(base.below()).is(Blocks.COBBLESTONE)
                && rear.getItem(0).is(Items.DIAMOND_ORE) && m.getItem(FILLER).getCount() == 1, "One ore, one filler");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 60)
    public void deliveryAndTurbo(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var level = h.getLevel();
        var m = prepare(h, owner);
        m.install(level, m.survey.plan.settings(MinerPlan.IMPORT | MinerPlan.EXPORT, Items.COBBLESTONE).links(8, 9, 10));
        m.setItem(SPEED, new ItemStack(Juganism.speedUpgrade, 8));
        m.setItem(ECONOMY, new ItemStack(Juganism.energyUpgrade, 8));
        m.energy().setAmount(0);
        var store = QuantumStore.get(level);
        var power = store.link(new QuantumStore.Key(owner.getUUID(), 8));
        var input = store.link(new QuantumStore.Key(owner.getUUID(), 9));
        var output = store.link(new QuantumStore.Key(owner.getUUID(), 10));
        power.power.setAmount(40000);
        input.items.variant = ItemVariant.of(Items.COBBLESTONE);
        input.items.amount = 20;
        output.items.variant = ItemVariant.of(Items.GRASS_BLOCK);
        output.items.amount = 1;
        h.assertTrue(m.capacity() == 2000000 && m.duration() == 1 && m.cost() == 40000, "Speed and reserve curves");
        m.enabled = true;
        m.step(level);
        h.assertTrue(m.mined == 1 && m.getItem(0).is(Items.DIAMOND) && m.getItem(FILLER).getCount() == 19
                && power.power.getAmount() == 0 && input.items.amount == 0, "One tick via three routes " + m.status);
        h.runAfterDelay(11, () -> {
            h.assertTrue(m.getItem(0).is(Items.DIAMOND), "Rejected stack remains");
            output.items.amount = 0;
            output.items.variant = ItemVariant.blank();
            h.runAfterDelay(11, () -> {
                h.assertTrue(m.getItem(0).isEmpty() && output.items.amount == 1
                        && output.items.variant.getItem() == Items.DIAMOND, "Retry after completion");
                h.succeed();
            });
        });
    }

    @GameTest(structure = ROOM)
    public void linkDraftAndPermissions(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var m = prepare(h, owner);
        var stack = new ItemStack(Juganism.minerCompanion);
        owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        MinerCompanion.bind(owner, stack, m);
        h.assertTrue(MinerCompanion.resolve(owner, stack) == m
                && MinerCompanion.resolve(TestPlayers.survivor(h), stack) == null, "Owner only");
        var hand = new CompanionMenu(8, owner.getInventory(), m, InteractionHand.MAIN_HAND);
        hand.clickMenuButton(owner, SCAN);
        hand.broadcastChanges();
        h.assertTrue(hand.found() == 1 && hand.scan() == 1000 && m.mined == 0 && m.survey.cursor() == 0, "Read-only scan");
        hand.clickMenuButton(owner, SILKY);
        m.install(h.getLevel(), m.survey.plan.zone(3, m.survey.low, m.survey.high));
        hand.clickMenuButton(owner, PUSH);
        h.assertTrue(!m.silk && hand.message() == 4, "Warn before a stale push");
        hand.clickMenuButton(owner, PUSH);
        h.assertTrue(m.silk && m.survey.radius == 0, "Second push accepted");
        hand.clickMenuButton(owner, START);
        h.assertTrue(m.enabled, "Start");
        hand.clickMenuButton(owner, CLEAR);
        hand.clickMenuButton(owner, PUSH);
        h.assertTrue(m.silk && m.enabled && hand.message() == 2, "No change mid-run");
        owner.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
        h.assertFalse(hand.clickMenuButton(owner, START), "Changing device ends control");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void privateDriveAndSignal(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var world = h.getLevel();
        var rack = JuganismQioGameTests.mounted(h, owner);
        var view = QioStorage.get(world).open(rack.channel());
        view.insert(ItemVariant.of(Items.STONE), 55);
        var next = prepare(h, owner);
        var base = next.getBlockPos();
        next.install(world, next.survey.plan.settings(MinerPlan.IMPORT | MinerPlan.EXPORT | MinerPlan.HIGH, Items.STONE)
                .links(-1, 16, 16));
        next.enabled = true;
        next.step(world);
        h.assertTrue(next.status == Status.SIGNAL && view.amount(ItemVariant.of(Items.STONE)) == 55,
                "Redstone blocks both transport and mining");
        next.enabled = false;
        next.install(world, next.survey.plan.settings(MinerPlan.IMPORT | MinerPlan.EXPORT, Items.STONE));
        next.enabled = true;
        for (int i = 0; i < 10; i++) next.step(world);
        h.assertTrue(next.mined == 1 && next.getItem(FILLER).getCount() == 54 && world.getBlockState(base.below()).is(Blocks.STONE)
                && view.amount(ItemVariant.of(Items.STONE)) == 0, "Import one stack and place a single block");
        // A redstone retry is already queued at tick 20. Vanilla coalesces later
        // requests for the same block. Verify that delivery survives that wakeup.
        h.runAfterDelay(22, () -> {
            h.assertTrue(view.amount(ItemVariant.of(Items.DIAMOND)) == 1 && next.getItem(0).isEmpty(),
                    "Export to QIO after completion " + next.status + " stored " + view.amount(ItemVariant.of(Items.DIAMOND)));
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void blockedThenPaidJump(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var world = h.getLevel();
        var old = prepare(h, owner);
        old.enabled = true;
        for (int i = 0; i < 10; i++) old.step(world);
        h.assertTrue(old.survey.done(), "Finished zone");
        var stack = new ItemStack(Juganism.minerCompanion);
        owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        MinerCompanion.bind(owner, stack, old);
        Chargeable.charge(stack, 160000000);
        var target = old.getBlockPos().east(5);
        owner.snapTo(Vec3.atBottomCenterOf(target.west(4)), -90, 0);
        world.setBlockAndUpdate(target.above(), Blocks.CHEST.defaultBlockState());
        h.assertTrue(MinerRelocation.jump(owner, old, stack, true) == 13
                && Chargeable.energy(stack) == 160000000 && !old.isRemoved(), "An obstruction changes nothing");
        world.removeBlock(target.above(), false);
        int result = MinerRelocation.jump(owner, old, stack, true);
        var next = MinerCompanion.resolve(owner, stack);
        h.assertTrue(result == 0 && next != null && next.getBlockPos().equals(target) && old.isRemoved()
                && next.enabled && next.getItem(0).is(Items.DIAMOND) && Chargeable.energy(stack) == 80000000,
                "One paid jump with cargo " + result + " facing " + owner.getDirection());
        h.succeed();
    }
}
