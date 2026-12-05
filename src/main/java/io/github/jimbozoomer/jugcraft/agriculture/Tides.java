package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.celestial.Calendar;

/** A prediction shared by instruments, the station and the almanac. No water or terrain is changed. */
public final class Tides {
    public static final long DAY = 24_000L;
    // Four Minecraft days span half a lunar cycle and seven tides. High water moves later each day.
    private static final long PERIOD = 4 * DAY;
    private static final int[] PEAK = {48, 32, 20, 32, 48, 32, 20, 32};
    private static final String[] PHASE = {"Full moon", "Waning gibbous", "Last quarter", "Waning crescent",
            "New moon", "Waxing crescent", "First quarter", "Waxing gibbous"};

    private Tides() {}
    public static String moon(long time) { return PHASE[Calendar.moonPhase(time)]; }
    public static int peak(long time, boolean coast) {
        int base = PEAK[Calendar.moonPhase(time)];
        return coast ? base + base / 2 : base;
    }
    private static long phase(long time) { return Math.floorMod(time, PERIOD) * 7 % PERIOD; }
    public static boolean rising(long time) { return phase(time) >= PERIOD / 2; }
    public static int height(long time) {
        return (int)Math.round(7.5 + 7.5 * Math.cos(2 * Math.PI * phase(time) / PERIOD));
    }
    public static String stage(long time) {
        return switch (height(time)) {
            case 15 -> "High water";
            case 0 -> "Low water";
            default -> rising(time) ? "Flood tide" : "Ebb tide";
        };
    }
    /** Fastest current halfway between turns. A small base flow keeps a connected station useful at slack. */
    public static int output(long time, boolean coast) {
        double flow = Math.abs(Math.sin(2 * Math.PI * phase(time) / PERIOD));
        int peak = peak(time, coast);
        return (int)Math.round(peak * (.25 + .75 * flow));
    }
    public static int signal(long time, boolean current) {
        return current ? Math.max(1, (15 * output(time, false) + 24) / 48) : height(time);
    }
    /** First integer tick at or beyond the next turn, strictly after now. */
    public static long next(long now, boolean high) {
        long delta = Math.floorMod((high ? 0 : PERIOD / 2) - phase(now), PERIOD);
        return now + ((delta == 0 ? PERIOD : delta) + 6) / 7;
    }
    public static String clock(long time) {
        int minutes = (int)((Math.floorMod(time,DAY) + 6000) % DAY * 1440 / DAY);
        return (minutes < 600 ? "0" : "") + minutes / 60 + ":" + (minutes % 60 < 10 ? "0" : "") + minutes % 60;
    }
}
