package io.github.jimbozoomer.jugcraft.fluid;

import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Persist intent only. A closed outlet stops this pump pushing, never a neighbour pulling.
 * Menu commands set an absolute value so a repeated packet cannot invert a valve. */
public record PumpControl(Mode mode, boolean drain, int mask) {
    public enum Mode {
        ALWAYS("Always"), HIGH("Signal on"), LOW("Signal off"), STOP("Paused");

        public final String label;
        Mode(String label) { this.label=label; }
        public boolean runs(boolean signal) {
            return switch(this) {
                case ALWAYS -> true;
                case HIGH -> signal;
                case LOW -> !signal;
                case STOP -> false;
            };
        }
    }

    private static final int ALL=0b111110; // Direction order, never DOWN
    public static final PumpControl DEFAULT=new PumpControl(Mode.ALWAYS,false,ALL);
    public PumpControl { mask &= ALL; }
    public boolean sends(Direction face) { return (mask & (1<<face.ordinal()))!=0; }
    EnumSet<Direction> outlets() {
        var set=EnumSet.noneOf(Direction.class);
        for (var d:Direction.values()) if(sends(d)) set.add(d);
        return set;
    }
    static PumpControl load(ValueInput in) {
        Mode mode;
        try { mode=Mode.valueOf(in.getStringOr("pump_mode","ALWAYS")); }
        catch(IllegalArgumentException badMode) { mode=Mode.STOP; }
        return new PumpControl(mode,in.getBooleanOr("drain_only",false),in.getIntOr("auto_outlets",ALL));
    }
    void save(ValueOutput out) {
        out.putString("pump_mode",mode.name());
        out.putBoolean("drain_only",drain);
        out.putInt("auto_outlets",mask);
    }

    public static final int BIND=31;
    public static int intake(boolean drain) { return drain?5:4; }
    public static int outlet(Direction d,boolean send) { return 8+2*d.ordinal()+(send?1:0); }
    public PumpControl change(int id) {
        if(id>=0 && id<Mode.values().length) return new PumpControl(Mode.values()[id],drain,mask);
        if(id==4 || id==5) return new PumpControl(mode,id==5,mask);
        if(id<10 || id>19) return this;
        int bit=1<<((id-8)/2);
        return new PumpControl(mode,drain,(id&1)==1 ? mask|bit : mask&~bit);
    }
}
