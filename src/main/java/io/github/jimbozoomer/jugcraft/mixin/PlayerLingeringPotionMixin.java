package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.weapons.PlayerCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ThrownLingeringPotion.class)
abstract class PlayerLingeringPotionMixin {
    // If the player left while the bottle was in flight, vanilla cannot set the cloud's living owner.
    @ModifyArg(method = "onHitAsPotion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), index = 0)
    private Entity jugcraft$keepThrower(Entity cloud) {
        PlayerCombat.rememberLauncher(cloud, (ThrownLingeringPotion)(Object)this);
        return cloud;
    }
}
