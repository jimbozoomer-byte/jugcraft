package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.blueprint.Blueprint;
import io.github.jimbozoomer.jugcraft.blueprint.BlueprintLibrary;
import io.github.jimbozoomer.jugcraft.blueprint.JugcraftBlueprints;
import io.github.jimbozoomer.jugcraft.blueprint.SurveyStakeBlockEntity;
import io.github.jimbozoomer.jugcraft.drone.BuildJobs;
import io.github.jimbozoomer.jugcraft.party.UseMode;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.craft;
import static io.github.jimbozoomer.jugcraft.juganism.JuganismGearGameTests.item;
import static io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderEntity.*;
import static io.github.jimbozoomer.jugcraft.juganism.BlueprintBuilderMenu.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class JuganismBuilderGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private record Rig(GameTestHelper h, ServerLevel world, ServerPlayer actor, BlockPos base,
                       BlueprintBuilderEntity unit, BlueprintBuilderMenu menu, SurveyStakeBlockEntity stake) {
        BlockPos cell(int index) { return stake.site().blockPos(index); }
        void click(int button) {
            h.assertTrue(menu.clickMenuButton(actor, button), "Control " + button + " from " + unit.status());
        }
        void expect(Status expected) {
            h.assertTrue(unit.status() == expected && menu.status() == expected,
                    "Expected " + expected + ", got " + unit.status() + " at " + menu.target());
        }
        void checkUntouched() {
            h.assertTrue(world.isEmptyBlock(cell(0)) && unit.energy.getAmount() == COST * 3
                    && unit.getItem(0).getCount() == 3, "No unapproved work or charges");
        }
    }

    private static Rig setup(GameTestHelper h, String row) {
        var world = h.getLevel();
        var actor = TestPlayers.survivor(h);
        var base = h.absolutePos(new BlockPos(6, 2, 10));
        var pos = base.north(3);
        var feet = base.south();
        world.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        actor.snapTo(Vec3.atBottomCenterOf(feet));
        world.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var state = Juganism.blueprintBuilder.defaultBlockState();
        world.setBlockAndUpdate(base, state);
        Juganism.blueprintBuilder.setPlacedBy(world, base, state, actor, new ItemStack(Juganism.blueprintBuilder));
        var unit = (BlueprintBuilderEntity) world.getBlockEntity(base);
        world.setBlockAndUpdate(pos, JugcraftBlueprints.STAKE.defaultBlockState());
        var stake = (SurveyStakeBlockEntity) world.getBlockEntity(pos);
        try {
            String json = """
                    {"format":1, "name":"Builder %s", "palette":{"P":"#minecraft:planks","S":"minecraft:stone",
                    "D":"minecraft:stone_slab[type=double]","R":"minecraft:oak_stairs[facing=east,half=top]",
                    "C":"minecraft:chest","W":"minecraft:water"}, "layers":[["%s"]], "anchor":[1,0,2]}
                    """.formatted(row, row);
            stake.setup(BlueprintLibrary.importText(world.getServer(), json).id, Rotation.NONE, actor.getUUID());
        } catch (Blueprint.Invalid bad) {
            throw new AssertionError(bad.getMessage());
        }
        for (int n = 0; n < stake.site().size(); n++) world.removeBlock(stake.site().blockPos(n), false);
        unit.energy.setAmount(COST * 3);
        unit.setItem(0, new ItemStack(Items.STONE, 3));
        var menu = new BlueprintBuilderMenu(1, actor.getInventory(), unit);
        return new Rig(h, world, actor, base, unit, menu, stake);
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void scheduledWorkChargesOnlyNewBlocks(GameTestHelper h) {
        var r = setup(h, "SPDR");
        var first = r.cell(0);
        var plank = r.cell(1);
        var slab = r.cell(2);
        var stair = r.cell(3);
        var stakePos = r.stake.getBlockPos();
        r.world.setBlockAndUpdate(first, Blocks.STONE.defaultBlockState());
        r.unit.setItem(1, new ItemStack(Items.BIRCH_PLANKS));
        r.unit.setItem(2, new ItemStack(Items.STONE_SLAB));
        r.unit.setItem(3, new ItemStack(Items.STONE_SLAB));
        r.unit.setItem(4, new ItemStack(Items.OAK_STAIRS));
        r.click(RATE);
        r.click(RATE);
        h.assertTrue(r.menu.speed() == 2, "Select ten ticks between batches");
        r.click(START);
        r.expect(Status.BUILDING);
        h.assertFalse(r.menu.clickMenuButton(r.actor, START), "Repeated start not accepted");
        h.runAfterDelay(12, () -> {
            h.assertTrue(r.world.getBlockState(plank).is(Blocks.BIRCH_PLANKS) && r.world.isEmptyBlock(slab)
                    && r.unit.energy.getAmount() == 2 * COST && r.unit.getItem(0).getCount() == 3
                    && r.menu.progress() == 2 && r.menu.total() == 4, "One placement per interval");
            h.assertTrue(plank.equals(r.unit.aim()) && r.unit.lastShot() >= 0, "Renderer target");
            r.click(PAUSE);
        });
        h.runAfterDelay(21, () -> {
            r.expect(Status.PAUSED);
            h.assertTrue(r.world.isEmptyBlock(slab), "No queued shot while paused");
            r.click(START);
        });
        h.runAfterDelay(45, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(r.world.getBlockState(slab).getValue(SLAB_TYPE) == SlabType.DOUBLE
                    && r.unit.getItem(2).isEmpty() && r.unit.getItem(3).isEmpty(), "Two halves paid");
            h.assertTrue(r.world.getBlockState(stair).getValue(HORIZONTAL_FACING) == Direction.EAST
                    && r.unit.energy.getAmount() == 0 && r.menu.energy() == 0, "Stair orientation and exact JE");
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(r.world.isEmptyBlock(stakePos), "Normal completed stake cleanup");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void missingSuppliesPowerAndRecovery(GameTestHelper h) {
        var r = setup(h, "D");
        var pos = r.cell(0);
        var half = new ItemStack(Items.STONE_SLAB);
        r.unit.setItem(1, half);
        r.unit.energy.setAmount(17);
        r.click(START);
        h.runAfterDelay(10, () -> {
            r.expect(Status.NEED_BLOCK);
            h.assertTrue(r.menu.requested().is(Items.STONE_SLAB) && r.menu.requested().getCount() == 2
                    && r.menu.target().equals(pos) && half.getCount() == 1, "Missing item, target and count");
            r.unit.setItem(2, new ItemStack(Items.STONE_SLAB));
        });
        h.runAfterDelay(18, () -> r.click(START));
        h.runAfterDelay(28, () -> {
            r.expect(Status.NEED_POWER);
            h.assertTrue(r.unit.energy.getAmount() == 17 && r.world.isEmptyBlock(pos), "No partial payment");
            var tablet = new ItemStack(Juganism.energyTablet);
            Chargeable.setEnergy(tablet, COST);
            r.actor.getInventory().setItem(9, tablet);
            h.assertTrue(!r.menu.quickMoveStack(r.actor, SLOTS).isEmpty(), "Shift-click energy slot");
        });
        h.runAfterDelay(36, () -> r.click(START));
        h.runAfterDelay(46, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(Chargeable.energy(r.unit.getItem(BATTERY)) == 17 && r.world.getBlockState(pos).is(Blocks.STONE_SLAB),
                    "Draw only the shortfall from the Energy Tablet");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void occupiedAndManualCellsAreNeverReplaced(GameTestHelper h) {
        var r = setup(h, "SC");
        r.world.setBlockAndUpdate(r.cell(0), Blocks.CHEST.defaultBlockState());
        var chest = (net.minecraft.world.Container) r.world.getBlockEntity(r.cell(0));
        chest.setItem(0, new ItemStack(Items.DIAMOND, 7));
        r.click(START);
        h.runAfterDelay(12, () -> {
            r.expect(Status.OCCUPIED);
            h.assertTrue(chest.getItem(0).getCount() == 7 && r.unit.energy.getAmount() == 3 * COST
                    && r.unit.getItem(0).getCount() == 3, "The chest and its contents are intact");
            r.world.setBlockAndUpdate(r.cell(0), Blocks.STONE.defaultBlockState());
        });
        h.runAfterDelay(19, () -> r.click(START));
        h.runAfterDelay(30, () -> {
            r.expect(Status.HAND_BUILD);
            h.assertTrue(r.unit.energy.getAmount() == COST * 3 && r.world.isEmptyBlock(r.cell(1)),
                    "Leave container placements to the owner");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void ownershipChangesInvalidateWork(GameTestHelper h) {
        var r = setup(h, "SSS");
        var stranger = TestPlayers.survivor(h);
        stranger.snapTo(Vec3.atBottomCenterOf(r.base.south()));
        h.assertFalse(r.unit.assign(stranger) || r.unit.canOpen(stranger) || r.menu.clickMenuButton(stranger, START),
                "Guest cannot take ownership or send a stale request");
        var named = new ItemStack(Items.STONE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Sample"));
        h.assertFalse(r.menu.getSlot(0).mayPlace(named) || r.unit.canPlaceItem(0, new ItemStack(Items.CHEST))
                || r.unit.canTakeItemThroughFace(0, r.unit.getItem(0), Direction.DOWN), "Components and extraction");
        r.click(START);
        r.stake.setup(r.stake.blueprint().id, Rotation.NONE, stranger.getUUID());
        h.runAfterDelay(11, () -> {
            r.expect(Status.CHANGED);
            r.checkUntouched();
        });
        h.runAfterDelay(19, () -> {
            r.click(START);
            r.expect(Status.WRONG_OWNER);
            r.checkUntouched();
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void saveRetainsItemsAndEnergyButNotPermission(GameTestHelper h) {
        var r = setup(h, "SS");
        r.click(START);
        var registry = r.world.registryAccess();
        var saved = r.unit.saveWithoutMetadata(registry);
        var tag = r.unit.getUpdateTag(registry);
        h.assertFalse(tag.contains("Items") || tag.contains("owner") || tag.contains("je"), "Public aim packet only");
        r.unit.clearContent();
        r.unit.energy.setAmount(0);
        r.unit.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registry, saved));
        h.runAfterDelay(11, () -> {
            r.expect(Status.IDLE);
            h.assertTrue(r.unit.canOpen(r.actor) && !r.unit.getBlockState().getValue(LIT), "Owner survives, run stops");
            r.checkUntouched();
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 110)
    public void aDroneKeepsItsReservedCell(GameTestHelper h) {
        var r = setup(h, "S");
        r.stake.serverTick(r.world);
        var target = BuildJobs.sources().stream()
                .flatMap(source -> source.openTargets(r.world, r.base, 16, r.actor.getUUID(), UseMode.PERSONAL, 4).stream())
                .filter(job -> job.pos().equals(r.cell(0))).findFirst().orElseThrow();
        r.unit.energy.setAmount(17);
        var tablet = item("energy_tablet");
        Chargeable.setEnergy(tablet, COST);
        r.unit.setItem(BATTERY, tablet);
        var depot = UUID.randomUUID();
        h.assertTrue(target.source().reserve(r.world, target, depot, r.world.getGameTime() + 60), "Drone reservation");
        r.click(START);
        h.runAfterDelay(11, () -> {
            r.expect(Status.RESERVED);
            h.assertTrue(r.world.isEmptyBlock(r.cell(0)) && r.unit.getItem(0).getCount() == 3
                    && r.unit.energy.getAmount() == 17 && Chargeable.energy(tablet) == COST,
                    "A failed reservation does not drain the tablet");
            target.source().release(r.world, target, depot);
        });
        h.runAfterDelay(19, () -> r.click(START));
        h.runAfterDelay(30, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(r.unit.getItem(0).getCount() == 2 && r.unit.energy.getAmount() == 0 && Chargeable.energy(tablet) == 17,
                    "Builder takes over after release, only once");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void recipeAndMiningConserveCharge(GameTestHelper h) {
        var r = setup(h, "S");
        var tablet = item("energy_tablet");
        Chargeable.setEnergy(tablet, 727_105);
        var result = craft(h, item("reinforced_alloy"), item("blueprint_table"), item("reinforced_alloy"),
                item("advanced_circuit"), item("steel_casing"), item("advanced_circuit"),
                item("steel_ingot"), tablet, item("steel_ingot"));
        h.assertTrue(result.is(Juganism.blueprintBuilder.asItem()) && Chargeable.energy(result) == 727_105,
                "Use a Blueprint Table, retain the entire input tablet charge");
        h.assertTrue(io.github.jimbozoomer.jugcraft.guide.ContentFamily.of(result.getItem())
                == io.github.jimbozoomer.jugcraft.guide.ContentFamily.JUGANISM, "Search by JugFactory or JUGANISM");
        var drops = net.minecraft.world.level.block.Block.getDrops(r.unit.getBlockState(), r.world, r.base,
                r.unit, r.actor, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && Chargeable.energy(drops.getFirst()) == 3 * COST
                && !drops.getFirst().has(DataComponents.CONTAINER), "Only JE rides in the mined machine");
        r.world.destroyBlock(r.base, true);
        var box = new net.minecraft.world.phys.AABB(r.base).inflate(1);
        int stone = r.world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)
                .stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
                .filter(stack -> stack.is(Items.STONE)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(stone == 3 && !r.menu.stillValid(r.actor), "Builder contents drop once, got " + stone);
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 55)
    public void adjacentInventoryNeedsExplicitSelection(GameTestHelper h) {
        var r = setup(h, "P");
        var pos = r.cell(0);
        var side = r.base.west();
        r.world.setBlockAndUpdate(side, Blocks.BARREL.defaultBlockState());
        var barrel = (net.minecraft.world.Container) r.world.getBlockEntity(side);
        var protectedItem = new ItemStack(Items.BIRCH_PLANKS);
        protectedItem.set(DataComponents.CUSTOM_NAME, Component.literal("Keep me"));
        barrel.setItem(0, protectedItem);
        barrel.setItem(1, new ItemStack(Items.SPRUCE_PLANKS, 3));
        r.click(START);
        h.assertFalse(r.menu.clickMenuButton(r.actor, SOURCE), "Cannot switch during the job");
        h.runAfterDelay(11, () -> {
            r.expect(Status.NEED_BLOCK);
            h.assertTrue(barrel.getItem(1).getCount() == 3 && r.menu.source() == LOCAL, "Local only by default");
            r.click(SOURCE);
        });
        h.runAfterDelay(19, () -> r.click(START));
        h.runAfterDelay(30, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(r.menu.source() == ADJACENT && r.world.getBlockState(pos).is(Blocks.SPRUCE_PLANKS)
                    && barrel.getItem(0).getCount() == 1 && barrel.getItem(1).getCount() == 2,
                    "Use exactly one unmodified matching block");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 65)
    public void linkedStockChecksLiveFrequencyEachShot(GameTestHelper h) {
        var r = setup(h, "PPP");
        var rack = JuganismQioGameTests.mounted(h, r.actor);
        r.actor.snapTo(Vec3.atBottomCenterOf(r.base.south()));
        rack.tune(6);
        var stock = QioStorage.get(r.world).open(rack.channel());
        var wood = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.SPRUCE_PLANKS);
        h.assertTrue(stock.insert(wood, 5) == 5, "Stock a personal drive");
        var pad = new ItemStack(Juganism.portableDashboard);
        pad.set(Juganism.qioFrequency, 6);
        h.assertTrue(r.unit.link(r.actor, pad) && r.menu.source() == 6, "Bind from held dashboard");
        r.click(RATE);
        r.click(RATE);
        r.click(START);
        h.assertFalse(r.unit.link(r.actor, pad), "No rebind during work");
        h.runAfterDelay(11, () -> {
            h.assertTrue(stock.amount(wood) == 4 && r.unit.energy.getAmount() == COST * 2, "One withdrawal");
            rack.tune(1);
        });
        h.runAfterDelay(23, () -> {
            r.expect(Status.QIO_OFFLINE);
            h.assertTrue(stock.amount(wood) == 4 && r.unit.energy.getAmount() == COST * 2, "No stale drive access");
            rack.tune(-1);
        });
        h.runAfterDelay(27, () -> r.click(START));
        h.runAfterDelay(50, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(stock.amount(wood) == 2 && r.unit.energy.getAmount() == 0, "No double withdrawal on retry");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM)
    public void wetBlueprintCannotOverwriteContainers(GameTestHelper h) {
        var r = setup(h, "SW");
        r.click(START);
        r.expect(Status.WET_PLAN);
        var basin = r.stake.getBlockPos().north(2);
        r.world.setBlockAndUpdate(basin, Blocks.CHEST.defaultBlockState().setValue(WATERLOGGED, true));
        var chest = (net.minecraft.world.Container) r.world.getBlockEntity(basin);
        chest.setItem(0, new ItemStack(Items.DIAMOND, 3));
        r.stake.site().fillFluids(r.world, r.actor.getUUID());
        h.assertTrue(r.world.getBlockEntity(basin) == chest && chest.getItem(0).getCount() == 3,
                "Do not erase a waterlogged container");
        r.world.removeBlock(basin, false);
        r.stake.site().fillFluids(r.world, r.actor.getUUID());
        h.assertTrue(r.world.getBlockState(basin).is(Blocks.WATER), "Ordinary basin still fills");
        h.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 45)
    public void claimChangeStopsTheOwnerMidJob(GameTestHelper h) {
        var r = setup(h, "SSS");
        var other = TestPlayers.survivor(h);
        var land = LandRegistry.get(r.world.getServer());
        var book = Ledger.get(r.world.getServer()).book();
        var key = LandRegistry.keyOf(r.base);
        r.click(START);
        h.assertTrue(land.assign(book, key, book.account(other.getUUID(), "NewPlotOwner"), 0).ok(), "Transfer land");
        h.runAfterDelay(12, () -> {
            try {
                r.expect(Status.PROTECTED);
                r.checkUntouched();
                h.assertFalse(r.menu.stillValid(r.actor) || r.menu.clickMenuButton(r.actor, SOURCE),
                        "An old screen cannot change the supply mode");
            } finally {
                land.abandon(other, book, key, true, 0);
            }
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 32)
    public void maxSpeedStillChargesEachCellAndStopsAtItsBudget(GameTestHelper h) {
        var r = setup(h, "SSSSSSSSSSSS");
        r.unit.setItem(0, new ItemStack(Items.STONE, 12));
        r.actor.getInventory().setItem(9, new ItemStack(Juganism.speedUpgrade, 12));
        r.actor.getInventory().setItem(10, new ItemStack(Juganism.energyUpgrade, 10));
        r.menu.quickMoveStack(r.actor, SLOTS);
        r.menu.quickMoveStack(r.actor, SLOTS + 1);
        h.assertTrue(r.menu.speed() == 3 && r.menu.cost() == 3_000 && r.menu.batch() == 9
                && r.actor.getInventory().getItem(9).getCount() == 4 && r.actor.getInventory().getItem(10).getCount() == 2,
                "Eight of each upgrade, 5% savings each, one extra cell per Speed Upgrade");
        r.unit.energy.setAmount(30_001);
        r.click(START);
        h.runAfterDelay(5, () -> {
            r.expect(Status.BUILDING);
            h.assertTrue(r.menu.progress() == 9 && r.menu.energy() == 3001, "Only one batch ran");
        });
        h.runAfterDelay(9, () -> {
            r.expect(Status.NEED_POWER);
            h.assertTrue(r.menu.progress() == 10 && r.menu.energy() == 1 && r.unit.getItem(0).getCount() == 2,
                    "No overdraft in the second batch");
            h.succeed();
        });
    }

    @GameTest(structure = ROOM, maxTicks = 50)
    public void slowSpeedAndStakeFinishingFirst(GameTestHelper h) {
        var r = setup(h, "SS");
        var first = r.cell(0);
        var second = r.cell(1);
        r.world.setBlockAndUpdate(second, Blocks.STONE.defaultBlockState());
        r.click(RATE);
        r.click(START);
        h.runAfterDelay(17, () -> r.checkUntouched());
        h.runAfterDelay(24, () -> h.assertTrue(r.world.getBlockState(first).is(Blocks.STONE)
                && r.unit.energy.getAmount() == COST * 2, "One placement after twenty ticks"));
        h.runAfterDelay(44, () -> {
            r.expect(Status.COMPLETE);
            h.assertTrue(r.menu.progress() == 2 && r.unit.energy.getAmount() == COST * 2,
                    "Tail is free even when the stake verifies first");
            h.succeed();
        });
    }
}
