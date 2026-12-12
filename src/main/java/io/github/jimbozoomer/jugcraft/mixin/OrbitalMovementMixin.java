package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.space.Suit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The suit actively holds position in vacuum. Treat that thrust as support only
 * while the server is applying it. No creative flight flag or global rule changes. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class OrbitalMovementMixin {
    @Inject(method="noBlocksAround",at=@At("HEAD"),cancellable=true)
    private void jugcraft$evaSupport(Entity entity,CallbackInfoReturnable<Boolean> result) {
        if (entity instanceof ServerPlayer p && Suit.maneuvering(p)) result.setReturnValue(false);
    }
}
