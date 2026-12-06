package io.github.jimbozoomer.jugcraft.snowmobile;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Read-only snapshot in route-major order. No client packet can submit a time. */
public final class LanternHillBoard {
    private static final int CELLS = 6;
    private static final int NAME_LIMIT = 32;
    public record Record(String holder, int ticks) {
        public String time() { return LanternHillRaces.formatTime(ticks); }
    }

    public record View(List<Record> cells) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Jugcraft.id("lantern_hill_board"));
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC = StreamCodec.ofMember(View::write, View::read);

        public View {
            if (cells.size() != CELLS) throw new IllegalArgumentException("Six Lantern Hill records required");
            cells = List.copyOf(cells);
        }
        private void write(RegistryFriendlyByteBuf b) {
            for (var c : cells) {
                b.writeUtf(c.holder(), NAME_LIMIT);
                b.writeVarInt(c.ticks());
            }
        }
        private static View read(RegistryFriendlyByteBuf b) {
            var cells = new ArrayList<Record>(CELLS);
            for (int i=0; i<CELLS; i++) cells.add(new Record(b.readUtf(NAME_LIMIT),b.readVarInt()));
            return new View(cells);
        }
        public Record cell(int row, int column) { return cells.get(column*3 + row); }
        @Override public Type<View> type() { return TYPE; }
    }

    private LanternHillBoard() {}
    static void register() { PayloadTypeRegistry.clientboundPlay().register(View.TYPE, View.CODEC); }

    public static void open(ServerPlayer p, List<String> holders, List<Integer> ticks) {
        if (holders.size()!=CELLS || ticks.size()!=CELLS) throw new IllegalArgumentException("Six Lantern Hill records required");
        var cells = new ArrayList<Record>(CELLS);
        for (int i=0;i<CELLS;i++) {
            String name = holders.get(i);
            cells.add(new Record(name.substring(0,Math.min(name.length(),NAME_LIMIT)), Math.max(0,ticks.get(i))));
        }
        ServerPlayNetworking.send(p, new View(cells));
    }
}

