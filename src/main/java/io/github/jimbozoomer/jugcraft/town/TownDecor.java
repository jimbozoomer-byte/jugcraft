package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FirGifts;
import io.github.jimbozoomer.jugcraft.agriculture.HarbourGiftFir;
import io.github.jimbozoomer.jugcraft.agriculture.HalloweenSeason;
import io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.server.OperatorRegions;
import java.time.LocalDate;
import java.time.MonthDay;
import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The town's seasonal decoration. Its theme is the running event (December, then Halloween, then the Harvest Feast)
 * or else the season, from the server's own calendar ({@link JugcraftSeasons}); with seasons off it is summer's.
 * When the theme changes, every decor site (window boxes, banners, awnings, planters, lamps, flags and the square's
 * centrepiece; tools/town_decor.py) is due a change. The town's decorators walk round and change the sites near them
 * one by one ({@link Townsfolk}); a site in a loaded chunk that no decorator has reached after {@link #GRACE} ticks is
 * changed directly, a few a tick, and a chunk that loads with stale sites gets the current ones at once (no one was
 * there to watch). Earned items and the town's blocks are never touched: only the sites' own blocks change.
 */
public final class TownDecor {
	/** How often (ticks) the theme is checked. */
	public static final int CHECK_TICKS = 100;
	/** How long decorators have before the rest is changed directly (5 minutes). */
	public static final int GRACE = 6000;
	public static final int DIRECT_PER_TICK = 4;
	private static final Map<String, BlockState> PARSED = new HashMap<>();
	/** Sites a decorator is walking to: site -> decorator. */
	private static final Map<Integer, UUID> CLAIMS = new HashMap<>();
	private static @Nullable String forced;
    private static long retryCenterpieceAt;

	private TownDecor() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(TownDecor::tick);
		ServerTickEvents.END_SERVER_TICK.register(server -> TownFeast.tick(server.overworld()));
		ServerTickEvents.END_SERVER_TICK.register(server -> TownHarvestCrafts.tick(server.overworld()));
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (level == level.getServer().overworld()) {
				TownState state = TownState.get(level);
				if (state.origin() != null && state.built(chunk.getPos().pack())) {
					chunkBuilt(level, chunk.getPos());
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CLAIMS.clear();
			forced = null;
            retryCenterpieceAt = 0;
		});
	}

	/** Today's theme. */
	public static String theme() {
		if (forced != null) {
			return forced;
		}
		if (JugcraftSeasons.isActive(SeasonCalendar.Event.DECEMBER)) {
			return "december";
		}
		if (HalloweenSeason.active()) {
			return "halloween";
		}
		if (JugcraftSeasons.isActive(SeasonCalendar.Event.HARVEST_FEAST)
                || (TownData.get().centerpiece.containsKey("harvest_v2")
                    && harvestDisplayOn(JugcraftSeasons.settings().effectiveDate(JugcraftSeasons.date())))) {
			return "harvest";
		}
		String season = SeasonCalendar.seasonName(JugcraftSeasons.today());
		return season.equals("off") ? "summer" : season;
	}

    static boolean harvestDisplayOn(java.time.LocalDate date) {
        return date.getMonthValue() == 11 && date.getDayOfMonth() >= 4;
    }

    /** Only the square starts Christmas early. An explicitly configured December window keeps its own start. */
    static boolean cityTreeOn(SeasonCalendar.Settings settings, LocalDate today) {
        LocalDate day = settings.effectiveDate(today);
        if (settings.december() == null) return false;
        var feast = settings.feastWindow(day.getYear());
        if (feast != null && !day.isBefore(feast[0]) && !day.isAfter(feast[1])) return false;
        if (settings.december().contains(day)) return true;
        return settings.feast() == SeasonCalendar.Feast.US && day.getMonthValue() == 11
            && day.isAfter(feast[1]) && settings.december().start().equals(MonthDay.of(12, 1));
    }

    public static boolean cityTreeInSeason() {
        return forced == null ? cityTreeOn(JugcraftSeasons.settings(), JugcraftSeasons.date()) : forced.equals("december");
    }

    private static String siteLayout(TownData.Site site, String theme) {
        if (site.kind().equals("centerpiece") && TownData.get().centerpiece.containsKey("december_v2")) {
            if (cityTreeInSeason()) return "december_v2";
            if (theme.equals("december")) {
                return layoutTheme(JugcraftSeasons.isActive(SeasonCalendar.Event.HARVEST_FEAST) ? "harvest" : theme());
            }
        }
        return layoutTheme(theme);
    }

    /** Version only persisted site layouts, leaving shop/dialogue/calendar theme keys stable. */
    static String layoutTheme(String theme) {
        return theme.equals("harvest") && TownData.get().centerpiece.containsKey("harvest_v2") ? "harvest_v2" : theme;
    }

	/** Holds a theme until the server stops (null: follow the calendar again), for operators and tests. */
	public static void force(@Nullable String theme) {
		forced = theme;
        retryCenterpieceAt = 0;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel level = server.overworld();
		TownState state = TownState.get(level);
		BlockPos origin = state.origin();
		if (origin == null) {
			return;
		}
		long now = level.getGameTime();
		if (server.getTickCount() % CHECK_TICKS == 0) {
			String theme = theme();
			if (!theme.equals(state.theme())) {
				boolean first = state.theme().isEmpty();
				state.setTheme(theme, now);
				CLAIMS.clear();
				if (!first) {
					announce(level, theme);
				}
			}
			welcome(level, state);
		}
		if (now - state.themeSince() >= GRACE && server.getTickCount() % 20 == 0) {
			int done = 0;
			for (TownData.Site site : TownData.get().sites) {
				if (done >= DIRECT_PER_TICK) {
					break;
				}
				if (due(level, state, site) && !CLAIMS.containsKey(site.index()) && loaded(level, origin, site)) {
					apply(level, site.index());
					done++;
				}
			}
		}
	}

	/** Sets every stale site in a chunk that was just built or loaded. */
	public static void chunkBuilt(ServerLevel level, ChunkPos chunk) {
		TownState state = TownState.get(level);
		BlockPos origin = state.origin();
		if (origin == null) {
			return;
		}
		if (state.theme().isEmpty()) {
			state.setTheme(theme(), level.getGameTime());
		}
		for (TownData.Site site : TownData.get().sites) {
			BlockPos anchor = origin.offset(site.anchor());
            boolean anchorChunk = (anchor.getX() >> 4) == chunk.x() && (anchor.getZ() >> 4) == chunk.z();
            // For the wide tree, the last completed chunk may be across the square from its anchor.
            if ((anchorChunk || site.kind().equals("centerpiece")) && due(level, state, site) && loaded(level, origin, site)) {
				apply(level, site.index());
			}
		}
	}

	/** The nearest site still due a change within `reach` of `from`, claimed for `decorator`; -1 if none. */
	public static int claim(ServerLevel level, BlockPos from, UUID decorator, int reach) {
		TownState state = TownState.get(level);
		BlockPos origin = state.origin();
		if (origin == null) {
			return -1;
		}
		CLAIMS.values().removeIf(decorator::equals);
		int best = -1;
		double bestDistance = (double) reach * reach;
		for (TownData.Site site : TownData.get().sites) {
			if (!due(level, state, site) || CLAIMS.containsKey(site.index())) {
				continue;
			}
			double d = origin.offset(site.anchor()).distSqr(from);
			if (d < bestDistance && loaded(level, origin, site)) {
				best = site.index();
				bestDistance = d;
			}
		}
		if (best >= 0) {
			CLAIMS.put(best, decorator);
		}
		return best;
	}

	public static void release(int site) {
		CLAIMS.remove(site);
	}

	/** Where a site is in the world (its first block). */
	public static @Nullable BlockPos where(ServerLevel level, int site) {
		BlockPos origin = TownState.get(level).origin();
		return origin == null ? null : origin.offset(TownData.get().sites.get(site).anchor());
	}

	/** Whether a site still shows an older theme. */
	public static boolean stale(ServerLevel level, int site) {
		TownState state = TownState.get(level);
		return due(level, state, TownData.get().sites.get(site));
    }

    private static boolean due(ServerLevel level, TownState state, TownData.Site site) {
        return (!site.kind().equals("centerpiece") || level.getGameTime() >= retryCenterpieceAt)
            && !state.siteTheme(site.index()).equals(siteLayout(site, state.theme()));
	}

	/** Changes a site to the current theme. */
	public static void apply(ServerLevel level, int index) {
		TownState state = TownState.get(level);
		BlockPos origin = state.origin();
		if (origin == null) {
			return;
		}
		TownData data = TownData.get();
		TownData.Site site = data.sites.get(index);
        if (!loaded(level, origin, site)) { CLAIMS.remove(index); return; }
		String theme = siteLayout(site, state.theme());
        if (site.kind().equals("retired")) {
            state.setSiteTheme(index, theme); CLAIMS.remove(index); return;
        }
        String previous = state.siteTheme(index);
        if (previous.equals(theme)) { CLAIMS.remove(index); return; }
        var planned = cells(data, site, origin, previous, theme);
        if (site.kind().equals("centerpiece") && (previous.equals("december_v2") || theme.equals("december_v2"))) {
            // A player's build or an uncollected gift delays this one display. Retry after the space clears.
            if (blockedCityDisplay(level, planned, theme.equals("december_v2"))) {
                retryCenterpieceAt = level.getGameTime() + 1200;
                CLAIMS.remove(index);
                return;
            }
            writeDisplay(level, planned);
            retryCenterpieceAt = 0;
        } else {
            applyCells(level, planned);
        }
		state.setSiteTheme(index, theme);
		CLAIMS.remove(index);
	}

    record DecorCell(BlockPos pos, BlockState expected, BlockState wanted) {}

    record FirRepair(boolean success, int replaced, String message) {
        static FirRepair refused(String message) { return new FirRepair(false, 0, message); }
    }

    /**
     * One explicit adoption of the square fir. Automatic decorating keeps its ordinary protections.
     * Only the new tree and surviving parts of the previous display belong to this operation.
     */
    static FirRepair repairFir(ServerLevel level, boolean apply) {
        if (!cityTreeInSeason()) return FirRepair.refused("The square Christmas fir is out of season.");
        var town = TownState.get(level);
        var origin = town.origin();
        if (origin == null) return FirRepair.refused("This world has no spawn town.");
        var data = TownData.get();
        var site = data.sites.stream().filter(s -> s.kind().equals("centerpiece")).findFirst().orElse(null);
        String target = "december_v2";
        if (site == null || !data.centerpiece.containsKey(target))
            return FirRepair.refused("The town blueprint has no Christmas fir.");
        var missing = firstUnavailable(level, origin, site);
        if (missing != null)
            return FirRepair.refused("Load and finish building the square chunk at " + missing.toShortString() + " first.");

        var planned = cells(data, site, origin, town.siteTheme(site.index()), target);
        var skirt = HarbourGiftFir.CITY_SKIRT;
        var root = planned.stream().filter(c -> c.wanted().is(skirt) && skirt.part(c.wanted()) == 0)
            .map(DecorCell::pos).findFirst().orElse(null);
        if (root == null) return FirRepair.refused("The Christmas fir blueprint has no gift base.");
        var gifts = level.getBlockEntity(root) instanceof FirGifts existing ? existing : null;
        var footprint = new ArrayList<DecorCell>();
        var edits = new ArrayList<DecorCell>();
        var blockers = new ArrayList<String>();
        var overrides = new ArrayList<String>();
        var protectedCells = new ArrayList<BlockPos>();
        for (var cell : planned) {
            var pos = cell.pos();
            var actual = level.getBlockState(pos);
            var wanted = cell.wanted();
            // Leave player additions in gaps, even if they replaced a former ornament.
            if (wanted.isAir() && (actual.isAir() || !matchesAuthored(actual, cell.expected()))) continue;
            if (wanted.is(skirt) && skirt.part(wanted) > 0 && gifts != null)
                wanted = wanted.setValue(HarbourGiftFir.PARCELS, gifts.count(skirt.part(wanted) - 1));
            var change = new DecorCell(pos, actual, wanted);
            footprint.add(change);
            String problem = firBlocker(level, change, cell.expected(), root);
            if (problem != null) {
                blockers.add(pos.toShortString() + " (" + problem + ")");
                continue;
            }
            if (TownUpgrades.preservedDecor(level, pos)) protectedCells.add(pos);
            if (matchesAuthored(actual, wanted)) continue;
            edits.add(change);
            if (!matchesAuthored(actual, cell.expected()))
                overrides.add(pos.toShortString() + " " + actual);
        }
        if (!blockers.isEmpty())
            return FirRepair.refused("Christmas fir blocked at " + blockers.size() + " positions. " + examples(blockers));
        String counts = edits.size() + " block changes, " + overrides.size() + " differences from the old display, "
            + protectedCells.size() + " saved decoration protections to clear.";
        if (!apply) return new FirRepair(true, edits.size(), "Christmas fir preview at " + root.toShortString()
            + ". " + counts + (overrides.isEmpty() ? "" : " " + examples(overrides) + ".")
            + (protectedCells.isEmpty() ? "" : " Saved protections at "
                + examples(protectedCells.stream().map(BlockPos::toShortString).toList()) + ".")
            + " Use /jugcraft town fir apply to overwrite these edits.");

        // Skip matching cells, especially the gift inventory. Removing the master would drop every parcel.
        writeDisplay(level, edits);
        for (var cell : footprint) {
            if (!matchesAuthored(level.getBlockState(cell.pos()), cell.wanted()))
                return FirRepair.refused("Christmas fir incomplete at " + cell.pos().toShortString() + ". Retry the repair.");
        }
        if (!(level.getBlockEntity(root) instanceof FirGifts installed) || (gifts != null && installed != gifts))
            return FirRepair.refused("Check the gift base at " + root.toShortString() + " before retrying.");

        // Only acknowledge ownership after verifying the whole display. The ordinary January pass can
        // then take it down once the last gift is collected. Never erase neighbouring owner overrides.
        if (!protectedCells.isEmpty()) {
            var progress = TownUpgrades.progress(level);
            for (var pos : protectedCells) progress.preservedDecor.remove(pos.asLong());
            progress.setDirty();
        }
        if (!target.equals(town.siteTheme(site.index()))) town.setSiteTheme(site.index(), target);
        CLAIMS.remove(site.index());
        retryCenterpieceAt = 0;
        return new FirRepair(true, edits.size(), "Verified the Christmas fir at " + root.toShortString()
            + ". Changed " + edits.size() + " blocks and cleared " + protectedCells.size() + " saved decoration protections.");
    }

    private static String examples(List<String> entries) {
        int shown = Math.min(12, entries.size());
        return String.join(", ", entries.subList(0, shown))
            + (shown < entries.size() ? " and " + (entries.size() - shown) + " more" : "");
    }

    private static @Nullable String firBlocker(ServerLevel level, DecorCell change, BlockState previous, BlockPos root) {
        var pos = change.pos();
        var actual = change.expected();
        var wanted = change.wanted();
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return "outside world bounds";
        if (LandRegistry.isClaimed(level, pos) || OperatorRegions.protects(level, pos) || ApartmentRentals.protects(level, pos))
            return "claimed or reserved land";
        if (TownUpgrades.fixtureNearby(level, pos)) return "casino fixture nearby";
        var skirt = HarbourGiftFir.CITY_SKIRT;
        if (actual.is(skirt)) {
            // A changed parcel count or lamp is normal. A displaced part could destroy a different gift base.
            if (!wanted.is(skirt) || !matchesAuthored(actual.setValue(HarbourGiftFir.PARCELS,
                    wanted.getValue(HarbourGiftFir.PARCELS)), wanted)) return "different gift display";
            if (pos.equals(root) && (!matchesAuthored(actual, wanted) || !(level.getBlockEntity(pos) instanceof FirGifts)))
                return "inspect the existing gift base and its inventory";
        } else if (level.getBlockEntity(pos) != null || actual.hasBlockEntity()) {
            return "move the block entity first, " + actual;
        } else if (actual.getBlock() instanceof MultiDecorationBlock
                && !matchesAuthored(actual, previous) && !matchesAuthored(actual, wanted)) {
            return "move the overlapping decoration first";
        }
        if (!matchesAuthored(actual, wanted) && !wanted.getCollisionShape(level, pos).isEmpty()) {
            var box = new AABB(pos);
            if (level.players().stream().anyMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(box)))
                return "player in the way";
        }
        return null;
    }

    private static List<DecorCell> cells(TownData data, TownData.Site site, BlockPos origin, String previous, String theme) {
        var cells = new java.util.ArrayList<DecorCell>();
        for (int[] b : site.blocks()) {
            var expected = previous.isEmpty() ? data.state(data.index(b[0], b[1], b[2]))
                : stateFor(data, site, previous, b[3]);
            var wanted = stateFor(data, site, theme, b[3]);
            // The extended canopy occupies only its authored blocks. Keep player furnishings in the gaps.
            if (site.kind().equals("centerpiece") && expected.isAir() && wanted.isAir()
                    && (b[3] >= 637 || previous.equals("december_v2") || theme.equals("december_v2"))) continue;
            cells.add(new DecorCell(origin.offset(b[0], b[1], b[2]), expected, wanted));
        }
        return cells;
    }

    private static boolean blockedCityDisplay(ServerLevel level, List<DecorCell> planned, boolean installing) {
        // An existing player block identical to a future branch is still theirs. Do not adopt it and remove it in January.
        if (installing && planned.stream().anyMatch(c -> c.expected() != c.wanted() && !c.wanted().isAir()
                && matchesAuthored(level.getBlockState(c.pos()), c.wanted()))) return true;
        return blockedDisplay(level, planned);
    }

    /** A multiblock display must remain whole. One conflict preserves its entire authored site. */
    static boolean blockedDisplay(ServerLevel level, List<DecorCell> cells) {
        boolean multi = cells.stream().anyMatch(c -> isMulti(c.expected()) || isMulti(c.wanted()));
        if (!multi) return false;
        var positions = new java.util.HashSet<BlockPos>();
        cells.forEach(c -> positions.add(c.pos()));
        for (DecorCell c : cells) {
            if (cellChange(level, c.pos(), c.expected(), c.wanted()) == CellChange.PRESERVE) return true;
            for (BlockState state : new BlockState[]{c.expected(), c.wanted()}) {
                if (state.getBlock() instanceof io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock block) {
                    BlockPos root = block.masterPos(c.pos(), state);
                    for (int part = 0; part < block.cells().length; part++) {
                        if (!positions.contains(block.partPos(root,
                                state.getValue(io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock.FACING), part))) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isMulti(BlockState state) {
        return state.getBlock() instanceof io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock;
    }

    /** Preflight before writing; remove old roots first to avoid secondary-part item drops. */
    static boolean applyCells(ServerLevel level, List<DecorCell> cells) {
        if (blockedDisplay(level, cells)) {
            var progress = TownUpgrades.progress(level);
            cells.forEach(c -> progress.preservedDecor.add(c.pos().asLong()));
            progress.setDirty();
            return false;
        }
        if (cells.stream().noneMatch(c -> isMulti(c.expected()) || isMulti(c.wanted()))) {
            cells.forEach(c -> updateAuthoredDecor(level,c.pos(),c.expected(),c.wanted()));
            return true;
        }
        writeDisplay(level, cells);
        return true;
    }

    private static void writeDisplay(ServerLevel level, List<DecorCell> cells) {
        // All cells were checked together on the server thread. Removal callbacks can clear their siblings;
        // write from the validated snapshot rather than mistaking those cleared cells for player edits.
        for (DecorCell c : cells) {
            if (c.expected().getBlock() instanceof io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock block
                    && block.part(c.expected()) == 0 && c.expected() != c.wanted()
                    && matchesAuthored(level.getBlockState(c.pos()), c.expected())) TownBuilder.set(level,c.pos(),Blocks.AIR.defaultBlockState());
        }
        for (DecorCell c : cells) TownBuilder.set(level,c.pos(),c.wanted());
    }

    /** Public lantern toggles are interaction state, not replacement of an authored prop. */
    private static boolean matchesAuthored(BlockState actual, BlockState expected) {
        if (actual == expected) return true;
        if (expected.is(Blocks.SPRUCE_LEAVES) && actual.is(Blocks.SPRUCE_LEAVES)) {
            var distance = net.minecraft.world.level.block.state.properties.BlockStateProperties.DISTANCE;
            return actual.setValue(distance, expected.getValue(distance)) == expected;
        }
        if (isMulti(expected) && actual.is(expected.getBlock())) {
            var lit = io.github.jimbozoomer.jugcraft.agriculture.MultiDecorationBlock.LIT;
            return actual.setValue(lit, expected.getValue(lit)) == expected;
        }
        return false;
    }

    enum CellChange { UNCHANGED, REPLACE, PRESERVE }

    /** Shared by the read-only preview and mutation; preview never records owner overrides. */
    static CellChange cellChange(ServerLevel level, BlockPos pos, BlockState expected, BlockState wanted) {
        if (TownUpgrades.preservedDecor(level, pos)) return CellChange.PRESERVE;
        if (level.getBlockState(pos) == wanted) return CellChange.UNCHANGED;
        var entity = level.getBlockEntity(pos);
        boolean plainBanner = entity instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner
            && banner.getCustomName() == null && banner.getPatterns().layers().isEmpty();
        boolean emptyCitySkirt = expected.is(HarbourGiftFir.CITY_SKIRT) && entity instanceof FirGifts gifts && !gifts.hasGifts();
        if (!matchesAuthored(level.getBlockState(pos), expected) || (entity != null && !plainBanner && !emptyCitySkirt) || TownUpgrades.fixtureNearby(level,pos)) {
            return CellChange.PRESERVE;
        }
        return CellChange.REPLACE;
    }

    /** Compare-and-set one seasonal cell, retaining a durable owner override after any conflict. */
    static boolean updateAuthoredDecor(ServerLevel level, BlockPos pos, BlockState expected, BlockState wanted) {
        CellChange change = cellChange(level, pos, expected, wanted);
        if (change == CellChange.PRESERVE) {
            var progress = TownUpgrades.progress(level);
            if (progress.preservedDecor.add(pos.asLong())) progress.setDirty();
            return false;
        }
        if (change == CellChange.REPLACE) TownBuilder.set(level,pos,wanted);
        return true;
    }

    /** Counts only loaded sites. Never loads chunks, changes themes, or marks sites migrated. */
    public record Preview(int replacements, int unchanged, int preserved, int unloadedSites) {}

    public static Preview preview(ServerLevel level, String theme) {
        TownData data = TownData.get();
        if (!data.themes.contains(theme)) throw new IllegalArgumentException("Unknown town theme: " + theme);
        TownState state = TownState.get(level);
        BlockPos origin = state.origin();
        if (origin == null) return new Preview(0, 0, 0, 0);
        int replacements = 0, unchanged = 0, preserved = 0, unloaded = 0;
        for (TownData.Site site : data.sites) {
            if (site.kind().equals("retired")) continue;
            if (!loaded(level, origin, site)) { unloaded++; continue; }
            String target = site.kind().equals("centerpiece") && theme.equals("december") ? "december_v2" : layoutTheme(theme);
            var planned = cells(data, site, origin, state.siteTheme(site.index()), target);
            boolean civic = site.kind().equals("centerpiece") && (target.equals("december_v2") || state.siteTheme(site.index()).equals("december_v2"));
            if (civic ? blockedCityDisplay(level, planned, target.equals("december_v2")) : blockedDisplay(level, planned)) {
                preserved += planned.size();
                continue;
            }
            for (DecorCell cell : planned) {
                switch (cellChange(level, cell.pos(), cell.expected(), cell.wanted())) {
                    case REPLACE -> replacements++;
                    case UNCHANGED -> unchanged++;
                    case PRESERVE -> preserved++;
                }
            }
        }
        return new Preview(replacements, unchanged, preserved, unloaded);
    }

	/** What a site's block shows in a theme (air where the theme leaves it empty). */
	public static BlockState stateFor(TownData data, TownData.Site site, String theme, int slot) {
		if (site.kind().equals("centerpiece")) {
			Map<Integer, String> scene = data.centerpiece.get(theme);
			String text = scene == null ? null : scene.get(slot);
			return text == null ? Blocks.AIR.defaultBlockState() : parse(text, site.facing());
		}
		Map<String, List<List<String>>> kind = data.decor.get(site.kind());
		List<List<String>> slots = kind == null ? null : kind.get(theme.equals("harvest_v2") ? "harvest" : theme);
		if (slots == null || slots.isEmpty()) {
			return Blocks.AIR.defaultBlockState();
		}
		List<String> choices = slots.get(Math.min(slot, slots.size() - 1));
		return parse(choices.get(site.index() % choices.size()), site.facing());
	}

	private static BlockState parse(String text, Direction facing) {
		String filled = text.replace("{facing}", facing.getSerializedName()).replace("{rotation}", Integer.toString(rotation(facing)));
		return PARSED.computeIfAbsent(filled, TownData::parse);
	}

	/** A standing banner's rotation facing this way (0 is south, counting clockwise in sixteenths). */
	static int rotation(Direction facing) {
		return switch (facing) {
			case WEST -> 4;
			case NORTH -> 8;
			case EAST -> 12;
			default -> 0;
		};
	}

	private static boolean loaded(ServerLevel level, BlockPos origin, TownData.Site site) {
        return firstUnavailable(level, origin, site) == null;
    }

    private static @Nullable BlockPos firstUnavailable(ServerLevel level, BlockPos origin, TownData.Site site) {
        boolean square = site.kind().equals("centerpiece");
        TownState state = TownState.get(level);
        long last = Long.MIN_VALUE;
        for (int[] b : site.blocks()) {
            int cx = (origin.getX() + b[0]) >> 4;
            int cz = (origin.getZ() + b[2]) >> 4;
            long key = new ChunkPos(cx, cz).pack();
            if (key == last) continue;
            last = key;
            // Loaded terrain can still be queued for town construction, which clears the air above each street.
            if (level.getChunkSource().getChunkNow(cx, cz) == null || (square && !state.built(key))) {
                return origin.offset(b[0], b[1], b[2]);
			}
		}
        return null;
	}

	private static void announce(ServerLevel level, String theme) {
		for (ServerPlayer player : level.players()) {
			if (Town.isInside(level, player.blockPosition())) {
				player.sendSystemMessage(Component.translatable("message.jugcraft.town.decorating",
						Component.translatable("theme.jugcraft." + theme)));
			}
		}
	}

	/** A player's first time inside the wall: the town welcomes them with a few Jugs. */
	private static void welcome(ServerLevel level, TownState state) {
		for (ServerPlayer player : level.players()) {
			if (Town.isInside(level, player.blockPosition()) && state.welcome(player.getUUID())) {
				long jugs = TownShops.get().welcomeJugs;
				Jugs.add(level.getServer(), player.getUUID(), jugs);
				player.sendSystemMessage(Component.translatable("message.jugcraft.town.welcome", jugs));
			}
		}
	}
}
