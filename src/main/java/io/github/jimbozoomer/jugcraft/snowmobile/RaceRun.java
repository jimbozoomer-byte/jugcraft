package io.github.jimbozoomer.jugcraft.snowmobile;

import net.minecraft.world.phys.Vec3;

/** One continuous ride, consuming gates in order even if a fast boat crosses several in one tick. */
public final class RaceRun {
    public enum Event { RIDING, SPLIT, LAP, FINISH, OUTSIDE, EXPIRED }
    public record Step(Event event,long elapsed) {}
    final RaceCourse course;
    private long start;
    private int section;
    private int lap=1;
    private boolean rolling;

    /** A loop can finish and enter the next run in the same server movement. */
    public boolean rolling() { return rolling; }

    public RaceRun(RaceCourse course,long start) { this.course=course; this.start=start; }
    public int lap() { return lap; }
    public int next() { return course.next(section); }
    public long elapsed(long tick) { return tick*1000-start; }
    public static long at(long tick,double fraction) { return (tick-1)*1000+Math.round(1000*fraction); }

    public Step move(Vec3 from,Vec3 to,long tick,double begin) {
        if (elapsed(tick)>20L*3600*4*1000) return new Step(Event.EXPIRED,0);
        Step result=new Step(Event.RIDING,elapsed(tick));
        Step finish=null;
        rolling=false;
        double cursor=begin;
        for (int n=0;n<=course.gates().size();n++) {
            double crossing=course.gates().get(next()).crossing(from,to);
            boolean pass=crossing>cursor+1e-9 || (cursor==0 && crossing==0);
            if (!course.contains(section,from.lerp(to,cursor),pass?from.lerp(to,crossing):to))
                return finish!=null ? finish : new Step(Event.OUTSIDE,0);
            if (!pass) break;
            long stamp=at(tick,crossing);
            long total=stamp-start;
            cursor=crossing;
            section=next();
            if ((!course.loop() && section==course.gates().size()-1) || (section==0 && lap==course.laps())) {
                finish=new Step(Event.FINISH,total);
                if (!course.loop()) return finish;
                start=stamp;
                lap=1;
                continue;
            }
            if (section==0) {
                lap++;
                result=new Step(Event.LAP,total);
            } else result=new Step(Event.SPLIT,total);
        }
        rolling=finish!=null;
        return finish!=null?finish:result;
    }
}
