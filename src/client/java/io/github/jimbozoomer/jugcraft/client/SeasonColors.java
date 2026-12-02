package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import io.github.jimbozoomer.jugcraft.season.SeasonPalette;
import io.github.jimbozoomer.jugcraft.season.SeasonPayload;
import io.github.jimbozoomer.jugcraft.season.SeasonState;
import io.github.jimbozoomer.jugcraft.season.SeasonalBiome;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.biome.Biome;

/**
 * Seasonal grass and foliage colours on the client. The server sends the season day (the client's own clock is never
 * used); the client shifts grass and foliage tints in biomes tagged {@code #jugcraft:has_seasons} by
 * {@link SeasonPalette}. Both the vanilla renderer and Sodium's chunk meshes sample the shared biome color resolvers.
 */
public final class SeasonColors {
	private static volatile int day;

	private SeasonColors() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SeasonPayload.TYPE, (payload, context) -> {
			SeasonState.setClientWeather(payload.snowing(), payload.globalWinter());
            io.github.jimbozoomer.jugcraft.agriculture.HarvestFestival.setClientCostumes(payload.harvestCostumes());
			setDay(payload.day());
		});
		// Leaving a server returns to vanilla colours and rain, so a server without Jugcraft shows no seasons.
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			day = 0;
			SeasonState.setClientWeather(false, false);
            io.github.jimbozoomer.jugcraft.agriculture.HarvestFestival.setClientCostumes(false);
		});
		// New biome tags (the biome flags were just updated, see SeasonalBiome) can change which biomes have seasons.
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
			if (client && day != 0) {
				Minecraft.getInstance().execute(SeasonColors::redraw);
			}
		});
	}

	/** The season day the server last sent (0: off or not told). */
	public static int day() {
		return day;
	}

	private static void setDay(int newDay) {
		int checked = newDay < 0 || newDay > SeasonCalendar.DAYS ? 0 : newDay;
		if (checked != day) {
			day = checked;
			redraw();
		}
	}

	/** Drops the cached tints and rebuilds the chunk meshes, so a new season shows at once. */
	private static void redraw() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null) {
			minecraft.level.clearTintCaches();
			minecraft.levelExtractor.allChanged();
		}
	}

	/** The grass or foliage tint a biome gives at (x, z), shifted for the season if the biome has seasons. */
	public static int adjust(boolean foliage, Biome biome, double x, double z, int vanilla) {
		int today = day;
		if (today == 0) {
			return vanilla;
		}
		return SeasonalBiome.of(biome).jugcraft$hasSeasons() ? SeasonPalette.colour(today, vanilla, foliage, x, z) : vanilla;
	}
}
