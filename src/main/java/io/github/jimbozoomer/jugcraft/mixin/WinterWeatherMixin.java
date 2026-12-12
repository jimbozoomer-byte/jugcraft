package io.github.jimbozoomer.jugcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Only replace a natural roll. Existing timers, explicit commands, sleep and paused weather stay vanilla. */
@Mixin(ServerLevel.class)
public abstract class WinterWeatherMixin {
	@Unique private static final IntProvider JUGCRAFT_RAIN_DELAY = UniformInt.of(9_000, 21_000);
	@Unique private static final IntProvider JUGCRAFT_RAIN_DURATION = UniformInt.of(36_000, 60_000);
	@Unique private static final IntProvider JUGCRAFT_THUNDER_DELAY = UniformInt.of(42_000, 96_000);
	@Unique private static final IntProvider JUGCRAFT_THUNDER_DURATION = UniformInt.of(12_000, 24_000);

	@Unique
	private boolean jugcraft$winterWeather() {
		return ((ServerLevel) (Object) this).dimension().equals(Level.OVERWORLD)
				&& JugcraftSeasons.settings().winterStormsOn(JugcraftSeasons.date());
	}

	@ModifyExpressionValue(method = "advanceWeatherCycle", at = @At(value = "FIELD",
			target = "Lnet/minecraft/server/level/ServerLevel;RAIN_DELAY:Lnet/minecraft/util/valueproviders/IntProvider;"))
	private IntProvider jugcraft$rainDelay(IntProvider normal) {
		return jugcraft$winterWeather() ? JUGCRAFT_RAIN_DELAY : normal;
	}

	@ModifyExpressionValue(method = "advanceWeatherCycle", at = @At(value = "FIELD",
			target = "Lnet/minecraft/server/level/ServerLevel;RAIN_DURATION:Lnet/minecraft/util/valueproviders/IntProvider;"))
	private IntProvider jugcraft$rainDuration(IntProvider normal) {
		return jugcraft$winterWeather() ? JUGCRAFT_RAIN_DURATION : normal;
	}

	@ModifyExpressionValue(method = "advanceWeatherCycle", at = @At(value = "FIELD",
			target = "Lnet/minecraft/server/level/ServerLevel;THUNDER_DELAY:Lnet/minecraft/util/valueproviders/IntProvider;"))
	private IntProvider jugcraft$thunderDelay(IntProvider normal) {
		return jugcraft$winterWeather() ? JUGCRAFT_THUNDER_DELAY : normal;
	}

	@ModifyExpressionValue(method = "advanceWeatherCycle", at = @At(value = "FIELD",
			target = "Lnet/minecraft/server/level/ServerLevel;THUNDER_DURATION:Lnet/minecraft/util/valueproviders/IntProvider;"))
	private IntProvider jugcraft$thunderDuration(IntProvider normal) {
		return jugcraft$winterWeather() ? JUGCRAFT_THUNDER_DURATION : normal;
	}
}
