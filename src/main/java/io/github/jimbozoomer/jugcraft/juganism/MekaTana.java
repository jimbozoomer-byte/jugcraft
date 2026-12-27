package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment.Upgrade;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

final class MekaTana extends MekaWeapons.Device {
    MekaTana(Properties props) {
        super(props.attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 7,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build()));
    }

    @Override boolean accepts(Upgrade unit) {
        return super.accepts(unit) || unit == Upgrade.TELEPORT || unit == Upgrade.SWEEPING;
    }

    @Override String controls(ItemStack stack) {
        return Upgrade.TELEPORT.count(stack) > 0 ? "Sneak and use to jump to a clear ledge." : "An unpowered blade deals 8 damage.";
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return MekaToolActions.teleport(player, hand);
    }

    @Override public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        var stack = source.getWeaponItem();
        if (!(source.getEntity() instanceof Player player) || stack == null || !stack.is(this)
                || target instanceof Player || !MekaWeapons.ready(player, stack)) return 0;
        // The player attack clock has already reset. Use its scaled base damage to scale the powered part too.
        return Math.clamp(damage / 8F, 0F, 1F) * (MekaWeapons.damage(stack) - 8);
    }

    @Override public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(attacker instanceof ServerPlayer player) || !MekaWeapons.ready(player, stack)) return;
        MekaWeapons.spend(player, stack);
        if (Upgrade.SWEEPING.count(stack) == 0 || !player.onGround() || player.isSprinting()
                || player.getCooldowns().isOnCooldown(stack)) return;
        player.getCooldowns().addCooldown(stack, 12);
        var level = player.level();
        var box = target.getBoundingBox().inflate(1.4, .35, 1.4);
        for (var other : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != target && e instanceof Enemy)) {
            if (player.distanceToSqr(other) > 16 || !player.hasLineOfSight(other)
                    || !MekaWeapons.allowed(player, other)) continue;
            other.hurtServer(level, player.damageSources().playerAttack(player), MekaWeapons.damage(stack) * .5F);
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(.5), target.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1F, 1F);
    }
}
