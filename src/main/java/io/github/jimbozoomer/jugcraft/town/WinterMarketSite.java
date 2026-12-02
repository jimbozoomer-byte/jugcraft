package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FirGifts;
import io.github.jimbozoomer.jugcraft.agriculture.HarbourGiftFir;
import io.github.jimbozoomer.jugcraft.finance.LandRegistry;
import io.github.jimbozoomer.jugcraft.server.OperatorRegions;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Read-only site inspection for the November harbour. The support plan is also used by the copy-world preview. */
public final class WinterMarketSite {
    public static final BlockPos DECK = new BlockPos(1036, 64, 423);
    private static final BlockPos HARBOUR_ORIGIN = new BlockPos(1296, 114, 400);

    private WinterMarketSite() {}

    static int command(CommandSourceStack source) {
        try {
            var frame = survey(source.getLevel());
            source.sendSuccess(() -> Component.literal("North mole site clear on this survey. Deck corner "
                + DECK.toShortString() + ". Approach from 1056, 65, 448. The timberwork needs "
                + frame.size() + " cells. No blocks placed."), false);
            return 1;
        } catch (IllegalStateException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
    }

    public static Map<BlockPos, BlockState> survey(ServerLevel level) {
        if (level != level.getServer().overworld() || !HARBOUR_ORIGIN.equals(TownState.get(level).origin())
                || WesternDistrict.populatedInstallation(level) == null)
            throw new IllegalStateException("This site was surveyed for the installed November West Gate Harbour.");
        var trunk = DECK.offset(15, 1, 3);
        if (level.getChunkSource().getChunkNow(trunk.getX() >> 4, trunk.getZ() >> 4) != null
                && level.getBlockState(trunk).is(HarbourGiftFir.TREE) && level.getBlockEntity(trunk) instanceof FirGifts gifts) {
            int parcels = 0;
            for (int pile = 0; pile < FirGifts.PILES; pile++) parcels += gifts.count(pile);
            throw conflict("The north mole gift tree is already here with " + parcels + (parcels == 1 ? " parcel. " : " parcels. ")
                + (parcels > 0 ? "Keep it available for collection" : "Survey existing stalls before changing the quay"), trunk);
        }
        checkHarbourCounters(level);

        var frame = new LinkedHashMap<BlockPos, BlockState>();
        checkSpace(level, DECK, DECK.offset(22, 8, 21));
        BlockPos walk = DECK.offset(9, 0, 22);
        checkSpace(level, walk, DECK.offset(22, 3, 24));
        for (BlockPos pos : BlockPos.betweenClosed(walk, DECK.offset(22, 0, 24)))
            frame.put(pos.immutable(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        // The mole has an intact stone parapet. Turn east on the timber landing to reach the open quay.
        for (int x = 18; x <= 22; x++) {
            var join = DECK.offset(x, 0, 25);
            var stone = level.getBlockState(join);
            if (!(stone.is(Blocks.STONE_BRICKS) || stone.is(Blocks.POLISHED_ANDESITE))
                    || !level.isEmptyBlock(join.above()) || !level.isEmptyBlock(join.above(2)))
                throw conflict("Quay approach differs", join);
        }
        for (int z : new int[] {2, 11, 20, 23}) {
            boolean landing = z == 23;
            int start = landing ? 9 : 0;
            for (int x = start; x <= 22; x++) {
                var beam = DECK.offset(x, -1, z);
                checkSpace(level, beam, beam);
                frame.put(beam, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
            int[] piles = landing ? new int[] {10,20}
                : new int[] {z == 20 ? 2 : 1,11,21};
            for (int x : piles) pile(level, DECK.offset(x, -2, z), frame);
        }
        return Map.copyOf(frame);
    }

    private static void checkHarbourCounters(ServerLevel level) {
        // These nine chunk rows include the lighthouse, three finger piers and both ends of the working quay.
        for (int cx = 64; cx <= 67; cx++) for (int cz = 26; cz <= 34; cz++) {
            var chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) throw new IllegalStateException("Visit the waterfront first. Harbour chunk "
                + cx + ", " + cz + " is unavailable for the counter survey.");
            for (int y = 48; y < 96; y += 16) {
                var section = chunk.getSection(level.getSectionIndex(y));
                if (!section.maybeHas(WinterMarketSite::isCounter)) continue;
                for (int dy = 0; dy < 16; dy++) for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++)
                    if (isCounter(section.getBlockState(dx, dy, dz)))
                        throw conflict("A winter counter already serves this harbour. Inspect it before siting another market",
                            new BlockPos(16 * cx + dx, y + dy, 16 * cz + dz));
            }
        }
    }

    private static boolean isCounter(BlockState state) {
        return state.is(WinterMarket.POST) || state.is(WinterMarket.BAKERY) || state.is(WinterMarket.TOYS);
    }

    private static void checkSpace(ServerLevel level, BlockPos first, BlockPos last) {
        for (var pos : BlockPos.betweenClosed(first, last)) {
            checkCell(level, pos);
            if (!level.isEmptyBlock(pos)) throw conflict("Market clearance occupied", pos);
        }
        checkOccupants(level, first, last);
    }

    private static void checkCell(ServerLevel level, BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos) || level.isOutsideBuildHeight(pos)
                || LandRegistry.isClaimed(level, pos) || OperatorRegions.protects(level, pos)
                || ApartmentRentals.protects(level, pos) || TownUpgrades.preservedDecor(level, pos)
                || level.getBlockEntity(pos) != null) throw conflict("Protected site or fixture", pos);
    }

    private static void checkOccupants(ServerLevel level, BlockPos first, BlockPos last) {
        if (!level.getEntities((Entity)null, AABB.encapsulatingFullBlocks(first,last), e -> !e.isSpectator()).isEmpty())
            throw conflict("Market footprint occupied", first);
    }

    private static void pile(ServerLevel level, BlockPos top, Map<BlockPos, BlockState> frame) {
        for (int depth = 0; depth <= 24; depth++) {
            var pos = top.below(depth);
            var state = level.getBlockState(pos);
            checkCell(level, pos);
            if (depth > 0 && (state.is(Blocks.SAND) || state.is(Blocks.GRAVEL))) {
                checkOccupants(level, pos.above(), top);
                return;
            }
            if (!state.is(Blocks.WATER) || !state.getFluidState().isSource()) throw conflict("Pile column differs",pos);
            frame.put(pos, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        }
        throw conflict("No surveyed bearing for pile", top);
    }

    private static IllegalStateException conflict(String reason, BlockPos pos) {
        return new IllegalStateException(reason + " at " + pos.toShortString() + ".");
    }
}
