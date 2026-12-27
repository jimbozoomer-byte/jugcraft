package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.JsonOps;
import io.github.jimbozoomer.jugcraft.test.TestPlayers;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

import static io.github.jimbozoomer.jugcraft.juganism.SorterMenu.Edit.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

public final class JuganismSorterGameTests {
    private static final String ROOM = "jugcraft-test:arms_arena";
    private static final BlockPos AT = new BlockPos(4, 3, 4);

    private static BarrelBlockEntity barrel(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, Blocks.BARREL);
        return h.getBlockEntity(pos, BarrelBlockEntity.class);
    }

    private record Rig(SorterEntity sorter, ServerPlayer player, SorterMenu menu, BarrelBlockEntity source) {
        boolean send(GameTestHelper h) { return sorter.send(h.getLevel(), Direction.EAST); }
        void edit(GameTestHelper h, int button) {
            h.assertTrue(menu.clickMenuButton(player, button), "Rejected sorter button " + button);
        }
    }

    private static Rig rig(GameTestHelper h) {
        var source = barrel(h, AT.west());
        h.setBlock(AT, Juganism.sorter.defaultBlockState().setValue(FACING, Direction.EAST));
        var sorter = h.getBlockEntity(AT, SorterEntity.class);
        var player = TestPlayers.survivor(h);
        player.snapTo(Vec3.atBottomCenterOf(sorter.getBlockPos().south()));
        var menu = new SorterMenu(31, player.getInventory(), sorter);
        return new Rig(sorter, player, menu, source);
    }

    private static Rig batch(GameTestHelper h) {
        var r = rig(h);
        r.sorter.assign(0, new ItemStack(Items.APPLE));
        r.edit(h, MIN_UP_8.button(0));
        for (int i = 0; i < 6; i++) r.edit(h, MAX_DOWN_8.button(0));
        h.assertTrue(r.menu.minimum(0) == 9 && r.menu.maximum(0) == 16, "Filter uses 9-16");
        return r;
    }

    @GameTest(structure = ROOM)
    public void sorterCountsIdenticalStacksAndPreservesComponents(GameTestHelper h) {
        var r = batch(h);
        var target = barrel(h, AT.east());
        var named = new ItemStack(Items.APPLE, 7);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Orchard"));
        r.source.setItem(0, named);
        r.source.setItem(1, new ItemStack(Items.APPLE, 7));
        r.edit(h, SorterMenu.EJECT);
        h.assertTrue(!r.send(h) && target.isEmpty() && r.source.countItem(Items.APPLE) == 14,
                "Distinct components cannot add up to a batch or leak to fallback");
        r.source.setItem(2, named.copyWithCount(12));
        h.assertTrue(r.send(h) && target.countItem(Items.APPLE) == 16 && r.source.countItem(Items.APPLE) == 10
                && target.getItem(0).getHoverName().getString().equals("Orchard") && r.source.getItem(1).getCount() == 7,
                "Aggregate identical slots, preserve components and stop at the maximum");
        h.assertTrue(!r.send(h), "Short leftovers stay at the source");
        h.succeed();
    }

    private static void leaveSpace(BarrelBlockEntity target, int room) {
        for (int i = 1; i < target.getContainerSize(); i++) target.setItem(i, new ItemStack(Items.STONE, 64));
        target.setItem(0, new ItemStack(Items.APPLE, 64 - room));
    }

    @GameTest(structure = ROOM)
    public void sorterRollsBackSplitDeliveriesAndRotation(GameTestHelper h) {
        var r = batch(h);
        r.edit(h, SorterMenu.ROUND);
        r.source.setItem(0, new ItemStack(Items.APPLE, 24));
        var north = barrel(h, AT.east().north());
        var south = barrel(h, AT.east().south());
        leaveSpace(north, 5);
        leaveSpace(south, 3);
        h.setBlock(AT.east(), Juganism.TRANSPORTERS.getLast());
        var regs = h.getLevel().registryAccess();
        h.assertTrue(!r.send(h) && north.countItem(Items.APPLE) == 59 && south.countItem(Items.APPLE) == 61
                && r.source.countItem(Items.APPLE) == 24 && r.sorter.saveWithoutMetadata(regs).getIntOr("turn", -1) == 0,
                "Partial moves to both barrels roll back without advancing round robin");
        leaveSpace(south, 4);
        h.assertTrue(r.send(h) && north.countItem(Items.APPLE) == 64 && south.countItem(Items.APPLE) == 64
                && r.source.countItem(Items.APPLE) == 15 && r.sorter.saveWithoutMetadata(regs).getIntOr("turn", -1) == 1,
                "The exact minimum commits across both barrels and advances once");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sorterRespectsPipeCapAndSingleOverride(GameTestHelper h) {
        var r = batch(h);
        var target = barrel(h, AT.east(2));
        h.setBlock(AT.east(), Juganism.TRANSPORTERS.getFirst());
        r.source.setItem(0, new ItemStack(Items.APPLE, 30));
        h.assertTrue(!r.send(h) && target.isEmpty() && r.source.countItem(Items.APPLE) == 30,
                "Basic transporter's one-item cap prevents a nine-item minimum");
        r.edit(h, SorterMenu.SINGLE);
        h.assertTrue(r.send(h) && target.countItem(Items.APPLE) == 1, "Single item overrides both limits");
        r.edit(h, SorterMenu.SINGLE);
        h.assertTrue(!r.send(h) && r.menu.minimum(0) == 9 && r.menu.maximum(0) == 16
                && r.source.countItem(Items.APPLE) == 29, "Disabling single restores the saved range");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sorterFirstMatchOwnsItemBeforeModAndFallback(GameTestHelper h) {
        var r = batch(h);
        var target = barrel(h, AT.east());
        r.sorter.assign(1, new ItemStack(Items.POTATO));
        r.edit(h, SCOPE.button(1));
        r.source.setItem(0, new ItemStack(Items.APPLE, 8));
        r.source.setItem(1, JuganismGearGameTests.item("configuration_card"));
        r.source.setItem(2, new ItemStack(Items.CARROT, 5));
        h.assertTrue(r.send(h) && target.countItem(Items.CARROT) == 5 && !r.send(h)
                && r.source.countItem(Items.APPLE) == 8 && !r.source.getItem(1).isEmpty(),
                "Minecraft sample selects carrots, respects the apple minimum and leaves Jugcraft alone");
        r.edit(h, SorterMenu.EJECT);
        h.assertTrue(r.send(h) && r.source.getItem(1).isEmpty() && !r.send(h)
                && r.source.countItem(Items.APPLE) == 8, "Only genuinely unlisted items use fallback");
        h.succeed();
    }

    private static void chooseLogs(GameTestHelper h, Rig r, int slot) {
        r.sorter.assign(slot, new ItemStack(Items.OAK_LOG));
        h.assertTrue(!r.menu.clickMenuButton(r.player, NEXT_TAG.button(slot)), "An exact rule has no tag arrows");
        r.edit(h, SCOPE.button(slot));
        r.edit(h, SCOPE.button(slot));
        h.assertTrue(r.menu.byTag(slot) && !r.menu.sameMod(slot), "Tag mode replaces the namespace rule");
        String first = r.menu.tagName(slot);
        do {
            if (r.menu.tagName(slot).equals("#minecraft:logs")) return;
            r.edit(h, NEXT_TAG.button(slot));
        } while (!r.menu.tagName(slot).equals(first));
        throw new AssertionError("Oak log should offer #minecraft:logs");
    }

    @GameTest(structure = ROOM)
    public void sorterTagMovesOtherSpeciesAndKeepsBatchesSeparate(GameTestHelper h) {
        var r = rig(h);
        var target = barrel(h, AT.east());
        chooseLogs(h, r, 0);
        r.edit(h, PREVIOUS_TAG.button(0));
        h.assertTrue(!r.menu.tagName(0).equals("#minecraft:logs"), "Cycle backwards through current tags");
        r.edit(h, NEXT_TAG.button(0));
        r.edit(h, MIN_UP_8.button(0));
        for (int i = 0; i < 6; i++) r.edit(h, MAX_DOWN_8.button(0));
        r.source.setItem(0, new ItemStack(Items.OAK_LOG, 4));
        r.source.setItem(1, new ItemStack(Items.BIRCH_LOG, 8));
        r.source.setItem(2, new ItemStack(Items.OAK_PLANKS, 20));
        h.assertTrue(!r.send(h) && target.isEmpty(), "No mixed batches and no unrelated same-mod items");
        r.source.setItem(3, new ItemStack(Items.SPRUCE_LOG, 20));
        h.assertTrue(r.send(h) && target.countItem(Items.SPRUCE_LOG) == 16 && !r.send(h)
                && r.source.countItem(Items.SPRUCE_LOG) == 4, "Selected tag includes spruce and respects 9-16");
        r.sorter.assign(1, new ItemStack(Items.APPLE));
        r.edit(h, SCOPE.button(1));
        r.edit(h, SorterMenu.EJECT);
        h.assertTrue(r.send(h) && target.countItem(Items.OAK_PLANKS) == 20 && !r.send(h)
                && r.source.countItem(Items.BIRCH_LOG) == 8, "A later mod rule cannot bypass tag minimums");
        r.edit(h, SCOPE.button(0));
        h.assertTrue(!r.menu.byTag(0) && !r.menu.sameMod(0) && r.menu.minimum(0) == 9
                && !r.sorter.sample(0).has(DataComponents.CUSTOM_NAME), "Return to exact and keep batch settings");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sorterTagIdsSurviveCardAndReloadAndFailClosed(GameTestHelper h) {
        var r = rig(h);
        var target = barrel(h, AT.east());
        int last = SorterEntity.SIZE - 1;
        chooseLogs(h, r, last);
        r.edit(h, last);
        r.edit(h, MIN_UP_8.button(last));
        r.edit(h, MAX_DOWN_8.button(last));
        r.edit(h, SorterMenu.EJECT);
        var regs = h.getLevel().registryAccess();
        var saved = r.sorter.saveWithoutMetadata(regs);
        var snapshot = r.sorter.settings();
        var card = JuganismGearGameTests.item("configuration_card");
        ConfigurationCard.configure(card, r.sorter, true);
        var codec = ConfigurationCard.Settings.CODEC;
        var encoded = codec.encodeStart(JsonOps.INSTANCE, card.get(Juganism.configData)).getOrThrow();
        card.set(Juganism.configData, codec.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        r.menu.clicked(last, 1, ContainerInput.PICKUP, r.player);
        h.assertTrue(!r.menu.byTag(last) && r.sorter.settings().tags().isEmpty(), "Clear also removes the tag");
        ConfigurationCard.configure(card, r.sorter, false);
        h.assertTrue(snapshot.equals(r.sorter.settings()) && r.menu.tagName(last).equals("#minecraft:logs")
                && r.menu.minimum(last) == 9 && r.menu.maximum(last) == 56 && r.menu.color(last) == 0,
                "The ninth rule round trips through a real card by tag ID");
        var absent = new SorterEntity.TagFilter(last, Identifier.parse("jugcraft:test_removed_item_tag"));
        h.assertTrue(!r.sorter.applySettings(new ConfigurationCard.Settings("sorter", snapshot.filters(),
                snapshot.values(), snapshot.flags(), List.of(absent, absent))) && snapshot.equals(r.sorter.settings()),
                "Duplicate tag slots are rejected atomically");
        var stale = new ConfigurationCard.Settings("sorter", snapshot.filters(), snapshot.values(), snapshot.flags(),
                List.of(absent));
        h.assertTrue(r.sorter.applySettings(stale), "Retain unresolved IDs for a later data reload");
        var staleSave = r.sorter.saveWithoutMetadata(regs);
        r.sorter.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, staleSave));
        r.source.setItem(0, new ItemStack(Items.OAK_LOG, 10));
        r.source.setItem(1, new ItemStack(Items.BIRCH_LOG, 12));
        r.source.setItem(2, new ItemStack(Items.CARROT));
        h.assertTrue(r.menu.unavailableTag() == last && r.menu.eject() && !r.send(h)
                && target.isEmpty() && stale.equals(r.sorter.settings()), "Missing tag blocks exact and fallback routes");
        r.edit(h, NEXT_TAG.button(last));
        h.assertTrue(r.menu.unavailableTag() == -1 && r.menu.byTag(last), "A live tag repairs the rule");
        r.sorter.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        h.assertTrue(snapshot.equals(r.sorter.settings()) && r.menu.tagName(last).equals("#minecraft:logs")
                && r.send(h) && r.send(h) && target.countItem(Items.BIRCH_LOG) == 12, "Reload by ID and resume sorting");
        r.sorter.assign(last, new ItemStack(Items.POTATO));
        h.assertTrue(!r.menu.byTag(last) && r.menu.minimum(last) == 9, "New sample clears the previous tag");
        h.succeed();
    }

    @GameTest(structure = ROOM)
    public void sorterSettingsRoundTripOldAndNewRules(GameTestHelper h) {
        var r = rig(h);
        int last = SorterEntity.SIZE - 1;
        r.sorter.assign(last, new ItemStack(Items.APPLE));
        r.edit(h, last);
        r.edit(h, SorterEntity.SIZE);
        var legacy = r.sorter.settings();
        var oldCard = ConfigurationCard.Settings.CODEC.encodeStart(JsonOps.INSTANCE, legacy).getOrThrow();
        h.assertTrue(!oldCard.getAsJsonObject().has("sorter_tags")
                && legacy.equals(ConfigurationCard.Settings.CODEC.parse(JsonOps.INSTANCE, oldCard).getOrThrow()),
                "Exact and same-mod cards keep the old wire format");
        var regs = h.getLevel().registryAccess();
        var oldSave = r.sorter.saveWithoutMetadata(regs);
        h.assertTrue(legacy.values().get(last) == 0 && legacy.values().get(SorterEntity.SIZE) == 0,
                "Unmodified filters keep legacy color values");
        r.edit(h, SCOPE.button(last));
        for (int i = 0; i < 8; i++) r.edit(h, MAX_DOWN_8.button(last));
        r.edit(h, MIN_UP.button(last));
        r.edit(h, SorterMenu.SINGLE);
        var snapshot = r.sorter.settings();
        var saved = r.sorter.saveWithoutMetadata(regs);
        var codec = ConfigurationCard.Settings.CODEC;
        var encoded = codec.encodeStart(JsonOps.INSTANCE, snapshot).getOrThrow();
        h.assertTrue(r.menu.maximum(last) == 1 && r.menu.minimum(last) == 1 && r.menu.sameMod(last)
                && !r.menu.clickMenuButton(r.player, MIN_DOWN.button(0))
                && !r.menu.clickMenuButton(r.player, Integer.MAX_VALUE)
                && !r.menu.clickMenuButton(TestPlayers.mock(h), RESET.button(last)), "Clamp limits and validate edits");
        r.menu.clicked(last, 0, ContainerInput.PICKUP, r.player);
        h.assertTrue(r.menu.getSlot(last).hasItem(), "Empty cursor cannot erase the sample by accident");
        r.menu.clicked(last, 1, ContainerInput.PICKUP, r.player);
        h.assertTrue(!r.menu.getSlot(last).hasItem() && !r.menu.sameMod(last) && r.menu.maximum(last) == 64,
                "Clearing the sample also clears its rule");
        h.assertTrue(r.sorter.applySettings(codec.parse(JsonOps.INSTANCE, encoded).getOrThrow())
                && snapshot.equals(r.sorter.settings()), "Card round trip with ninth mod rule and both colors");
        var broken = new ArrayList<>(snapshot.values());
        broken.set(last, 17 * 4095); // minimum 64, maximum 1
        h.assertTrue(!r.sorter.applySettings(new ConfigurationCard.Settings("sorter", snapshot.filters(), broken, 0))
                && snapshot.equals(r.sorter.settings()), "Invalid card cannot partially overwrite controls");
        r.sorter.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, oldSave));
        h.assertTrue(legacy.equals(r.sorter.settings()), "Legacy save defaults to item type and 1-64");
        r.sorter.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, regs, saved));
        h.assertTrue(snapshot.equals(r.sorter.settings()), "Restored range and matching mode after reload");
        h.assertTrue(r.sorter.applySettings(legacy) && legacy.equals(r.sorter.settings()), "Legacy cards reset new controls");
        h.succeed();
    }
}
