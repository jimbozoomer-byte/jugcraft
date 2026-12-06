package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.GiftFleeceLayer;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.state.PigRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PigRenderer.class)
public abstract class PigFleeceMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/pig/Pig;Lnet/minecraft/client/renderer/entity/state/PigRenderState;F)V",at=@At("TAIL"))
    private void jugcraft$fleece(Pig animal,PigRenderState state,float partial,CallbackInfo ci) {
        state.setData(GiftFleeceLayer.GROWN,Lineage.visibleCoat(animal)?Boolean.TRUE:null);
    }
}
