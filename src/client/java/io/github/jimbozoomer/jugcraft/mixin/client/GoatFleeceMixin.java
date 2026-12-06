package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.GiftFleeceLayer;
import io.github.jimbozoomer.jugcraft.lineage.Lineage;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GoatRenderer.class)
public abstract class GoatFleeceMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/goat/Goat;Lnet/minecraft/client/renderer/entity/state/GoatRenderState;F)V",at=@At("TAIL"))
    private void jugcraft$fleece(Goat animal,GoatRenderState state,float partial,CallbackInfo ci) {
        state.setData(GiftFleeceLayer.GROWN,Lineage.visibleCoat(animal)?Boolean.TRUE:null);
    }
}
