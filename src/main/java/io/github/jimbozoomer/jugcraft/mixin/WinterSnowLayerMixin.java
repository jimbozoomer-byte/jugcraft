package io.github.jimbozoomer.jugcraft.mixin;

import io.github.jimbozoomer.jugcraft.season.SeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SnowLayerBlock.class)
public abstract class WinterSnowLayerMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void jugcraft$keepSnowByLamps(BlockState state, ServerLevel level, BlockPos pos, RandomSource random,
			CallbackInfo callback) {
		if (level.dimension() == Level.OVERWORLD && SeasonState.serverGlobalWinter() && SeasonState.serverSnowing()) {
			callback.cancel();
		}
	}
}
