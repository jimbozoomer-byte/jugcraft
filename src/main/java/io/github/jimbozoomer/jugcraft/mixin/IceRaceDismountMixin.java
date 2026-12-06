package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.snowmobile.RaceCourses;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dismount and immediate remount can both happen between the server's two position samples. */
@Mixin(Entity.class)
abstract class IceRaceDismountMixin {
    @Inject(method="removeVehicle",at=@At("RETURN"))
    private void jugcraft$endRide(CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayer p && !p.isPassenger()) RaceCourses.stop(p);
    }
}
