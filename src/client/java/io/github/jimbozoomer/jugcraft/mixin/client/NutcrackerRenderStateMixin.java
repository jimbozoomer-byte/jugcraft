package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.agriculture.NutcrackerGolems;
import io.github.jimbozoomer.jugcraft.client.NutcrackerLayer;
import io.github.jimbozoomer.jugcraft.season.TownUniforms;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.world.entity.animal.golem.IronGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Capture the exact wearer's equipment during extraction, including when two golems stand together. */
@Mixin(IronGolemRenderer.class)
public abstract class NutcrackerRenderStateMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/golem/IronGolem;Lnet/minecraft/client/renderer/entity/state/IronGolemRenderState;F)V",at=@At("TAIL"))
    private void jugcraft$uniform(IronGolem golem, IronGolemRenderState state, float partial, CallbackInfo ci) {
        state.setData(NutcrackerLayer.DRESSED,NutcrackerGolems.dressed(golem) || TownUniforms.dressed(golem) ? Boolean.TRUE : null);
    }
}
