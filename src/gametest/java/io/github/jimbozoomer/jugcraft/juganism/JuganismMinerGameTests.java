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

public final class JuganismMinerGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";

    static DigitalMinerEntity build(ServerPlayer player, BlockPos base, Direction facing) {
        ServerLevel level = player.level();
        var block = Juganism.digitalMiner;
        var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        level.setBlockAndUpdate(base, state);
        block.setPlacedBy(level, base, state, player, new ItemStack(block));
        return (DigitalMinerEntity)level.getBlockEntity(base);
    }

    static DigitalMinerEntity prepare(GameTestHelper h, ServerPlayer player) {
        var base = h.absolutePos(new BlockPos(6, 4, 6));
        player.snapTo(Vec3.atBottomCenterOf(base.south(3)));
        var miner = build(player, base, Direction.EAST);
        miner.survey.radius = 1;
        miner.survey.low = miner.survey.high = base.getY() - 1;
        miner.enabled = true;
        var battery = item("energy_tablet");
        Chargeable.charge(battery, 1_000_000);
        miner.setItem(BATTERY, battery);
        var check = miner.survey.target(base);
        h.assertTrue(Juganism.canModify(player, player.level(), check, Direction.UP, ItemStack.EMPTY)
                && io.github.jimbozoomer.jugcraft.concordance.Authority.mayChange(player.level(), player, check)
                && io.github.jimbozoomer.jugcraft.finance.ClaimTransfers.allowed(player.level(), base, check),
                "Survey fixture must lie on buildable land " + check);
        return miner;
    }

    @GameTest(structure = ROOM)
    public void minerAssemblyAndShell(GameTestHelper h) {
        var world = h.getLevel();
        var bot = item("robit");
        var alloy = item("atomic_alloy");
        var sorter = item("logistical_sorter");
        var core = item("teleportation_core");
        var ingredients = new ItemStack[]{alloy, item("basic_circuit"), alloy.copy(), sorter, bot, sorter.copy(),
                core, item("steel_casing"), core.copy()};
        h.assertTrue(craft(h, ingredients).is(Juganism.digitalMiner.asItem()), "Build a miner from a Robit");
        Chargeable.charge(bot, 500);
        h.assertTrue(craft(h, ingredients).isEmpty(), "Drain Robit first");
        var owner = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(6, 4, 6));
        owner.snapTo(Vec3.atBottomCenterOf(base.south(3)));
        var hit = new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false);
        world.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        var stack = new ItemStack(Juganism.digitalMiner);
        owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var context = new BlockPlaceContext(owner, InteractionHand.MAIN_HAND, stack, hit);
        var wall = base.above().west().north();
        world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var ghost = Juganism.digitalMiner.ghost(context);
        h.assertTrue(!ghost.fits() && ghost.blocked().contains(wall) && ghost.cells().size() == 18, "Upper clearance and preview");
        world.removeBlock(wall, false);
        h.assertTrue(Juganism.digitalMiner.ghost(context).fits(), "Room to assemble");
        stack.useOn(context);
        h.assertTrue(stack.isEmpty() && world.getBlockEntity(base) instanceof DigitalMinerEntity, "Place once");
        var controller = world.getBlockEntity(base);
        for (var part : ghost.cells()) {
            var state = world.getBlockState(part.pos());
            h.assertTrue(state.is(Juganism.digitalMiner) && DigitalMinerBlock.master(state, world, part.pos()) == controller
                    && !state.getShape(world, part.pos()).isEmpty(), "Reserved cell " + part.pos());
        }
        world.destroyBlock(wall, true);
        for (var part : ghost.cells()) h.assertTrue(world.getBlockState(part.pos()).isAir(), "Clean dismantle");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void paidWorkResumesOnce(GameTestHelper h) {
        var level = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var miner = prepare(h, owner);
        var target = miner.survey.target(miner.getBlockPos());
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        for (int i = 0; i < 23; i++) miner.step(level);
        h.assertTrue(miner.paid == 23 && miner.status == Status.DIGGING, "Start mining " + miner.status + " denied " + miner.denied + " missed " + miner.survey.missed() + " at " + target);
        var battery = miner.removeItemNoUpdate(BATTERY);
        long held = miner.energy().getAmount();
        miner.energy().setAmount(0);
        miner.step(level);
        h.assertTrue(miner.status == Status.NO_POWER && miner.paid == 23, "Preserve paid ticks");
        miner.energy().setAmount(held);
        miner.setItem(BATTERY, battery);
        var saved = miner.saveWithoutMetadata(level.registryAccess());
        miner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertTrue(miner.enabled && miner.paid == 23 && miner.survey.target(miner.getBlockPos()).equals(target),
                "Saved target and paid work");
        for (int i = 23; i < TICKS; i++) miner.step(level);
        h.assertTrue(miner.mined == 1 && miner.getItem(0).is(Items.DIAMOND) && miner.getItem(0).getCount() == 1
                && level.getBlockState(target).is(Blocks.STONE), "Exactly one natural drop");
        h.assertTrue(miner.energy().getAmount() + Chargeable.energy(miner.getItem(BATTERY)) == 920000, "80,000 JE");
        miner.step(level);
        h.assertTrue(miner.status == Status.COMPLETE && !miner.enabled && miner.mined == 1, "Rest on completion");
        h.succeed();
    }


    @GameTest(structure = ROOM)
    public void changedTargetStopsBeforeFinalDebit(GameTestHelper h) {
        var level = h.getLevel();
        var miner = prepare(h, TestPlayers.survivor(h));
        var target = miner.survey.target(miner.getBlockPos());
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        for (int i = 0; i < TICKS - 1; i++) miner.step(level);
        level.setBlockAndUpdate(target, Blocks.GOLD_ORE.defaultBlockState());
        miner.step(level);
        h.assertTrue(miner.paid == 0 && miner.mined == 0 && miner.getItem(0).isEmpty()
                && level.getBlockState(target).is(Blocks.GOLD_ORE), "Never substitute a new block");
        h.assertTrue(miner.energy().getAmount() + Chargeable.energy(miner.getItem(BATTERY)) == 921000, "Only 79 ticks");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void samplesAndSilkWithBlockedOutput(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var miner = prepare(h, player);
        var menu = new DigitalMinerMenu(1, player.getInventory(), miner);
        var other = TestPlayers.survivor(h);
        other.snapTo(player.position());
        h.assertTrue(!miner.permitted(other), "Private controls");
        h.assertTrue(!menu.clickMenuButton(player, DigitalMinerMenu.SILK), "Pause before editing");
        h.assertTrue(menu.clickMenuButton(player, DigitalMinerMenu.START) && !miner.enabled, "Pause");
        menu.setCarried(new ItemStack(Items.DIAMOND));
        h.assertTrue(!menu.clickMenuButton(player, DigitalMinerMenu.SAMPLE), "Block samples only");
        menu.setCarried(new ItemStack(Blocks.DIAMOND_ORE, 3));
        h.assertTrue(menu.clickMenuButton(player, DigitalMinerMenu.SAMPLE) && menu.getCarried().getCount() == 3
                && miner.survey.sample == Items.DIAMOND_ORE, "A sample is not fuel");
        h.assertTrue(menu.clickMenuButton(player, DigitalMinerMenu.SILK) && miner.silk
                && menu.clickMenuButton(player, DigitalMinerMenu.START), "Silk pass");
        var rejected = miner.survey.target(miner.getBlockPos());
        var target = rejected.east();
        level.setBlockAndUpdate(rejected, Blocks.IRON_ORE.defaultBlockState());
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        for (int i = 0; i < OUTPUTS; i++) miner.setItem(i, new ItemStack(Items.STONE, 64));
        miner.step(level);
        h.assertTrue(miner.status == Status.FULL && miner.paid == 0 && miner.survey.cursor() == 1, "Wait to start");
        miner.setItem(9, ItemStack.EMPTY);
        for (int i = 0; i < TICKS - 1; i++) miner.step(level);
        miner.setItem(9, new ItemStack(Items.STONE, 64));
        miner.step(level);
        h.assertTrue(miner.status == Status.FULL && miner.paid == 79 && level.getBlockState(target).is(Blocks.DIAMOND_ORE),
                "Wait before final debit");
        miner.setItem(12, ItemStack.EMPTY);
        miner.step(level);
        h.assertTrue(miner.mined == 1 && miner.getItem(12).is(Items.DIAMOND_ORE)
                && level.getBlockState(rejected).is(Blocks.IRON_ORE), "One matching silk drop");
        h.assertTrue(miner.energy().getAmount() + Chargeable.energy(miner.getItem(BATTERY)) == 40000, "960,000 JE");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void boundedSearch(GameTestHelper h) {
        var survey = new MinerSurvey();
        var base = h.absolutePos(new BlockPos(6, 4, 6));
        survey.low = survey.high = base.getY() + 40;
        h.assertTrue(!survey.seek(h.getLevel(), base) && survey.cursor() == MinerSurvey.BUDGET
                && !survey.done(), "First tick stays bounded");
        while (!survey.done()) {
            int before = survey.cursor();
            h.assertTrue(!survey.seek(h.getLevel(), base) && survey.cursor() > before
                    && survey.cursor() - before <= MinerSurvey.BUDGET, "No runaway search");
        }
        h.assertTrue(survey.cursor() == 441, "Inclusive square");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void anchorAndGeneratedBackfill(GameTestHelper h) {
        var world = h.getLevel();
        var player = TestPlayers.survivor(h);
        var miner = prepare(h, player);
        var target = miner.survey.target(miner.getBlockPos());
        world.setBlockAndUpdate(target, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState());
        miner.enabled = false;
        h.assertFalse(miner.control(player, DigitalMinerMenu.FILL, ItemStack.EMPTY), "No stone without upgrade");
        miner.setItem(STONE, item("juganism_stone_generator_upgrade"));
        miner.setItem(ANCHOR, item("juganism_anchor_upgrade"));
        h.assertTrue(miner.control(player, DigitalMinerMenu.FILL, ItemStack.EMPTY) && miner.cobble
                && miner.control(player, DigitalMinerMenu.START, ItemStack.EMPTY), "Select cobblestone");
        miner.step(world);
        h.assertTrue(miner.anchored && miner.paid == 1, "Keep an active miner chunk loaded");
        h.assertFalse(miner.control(player, DigitalMinerMenu.FILL, ItemStack.EMPTY), "Pause before changing settings");
        h.assertTrue(miner.control(player, DigitalMinerMenu.START, ItemStack.EMPTY) && !miner.anchored, "Pause releases ticket");
        var saved = miner.saveWithoutMetadata(world.registryAccess());
        miner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved));
        h.assertTrue(miner.cobble && !miner.getItem(STONE).isEmpty() && !miner.getItem(ANCHOR).isEmpty(),
                "Preserve settings and slots");
        h.assertTrue(miner.control(player, DigitalMinerMenu.START, ItemStack.EMPTY), "Resume");
        for (int i = 1; i < TICKS; i++) miner.step(world);
        h.assertTrue(miner.mined == 1 && miner.getItem(0).is(Items.DIAMOND)
                && world.getBlockState(target).is(Blocks.COBBLESTONE), "Backfill and collect one drop");
        if (miner.enabled) miner.control(player, DigitalMinerMenu.START, ItemStack.EMPTY);
        h.assertFalse(miner.anchored, "No leftover ticket");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void stabilizerAreaAndPower(GameTestHelper h) {
        var level = h.getLevel();
        var player = TestPlayers.survivor(h);
        var pos = h.absolutePos(new BlockPos(6, 4, 6));
        player.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        level.setBlockAndUpdate(pos, Juganism.stabilizer.defaultBlockState());
        var unit = (StabilizerBlock.Controller)level.getBlockEntity(pos);
        unit.assign(player);
        var menu = new StabilizerMenu(2, player.getInventory(), pos, unit);
        h.assertTrue(menu.stillValid(player) && !menu.clickMenuButton(player, 12)
                && !menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 27), "Keep home chunk");
        h.assertTrue(menu.clickMenuButton(player, 24) && menu.selected(24) && menu.clickMenuButton(player, 0)
                && menu.clickMenuButton(player, 1) && menu.count() == 4 && !menu.clickMenuButton(player, 2),
                "All 25 cells synchronize within budget");
        h.assertTrue(menu.clickMenuButton(player, StabilizerMenu.RESET) && menu.count() == 1
                && menu.clickMenuButton(player, StabilizerMenu.TOGGLE) && !menu.clickMenuButton(player, 11),
                "Stop before editing");
        unit.step(level);
        h.assertTrue(unit.status == StabilizerBlock.State.POWER, "No free loading");
        unit.energy.setAmount(StabilizerBlock.CAPACITY);
        menu.broadcastChanges();
        h.assertTrue(menu.power() == 40_000, "Unsigned energy count");
        var saved = unit.saveWithoutMetadata(level.registryAccess());
        unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        var self = java.util.Set.of(net.minecraft.world.level.ChunkPos.containing(pos));
        for (int i = 1; i <= 4; i++) {
            h.assertTrue(WorkshopTickets.renew(level, pos.above(i), player.getUUID(), self) == WorkshopTickets.Result.ACTIVE,
                    "Use each miner allocation");
        }
        unit.step(level);
        h.assertTrue(unit.status == StabilizerBlock.State.LIMIT && unit.energy.getAmount() == 40_000,
                "Share owner budget with miners without charging for denied chunks");
        for (int i = 1; i <= 4; i++) WorkshopTickets.release(level, pos.above(i));
        unit.step(level);
        h.assertTrue(unit.status == StabilizerBlock.State.ACTIVE && unit.energy.getAmount() == 35_000,
                "Resume and charge exactly once");
        level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        unit.step(level);
        h.assertTrue(unit.status == StabilizerBlock.State.REDSTONE && unit.energy.getAmount() == 35_000, "Redstone pause");
        level.removeBlock(pos.west(), false);
        unit.step(level);
        h.assertTrue(unit.status == StabilizerBlock.State.ACTIVE && unit.energy.getAmount() == 30_000, "Resume");
        level.removeBlock(pos, false);
        h.assertFalse(menu.stillValid(player), "Removal invalidates the controller");
        h.succeed();
    }
}
