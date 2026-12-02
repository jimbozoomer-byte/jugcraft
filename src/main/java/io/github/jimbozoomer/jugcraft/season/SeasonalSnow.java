package io.github.jimbozoomer.jugcraft.season;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Opt-in winter snow ({@code seasons.snow=on}). While it snows (winter, and raining), a few random surface spots
 * round each Overworld player get a layer of seasonal snow, up to {@code seasons.snow_depth} layers, on exposed
 * surfaces. Southern regional winters use {@code #jugcraft:has_winter_snow}. Work is bounded: {@link #TRIES} spots per
 * player per tick, only in loaded chunks. In spring the snow melts layer by layer (SeasonalSnowBlock).
 *
 * <p>It never freezes water, never covers farmland, paths or other part blocks (snow needs a full top face), never
 * touches vanilla snow and never places snow where vanilla's own snow already falls.
 */
public final class SeasonalSnow {
	public static final String ID = "seasonal_snow";
	/** Snow attempts per player per tick, within {@link #RADIUS} blocks. */
	public static final int TRIES = 2;
	public static final int RADIUS = 48;

	public static Block BLOCK;

	private SeasonalSnow() {
	}

	static void register() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Jugcraft.id(ID));
		BLOCK = Registry.register(BuiltInRegistries.BLOCK, key,
				new SeasonalSnowBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW).setId(key)));
	}

	/** Lays winter snow around outdoor surfaces near Overworld players during storms (bounded per tick). */
	static void tick(MinecraftServer server, int depth) {
		if (!SeasonState.serverSnowing()) {
			return;
		}
		ServerLevel level = server.overworld();
		if (level.isRaining()) {
			for (ServerPlayer player : level.players()) {
				for (int i = 0; i < TRIES; i++) {
					int x = player.getBlockX() + level.getRandom().nextInt(2 * RADIUS + 1) - RADIUS;
					int z = player.getBlockZ() + level.getRandom().nextInt(2 * RADIUS + 1) - RADIUS;
					BlockPos column = new BlockPos(x, level.getMinY(), z);
					if (level.hasChunkAt(column)) {
						snowAt(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column), depth);
					}
				}
			}
		}
	}

	/**
	 * One step of winter snow at {@code pos} (the open block above the ground): a first layer, or one more layer up
	 * to {@code depth}. False when nothing changed: not snowing, outside the winter weather area, a place where vanilla snows
	 * anyway, too much block light, no full face to lie on, or something else in the way.
	 */
	public static boolean snowAt(ServerLevel level, BlockPos pos, int depth) {
		if (!SeasonState.serverSnowing() || level.dimension() != Level.OVERWORLD || !level.hasChunkAt(pos) || depth <= 0) {
			return false;
		}
		// A motion-blocking snow layer can move the heightmap to the block above it. Thicken the existing
		// layer there, even at the eight-layer limit, so another snow block cannot stack on top of it.
		if (level.getBlockState(pos.below()).is(BLOCK)) pos = pos.below();
		BlockState state = level.getBlockState(pos);
		int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
		if (pos.getY() + (state.is(BLOCK) ? 1 : 0) < surface) return false;
		Holder<Biome> biome = level.getBiome(pos);
		if ((!SeasonState.serverGlobalWinter() && !SeasonalBiome.of(biome.value()).jugcraft$hasWinterSnow())
				|| biome.value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW
				|| level.getBrightness(LightLayer.BLOCK, pos) >= 10) {
			return false;
		}
		if (state.is(BLOCK)) {
			int layers = state.getValue(SnowLayerBlock.LAYERS);
			if (layers >= Math.min(depth, SeasonCalendar.MAX_SNOW_DEPTH)) {
				return false;
			}
			level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
			return true;
		}
		BlockState snow = BLOCK.defaultBlockState();
		if (!state.isAir() || level.getBlockState(pos.below()).is(Blocks.SNOW) || !snow.canSurvive(level, pos)) {
			return false;
		}
		level.setBlockAndUpdate(pos, snow);
		return true;
	}
}
