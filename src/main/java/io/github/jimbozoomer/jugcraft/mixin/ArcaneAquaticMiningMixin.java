package io.github.jimbozoomer.jugcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.jimbozoomer.jugcraft.arcane.ArcaneModifiers;
import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class ArcaneAquaticMiningMixin {
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float jugcraft$aquatic(float original) {
        var player = (Player)(Object)this;
        if (player.onGround()) return original;
        // Both effects undo the same airborne divisor, even underwater.
        boolean gyro = MekaEquipment.Upgrade.GYRO.count(player.getItemBySlot(EquipmentSlot.LEGS)) > 0;
        boolean aquatic = player.isEyeInFluid(FluidTags.WATER)
                && ArcaneModifiers.has(player.getItemBySlot(EquipmentSlot.HEAD), "aquatic");
        return gyro || aquatic ? original * 5 : original;
    }
}
