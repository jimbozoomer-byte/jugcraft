package io.github.jimbozoomer.jugcraft.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jimbozoomer.jugcraft.season.SeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The client's precipitation query gets the same seasonal decision as the server's outdoor weather. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSeasonMixin {
	@WrapOperation(method = "getPrecipitationAt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
	private Biome.Precipitation jugcraft$winterWeather(Biome biome, BlockPos pos, int seaLevel, Operation<Biome.Precipitation> original) {
		return SeasonState.precipitation((ClientLevel)(Object)this, biome, original.call(biome, pos, seaLevel));
	}

}
