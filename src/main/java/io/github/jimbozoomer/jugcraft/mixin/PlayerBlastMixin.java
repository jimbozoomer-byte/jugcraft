package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.weapons.PlayerCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class PlayerBlastMixin {
    // Channeling assigns the thrower to the bolt. Later lightning damage carries no attacker.
    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void jugcraft$ignoreChanneledLightning(ServerLevel level, LightningBolt bolt, CallbackInfo ci) {
        if ((Object)this instanceof Player victim && PlayerCombat.fromOtherPlayer(victim, bolt.getCause())) ci.cancel();
    }

    // Explosions can launch a player even when hurtServer refuses the damage.
    @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
    private void jugcraft$ignorePlayerBlast(Explosion blast, CallbackInfoReturnable<Boolean> result) {
        if (!((Object)this instanceof Player victim)) return;
        // A broken End Crystal carries its attacker on the damage source, separate from the blast entity.
        if (PlayerCombat.fromOtherPlayer(victim, blast.getIndirectSourceEntity())
                || PlayerCombat.fromOtherPlayer(victim, blast.getDirectSourceEntity())
                || blast instanceof ServerExplosion server && PlayerCombat.blocked(victim, server.getDamageSource())) {
            result.setReturnValue(true);
        }
    }
}
