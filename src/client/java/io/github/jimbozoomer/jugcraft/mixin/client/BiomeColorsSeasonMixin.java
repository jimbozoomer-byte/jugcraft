package io.github.jimbozoomer.jugcraft.mixin.client;

import io.github.jimbozoomer.jugcraft.client.SeasonColors;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wrap the shared biome samples before either vanilla or Sodium caches and blends them for a chunk. */
@Mixin(BiomeColors.class)
public abstract class BiomeColorsSeasonMixin {
	@Shadow @Final @Mutable public static ColorResolver GRASS_COLOR_RESOLVER;
	@Shadow @Final @Mutable public static ColorResolver FOLIAGE_COLOR_RESOLVER;

	@Inject(method = "<clinit>", at = @At("RETURN"))
	private static void jugcraft$seasonalResolvers(CallbackInfo callback) {
		ColorResolver grass = GRASS_COLOR_RESOLVER;
		ColorResolver foliage = FOLIAGE_COLOR_RESOLVER;
		GRASS_COLOR_RESOLVER = (biome, x, z) -> SeasonColors.adjust(false, biome, x, z, grass.getColor(biome, x, z));
		FOLIAGE_COLOR_RESOLVER = (biome, x, z) -> SeasonColors.adjust(true, biome, x, z, foliage.getColor(biome, x, z));
	}
}
