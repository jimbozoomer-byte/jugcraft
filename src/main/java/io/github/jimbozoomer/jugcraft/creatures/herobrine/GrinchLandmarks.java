package io.github.jimbozoomer.jugcraft.creatures.herobrine;

import io.github.jimbozoomer.jugcraft.building.OwnerBuildingCollection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Seasonal drawings in the same rotated, bottom-up construction format as the ordinary surface ruins. */
final class GrinchLandmarks {
	static final String TREE = "crooked_ribbon_tree";
	static final String CHIMNEY = "stolen_present_chimney";
	static final String TRACKS = "sleigh_stash";
	static final List<String> VARIANTS = List.of(TREE, CHIMNEY, TRACKS);
	static final List<String> FIRST_CLUE = List.of("ONE LAST", "HOUSE TO GO", "", "");
	static final List<List<String>> MESSAGES = List.of(FIRST_CLUE, List.of("TOO LATE!", "I GOT HERE", "FIRST.", ""),
			List.of("CHECK YOUR", "STOCKINGS", "AGAIN.", ""));

	private GrinchLandmarks() {
	}

	static HerobrineMarkPlans.Type smallKind(HerobrineMarkPlans.Type original) {
		return switch (original) {
			case SHRINE, GROVE -> HerobrineMarkPlans.Type.CROOKED_RIBBON_TREE;
			case MOSSY_PYRAMID, SAND_PYRAMID -> HerobrineMarkPlans.Type.STOLEN_PRESENT_CHIMNEY;
			case TUNNEL -> HerobrineMarkPlans.Type.SLEIGH_STASH;
			default -> original;
		};
	}

	static String surfaceVariant(String original) {
		return switch (original) {
			case HerobrineSurfacePlans.WATCHING_HUT -> CHIMNEY;
			case HerobrineSurfacePlans.UNFINISHED_HOUSE -> TRACKS;
			case HerobrineSurfacePlans.RITUAL_CIRCLE -> TREE;
			default -> original;
		};
	}

	private static BlockState parcel(String name) {
		return OwnerBuildingCollection.BLOCKS.get("holidayworks_" + name).defaultBlockState();
	}

	/** Low wide branches curl into a hooked tip; a red ribbon winds from the skirt to the crown. */
	static void tree(HerobrineSkyIslands.Shape s) {
		s.set(0, 0, 0, Blocks.SPRUCE_LOG.defaultBlockState());
		s.set(0, 1, 0, Blocks.SPRUCE_LOG.defaultBlockState());
		for (int y = 1; y <= 5; y++) {
			int radius = y == 1 ? 3 : y <= 3 ? 2 : 1;
			int center = y >= 4 ? 1 : 0;
			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) {
					int edge = Math.abs(x) + Math.abs(z);
					if (edge > radius + 1 || (x == 0 && z == 0 && y == 1)) continue;
					Block bough = edge > radius ? Blocks.MOSS_BLOCK : Blocks.WOOL.green();
					s.set(center + x, y, z, bough.defaultBlockState());
				}
			}
		}
		for (int[] ribbon : new int[][] {{-3,1,0},{-3,1,1},{-2,1,2},{-1,2,2},{0,2,2},{1,2,2},{2,3,1},
				{2,3,0},{2,3,-1},{1,4,-1},{0,4,-1},{0,5,0},{1,5,1}}) {
			s.set(ribbon[0], ribbon[1], ribbon[2], Blocks.WOOL.red().defaultBlockState());
		}
		s.set(1, 6, 0, Blocks.WOOL.green().defaultBlockState());
		s.set(2, 6, 0, Blocks.WOOL.green().defaultBlockState());
		s.set(3, 6, 0, Blocks.MOSS_BLOCK.defaultBlockState());
		s.set(3, 5, 0, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
		s.set(-2, 0, 1, parcel("red_present"));
		s.set(1, 0, 2, parcel("couple_green_presents"));
		s.sign(0, 0, 3, Direction.SOUTH, List.of("DECORATED IT", "MYSELF.", "YOU'RE WELCOME.", ""));
	}

	/** A brick fireplace with a dark open hearth, broad snowy mantel and presents wedged in the flue. */
	static void chimney(HerobrineSkyIslands.Shape s) {
		for (int y = 0; y <= 4; y++) {
			int half = y < 3 ? 2 : 1;
			for (int x = -half; x <= half; x++) {
				for (int z = -1; z <= 1; z++) {
					if (Math.abs(x) != half && Math.abs(z) != 1) continue;
					if (y < 2 && z == 1 && Math.abs(x) < 2) continue;
					Block brick = z == -1 && y < 2 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.BRICKS;
					s.set(x, y, z, brick.defaultBlockState());
				}
			}
		}
		for (int x = -2; x <= 2; x++) {
			s.set(x, 2, 2, Blocks.QUARTZ_SLAB.defaultBlockState());
		}
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (x != 0 || z != 0) s.set(x, 5, z, Blocks.QUARTZ_SLAB.defaultBlockState());
			}
		}
		s.set(0, 4, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
		s.set(0, 5, 0, parcel("big_red_present"));
		s.set(-1, 0, 0, parcel("couple_green_presents"));
		s.set(0, 0, 1, parcel("yellow_present"));
		s.set(2, 0, 2, parcel("blue_present"));
		s.sign(-2, 0, 2, Direction.SOUTH, List.of("THAT ONE", "DIDN'T FIT.", "", ""));
	}

	/** Twin frozen runner marks bend together towards a bank with a cache hidden behind its lip. */
	static void tracks(HerobrineSkyIslands.Shape s) {
		for (int z = -2; z <= 4; z++) {
			int bend = z < 0 ? -1 : 0;
			for (int side : new int[] {-1, 1}) {
				int x = bend + side;
				s.set(x, 0, z, Blocks.PACKED_ICE.defaultBlockState());
				s.set(x + side, 0, z, Blocks.SNOW_BLOCK.defaultBlockState());
				s.set(x + side, 1, z, Blocks.CARPET.white().defaultBlockState());
			}
			s.set(bend, 0, z, Blocks.SNOW_BLOCK.defaultBlockState());
		}
		for (int x = -3; x <= 1; x++) {
			s.set(x, 0, -3, Blocks.SNOW_BLOCK.defaultBlockState());
			if (x > -3 && x < 1) s.set(x, 1, -3, Blocks.SNOW_BLOCK.defaultBlockState());
		}
		s.set(-2, 0, -4, parcel("big_red_present"));
		s.set(-1, 0, -4, parcel("couple_green_presents"));
		s.set(0, 0, -4, parcel("yellow_present"));
		s.sign(3, 0, 3, Direction.SOUTH, List.of("NO SLEIGH", "CAME THIS WAY.", "", ""));
	}

	/** Keep original excavation, footprint, lights, book and spacing category; decorate only blocks already planned. */
	static HerobrineMarkPlans.Plan decorate(HerobrineMarkPlans.Plan plan) {
		switch (plan.type()) {
			case PYRAMID, UNDERGROUND, UNDERWATER, SKY_ISLAND -> { }
			default -> { return plan; }
		}
		List<HerobrineMarkPlans.Step> steps = new ArrayList<>(plan.steps().size());
		for (var step : plan.steps()) {
			var state = landmarkState(plan, step);
			steps.add(state == step.state() ? step : new HerobrineMarkPlans.Step(step.pos(), step.expect(), state));
		}
		Map<BlockPos, List<String>> signs = new LinkedHashMap<>();
		for (BlockPos pos : plan.signs().keySet()) {
			signs.put(pos, signs.isEmpty() ? List.of("THE GIFTS", "ARE MINE.", "", "") : FIRST_CLUE);
		}
		return new HerobrineMarkPlans.Plan(plan.type(), plan.at(), steps, signs, plan.lecterns());
	}

	private static BlockState landmarkState(HerobrineMarkPlans.Plan plan, HerobrineMarkPlans.Step step) {
		BlockState state = step.state();
		int y = step.pos().getY() - plan.at().getY();
		int x = step.pos().getX() - plan.at().getX();
		int z = step.pos().getZ() - plan.at().getZ();
		if (state.is(Blocks.BRICKS) && plan.type() == HerobrineMarkPlans.Type.PYRAMID) {
			if (Math.abs(x) <= 1 || Math.abs(z) <= 1) return Blocks.WOOL.red().defaultBlockState();
			return (y % 4 == 0 ? Blocks.CALCITE : Blocks.WOOL.green()).defaultBlockState();
		}
		if (state.is(Blocks.GLOWSTONE)) {
			return (Math.floorMod(x + z, 4) < 2 ? Blocks.VERDANT_FROGLIGHT : Blocks.OCHRE_FROGLIGHT).defaultBlockState();
		}
		if (state.is(Blocks.REDSTONE_TORCH)) return Blocks.TORCH.defaultBlockState();
		if (state.is(Blocks.SKELETON_SKULL)) return parcel("red_present");
		if (state.is(Blocks.NETHERRACK)) return Blocks.WOOL.red().defaultBlockState();
		if (state.is(Blocks.STONE_BRICKS) || state.is(Blocks.DEEPSLATE_BRICKS) || state.is(Blocks.MOSSY_COBBLESTONE)) {
			return (Math.floorMod(y, 4) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.BRICKS).defaultBlockState();
		}
		if (state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.MOSS_BLOCK)) {
			return Blocks.SNOW_BLOCK.defaultBlockState();
		}
		return state;
	}
}
