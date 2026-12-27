package io.github.jimbozoomer.jugcraft.juganism;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** All searches stay local. Only a chosen registry ID and optional selector cross the wire. */
public record MinerEdit(int menu, int kind, String value, String group) implements CustomPacketPayload {
    public static final int RADIUS = 0, LOW = 1, HIGH = 2, FILTER = 3, FILE = 4;
    private static final Type<MinerEdit> TYPE = new Type<>(Jugcraft.id("miner_edit"));
    private static final StreamCodec<RegistryFriendlyByteBuf, MinerEdit> STREAM = new StreamCodec<>() {
        @Override public MinerEdit decode(RegistryFriendlyByteBuf in) {
            return new MinerEdit(in.readVarInt(), in.readUnsignedByte(), in.readUtf(256), in.readUtf(256));
        }
        @Override public void encode(RegistryFriendlyByteBuf out, MinerEdit change) {
            out.writeVarInt(change.menu);
            out.writeByte(change.kind);
            out.writeUtf(change.value, 256);
            out.writeUtf(change.group, 256);
        }
    };

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static boolean selectable(net.minecraft.world.item.BlockItem item) {
        return MinerPlan.selectable(item);
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, STREAM);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (change, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof CompanionMenu menu && menu.containerId == change.menu
                    && RateGate.allow(player, "miner_edit", 1)) menu.submit(player, change);
        });
    }
}
