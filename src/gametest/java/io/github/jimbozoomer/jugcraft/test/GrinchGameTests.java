package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.creatures.herobrine.Herobrine;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineEncounters;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineMarkPlans;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineMarks;
import io.github.jimbozoomer.jugcraft.creatures.herobrine.HerobrineSurfacePlans;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import java.time.MonthDay;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

public final class GrinchGameTests {
    private static final String ARENA = "jugcraft-test:tatterlace_arena";
    private static final Map<String, Block> LANDMARKS = Map.of("crooked_ribbon_tree", Blocks.SPRUCE_LOG,
            "stolen_present_chimney", Blocks.BRICKS, "sleigh_stash", Blocks.PACKED_ICE);

    @GameTest
    public void calendarChangesTheSameWatcherAcrossBothBoundaries(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        MonthDay originalDate = JugcraftSeasons.settings().fixedDate();
        var player = TestPlayers.survivor(helper);
        UUID encounter = UUID.randomUUID();
        try {
            JugcraftSeasons.setFixedDate(server, MonthDay.of(11, 30));
            Herobrine watcher = Objects.requireNonNull(HerobrineEncounters.HEROBRINE.create(level, EntitySpawnReason.EVENT));
            watcher.snapTo(player.position().add(0, 28, 0));
            watcher.haunt(Herobrine.Variant.WATCHER, player, encounter);
            checkDate(helper, watcher, MonthDay.of(11, 30), false);
            checkDate(helper, watcher, MonthDay.of(12, 1), true);
            checkDate(helper, watcher, MonthDay.of(1, 15), true);
            checkDate(helper, watcher, MonthDay.of(1, 16), false);
            helper.assertTrue(!watcher.isRemoved() && watcher.variant() == Herobrine.Variant.WATCHER
                    && watcher.encounter().equals(encounter) && player.getUUID().equals(watcher.target()),
                    "Changing the calendar keeps the same watcher, encounter and target");
        } finally {
            JugcraftSeasons.setFixedDate(server, originalDate);
        }
        helper.succeed();
    }

    @GameTest(structure = ARENA, padding = 48, skyAccess = true)
    public void winterLandmarksBuildWriteSignsAndUndoAfterTheHoliday(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        MonthDay originalDate = JugcraftSeasons.settings().fixedDate();
        BlockPos feet = makeClearing(helper);
        try {
            for (var entry : LANDMARKS.entrySet()) {
                JugcraftSeasons.setFixedDate(server, MonthDay.of(12, 1));
                var plan = HerobrineSurfacePlans.plan(level, feet, entry.getKey(), feet.north(8), false);
                helper.assertTrue(plan != null && containsPresent(plan), entry.getKey() + " plans a present on wild ground");
                helper.assertTrue(plan.steps().stream().anyMatch(step -> step.state().is(entry.getValue())),
                        entry.getKey() + " has its characteristic building material");
                String id = HerobrineMarks.buildNow(level, plan);
                var records = HerobrineMarks.get(server);
                var mark = records.marks().get(id);
                helper.assertTrue(mark.finished() && mark.changes().size() == plan.steps().size(),
                        entry.getKey() + " finished and recorded each block");
                for (var step : plan.steps()) {
                    helper.assertTrue(level.getBlockState(step.pos()).equals(step.state()), entry.getKey() + " at " + step.pos());
                }
                helper.assertTrue(!plan.signs().isEmpty(), entry.getKey() + " has a calling card");
                for (var sign : plan.signs().entrySet()) {
                    helper.assertTrue(level.getBlockEntity(sign.getKey()) instanceof SignBlockEntity written
                            && written.getText(SignTextSlot.FRONT).getMessages(false).stream().map(line -> line.getString()).toList()
                                    .equals(sign.getValue()), entry.getKey() + " writes its message");
                }
                JugcraftSeasons.setFixedDate(server, MonthDay.of(1, 16));
                var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                var saved = HerobrineMarks.CODEC.encodeStart(ops, records).getOrThrow();
                var reloaded = HerobrineMarks.CODEC.parse(ops, saved).getOrThrow();
                helper.assertTrue(mark.equals(reloaded.marks().get(id)), entry.getKey() + " keeps its undo history in saved data");
                var edited = mark.changes().stream().filter(change -> change.after().is(entry.getValue())).findFirst().orElseThrow();
                level.setBlockAndUpdate(edited.pos(), Blocks.DIAMOND_BLOCK.defaultBlockState());
                var undo = HerobrineMarks.undo(level, id);
                helper.assertTrue(undo != null && undo.restored() == mark.changes().size() - 1 && undo.kept() == 1
                        && undo.waiting() == 0 && !records.marks().containsKey(id), entry.getKey() + " undoes after January 15: " + undo);
                helper.assertTrue(level.getBlockState(edited.pos()).is(Blocks.DIAMOND_BLOCK), "Undo preserves a player's replacement");
                level.setBlockAndUpdate(edited.pos(), edited.before());
                for (var change : mark.changes()) {
                    helper.assertTrue(level.getBlockState(change.pos()).equals(change.before()), "Original terrain at " + change.pos());
                }
            }
        } finally {
            JugcraftSeasons.setFixedDate(server, originalDate);
        }
        helper.succeed();
    }

    @GameTest(structure = ARENA, padding = 48, skyAccess = true)
    public void naturalDiscoverySwitchesWithTheDateAndRespectsClaims(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        BlockPos feet = makeClearing(helper);
        var player = TestPlayers.survivor(helper);
        var ledger = Ledger.get(server).book();
        var land = LandRegistry.get(server);
        long claim = LandRegistry.keyOf(feet);
        MonthDay originalDate = JugcraftSeasons.settings().fixedDate();
        try {
            JugcraftSeasons.setFixedDate(server, MonthDay.of(1, 15));
            var winter = HerobrineSurfacePlans.find(level, feet);
            helper.assertTrue(winter != null && containsPresent(winter), "Winter discovery places holiday props");
            helper.assertTrue(land.assign(ledger, claim, ledger.account(UUID.randomUUID(), "GrinchTestOwner"), 0).ok(), "Claim fixture");
            try {
                for (var variant : LANDMARKS.keySet()) {
                    helper.assertTrue(HerobrineSurfacePlans.plan(level, feet, variant, feet.north(8), false) == null,
                            variant + " protects claimed ground");
                }
            } finally {
                land.abandon(player, ledger, claim, true, 0);
            }
            JugcraftSeasons.setFixedDate(server, MonthDay.of(1, 16));
            var ordinary = HerobrineSurfacePlans.find(level, feet);
            helper.assertTrue(ordinary != null && !containsPresent(ordinary), "January 16 returns to ordinary ruins");
        } finally {
            JugcraftSeasons.setFixedDate(server, originalDate);
        }
        helper.succeed();
    }

    private static boolean containsPresent(HerobrineMarkPlans.Plan plan) {
        return plan.steps().stream().anyMatch(step -> {
            var id = BuiltInRegistries.BLOCK.getKey(step.state().getBlock());
            return id.getNamespace().equals("jugcraft") && id.getPath().startsWith("holidayworks_") && id.getPath().endsWith("_present");
        });
    }

    private static BlockPos makeClearing(GameTestHelper helper) {
        for (int x = 0; x < 48; x++) {
            for (int z = 0; z < 48; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.GRASS_BLOCK);
            }
        }
        return helper.absolutePos(new BlockPos(24, 4, 24));
    }

    private static void checkDate(GameTestHelper helper, Herobrine watcher, MonthDay date, boolean expected) {
        var level = helper.getLevel();
        JugcraftSeasons.setFixedDate(level.getServer(), date);
        helper.assertTrue(JugcraftSeasons.grinchActive() == expected, "Server holiday state on " + date);
        var newcomer = Objects.requireNonNull(HerobrineEncounters.HEROBRINE.create(level, EntitySpawnReason.EVENT));
        helper.assertTrue(newcomer.isGrinch() == expected, "Newly created encounter appearance on " + date);
        watcher.tickCount = 20;
        watcher.tick();
        helper.assertTrue(watcher.isGrinch() == expected, "Active encounter appearance on " + date);
        String name = expected ? "entity.jugcraft.grinch" : HerobrineEncounters.HEROBRINE.getDescriptionId();
        helper.assertTrue(watcher.getTypeName().getContents() instanceof TranslatableContents text && name.equals(text.getKey()),
                "Localized encounter name on " + date);
    }
}
