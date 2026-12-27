package io.github.jimbozoomer.jugcraft.prospecting;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.config.JugcraftConfig;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** First builds can check a neighbourhood before the first circuit. Only the
 * presence of a trace and the size of the sample leave the server. */
public final class OsmiumCheck {
    private OsmiumCheck() {}
    public static final int INTERVAL = 100;
    public static final int WRONG_WORLD = -1;
    public static final int UNAVAILABLE = -2;

    public record Request(int sequence) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Jugcraft.id("check_osmium"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Request::sequence, Request::new);
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Report(int sequence, int coverage, boolean trace) implements CustomPacketPayload {
        public static final Type<Report> TYPE = new Type<>(Jugcraft.id("osmium_report"));
        static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Report::sequence, ByteBufCodecs.VAR_INT, Report::coverage,
                ByteBufCodecs.BOOL, Report::trace, Report::new);
        @Override public Type<Report> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Report.TYPE, Report.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (packet, context) -> {
            var player = context.player();
            if (!RateGate.allow(player, "check_osmium", INTERVAL)) return;
            ServerPlayNetworking.send(player, sample(player, packet.sequence()));
        });
    }

    public static Report sample(ServerPlayer player, int sequence) {
        var level = player.level();
        if (level.dimension() != Level.OVERWORLD) return new Report(sequence, WRONG_WORLD, false);
        if (!player.isAlive() || player.isSpectator() || !JugcraftConfig.isFeatureEnabled("machines"))
            return new Report(sequence, UNAVAILABLE, false);
        var origin = player.chunkPosition();
        int coverage = 0;
        boolean trace = false;
        for (int cx = origin.x() - 1; cx <= origin.x() + 1; cx++) {
            for (int cz = origin.z() - 1; cz <= origin.z() + 1; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null || !LandRegistry.mayBuild(player, level, new BlockPos(cx << 4, 12, cz << 4))) continue;
                coverage++;
                // Two sections around the middle deposit. No direction, quantity or vein depth.
                for (int y = -16; !trace && y <= 0; y += 16) {
                    if (y >= level.getMinY() && y <= level.getMaxY())
                        trace = containsSample(chunk.getSection(level.getSectionIndex(y)));
                }
            }
        }
        return new Report(sequence, coverage, trace);
    }

    private static boolean containsSample(LevelChunkSection section) {
        var tag = OreSurvey.OSMIUM.tag();
        // Empty town sections cost a palette check. Stale palette entries never count as ore.
        if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(tag))) return false;
        for (int x = 0; x < 16; x += 2) {
            for (int z = 0; z < 16; z += 2) {
                for (int y = 0; y < 16; y++) {
                    if (section.getBlockState(x, y, z).is(tag)) return true;
                }
            }
        }
        return false;
    }
}
