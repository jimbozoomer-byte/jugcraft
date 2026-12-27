package io.github.jimbozoomer.jugcraft.mixin;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MaceItem.class)
abstract class PlayerMaceMixin {
    // The shockwave pushes nearby entities without hitting them through the usual damage path.
    @Inject(method = "knockbackPredicate", at = @At("RETURN"), cancellable = true)
    private static void jugcraft$spareBystanders(Entity attacker, Entity target,
                                                  CallbackInfoReturnable<Predicate<LivingEntity>> result) {
        if (attacker instanceof Player) result.setReturnValue(result.getReturnValue().and(e -> !(e instanceof Player)));
    }
}
