package io.github.jimbozoomer.jugcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jimbozoomer.jugcraft.season.SeasonState;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.SeasonalSnow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerPrecipitationMixin {
	@WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean jugcraft$freezeInColdBiomes(Biome biome, LevelReader world, BlockPos pos, Operation<Boolean> original) {
		if (!original.call(biome, world, pos)) return false;
		ServerLevel level = (ServerLevel)(Object)this;
		if (level.dimension() != Level.OVERWORLD || !SeasonState.serverGlobalWinter()) return true;
		// Neither our weather override nor altitude makes a warm biome a frozen one.
		int sea = level.getSeaLevel();
		return biome.getPrecipitationAt(new BlockPos(pos.getX(), sea, pos.getZ()), sea) == Biome.Precipitation.SNOW;
	}

	@WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean jugcraft$winterCover(Biome biome, LevelReader world, BlockPos pos, Operation<Boolean> original) {
		boolean natural = original.call(biome, world, pos);
		ServerLevel level = (ServerLevel)(Object)this;
		if (level.dimension() != Level.OVERWORLD || !SeasonState.serverSnowing()) return natural;
		// A lamp going out must never bury temporary cover under permanent snow.
		if (natural && !level.getBlockState(pos.below()).is(SeasonalSnow.BLOCK)) return true;
		SeasonalSnow.snowAt(level, pos, JugcraftSeasons.settings().snowDepth());
		return false;
	}

	@WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
	private Biome.Precipitation jugcraft$winterWeather(Biome biome, BlockPos pos, int seaLevel, Operation<Biome.Precipitation> original) {
		return SeasonState.precipitation((ServerLevel)(Object)this, biome, original.call(biome, pos, seaLevel));
	}
}
