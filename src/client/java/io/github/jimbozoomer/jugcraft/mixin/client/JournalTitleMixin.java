package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.guide.JournalHonours;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class JournalTitleMixin {
    // Respect vanilla visibility, teams and nicknames. Never create a tag for a hidden player.
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void jugcraft$journalTitle(Avatar player,AvatarRenderState state,float partial,CallbackInfo ci) {
        if(state.nameTag==null)return;
        String title=JournalHonours.title(JournalHonours.worn(player));
        if(!title.isEmpty())state.nameTag=Component.empty()
                .append(Component.literal(title+" · ").withStyle(ChatFormatting.GOLD))
                .append(state.nameTag);
    }
}