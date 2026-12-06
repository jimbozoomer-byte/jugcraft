package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla handles sound feedback and damages the tool exactly once on success. */
@Mixin(ShearsDispenseItemBehavior.class)
public abstract class GiftShearsMixin {
    @Inject(method="tryShearEntity",at=@At("RETURN"),cancellable=true)
    private static void jugcraft$clip(ServerLevel level,BlockPos at,ItemStack tool,CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && Lineage.dispenseShears(level,at,tool)) result.setReturnValue(true);
    }
}
