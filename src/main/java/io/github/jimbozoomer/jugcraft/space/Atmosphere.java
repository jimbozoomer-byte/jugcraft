package io.github.jimbozoomer.jugcraft.space;

import com.mojang.serialization.Codec;
import io.github.jimbozoomer.jugcraft.Jugcraft;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.*;
import java.util.stream.LongStream;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.*;

/**
 * Save actual gas at block positions. Room identities are disposable. A wall added through
 * a cabin can displace gas, but splitting, merging or moving a machine cannot copy a tank.
 * Only a fresh, complete survey makes cells breathable. Never fetch chunks to finish one.
 */
public final class Atmosphere extends SavedData {
    public static final int FULL=100, SAFE=40, LIMIT=1024, BREATH=2;
    private static final int MAX_SCANS=64, BACKGROUND=12;
    private static final Direction[] SIDES=Direction.values();
    private static final Codec<Atmosphere> CODEC=Codec.LONG_STREAM.xmap(Atmosphere::decode,Atmosphere::encode);
    private static final SavedDataType<Atmosphere> TYPE=new SavedDataType<>(Jugcraft.id("station_air"),Atmosphere::new,CODEC,null);

    public enum Seal { CLOSED, BREACH, UNKNOWN, OVERSIZE, BLOCKED, WAITING }
    record Survey(Seal seal,List<BlockPos> cells,BlockPos opening,boolean exceededLimit) {
        Survey(Seal seal,List<BlockPos> cells,BlockPos opening) { this(seal,cells,opening,false); }
    }
    private final Long2IntLinkedOpenHashMap gas=new Long2IntLinkedOpenHashMap();
    private final LongOpenHashSet breathable=new LongOpenHashSet();
    // Transient. Store one shared reading only at the eye cells of crew on reserve air.
    private final Map<BlockPos,Reserve> reserves=new HashMap<>();
    private final Map<BlockPos,LifeSupport.Unit> pending=new LinkedHashMap<>();
    private long lastSurvey=Long.MIN_VALUE;
    private int firstVent;

    public static Atmosphere of(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(TYPE);
    }

    LongStream encode() {
        // Snapshot before asynchronous disk IO. Pairs preserve all 64 position bits.
        long[] data=new long[gas.size()*2];
        int i=0;
        for (var entry : gas.long2IntEntrySet()) {
            data[i++]=entry.getLongKey();
            data[i++]=entry.getIntValue();
        }
        return Arrays.stream(data);
    }
    static Atmosphere decode(LongStream stream) {
        var grid=new Atmosphere();
        long[] data=stream.toArray();
        for (int i=0;i+1<data.length;i+=2)
            if (data[i+1]>0 && data[i+1]<=FULL) grid.gas.put(data[i],(int)data[i+1]);
        return grid;
    }

    public int amount(BlockPos pos) { return gas.get(pos.asLong()); }

    private void put(BlockPos pos,int value) {
        long key=pos.asLong();
        if (gas.get(key)==value) return;
        if (value==0) gas.remove(key);
        else gas.put(key,value);
        setDirty();
    }

    void queue(LifeSupport.Unit unit) { pending.put(unit.getBlockPos(),unit); }

    enum Shortage {
        NONE(""), POWER("Restore power"), WATER("Add water or oxygen"), SUPPLIES("Check power and the water or oxygen supply"), VENT("Connect life support");
        final String action;
        Shortage(String action) { this.action=action; }
    }

    record Reserve(Shortage shortage,int seconds) {
        static final Reserve ONLINE=new Reserve(Shortage.NONE,0);

        // A changing crew or an air withdrawal can skip a reminder threshold.
        boolean notifyAfter(Reserve previous) {
            if (previous==null || shortage!=previous.shortage) return true;
            return seconds<=120 && previous.seconds>120 || seconds<=60 && previous.seconds>60
                    || seconds<=30 && previous.seconds>30 || seconds<=10 && previous.seconds>10
                    || seconds==0 && previous.seconds>0;
        }
    }

    Reserve reserve(ServerPlayer p) {
        return reserves.getOrDefault(BlockPos.containing(p.getEyePosition()),Reserve.ONLINE);
    }

    // A room draws on its reserve only when no connected unit can make another dose.
    // Bellows and other rooms remain isolated. A vent can still supply its last paid dose.
    private Reserve checkReserve(List<BlockPos> cells,List<LifeSupport.Unit> machines,Map<BlockPos,Integer> occupants,
                                 int air,int demand) {
        if (demand==0) return Reserve.ONLINE;
        boolean running=false, needsPower=false, needsWater=false;
        int spare=air-cells.size()*SAFE;
        for (var unit : machines) {
            boolean low=unit.power.getAmount()<unit.nextCost(), dry=unit.dry();
            running|=!low && !dry;
            needsPower|=low;
            needsWater|=dry;
            spare+=unit.retainedAir();
        }
        if (running) return new Reserve(Shortage.NONE,spare/demand);
        var shortage=machines.isEmpty() ? Shortage.VENT : needsPower && needsWater ? Shortage.SUPPLIES
                : needsPower ? Shortage.POWER : Shortage.WATER;
        var reading=new Reserve(shortage,spare/demand);
        for (var p : cells) if (occupants.containsKey(p)) reserves.put(p,reading);
        return reading;
    }

    public boolean safe(ServerPlayer player) {
        return safePressure(player.level(),BlockPos.containing(player.getEyePosition()))>=SAFE;
    }

    int safePressure(ServerLevel world,BlockPos pos) {
        // Scheduled block ticks can run just before the next end-of-tick survey.
        // At that instant the previous reading is exactly twenty ticks old.
        long age=world.getGameTime()-lastSurvey;
        if (age<0 || age>20 || !breathable.contains(pos.asLong())) return 0;
        int pressure=amount(pos);
        return pressure>=SAFE ? pressure : 0;
    }

    private static boolean solid(ServerLevel world,BlockPos p) {
        BlockState s=world.getBlockState(p);
        if (s.isAir()) return false;
        if (s.is(Station.HATCH)) return !s.getValue(PressureDoor.OPEN);
        // Glass and ordinary full cubes seal. Slabs, crops, furniture and cable gaps pass air.
        return s.isCollisionShapeFullBlock(world,p);
    }

    static Survey survey(ServerLevel world,BlockPos start) {
        List<BlockPos> cells=new ArrayList<>();
        if (!world.isInWorldBounds(start)) return new Survey(Seal.BREACH,cells,start);
        if (!world.hasChunkAt(start)) return new Survey(Seal.UNKNOWN,cells,start);
        if (solid(world,start)) return new Survey(Seal.BLOCKED,cells,start);
        // One byte per visited position also records the direction back to its parent.
        // Zero means unseen. The root ends the path at -1.
        var parent = new Long2ByteOpenHashMap(64);
        parent.put(start.asLong(), (byte) -1);
        var cursor = new BlockPos.MutableBlockPos();
        cells.add(start.immutable());
        BlockPos unknown=null;
        for (int i=0;i<cells.size();i++) {
            BlockPos p=cells.get(i);
            if (p.getY()>=world.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ()))
                return new Survey(Seal.BREACH,cells,opening(world,p,parent));
            for (Direction dir : SIDES) {
                cursor.setWithOffset(p, dir);
                byte back = (byte) (dir.getOpposite().ordinal() + 1);
                if (parent.putIfAbsent(cursor.asLong(), back) != 0) continue;
                if (!world.isInWorldBounds(cursor)) return new Survey(Seal.BREACH, cells, cursor.immutable());
                if (!world.hasChunkAt(cursor)) { unknown = cursor.immutable(); continue; }
                if (solid(world, cursor)) continue;
                if (cells.size()>=LIMIT) return new Survey(unknown==null ? Seal.OVERSIZE : Seal.UNKNOWN,cells,unknown,true);
                cells.add(cursor.immutable());
            }
        }
        return new Survey(unknown==null ? Seal.CLOSED : Seal.UNKNOWN,cells,unknown);
    }

    // For a roof hole the first sky-exposed cell is usually on the floor. Walk up
    // to the roofline, then back toward the vent, looking for the narrowest gap.
    private static BlockPos opening(ServerLevel w,BlockPos sky,Long2ByteOpenHashMap parent) {
        BlockPos best=sky;
        int score=0;
        BlockPos p=sky.above(Math.min(32,w.getMaxY()-sky.getY()));
        boolean tracing=false;
        while (true) {
            int sides=0;
            for (Direction d : SIDES) {
                var n=p.relative(d);
                if (w.isInWorldBounds(n) && w.hasChunkAt(n) && solid(w,n)) sides++;
            }
            if (sides>score) { best=p; score=sides; }
            if (score==4) break;
            if (p.equals(sky)) tracing=true;
            if (!tracing) p=p.below();
            else {
                byte back = parent.get(p.asLong());
                if (back <= 0) break;
                p = p.relative(SIDES[back - 1]);
            }
        }
        return best;
    }

    /** Follow uncharged corridors too. A freshly opened outer hatch can see sky
     * before the survey reaches the pressurized cabin behind an empty airlock.
     * Stop at empty sky so opening a door never floods the exterior world. */
    private void vent(ServerLevel world,List<BlockPos> seen,boolean followEmpty) {
        if (gas.isEmpty()) return;
        var queue=new ArrayDeque<>(seen);
        var visited=new LongOpenHashSet();
        for (var p : seen) visited.add(p.asLong());
        int budget=LIMIT*2;
        while (!queue.isEmpty() && budget-->0) {
            var p=queue.remove();
            put(p,0);
            breathable.remove(p.asLong());
            for (Direction side : SIDES) {
                var n=p.relative(side);
                if (!visited.add(n.asLong()) || !world.isInWorldBounds(n) || !world.hasChunkAt(n)) continue;
                if (amount(n)==0 && (!followEmpty || n.getY()>=world.getHeight(Heightmap.Types.WORLD_SURFACE,n.getX(),n.getZ()))) continue;
                if (!solid(world,n)) queue.add(n);
            }
        }
    }

    // An unloaded boundary with exactly LIMIT known cells is still an inconclusive survey.
    boolean emptyHall(Survey destination) {
        return destination.exceededLimit && total(destination.cells)==0;
    }

    private int total(List<BlockPos> cells) {
        int sum=0;
        for (var p : cells) sum+=amount(p);
        return sum;
    }
    private void share(List<BlockPos> cells,int amount) {
        int floor=amount/cells.size(), extra=amount%cells.size();
        // Survey order changes as crew move or producers take turns. Leave an
        // already balanced room alone so idle stations do not dirty the save.
        int higher=0;
        boolean balanced=true;
        for (var pos : cells) {
            int diff=amount(pos)-floor;
            if (diff<0 || diff>1) { balanced=false; break; }
            higher+=diff;
        }
        if (balanced && higher==extra) return;
        for (var p : cells) put(p,floor+(extra-->0 ? 1 : 0));
    }

    /** Used by the cylinder tap. Recheck the boundary at the moment of withdrawal. */
    boolean withdraw(ServerLevel world,BlockPos start,int amount) {
        Survey room=survey(world,start);
        if (room.seal!=Seal.CLOSED || amount<=0) return false;
        int left=total(room.cells)-amount;
        if (left<room.cells.size()*SAFE) return false;
        share(room.cells,left);
        return true;
    }

    // A closing leaf displaces both cells. Move the gas into its small pump
    // immediately so reopening between surveys cannot leave air inside metal.
    void close(BlockPos base,PressureDoor.Bellows pump) {
        int air=amount(base)+amount(base.above());
        for (BlockPos p : List.of(base,base.above())) {
            put(p,0);
            breathable.remove(p.asLong());
        }
        if (air>0) {
            pump.stored=Math.min(PressureDoor.Bellows.CAPACITY,pump.stored+air);
            pump.setChanged();
        }
    }

    // Even opening and immediately reclosing an exterior hatch vents exposed cells.
    void checkOpening(ServerLevel world,BlockPos door) {
        Survey opened=survey(world,door);
        if (opened.seal==Seal.BREACH) vent(world,opened.cells,true);
    }

    // Only a verified small chamber can recover air. Use both bellows and return
    // the air displaced by the two door cells as well as the chamber air.
    void cycle(Survey chamber,boolean outbound,PressureDoor.Bellows pump,PressureDoor.Bellows other) {
        if (chamber.seal!=Seal.CLOSED || chamber.cells.size()>16) return;
        if (outbound) {
            int air=total(chamber.cells);
            for (var bellows : List.of(pump,other)) {
                int saved=Math.min(PressureDoor.Bellows.CAPACITY-bellows.stored,air);
                if (saved==0) continue;
                bellows.stored+=saved;
                air-=saved;
                bellows.setChanged();
            }
            share(chamber.cells,air);
        } else {
            var opening=new ArrayList<>(chamber.cells);
            opening.add(pump.getBlockPos());
            opening.add(pump.getBlockPos().above());
            int air=total(opening);
            for (var bellows : List.of(other,pump)) {
                int release=Math.min(bellows.stored,opening.size()*FULL-air);
                if (release==0) continue;
                bellows.stored-=release;
                air+=release;
                bellows.setChanged();
            }
            share(opening,air);
        }
    }

    // A damaged jamb can open a third room when the two door cells become air.
    // Never vent a volume we have not checked for unprotected occupants.
    static boolean framed(ServerLevel world,BlockPos door,Direction facing,Survey chamber,Survey destination) {
        var top=door.above();
        for (var half : List.of(door,top)) for (var side : SIDES) {
            if ((side==facing && chamber.seal!=Seal.CLOSED)
                    || (side==facing.getOpposite() && destination.seal!=Seal.CLOSED)) continue;
            var n=half.relative(side);
            if (n.equals(door) || n.equals(top)) continue;
            if (!world.isInWorldBounds(n) || !world.hasChunkAt(n)) return false;
            if (!solid(world,n) && !chamber.cells.contains(n) && !destination.cells.contains(n)) return false;
        }
        return true;
    }

    // Check the actual connected volume at the moment of venting, even when the
    // previous crew survey is stale. A suited operator cannot waive another pilot's safety.
    static boolean exposedCrew(ServerLevel world,Survey room,BlockPos door) {
        for (var player : world.players()) {
            if (!consumes(player)) continue;
            var eye=BlockPos.containing(player.getEyePosition());
            if (!eye.equals(door) && !eye.equals(door.above()) && !room.cells.contains(eye)) continue;
            if (!Suit.sealed(player) || Suit.air(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))==0)
                return true;
        }
        return false;
    }

    private static boolean consumes(ServerPlayer p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && !(p.getVehicle() instanceof Lander);
    }

    /** Called once per second before suit consumption. Ticking machines register once per interval. */
    public void step(ServerLevel world) {
        lastSurvey=world.getGameTime();
        breathable.clear();
        reserves.clear();
        if (gas.isEmpty() && pending.isEmpty()) return;
        var occupants=new HashMap<BlockPos,Integer>();
        var vents=new LinkedHashMap<BlockPos,List<LifeSupport.Unit>>();
        var seeds=new LinkedHashSet<BlockPos>();
        for (var p : world.players()) {
            if (!consumes(p)) continue;
            var eye=BlockPos.containing(p.getEyePosition());
            occupants.merge(eye,1,Integer::sum);
            if (amount(eye)>0) seeds.add(eye);
        }
        for (var unit : pending.values()) {
            var at=unit.getBlockPos();
            if (unit.isRemoved() || !world.hasChunkAt(at) || world.getBlockEntity(at)!=unit) continue;
            unit.waiting();
            var outlet=unit.outlet();
            vents.computeIfAbsent(outlet,k->new ArrayList<>()).add(unit);
        }
        pending.clear();
        // Rotate service order under load. Crewed rooms always have first priority.
        var outlets=new ArrayList<>(vents.keySet());
        if (!outlets.isEmpty()) {
            firstVent=Math.floorMod(firstVent,outlets.size());
            for (int i=0;i<outlets.size();i++) seeds.add(outlets.get((firstVent+i)%outlets.size()));
            firstVent++;
        }
        // Continue to check previously filled rooms after the last machine is removed.
        for (int i=0,n=Math.min(BACKGROUND,gas.size());i<n;i++) {
            long id=gas.firstLongKey();
            gas.getAndMoveToLast(id);
            var pos=BlockPos.of(id);
            if (world.hasChunkAt(pos)) seeds.add(pos);
        }
        var done=new LongOpenHashSet();
        int scans=0;
        for (var start : seeds) {
            if (done.contains(start.asLong())) continue;
            if (++scans>MAX_SCANS) break;
            Survey room=survey(world,start);
            if (room.seal==Seal.BLOCKED) put(start,0);
            if (room.seal==Seal.BREACH) vent(world,room.cells,false);
            if (room.seal!=Seal.CLOSED) {
                for (var unit : vents.getOrDefault(start,List.of())) unit.report(room,0,0,0,null);
                continue;
            }
            int demand=0;
            var machines=new ArrayList<LifeSupport.Unit>();
            for (var p : room.cells) {
                done.add(p.asLong());
                demand+=occupants.getOrDefault(p,0)*BREATH;
                var here=vents.get(p);
                if (here!=null) machines.addAll(here);
            }
            int capacity=room.cells.size()*FULL;
            int air=total(room.cells);
            // Only a breathable room supplies crew. An empty room can fill while they use suits.
            boolean supplied=air-demand>=room.cells.size()*SAFE;
            if (supplied) air-=demand;
            int generated=0;
            for (var unit : machines) {
                int made=unit.produce(capacity-air);
                air+=made;
                generated+=made;
            }
            // The same reading drives the panel and breathing. If this tick crosses
            // the threshold, charge present crew once before advertising breathable air.
            if (!supplied && air-demand>=room.cells.size()*SAFE) {
                supplied=true;
                air-=demand;
            }
            share(room.cells,air);
            if (supplied) for (var p : room.cells) breathable.add(p.asLong());
            Reserve forecast=supplied ? checkReserve(room.cells,machines,occupants,air,demand) : null;
            for (var unit : machines) unit.report(room,air,demand,generated,forecast);
        }
        // Publish once per vent after sampling. A deferred vent reads zero without
        // flickering through WAITING during a successful scan or rescanning its room.
        for (var group : vents.values()) for (var unit : group) unit.publish(world);
    }
}
