package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.wilds.WildBluff;
import io.github.jimbozoomer.jugcraft.wilds.WildGeomancy;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Exercise the real landing, traveling fissure and spike against an unenchanted survivor. */
public final class BluffGameTests {
    @GameTest(structure = "jugcraft-test:arms_arena")
    public void diamondArmorProtectsAgainstBluff(GameTestHelper h) {
        checkEncounter(h);
    }

    @GameTest(structure = "jugcraft-test:arms_arena", environment = "jugcraft-test:diamond_hard")
    public void diamondArmorProtectsAgainstBluffOnHard(GameTestHelper h) {
        h.assertTrue(h.getLevel().getDifficulty() == net.minecraft.world.Difficulty.HARD, "Hard test environment");
        checkEncounter(h);
    }

    private void checkEncounter(GameTestHelper h) {
        var player = TestPlayers.survivor(h);
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        h.assertTrue(player.connection.hasClientLoaded(), "Player has finished loading and can be hurt");
        var start = h.absolutePos(new BlockPos(3, 2, 7));
        for (int x = -1; x < 12; x++) for (int z = -2; z <= 2; z++) {
            h.getLevel().setBlockAndUpdate(start.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        }
        player.snapTo(Vec3.atBottomCenterOf(start.east(6)));
        player.setItemSlot(EquipmentSlot.HEAD, Items.DIAMOND_HELMET.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, Items.DIAMOND_BOOTS.getDefaultInstance());
        player.doTick();
        h.assertTrue(player.getArmorValue() == 20, "Full diamond armor is active");
        float ranged = attack(h, player, start, 6);
        float close = attack(h, player, start, .7);
        h.assertTrue(ranged > 0 && ranged <= 5, "A distant stone spike costs at most 2.5 hearts in diamond");
        h.assertTrue(close > 0 && close <= 5, "A landing and its own spike cannot double-hit the same player");
        h.succeed();
    }

    private float attack(GameTestHelper h, ServerPlayer player, BlockPos start, double range) {
        var level = h.getLevel();
        var bluff = WildBluff.TYPE.create(level, EntitySpawnReason.COMMAND);
        var origin = Vec3.atBottomCenterOf(start);
        bluff.snapTo(origin);
        level.addFreshEntity(bluff);
        bluff.setNoAi(true);
        player.setHealth(20);
        player.damageCooldownTime = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.snapTo(origin.add(range, 0, 0));
        bluff.setTarget(player);
        var bounds = bluff.getBoundingBox().inflate(11);
        try {
            int tick = 0;
            while (bluff.action() != WildBluff.RECOVER && tick++ < 80) {
                bluff.snapTo(origin);
                bluff.setOnGround(true);
                bluff.tickCount++;
                bluff.tick();
            }
            h.assertTrue(bluff.action() == WildBluff.RECOVER, "Bluff lands after its warning");
            float direct = 20 - player.getHealth();
            var cracks = level.getEntitiesOfClass(WildGeomancy.Fissure.class, bounds, e -> e.getOwner() == bluff);
            h.assertTrue(cracks.size() == 1, "One fissure from one landing");
            var fissure = cracks.getFirst();
            for (int age = 0; age < 30 && !fissure.isRemoved(); age++) {
                if (player.damageCooldownTime > 0) player.damageCooldownTime--;
                fissure.tickCount++; // ServerLevel increments the age before calling Entity.tick.
                fissure.tick();
            }
            float moving = 20 - player.getHealth() - direct;
            var spikes = level.getEntitiesOfClass(WildGeomancy.Spike.class, bounds, e -> e.getOwner() == bluff);
            h.assertTrue(spikes.size() == 1, "One stone spike terminates the fissure");
            var spike = spikes.getFirst();
            for (int age = 0; age < 20; age++) {
                if (player.damageCooldownTime > 0) player.damageCooldownTime--;
                spike.tickCount++;
                spike.tick();
            }
            float lost = 20 - player.getHealth();
            Jugcraft.LOGGER.info("Bluff range {} on {} in diamond — landing {}, fissure {}, spike {}, total {}",
                    range, level.getDifficulty(), direct, moving, lost - direct - moving, lost);
            h.assertTrue(moving == 0, "The traveling fissure is a warning");
            h.assertTrue(range < 1 ? direct > 0 : direct == 0, "Only close targets take the landing");
            h.assertTrue(range >= 1 || lost == direct, "The same landing and spike do not stack");
            return lost;
        } finally {
            level.getEntitiesOfClass(WildGeomancy.Fissure.class, bounds, e -> e.getOwner() == bluff).forEach(e -> e.discard());
            level.getEntitiesOfClass(WildGeomancy.Spike.class, bounds, e -> e.getOwner() == bluff).forEach(e -> e.discard());
            bluff.discard();
        }
    }
}
