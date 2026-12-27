package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.menagerie.RottenStorage;
import io.github.jimbozoomer.jugcraft.world.SurfaceHostiles;
import java.util.ArrayList;
import java.util.Objects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class SurfaceHostileGameTests {
    @GameTest
    public void surfaceEncountersFollowWorldSpawn(GameTestHelper h) throws ReflectiveOperationException {
        var level = h.getLevel();
        var savedSpawn = level.getRespawnData();
        var pos = surfaceTestPosition(h);
        var floor = level.getBlockState(pos.below());
        var roof = level.getBlockState(pos.above(4));
        var crowd = new ArrayList<Mob>();
        try {
            // The hunter inherits Animal's walk score. Stone depends on the asynchronous
            // light engine. Grass is always eligible, so only the town rule changes here.
            level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            var sample = Vec3.atBottomCenterOf(pos);
            var player = TestPlayers.survivor(h);
            player.snapTo(sample.add(72, 0, 0));
            var heavy = BuiltInRegistries.ENTITY_TYPE.getValue(Jugcraft.id("rotten_glacial_hunter"));
            var frost = BuiltInRegistries.ENTITY_TYPE.getValue(Jugcraft.id("rotten_frostbitten"));
            var hunter = (Mob) Objects.requireNonNull(heavy.create(level, EntitySpawnReason.NATURAL));
            hunter.snapTo(sample);
            var natural = NaturalSpawner.class.getDeclaredMethod("isValidPositionForMob", ServerLevel.class, Mob.class, double.class);
            natural.setAccessible(true);

            h.assertTrue(hunter.checkSpawnRules(level, EntitySpawnReason.NATURAL) && hunter.checkSpawnObstruction(level),
                    "The fixture satisfies vanilla spawn rules before the town check");
            moveSpawn(level, pos, 192);
            h.assertTrue(SurfaceHostiles.allows(level, pos, EntityTypes.ZOMBIE), "Ordinary zombie eligible at the rim of town");
            h.assertTrue(!SurfaceHostiles.allows(level, pos, frost), "Frostbitten excluded around world spawn");
            player.snapTo(sample.add(40, 0, 0));
            h.assertTrue(!SurfaceHostiles.allows(level, pos, EntityTypes.ZOMBIE), "Town gives everyone 48 blocks of breathing room");
            player.snapTo(sample.add(72, 0, 0));
            h.assertTrue(!(boolean) natural.invoke(null, level, hunter, 72.0 * 72.0), "Natural spawn path protects town");

            for (int i = 0; i < 4; i++) {
                var type = i % 2 == 0 ? EntityTypes.ZOMBIE : EntityTypes.SKELETON;
                // Only the four counted neighbors belong in this fixture. Finalizing a zombie can also spawn a chicken jockey.
                var neighbor = Objects.requireNonNull(type.create(level, EntitySpawnReason.COMMAND));
                neighbor.snapTo(sample.add(4 + i, 0, 0));
                crowd.add(neighbor);
                h.assertTrue(level.addFreshEntity(neighbor), "Added surface neighbor " + i);
                if (i == 0) {
                    h.assertTrue(!SurfaceHostiles.allows(level, pos, EntityTypes.SPIDER), "One surface mob fills the town limit");
                    moveSpawn(level, pos, 193);
                    h.assertTrue(SurfaceHostiles.allows(level, pos, frost) && !SurfaceHostiles.allows(level, pos, heavy),
                            "Just outside town, Frostbitten join the roster and common mobs have room");
                    player.snapTo(sample.add(28, 0, 0));
                    h.assertTrue(!SurfaceHostiles.allows(level, pos, frost), "32-block buffer in the outskirts");
                    player.snapTo(sample.add(40, 0, 0));
                    h.assertTrue(SurfaceHostiles.allows(level, pos, frost), "Outskirts accept a 40-block distance");
                    player.snapTo(sample.add(72, 0, 0));
                    moveSpawn(level, pos, 384);
                }
                if (i == 1) {
                    h.assertTrue(!SurfaceHostiles.allows(level, pos, frost), "Two surface mobs fill the outer edge of the outskirts");
                    moveSpawn(level, pos, 385);
                    h.assertTrue(SurfaceHostiles.allows(level, pos, heavy), "Newcomer eligible for the wilderness roster");
                }
            }
            h.assertTrue(!SurfaceHostiles.allows(level, pos, heavy), "Four surface enemies fill the open-country limit");
            crowd.forEach(Mob::discard);
            crowd.clear();
            h.assertTrue((boolean) natural.invoke(null, level, hunter, 72.0 * 72.0),
                    "An unobstructed natural hunter spawn succeeds in open country without advancements");

            advance(player, Identifier.withDefaultNamespace("nether/obtain_blaze_rod"));
            h.assertTrue(SurfaceHostiles.allows(level, pos, heavy), "A veteran gets the same open-country roster");
            moveSpawn(level, pos, 100);
            h.assertTrue(!SurfaceHostiles.allows(level, pos, heavy), "A veteran receives the same town protection");
            level.setBlockAndUpdate(pos.above(4), Blocks.STONE.defaultBlockState());
            h.assertTrue(SurfaceHostiles.allows(level, pos, heavy), "Cave spawn rules remain intact beneath town");
        } finally {
            crowd.forEach(Mob::discard);
            level.setRespawnData(savedSpawn);
            level.setBlockAndUpdate(pos.below(), floor);
            level.setBlockAndUpdate(pos.above(4), roof);
        }
        h.succeed();
    }

    @GameTest
    public void actualOverworldHitsAreGentlerAroundSpawn(GameTestHelper h) {
        var level = h.getLevel();
        var savedSpawn = level.getRespawnData();
        var savedDifficulty = level.getDifficulty();
        boolean savedPvp = level.getGameRules().get(GameRules.PVP);
        var pos = surfaceTestPosition(h);
        var roof = pos.above(5);
        var savedRoof = level.getBlockState(roof);
        try {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            level.getGameRules().set(GameRules.PVP, true, level.getServer());
            var target = TestPlayers.survivor(h);
            var other = TestPlayers.survivor(h);
            target.hasChangedDimension();
            target.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
            target.snapTo(Vec3.atBottomCenterOf(pos));
            other.snapTo(target.position().add(1, 0, 0));
            var zombie = Objects.requireNonNull(EntityTypes.ZOMBIE.create(level, EntitySpawnReason.NATURAL));
            var skeleton = Objects.requireNonNull(EntityTypes.SKELETON.create(level, EntitySpawnReason.NATURAL));
            zombie.snapTo(target.position());
            skeleton.snapTo(target.position());
            Objects.requireNonNull(zombie.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(8);
            Runnable bite = () -> zombie.doHurtTarget(level, target);

            moveSpawn(level, pos, 100);
            expectHealthLost(h, target, 2.8F, bite, "Eight-point zombie hit near spawn");
            expectHealthLost(h, target, 2.8F, () -> shoot(level, skeleton, target), "Skeleton arrow near spawn");
            var creeper = Objects.requireNonNull(EntityTypes.CREEPER.create(level, EntitySpawnReason.NATURAL));
            creeper.snapTo(target.position());
            expectHealthLost(h, target, 2.8F, () -> target.hurtServer(level, level.damageSources().explosion(creeper, creeper), 8), "Creeper blast");
            expectHealthLost(h, target, 2.8F, () -> target.hurtServer(level, level.damageSources().indirectMagic(null, skeleton), 8), "Enemy spell");

            advance(target, Identifier.withDefaultNamespace("nether/obtain_blaze_rod"));
            expectHealthLost(h, target, 2.8F, bite, "Experienced player at the same place");
            expectHealthLost(h, target, 0, () -> shoot(level, other, target), "Player-fired arrow even with PvP enabled");
            expectHealthLost(h, target, 8, () -> target.hurtServer(level, level.damageSources().fall(), 8), "Fall damage");
            var escort = Objects.requireNonNull(RottenStorage.HUNTER_WOLF.create(level, EntitySpawnReason.MOB_SUMMONED));
            escort.snapTo(target.position());
            escort.setTarget(target);
            Runnable wolfHit = () -> target.hurtServer(level, level.damageSources().mobAttack(escort), 8);
            expectHealthLost(h, target, 2.8F, wolfHit, "Hostile hunter wolf escort");
            escort.tame(other);
            escort.setTarget(target);
            expectHealthLost(h, target, 0, wolfHit, "Another player’s tamed hunter wolf");
            var warden = Objects.requireNonNull(EntityTypes.WARDEN.create(level, EntitySpawnReason.COMMAND));
            warden.snapTo(target.position());
            expectHealthLost(h, target, 8, () -> target.hurtServer(level, level.damageSources().mobAttack(warden), 8), "Warden encounter");

            level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            expectHealthLost(h, target, 8, bite, "Zombie attacking a player underground");
            expectHealthLost(h, target, 8, () -> shoot(level, skeleton, target), "Archer and target both underground");
            skeleton.snapTo(target.position().add(3, 0, 0));
            expectHealthLost(h, target, 2.8F, () -> shoot(level, skeleton, target), "Street archer hitting a player beneath an awning");
            level.setBlockAndUpdate(roof, savedRoof);
            moveSpawn(level, pos, 288);
            expectHealthLost(h, target, 3.6F, bite, "Zombie halfway through the transition");
            moveSpawn(level, pos, 500);
            expectHealthLost(h, target, 4.4F, bite, "Open-country zombie");
            expectHealthLost(h, target, 4.4F, () -> shoot(level, skeleton, target), "Open-country skeleton arrow");

            target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            target.doTick();
            target.snapTo(Vec3.atBottomCenterOf(pos));
            h.assertTrue(target.getArmorValue() >= 6, "Iron chestplate is providing armor");
            moveSpawn(level, pos, 100);
            level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            float armoredHit = healthLost(target, bite);
            h.assertTrue(armoredHit > 0 && armoredHit < 8, "The chestplate reduced the underground hit to " + armoredHit);
            level.setBlockAndUpdate(roof, savedRoof);
            expectHealthLost(h, target, armoredHit * .35F, bite, "Town reduction applied after the chestplate");
        } finally {
            level.setBlockAndUpdate(roof, savedRoof);
            level.setRespawnData(savedSpawn);
            level.getGameRules().set(GameRules.PVP, savedPvp, level.getServer());
            level.getServer().setDifficulty(savedDifficulty, true);
        }
        h.succeed();
    }

    private static BlockPos surfaceTestPosition(GameTestHelper h) {
        var base = h.absolutePos(BlockPos.ZERO);
        return new BlockPos(base.getX(), h.getLevel().getMaxY() - 12, base.getZ());
    }

    private static void moveSpawn(ServerLevel level, BlockPos sample, int horizontalDistance) {
        // Switch the real world respawn position so the same ticking chunk can exercise every ring.
        level.setRespawnData(LevelData.RespawnData.of(level.dimension(), sample.west(horizontalDistance).below(60), 0, 0));
    }

    private static void expectHealthLost(GameTestHelper h, ServerPlayer target, float expected, Runnable attack, String action) {
        float lost = healthLost(target, attack);
        h.assertTrue(Math.abs(lost - expected) < .02F, action + " should cost " + expected + " HP, measured " + lost);
    }

    private static float healthLost(ServerPlayer target, Runnable attack) {
        target.setHealth(target.getMaxHealth());
        target.setInvulnerableTime(0);
        target.damageCooldownTime = 0;
        float before = target.getHealth();
        attack.run();
        return before - target.getHealth();
    }

    private static void shoot(ServerLevel level, LivingEntity shooter, ServerPlayer target) {
        // Deliver a deterministic native arrow impact without depending on aim or random bow spread.
        new Arrow(level, shooter, new ItemStack(Items.ARROW), new ItemStack(Items.BOW)) {
            void hit() {
                setBaseDamage(4);
                setDeltaMovement(0, 0, 2);
                onHitEntity(new EntityHitResult(target));
            }
        }.hit();
    }

    private static void advance(ServerPlayer player, Identifier id) {
        var holder = Objects.requireNonNull(player.level().getServer().getAdvancements().get(id));
        for (String criterion : holder.value().criteria().keySet()) player.getAdvancements().award(holder, criterion);
    }
}
