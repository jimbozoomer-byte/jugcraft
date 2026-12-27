package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismExcavationGameTests.build;
import static io.github.jimbozoomer.jugcraft.juganism.DigitalMinerEntity.Status;
import static io.github.jimbozoomer.jugcraft.juganism.QuantumMining.*;
import static io.github.jimbozoomer.jugcraft.juganism.CompanionMenu.*;

public final class JuganismMinerLibraryGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos BASE = new BlockPos(6, 8, 6);
    private static final MinerPlan.Rule IRON = new MinerPlan.Rule(Items.IRON_ORE, "");
    private static final MinerPlan.Rule GOLD = new MinerPlan.Rule(Items.GOLD_ORE, "");

    /** Opt-in companion to the workshop's two-process save/resume check. */
    public static void checkRestart(ServerLevel level, boolean resume) {
        var library = MinerLibrary.get(level);
        var first = new UUID(1711L, 11L);
        var second = new UUID(1711L, 12L);
        var ore = MinerPlan.DEFAULT.settings(0, Items.STONE)
                .append(IRON.replacing(Items.DIRT)).append(GOLD.replacing(Items.AIR)).append(MinerPlan.ORES);
        var skip = MinerPlan.DEFAULT.settings(MinerPlan.INVERSE, Items.AIR).append(GOLD);
        if (!resume) {
            if (library.store(first, "Quarry", ore, false) != 0
                    || library.store(second, "Quarry", skip, false) != 0
                    || library.store(first, "Remove me", skip, false) != 1)
                throw new AssertionError("Seed two private libraries");
            library.erase(first, library.entries(first).getLast());
            return;
        }
        var current = MinerPlan.DEFAULT.zone(13, -27, 30).settings(MinerPlan.IMPORT, Items.DIRT).links(1, 2, 3);
        if (library.entries(first).size() != 1 || library.entries(second).size() != 1
                || library.find(first, "quarry") != 0 || library.find(second, "QUARRY") != 0
                || !library.entries(first).getFirst().apply(current).equals(
                        current.settings(MinerPlan.IMPORT, Items.STONE).filter(ore.rules()))
                || !library.entries(second).getFirst().apply(current).equals(
                        current.settings(MinerPlan.IMPORT | MinerPlan.INVERSE, Items.AIR).filter(skip.rules())))
            throw new AssertionError("Private filter order, backfill, deletion or local links changed on restart");
    }

    @GameTest(structure = ROOM)
    public void clippedSurveyTiles(GameTestHelper h) {
        var survey = new MinerSurvey();
        for (var base : List.of(new BlockPos(-31, 4, -17), new BlockPos(0, 5, 0), new BlockPos(63, 8, 34))) {
            for (int radius : new int[]{0, 1, 8, 16, 17, 127, 128}) {
                survey.configure(MinerPlan.DEFAULT.zone(radius, -3, -3));
                survey.byChunk = true;
                var positions = new java.util.BitSet();
                var chunks = new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
                net.minecraft.world.level.ChunkPos last = null;
                while (!survey.done()) {
                    var pos = survey.target(base);
                    int dx = pos.getX() - base.getX(), dz = pos.getZ() - base.getZ();
                    int index = (dx + radius) + (dz + radius) * (2 * radius + 1);
                    h.assertTrue(Math.abs(dx) <= radius && Math.abs(dz) <= radius && pos.getY() == -3
                            && !positions.get(index), "Each column exactly once inside the square");
                    positions.set(index);
                    var tile = net.minecraft.world.level.ChunkPos.containing(pos);
                    if (!tile.equals(last)) h.assertTrue(chunks.add(tile), "A completed tile cannot be revisited");
                    last = tile;
                    survey.advance();
                }
                h.assertTrue(positions.cardinality() == survey.total(), "All columns covered");
            }
        }
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var base = h.absolutePos(BASE);
        owner.snapTo(Vec3.atBottomCenterOf(base.south(3)));
        var miner = build(owner, base, MinerPlan.DEFAULT.zone(128, -3, 71).append(IRON));
        var live = miner.survey;
        live.byChunk = true;
        for (int i = 0; i < 14238; i++) live.advance();
        var target = live.target(base);
        var tag = miner.saveWithoutMetadata(world.registryAccess());
        miner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
        h.assertTrue(live.byChunk && live.target(base).equals(target), "Resume inside this tile");
        tag.remove("byChunk");
        miner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
        h.assertTrue(!live.byChunk && live.target(base).equals(base.offset(-128 + 14238 / 75,
                71 - 14238 % 75 - base.getY(), -128)), "Resume legacy row order");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void displayDataAndAnchorLimits(GameTestHelper h) {
        var world = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(BASE);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        var m = build(owner, pos, MinerPlan.DEFAULT.zone(128, 30, 30));
        h.assertTrue(!m.operate(owner, DigitalMinerMenu.START, ItemStack.EMPTY)
                && m.warning() == Status.NO_FILTER, "Blank draft warns before any work");
        var tag = m.getUpdateTag(world.registryAccess());
        h.assertTrue(tag.size() == 1 && tag.getStringOr("panel", "").equals("NO_FILTER"), "Only send the public warning");
        m.install(world, MinerPlan.DEFAULT.append(IRON));
        h.assertTrue(m.warning() == Status.IDLE, "Reset clears warning even when unlit");
        var home = java.util.Set.of(net.minecraft.world.level.ChunkPos.containing(pos));
        var far = pos.offset(128, 0, -128);
        var id = owner.getUUID();
        h.assertTrue(WorkshopTickets.renew(world, pos, null, home, far) == WorkshopTickets.Result.OWNER
                && WorkshopTickets.renew(world, pos, id, home, far.east()) == WorkshopTickets.Result.UNAVAILABLE
                && WorkshopTickets.renew(world, pos, id, home, pos) == WorkshopTickets.Result.UNAVAILABLE,
                "Only the present owner can reserve one distinct survey chunk within the zone");
        try {
            for (int i = 1; i <= 3; i++)
                h.assertTrue(WorkshopTickets.renew(world, pos.above(i), id, home) == WorkshopTickets.Result.ACTIVE,
                        "Share the regular anchor quota");
            h.assertTrue(WorkshopTickets.renew(world, pos, id, home, far) == WorkshopTickets.Result.LIMIT,
                    "Home and distant slots must both fit");
            WorkshopTickets.release(world, pos.above(3));
            h.assertTrue(WorkshopTickets.renew(world, pos, id, home, far) == WorkshopTickets.Result.ACTIVE
                    && WorkshopTickets.renew(world, pos, id, home, far) == WorkshopTickets.Result.ACTIVE,
                    "Renew the same read without a second allocation");
            WorkshopTickets.release(world, pos.above(2));
            h.assertTrue(WorkshopTickets.renew(world, pos.above(2), id, home, far) == WorkshopTickets.Result.LIMIT,
                    "Only one distant survey per owner");
            WorkshopTickets.release(world, pos);
            h.assertTrue(WorkshopTickets.renew(world, pos.above(2), id, home) == WorkshopTickets.Result.ACTIVE
                    && WorkshopTickets.renew(world, pos.above(3), id, home) == WorkshopTickets.Result.ACTIVE
                    && WorkshopTickets.renew(world, pos, id, home) == WorkshopTickets.Result.ACTIVE,
                    "Releasing the survey restores both slots");
        } finally {
            for (int i = 0; i <= 3; i++) WorkshopTickets.release(world, pos.above(i));
        }
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void rulePriorityAndLegacySettings(GameTestHelper h) {
        var plan = MinerPlan.DEFAULT.settings(0, Items.STONE)
                .append(IRON.replacing(Items.DIRT)).append(GOLD.replacing(Items.AIR)).append(MinerPlan.ORES);
        var iron = Blocks.IRON_ORE.defaultBlockState();
        h.assertTrue(plan.accepts(iron) && plan.supplyIndex(iron) == 1 && plan.supply(1) == Items.DIRT,
                "First rule determines backfill");
        h.assertTrue(plan.supply(2) == Items.AIR && plan.supplyIndex(Blocks.DIAMOND_ORE.defaultBlockState()) == 0
                && plan.supply(0) == Items.STONE && plan.append(IRON) == plan, "Explicit air, inherited and duplicate rules");
        var inverse = plan.settings(MinerPlan.INVERSE, Items.STONE);
        h.assertTrue(!inverse.accepts(iron) && inverse.accepts(Blocks.DIRT.defaultBlockState())
                && inverse.supplyIndex(iron) == 0, "Excluded rules do not provide fill");
        var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var tag = MinerPlan.CODEC.encodeStart(ops, plan).getOrThrow();
        h.assertTrue(MinerPlan.CODEC.parse(ops, tag).getOrThrow().equals(plan), "Round trip all three modes");
        var old = MinerPlan.Rule.CODEC.encodeStart(ops, IRON).getOrThrow();
        h.assertTrue(!old.asCompound().orElseThrow().contains("replace")
                && MinerPlan.Rule.CODEC.parse(ops, old).getOrThrow().fill().isEmpty(), "Legacy sample with no replace field");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void independentBackfillAndResume(GameTestHelper h) {
        var w = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(BASE);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        var plan = MinerPlan.DEFAULT.zone(0, pos.getY() - 3, pos.getY() - 1).settings(0, Items.COBBLESTONE)
                .append(IRON.replacing(Items.DIRT)).append(GOLD.replacing(Items.AIR)).append(MinerPlan.ORES);
        var miner = build(owner, pos, plan);
        h.assertTrue(!miner.install(w, plan.filter(List.of(GOLD.replacing(Items.CHEST))))
                && !miner.install(w, plan.filter(List.of(GOLD.replacing(Items.IRON_ORE)))), "No inventories or ore generation");
        w.setBlockAndUpdate(pos.below(), Blocks.IRON_ORE.defaultBlockState());
        w.setBlockAndUpdate(pos.below(2), Blocks.GOLD_ORE.defaultBlockState());
        w.setBlockAndUpdate(pos.below(3), Blocks.DIAMOND_ORE.defaultBlockState());
        var top = new MinerPorts(miner, true);
        var dirt = new ItemStack(Items.DIRT, 3);
        var named = dirt.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keep"));
        h.assertTrue(top.getSlotsForFace(Direction.UP).length == 7 && !top.canPlaceItem(0, dirt)
                && top.canPlaceItem(1, dirt) && !top.canPlaceItem(1, named)
                && !top.canTakeItemThroughFace(1, dirt, Direction.UP), "Top port and component safety");
        top.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
        miner.energy().setAmount(RESERVE);
        miner.enabled = true;
        miner.step(w);
        h.assertTrue(miner.status == Status.NEED_FILL && miner.supplyIndex() == 1
                && miner.energy().getAmount() == RESERVE, "Wait for rule one, even with fallback available");
        top.setItem(1, dirt);
        for (int i = 0; i < 4; i++) miner.step(w);
        var paid = miner.energy().getAmount();
        var hold = top.removeItem(1, 3);
        miner.step(w);
        h.assertTrue(miner.paid == 4 && miner.status == Status.NEED_FILL && miner.energy().getAmount() == paid
                && w.getBlockState(pos.below()).is(Blocks.IRON_ORE), "No free dig or lost progress");
        top.setItem(1, hold);
        var save = miner.saveWithoutMetadata(w.registryAccess());
        miner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), save));
        for (int i = 4; i < 30; i++) miner.step(w);
        h.assertTrue(miner.mined == 3 && top.getItem(1).getCount() == 2 && top.getItem(0).getCount() == 3
                && w.getBlockState(pos.below()).is(Blocks.DIRT) && w.isEmptyBlock(pos.below(2))
                && w.getBlockState(pos.below(3)).is(Blocks.COBBLESTONE)
                && miner.energy().getAmount() == RESERVE - 30 * 4000, "Three independent paid outputs " + miner.status);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void importsOnlyTheRequestedSupply(GameTestHelper h) {
        var w = h.getLevel();
        var owner = TestPlayers.survivor(h);
        var pos = h.absolutePos(BASE);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        var plan = MinerPlan.DEFAULT.zone(0, pos.getY()-1, pos.getY()-1).settings(MinerPlan.IMPORT, Items.COBBLESTONE)
                .append(GOLD).append(IRON.replacing(Items.DIRT));
        var miner = build(owner, pos, plan);
        w.setBlockAndUpdate(pos.below(), Blocks.IRON_ORE.defaultBlockState());
        w.setBlockAndUpdate(pos.above(2), Blocks.BARREL.defaultBlockState());
        var top = (net.minecraft.world.Container)w.getBlockEntity(pos.above(2));
        top.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
        top.setItem(1, new ItemStack(Items.DIRT, 9));
        miner.energy().setAmount(RESERVE);
        miner.enabled = true;
        for (int i = 0; i < 10; i++) miner.step(w);
        h.assertTrue(miner.mined == 1 && top.getItem(1).isEmpty() && top.getItem(0).getCount() == 5
                && miner.getItem(FILLER).isEmpty() && miner.getItem(FILLER+2).getCount() == 8,
                "Only the requested stack, in the right slot " + miner.status);
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void libraryPrivacyAndOldSettings(GameTestHelper h) {
        var world = h.getLevel();
        var library = MinerLibrary.get(world);
        UUID owner = UUID.randomUUID(), visitor = UUID.randomUUID();
        var plan = MinerPlan.DEFAULT.zone(32, 1, 6).settings(MinerPlan.SILK | MinerPlan.INVERSE, Items.DIRT)
                .links(1, 2, 3).append(IRON.replacing(Items.COBBLESTONE));
        h.assertTrue(library.store(owner, "Bad/name", plan, false) < 0
                && library.store(owner, "a".repeat(25), plan, false) < 0
                && library.store(owner, "Blank", MinerPlan.DEFAULT, false) < 0, "No control characters, long or empty lists");
        for (int i = 0; i < MinerLibrary.LIMIT; i++)
            h.assertTrue(library.store(owner, "Run " + i, plan, false) == i, "Save " + i);
        h.assertTrue(library.store(owner, "Another", plan, false) < 0
                && library.store(owner, "Run 0", plan, false) < 0
                && library.store(visitor, "Run 0", plan, false) == 0, "Bounded and private names");
        var ops = world.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var tag = MinerLibrary.CODEC.encodeStart(ops, library).getOrThrow();
        var loaded = MinerLibrary.CODEC.parse(ops, tag).getOrThrow();
        var live = MinerPlan.DEFAULT.settings(MinerPlan.IMPORT, Items.AIR).links(9, 10, 11);
        var copy = loaded.entries(owner).getFirst().apply(live);
        h.assertTrue(copy.equals(live.settings(MinerPlan.IMPORT | MinerPlan.INVERSE, Items.DIRT).filter(plan.rules())),
                "Save filters and fill only, leave network, silk, redstone, import and area unchanged");
        h.assertTrue(loaded.store(owner, "rUN 0", plan.filter(List.of(GOLD)), true) == 0
                && loaded.entries(visitor).getFirst().rules().equals(plan.rules()), "Replace in place, owner only");
        loaded.erase(owner, loaded.entries(owner).getFirst());
        h.assertTrue(loaded.entries(owner).size() == 11 && loaded.entries(visitor).size() == 1, "Private deletion");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void typedSelectionsStayDraftOnly(GameTestHelper h) {
        var owner = TestPlayers.survivor(h);
        var other = TestPlayers.survivor(h);
        var pos = h.absolutePos(BASE);
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(3)));
        var plan = MinerPlan.DEFAULT.append(MinerPlan.ORES);
        var m = build(owner, pos, plan);
        var menu = new CompanionMenu(3, owner.getInventory(), m, null);
        var gold = new MinerEdit(3, MinerEdit.FILTER, "minecraft:gold_ore", "");
        h.assertTrue(!menu.submit(other, gold) && !menu.submit(owner, new MinerEdit(4, MinerEdit.FILE, "Bad", "")),
                "Reject wrong player or window");
        menu.clickMenuButton(owner, CLEAR);
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "minecraft:chest", ""));
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "minecraft:iron_ore", "fake:tag"));
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "not a valid ID", "*"));
        h.assertTrue(menu.size() == 0, "Unsupported blocks, unknown tags and bad IDs rejected");
        menu.submit(owner, gold);
        menu.submit(owner, gold);
        h.assertTrue(menu.size() == 1 && menu.message() == 22, "Reject duplicate selection");
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "minecraft:iron_ore", "minecraft:iron_ores"));
        h.assertTrue(menu.size() == 2 && menu.mode(1).equals("#minecraft:iron_ores"), "Valid named tag " + menu.size());
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "minecraft:iron_ore", "*"));
        menu.submit(owner, new MinerEdit(3, MinerEdit.FILTER, "minecraft:gold_ore", "*"));
        h.assertTrue(menu.size() == 3 && menu.mode(2).equals("minecraft:*"), "One mod rule regardless of sample");
        menu.submit(owner, new MinerEdit(3, MinerEdit.RADIUS, "128", ""));
        menu.submit(owner, new MinerEdit(3, MinerEdit.RADIUS, "129", ""));
        menu.submit(owner, new MinerEdit(3, MinerEdit.LOW, "-63", ""));
        menu.submit(owner, new MinerEdit(3, MinerEdit.HIGH, "-64", ""));
        h.assertTrue(menu.field(0) == 128 && menu.field(1) == -63 && menu.field(2) == 60 && menu.message() == 24,
                "Typed bounds reject out-of-range and crossed heights");
        owner.getInventory().setItem(2, new ItemStack(Items.DIRT));
        menu.clickMenuButton(owner, SELECT + 2);
        menu.clickMenuButton(owner, BACKFILL + 1);
        menu.clickMenuButton(owner, FIRST + 1);
        h.assertTrue(menu.custom(0) && menu.override(0).is(Items.DIRT) && !menu.custom(1), "Fill follows first rule");
        var save = new MinerEdit(3, MinerEdit.FILE, "Iron and gold", "");
        menu.submit(owner, save);
        h.assertTrue(menu.lists() == 1 && menu.entryName(0).equals("Iron and gold") && menu.entrySize(0) == 3,
                "Named list visible");
        menu.clickMenuButton(owner, REMOVE + 2);
        menu.submit(owner, save);
        h.assertTrue(menu.message() == 17 && menu.entrySize(0) == 3, "Replace confirmation");
        menu.submit(owner, save);
        h.assertTrue(menu.message() == 15 && menu.entrySize(0) == 2, "Confirmed replace");
        menu.clickMenuButton(owner, CLEAR);
        menu.clickMenuButton(owner, RESTORE);
        h.assertTrue(menu.size() == 2 && menu.custom(0) && m.survey.plan.equals(plan), "Restored draft, untouched machine");
        menu.clickMenuButton(owner, ERASE);
        menu.clickMenuButton(owner, PULL);
        menu.clickMenuButton(owner, ERASE);
        h.assertTrue(menu.lists() == 1 && menu.message() == 19, "Intervening action disarms delete");
        menu.clickMenuButton(owner, ERASE);
        h.assertTrue(menu.lists() == 0, "Confirmed delete");
        owner.snapTo(Vec3.atBottomCenterOf(pos.south(30)));
        h.assertFalse(menu.submit(owner, gold), "Reject stale local menu");
        h.succeed();
    }
}
