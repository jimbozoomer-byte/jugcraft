package io.github.jimbozoomer.jugcraft.train;

import io.github.jimbozoomer.jugcraft.concordance.sky.Sky;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A stop belongs to the locomotive. A timetable never starts a parked engine or changes its notch. */
final class StationCall {
    private static final double EPSILON=1.0e-6;
    private BlockPos platform;
    private long ready, departure, lastClock;
    private boolean cleared;
    private String message="";
    private Approach approaching;

    private record Approach(BlockPos pos, Railway.Stop stop, double distance) {}

    /** Follow only connected rails at their actual grade. At full speed the braking distance is under three blocks. */
    private Approach find(ServerLevel level, TrackPoint at, double limit) {
        double start=0;
        for (int i=0;i<9 && start<=limit;i++) {
            var ends=TrackPoint.ends(level.getBlockState(at.rail()));
            if (ends==null || !ends.has(at.from()) || !ends.has(at.to())) break;
            double length=TrackPoint.end(at.rail(),ends,at.from()).distanceTo(TrackPoint.end(at.rail(),ends,at.to()));
            double distance=start+(.5-at.t())*length;
            BlockPos below=at.rail().below();
            if (distance>=-EPSILON && distance<=limit && !below.equals(platform)
                    && level.getBlockEntity(below) instanceof Railway.Stop stop && stop.requiresStop(level))
                return new Approach(below,stop,Math.max(0,distance));
            start+=(1-at.t())*length;
            if (start>limit || !level.hasChunkAt(at.rail().relative(at.to()))) break;
            at=TrackPoint.next(level,at.rail(),at.to(),ends.rise(at.to()));
            if (at==null) break;
        }
        return null;
    }

    String message() { return message; }

    double limit(ServerLevel level, Locomotive engine, double proposed) {
        approaching=null;
        message="";
        TrackPoint at=engine.track();
        if (platform!=null) {
            if (!at.rail().below().equals(platform) || !(level.getBlockEntity(platform) instanceof Railway.Stop stop)) {
                platform=null;
            } else if (!cleared) {
                long now=Sky.time(level);
                if (departure!=Long.MIN_VALUE && (now<lastClock || departure-now>24000+1200))
                    departure=stop.plan().departure(now,Math.max(0,ready-level.getGameTime()));
                lastClock=now;
                if (level.hasNeighborSignal(platform)) message=stop.plan().name()+"   /   Red signal";
                else if (level.getGameTime()<ready) message=stop.plan().name()+"   /   Boarding   "+((ready-level.getGameTime()+19)/20)+"s";
                else if (departure!=Long.MIN_VALUE && now<departure) message=stop.plan().name()+"   /   Departs "+Railway.clock(departure);
                else if (Math.abs(proposed)<=EPSILON) message=stop.plan().name()+"   /   Ready   /   Set throttle";
                else cleared=true;
                if (!cleared) return 0;
            }
        }
        if (Math.abs(proposed)<=EPSILON) return proposed;
        double v=Math.abs(proposed),b=Locomotive.BRAKING;
        approaching=find(level,proposed<0 ? at.reversed() : at,v+v*v/(2*b)+.1);
        if (approaching==null) return proposed;
        double remaining=approaching.distance;
        // Leave enough track for every following brake step. Take the last fraction exactly.
        double allowed=remaining<=b ? remaining : Math.sqrt(2*b*remaining+b*b/4)-b/2;
        message="Approaching   /   "+approaching.stop.plan().name();
        return Math.copySign(Math.min(v,allowed),proposed);
    }

    boolean arrived(ServerLevel level, Locomotive engine) {
        if (approaching==null || !engine.track().rail().below().equals(approaching.pos)
                || Math.abs(engine.track().t()-.5)>EPSILON) return false;
        platform=approaching.pos;
        cleared=false;
        var plan=approaching.stop.plan();
        lastClock=Sky.time(level);
        ready=level.getGameTime()+plan.dwell()*20L;
        departure=plan.hours()==0 ? Long.MIN_VALUE : plan.departure(lastClock,plan.dwell()*20L);
        message=plan.name()+"   /   Arrived";
        if (plan.dwell()>0) level.playSound(null,platform,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,.65f,1.26f);
        approaching=null;
        return true;
    }

    void read(ValueInput in) {
        platform=in.read("Platform",BlockPos.CODEC).orElse(null);
        ready=in.getLongOr("BoardUntil",0);
        departure=in.getLongOr("Departure",0);
        lastClock=in.getLongOr("StationClock",0);
        cleared=in.getBooleanOr("Cleared",false);
    }
    void save(ValueOutput out) {
        if (platform==null) return;
        out.store("Platform",BlockPos.CODEC,platform);
        out.putLong("BoardUntil",ready);
        out.putLong("Departure",departure);
        out.putLong("StationClock",lastClock);
        out.putBoolean("Cleared",cleared);
    }
}
