package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.season.JugcraftSeasons;
import io.github.jimbozoomer.jugcraft.season.SeasonCalendar;
import io.github.jimbozoomer.jugcraft.season.SeasonCommand;
import java.time.LocalDate;
import java.time.MonthDay;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;

/** Exercise the actual natural timer rolls synchronously so other tests never see our weather. */
public class WinterWeatherGameTests {
	@GameTest
	public void independentWinterWindows(GameTestHelper h) {
		var auto = SeasonCalendar.Settings.DEFAULT.withMode(SeasonCalendar.Mode.AUTO).withSnow(true);
		var south = new SeasonCalendar.Settings(auto.mode(), true, auto.zone(), true, 2,
				auto.feast(), auto.feastDays(), auto.december(), null);
		for (var settings : java.util.List.of(auto, south)) {
			for (int year : new int[]{2027, 2028}) {
				for (LocalDate date = LocalDate.of(year, 1, 1); date.getYear() == year; date = date.plusDays(1)) {
					boolean expected = !date.isAfter(LocalDate.of(year, 3, 10)) || !date.isBefore(LocalDate.of(year, 11, 25));
					h.assertTrue(settings.winterStormsOn(date) == expected, "Storm date " + date);
				}
			}
		}
		var march = LocalDate.of(2027, 3, 11);
		h.assertTrue(auto.snowOn(march) && !auto.winterStormsOn(march) && !auto.snowOn(march.plusDays(4)), "Separate thaw");
		h.assertTrue(auto.withSnow(false).winterStormsOn(LocalDate.of(2027, 11, 25)), "Cover toggle only controls snow");
		h.assertTrue(auto.withMode(SeasonCalendar.Mode.WINTER).winterStormsOn(march), "Fixed winter");
		h.assertTrue(!auto.withMode(SeasonCalendar.Mode.OFF).winterStormsOn(march.minusDays(1)), "Disabled");
		h.succeed();
	}

	@GameTest
	public void naturalRollsRespectCommandsAndCalendar(GameTestHelper h) throws ReflectiveOperationException {
		var level = h.getLevel().getServer().overworld();
		var server = level.getServer();
		var tick = ServerLevel.class.getDeclaredMethod("advanceWeatherCycle");
		tick.setAccessible(true);
		var w = level.getWeatherData();
		var rules = level.getGameRules();
		boolean cycling = rules.get(GameRules.ADVANCE_WEATHER);
		var date = JugcraftSeasons.settings().fixedDate();
		int clear = w.getClearWeatherTime(), rain = w.getRainTime(), thunder = w.getThunderTime();
		boolean wet = w.isRaining(), charged = w.isThundering();
		float rainLevel = level.getRainLevel(1), thunderLevel = level.getThunderLevel(1);
		try {
			JugcraftSeasons.setFixedDate(server, MonthDay.of(11, 25));
			h.assertTrue(SeasonCommand.describe().contains("longer storms"), "Operator can see storm timing");
			rules.set(GameRules.ADVANCE_WEATHER, false, server);
			w.setClearWeatherTime(0);
			w.setRainTime(0);
			w.setThunderTime(0);
			tick.invoke(level);
			h.assertTrue(w.getRainTime() == 0 && w.getThunderTime() == 0, "Paused weather stays paused");
			rules.set(GameRules.ADVANCE_WEATHER, true, server);
			w.setClearWeatherTime(2400);
			tick.invoke(level);
			h.assertTrue(w.getClearWeatherTime() == 2399 && !w.isRaining() && !w.isThundering(), "Forced clear");
			w.setClearWeatherTime(0);
			w.setRainTime(123);
			w.setThunderTime(456);
			w.setRaining(true);
			w.setThundering(true);
			tick.invoke(level);
			h.assertTrue(w.getRainTime() == 122 && w.getThunderTime() == 455, "Explicit timers count down normally");
			for (int i = 0; i < 32; i++) {
				boolean storm = i % 2 == 0;
				w.setRaining(storm);
				w.setThundering(!storm);
				w.setRainTime(0);
				w.setThunderTime(0);
				tick.invoke(level);
				range(h, w.getRainTime(), storm ? 36000 : 9000, storm ? 60000 : 21000);
				range(h, w.getThunderTime(), storm ? 42000 : 12000, storm ? 96000 : 24000);
			}
			JugcraftSeasons.setFixedDate(server, MonthDay.of(3, 11));
			int previous = w.getRainTime();
			tick.invoke(level);
			h.assertTrue(w.getRainTime() == previous - 1, "A saved timer crosses the calendar boundary intact");
			w.setRaining(true);
			w.setRainTime(0);
			tick.invoke(level);
			range(h, w.getRainTime(), 12000, 24000);
		} finally {
			JugcraftSeasons.setFixedDate(server, date);
			rules.set(GameRules.ADVANCE_WEATHER, cycling, server);
			w.setClearWeatherTime(clear);
			w.setRainTime(rain);
			w.setThunderTime(thunder);
			w.setRaining(wet);
			w.setThundering(charged);
			level.setRainLevel(rainLevel);
			level.setThunderLevel(rainLevel > 0 ? Math.min(1, thunderLevel / rainLevel) : 0);
		}
		h.succeed();
	}

	private static void range(GameTestHelper h, int actual, int low, int high) {
		h.assertTrue(actual >= low && actual <= high, "Expected " + low + ".." + high + ", got " + actual);
	}
}
