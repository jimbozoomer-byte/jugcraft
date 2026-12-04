package io.github.jimbozoomer.jugcraft.concordance.composer;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Only an explicit instrument gesture opens the editor. Ordinary state refreshes must never steal focus. */
public record OpenComposer() implements CustomPacketPayload {
    public static final Type<OpenComposer> TYPE = new Type<>(Jugcraft.id("open_composer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenComposer> CODEC = StreamCodec.unit(new OpenComposer());

    @Override public Type<OpenComposer> type() { return TYPE; }

    public static void show(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, TYPE)) ServerPlayNetworking.send(player, new OpenComposer());
        else Composer.receive(player, new ComposerRequestPayload(0, ComposerRequestPayload.OPEN, 0, ""));
    }
}
