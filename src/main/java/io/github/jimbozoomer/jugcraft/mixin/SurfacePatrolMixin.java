package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.world.SurfaceHostiles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PatrolSpawner.class)
public abstract class SurfacePatrolMixin {
    @Inject(method = "spawnPatrolMember", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"), cancellable = true)
    private void jugcraft$checkPatrolPosition(ServerLevel level, BlockPos pos, RandomSource random, boolean leader,
                                             CallbackInfoReturnable<Boolean> result) {
        if (!SurfaceHostiles.allows(level, pos, EntityTypes.PILLAGER)) result.setReturnValue(false);
    }
}
