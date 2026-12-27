package io.github.jimbozoomer.jugcraft.season;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Winter cover uses ordinary storm samples in ticking chunks, without player scans or extra chunk loads. */
public final class SeasonalSnow {
	public static final String ID = "seasonal_snow";
	public static Block BLOCK;

	private SeasonalSnow() {
	}

	static void register() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(ID));
		BLOCK = Registry.register(BuiltInRegistries.BLOCK, key,
				new SeasonalSnowBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW).setId(key)));
	}

	/** One exposed column per sample. Leave natural snow and occupied surfaces intact. */
	public static boolean snowAt(ServerLevel level, BlockPos pos, int depth) {
		if (level.isOutsideBuildHeight(pos) || !SeasonState.serverSnowing() || level.dimension() != Level.OVERWORLD || !level.hasChunkAt(pos) || depth <= 0) {
			return false;
		}
		// A motion-blocking snow layer can move the heightmap to the block above it. Thicken the existing
		// layer there, even at the eight-layer limit, so another snow block cannot stack on top of it.
		if (level.getBlockState(pos.below()).is(BLOCK)) pos = pos.below();
		BlockState state = level.getBlockState(pos);
		int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
		if (pos.getY() + (state.is(BLOCK) ? 1 : 0) < surface) return false;
		Holder<Biome> biome = level.getBiome(pos);
		if (!SeasonState.serverGlobalWinter() && !SeasonalBiome.of(biome.value()).jugcraft$hasWinterSnow()) {
			return false;
		}
		if (state.is(BLOCK)) {
			int layers = state.getValue(SnowLayerBlock.LAYERS);
			if (layers >= Math.min(depth, SeasonCalendar.MAX_SNOW_DEPTH)) {
				return false;
			}
			BlockState thicker = state.setValue(SnowLayerBlock.LAYERS, layers + 1);
			return level.setBlockAndUpdate(pos, Block.pushEntitiesUp(state, thicker, level, pos));
		}
		BlockState snow = BLOCK.defaultBlockState();
		if (!state.isAir() || level.getBlockState(pos.below()).is(Blocks.SNOW) || !snow.canSurvive(level, pos)) {
			return false;
		}
		return level.setBlockAndUpdate(pos, snow);
	}
}
