package io.github.jimbozoomer.jugcraft.snowmobile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.phys.Vec3;

/** Surveyed left to right as seen in the direction of travel. Coordinates are world coordinates. */
public record RaceCourse(String dimension, List<Gate> gates, boolean loop, int laps, boolean bounded) {
    public static final int MAX_GATES = 256;
    private static final double EPS = 1e-7;
    // Allows selecting a curb one block above the ice. Never projects a gate through a bridge.
    public static final double BELOW = 1.05;
    static final Codec<RaceCourse> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.fieldOf("dimension").forGetter(RaceCourse::dimension),
        Gate.CODEC.listOf().fieldOf("gates").forGetter(RaceCourse::gates),
        Codec.BOOL.fieldOf("loop").forGetter(RaceCourse::loop),
        Codec.intRange(1,99).fieldOf("laps").forGetter(RaceCourse::laps),
        Codec.BOOL.fieldOf("bounded").forGetter(RaceCourse::bounded)).apply(i,RaceCourse::new));

    public RaceCourse { gates = List.copyOf(gates); }

    public record Gate(Vec3 left, Vec3 right, double height) {
        static final Codec<Gate> CODEC = RecordCodecBuilder.create(i -> i.group(
            Vec3.CODEC.fieldOf("left").forGetter(Gate::left),
            Vec3.CODEC.fieldOf("right").forGetter(Gate::right),
            Codec.doubleRange(.5,32).fieldOf("height").forGetter(Gate::height)).apply(i,Gate::new));

        public Vec3 middle() { return left.lerp(right,.5); }
        public double width() { return right.subtract(left).horizontalDistance(); }
        public Vec3 forward() {
            Vec3 edge = right.subtract(left);
            return new Vec3(edge.z,0,-edge.x).normalize();
        }
        public double side(Vec3 p) { return p.subtract(left).dot(forward()); }
        public Gate flipped() { return new Gate(right,left,height); }

        /** Fraction of this server movement that crosses the finite gate in the forward direction. */
        public double crossing(Vec3 from, Vec3 to) {
            double a = side(from), b = side(to);
            if (a >= -EPS || b < -EPS) return -1;
            double t = Math.min(1,a / (a-b));
            Vec3 p = from.lerp(to,t), edge = right.subtract(left);
            double u = ((p.x-left.x)*edge.x+(p.z-left.z)*edge.z)/edge.horizontalDistanceSqr();
            if (u < -EPS || u > 1+EPS) return -1;
            double y = p.y - (left.y + u*edge.y);
            return y >= -BELOW-EPS && y <= height+EPS ? t : -1;
        }
    }

    public int next(int index) { return (index+1)%gates.size(); }
    public int sections() { return loop ? gates.size() : gates.size()-1; }

    public String issue() {
        if (gates.size() < (loop ? 3 : 2)) return loop ? "A loop needs the start and at least two more gates." : "A sprint needs a start and finish.";
        if (gates.size() > MAX_GATES) return "Too many gates.";
        if (!loop && laps != 1) return "A sprint has one pass.";
        for (int i=0;i<gates.size();i++) {
            Gate a=gates.get(i);
            if (a.width()<1 || a.width()>128 || a.height()<.5 || a.height()>32)
                return "Check the width and height of gate "+(i+1)+".";
            if (i>=sections()) continue;
            Gate b=gates.get(next(i));
            if (a.middle().distanceTo(b.middle())<1) return "Separate gates "+(i+1)+" and "+(next(i)+1)+".";
            if (bounded && (a.side(b.left)<=EPS || a.side(b.right)<=EPS || b.side(a.left)>=-EPS || b.side(a.right)>=-EPS))
                return "Section "+(i+1)+" folds over itself. Check left and right, narrow the gates or add a gate around the bend.";
        }
        return "";
    }

    // Each section is two triangular prisms. Barycentric weights interpolate both the
    // banked road surface and its ceiling. Clip the entire movement, including the
    // diagonal seam, to avoid jumping small gaps between samples at high speed.
    private record Span(double lo,double hi) {
        static final Span NONE = new Span(1,0);
        Span clip(double start,double end) {
            if (start >= -EPS && end >= -EPS) return this;
            if (start < -EPS && end < -EPS) return NONE;
            double t = (-EPS-start)/(end-start);
            return start < -EPS ? new Span(Math.max(lo,t),hi) : new Span(lo,Math.min(hi,t));
        }
        boolean full() { return lo<=EPS && hi>=1-EPS; }
    }

    private static double cross(Vec3 a, Vec3 b) { return a.x*b.z-a.z*b.x; }

    private static Span prism(Vec3 a, Vec3 b, Vec3 c, double ha,double hb,double hc, Vec3 p,Vec3 q) {
        Vec3 ab=b.subtract(a), ac=c.subtract(a), ap=p.subtract(a), aq=q.subtract(a);
        double det=cross(ab,ac);
        if (Math.abs(det)<EPS) return Span.NONE;
        double u=cross(ap,ac)/det, v=cross(ab,ap)/det, w=1-u-v;
        double s=cross(aq,ac)/det, t=cross(ab,aq)/det, r=1-s-t;
        double y=p.y-(w*a.y+u*b.y+v*c.y), z=q.y-(r*a.y+s*b.y+t*c.y);
        return new Span(0,1).clip(u,s).clip(v,t).clip(w,r)
            .clip(y+BELOW,z+BELOW).clip(w*ha+u*hb+v*hc-y,r*ha+s*hb+t*hc-z);
    }

    /** Only the current section counts. An overlapping lane never rescues a shortcut. */
    public boolean contains(int section,Vec3 p,Vec3 q) {
        if (!bounded) return true;
        Gate a=gates.get(section), b=gates.get(next(section));
        Span first=prism(a.left,a.right,b.right,a.height,a.height,b.height,p,q);
        if (first.full()) return true;
        Span second=prism(a.left,b.right,b.left,a.height,b.height,b.height,p,q);
        if (second.full()) return true;
        if (first.lo>first.hi || second.lo>second.hi) return false;
        return Math.min(first.lo,second.lo)<=EPS && Math.max(first.hi,second.hi)>=1-EPS
            && Math.max(first.lo,second.lo)<=Math.min(first.hi,second.hi)+EPS;
    }

    /** Server time in thousandths of a tick. Display to the nearest millisecond. */
    public static String time(long units) {
        long ms=(units+10)/20;
        return String.format(Locale.ROOT,"%d:%02d.%03d",ms/60000,ms/1000%60,ms%1000);
    }
}
