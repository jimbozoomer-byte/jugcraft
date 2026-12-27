package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.Werewolf;
import io.github.jimbozoomer.jugcraft.agriculture.Werewolves;
import io.github.jimbozoomer.jugcraft.aquatic.OwnerAquaculture;
import io.github.jimbozoomer.jugcraft.grave.GraveStore;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaEncounterCreatures;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaSpellbooks;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaSpiderTomb;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaWizard;
import io.github.jimbozoomer.jugcraft.jimtafacts.spellbooks.JimtaWizardBolt;
import io.github.jimbozoomer.jugcraft.menagerie.Menagerie;
import io.github.jimbozoomer.jugcraft.menagerie.MenagerieAnimal;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerCannon;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerCannonball;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerCannonBoat;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerPlunderer;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerSupplementData;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerSupplementaries;
import io.github.jimbozoomer.jugcraft.menagerie.PirateCrew;
import io.github.jimbozoomer.jugcraft.menagerie.PirateShipTesting;
import io.github.jimbozoomer.jugcraft.menagerie.RecoveredFerrouslime;
import io.github.jimbozoomer.jugcraft.menagerie.RottenCreatures;
import io.github.jimbozoomer.jugcraft.menagerie.RottenStorage;
import io.github.jimbozoomer.jugcraft.nouveau.JugNouveau;
import io.github.jimbozoomer.jugcraft.wilds.WildElokosa;
import io.github.jimbozoomer.jugcraft.wilds.WildGrottol;
import io.github.jimbozoomer.jugcraft.wilds.WildUmvuthana;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One stationary, unenchanted diamond survivor per arena. Pin range and aggro, but let the server
 * run attacks, projectile flight, status effects, damage immunity and armor wear.
 * Distances are center to center. Times are server ticks, losses are HP (two per heart).
 */
public final class OverworldBurstGameTests {
    private static final String ARENA = "jugcraft-test:arms_arena";
    private static final String HARD = "jugcraft-test:diamond_hard";
    private static final String FULL_MOON = "jugcraft-test:diamond_full_moon";
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("c:bosses"));

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 190)
    public void immortalMelee(GameTestHelper h) {
        run(h, "jugcraft:rotten_immortal", 1.2, 160, false);
    }

    @GameTest(structure = ARENA, environment = HARD, skyAccess = true, padding = 20, maxTicks = 980)
    public void woundedImmortalThunderUnderOpenSky(GameTestHelper h) {
        encounter(h, "jugcraft:rotten_immortal", 6, 950, null, Mode.THUNDER);
    }

    // Alpha howls grant other werewolves Strength through walls. Keep each arena outside howl range.
    @GameTest(structure = ARENA, environment = FULL_MOON, padding = 36, maxTicks = 230)
    public void brownWerewolfMelee(GameTestHelper h) {
        run(h, "jugcraft:werewolf", 1.2, 200, false, Werewolf.Kind.BROWN);
    }

    @GameTest(structure = ARENA, environment = FULL_MOON, padding = 28, maxTicks = 230)
    public void snowWerewolfFrostbite(GameTestHelper h) {
        run(h, "jugcraft:werewolf", 1.2, 200, false, Werewolf.Kind.SNOW);
    }

    @GameTest(structure = ARENA, environment = FULL_MOON, padding = 28, maxTicks = 230)
    public void shadowWerewolfHowlAndMelee(GameTestHelper h) {
        run(h, "jugcraft:werewolf", 1.2, 200, false, Werewolf.Kind.SHADOW);
    }

    @GameTest(structure = ARENA, environment = FULL_MOON, padding = 28, maxTicks = 430)
    public void shadowWerewolfAmbush(GameTestHelper h) {
        run(h, "jugcraft:werewolf", 7, 400, false, Werewolf.Kind.SHADOW);
    }

    @GameTest(structure = ARENA, environment = FULL_MOON, maxTicks = 1520)
    public void soloElokosaHowlerAtNight(GameTestHelper h) {
        // Natural spawn finalization brings 3–4 packmates. Isolate the leader's transformation and combos.
        run(h, "jugcraft:wilds_elokosa_howler", 2, 1500, false);
    }

    @GameTest(structure = ARENA, environment = FULL_MOON, maxTicks = 1520)
    public void soloHowlerLeapAtNight(GameTestHelper h) {
        approach(h, "jugcraft:wilds_elokosa_howler", 1500);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 310)
    public void undeadMinerWithDiamondPickaxe(GameTestHelper h) {
        run(h, "jugcraft:rotten_undead_miner", 1.2, 280, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 340)
    public void loneGlacialHunterWithSpear(GameTestHelper h) {
        run(h, "jugcraft:rotten_glacial_hunter", 1.2, 320, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 520)
    public void hunterWolfAlone(GameTestHelper h) {
        run(h, "jugcraft:rotten_hunter_wolf", 1.2, 500, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 520)
    public void frostbittenFreeze(GameTestHelper h) {
        run(h, "jugcraft:rotten_frostbitten", 1.2, 500, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void corpseEaterBitesAndHunger(GameTestHelper h) {
        run(h, "jugcraft:fable_corpse_eater", 1.2, 220, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void skreecherBitesAndWindup(GameTestHelper h) {
        run(h, "jugcraft:beast_skreecher", 1.2, 220, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 320)
    public void skreecherChargedReach(GameTestHelper h) {
        // Beyond normal contact but within the four-block reach of Beasts.Creature.special().
        run(h, "jugcraft:beast_skreecher", 3.4, 300, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 520)
    public void fableHoundRoot(GameTestHelper h) {
        run(h, "jugcraft:fable_hound", 1.2, 500, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 520)
    public void scarecrowStumble(GameTestHelper h) {
        run(h, "jugcraft:fable_scarecrow", 1.2, 500, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 330)
    public void swampyMeleeAndPoison(GameTestHelper h) {
        run(h, "jugcraft:rotten_swampy", 1.2, 300, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 220)
    public void swampyPoisonAfterOneBite(GameTestHelper h) {
        run(h, "jugcraft:rotten_swampy", 1.2, 200, true);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 190)
    public void wildWalkerMeleeAndCast(GameTestHelper h) {
        run(h, "jugcraft:nouveau_blazing_weald_walker", 1.35, 160, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 450)
    public void wildWalkerCasts(GameTestHelper h) {
        run(h, "jugcraft:nouveau_blazing_weald_walker", 6, 430, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 390)
    public void wildenGuardianSpines(GameTestHelper h) {
        run(h, "jugcraft:nouveau_wilden_guardian", 6, 370, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 390)
    public void wildenStalkerSpinesAndLeap(GameTestHelper h) {
        run(h, "jugcraft:nouveau_wilden_stalker", 4, 370, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 310)
    public void wildFoliaathRepeatedBites(GameTestHelper h) {
        run(h, "jugcraft:wilds_foliaath", 3.5, 290, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 660)
    public void nagaAcidAndPoison(GameTestHelper h) {
        run(h, "jugcraft:wilds_naga", 5, 640, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 480)
    public void caveCentipedePoison(GameTestHelper h) {
        run(h, "jugcraft:beast_centipede_head", 1.2, 460, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 1580)
    public void desertGusterRangedBlasts(GameTestHelper h) {
        run(h, "jugcraft:beast_guster", 6, 1560, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 470)
    public void bluffLandingsAndCloseSpikes(GameTestHelper h) {
        run(h, "jugcraft:wilds_bluff", 0.8, 450, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 470)
    public void bluffDistantSpikes(GameTestHelper h) {
        run(h, "jugcraft:wilds_bluff", 6, 450, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 190)
    public void wildenGuardianMelee(GameTestHelper h) {
        run(h, "jugcraft:nouveau_wilden_guardian", 1.2, 160, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 190)
    public void wildenStalkerMelee(GameTestHelper h) {
        run(h, "jugcraft:nouveau_wilden_stalker", 1.2, 160, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 100)
    public void wildenHunterBeforeWolfSummon(GameTestHelper h) {
        // A Hunter can call a wolf on tick 80. Only test the solo opening here.
        run(h, "jugcraft:nouveau_wilden_hunter", 1.2, 79, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 250)
    public void immortalChasesFromEightBlocks(GameTestHelper h) {
        approach(h, "jugcraft:rotten_immortal", 220);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 320)
    public void wildenGuardianClosesToMelee(GameTestHelper h) {
        approach(h, "jugcraft:nouveau_wilden_guardian", 300);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 320)
    public void wildenStalkerClosesToMelee(GameTestHelper h) {
        approach(h, "jugcraft:nouveau_wilden_stalker", 300);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 880)
    public void soloRaptorChasesWithBlade(GameTestHelper h) {
        approach(h, "jugcraft:wilds_umvuthana_raptor", 850);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 500)
    public void phantomShadowDive(GameTestHelper h) {
        approach(h, "jugcraft:phantom_shadow", 480);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 360)
    public void blackKnightCharge(GameTestHelper h) {
        approach(h, "jugcraft:black_knight", 340);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 500)
    public void openingACampsiteMimic(GameTestHelper h) {
        encounter(h, "jugcraft:jimta_mimic", 2.5, 480, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 360)
    public void equippedPlunderer(GameTestHelper h) {
        approach(h, "jugcraft:supps_plunderer", 340);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 640)
    public void lonePlundererMansCannon(GameTestHelper h) {
        // Pin the pirate at its post. Its CrewGoal must find, aim and fire the loaded cannon.
        run(h, "jugcraft:supps_plunderer", 8, 620, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 440)
    public void portAftGunnerAgainstDiamond(GameTestHelper h) {
        mountedCannon(h, Mount.SHIP);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 440)
    public void cannonBoatAgainstDiamond(GameTestHelper h) {
        mountedCannon(h, Mount.ENCOUNTER_BOAT);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 150)
    public void plundererCannotFirePlayerBoat(GameTestHelper h) {
        mountedCannon(h, Mount.OWNED_BOAT);
    }

    private enum Mount { SHIP, ENCOUNTER_BOAT, OWNED_BOAT }

    private static void mountedCannon(GameTestHelper h, Mount mount) {
        boolean boat = mount != Mount.SHIP;
        var level = h.getLevel();
        h.assertTrue(level.getDifficulty() == Difficulty.HARD, "Mounted cannon requires Hard");
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        buildShell(level, center, Blocks.STONE, 7, 6, 4, false);
        var start = Vec3.atBottomCenterOf(center.offset(-1, 0, -1));
        var target = start.add(7, 0, 0);
        var player = diamondSurvivor(h, target);
        var ball = OwnerSupplementaries.ITEMS.get("cannonball");
        Entity vessel;
        OwnerPlunderer gunner;
        Container stores;
        if (boat) {
            for (int x = -2; x <= 0; x++) for (int z = -2; z <= 0; z++) {
                level.setBlockAndUpdate(center.offset(x, -2, z), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, -1, z), Blocks.WATER.defaultBlockState());
            }
            var skiff = OwnerCannonBoat.TYPES.get("oak").create(level, EntitySpawnReason.TRIGGERED);
            skiff.snapTo(start.x, start.y - 0.3, start.z, -90, 0);
            if (mount == Mount.OWNED_BOAT) {
                // Register a real owner before forcibly seating the NPC. Even this bypass of
                // the AI's boat-selection rule must not let it spend a player's ammunition.
                player.snapTo(start.add(1, 0, 0));
                skiff.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
                if (player.isPassenger()) player.stopRiding();
                holdPlayer(player, target);
            }
            h.assertTrue(skiff.unowned() == (mount == Mount.ENCOUNTER_BOAT), "Expected boat ownership");
            skiff.setItem(0, new ItemStack(Items.GUNPOWDER, 8));
            skiff.setItem(1, new ItemStack(ball, 8));
            gunner = OwnerPlunderer.TYPE.create(level, EntitySpawnReason.STRUCTURE);
            gunner.snapTo(start);
            gunner.finalizeSpawn(level, level.getCurrentDifficultyAt(center), EntitySpawnReason.STRUCTURE, null);
            h.assertTrue(gunner.startRiding(skiff, true, true), "Seat the pirate at the boat gun");
            vessel = skiff;
            stores = skiff;
        } else {
            // Use a fixed hull with the real ship's crew, station geometry and ballistics.
            // Provision only the port aft gun. No other crew may fire, board or share the fight.
            var ship = TestVessels.STUB.create(level, EntitySpawnReason.TRIGGERED);
            ship.snapTo(start.x - 2, start.y - 1, start.z + 2, 0, 0);
            h.assertTrue(PirateCrew.provision(level, ship, new int[]{3}) == 1, "One port aft gunner");
            gunner = (OwnerPlunderer) ship.getFirstPassenger();
            vessel = ship;
            stores = gunner.getInventory();
        }
        level.addFreshEntityWithPassengers(vessel);
        h.assertTrue(!gunner.getType().builtInRegistryHolder().is(BOSSES) && gunner.getVehicle() == vessel
                && stores.countItem(Items.GUNPOWDER) == 8 && stores.countItem(ball) == 8, "One equipped non-boss gunner");
        gunner.setTarget(player);
        var trace = new Trace(false);
        long began = level.getGameTime();
        h.onEachTick(() -> {
            int tick = (int) (level.getGameTime() - began);
            if (tick <= 0) return;
            if (player.isAlive()) player.doTick();
            h.assertTrue(gunner.getVehicle() == vessel && vessel.getPassengers().size() == 1, "Keep a lone mounted pirate");
            if (player.getHealth() < trace.health) {
                var source = player.getLastDamageSource();
                h.assertTrue(source != null && source.getEntity() == gunner && source.getDirectEntity() instanceof OwnerCannonball,
                        "Only the mounted pirate's cannonballs may hit the survivor");
            }
            trace.sample(player, tick);
            if (mount == Mount.OWNED_BOAT) {
                h.assertTrue(gunner.getTarget() == player && gunner.hasLineOfSight(player)
                        && gunner.canAttack(player) && vessel.getFirstPassenger() == gunner,
                        "A seated pirate would have a clear shot from the matching unowned boat");
                h.assertTrue(trace.hits.isEmpty() && stores.countItem(Items.GUNPOWDER) == 8
                        && stores.countItem(ball) == 8, "NPC cannot fire player-owned boat ammunition");
                if (tick >= 120) {
                    gunner.discard();
                    vessel.discard();
                    h.succeed();
                    return;
                }
            }
            if (player.isAlive() && tick < 420) {
                holdPlayer(player, target);
                // Hold horizontal range while the real boat floats, turns, aims and reloads.
                if (boat) {
                    vessel.snapTo(new Vec3(start.x, vessel.getY(), start.z));
                    vessel.setDeltaMovement(0, vessel.getDeltaMovement().y, 0);
                }
                return;
            }
            int powder = stores.countItem(Items.GUNPOWDER), shots = stores.countItem(ball);
            for (var grave : GraveStore.get(level.getServer()).owned(player.getUUID())) DeathGraveGameTests.clear(h, grave);
            trace.check(h, "jugcraft:supps_plunderer " + (boat ? "cannon boat" : "port aft gun"), 7, false, tick, player.isAlive());
            trace.checkCannon(h, 8 - powder, 8 - shots);
            gunner.discard();
            vessel.discard();
            h.succeed();
        });
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 900)
    public void soloRaptorPoisonDarts(GameTestHelper h) {
        run(h, "jugcraft:wilds_umvuthana_raptor", 2, 870, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 300)
    public void soloRaptorRepeatedCounters(GameTestHelper h) {
        encounter(h, "jugcraft:wilds_umvuthana_raptor", 1.5, 270, null, Mode.COUNTER);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 840)
    public void iceSpiderPatrolEmergence(GameTestHelper h) {
        // Emergence starts a recovery period. The hunter can close to swipe range during it.
        encounter(h, "jugcraft:jimtafacts_ice_spider", 8, 810, null, Mode.PATROL);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 840)
    public void awakeIceSpiderGrapple(GameTestHelper h) {
        // An awake spider sees prey beyond five blocks and opens with its grapple pounce.
        approach(h, "jugcraft:jimtafacts_ice_spider", 810);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 530)
    public void iceSpiderCloseSwipes(GameTestHelper h) {
        run(h, "jugcraft:jimtafacts_ice_spider", 2.5, 500, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 280)
    public void fortMagehunterWithEnchantedSword(GameTestHelper h) {
        // The tower template supplies no weapon. The first AI tick equips Sharpness V.
        approach(h, "jugcraft:jimtafacts_magehunter_vindicator", 250);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 350)
    public void catacombsZombieWithStrength(GameTestHelper h) {
        approach(h, "jugcraft:jimtafacts_catacombs_zombie", 320);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 210)
    public void catacombsNecromancerBeforeSummon(GameTestHelper h) {
        // Observe the wither and blood bolts before the third cast summons a second mob.
        run(h, "jugcraft:jimtafacts_necromancer", 6, 180, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 210)
    public void fortArchevokerBeforeVex(GameTestHelper h) {
        // Two evocation bolts, ending before the third cast can summon a Vex.
        run(h, "jugcraft:jimtafacts_archevoker", 6, 180, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 840)
    public void provokedVillagePriest(GameTestHelper h) {
        encounter(h, "jugcraft:jimtafacts_priest", 2.5, 810, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 210)
    public void cursedArmorStandAfterRetreat(GameTestHelper h) {
        // Provoke at close range, then move outside its three-block reach after the first strike.
        encounter(h, "jugcraft:jimtafacts_cursed_armor_stand", 1.5, 180, null, Mode.HOLD);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 840)
    public void provokedTowerPyromancer(GameTestHelper h) {
        encounter(h, "jugcraft:jimtafacts_pyromancer", 2.5, 810, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 270)
    public void provokedTowerCryomancerBeforeSummon(GameTestHelper h) {
        // The fourth cast can summon a polar bear.
        encounter(h, "jugcraft:jimtafacts_cryomancer", 2.5, 240, null, Mode.APPROACH);
    }

    // Naturally hostile cave spawns only. Posted town workers and the summoned Goblin King are separate.
    // The Landscape Mimic pursues a player on sight, unlike the campsite chest Mimic.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeGarchChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_garch", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeGobChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_gob", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeGobberChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_gobber", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeGobloChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_goblo", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeGoomChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_goom", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeHobgobChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_hobgob", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeMimicChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_mimic", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void landscapeOgreChase(GameTestHelper h) {
        approach(h, "jugcraft:landscape_ogre", 580);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 370)
    public void spaceKookChase(GameTestHelper h) {
        approach(h, "jugcraft:space_kook", 340);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 350)
    public void captainCutlerInWater(GameTestHelper h) {
        run(h, "jugcraft:captain_cutler", 1.2, 320, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 270)
    public void deadBeardZombieLackeyAlone(GameTestHelper h) {
        run(h, "jugcraft:rotten_zombie_lackey", 1.2, 240, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 270)
    public void deadBeardSkeletonLackeyAlone(GameTestHelper h) {
        run(h, "jugcraft:rotten_skeleton_lackey", 1.2, 240, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 270)
    public void mummyScarabAlone(GameTestHelper h) {
        run(h, "jugcraft:rotten_scarab", 1.2, 240, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 270)
    public void burnedAfterConversion(GameTestHelper h) {
        run(h, "jugcraft:rotten_burned", 1.2, 240, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 150)
    public void burnedAfterEscape(GameTestHelper h) {
        run(h, "jugcraft:rotten_burned", 1.2, 120, true);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 140)
    public void deadBeardBeforeCrewSummon(GameTestHelper h) {
        // 100 ticks of cooldown and a 20-tick cast precede the first crew.
        run(h, "jugcraft:rotten_dead_beard", 1.2, 110, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 140)
    public void mummyHungerBeforeScarabs(GameTestHelper h) {
        // The earliest scarab summon is at tick 115.
        run(h, "jugcraft:rotten_mummy", 1.2, 110, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 530)
    public void provokedFroststalkerSlowingBites(GameTestHelper h) {
        encounter(h, "jugcraft:beast_froststalker", 2.5, 500, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 640)
    public void provokedMangroveApothecarist(GameTestHelper h) {
        encounter(h, "jugcraft:jimtafacts_apothecarist", 2.5, 610, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 610)
    public void provokedLevelThreePeacockSpider(GameTestHelper h) {
        encounter(h, "jugcraft:fable_peacock_spider", 2.5, 580, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 600)
    public void levelThreeFrogmanVenom(GameTestHelper h) {
        run(h, "jugcraft:fable_frogman", 1.2, 580, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 150)
    public void levelThreeFrogmanVenomAfterEscape(GameTestHelper h) {
        run(h, "jugcraft:fable_frogman", 1.2, 120, true);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 350)
    public void dropbearApproach(GameTestHelper h) {
        approach(h, "jugcraft:beast_dropbear", 330);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 350)
    public void provokedKomodoBiteAndVenom(GameTestHelper h) {
        encounter(h, "jugcraft:beast_komodo_dragon", 2.5, 330, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 340)
    public void provokedTusklinInReach(GameTestHelper h) {
        encounter(h, "jugcraft:beast_tusklin", 2.5, 320, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 340)
    public void skelewagInWater(GameTestHelper h) {
        run(h, "jugcraft:beast_skelewag", 1.6, 320, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 900)
    public void provokedJinxPoisonDarts(GameTestHelper h) {
        run(h, "jugcraft:fable_jinx", 4, 870, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 1580)
    public void murmurRangedBlasts(GameTestHelper h) {
        run(h, "jugcraft:beast_murmur", 6, 1560, false);
    }

    // Retaliating wild Walkers have no owner to cast the elemental spell variants.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedNouveauBlazingWealdWalker(GameTestHelper h) { retaliation(h, "jugcraft:nouveau_blazing_weald_walker"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedNouveauCascadingWealdWalker(GameTestHelper h) { retaliation(h, "jugcraft:nouveau_cascading_weald_walker"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedNouveauFlourishingWealdWalker(GameTestHelper h) { retaliation(h, "jugcraft:nouveau_flourishing_weald_walker"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedNouveauVexingWealdWalker(GameTestHelper h) { retaliation(h, "jugcraft:nouveau_vexing_weald_walker"); }

    // Provoke each remaining source of venom or root, including airborne and aquatic attacks.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastRattlesnake(GameTestHelper h) { retaliation(h, "jugcraft:beast_rattlesnake"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastTarantulaHawk(GameTestHelper h) { retaliation(h, "jugcraft:beast_tarantula_hawk"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeDesertScorpion(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_desert_scorpion"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeJungleScorpion(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_jungle_scorpion"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeSnake(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_snake"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeJellyfish(GameTestHelper h) { encounter(h, "jugcraft:wildlife_jellyfish", 0.9, 400, null, Mode.CONTACT); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedFableScorpion(GameTestHelper h) { retaliation(h, "jugcraft:fable_scorpion"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedFableDesertMojo(GameTestHelper h) { retaliation(h, "jugcraft:fable_desert_mojo"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedFableForestMojo(GameTestHelper h) { retaliation(h, "jugcraft:fable_forest_mojo"); }

    // Large neutral animals and predators can follow a bite with a charged strike.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastBison(GameTestHelper h) { retaliation(h, "jugcraft:beast_bison"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastBunfungus(GameTestHelper h) { retaliation(h, "jugcraft:beast_bunfungus"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastElephant(GameTestHelper h) { retaliation(h, "jugcraft:beast_elephant"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastMoose(GameTestHelper h) { retaliation(h, "jugcraft:beast_moose"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastRhinoceros(GameTestHelper h) { retaliation(h, "jugcraft:beast_rhinoceros"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastGrizzlyBear(GameTestHelper h) { retaliation(h, "jugcraft:beast_grizzly_bear"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastKangaroo(GameTestHelper h) { retaliation(h, "jugcraft:beast_kangaroo"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastCrocodile(GameTestHelper h) { retaliation(h, "jugcraft:beast_crocodile"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastSunbird(GameTestHelper h) { retaliation(h, "jugcraft:beast_sunbird"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastHammerheadShark(GameTestHelper h) { encounter(h, "jugcraft:beast_hammerhead_shark", 1.7, 400, null, Mode.CONTACT); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedBeastOrca(GameTestHelper h) { encounter(h, "jugcraft:beast_orca", 2.4, 400, null, Mode.CONTACT); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedGroveYeti(GameTestHelper h) { retaliation(h, "jugcraft:grove_yeti"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeElephant(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_elephant"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeMammoth(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_mammoth"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeHippo(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_hippo"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeRhino(GameTestHelper h) { retaliation(h, "jugcraft:wildlife_rhino"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildlifeGreatWhiteShark(GameTestHelper h) { encounter(h, "jugcraft:wildlife_great_white_shark", 1.3, 400, null, Mode.CONTACT); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedMountHighlandYak(GameTestHelper h) { retaliation(h, "jugcraft:mount_highland_yak"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedMountDragon(GameTestHelper h) { retaliation(h, "jugcraft:mount_dragon"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedMountArchelon(GameTestHelper h) { encounter(h, "jugcraft:mount_archelon", 1.4, 400, null, Mode.CONTACT); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCachalotWhale(GameTestHelper h) {
        encounter(h, "jugcraft:beast_cachalot_whale", 5, 400, null, Mode.CONTACT);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedWildChima(GameTestHelper h) { retaliation(h, "jugcraft:chima"); }

    // Natural cave enemies (including the largest merged attack) and provoked cave fauna.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void teletorApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_teletor", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void magnetronApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_magnetron", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void boundroidApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_boundroid", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void ferrouslimeApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_ferrouslime", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void nucleeperApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_nucleeper", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void brainiacApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_brainiac", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void gammaroachApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_gammaroach", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void underzealotApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_underzealot", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void corrodentApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_corrodent", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void vesperApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_vesper", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void caniacApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_caniac", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void gumbeeperApproach(GameTestHelper h) { approach(h, "jugcraft:cavern_gumbeeper", 520); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 540)
    public void mergedFerrouslimeApproach(GameTestHelper h) {
        encounter(h, "jugcraft:cavern_ferrouslime", 8, 520, null, Mode.MERGED);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernNotor(GameTestHelper h) { retaliation(h, "jugcraft:cavern_notor"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernGumWorm(GameTestHelper h) { retaliation(h, "jugcraft:cavern_gum_worm"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernCaramelCube(GameTestHelper h) {
        encounter(h, "jugcraft:cavern_caramel_cube", 1, 400, null, Mode.CONTACT);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernRelicheirus(GameTestHelper h) { retaliation(h, "jugcraft:cavern_relicheirus"); }

    // Eight blocks tall. Use a taller empty structure to keep its head clear of the test barrier.
    @GameTest(structure = "jugcraft-test:drone_tower", environment = HARD, maxTicks = 420)
    public void provokedCavernAtlatitan(GameTestHelper h) { retaliation(h, "jugcraft:cavern_atlatitan"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernDeepOneMage(GameTestHelper h) { retaliation(h, "jugcraft:cavern_deep_one_mage"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernDeepOne(GameTestHelper h) { retaliation(h, "jugcraft:cavern_deep_one"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernDeepOneKnight(GameTestHelper h) { retaliation(h, "jugcraft:cavern_deep_one_knight"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernCandicorn(GameTestHelper h) { retaliation(h, "jugcraft:cavern_candicorn"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernGummyBear(GameTestHelper h) { retaliation(h, "jugcraft:cavern_gummy_bear"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernSubterranodon(GameTestHelper h) { retaliation(h, "jugcraft:cavern_subterranodon"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernVallumraptor(GameTestHelper h) { retaliation(h, "jugcraft:cavern_vallumraptor"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernGrottoceratops(GameTestHelper h) { retaliation(h, "jugcraft:cavern_grottoceratops"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernTremorsaurus(GameTestHelper h) { retaliation(h, "jugcraft:cavern_tremorsaurus"); }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void provokedCavernRaycat(GameTestHelper h) { retaliation(h, "jugcraft:cavern_raycat"); }

    // The remaining predators share the low (3 base) bite with ordinary neutral fauna.
    // Cover each predator, the Skunk's separate nausea pulse and each ordinary neutral below.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedBeastAnaconda(GameTestHelper h) {
        encounter(h, "jugcraft:beast_anaconda", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedBeastFrilledShark(GameTestHelper h) {
        encounter(h, "jugcraft:beast_frilled_shark", 1.15, 220, null, Mode.CONTACT);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedBeastSnowLeopard(GameTestHelper h) {
        encounter(h, "jugcraft:beast_snow_leopard", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedBeastTiger(GameTestHelper h) {
        encounter(h, "jugcraft:beast_tiger", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedWildlifeAlligator(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_alligator", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedWildlifeKomodoDragon(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_komodo_dragon", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedWildlifeLion(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_lion", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedWildlifePiranha(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_piranha", 0.7, 220, null, Mode.CONTACT);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedWildlifeTiger(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_tiger", 2.5, 220, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void provokedBeastSkunk(GameTestHelper h) {
        encounter(h, "jugcraft:beast_skunk", 2.5, 220, null, Mode.RETALIATE);
    }

    private static final int ANIMAL_TICKS = 220;
    private static final int BATCH_TICKS = 6 * (ANIMAL_TICKS + 1) + 20;

    // One encounter at a time per arena. A new player and a new animal have independent health,
    // armor, AI, effects and cooldowns. No target assignment or scripted attacks after provocation.
    private static void animalBatch(GameTestHelper h, Mode mode, String... animals) {
        h.onEachTick(new Runnable() {
            int next;
            Runnable current;

            @Override public void run() {
                if (current == null && mode != Mode.RETALIATE) {
                    current = timedEncounter(h, "jugcraft:" + animals[next], 0.4, 120, null, mode, false, this::finish);
                }
                if (current == null) {
                    var species = Menagerie.SPECIES.get(animals[next]);
                    h.assertTrue(species != null && species.mood().equals("neutral"), "Missing neutral " + animals[next]);
                    // Swimmers and flyers stay just within reach. Leave a small horizontal gap
                    // between bounding boxes. Land and amphibious animals close the gap themselves.
                    boolean contact = species.aquatic() || species.flying();
                    double range = contact ? Math.round((0.4 + species.width() / 2) * 100) / 100.0 : 2.5;
                    current = timedEncounter(h, "jugcraft:" + species.id(), range, ANIMAL_TICKS, null,
                            contact ? Mode.CONTACT : Mode.RETALIATE, true, this::finish);
                }
                current.run();
            }

            private void finish(ServerPlayer player) {
                TestPlayers.leave(player);
                current = null;
                if (++next == animals.length) h.succeed();
            }
        });
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralSwimmers(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "beast_catfish", "beast_giant_squid", "beast_mantis_shrimp", "mount_nudibranch", "wildlife_ray");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralFlyers(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "beast_bald_eagle", "beast_crow", "beast_seagull", "fable_wisp", "wildlife_vulture");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralFlyingMounts(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "mount_colelytra", "mount_courierbird", "mount_griffon", "mount_moth");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralAmphibiousAnimalsOnLand(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "beast_alligator_snapping_turtle", "beast_caiman", "beast_mudskipper",
                "beast_shoebill", "fable_bullfrog", "wildlife_crab");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralBeastsOnLand(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "beast_anteater", "beast_capuchin_monkey", "beast_emu",
                "beast_gelada_monkey", "beast_gorilla", "beast_leafcutter_ant");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralBeastsAndUnderminer(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "beast_maned_wolf", "beast_raccoon", "beast_rocky_roller",
                "beast_tasmanian_devil", "beast_underminer");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralWildlifeOnLand(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "wildlife_bear", "wildlife_black_bear", "wildlife_boar", "wildlife_hedgehog", "wildlife_ostrich");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralFableAndGroveAnimals(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "fable_mantis", "fable_scarab", "grove_cactem", "grove_sporeling");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = BATCH_TICKS)
    public void neutralGroundMounts(GameTestHelper h) {
        animalBatch(h, Mode.RETALIATE, "mount_acencia", "mount_direwolf", "mount_geckotoalizard", "mount_ridinglizard");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 260)
    public void unarmedLanternAndLostSoul(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "wilds_lantern", "forbidden_lost_soul");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 380)
    public void unarmedWildHelpers(GameTestHelper h) {
        if (!JugNouveau.enabled()) {
            h.succeed();
            return;
        }
        animalBatch(h, Mode.UNARMED, "nouveau_drygmy", "nouveau_whirlisprig", "starbuncle");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 120)
    public void grottolBurrowsInsteadOfAttacking(GameTestHelper h) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        buildShell(level, center, Blocks.DIRT, 6, 4, 4, false);
        var target = Vec3.atBottomCenterOf(center.east());
        var player = diamondSurvivor(h, target);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var grottol = WildGrottol.TYPE.create(level, EntitySpawnReason.NATURAL);
        grottol.snapTo(Vec3.atBottomCenterOf(center.west()));
        grottol.finalizeSpawn(level, level.getCurrentDifficultyAt(center), EntitySpawnReason.NATURAL, null);
        h.assertTrue(level.addFreshEntity(grottol), "Spawn a wild Grottol");
        long began = level.getGameTime();
        h.onEachTick(new Runnable() {
            boolean digging;

            @Override public void run() {
                long elapsed = level.getGameTime() - began;
                if (elapsed <= 0) return;
                player.doTick();
                holdPlayer(player, target);
                if (elapsed == 2) h.assertFalse(grottol.hurtServer(level, level.damageSources().playerAttack(player), 1),
                        "A bare-handed strike should glance off the Grottol");
                h.assertTrue(player.getHealth() == 20 && player.getActiveEffects().isEmpty() && grottol.getTarget() == null,
                        "The fleeing Grottol should never attack");
                digging |= grottol.action() == 2;
                if (grottol.isRemoved()) {
                    h.assertTrue(digging && elapsed >= 70, "Follow its flight through burrowing");
                    Jugcraft.LOGGER.info("Overworld passive control jugcraft:wilds_grottol — burrowed at tick {}", elapsed);
                    h.succeed();
                }
            }
        });
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveLandBeasts(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "beast_banana_slug", "beast_cockroach", "beast_gazelle", "beast_jerboa",
                "beast_mungus", "beast_rain_frog", "beast_roadrunner");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 980)
    public void passiveLandCompanions(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "companion_jumping_spider", "companion_leaf_insect", "companion_red_panda",
                "companion_roly_poly", "companion_snail", "companion_stag_beetle", "companion_stick_bug",
                "companion_weevil");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveGroveAndFieldAnimals(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "ecology_squirrel", "fable_ladybug", "fable_shroomling", "fauna_deer",
                "fauna_snail", "fauna_turkey", "grove_lizard");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 620)
    public void passiveSmallWildlife(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "wildlife_ant", "wildlife_caterpillar", "wildlife_deer", "wildlife_giraffe",
                "wildlife_lizard");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void passiveOtherLandWildlife(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "wildlife_mole", "wildlife_rat", "wildlife_snail", "wildlife_tortoise",
                "wildlife_turkey", "wildlife_zebra");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveSwimmingBeasts(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "beast_blobfish", "beast_comb_jelly", "beast_devils_hole_pupfish",
                "beast_flying_fish", "beast_lobster", "beast_mimic_octopus", "beast_triops");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveCaveSwimmers(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "cavern_gossamer_worm", "cavern_lanternfish", "cavern_radgill",
                "cavern_sea_pig", "cavern_sweetish_fish", "cavern_trilocaris", "cavern_tripodfish");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 380)
    public void passiveWaterCompanions(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "companion_dumbo_octopus", "companion_koi_fish", "companion_sea_bunny");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveAquaticWildlife(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "wildlife_anglerfish", "wildlife_bass", "wildlife_blobfish",
                "wildlife_catfish", "wildlife_clam", "wildlife_giant_isopod", "wildlife_starfish");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveFlyingBeasts(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "beast_blue_jay", "beast_flutter", "beast_fly", "beast_hummingbird",
                "beast_potoo", "beast_sugar_glider", "beast_toucan");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveFlyingCompanionsAndInsects(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "cavern_gloomoth", "companion_dragonfly", "companion_ladybug",
                "companion_shima_enaga", "fable_butterfly", "fable_dragonfly", "fauna_butterfly");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void passiveFlyingWildlife(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "fauna_dragonfly", "fauna_pixie", "wildlife_bird", "wildlife_butterfly",
                "wildlife_dragonfly", "wildlife_firefly");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 860)
    public void passiveAmphibiousAnimals(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "beast_platypus", "beast_seal", "beast_terrapin", "companion_ferret",
                "companion_otter", "ecology_coconut_crab", "ecology_penguin");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void passiveWetlandWildlife(GameTestHelper h) {
        animalBatch(h, Mode.PASSIVE, "fable_hermit_crab", "grove_lilytad", "grove_little_grebe", "grove_minipad",
                "wildlife_capybara", "wildlife_duck");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 240)
    public void aquaticJellyfishTouch(GameTestHelper h) {
        // No contact attack attribute. Let the real player tick collide with a living jellyfish.
        encounter(h, "jugcraft:aquatic_jellyfish", 0.4, ANIMAL_TICKS, null, Mode.TOUCH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void unarmedRiverFish(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "aquatic_arapaima", "aquatic_bayad", "aquatic_boulti", "aquatic_capitaine",
                "aquatic_piranha", "aquatic_synodontis");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void unarmedOceanFish(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "aquatic_atlantic_cod", "aquatic_atlantic_halibut", "aquatic_atlantic_herring",
                "aquatic_pacific_halibut", "aquatic_red_grouper", "aquatic_tuna");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void unarmedColdWaterFish(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "aquatic_blackfish", "aquatic_largemouth_bass", "aquatic_pink_salmon",
                "aquatic_pollock", "aquatic_rainbow_trout", "aquatic_tambaqui");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 260)
    public void unarmedShroomas(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "aquatic_brown_shrooma", "aquatic_red_shrooma");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 500)
    public void unarmedTurtlesAndLivestock(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "aquatic_arrau_turtle", "aquatic_box_turtle", "flowery_moobloom", "reindeer");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 740)
    public void unarmedHorses(GameTestHelper h) {
        animalBatch(h, Mode.UNARMED, "friesian_horse", "giant_finnhorse", "icelandic_horse", "mongolian_horse", "shire_horse", "pegasus");
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 420)
    public void seaBearSummonedWithFishOil(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(level.getDifficulty() == Difficulty.HARD, "Sea Bear requires Hard");
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        buildShell(level, center, Blocks.STONE, 6, 4, 4, false);
        // A shallow pool: stand on the dry bank and click its bed, with water above the hit.
        var bed = center.below(2);
        level.setBlockAndUpdate(bed, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(center.below(), Blocks.WATER.defaultBlockState());
        var target = Vec3.atBottomCenterOf(center).add(2.5, 0, 0);
        var player = diamondSurvivor(h, target);
        var oil = new ItemStack(Menagerie.item("beast_fish_oil"));
        player.setItemInHand(InteractionHand.MAIN_HAND, oil);
        var hit = new BlockHitResult(Vec3.atCenterOf(bed).add(0, 0.5, 0), Direction.UP, bed, false);
        oil.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        var bears = level.getEntitiesOfClass(MenagerieAnimal.class, new AABB(center).inflate(2),
                animal -> animal.species().id().equals("beast_sea_bear"));
        h.assertTrue(bears.size() == 1 && player.getMainHandItem().is(Items.GLASS_BOTTLE), "Fish oil summons one Sea Bear");
        var bear = bears.getFirst();
        h.assertTrue(bear.getTarget() == player && bear.owner() == null && bear.species().health() < 120
                && !bear.getType().builtInRegistryHolder().is(BOSSES), "A wild non-boss targets its summoner");
        bear.getRandom().setSeed(317L);
        var trace = new Trace(true);
        long began = level.getGameTime();
        h.onEachTick(() -> {
            int tick = (int) (level.getGameTime() - began);
            if (tick <= 0) return;
            if (player.isAlive()) player.doTick();
            if (player.getHealth() < trace.health) {
                var source = player.getLastDamageSource();
                h.assertTrue(source != null && source.getDirectEntity() == bear, "Only the Sea Bear should cause damage");
            }
            trace.sample(player, tick);
            if (bear.distanceToSqr(player) < 4) trace.closed = true;
            if (player.isAlive() && tick < 400) {
                holdPlayer(player, target);
                return;
            }
            bear.discard();
            for (var grave : GraveStore.get(level.getServer()).owned(player.getUUID())) DeathGraveGameTests.clear(h, grave);
            trace.check(h, "jugcraft:beast_sea_bear", 2.5, false, tick, player.isAlive());
            trace.checkRetaliation(h, "jugcraft:beast_sea_bear", tick, player.isAlive());
            h.succeed();
        });
    }

    // These two peaceful animals have the stronger contact attribute. Keep their longer controls.
    @GameTest(structure = ARENA, environment = HARD, maxTicks = 180)
    public void passiveCamelDoesNotRetaliate(GameTestHelper h) {
        encounter(h, "jugcraft:ecology_camel", 1.4, 160, null, Mode.PASSIVE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 180)
    public void passiveWhaleDoesNotRetaliate(GameTestHelper h) {
        encounter(h, "jugcraft:wildlife_whale", 2.25, 160, null, Mode.PASSIVE);
    }

    private static void retaliation(GameTestHelper h, String id) {
        // Within player reach. Only the initial provocation is scripted. The mob must select its
        // own target, close the gap and land subsequent attacks using normal AI and movement.
        encounter(h, id, 3, 400, null, Mode.RETALIATE);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 75)
    public void creeperCloseBlast(GameTestHelper h) {
        run(h, "minecraft:creeper", 2, 60, false);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 75)
    public void creeperBlastAtFourBlocks(GameTestHelper h) {
        run(h, "minecraft:creeper", 4, 60, false);
    }

    @GameTest(structure = ARENA, environment = HARD)
    public void wildenMeleeStillHitsGolems(GameTestHelper h) {
        if (JugNouveau.enabled()) {
            for (String variant : List.of("guardian", "hunter", "stalker")) {
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Jugcraft.id("nouveau_wilden_" + variant));
                var wilden = (Mob) type.create(h.getLevel(), EntitySpawnReason.NATURAL);
                wilden.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(7, 2, 7))));
                h.assertTrue(h.getLevel().addFreshEntity(wilden), "Spawn Wilden " + variant);
                checkOriginalMelee(h, wilden, 4);
                wilden.discard();
            }
        }
        h.succeed();
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 70)
    public void soloRaptorCounterAgainstHowler(GameTestHelper h) {
        // The Raptor treats an Elokosa as prey, but excludes iron golems from its targets.
        var level = h.getLevel();
        var raptor = WildUmvuthana.RAPTOR.create(level, EntitySpawnReason.NATURAL);
        var prey = WildElokosa.HOWLER.create(level, EntitySpawnReason.NATURAL);
        var pos = h.absolutePos(new BlockPos(7, 2, 7));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.east().below(), Blocks.STONE.defaultBlockState());
        raptor.getRandom().setSeed(317L);
        raptor.mask(0);
        raptor.setNoAi(true);
        prey.setNoAi(true);
        raptor.snapTo(Vec3.atBottomCenterOf(pos));
        prey.snapTo(Vec3.atBottomCenterOf(pos.east()).add(0.5, 0, 0));
        raptor.setYRot(-90);
        raptor.setTarget(prey);
        h.assertTrue(level.addFreshEntity(raptor) && level.addFreshEntity(prey), "Spawn Raptor and Howler");
        float before = prey.getHealth();
        var counter = new Counter();
        long began = level.getGameTime();
        h.onEachTick(() -> {
            int tick = (int) (level.getGameTime() - began);
            if (counter.rounds == 0) counter.press(h, raptor, prey, tick);
            if (tick < 38) return;
            h.assertTrue(counter.rounds == 1 && before - prey.getHealth() == 18,
                    "A full Raptor counter still deals 18 HP to a Howler, measured " + (before - prey.getHealth()));
            h.succeed();
        });
    }

    private static void run(GameTestHelper h, String id, double range, int duration, boolean escape) {
        run(h, id, range, duration, escape, null);
    }

    private static void run(GameTestHelper h, String id, double range, int duration, boolean escape,
                            Werewolf.@Nullable Kind kind) {
        encounter(h, id, range, duration, kind, escape ? Mode.ESCAPE : Mode.HOLD);
    }

    private static void approach(GameTestHelper h, String id, int duration) {
        encounter(h, id, 8, duration, null, Mode.APPROACH);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 20)
    public void plundererCannonStillDamagesMobs(GameTestHelper h) {
        cannonControl(h, Shot.CREW_TO_MOB);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 20)
    public void playerCannonStillDamagesMobs(GameTestHelper h) {
        cannonControl(h, Shot.PLAYER_TO_MOB);
    }

    @GameTest(structure = ARENA, environment = HARD, maxTicks = 20)
    public void playerCannonCannotHarmOtherPlayers(GameTestHelper h) {
        cannonControl(h, Shot.PLAYER_TO_PLAYER);
    }

    private enum Shot { CREW_TO_MOB, PLAYER_TO_MOB, PLAYER_TO_PLAYER }

    private static void cannonControl(GameTestHelper h, Shot shot) {
        var level = h.getLevel();
        var origin = new BlockPos(4, 2, 7);
        var aim = origin.east(5);
        for (int i = 0; i <= 9; i++) {
            level.setBlockAndUpdate(h.absolutePos(origin.east(i).below()), Blocks.STONE.defaultBlockState());
        }
        LivingEntity shooter = shot == Shot.CREW_TO_MOB
                ? h.spawnWithNoFreeWill(OwnerPlunderer.TYPE, origin) : survivorAt(h, origin);
        LivingEntity victim = shot == Shot.PLAYER_TO_PLAYER
                ? survivorAt(h, aim) : h.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, aim);
        // PlayerProjectileMixin intentionally lets the ball pass through another player.
        // A target directly behind the player distinguishes that path from a complete miss.
        var beyond = shot == Shot.PLAYER_TO_PLAYER ? h.spawnWithNoFreeWill(OwnerPlunderer.TYPE, aim.east(3)) : null;
        float before = victim.getHealth();
        h.assertTrue(victim.getArmorValue() == 0, "Measure raw damage against an unarmored target");
        // A shot from the same distance and speed in every control. The target is inside the first step.
        var ball = PirateShipTesting.fire(level, shooter, victim.position().add(-1.5, 1, 0), new Vec3(1.8, 0, 0));
        h.runAfterDelay(4, () -> {
            float loss = before - victim.getHealth();
            Jugcraft.LOGGER.info("Overworld cannon control {} — {} HP", shot, loss);
            h.assertTrue(ball.isRemoved(), "The cannonball must actually collide: " + shot);
            if (beyond != null) {
                h.assertTrue(loss == 0, "A player-fired cannonball damaged another player");
                h.assertTrue(beyond.getHealth() < beyond.getMaxHealth(),
                        "A peer must not intercept a projectile headed for the hostile behind them");
            } else {
                // Full force is 6 * speed squared, allowing for one tick of drag and gravity.
                h.assertTrue(loss >= 18.9F && loss < 19.6F, "Lost original cannon impact: " + shot + " took " + loss);
            }
            h.succeed();
        });
    }

    private static ServerPlayer survivorAt(GameTestHelper h, BlockPos relative) {
        var player = TestPlayers.survivor(h);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        h.assertTrue(player.connection.hasClientLoaded(), "Survivor is damageable");
        holdPlayer(player, Vec3.atBottomCenterOf(h.absolutePos(relative)));
        player.doTick();
        player.setHealth(20);
        player.setAbsorptionAmount(0);
        player.damageCooldownTime = 0;
        return player;
    }

    private static OwnerSupplementData loadedCannon(GameTestHelper h, BlockPos at) {
        var block = OwnerSupplementaries.BLOCKS.get("cannon");
        var state = block.getStateDefinition().getPossibleStates().stream()
                .filter(s -> OwnerCannon.mount(s) == Direction.UP).findFirst().orElseThrow();
        h.getLevel().setBlockAndUpdate(at, state);
        var data = (OwnerSupplementData) h.getLevel().getBlockEntity(at);
        data.cannonYaw = -90;
        data.setItem(0, new ItemStack(Items.GUNPOWDER, 6));
        data.setItem(1, new ItemStack(OwnerSupplementaries.ITEMS.get("cannonball"), 6));
        return data;
    }

    static void buildShell(ServerLevel level, BlockPos center, Block shell, int halfWidth, int halfDepth,
                                   int roof, boolean openSky) {
        for (int x = -halfWidth; x <= halfWidth; x++) for (int z = -halfDepth; z <= halfDepth; z++) for (int y = -1; y <= roof; y++) {
            if (y == -1 || (y == roof && !openSky) || Math.abs(z) == halfDepth || Math.abs(x) == halfWidth) {
                level.setBlockAndUpdate(center.offset(x, y, z), shell.defaultBlockState());
            }
        }
    }

    static ServerPlayer diamondSurvivor(GameTestHelper h, Vec3 target) {
        var player = TestPlayers.survivor(h);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        h.assertTrue(player.connection.hasClientLoaded(), "Survivor is damageable");
        player.snapTo(target);
        player.setItemSlot(EquipmentSlot.HEAD, Items.DIAMOND_HELMET.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, Items.DIAMOND_BOOTS.getDefaultInstance());
        player.getFoodData().setFoodLevel(16); // No natural regeneration. Leave the level rules alone.
        player.doTick();
        player.setHealth(20);
        player.setAbsorptionAmount(0);
        player.damageCooldownTime = 0;
        h.assertTrue(player.getHealth() == 20 && player.getArmorValue() == 20, "Start at 10 hearts in full diamond");
        return player;
    }

    private enum Mode { HOLD, APPROACH, RETALIATE, CONTACT, PASSIVE, UNARMED, TOUCH, MERGED, PATROL, ESCAPE, COUNTER, THUNDER }

    private static void encounter(GameTestHelper h, String id, double range, int duration,
                                  Werewolf.@Nullable Kind kind, Mode mode) {
        if (id.startsWith("jugcraft:jimtafacts_") && !JimtaSpellbooks.enabled()) {
            Jugcraft.LOGGER.info("Skipping {} encounter with Concordance disabled", id);
            h.succeed();
            return;
        }
        if (id.startsWith("jugcraft:nouveau_") && !JugNouveau.enabled()) {
            Jugcraft.LOGGER.info("Skipping {} encounter with JugNouveau disabled", id);
            h.succeed();
            return;
        }
        h.onEachTick(timedEncounter(h, id, range, duration, kind, mode, false, player -> h.succeed()));
    }

    private static Runnable timedEncounter(GameTestHelper h, String id, double range, int duration,
                                           Werewolf.@Nullable Kind kind, Mode mode, boolean ordinaryNeutral,
                                           Consumer<ServerPlayer> finish) {
        boolean mobile = mode == Mode.APPROACH || mode == Mode.RETALIATE || mode == Mode.PATROL || mode == Mode.MERGED;
        boolean passive = mode == Mode.PASSIVE || mode == Mode.UNARMED;
        boolean fixedContact = mode == Mode.CONTACT || passive || mode == Mode.TOUCH;
        boolean retaliate = mode == Mode.RETALIATE || mode == Mode.CONTACT || passive;
        boolean escape = mode == Mode.ESCAPE;
        var level = h.getLevel();
        h.assertTrue(level.getDifficulty() == Difficulty.HARD, "Encounter requires Hard difficulty");
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
        h.assertTrue(type != null && BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals(id), "Missing type " + id);
        h.assertTrue(!type.builtInRegistryHolder().is(BOSSES), "Keep bosses out of the Overworld audit");
        boolean lackey = id.endsWith("rotten_zombie_lackey") || id.endsWith("rotten_skeleton_lackey");
        boolean summoned = lackey || id.endsWith("rotten_scarab");
        boolean burned = id.endsWith("rotten_burned");
        boolean magehunter = id.endsWith("jimtafacts_magehunter_vindicator");
        boolean catacombs = id.endsWith("jimtafacts_catacombs_zombie");
        var reason = summoned ? EntitySpawnReason.MOB_SUMMONED : burned ? EntitySpawnReason.CONVERSION
                : magehunter || catacombs ? EntitySpawnReason.STRUCTURE : EntitySpawnReason.NATURAL;
        var mob = (Mob) type.create(level, reason);
        h.assertTrue(mob != null, "Missing mob " + id);
        boolean ambush = kind == Werewolf.Kind.SHADOW && range >= Werewolf.SHADOW_STEP_MIN;
        if (kind != null) {
            h.assertTrue(Werewolves.fullMoon(level), "Werewolf fixture requires an actual full-moon night");
            ((Werewolf) mob).setKind(kind);
            mob.setHealth(mob.getMaxHealth());
        }

        // Inside the 16 x 8 x 16 arena. Isolate neighboring tests from target acquisition and explosions.
        var center = h.absolutePos(new BlockPos(7, 2, 7));
        var shell = mob instanceof Creeper ? Blocks.OBSIDIAN : Blocks.STONE;
        boolean phantom = id.endsWith("phantom_shadow");
        boolean howlerLeap = mobile && mob instanceof WildElokosa;
        boolean spider = mob instanceof JimtaEncounterCreatures.IceSpider;
        boolean whale = id.endsWith("beast_cachalot_whale");
        boolean openSky = mode == Mode.THUNDER || mob.getBbHeight() > 5;
        int roof = phantom || howlerLeap || spider || whale || mob.getBbHeight() > 3.9 ? 5 : 4;
        int halfWidth = whale ? 7 : 6, halfDepth = whale ? 7 : 4;
        buildShell(level, center, shell, halfWidth, halfDepth, roof, openSky);
        boolean cutler = id.endsWith("captain_cutler");
        boolean ocean = cutler || id.endsWith("beast_skelewag") || mob instanceof OwnerAquaculture.Fish
                || (fixedContact && mob instanceof MenagerieAnimal animal && animal.species().aquatic());
        if (ocean) {
            // Fight at the surface of a two-deep pool. The player can breathe throughout.
            for (int x = 1 - halfWidth; x < halfWidth; x++) for (int z = 1 - halfDepth; z < halfDepth; z++) {
                level.setBlockAndUpdate(center.offset(x, -2, z), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, -1, z), Blocks.WATER.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.WATER.defaultBlockState());
            }
        }
        boolean naga = id.endsWith("wilds_naga");
        boolean stalker = id.endsWith("wilden_stalker");
        var target = Vec3.atBottomCenterOf(center).add(whale ? 3.5 : range / 2, 0, 0);
        // Cutler spawns in two blocks of water. Keep his feet one block below the swimmer.
        var start = target.add(-range, phantom ? 2.7 : naga ? 1.75 : cutler ? -1 : fixedContact && ocean ? -0.25 : 0, 0);
        if (id.endsWith("elokosa_howler")) mob.setYRot(-90); // Face +X for directional claw attacks.
        var player = diamondSurvivor(h, target);

        mob.getRandom().setSeed(317L);
        if (mob instanceof WildUmvuthana raptor) {
            // Roll its normal leader loadout without the additional 3–4 mobs created by finalizeSpawn.
            raptor.setYRot(-90);
            raptor.getRandom().setSeed(mode == Mode.HOLD ? 0L : 317L);
            raptor.mask(0);
            h.assertTrue(raptor.weapon() == (mode == Mode.HOLD ? 1 : 0), "Seeded Raptor weapon matches encounter");
        }
        mob.setNoAi(false);
        holdPlayer(player, target);
        if (howlerLeap) player.setYRot(90); // Looking at it triggers its scream and the end of stalking.
        boolean mimic = id.endsWith("jimta_mimic");
        boolean stand = id.endsWith("jimtafacts_cursed_armor_stand");
        boolean provoke = retaliate || stand || id.endsWith("jimtafacts_priest") || id.endsWith("beast_froststalker")
                || id.endsWith("beast_komodo_dragon") || id.endsWith("beast_tusklin")
                || id.endsWith("fable_peacock_spider") || id.endsWith("jimtafacts_apothecarist")
                || id.endsWith("jimtafacts_pyromancer")
                || id.endsWith("jimtafacts_cryomancer");
        boolean landscape = id.startsWith("jugcraft:landscape_");
        boolean cavernEnemy = id.startsWith("jugcraft:cavern_") && !retaliate;
        if (mode == Mode.UNARMED || mode == Mode.TOUCH) {
            mob.snapTo(start);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), reason, null);
            h.assertTrue(mob.getAttribute(Attributes.ATTACK_DAMAGE) == null, "Expected no contact attribute: " + id);
        } else if (landscape || cavernEnemy) {
            // Let each wild cave enemy acquire the player on sight, without provocation or setTarget.
            mob.snapTo(start);
            mob.getRandom().setSeed(3L);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.NATURAL, null);
            h.assertTrue(mob instanceof MenagerieAnimal animal && animal.owner() == null
                    && animal.species().mood().equals("hostile") && animal.species().health() < 120,
                    "Expected a wild non-boss cave enemy: " + id);
            if (mode == Mode.MERGED) {
                // Five heads is the first fully powered form. The merged entity fights alone.
                var slime = (RecoveredFerrouslime) mob;
                slime.heads(5);
                slime.setHealth(slime.getMaxHealth());
                h.assertTrue(slime.getAttributeValue(Attributes.ATTACK_DAMAGE) == 10, "Use the merged attack");
            }
        } else if (retaliate && mob instanceof MenagerieAnimal animal) {
            mob.snapTo(start);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.NATURAL, null);
            h.assertTrue(animal.owner() == null && animal.species().mood().equals("passive") == (mode == Mode.PASSIVE),
                    "Expected the wild animal's actual disposition: " + id);
            if (ordinaryNeutral) {
                h.assertTrue(animal.species().id().equals(id.substring("jugcraft:".length()))
                        && mob.getAttributeValue(Attributes.ATTACK_DAMAGE) == 3, "Expected ordinary wild " + id);
            }
            if (mode == Mode.PASSIVE) {
                int expected = id.equals("jugcraft:ecology_camel") || id.equals("jugcraft:wildlife_whale") ? 8 : 3;
                h.assertTrue(mob.getAttributeValue(Attributes.ATTACK_DAMAGE) == expected, "Check the passive attack attribute: " + id);
            }
        } else if (mimic || provoke) {
            // These encounters start with a real interaction so their AI chooses the target.
            mob.snapTo(start);
        } else holdMob(player, mob, start, naga || phantom);
        if (mode == Mode.PATROL) ((JimtaEncounterCreatures.IceSpider) mob).emerge();
        boolean pirate = id.endsWith("supps_plunderer");
        var cannon = pirate && !mobile ? loadedCannon(h, center.west(3)) : null;
        if (id.endsWith("fable_frogman") || id.endsWith("fable_peacock_spider")) {
            // All three natural variants have weight 1. An unfinalized spawn never rolls venom.
            mob.getRandom().setSeed(3L);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.NATURAL, null);
            h.assertTrue(((MenagerieAnimal) mob).variant() == 2, "Natural level-three roll for " + id);
        }
        if (summoned || burned) {
            // The parents already have separate trials. Run one child with its actual summon loadout.
            // Burned can appear when a zombie dies in lava. Keep lava damage outside the trial.
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), reason, null);
            if (lackey) {
                h.assertTrue(mob.getMainHandItem().is(Items.STONE_SWORD)
                        && mob.getOffhandItem().is(Items.STONE_SWORD) == id.endsWith("skeleton_lackey"),
                        "Check the real crew loadout before measuring damage");
            }
        }
        if (catacombs) {
            // Exercise the strongest of the four rare dungeon mutations without depending on RNG.
            mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, Integer.MAX_VALUE, 0));
        }
        boolean hunter = id.endsWith("rotten_glacial_hunter");
        if (hunter || pirate || id.endsWith("undead_miner")) {
            // The one-hit roster calls create() alone, which leaves naturally equipped mobs unarmed.
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.NATURAL, null);
            var weapon = hunter ? BuiltInRegistries.ITEM.getValue(Jugcraft.id("rotten_spear"))
                    : pirate ? Items.GOLDEN_SWORD : Items.DIAMOND_PICKAXE;
            h.assertTrue(mob.getMainHandItem().is(weapon), "Missing natural weapon for " + id);
        }
        h.assertTrue(level.addFreshEntity(mob), "Spawn " + id);
        if (hunter) {
            // Let the hunter call its single escort outside melee range. Remove the escort before
            // either can attack. The ordinary hunter and the wolf get independent damage timelines.
            holdMob(player, mob, target.add(-5, 0, 0), false);
            mob.tick();
            var wolves = level.getEntitiesOfClass(RottenStorage.HunterWolf.class, mob.getBoundingBox().inflate(3));
            h.assertTrue(wolves.size() == 1 && wolves.getFirst().getTarget() == player && player.getHealth() == 20,
                    "Isolate the naturally equipped hunter before the first hit");
            wolves.getFirst().discard();
            holdMob(player, mob, start, false);
        }
        if (mimic) {
            mob.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            h.assertTrue(mob.getTarget() == player, "Opening the chest woke the Mimic");
        }
        // Both uncharged creepers use the same lit fuse, including outside their normal ignition range.
        if (mob instanceof Creeper creeper) creeper.ignite();

        var trace = new Trace(mobile);
        var counter = new Counter();
        long began = level.getGameTime();
        return () -> {
            int tick = (int) (level.getGameTime() - began);
            if (tick <= 0) return;
            // TestPlayers' embedded connection never runs the ordinary player tick.
            if (player.isAlive()) player.doTick();
            if (mode == Mode.THUNDER && (tick == 110 || tick == 180 || tick == 920)) {
                // Retry after damage immunity expires, then again after the 800-tick storm cooldown.
                thunderStep(h, mob, player, tick != 180);
            }
            if (ocean && tick >= 2) {
                h.assertTrue(mob.isInWater() && player.getAirSupply() > 0, "Test underwater contact without drowning");
            }
            if (magehunter && tick == 3) {
                var sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
                var sword = mob.getMainHandItem();
                h.assertTrue(sword.is(JimtaSpellbooks.ITEMS.get("magehunter"))
                        && sword.getEnchantments().getLevel(sharpness) == 5, "Tower guard must equip its Sharpness V sword");
            }
            if (catacombs && tick == 3) {
                h.assertTrue(mob.hasEffect(MobEffects.STRENGTH), "Test the Strength I mutation");
            }
            if ((ordinaryNeutral || mode == Mode.TOUCH || landscape || summoned || magehunter || catacombs)
                    && player.getHealth() < trace.health) {
                var source = player.getLastDamageSource();
                if (source == null || source.getDirectEntity() != mob) {
                    h.fail("Expected direct contact from " + id + " at tick " + tick + ", got " + source
                            + " via " + (source == null ? null : source.getDirectEntity()) + " at " + player.position());
                }
            }
            if (stand && player.getHealth() < trace.health) {
                boolean close = mob.distanceToSqr(player) < 9;
                h.assertTrue(close == trace.hits.isEmpty(), "Stand must land its first hit inside three blocks"
                        + " and its second outside, measured " + mob.distanceTo(player));
            }
            trace.sample(player, tick);
            if (provoke && tick == 2) {
                if (retaliate) h.assertTrue(mob.getTarget() != player && trace.hits.isEmpty(),
                        "Expected retaliation only after provocation: " + id);
                // HurtByTargetGoal watches for a changed timestamp. Tick zero is its initial value.
                boolean hurt = mob.hurtServer(level, level.damageSources().playerAttack(player), 1);
                // A free Starbuncle rejects the attack itself. Check the refusal and keep observing.
                h.assertTrue(hurt != id.equals("jugcraft:starbuncle"), "Unexpected response to provocation: " + id);
            }
            if (passive) {
                if (!mob.isAlive() || mob.getTarget() == player || !trace.hits.isEmpty() || !trace.effects.isEmpty()) {
                    var source = player.getLastDamageSource();
                    h.fail("Peaceful animal " + id + " at tick " + tick + " alive " + mob.isAlive()
                            + " target " + mob.getTarget() + " hits " + trace.hits + " effects " + trace.effects
                            + " via " + source + " from " + (source == null ? null : source.getDirectEntity())
                            + " at " + player.position() + " alongside "
                            + level.getEntitiesOfClass(Mob.class, new AABB(center).inflate(6)));
                }
            }
            if (mobile && mob.distanceToSqr(player) < 16) trace.closed = true;
            if (howlerLeap && ((WildElokosa) mob).action() == WildElokosa.LEAP_HIT) trace.leapContact = true;
            if (stalker && mob.getDeltaMovement().y > 0.45) trace.leaping = true;
            else if (mob.onGround()) trace.leaping = false;
            if (trace.leaping && mob.getBoundingBox().intersects(player.getBoundingBox())) trace.leapContact = true;
            if (kind != null) {
                h.assertTrue(!mob.hasEffect(MobEffects.STRENGTH), "A neighboring howl contaminated the solo test");
                if (ambush && mob.distanceToSqr(player) < 16) trace.stepped = true;
            }
            if (escape && trace.hits.size() == 1 && !mob.isRemoved()) mob.discard();
            if (player.isAlive() && tick < duration && !(mob instanceof Creeper && mob.isRemoved())) {
                // Snapping a passenger to the start would erase the grapple, throw and tomb movement.
                if (fixedContact) {
                    // Keep swimmers in the pool and the hopping cube in reach without setting
                    // their target. Their own retaliation goal must respond to the provocation.
                    mob.snapTo(start);
                    mob.setDeltaMovement(Vec3.ZERO);
                    holdPlayer(player, target);
                } else if (stand) {
                    // Provocation knockback and idle strolling can put the stand out of melee range.
                    // Pin position only. Its own retaliation AI must acquire the player and choose both attacks.
                    mob.snapTo(start);
                    mob.setDeltaMovement(Vec3.ZERO);
                    mob.setOnGround(true);
                    holdPlayer(player, trace.hits.isEmpty() ? target : target.add(4, 0, 0));
                } else {
                    if (trace.grappleTicks == 0) holdPlayer(player, target);
                    // Allow the actual Stalker leap, including collision resolution, between windups.
                    if (!mobile && !trace.leaping && !trace.stepped) holdMob(player, mob, start, naga);
                }
                if (mode == Mode.COUNTER) counter.press(h, (WildUmvuthana) mob, player, tick);
                return;
            }
            if (id.endsWith("rotten_dead_beard") || id.endsWith("rotten_mummy")) {
                h.assertTrue(level.getEntitiesOfClass(RottenCreatures.Undead.class, mob.getBoundingBox().inflate(5),
                        other -> other != mob).isEmpty(), "No crew or scarabs during the solo trial");
            }
            if (id.endsWith("fable_corpse_eater")) {
                var hunger = player.getEffect(MobEffects.HUNGER);
                h.assertTrue(hunger != null && hunger.getAmplifier() == 0, "Repeated bites refresh Hunger I");
            }

            if (id.endsWith("rotten_mummy")) {
                var hunger = player.getEffect(MobEffects.HUNGER);
                h.assertTrue(hunger != null && hunger.getAmplifier() == 2, "Mummy must apply Hunger III");
            }
            if (id.endsWith("jimtafacts_archevoker")) {
                h.assertTrue(level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(10),
                        other -> other.getType() == EntityTypes.VEX).isEmpty(), "Stop before the Vex summon");
            }
            if (hunter) h.assertTrue(level.getEntitiesOfClass(RottenStorage.HunterWolf.class,
                    mob.getBoundingBox().inflate(4)).isEmpty(), "A second wolf would invalidate the solo test");
            if (mode == Mode.MERGED) checkOriginalMelee(h, mob, 10);
            if (magehunter) checkOriginalMelee(h, mob, 11, 14); // Sharpness V adds 3.
            if (id.endsWith("immortal")) checkOriginalMelee(h, mob, 10);
            if (kind == Werewolf.Kind.SHADOW) checkOriginalMelee(h, mob, 11);
            if (!mob.isRemoved()) mob.discard();
            for (var grave : GraveStore.get(level.getServer()).owned(player.getUUID())) {
                DeathGraveGameTests.clear(h, grave);
            }
            if (passive) {
                Jugcraft.LOGGER.info("Overworld passive control {} — no retaliation or effects in {} ticks", id, tick);
                finish.accept(player);
                return;
            }
            if (mode == Mode.COUNTER) {
                h.assertTrue(counter.rounds >= 5, "Full diamond survives the first four five-block counters");
                trace.check(h, id + " counter", range, escape, tick, player.isAlive());
            } else {
                String opponent = kind == null ? id : id + " " + kind;
                if (mode == Mode.PATROL) opponent += " patrol";
                if (mode == Mode.THUNDER) opponent += " thunder";
                if (mode == Mode.MERGED) opponent += " merged";
                trace.check(h, opponent, range, escape, tick, player.isAlive());
            }
            if (mode == Mode.TOUCH) {
                h.assertTrue(player.isAlive() && trace.hits.size() >= 8 && trace.peak <= 0.5F && trace.effects.isEmpty(),
                        "Repeated jellyfish collisions should deliver only small stings: " + trace.hits);
                for (int i = 1; i < trace.hits.size(); i++) {
                    h.assertTrue(trace.hits.get(i).tick - trace.hits.get(i - 1).tick >= 10, "Stings bypassed their cooldown");
                }
            }
            if (retaliate && !id.startsWith("jugcraft:cavern_")) {
                trace.checkRetaliation(h, id, tick, player.isAlive());
                if (ordinaryNeutral) {
                    h.assertTrue(player.isAlive() && trace.hits.getLast().tick >= 120 && trace.peak <= 3
                            && trace.hits.stream().allMatch(hit -> hit.loss <= 1.2F) && trace.effects.isEmpty(),
                            "Expected sustained ordinary bites through the full trial: " + id + " " + trace.hits);
                }
                if (id.endsWith("beast_skunk")) h.assertTrue(trace.effects.contains("minecraft:nausea"),
                        "The provoked Skunk should spray the player");
            }
            if (spider) {
                Jugcraft.LOGGER.info("Ice Spider {} — {} grapple ticks, {} tomb ticks, released {}",
                        mode, trace.grappleTicks, trace.tombTicks, trace.released);
                if (mode == Mode.PATROL) {
                    h.assertTrue(trace.hits.getFirst().tick >= 65, "Patrol must emerge and recover before attacking");
                } else if (mobile) {
                    h.assertTrue(trace.hits.getFirst().tick >= 30, "The spider must wind up its pounce");
                    h.assertTrue(trace.grappleTicks >= 40 && trace.chilled && trace.released,
                            "A real grab must freeze and release the player");
                }
            }
            if (howlerLeap) h.assertTrue(trace.leapContact, "The Howler never reached its leaping strike");
            if (phantom) {
                h.assertTrue(trace.hits.getFirst().tick >= 65, "The Phantom Shadow should circle before diving");
                for (int i = 1; i < trace.hits.size(); i++) {
                    h.assertTrue(trace.hits.get(i).tick - trace.hits.get(i - 1).tick >= 30, "Dive cooldown skipped");
                }
            }
            if (cannon != null) {
                trace.checkCannon(h, 6 - cannon.getItem(0).getCount(), 6 - cannon.getItem(1).getCount());
            }
            if (kind == Werewolf.Kind.SNOW) {
                h.assertTrue(trace.chilled && trace.effects.contains("minecraft:slowness"), "Frostbite is active");
            }
            if (kind == Werewolf.Kind.SHADOW) {
                h.assertTrue(trace.effects.contains("minecraft:darkness"), "The howl darkens the arena");
                h.assertTrue(trace.hits.size() >= 5 && trace.hits.get(4).tick - trace.hits.getFirst().tick >= 80,
                        "A lone Shadow must allow four seconds after the first bite before a fifth can land");
                h.assertTrue(trace.peak <= 5, "Shadow bites must not stack within one second after an ambush");
                if (ambush) h.assertTrue(trace.stepped && trace.hits.getFirst().tick >= Werewolf.SHADOW_STEP_TICKS,
                        "The first bite must follow a real shadow step");
            }
            finish.accept(player);
        };
    }

    /** Sample a storm for one synchronous mob tick. Never advance the world's weather, send a
     *  weather command, or leave other encounters in a storm. The public setters also overwrite
     *  previous-frame values and the thunder getter hides its underlying value during clear weather. */
    private static void thunderStep(GameTestHelper h, Mob mob, ServerPlayer player, boolean ready) {
        var level = h.getLevel();
        h.assertTrue(level.canSeeSky(mob.blockPosition()) && level.canSeeSky(player.blockPosition()),
                "Both combatants must be exposed");
        h.assertTrue(mob.getTarget() == player && mob.distanceToSqr(player) > 16 && mob.hasLineOfSight(player),
                "Isolate the ranged strike outside melee reach");
        float before = player.getHealth();
        int wear = player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue();
        float health = mob.getHealth();
        try {
            var rain = Level.class.getDeclaredField("rainLevel");
            var thunder = Level.class.getDeclaredField("thunderLevel");
            rain.setAccessible(true);
            thunder.setAccessible(true);
            float oldRain = rain.getFloat(level), oldThunder = thunder.getFloat(level);
            try {
                rain.setFloat(level, 1);
                thunder.setFloat(level, 1);
                h.assertTrue(level.isThundering(), "Expected thunder for this Immortal only");
                // Keep the mob unwounded between probes so ambient weather cannot start another cast.
                mob.setHealth(mob.getMaxHealth() * 0.35F);
                mob.tick();
            } finally {
                thunder.setFloat(level, oldThunder);
                rain.setFloat(level, oldRain);
                mob.setHealth(health);
            }
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Unable to isolate the weather sample", error);
        }
        var bolts = level.getEntitiesOfClass(LightningBolt.class, player.getBoundingBox().inflate(1));
        if (!ready) {
            h.assertTrue(bolts.isEmpty() && player.getHealth() == before, "No repeat bolt during recovery");
            return;
        }
        h.assertTrue(bolts.size() == 1 && player.hasEffect(RottenCreatures.CHANNELLED)
                && player.getLastHurtByMob() == mob, "A targeted Immortal bolt applies Channelled");
        h.assertTrue(player.getHealth() < before && player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() > wear,
                "The real strike must hit and wear the diamond armor");
    }

    /** Five weak frontal attacks trigger the Raptor's actual counter, including its seven-tick windup. */
    private static final class Counter {
        private int next;
        private int rounds;

        void press(GameTestHelper h, WildUmvuthana raptor, LivingEntity attacker, int tick) {
            if (tick < next || (raptor.action() != WildUmvuthana.IDLE && raptor.action() != WildUmvuthana.BLOCK)) return;
            var sources = h.getLevel().damageSources();
            var source = attacker instanceof ServerPlayer p ? sources.playerAttack(p) : sources.mobAttack(attacker);
            h.assertTrue(!raptor.hurtServer(h.getLevel(), source, 1), "Raptor blocks frontal pressure");
            if (raptor.action() == WildUmvuthana.COUNTER) rounds++;
            next = tick + 6;
        }
    }

    private static void checkOriginalMelee(GameTestHelper h, Mob mob, int expected) {
        checkOriginalMelee(h, mob, expected, expected);
    }

    private static void checkOriginalMelee(GameTestHelper h, Mob mob, int attribute, int expected) {
        // Check the same attacker immediately after its player encounter, including modifier cleanup.
        h.assertTrue(mob.getAttributeValue(Attributes.ATTACK_DAMAGE) == attribute, "Original contact damage was restored");
        var golem = h.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(8, 2, 7));
        float before = golem.getHealth();
        h.assertTrue(mob.doHurtTarget(h.getLevel(), golem) && before - golem.getHealth() == expected,
                "Expected the original " + expected + " HP against an unarmored non-player");
        golem.discard();
    }

    static void holdPlayer(ServerPlayer player, Vec3 target) {
        player.snapTo(target);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
    }

    private static void holdMob(ServerPlayer player, Mob mob, Vec3 start, boolean flying) {
        if (mob.isRemoved()) return;
        // Preserve downward velocity across server ticks. The Bluff sets its fall speed
        // at the end of one tick and needs a floor collision on the next to land.
        double fall = flying ? 0 : Math.min(0, mob.getDeltaMovement().y);
        mob.snapTo(start);
        mob.setDeltaMovement(0, fall, 0);
        mob.setOnGround(!flying);
        mob.setTarget(player); // Includes a provoked wild Walker. Never call doHurtTarget directly.
    }

    private record Hit(int tick, float loss) {}

    private static final class Trace {
        private final List<Hit> hits = new ArrayList<>();
        private final List<String> wizardHits = new ArrayList<>();
        private final TreeSet<String> effects = new TreeSet<>();
        private float health = 20;
        private float peak;
        private boolean leaping;
        private boolean leapContact;
        private boolean chilled;
        private boolean poisonTwo;
        private int poisonTicks, poisonApplications;
        private boolean burning;
        private int grappleTicks;
        private int tombTicks;
        private boolean released;
        private boolean stepped;
        private final boolean mobile;
        private boolean closed;

        Trace(boolean mobile) {
            this.mobile = mobile;
        }

        void sample(ServerPlayer player, int tick) {
            chilled |= player.getTicksFrozen() > 0;
            burning |= player.isOnFire();
            if (player.getVehicle() instanceof JimtaEncounterCreatures.IceSpider spider && spider.restraining()) {
                grappleTicks++;
            } else if (player.getVehicle() instanceof JimtaSpiderTomb tomb && tomb.restraining()) {
                tombTicks++;
            } else if (grappleTicks > 0 && !player.isPassenger() && player.isAlive()) {
                released = true;
            }
            var poison = player.getEffect(MobEffects.POISON);
            poisonTwo |= poison != null && poison.getAmplifier() == 1;
            if (poison != null && poison.getDuration() > poisonTicks) poisonApplications++;
            poisonTicks = poison == null ? 0 : poison.getDuration();
            for (var effect : player.getActiveEffects()) effects.add(effect.getEffect().getRegisteredName());
            if (player.getHealth() < health) {
                // Record the spell that actually landed, even when its projectile was discarded on impact.
                var damage = player.getLastDamageSource();
                if (damage != null && damage.getDirectEntity() instanceof JimtaWizardBolt bolt) {
                    wizardHits.add(bolt.school());
                } else if (damage != null && damage.getDirectEntity() instanceof JimtaWizard) {
                    wizardHits.add("melee");
                }
                hits.add(new Hit(tick, health - player.getHealth()));
                float burst = 0;
                for (var hit : hits) if (tick - hit.tick < 20) burst += hit.loss;
                peak = Math.max(peak, burst);
            }
            health = player.getHealth();
        }

        void checkCannon(GameTestHelper h, int powder, int shots) {
            h.assertTrue(hits.size() >= 4 && peak <= 6.1F, "Full diamond must survive three crew shots");
            for (int i = 1; i < hits.size(); i++) {
                h.assertTrue(hits.get(i).tick - hits.get(i - 1).tick >= 80, "Crew skipped cannon cooldown");
            }
            h.assertTrue(shots >= hits.size() && powder == shots, "One charge and one ball per shot");
        }

        void checkRetaliation(GameTestHelper h, String id, int tick, boolean alive) {
            int elapsed = tick - hits.getFirst().tick;
            if (id.endsWith("weald_walker")) {
                h.assertTrue(hits.size() >= 5 && peak <= 9 && (alive || elapsed >= 60),
                        "Wild Walker cast overlapped too much contact damage: " + id);
                h.assertTrue(!burning && !chilled && !effects.contains("minecraft:wither")
                        && !effects.contains("jugcraft:nouveau_snared"), "Wild Walker used a bonded spell: " + id);
            } else if (id.endsWith("_mojo")) {
                h.assertTrue(effects.contains("jugcraft:fable_root") && hits.size() >= 5 && peak <= 3
                        && (alive || elapsed >= 100), "Expected repeated root attacks with time to escape: " + id);
            } else if (id.endsWith("snake") || id.endsWith("scorpion") || id.endsWith("jellyfish")
                    || id.endsWith("tarantula_hawk")) {
                h.assertTrue(poisonApplications >= 2 && !poisonTwo && peak <= 4 && (alive || elapsed >= 100),
                        "Multiple stings should refresh Poison I without rapid defeat: " + id);
            } else {
                h.assertTrue(hits.size() >= 5 && peak <= 8 && (alive || elapsed >= 80),
                        "Retaliation left too little time to escape: " + id + " " + hits);
            }
        }

        void check(GameTestHelper h, String id, double range, boolean escape, int tick, boolean alive) {
            String label = id + " at " + range + " blocks" + (escape ? " (one contact)" : mobile
                    ? " (approach)" : id.endsWith("jimtafacts_cursed_armor_stand") ? " (then retreat by four blocks)"
                    : id.endsWith("supps_plunderer") ? " (crew cannon)" : "");
            Jugcraft.LOGGER.info("Overworld Hard diamond {} — {} at tick {}, {} HP left, peak 20t {} HP, effects {}, damage {}",
                    label, alive ? "survived" : "defeated", tick, health, peak, effects, hits);
            if (mobile) h.assertTrue(closed, "Attacker did not approach within four blocks: " + label);
            h.assertTrue(!hits.isEmpty(), "No damage recorded for " + label);
            if (id.equals("minecraft:creeper")) {
                h.assertTrue(hits.size() == 1 && hits.getFirst().tick >= 29, "Expected one blast after the fuse");
                if (!alive) Jugcraft.LOGGER.warn("One uncharged blast defeated a diamond player: {}", label);
                return;
            }
            h.assertTrue(hits.size() >= 2, "Missing follow-up damage or instant defeat for " + label);
            if (id.endsWith("beast_skreecher") && range > 3) {
                // First windup after 80 ticks, then another 100-139 ticks plus a second 20-tick windup.
                h.assertTrue(alive && hits.size() == 2 && hits.getFirst().tick >= 80
                        && hits.get(1).tick - hits.getFirst().tick >= 100 && peak <= 3,
                        "Two isolated charged strikes outside normal melee reach: " + hits);
            } else if (id.endsWith("beast_skreecher") || id.endsWith("fable_corpse_eater")) {
                h.assertTrue(alive && hits.size() >= 4 && hits.getLast().tick >= 120 && peak <= 3,
                        "Survive repeated bites and any overlap with a charged strike: " + label);
            }

            if (id.endsWith(" counter")) {
                h.assertTrue(hits.size() >= 5 && peak <= 5, "Raptor counter still too strong in full diamond");
            }
            if (id.contains("nouveau_wilden_")) {
                if (range == 1.2 || mobile) {
                    h.assertTrue(hits.getFirst().loss <= 4.5F && peak <= 9,
                            "Wild melee or an overlapping attack is too strong: " + label);
                    if (id.endsWith("guardian")) {
                        // Require the real spine and a clear second on each side, even if AI tick
                        // ordering would otherwise hide a melee hit inside the player's damage immunity.
                        int impact = hits.stream().filter(hit -> hit.loss == 6).mapToInt(Hit::tick).findFirst().orElse(-1);
                        h.assertTrue(impact >= 80, "Guardian should still fire a full spine");
                        for (var hit : hits) h.assertTrue(hit.tick == impact || Math.abs(hit.tick - impact) >= 20,
                                "Guardian melee overlaps the spine at " + impact + ": " + hits);
                    }
                    if (id.endsWith("hunter")) h.assertTrue(alive, "Survive the solo Hunter before its wolf summon");
                    if (range == 1.2 && !id.endsWith("hunter")) {
                        h.assertTrue(hits.size() >= 5, "Wilden contact defeated the player in fewer than five hits");
                    }
                } else {
                    h.assertTrue(hits.getFirst().loss == 6, "Wilden spines retain their original 6 HP on Hard");
                }
            }
            h.assertTrue(hits.get(0).loss + hits.get(1).loss < 20, "Two hits defeated the player: " + label);
            if (id.endsWith("immortal thunder")) {
                h.assertTrue(alive && hits.size() == 2 && hits.get(1).tick - hits.getFirst().tick >= 800,
                        "Expected two separated storm strikes with no melee or lingering damage");
                h.assertTrue(!burning && peak <= 2.1F, "Lightning must respect diamond armor and not ignite the target");
            }
            if (id.endsWith("immortal")) {
                h.assertTrue(effects.contains("jugcraft:rotten_channelled"), "Missing Immortal contact effect");
                h.assertTrue(hits.size() >= 5 && hits.get(4).tick - hits.getFirst().tick >= 80,
                        "Full diamond must withstand four contacts and have time to escape before the fifth");
            }
            if (!mobile && range == 4 && id.endsWith("wilden_stalker")) {
                h.assertTrue(leapContact, "Stalker needs physical contact to test overlap with its spine");
                h.assertTrue(hits.getFirst().tick >= 80, "Stalker bypassed the leap warning");
            }
            if (id.startsWith("jugcraft:cavern_")) {
                h.assertTrue(hits.size() >= 5 && peak <= 8 && (alive || tick - hits.getFirst().tick >= 80),
                        "Rapid cavern defeat after first contact: " + label + " " + hits);
                if (id.endsWith("ferrouslime merged")) {
                    h.assertTrue(hits.getFirst().loss >= 4 && peak <= 5,
                            "A fully merged slime should keep its stronger hit without overlapping attacks");
                    for (int i = 1; i < hits.size(); i++) {
                        h.assertTrue(hits.get(i).tick - hits.get(i - 1).tick >= 20, "Merged attack skipped recovery");
                    }
                }
                if (id.endsWith("nucleeper") || id.endsWith("brainiac") || id.endsWith("gammaroach")) {
                    h.assertTrue(effects.contains("minecraft:poison"), "Missing toxic cave attack: " + label);
                }
                if (id.endsWith("underzealot") || id.endsWith("deep_one_mage") || id.endsWith("gum_worm")
                        || id.endsWith("caramel_cube")) {
                    h.assertTrue(effects.contains("minecraft:slowness"), "Missing slowing attack: " + label);
                }
            }
            if (id.startsWith("jugcraft:landscape_")) {
                // Measure from first contact so a long approach cannot hide a fast kill.
                h.assertTrue(hits.size() >= 10 && hits.getLast().tick - hits.getFirst().tick >= 160 && peak <= 3,
                        "Expected sustained cave melee with time to escape: " + label);
            }
            if (id.endsWith("space_kook") || id.endsWith("captain_cutler") || id.endsWith("rotten_dead_beard")) {
                h.assertTrue(hits.size() >= 4 && peak <= 6 && (alive || tick - hits.getFirst().tick >= 80),
                        "Expected repeated melee with time to escape: " + label);
                if (id.endsWith("rotten_dead_beard")) h.assertTrue(alive, "Survive until the crew windup");
            }
            if (id.endsWith("jimtafacts_magehunter_vindicator") || id.endsWith("jimtafacts_catacombs_zombie")) {
                h.assertTrue(hits.size() >= 5 && peak <= 5 && (alive || tick - hits.getFirst().tick >= 80),
                        "A single dungeon guard defeats a diamond player too quickly: " + label + " " + hits);
            }
            if (id.endsWith("rotten_scarab") || id.endsWith("rotten_zombie_lackey") || id.endsWith("rotten_skeleton_lackey")) {
                h.assertTrue(hits.size() >= 6 && hits.getLast().tick - hits.getFirst().tick >= 100 && peak <= 4,
                        "A lone summoned creature should allow time to escape: " + label);
            }
            if (id.endsWith("rotten_burned")) {
                h.assertTrue(burning && peak <= 5 && (alive || tick - hits.getFirst().tick >= 80),
                        "Test overlapping fire and melee after lava conversion");
                if (escape) h.assertTrue(alive && hits.getLast().tick - hits.getFirst().tick >= 35,
                        "One strike must leave time to survive the full burn");
            }
            if (id.endsWith("rotten_mummy")) {
                h.assertTrue(alive && hits.size() >= 4 && peak <= 3, "Survive repeated bites before the scarabs");
            }
            if (id.endsWith("beast_froststalker")) {
                h.assertTrue(effects.contains("minecraft:slowness") && hits.getLast().tick >= 120 && peak <= 3,
                        "Observe slowing bites through the windup and recovery");
            }
            if (id.endsWith("jimtafacts_archevoker")) {
                h.assertTrue(alive && hits.size() == 2 && wizardHits.equals(List.of("evocation", "evocation")),
                        "Expect two evocation bolts before the Vex: " + wizardHits);
            }
            if (id.endsWith("jimtafacts_cursed_armor_stand")) {
                h.assertTrue(alive && hits.size() == 2 && wizardHits.equals(List.of("melee", "evocation")),
                        "Expect a strike followed by a bolt after retreat: " + wizardHits);
            }
            if (id.endsWith("jimtafacts_priest")) {
                h.assertTrue(hits.size() >= 6 && wizardHits.size() == hits.size() && wizardHits.stream().allMatch("holy"::equals),
                        "Expect repeated holy bolts following provocation: " + wizardHits);
            }
            if (id.endsWith("jimtafacts_archevoker") || id.endsWith("jimtafacts_cursed_armor_stand")
                    || id.endsWith("jimtafacts_priest")) {
                h.assertTrue(hits.getFirst().tick >= 50 && peak <= 3, "Allow the full cast warning: " + label);
                for (int i = 1; i < hits.size(); i++) {
                    h.assertTrue(hits.get(i).tick - hits.get(i - 1).tick >= 60, "Cast recovery bypassed: " + label);
                }
            }
            if (id.endsWith("jimtafacts_apothecarist")) {
                h.assertTrue(poisonApplications >= 2 && !poisonTwo,
                        "Observe the Mangrove Hut mage refreshing Poison I with a second bolt");
            }
            if (id.endsWith("jimtafacts_pyromancer")) {
                h.assertTrue(burning, "An actual tower fire bolt should ignite the player");
            }
            if (id.endsWith("jimtafacts_cryomancer")) {
                h.assertTrue(chilled && effects.contains("minecraft:slowness"), "Ice bolts should chill and slow");
            }
            if (id.endsWith("jimtafacts_necromancer")) {
                h.assertTrue(effects.contains("minecraft:wither") && hits.getLast().tick >= 125,
                        "Observe the wither effect and a second blood bolt before any summon");
            }
            if (id.endsWith("fable_frogman") || id.endsWith("fable_peacock_spider")) {
                h.assertTrue(poisonTwo, "Missing level-three Poison II for " + label);
                if (escape) h.assertTrue(alive && hits.getLast().tick - hits.getFirst().tick >= 55,
                        "Survive a single hit and observe the late poison ticks");
            }
            if (id.endsWith("centipede_head") || id.endsWith("wilds_naga") || id.endsWith("fable_jinx")
                    || id.endsWith("beast_komodo_dragon")
                    || (!mobile && id.endsWith("umvuthana_raptor"))) {
                h.assertTrue(effects.contains("minecraft:poison"), "Missing poison: " + label);
            }
            if (id.endsWith("beast_tusklin") || id.endsWith("beast_skelewag")
                    || id.endsWith("fable_peacock_spider") || id.endsWith("jimtafacts_apothecarist")) {
                h.assertTrue(peak <= 8 && (alive || tick >= 80), "Overlapping hits or early defeat: " + label);
            }
            if (id.endsWith("rotten_glacial_hunter") || id.endsWith("rotten_hunter_wolf")) {
                h.assertTrue(alive || (hits.size() >= 4 && tick >= 80), "Too little time to escape: " + label);
                if (id.endsWith("glacial_hunter"))
                    h.assertTrue(effects.contains("minecraft:slowness"), "Missing the spear's slowing effect");
            }
            if (id.endsWith("rotten_frostbitten")) {
                h.assertTrue(effects.contains("jugcraft:rotten_freeze"), "Frostbitten slows escape");
            }
            if (id.endsWith("fable_hound")) {
                h.assertTrue(effects.contains("jugcraft:fable_root"), "Hound applies root");
            }
            if (id.endsWith("fable_scarecrow")) {
                h.assertTrue(effects.contains("jugcraft:fable_convulsion"), "Scarecrow induces a stumble");
            }
            if (id.endsWith("swampy")) {
                h.assertTrue(effects.contains("minecraft:poison") && effects.contains("minecraft:weakness"),
                        "Missing Swampy effects");
                if (escape) h.assertTrue(alive && hits.getLast().tick - hits.getFirst().tick >= 100,
                        "Observe poison through its late ticks after the first contact");
            }
            if (id.endsWith("bluff") || id.endsWith("weald_walker")) {
                // A Walker can cast just before the next melee swing comes due. The two
                // clocks can put distinct hits 19 ticks apart, still in one rolling second.
                h.assertTrue(hits.stream().allMatch(hit -> hit.loss <= 5), "Oversized single hit: " + label);
                int minimumGap = id.endsWith("bluff") || range == 6 ? 20 : 10;
                for (int i = 1; i < hits.size(); i++) {
                    h.assertTrue(hits.get(i).tick - hits.get(i - 1).tick >= minimumGap,
                            "Overlapping attacks bypassed recovery: " + label);
                }
            }
            if (range == 6) h.assertTrue(hits.getFirst().tick >= 50, "Ranged attack bypassed its warning: " + label);
        }
    }
}
