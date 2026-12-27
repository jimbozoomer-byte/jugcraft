package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.menagerie.OwnerCannonball;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerPlunderer;
import io.github.jimbozoomer.jugcraft.menagerie.OwnerSupplementaries;
import io.github.jimbozoomer.jugcraft.menagerie.PirateCrew;
import io.github.jimbozoomer.jugcraft.menagerie.PirateShipTesting;
import io.github.jimbozoomer.jugcraft.menagerie.PirateShips;
import io.github.jimbozoomer.jugcraft.menagerie.PirateWaters;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Changes of crew status and range between a pirate's muzzle and the impact. */
public final class PirateGunneryGameTests {
    private static ServerPlayer survivor(GameTestHelper h, Vec3 at) {
        var player = TestPlayers.survivor(h);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.snapTo(at);
        player.getFoodData().setFoodLevel(16);
        player.doTick();
        player.damageCooldownTime = 0;
        h.assertTrue(player.connection.hasClientLoaded() && player.getHealth() == 20, "A loaded survival player");
        return player;
    }

    @GameTest(structure = "jugcraft-test:arms_arena", maxTicks = 40, padding = 32)
    public void abandonedBroadsideCannotHitAStrangerEvenAfterReload(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 3; x <= 15; x++) h.setBlock(new BlockPos(x, 1, 6), Blocks.STONE);
        var ship = TestVessels.STUB.create(level, EntitySpawnReason.TRIGGERED);
        var at = h.absoluteVec(new Vec3(3.5, 1, 8.5));
        ship.snapTo(at.x, at.y, at.z, 0, 0);
        h.assertTrue(PirateCrew.provision(level, ship, new int[]{3}) == 1, "One port aft gunner");
        level.addFreshEntityWithPassengers(ship);
        var gunner = (OwnerPlunderer) ship.getFirstPassenger();
        var stranger = survivor(h, at.add(11, 1, -2));
        h.assertTrue(stranger.getArmorValue() == 0 && !gunner.canAttack(stranger), "The stranger is protected");
        // A bystander in the flight path. Fire from the station without selecting the bystander as an AI target.
        var muzzle = at.add(3.2, 1.9, -2);
        var velocity = new Vec3(1.8, 0.08, 0);
        var shot = PirateShipTesting.fire(level, gunner, muzzle, velocity);
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        shot.saveWithoutId(out);
        var saved = out.buildResult();
        var restored = (OwnerCannonball) shot.getType().create(level, EntitySpawnReason.LOAD);
        ship.sunk = true;
        h.startSequence().thenExecuteAfter(4, () -> {
            h.assertTrue(gunner.shipLink() == null && gunner.canAttack(stranger), "The former gunner now fights independently");
            gunner.setNoAi(true);
            h.assertTrue(shot.isRemoved() && stranger.getHealth() == 20, "An abandoned shot stops before impact");
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            h.assertTrue(level.addFreshEntity(restored) && restored.getOwner() == gunner, "Reload with the same former gunner");
        }).thenExecuteAfter(4, () -> {
            h.assertTrue(restored.isRemoved() && stranger.getHealth() == 20, "The saved shot remembers its firing ship");
            // Same path and shooter, now firing a new independent shot. This also verifies a clear line of fire.
            PirateShipTesting.fire(level, gunner, muzzle, velocity);
        }).thenExecuteAfter(9, () -> {
            var cause = stranger.getLastDamageSource();
            h.assertTrue(stranger.getHealth() < 20 && cause != null && cause.getEntity() == gunner
                    && cause.getDirectEntity() instanceof OwnerCannonball, "Independent cannon fire still reaches the stranger");
            gunner.discard();
            ship.discard();
        }).thenSucceed();
    }

    @GameTest(structure = "jugcraft-test:drone_tower", environment = "jugcraft-test:diamond_hard",
            skyAccess = true, padding = 40, maxTicks = 130)
    public void sailingShipReloadsBetweenBroadsidesAgainstDiamond(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(level.getDifficulty() == Difficulty.HARD, "Moving broadside requires Hard");
        // One straight lane with a real helm and two opposing aft guns. The player stands on the port bank.
        for (int x = 12; x <= 28; x++) for (int z = 2; z <= 41; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
        var start = h.absoluteVec(new Vec3(20, 4 + PirateWaters.WATERLINE, 14));
        var ship = PirateShips.SHIP.create(level, EntitySpawnReason.EVENT);
        ship.snapTo(start.x, start.y, start.z, 0, 0);
        ship.launch(start, false);
        PirateShipTesting.waypoint(ship, start.add(0, 0, 18));
        h.assertTrue(PirateCrew.provision(level, ship, PirateCrew.crew(3)) == 3, "The captain and two aft gunners");
        ship.setCrewed(true);
        level.addFreshEntityWithPassengers(ship);
        var crew = ship.getPassengers().stream().map(OwnerPlunderer.class::cast).toList();
        var port = crew.stream().filter(c -> c.shipStation() == 3).findFirst().orElseThrow();
        var starboard = crew.stream().filter(c -> c.shipStation() == 5).findFirst().orElseThrow();
        h.setBlock(new BlockPos(32, 5, 16), Blocks.STONE);
        var bank = h.absoluteVec(new Vec3(32.5, 6, 16.5));
        var player = survivor(h, bank);
        player.setItemSlot(EquipmentSlot.HEAD, Items.DIAMOND_HELMET.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS.getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, Items.DIAMOND_BOOTS.getDefaultInstance());
        player.doTick();
        h.assertTrue(player.getArmorValue() == 20, "Full unenchanted diamond");
        port.setTarget(player);
        starboard.setTarget(player);
        var ball = OwnerSupplementaries.ITEMS.get("cannonball");
        long began = level.getGameTime();
        h.onEachTick(new Runnable() {
            long firedAt;
            double firedFrom;
            int spent, hits;
            float health = 20;

            @Override public void run() {
                long tick = level.getGameTime() - began;
                if (tick <= 0) return;
                player.doTick();
                player.snapTo(bank);
                player.setDeltaMovement(Vec3.ZERO);
                h.assertTrue(player.isAlive() && port.getVehicle() == ship && starboard.getVehicle() == ship,
                        "Both gunners stay aboard and the survivor stays alive");
                h.assertTrue(starboard.getInventory().countItem(ball) == 8
                        && starboard.getInventory().countItem(Items.GUNPOWDER) == 8, "The far gun cannot shoot across its own deck");
                // A moving muzzle changes travel time. Measure cooldown at launch, separately from damage on impact.
                int shots = 8 - port.getInventory().countItem(ball);
                h.assertTrue(shots == 8 - port.getInventory().countItem(Items.GUNPOWDER), "One powder per ball");
                if (shots != spent) {
                    h.assertTrue(shots == spent + 1 && shots <= 2, "One round spent per broadside");
                    if (spent > 0) {
                        h.assertTrue(tick - firedAt >= 80 && ship.getZ() - firedFrom > 5 && ship.speed() > 0,
                                "A full reload while advancing between shots");
                    }
                    firedAt = tick;
                    firedFrom = ship.getZ();
                    spent = shots;
                }
                if (player.getHealth() < health) {
                    var cause = player.getLastDamageSource();
                    h.assertTrue(cause != null && cause.getEntity() == port && cause.getDirectEntity() instanceof OwnerCannonball
                            && health - player.getHealth() <= 6.1F, "Only a bounded port cannon hit can hurt the survivor");
                    health = player.getHealth();
                    hits++;
                }
                if (tick >= 110) {
                    h.assertTrue(spent == 2 && hits == 2, "Expected two broadsides, spent " + spent + ", hit " + hits);
                    crew.forEach(Entity::discard);
                    ship.discard();
                    h.succeed();
                }
            }
        });
    }
}
