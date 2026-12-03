package io.github.jimbozoomer.jugcraft.town;

import io.github.jimbozoomer.jugcraft.agriculture.FirGifts;
import io.github.jimbozoomer.jugcraft.agriculture.HarbourGiftFir;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import java.time.LocalDate;
import java.time.MonthDay;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class CityChristmasTreeGameTests {
    /** Run the entire repair in one server tick, above the other fixtures, with private town ledgers. */
    @GameTest
    public void operatorRepairsOnlyTheSquareAndReturnsItToSeasonalCare(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var server = level.getServer();
        var commands = server.getCommands().getDispatcher();
        var operator = server.createCommandSourceStack().withSuppressedOutput();
        var visitor = io.github.jimbozoomer.jugcraft.test.TestPlayers.survivor(helper).createCommandSourceStack();
        String command = "jugcraft town fir ";
        helper.assertTrue(commands.parse(command + "apply", visitor).getReader().canRead(), "Only operators may repair the tree");

        var data = TownData.get();
        var site = data.sites.stream().filter(s -> s.kind().equals("centerpiece")).findFirst().orElseThrow();
        var here = helper.absolutePos(BlockPos.ZERO);
        var root = new BlockPos(here.getX(), level.getMaxY() - 45, here.getZ());
        var origin = root.offset(-104, -1, -104);
        var tip = root.above(30);
        var gap = root.offset(-3, 0, -3); // Empty in the harvest, Christmas and winter layouts.
        var storage = server.overworld().getDataStorage();
        var previousTown = TownState.get(level);
        var previousProgress = storage.computeIfAbsent(TownUpgrades.TYPE);
        var town = new TownState();
        town.place(origin);
        // Match the paved square. Updating a parcel pile also asks the adjacent carpet for support.
        var paving = BlockPos.betweenClosed(root.offset(-2, -1, -2), root.offset(2, -1, 2));
        for (var pos : paving) helper.assertTrue(level.getBlockState(pos).isAir(), "Expected clear sky below the skirt");
        for (int[] cell : site.blocks()) {
            var pos = origin.offset(cell[0], cell[1], cell[2]);
            helper.assertTrue(level.getBlockState(pos).isAir(), "Expected clear sky at " + pos);
        }
        try {
            storage.set(TownState.TYPE, town);
            storage.set(TownUpgrades.TYPE, new TownUpgrades.Progress());
            TownDecor.force("december");
            town.setTheme("december", level.getGameTime());
            helper.assertTrue(!TownDecor.repairFir(level, true).success(), "Wait for all square chunks to be built");
            for (var pos : paving) TownBuilder.set(level, pos.immutable(), Blocks.STONE_BRICKS.defaultBlockState());
            for (int[] cell : site.blocks()) {
                var pos = origin.offset(cell[0], cell[1], cell[2]);
                town.markBuilt(ChunkPos.containing(pos).pack());
                TownBuilder.set(level, pos, TownDecor.stateFor(data, site, "harvest_v2", cell[3]));
            }
            town.setSiteTheme(site.index(), "harvest_v2");
            var protectedCells = TownUpgrades.progress(level).preservedDecor;
            protectedCells.add(tip.asLong());
            protectedCells.add(gap.asLong());
            TownBuilder.set(level, gap, Blocks.EMERALD_BLOCK.defaultBlockState());
            TownBuilder.set(level, tip, Blocks.BARREL.defaultBlockState());
            var barrel = (BarrelBlockEntity) level.getBlockEntity(tip);
            barrel.setItem(0, new ItemStack(Items.DIAMOND, 3));
            var harvest = level.getBlockState(root);
            var blocked = TownDecor.repairFir(level, true);
            helper.assertTrue(!blocked.success() && blocked.message().contains(tip.toShortString()),
                "Identify the blocking inventory before making changes. " + blocked.message());
            helper.assertTrue(level.getBlockState(root) == harvest && level.getBlockEntity(tip) == barrel
                && barrel.getItem(0).getCount() == 3 && protectedCells.contains(tip.asLong()), "Blocked repair made partial changes");
            barrel.clearContent();
            TownBuilder.set(level, tip, Blocks.DIAMOND_BLOCK.defaultBlockState());
            TownDecor.apply(level, site.index());
            helper.assertTrue(level.getBlockState(root) == harvest, "Ordinary decoration must still respect the edit");
            var preview = TownDecor.repairFir(level, false);
            helper.assertTrue(preview.success() && preview.message().contains(tip.toShortString()),
                "Preview must locate the player edit. " + preview.message());
            helper.assertTrue(commands.execute(command + "preview", operator) > 0, "Preview the operator override");
            helper.assertTrue(level.getBlockState(tip).is(Blocks.DIAMOND_BLOCK) && protectedCells.contains(tip.asLong())
                && town.siteTheme(site.index()).equals("harvest_v2"), "Preview must leave blocks and both ledgers alone");

            helper.assertTrue(commands.execute(command + "apply", operator) > 0, "Install the authored tree");
            helper.assertTrue(level.getBlockState(tip).is(Blocks.OCHRE_FROGLIGHT)
                && town.siteTheme(site.index()).equals("december_v2") && !protectedCells.contains(tip.asLong()),
                "Repair must replace the edit and release its stale protection");
            helper.assertTrue(level.getBlockState(root.offset(-2, 1, -2)).isAir(), "Remove the retired cornucopia pieces");
            if (!(level.getBlockEntity(root) instanceof FirGifts gifts)) throw new AssertionError("Missing public gift piles");
            helper.assertTrue(gifts.deposit(new ItemStack(Items.COOKIE, 7), 2), "Deposit a gift");
            TownBuilder.set(level, tip, Blocks.AIR.defaultBlockState());
            helper.assertTrue(TownDecor.repairFir(level, true).success() && level.getBlockState(tip).is(Blocks.OCHRE_FROGLIGHT),
                "Repair a damaged tree even when the saved theme is current");
            // A console-built tree can already match perfectly while its calendar and protection records are stale.
            town.setSiteTheme(site.index(), "harvest_v2");
            protectedCells.add(tip.asLong());
            var adopted = TownDecor.repairFir(level, true);
            helper.assertTrue(adopted.success() && adopted.replaced() == 0 && !protectedCells.contains(tip.asLong())
                && town.siteTheme(site.index()).equals("december_v2"), "Adopt the matching display without rebuilding it");
            var repeated = TownDecor.repairFir(level, true);
            helper.assertTrue(repeated.success() && repeated.replaced() == 0 && level.getBlockEntity(root) == gifts,
                "Repeat repair must leave the tree and gift inventory in place");

            TownDecor.force("winter");
            town.setTheme("winter", level.getGameTime());
            TownDecor.apply(level, site.index());
            helper.assertTrue(town.siteTheme(site.index()).equals("december_v2"), "Wait for outstanding gifts");
            var parcel = gifts.collect(2);
            helper.assertTrue(parcel.is(Items.COOKIE) && parcel.getCount() == 7 && !gifts.hasGifts(), "Collect the original gift exactly once");
            TownDecor.apply(level, site.index());
            helper.assertTrue(town.siteTheme(site.index()).equals("winter") && level.getBlockState(tip).isAir(),
                "Seasonal cleanup must reclaim the repaired square");
            helper.assertTrue(level.getBlockState(gap).is(Blocks.EMERALD_BLOCK) && protectedCells.contains(gap.asLong()),
                "Keep unrelated edits and their protection inside canopy gaps");
            helper.assertTrue(!TownDecor.repairFir(level, true).success(), "Do not force the Christmas season");
        } finally {
            TownDecor.force(null);
            storage.set(TownState.TYPE, previousTown);
            storage.set(TownUpgrades.TYPE, previousProgress);
            for (int[] cell : site.blocks()) {
                TownBuilder.set(level, origin.offset(cell[0], cell[1], cell[2]), Blocks.AIR.defaultBlockState());
            }
            for (var pos : paving) TownBuilder.set(level, pos.immutable(), Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest
    public void giftsArePublicAndCollectionStillWorksAfterClosing(GameTestHelper helper) {
        var skirt = HarbourGiftFir.CITY_SKIRT;
        var level = helper.getLevel();
        var root = helper.absolutePos(new BlockPos(3, 2, 3));
        var north = Direction.NORTH;
        for (int i=0; i<skirt.cells().length; i++) {
            TownBuilder.set(level, skirt.partPos(root,north,i), skirt.defaultBlockState().setValue(skirt.partProperty(),i));
        }
        var pile = skirt.partPos(root,north,2);
        var hit = new BlockHitResult(Vec3.atCenterOf(pile),
            Direction.UP,pile,false);
        var donor = io.github.jimbozoomer.jugcraft.test.TestPlayers.survivor(helper);
        var guest = io.github.jimbozoomer.jugcraft.test.TestPlayers.survivor(helper);
        var hand = InteractionHand.MAIN_HAND;
        try {
            TownDecor.force("december");
            for (var player : new ServerPlayer[]{donor,guest}) {
                player.setGameMode(GameType.SURVIVAL);
                player.snapTo(Vec3.atBottomCenterOf(pile.north(1)));
            }
            donor.setShiftKeyDown(true);
            donor.setItemInHand(hand,new ItemStack(Items.COOKIE,7));
            donor.gameMode.useItemOn(donor,level,donor.getMainHandItem(),hand,hit);
            if (!donor.getMainHandItem().isEmpty() || level.getBlockState(pile).getValue(HarbourGiftFir.PARCELS)!=1)
                throw new AssertionError("Parcel never appeared in the chosen pile");
            TownDecor.force("winter");
            donor.setItemInHand(hand,new ItemStack(Items.APPLE,2));
            donor.gameMode.useItemOn(donor,level,donor.getMainHandItem(),hand,hit);
            if (donor.getMainHandItem().getCount()!=2) throw new AssertionError("Accepted a gift after closing");
            guest.setItemInHand(hand, ItemStack.EMPTY);
            guest.gameMode.useItemOn(guest,level,guest.getMainHandItem(),hand,hit);
            if (!guest.getMainHandItem().is(Items.COOKIE) || guest.getMainHandItem().getCount()!=7
                    || level.getBlockState(pile).getValue(HarbourGiftFir.PARCELS)!=0) throw new AssertionError("Could not collect the last gift");
        } finally {
            TownDecor.force(null);
        }
        helper.succeed();
    }

    @GameTest
    public void everyAuthoredBlockAndHangingOrnamentResolves(GameTestHelper helper) {
        var scene = TownData.get().centerpiece.get("december_v2");
        if (scene == null || scene.size() < 1000) throw new AssertionError("City-scale fir is missing");
        for (String text : new java.util.HashSet<>(scene.values())) {
            if (TownData.parse(text).isAir()) throw new AssertionError("Unregistered Christmas tree state " + text);
        }
        helper.succeed();
    }

    @GameTest
    public void squareKeepsThanksgivingAndClosesAfterTwelfthNight(GameTestHelper helper) {
        var settings = SeasonCalendar.Settings.DEFAULT;
        for (int year = 2026; year <= 2035; year++) {
            var days = settings.feastWindow(year);
            for (var day = days[0].minusDays(1); !day.isAfter(days[1]); day = day.plusDays(1)) {
                if (TownDecor.cityTreeOn(settings, day)) throw new AssertionError("Early Christmas on " + day);
            }
            for (var day = days[1].plusDays(1); !day.isAfter(LocalDate.of(year + 1, 1, 6)); day = day.plusDays(1)) {
                if (!TownDecor.cityTreeOn(settings, day)) throw new AssertionError("Missing city fir on " + day);
            }
            if (TownDecor.cityTreeOn(settings, LocalDate.of(year + 1, 1, 7))) throw new AssertionError("Late Christmas");
        }
        var later = new SeasonCalendar.Settings(settings.mode(), false, settings.zone(), false, 2, settings.feast(), 4,
            new SeasonCalendar.Window(MonthDay.of(12, 12), MonthDay.of(1, 6)), null);
        if (TownDecor.cityTreeOn(later, LocalDate.of(2026, 11, 30)) || !TownDecor.cityTreeOn(later, LocalDate.of(2026, 12, 12)))
            throw new AssertionError("Custom December start ignored");
        helper.succeed();
    }
}
