package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceEffects;
import io.github.jimbozoomer.jugcraft.guns.GunItem;
import io.github.jimbozoomer.jugcraft.guns.GunShots;
import io.github.jimbozoomer.jugcraft.guns.JugcraftGuns;
import io.github.jimbozoomer.jugcraft.weapons.Warhead;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class PlayerCombatGameTests {
    private static ServerPlayer player(GameTestHelper h, int z) {
        var p = TestPlayers.survivor(h);
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        p.snapTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 2, z))));
        p.setYRot(0);
        p.setXRot(0);
        p.setInvulnerableTime(0);
        p.damageCooldownTime = 0;
        return p;
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void ordinaryAndIndirectAttacksWithVanillaPvpEnabled(GameTestHelper h) {
        var level = h.getLevel();
        GunsGameTests.floor(h);
        var rules = level.getGameRules();
        boolean saved = rules.get(GameRules.PVP);
        try {
            rules.set(GameRules.PVP, true, level.getServer());
            var shooter = player(h, 2);
            var target = player(h, 5);
            float hearts = target.getHealth();
            h.assertTrue(level.isPvpAllowed() && !target.canHarmPlayer(shooter) && !shooter.canHarmPlayer(target),
                    "Friendly fire stays off in both directions");
            h.assertTrue(!Authority.mayStrike(shooter, target) && !ConcordanceEffects.mayHarm(shooter, target)
                    && !Authority.mayStrike(level, null, shooter.getUUID(), target), "Offensive spells and proxies");
            shooter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            shooter.attack(target);
            var hit = level.damageSources().playerAttack(shooter);
            h.assertTrue(!target.hurtServer(level, hit, 16) && target.getHealth() == hearts, "Sword and direct damage");
            var gun = new ItemStack(JugcraftGuns.GUNS.get("patchwork_carbine"));
            GunItem.setLoaded(gun, 3);
            shooter.setItemInHand(InteractionHand.MAIN_HAND, gun);
            h.assertTrue(GunShots.fire(shooter) && GunItem.loaded(gun) == 2, "Actual carbine fired");
            h.assertTrue(target.getHealth() == hearts && target.getDeltaMovement().lengthSqr() == 0,
                    "No shot damage or force");
            h.assertTrue(!target.hurtServer(level, level.damageSources().indirectMagic(null, shooter), 12),
                    "Instant damage spell");
            var cloud = new AreaEffectCloud(level, target.getX(), target.getY(), target.getZ());
            cloud.setOwner(shooter);
            h.assertTrue(!target.addEffect(new MobEffectInstance(MobEffects.POISON, 200), cloud), "No poison");
            target.forceAddEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200), shooter);
            h.assertTrue(!target.hasEffect(MobEffects.SLOWNESS), "No hostile forced effects");
            h.assertTrue(target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100), cloud), "Help teammates");
            h.assertTrue(target.getEffect(MobEffects.REGENERATION).getDuration() == 100,
                    "The full regeneration duration remains available for healing");
            h.assertTrue(target.hurtServer(level, level.damageSources().fall(), 2), "Test target really can take damage");
        } finally {
            rules.set(GameRules.PVP, saved, level.getServer());
        }
        h.succeed();
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void explosivesLeaveOtherPlayersInPlace(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var shooter = player(h, 1);
        var target = player(h, 7);
        var center = target.position().add(0, .8, -1);
        var primed = new PrimedTnt(level, center.x, center.y, center.z, shooter);
        var creature = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 6));
        level.explode(primed, center.x, center.y, center.z, 2, Level.ExplosionInteraction.NONE);
        h.assertTrue(creature.getHealth() < creature.getMaxHealth(), "Blast reached the adjacent creature");
        h.assertTrue(target.getHealth() == target.getMaxHealth() && target.getDeltaMovement().lengthSqr() == 0,
                "No player damage or launch");
        for (var kind : Warhead.values()) kind.detonate(level, center, null, shooter);
        h.assertTrue(!target.isOnFire() && target.getActiveEffects().isEmpty()
                && target.getHealth() == target.getMaxHealth(), "No player harm from grenades, gas or flashes");
        h.succeed();
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void maceAndChanneledLightningSpareBystanders(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var attacker = player(h, 3);
        var bystander = player(h, 6);
        var primary = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 5));
        var nearby = h.spawn(EntityTypes.PIG, new BlockPos(5, 2, 5));
        attacker.fallDistance = 6;
        var mace = new ItemStack(Items.MACE);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, mace);
        mace.getItem().hurtEnemy(mace, primary, attacker);
        h.assertTrue(nearby.getDeltaMovement().y > 0, "Nearby creature caught in the shockwave");
        h.assertTrue(bystander.getDeltaMovement().lengthSqr() == 0, "Mace cannot throw a bystander");

        var bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
        bolt.setCause(attacker);
        int fire = bystander.getRemainingFireTicks();
        bystander.thunderHit(level, bolt);
        h.assertTrue(bystander.getHealth() == bystander.getMaxHealth() && bystander.getRemainingFireTicks() == fire,
                "No fire or damage from Channeling");
        bystander.thunderHit(level, new LightningBolt(EntityTypes.LIGHTNING_BOLT, level));
        h.assertTrue(bystander.getHealth() < bystander.getMaxHealth(), "Natural lightning still hurts");
        h.succeed();
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void lingeringEffectsSurviveLogoutSelectively(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var shooter = player(h, 1);
        var target = player(h, 6);
        var stack = new ItemStack(Items.LINGERING_POTION);
        stack.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY
                .withEffectAdded(new MobEffectInstance(MobEffects.POISON, 400))
                .withEffectAdded(new MobEffectInstance(MobEffects.REGENERATION, 400)));
        var bottle = new ThrownLingeringPotion(level, shooter, stack);
        bottle.setPos(target.position());
        h.assertTrue(level.addFreshEntity(bottle), "Throw the potion");
        TestPlayers.leave(shooter);
        h.assertTrue(bottle.getOwner() == null, "Thrower left before impact");
        bottle.onHitAsPotion(level, stack, new EntityHitResult(target));
        bottle.discard();
        h.runAfterDelay(20, () -> {
            h.assertTrue(target.hasEffect(MobEffects.REGENERATION), "Standing in the cloud grants regeneration");
            h.assertTrue(!target.hasEffect(MobEffects.POISON), "No poison from the absent thrower");
            h.succeed();
        });
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void crystalBlastUsesThePlayerWhoBrokeIt(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var shooter = player(h, 1);
        var target = player(h, 6);
        var mob = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5));
        var center = target.position().add(0, .8, -1);
        var crystal = new EndCrystal(level, center.x, center.y, center.z);
        // Match EndCrystal's separate source and damage attribution without destroying the test floor.
        level.explode(crystal, level.damageSources().explosion(crystal, shooter), null, center,
                6, false, Level.ExplosionInteraction.NONE);
        h.assertTrue(mob.getHealth() < mob.getMaxHealth(), "Crystal blast reached the nearby mob");
        h.assertTrue(target.getHealth() == target.getMaxHealth(), "No crystal damage");
        h.assertTrue(target.getDeltaMovement().lengthSqr() == 0, "No crystal launch");
        h.succeed();
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void deflectedShotRemembersTheNewShooter(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var original = player(h, 1);
        var deflector = player(h, 6);
        var arrow = new Arrow(level, original, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        h.assertTrue(level.addFreshEntity(arrow), "Add original shot");
        h.assertTrue(arrow.deflect(ProjectileDeflection.REVERSE, deflector, EntityReference.of(deflector),
                true, Vec3.ZERO) && arrow.getOwner() == deflector, "Arrow changed owner");
        TestPlayers.leave(deflector);
        h.assertTrue(arrow.getOwner() == null, "Deflector disconnected");
        h.assertTrue(!original.hurtServer(level, level.damageSources().arrow(arrow, null), 8),
                "Do not treat a returned shot as self damage after logout");
        arrow.discard();
        h.succeed();
    }

    @GameTest(structure = GunsGameTests.ARENA)
    public void projectileOutlivesItsShooter(GameTestHelper h) {
        GunsGameTests.floor(h);
        var level = h.getLevel();
        var shooter = player(h, 1);
        var target = player(h, 6);
        var arrow = new Arrow(level, shooter, new ItemStack(Items.ARROW), new ItemStack(Items.BOW)) {
            boolean hits(ServerPlayer player) { return canHitEntity(player); }
        };
        h.assertTrue(level.addFreshEntity(arrow) && !arrow.hits(target), "Ignore the other player on the flight path");
        TestPlayers.leave(shooter);
        h.assertTrue(arrow.getOwner() == null && !arrow.hits(target), "Still protected after logout");
        h.assertTrue(!target.hurtServer(level, level.damageSources().arrow(arrow, null), 18),
                "Resolve the owner through the projectile");
        for (var kind : Warhead.values()) kind.detonate(level, target.position().add(0, .8, -1), arrow, null);
        h.assertTrue(!target.isOnFire() && target.getActiveEffects().isEmpty()
                && target.getHealth() == target.getMaxHealth(), "Delayed grenades still remember who threw them");
        arrow.discard();
        h.succeed();
    }
}
