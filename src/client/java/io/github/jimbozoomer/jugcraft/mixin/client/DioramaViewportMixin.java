package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.map.DioramaBridge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.diorama.render.MapViewport", remap = false)
public abstract class DioramaViewportMixin {
    @Shadow @Final private int[] maskPixels;
    @Unique private final DioramaBridge jugcraft$map = new DioramaBridge();
    @Unique private boolean jugcraft$painted;

    @Inject(method = "drawTiles", at = @At("RETURN"))
    private void jugcraft$terrain(GuiGraphicsExtractor graphics, @Coerce Object level, @Coerce Object view,
                                  int overlay, CallbackInfo ci) {
        jugcraft$painted = false;
        jugcraft$map.draw(graphics, level, view);
    }

    // Both branches feed the original mask upload. Supply missing samples once,
    // before the optional smoothing pass, or directly before upload on square fog.
    @Inject(method = "buildMask", at = {
            @At(value = "INVOKE", target = "Ldev/diorama/render/MapViewport;roundOff(I)V"),
            @At(value = "INVOKE", target = "Ldev/diorama/render/FogTextures;write(Lcom/mojang/renderpearl/api/textures/GpuTexture;[II)V")
    }, require = 2)
    private void jugcraft$coverage(@Coerce Object level, @Coerce Object view, double u, double v, double step, CallbackInfo ci) {
        if (!jugcraft$painted) jugcraft$map.paint(maskPixels, u, v, step);
        jugcraft$painted = true;
    }
}
