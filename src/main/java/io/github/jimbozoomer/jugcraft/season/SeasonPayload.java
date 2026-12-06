package io.github.jimbozoomer.jugcraft.season;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: today's season day (see {@link SeasonCalendar}; 0 means off), for the seasonal colours, and
 * whether snow cover is enabled for this season, Harvest costumes, and the Overworld-wide winter weather window.
 */
public record SeasonPayload(int day, boolean snowing, boolean harvestCostumes, boolean globalWinter) implements CustomPacketPayload {
	public SeasonPayload(int day, boolean snowing){this(day,snowing,false,false);}
	public SeasonPayload(int day, boolean snowing, boolean harvestCostumes){this(day,snowing,harvestCostumes,false);}
	public static final Type<SeasonPayload> TYPE = new Type<>(Jugcraft.id("season"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SeasonPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SeasonPayload::day,
			ByteBufCodecs.BOOL, SeasonPayload::snowing,
            ByteBufCodecs.BOOL, SeasonPayload::harvestCostumes,
			ByteBufCodecs.BOOL, SeasonPayload::globalWinter,
			SeasonPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
