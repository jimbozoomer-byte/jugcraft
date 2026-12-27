package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.weapons.PlayerCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class PlayerProjectileMixin {
    // Deflecting an existing shot changes the owner without firing another entity-load event.
    @Inject(method = "deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;"
            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityReference;"
            + "ZLnet/minecraft/world/phys/Vec3;)Z", at = @At("RETURN"))
    private void jugcraft$rememberDeflection(CallbackInfoReturnable<Boolean> result) {
        Projectile shot = (Projectile)(Object)this;
        if (result.getReturnValueZ() && !shot.level().isClientSide()) PlayerCombat.rememberLauncher(shot, shot);
    }

    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void jugcraft$noPlayerImpacts(Entity target, CallbackInfoReturnable<Boolean> result) {
        // Keep splash healing available. Harmful potion effects are filtered on the recipient.
        if (target instanceof Player victim && !((Object)this instanceof AbstractThrownPotion)
                && PlayerCombat.fromOtherPlayer(victim, (Projectile)(Object)this)) result.setReturnValue(false);
    }
}
