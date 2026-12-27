package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.weapons.PlayerCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, priority = 1100)
abstract class PlayerCombatMixin {
    @Inject(method = "canHarmPlayer", at = @At("HEAD"), cancellable = true)
    private void jugcraft$noFriendlyFire(Player other, CallbackInfoReturnable<Boolean> result) {
        if ((Object)this != other) result.setReturnValue(false);
    }

    // Direct calls from items and special attacks can skip the ordinary attack callback.
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void jugcraft$noPlayerAttacks(Entity target, CallbackInfo ci) {
        if (target instanceof Player) ci.cancel();
    }

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void jugcraft$blockPlayerDamage(ServerLevel level, DamageSource source, CallbackInfoReturnable<Boolean> result) {
        if (PlayerCombat.blocked((Player)(Object)this, source)) result.setReturnValue(true);
    }
}
