package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.finance.Ledger;
import io.github.jimbozoomer.jugcraft.prospecting.OreSurvey;
import io.github.jimbozoomer.jugcraft.prospecting.OsmiumCheck;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Build the same two samples a new player can check without a powered instrument. */
public final class OsmiumCheckGameTests {
    @GameTest(structure = "jugcraft-test:arms_arena")
    public void checkBothOresWithAndWithoutMiningRights(GameTestHelper h) {
        var world = h.getLevel();
        var miner = TestPlayers.survivor(h);
        var owner = TestPlayers.survivor(h);
        var at = h.absolutePos(new BlockPos(8, 2, 8));
        var sample = new BlockPos(at.getX() & ~1, 12, at.getZ() & ~1);
        miner.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var land = LandRegistry.get(world.getServer());
        var book = Ledger.get(world.getServer()).book();
        var key = LandRegistry.keyOf(sample);
        var before = world.getBlockState(sample);
        var start = OsmiumCheck.sample(miner, 17);
        h.assertTrue(start.coverage() > 0 && start.coverage() <= 9 && !start.trace(), "Empty flat test site");
        try {
            for (String name : new String[]{"osmium_ore", "deepslate_osmium_ore"}) {
                var ore = BuiltInRegistries.BLOCK.getValue(Jugcraft.id(name)).defaultBlockState();
                world.setBlockAndUpdate(sample, ore);
                var signal = OsmiumCheck.sample(miner, 18);
                h.assertTrue(signal.trace() && signal.coverage() == start.coverage() && signal.sequence() == 18,
                        "Both forms of osmium appear on the guide");
                h.assertTrue(Items.STONE_PICKAXE.getDefaultInstance().isCorrectToolForDrops(ore), "Stone pickaxe collects " + name);
                var readings = OreSurvey.survey(world, sample, world.getRandom(), 0, 2);
                h.assertTrue(readings.size() <= 64 && readings.stream().anyMatch(r -> r.icon().equals(Jugcraft.id("osmium_ore"))),
                        "Powered survey family and prospecting packet size");
            }
            land.assign(book, key, book.account(owner.getUUID(), "QuarryOwner"), 0);
            try {
                var outside = OsmiumCheck.sample(miner, 19);
                h.assertTrue(!outside.trace() && outside.coverage() == start.coverage() - 1, "Private land excluded");
                owner.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                h.assertTrue(OsmiumCheck.sample(owner, 20).trace(), "Owner can still check personal land");
            } finally {
                land.abandon(owner, book, key, true, 0);
            }
        } finally {
            world.setBlockAndUpdate(sample, before);
        }
        h.assertTrue(!OsmiumCheck.sample(miner, 21).trace(), "Mined-out veins do not leave false traces");
        h.assertTrue(!Items.STONE_PICKAXE.getDefaultInstance().isCorrectToolForDrops(Blocks.REDSTONE_ORE.defaultBlockState())
                && Items.IRON_PICKAXE.getDefaultInstance().isCorrectToolForDrops(Blocks.REDSTONE_ORE.defaultBlockState()),
                "The redstone step needs a better tool");
        h.succeed();
    }
}
