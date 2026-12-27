package io.github.jimbozoomer.jugcraft.juganism;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.Saved;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Names belong to the player. Drives keep their original owner, serial and channel keys. */
public final class QioFrequencies {
    public static final int SIZE = 16, LIMIT = 16;
    private static final AttachmentType<List<String>> LABELS = AttachmentRegistry.<List<String>>builder()
            .persistent(Saved.versioned("qio_labels", Codec.string(0, LIMIT).listOf(0, SIZE)))
            .syncWith(ByteBufCodecs.stringUtf8(LIMIT).apply(ByteBufCodecs.list(SIZE)), AttachmentSyncPredicate.targetOnly())
            .copyOnDeath().buildAndRegister(Jugcraft.id("qio_labels"));

    public record Rename(int menuId, int frequency, String label) implements CustomPacketPayload {
        static final Type<Rename> TYPE = new Type<>(Jugcraft.id("qio_label"));
        static final StreamCodec<RegistryFriendlyByteBuf, Rename> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Rename::menuId, ByteBufCodecs.VAR_INT, Rename::frequency,
                ByteBufCodecs.stringUtf8(LIMIT), Rename::label, Rename::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Rename.TYPE, Rename.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Rename.TYPE, (packet, context) -> {
            if (RateGate.allow(context.player(), "qio_label", 3)) rename(context.player(), packet);
        });
    }

    public static String label(Player player, int index) {
        var labels = player.getAttachedOrElse(LABELS, List.of());
        return index >= 0 && index < labels.size() ? labels.get(index) : "";
    }

    public static boolean allowed(String label) {
        return label.length() <= LIMIT && label.codePoints().allMatch(cp ->
                Character.isLetterOrDigit(cp) || " -_+&./'()".indexOf(cp) >= 0);
    }

    static boolean rename(ServerPlayer player, Rename request) {
        if (!(player.containerMenu instanceof QioMenu menu) || menu.containerId != request.menuId
                || !menu.stillValid(player) || request.frequency < 0 || request.frequency >= SIZE
                || !menu.isTunedTo(request.frequency) || !allowed(request.label)) return false;
        var labels = new ArrayList<>(player.getAttachedOrElse(LABELS, List.of()));
        while (labels.size() <= request.frequency) labels.add("");
        labels.set(request.frequency, request.label.strip());
        while (!labels.isEmpty() && labels.getLast().isEmpty()) labels.removeLast();
        if (labels.isEmpty()) player.removeAttached(LABELS);
        else player.setAttached(LABELS, List.copyOf(labels));
        return true;
    }
}
