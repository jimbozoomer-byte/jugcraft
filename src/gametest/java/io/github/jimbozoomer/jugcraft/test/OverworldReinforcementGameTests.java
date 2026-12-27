package io.github.jimbozoomer.jugcraft.test;

import static io.github.jimbozoomer.jugcraft.test.OverworldBurstGameTests.buildShell;
import static io.github.jimbozoomer.jugcraft.test.OverworldBurstGameTests.diamondSurvivor;
import static io.github.jimbozoomer.jugcraft.test.OverworldBurstGameTests.holdPlayer;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.grave.GraveStore;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaSpellbooks;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaWizard;
import io.github.jimbozoomer.jugcraft.nouveau.JugNouveau;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Two stationary players, one summoner and its actual first wave on Hard. Observe the second
 * player's fight when the original target falls or leaves. Keep these measurements separate
 * from the solo balance limits in OverworldBurstGameTests.
 */
public final class OverworldReinforcementGameTests {
    private static final String ARENA = "jugcraft-test:arms_arena";
    private static final String HARD = "jugcraft-test:diamond_hard";

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 350)
    public void deadBeardCrew(GameTestHelper h) {
        run(h, "rotten_dead_beard", 5, 120, 4, "jugcraft:rotten_zombie_lackey", "jugcraft:rotten_skeleton_lackey");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 350)
    public void mummyScarabs(GameTestHelper h) {
        run(h, "rotten_mummy", 5, 115, 5, "jugcraft:rotten_scarab");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 240)
    public void glacialHunterEscort(GameTestHelper h) {
        run(h, "rotten_glacial_hunter", 5, 1, 1, "jugcraft:rotten_hunter_wolf");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 300)
    public void wildenHunterCall(GameTestHelper h) {
        run(h, "nouveau_wilden_hunter", 5, 80, 1, "minecraft:wolf");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 420)
    public void necromancerZombie(GameTestHelper h) {
        run(h, "jimtafacts_necromancer", 6, 195, 1, "minecraft:zombie");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 420)
    public void archevokerVex(GameTestHelper h) {
        run(h, "jimtafacts_archevoker", 6, 195, 1, "minecraft:vex");
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 490)
    public void provokedCryomancerBear(GameTestHelper h) {
        run(h, "jimtafacts_cryomancer", 2.5, 265, 1, "minecraft:polar_bear");
    }

    private static void run(GameTestHelper h, String id, double range, int earliest, int cap, String... expected) {
        boolean wizard = id.startsWith("jimtafacts_");
        boolean provoke = id.equals("jimtafacts_cryomancer");
        if ((wizard && !JimtaSpellbooks.enabled()) || (id.startsWith("nouveau_") && !JugNouveau.enabled())) {
            Jugcraft.LOGGER.info("Skipping {} reinforcement trial with the module disabled", id);
            h.succeed();
            return;
        }
        var level = h.getLevel();
        h.assertTrue(level.getDifficulty() == Difficulty.HARD, "Reinforcement trials require Hard");
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        buildShell(level, center, Blocks.STONE, 7, 7, 5, false);
        var room = new AABB(center).inflate(6);
        var start = Vec3.atBottomCenterOf(center).add(0, 0, -3);
        var first = new Survivor(h, start.add(0, 0, range));
        var second = new Survivor(h, start.add(4.5, 0, 5));
        var reason = wizard ? EntitySpawnReason.STRUCTURE : EntitySpawnReason.NATURAL;
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Jugcraft.id(id));
        var leader = (Mob) type.create(level, reason);
        h.assertTrue(leader != null, "Missing " + id);
        leader.snapTo(start);
        leader.getRandom().setSeed(317L);
        leader.finalizeSpawn(level, level.getCurrentDifficultyAt(leader.blockPosition()), reason, null);
        if (id.equals("rotten_glacial_hunter")) {
            h.assertTrue(leader.getMainHandItem().is(BuiltInRegistries.ITEM.getValue(Jugcraft.id("rotten_spear"))),
                    "The hunter needs its ordinary spear");
        }
        // Fix only the opening aggro. The AI chooses every new target and controls each summon.
        if (!provoke) leader.setTarget(first.player);
        h.assertTrue(level.addFreshEntity(leader), "Spawn " + id);
        var kinds = Set.of(expected);
        long began = level.getGameTime();
        h.onEachTick(new Runnable() {
            final List<Mob> helpers = new ArrayList<>();
            int summoned = -1;
            int departed = -1;
            int switched = -1;
            int followed = -1;

            @Override
            public void run() {
                int tick = (int) (level.getGameTime() - began);
                if (tick <= 0) return;
                // Observe new entities before their first AI tick can choose another target.
                for (var mob : level.getEntitiesOfClass(Mob.class, room, m -> m != leader)) {
                    if (helpers.contains(mob)) continue;
                    String kind = key(mob);
                    h.assertTrue(kinds.contains(kind), "Unexpected mob in " + id + " encounter: " + kind);
                    h.assertTrue(helpers.size() < cap && (summoned == -1 || tick == summoned),
                            "Extra wave or too many helpers from " + id);
                    h.assertTrue(mob.getTarget() == first.player, "Expected the first player's aggro on " + kind);
                    if (kind.endsWith("_lackey")) {
                        h.assertTrue(mob.getMainHandItem().is(Items.STONE_SWORD)
                                && mob.getOffhandItem().is(Items.STONE_SWORD) == kind.endsWith("skeleton_lackey"),
                                "The summoned crew must arrive armed");
                    }
                    summoned = tick;
                    helpers.add(mob);
                }
                h.assertTrue(summoned < 0 ? tick <= earliest + 40 : summoned >= earliest - 1,
                        "Expected " + id + " first wave near " + earliest + ", observed " + summoned);
                if (departed == -1) first.sample(h, tick, leader, helpers);
                second.sample(h, tick, leader, helpers);
                if (provoke && tick == 2) provoke(first.player);
                if (wizard) {
                    // Keep all four diagonal servant spawn sites open despite idle stroll and knockback.
                    leader.snapTo(start);
                    leader.setDeltaMovement(Vec3.ZERO);
                }
                if (departed == -1 && (!first.player.isAlive() || (summoned >= 0 && tick >= summoned + 60))) {
                    h.assertTrue(summoned >= 0, id + " defeated the opening player before summoning");
                    first.clearGraves(h);
                    TestPlayers.leave(first.player);
                    departed = tick;
                }
                // The Cryomancer is neutral. Each player must provoke it independently.
                if (provoke && departed >= 0 && tick == departed + 3) provoke(second.player);
                if (switched < 0 && leader.getTarget() == second.player) switched = tick;
                if (followed < 0 && helpers.stream().anyMatch(m -> m.getTarget() == second.player)) followed = tick;

                // Stop before another possible wave, including the Wilden's tick-240 call.
                if (second.player.isAlive() && (summoned < 0 || tick < summoned + 150)) return;
                Jugcraft.LOGGER.info("Overworld reinforcements {} wave at {} {} departure {} leader switched {} "
                                + "helper switched {} end {} first [{}] second [{}]", id, summoned,
                        helpers.stream().map(OverworldReinforcementGameTests::key).toList(), departed,
                        switched, followed, tick, first, second);
                second.clearGraves(h);
                h.assertTrue(!first.hits.isEmpty() && !second.hits.isEmpty() && switched >= departed && departed >= 0,
                        id + " must engage both players after a real target change");
                if (id.startsWith("rotten_")) {
                    h.assertTrue(followed >= 0, id + " escort must follow its leader to the second player");
                }
                if (leader instanceof JimtaWizard) {
                    h.assertTrue(helpers.getFirst().isAlive(), id + " servant must still be present before cleanup");
                    leader.kill(level);
                    h.assertTrue(helpers.getFirst().isRemoved(), id + " death must dismiss the loaded servant");
                } else {
                    helpers.forEach(Mob::discard);
                }
                leader.discard();
                h.succeed();
            }

            private void provoke(ServerPlayer player) {
                h.assertTrue(leader.hurtServer(level, level.damageSources().playerAttack(player), 1),
                        "Expected the Cryomancer to respond to a weak hit");
            }
        });
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 390)
    public void servantReturnsBeforeWizardAndAfterDeath(GameTestHelper h) {
        splitLoad(h, true);
    }

    @GameTest(structure = ARENA, environment = HARD, padding = 32, maxTicks = 390)
    public void servantReturnsAfterSlotReleased(GameTestHelper h) {
        splitLoad(h, false);
    }

    /** Save the actual summoned zombie, take it out of the loaded entity index and let the
     *  wizard tick across the gap. Use the normal unload reason and the same UUID on return. */
    private static void splitLoad(GameTestHelper h, boolean reloadWizard) {
        if (!JimtaSpellbooks.enabled()) {
            h.succeed();
            return;
        }
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        buildShell(level, center, Blocks.STONE, 7, 7, 5, false);
        var start = Vec3.atBottomCenterOf(center);
        var target = start.add(0, 0, 5);
        var player = diamondSurvivor(h, target);
        var type = JimtaWizard.TYPES.get("necromancer");
        var caster = type.create(level, EntitySpawnReason.STRUCTURE);
        caster.snapTo(start);
        caster.setTarget(player);
        h.assertTrue(level.addFreshEntity(caster), "Place the Necromancer");
        var area = new AABB(center).inflate(6);
        var began = level.getGameTime();
        h.onEachTick(new Runnable() {
            JimtaWizard wizard = caster;
            Mob servant;
            Mob control;
            CompoundTag savedServant;
            CompoundTag savedWizard;
            int wave = -1;

            @Override
            public void run() {
                int tick = (int) (level.getGameTime() - began);
                if (tick <= 0) return;
                player.doTick();
                holdPlayer(player, target);
                if (!wizard.isRemoved()) {
                    wizard.snapTo(start);
                    wizard.setDeltaMovement(Vec3.ZERO);
                }
                if (wave < 0) {
                    var group = level.getEntitiesOfClass(Mob.class, area, m -> m.getType() == EntityTypes.ZOMBIE);
                    if (group.isEmpty()) return;
                    h.assertTrue(group.size() == 1 && group.getFirst().getTarget() == player, "Find the real summon");
                    wave = tick;
                    servant = group.getFirst();
                    savedServant = unload(servant);
                    control = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.NATURAL);
                    control.snapTo(start.add(-4, 0, -4));
                    control.setNoAi(true);
                    h.assertTrue(level.addFreshEntity(control), "Place an unrelated vanilla zombie");
                }
                int age = tick - wave;
                if (age == 35) {
                    h.assertTrue(save(wizard).getListOrEmpty("servants").size() == 1,
                            "An unloaded servant must still count against the four slots");
                    if (reloadWizard) {
                        savedWizard = unload(wizard);
                        servant = load(EntityTypes.ZOMBIE, savedServant);
                    }
                }
                if (reloadWizard) {
                    if (age == 40) wizard = load(type, savedWizard);
                    if (age == 65) {
                        h.assertTrue(servant.isAlive() && save(wizard).getListOrEmpty("servants").size() == 1,
                                "A servant loaded before its wizard must remain attached");
                        savedServant = unload(servant);
                        wizard.kill(level);
                    }
                    if (age == 90) servant = load(EntityTypes.ZOMBIE, savedServant);
                } else if (age == 135) {
                    h.assertTrue(save(wizard).getListOrEmpty("servants").isEmpty(),
                            "A long-missing servant cannot reserve a slot indefinitely");
                    servant = load(EntityTypes.ZOMBIE, savedServant);
                }
                if (age == 150) {
                    h.assertTrue(servant.isRemoved(), "A stale servant must not outlive its master or a released slot");
                    h.assertTrue(control.isAlive(), "Leave unrelated vanilla zombies alone");
                    control.discard();
                    if (!wizard.isRemoved()) wizard.discard();
                    h.succeed();
                }
            }

            private CompoundTag save(Mob mob) {
                var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                mob.saveWithoutId(out);
                return out.buildResult();
            }

            private CompoundTag unload(Mob mob) {
                var tag = save(mob);
                mob.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                h.assertTrue(level.getEntity(mob.getUUID()) == null, "Missing from the loaded entity index");
                return tag;
            }

            private <T extends Mob> T load(EntityType<T> kind, CompoundTag saved) {
                var mob = kind.create(level, EntitySpawnReason.LOAD);
                mob.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
                h.assertTrue(level.addFreshEntity(mob), "Reload the same entity");
                return mob;
            }
        });
    }

    private static String key(Mob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
    }

    private record Hit(int tick, float loss, String source) {}

    private static final class Survivor {
        final Vec3 position;
        final ServerPlayer player;
        final List<Hit> hits = new ArrayList<>();
        float health = 20;
        float peak;

        Survivor(GameTestHelper h, Vec3 position) {
            this.position = position;
            player = diamondSurvivor(h, position);
        }

        void sample(GameTestHelper h, int tick, Mob leader, List<Mob> helpers) {
            if (player.isAlive()) player.doTick(); // The test connection does not run the player tick.
            if (player.getHealth() < health) {
                var damage = player.getLastDamageSource();
                var source = damage == null ? null : damage.getEntity();
                h.assertTrue(source == null || source == leader || helpers.contains(source),
                        "Unexpected damage source in reinforcement arena: " + source);
                hits.add(new Hit(tick, health - player.getHealth(), source instanceof Mob mob ? key(mob) : "effect"));
                float burst = 0;
                for (var hit : hits) if (tick - hit.tick < 20) burst += hit.loss;
                peak = Math.max(peak, burst);
            }
            health = player.getHealth();
            if (player.isAlive()) holdPlayer(player, position);
        }

        void clearGraves(GameTestHelper h) {
            for (var grave : GraveStore.get(h.getLevel().getServer()).owned(player.getUUID())) {
                DeathGraveGameTests.clear(h, grave);
            }
        }

        @Override
        public String toString() {
            return "HP " + health + ", peak20 " + peak + ", hits " + hits;
        }
    }
}
