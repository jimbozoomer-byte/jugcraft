package io.github.jimbozoomer.jugcraft.krampus;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

/** Reusable expedition gifts. A solo explorer always receives the benefit too. */
final class CourtGifts extends Item {
    enum Favor {
        DANCE("glass_slippers",45), WATCH("regent_watch",75), LIGHT("kindly_wick",60), FEAST("bottomless_hamper",90);
        final String id;
        final int cooldown;
        Favor(String id,int cooldown) { this.id=id; this.cooldown=cooldown; }
    }
    private final Favor favor;
    CourtGifts(Properties p,Favor favor) {
        super(p.stacksTo(1).rarity(Rarity.EPIC));
        this.favor=favor;
    }

    @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel world) {
            player.getCooldowns().addCooldown(stack,20*favor.cooldown);
            for (var friend:world.getEntitiesOfClass(ServerPlayer.class,player.getBoundingBox().inflate(8),
                    p->p.isAlive() && !p.isSpectator() && p.distanceToSqr(player)<=64)) {
                switch(favor) {
                    case DANCE -> {
                        friend.addEffect(new MobEffectInstance(MobEffects.SPEED,400,1));
                        friend.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST,400,1));
                        friend.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,520,0));
                    }
                    case WATCH -> {
                        friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,240,1));
                        friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,400,1));
                    }
                    case LIGHT -> {
                        friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION,160,1));
                        friend.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,900,0));
                    }
                    case FEAST -> {
                        friend.getFoodData().eat(16,1f);
                        friend.addEffect(new MobEffectInstance(MobEffects.HASTE,1200,1));
                    }
                }
                world.sendParticles(ParticleTypes.END_ROD,friend.getX(),friend.getY()+1,friend.getZ(),18,.4,.6,.4,.025);
            }
            world.playSound(null,player.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1.6f,.85f);
        }
        return InteractionResult.SUCCESS;
    }

    static final class Crown extends Item {
        Crown(Properties p) {
            super(p.stacksTo(1).fireResistant().rarity(Rarity.EPIC).component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.HEAD).setDamageOnHurt(false).build()));
        }
        @Override public void inventoryTick(ItemStack stack,ServerLevel world,Entity holder,EquipmentSlot slot) {
            if (slot!=EquipmentSlot.HEAD || !(holder instanceof Player p) || p.tickCount%40!=0) return;
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,300,0,true,false,true));
            p.addEffect(new MobEffectInstance(MobEffects.HASTE,80,1,true,false,true));
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,80,0,true,false,true));
        }
    }
}
