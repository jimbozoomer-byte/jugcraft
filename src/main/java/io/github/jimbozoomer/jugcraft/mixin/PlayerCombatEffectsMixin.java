package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.weapons.PlayerCombat;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class PlayerCombatEffectsMixin {
    @Unique
    private boolean jugcraft$hostile(MobEffectInstance effect, @Nullable Entity source) {
        return (Object)this instanceof Player victim && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && PlayerCombat.fromOtherPlayer(victim, source);
    }

    // Splash and lingering potions can apply poison without ever attempting a hit.
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void jugcraft$noHostileEffects(MobEffectInstance effect, @Nullable Entity source, CallbackInfoReturnable<Boolean> result) {
        if (jugcraft$hostile(effect, source)) result.setReturnValue(false);
    }

    @Inject(method = "forceAddEffect", at = @At("HEAD"), cancellable = true)
    private void jugcraft$noForcedEffects(MobEffectInstance effect, @Nullable Entity source, CallbackInfo ci) {
        if (jugcraft$hostile(effect, source)) ci.cancel();
    }
}
