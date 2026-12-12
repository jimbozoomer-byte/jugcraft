package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.map.DioramaBridge;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.diorama.MapSession", remap = false)
public abstract class DioramaSessionMixin {
    @Unique private int jugcraft$warmTicks;

    @Inject(method = "tickSession", at = @At(value = "INVOKE", target = "Ldev/diorama/render/MapLevel;update()V"))
    private void jugcraft$warmStart(Minecraft client, CallbackInfo ci) {
        if (jugcraft$warmTicks < 60 && client.player != null && DioramaBridge.warm(this, client.player))
            jugcraft$warmTicks++;
    }
}
