package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.NutcrackerLayer;
import io.github.jimbozoomer.jugcraft.season.TownUniforms;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class ParadeVillagerStateMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void jugcraft$parade(LivingEntity entity, LivingEntityRenderState state, float partial, CallbackInfo ci) {
        if (state instanceof VillagerRenderState villager) {
            villager.setData(NutcrackerLayer.DRESSED, TownUniforms.dressed(entity) ? Boolean.TRUE : null);
        }
    }
}
