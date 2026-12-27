package io.github.jimbozoomer.jugcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.jimbozoomer.jugcraft.juganism.DrainZone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Do not change ordinary flow, source placement or the world's renewal game rules. */
@Mixin(FlowingFluid.class)
abstract class DigitalPumpFluidMixin {
    @ModifyExpressionValue(method = "getNewLiquid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FlowingFluid;canConvertToSource(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean jugcraft$drainZone(boolean renews, ServerLevel level, BlockPos pos, BlockState state) {
        return renews && !DrainZone.draining(level, pos, ((FlowingFluid)(Object)this).getSource());
    }
}
