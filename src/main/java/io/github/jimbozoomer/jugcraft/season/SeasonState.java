package io.github.jimbozoomer.jugcraft.season;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** The server's weather calendar and the copy synchronized to the client in {@link SeasonPayload}. */
public final class SeasonState {
	private static volatile boolean serverSnowing;
	private static volatile boolean clientSnowing;
	private static volatile boolean serverGlobalWinter;
	private static volatile boolean clientGlobalWinter;

	private SeasonState() {
	}

	/** Classify precipitation only after the caller's normal weather, roof and loaded-column checks. */
	public static Biome.Precipitation precipitation(Level level, Biome biome, Biome.Precipitation vanilla) {
		if (level.dimension() != Level.OVERWORLD) return vanilla;
		boolean global = level.isClientSide() ? clientGlobalWinter : serverGlobalWinter;
		boolean regional = level.isClientSide() ? clientSnowing : serverSnowing;
		if (global || regional && vanilla == Biome.Precipitation.RAIN && SeasonalBiome.of(biome).jugcraft$hasWinterSnow()) {
			return Biome.Precipitation.SNOW;
		}
		return vanilla;
	}

	/** The server's own, for server code (snow laying and melting, the command, what players are sent). */
	public static boolean serverSnowing() {
		return serverSnowing;
	}

	public static boolean serverGlobalWinter() {
		return serverGlobalWinter;
	}

	static void setServerWeather(boolean snowing, boolean globalWinter) {
		serverSnowing = snowing;
		serverGlobalWinter = globalWinter;
	}

	/** What the server last told this client (false when not connected). */
	public static void setClientWeather(boolean snowing, boolean globalWinter) {
		clientSnowing = snowing;
		clientGlobalWinter = globalWinter;
	}

	/** Called on the server's thread as it starts. */
	static void serverStarted() {
		setServerWeather(false, false);
	}

	static void serverStopped() {
		setServerWeather(false, false);
	}
}
