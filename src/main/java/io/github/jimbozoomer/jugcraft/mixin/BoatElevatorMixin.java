package io.github.jimbozoomer.jugcraft.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A rising bubble column carries a player-driven boat. Time inside it isn't time spent sinking. */
@Mixin(AbstractBoat.class)
abstract class BoatElevatorMixin {
    @Shadow private float outOfControlTicks;

    @Inject(method = "tick", at = @At("HEAD"))
    private void jugcraft$rideUpdraft(CallbackInfo ci) {
        if (outOfControlTicks == 0) return;
        var boat = (AbstractBoat)(Object)this;
        if (!(boat.getControllingPassenger() instanceof Player)) return;
        var column = boat.level().getBlockState(boat.blockPosition());
        if (column.is(Blocks.BUBBLE_COLUMN) && !column.getValue(BubbleColumnBlock.DRAG_DOWN)) {
            outOfControlTicks = 0;
        }
    }
}
