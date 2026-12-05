package io.github.jimbozoomer.jugcraft.machine;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Server thread only. Count completed source pushes while this exact position is being
 * watched. A stable battery level can hide substantial traffic in both directions.
 * No path tracing, callbacks into inventory code, or permanent per-machine counters. */
public final class LineDispatch implements AutoCloseable {
    private static final Map<Level,Map<BlockPos,List<LineDispatch>>> WATCHED=new IdentityHashMap<>();
    public static final int CHARGE=0,LIQUID=1,ROTATION=2;
    public record Sent(long charge,long droplets,long rotation) {}
    public record Reading(long since,List<Sent> faces) {}
    private final Level level;
    private final BlockPos source;
    private final long start;
    private final long[][] amounts=new long[6][3];

    private LineDispatch(ServerLevel l,BlockPos pos) {
        level=l; source=pos.immutable(); start=l.getGameTime();
    }
    public static LineDispatch open(ServerLevel l,BlockPos pos) {
        var counter=new LineDispatch(l,pos);
        WATCHED.computeIfAbsent(l,k->new HashMap<>()).computeIfAbsent(counter.source,k->new ArrayList<>()).add(counter);
        return counter;
    }
    public static void sent(Level level,BlockPos source,Direction side,int kind,long amount) {
        if(amount<=0 || !(level instanceof ServerLevel) || WATCHED.isEmpty())return;
        var positions=WATCHED.get(level);
        if(positions==null)return;
        var counters=positions.get(source);
        if(counters==null)return;
        for(var c:counters) {
            long[] row=c.amounts[side.ordinal()];
            row[kind]+=Math.min(amount,Long.MAX_VALUE-row[kind]);
        }
    }
    public Reading read() {
        List<Sent> faces=new ArrayList<>(6);
        for(long[] a:amounts)faces.add(new Sent(a[CHARGE],a[LIQUID],a[ROTATION]));
        return new Reading(start,List.copyOf(faces));
    }
    @Override public void close() {
        var positions=WATCHED.get(level);
        if(positions==null)return;
        var counters=positions.get(source);
        if(counters==null)return;
        counters.remove(this);
        if(counters.isEmpty())positions.remove(source);
        if(positions.isEmpty())WATCHED.remove(level);
    }
    static int observers(Level level,BlockPos pos) {
        var positions=WATCHED.get(level);
        return positions==null?0:positions.getOrDefault(pos,List.of()).size();
    }
    static void unload(ServerLevel l){WATCHED.remove(l);}
}
