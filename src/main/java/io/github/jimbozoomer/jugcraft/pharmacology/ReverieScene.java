package io.github.jimbozoomer.jugcraft.pharmacology;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** A short, private stage cue. There is no request packet, saved projection or remote world view. */
public record ReverieScene(BlockPos pos,Direction front,int kind,long design) implements CustomPacketPayload {
    public static final int CHOIR=0, SKY=1, WEAVE=2, REPLAY=3, THEATRE=4, TIDE=5;
    public static final Type<ReverieScene> TYPE=new Type<>(Jugcraft.id("reverie_scene"));
    private static final StreamCodec<RegistryFriendlyByteBuf,ReverieScene> CODEC=StreamCodec.composite(
            BlockPos.STREAM_CODEC,ReverieScene::pos,Direction.STREAM_CODEC,ReverieScene::front,
            ByteBufCodecs.VAR_INT,ReverieScene::kind,ByteBufCodecs.VAR_LONG,ReverieScene::design,ReverieScene::new);
    static void register() { PayloadTypeRegistry.clientboundPlay().register(TYPE,CODEC); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    void show(ServerPlayer p) {
        if (ServerPlayNetworking.canSend(p,TYPE)) ServerPlayNetworking.send(p,this);
    }
}
