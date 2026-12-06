package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.season.SeasonalBiome;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Biome classifications cached when tags load. Weather classification also needs the current dimension. */
@Mixin(Biome.class)
public abstract class BiomeSeasonMixin implements SeasonalBiome {
	@Unique
	private volatile boolean jugcraft$seasons;
	@Unique
	private volatile boolean jugcraft$winterSnow;

	@Override
	public boolean jugcraft$hasSeasons() {
		return jugcraft$seasons;
	}

	@Override
	public boolean jugcraft$hasWinterSnow() {
		return jugcraft$winterSnow;
	}

	@Override
	public void jugcraft$setSeasonFlags(boolean seasons, boolean winterSnow) {
		jugcraft$seasons = seasons;
		jugcraft$winterSnow = winterSnow;
	}

}
