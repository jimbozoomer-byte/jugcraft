package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.ConcordanceClientOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep the full server and seed key. The login identity is available even
 * during level construction, before a local player exists. Leave old saves
 * alone because their discovery data can already belong to several people. */
@Pseudo
@Mixin(targets = "dev.diorama.WorldKey", remap = false)
public abstract class DioramaWorldKeyMixin {
    @Inject(method = "current(Lnet/minecraft/client/multiplayer/ClientLevel;)Ljava/lang/String;",
            at = @At("RETURN"), cancellable = true)
    private static void jugcraft$account(ClientLevel level, CallbackInfoReturnable<String> result) {
        String key = result.getReturnValue();
        if (key == null || !ConcordanceClientOptions.separateMaps()) return;
        if (key.startsWith("server-") || key.startsWith("realms-")) {
            result.setReturnValue(key + "-player-" + Minecraft.getInstance().getUser().getProfileId());
        }
    }
}
